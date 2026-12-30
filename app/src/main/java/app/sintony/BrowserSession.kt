package app.sintony

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ExperimentalGeckoViewApi
import org.mozilla.geckoview.GeckoPreferenceController
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.ContentPermission
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebRequestError

/** Única pestaña de la app, con la vista de escritorio del reproductor web. */
class BrowserSession(private val context: Context, private val runtime: GeckoRuntime) {
    /** [LOADING] dura desde que se pide la página hasta que está adaptada. */
    enum class Page { LOADING, READY, FAILED }

    private var webCanGoBack = false

    /** Indica si el botón Atrás tiene algo que hacer dentro de la app. */
    val handlesBack get() = mobileUi.state.library || webCanGoBack

    var onHandlesBackChanged: ((Boolean) -> Unit)? = null

    /** Al cerrarse, la sesión suelta la superficie de dibujo: la vista debe volver a unirse. */
    var onReopened: (() -> Unit)? = null

    var onPageChanged: ((Page) -> Unit)? = null

    var page = Page.LOADING
        private set(value) {
            if (field == value) return
            field = value
            log("carga", "estado" to value)
            if (value != Page.LOADING) mediaWarmup.stop()
            onPageChanged?.invoke(value)
        }

    private val mediaWarmup = MediaWarmup(context)
    private val main = Handler(Looper.getMainLooper())

    /** Si la página ya muestra algo, es que no se puede adaptar: mejor la original que nada. */
    private val stopWaiting = Runnable { page = if (painted) Page.READY else Page.FAILED }
    private var painted = false

    /** La web ha sustituido el reproductor por su propio aviso de error. */
    private var broken = false
    private var visible = false
    private var reloadWhenVisible = false
    private var lastAutoReload: Long? = null

    val session = GeckoSession(
        GeckoSessionSettings.Builder()
            .userAgentMode(GeckoSessionSettings.USER_AGENT_MODE_DESKTOP)
            .viewportMode(GeckoSessionSettings.VIEWPORT_MODE_MOBILE)
            .suspendMediaWhenInactive(false)
            .build(),
    )

