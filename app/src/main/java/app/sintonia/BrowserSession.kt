package app.sintonia

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.ContentPermission
import org.mozilla.geckoview.GeckoSessionSettings

/** Única pestaña de la app, con la vista de escritorio del reproductor web. */
class BrowserSession(private val context: Context, private val runtime: GeckoRuntime) {
    var canGoBack = false
        private set

    var onCanGoBackChanged: ((Boolean) -> Unit)? = null

    val session = GeckoSession(
        GeckoSessionSettings.Builder()
            .userAgentMode(GeckoSessionSettings.USER_AGENT_MODE_DESKTOP)
            .viewportMode(GeckoSessionSettings.VIEWPORT_MODE_DESKTOP)
            .suspendMediaWhenInactive(false)
            .build(),
    )

    val playback = Playback(context, session)

    init {
        session.mediaSessionDelegate = playback
        session.permissionDelegate = Permissions()
        session.navigationDelegate = Navigation()
        session.contentDelegate = Content()
        openHome()
    }

    /** Empieza de cero sin perder el inicio de sesión, que guarda el motor. */
    fun restart() {
        playback.reset()
        session.close()
        openHome()
    }

    private fun openHome() {
        if (!session.isOpen) session.open(runtime)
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
            return GeckoResult.fromValue(
                if (allowed) ContentPermission.VALUE_ALLOW else ContentPermission.VALUE_DENY,
            )
        }
    }

    private inner class Navigation : GeckoSession.NavigationDelegate {
        override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
            this@BrowserSession.canGoBack = canGoBack
            onCanGoBackChanged?.invoke(canGoBack)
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
                openExternally(request.uri)
            }
            return GeckoResult.deny()
        }
    }

    private inner class Content : GeckoSession.ContentDelegate {
        override fun onCrash(session: GeckoSession) = recover()

        override fun onKill(session: GeckoSession) = recover()

        private fun recover() {
            playback.reset()
            openHome()
        }
    }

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
        const val TAG = "Sintonia"

        val PLAYBACK_PERMISSIONS = setOf(
            GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS,
            GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE,
            GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE,
        )
    }
}