    private val mobileUi = MobileUi(runtime, session, ::onUiState, ::onPageReady, ::onPageBroken) {
        context.startActivity(
            Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    val playback = Playback(context, session, mobileUi::send)

    init {
        EventLog.onEnabledChanged = mobileUi::sendLogState
        session.mediaSessionDelegate = playback
        session.permissionDelegate = Permissions()
        session.navigationDelegate = Navigation()
        session.contentDelegate = Content()
        session.open(runtime)
        mediaWarmup.start()
        // La página se carga después para que la adaptación actúe desde el principio.
        disableServiceWorkers { mobileUi.install(onFinished = ::openHome) }
    }

    /**
     * La web instala un «service worker» para guardar archivos que el motor ya guarda por su
     * cuenta, y cada carga esperaba cerca de un segundo a que arrancase.
     */
    @OptIn(ExperimentalGeckoViewApi::class)
    private fun disableServiceWorkers(onFinished: () -> Unit) {
        GeckoPreferenceController
            .setGeckoPref(SERVICE_WORKERS, false, GeckoPreferenceController.PREF_BRANCH_USER)
            .accept(
                { onFinished() },
                { error ->
                    Log.w(TAG, "No se pudieron desactivar los service workers", error)
                    log("no se desactivan los service workers")
                    onFinished()
                },
            )
    }

    fun goBack() {
        if (mobileUi.state.library) mobileUi.send(MobileUi.CLOSE_LIBRARY) else session.goBack()
    }

    private fun onUiState(state: MobileUi.State) {
        playback.setModes(state.shuffle, state.repeat)
        onHandlesBackChanged?.invoke(handlesBack)
    }

    /**
     * Abre una sesión nueva para que el bloqueador recién instalado actúe desde el principio, sin
     * cortar lo que suene. El inicio de sesión no se pierde: lo guarda el motor.
     */
    fun onBlockerInstalled() {
        if (playback.isPlaying) return
        log("sesión nueva tras instalar el bloqueador")
        playback.reset()
        session.close()
        openHome()
    }

    /** La adaptación avisa cuando ha terminado. */
    private fun onPageReady() {
        main.removeCallbacks(stopWaiting)
        page = Page.READY
    }

    /**
     * El aviso de error de la web no se adapta ni se recupera solo. Se recarga una vez; si vuelve
     * a salir enseguida, se explica con la pantalla propia.
     */
    private fun onPageBroken() {
        log("la web muestra su error", "visible" to visible)
        main.removeCallbacks(stopWaiting)
        broken = true
        val now = SystemClock.elapsedRealtime()
        val justReloaded = lastAutoReload?.let { now - it < AUTO_RELOAD_GAP_MS } ?: false
        if (justReloaded) {
            page = Page.FAILED
        } else {
            if (visible) lastAutoReload = now
            reload()
        }
    }

    /**
     * En segundo plano se deja para cuando se vuelva a la app: Android suele cortarle entonces la
     * red, y la carga quedaría a medias.
     */
    private fun reload() {
        playback.reset()
        if (visible) {
            openHome()
            return
        }
        log("se recargará al volver a la app")
        main.removeCallbacks(stopWaiting)
        reloadWhenVisible = true
        page = Page.LOADING
    }

    fun onVisible() {
        visible = true
        // Si falló con la app oculta, lo normal es que ahora sí haya red.
        if (reloadWhenVisible || page == Page.FAILED) openHome()
    }

    fun onHidden() {
        visible = false
    }

    fun retry() {
        log("el usuario reintenta")
        openHome()
    }

    private fun openHome() {
        log("se abre el reproductor")
        page = Page.LOADING
        painted = false
        broken = false
        reloadWhenVisible = false
        mediaWarmup.start()
        main.removeCallbacks(stopWaiting)
        main.postDelayed(stopWaiting, LOADING_LIMIT_MS)
        if (!session.isOpen) {
            session.open(runtime)
            onReopened?.invoke()
        }
        // Las extensiones necesitan saber cuál es la pestaña activa.
        runtime.webExtensionController.setTabActive(session, true)
        session.loadUri(HostPolicy.HOME)
    }

    private inner class Permissions : GeckoSession.PermissionDelegate {
        override fun onContentPermissionRequest(
            session: GeckoSession,
            perm: ContentPermission,
        ): GeckoResult<Int> {
            val allowed = perm.permission in PLAYBACK_PERMISSIONS && HostPolicy.isPlayer(perm.uri)
            Log.i(TAG, "Permiso ${perm.permission}: ${if (allowed) "concedido" else "denegado"}")
            log("permiso", "codigo" to perm.permission, "concedido" to allowed)
            return GeckoResult.fromValue(
                if (allowed) ContentPermission.VALUE_ALLOW else ContentPermission.VALUE_DENY,
            )
        }
    }

    private inner class Navigation : GeckoSession.NavigationDelegate {
        override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
            webCanGoBack = canGoBack
            onHandlesBackChanged?.invoke(handlesBack)
        }

        override fun onLoadRequest(
            session: GeckoSession,
            request: GeckoSession.NavigationDelegate.LoadRequest,
        ): GeckoResult<AllowOrDeny> {
            val newWindow =
                request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW
            if (HostPolicy.opensInApp(request.uri)) {
                if (!newWindow) return GeckoResult.allow()
                // No hay pestañas: las ventanas nuevas se abren en la misma sesión.
                session.loadUri(request.uri)
            } else if (HostPolicy.opensInBrowser(request.uri)) {
                log("se abre en el navegador", "redireccion" to request.isRedirect)
                openExternally(request.uri)
            }
            return GeckoResult.deny()
        }

        override fun onLoadError(
            session: GeckoSession,
            uri: String?,
            error: WebRequestError,
        ): GeckoResult<String>? {
            main.removeCallbacks(stopWaiting)
            log("error al cargar", "categoria" to error.category, "codigo" to error.code)
            page = Page.FAILED
            return null
        }
    }

    private inner class Content : GeckoSession.ContentDelegate {
        override fun onCrash(session: GeckoSession) = recover("el proceso de la página falla")

        override fun onKill(session: GeckoSession) =
            recover("Android cierra el proceso de la página")

        override fun onFirstContentfulPaint(session: GeckoSession) {
            painted = true
            log("primera imagen")
            // Ha llegado tarde, pero ha llegado.
            if (page == Page.FAILED && !broken) page = Page.READY
        }

        private fun recover(reason: String) {
            log(reason)
            reload()
        }
    }

    private fun log(text: String, vararg fields: Pair<String, Any?>) =
        EventLog.add("página", text, *fields)

    private fun openExternally(uri: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No hay navegador para abrir el enlace", e)
        }
    }

    private companion object {
        const val TAG = "Sintony"
        const val SERVICE_WORKERS = "dom.serviceWorkers.enabled"
        const val LOADING_LIMIT_MS = 15_000L
        const val AUTO_RELOAD_GAP_MS = 60_000L

        val PLAYBACK_PERMISSIONS = setOf(
            GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS,
            GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE,
            GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE,
        )
    }
}
