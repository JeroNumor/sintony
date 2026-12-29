package app.sintony

import android.content.Context
import android.util.Log
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController

/**
 * Instala y gestiona uBlock Origin tal como lo publica su autor: sin modificarlo y con sus
 * listas estándar.
 */
class Extensions(context: Context, private val runtime: GeckoRuntime) {
    enum class Status { LOADING, NOT_INSTALLED, INSTALLING, ENABLED, DISABLED }

    private val prefs = context.getSharedPreferences("extensions", Context.MODE_PRIVATE)
    private val controller = runtime.webExtensionController

    private var blocker: WebExtension? = null
    private var action: WebExtension.Action? = null
    private var showPopup: ((GeckoSession) -> Unit)? = null

    var status = Status.LOADING
        private set(value) {
            field = value
            EventLog.setComponent(
                "uBlock Origin",
                listOfNotNull(version, value.name.lowercase()).joinToString(" "),
            )
            onStatusChanged?.invoke()
        }

    var onStatusChanged: (() -> Unit)? = null

    val version: String? get() = blocker?.metaData?.version

    var welcomeSeen: Boolean
        get() = prefs.getBoolean("welcome_seen", false)
        set(value) = prefs.edit().putBoolean("welcome_seen", value).apply()

    init {
        controller.setPromptDelegate(Prompts())
        controller.list().accept(
            { installed ->
                use(installed?.firstOrNull { it.id == BLOCKER_ID })
                updateIfDue()
            },
            { error ->
                Log.w(TAG, "No se pudieron leer las extensiones", error)
                use(null)
            },
        )
    }

    /** Llamar solo cuando el usuario haya aceptado instalarlo. */
    fun install(onResult: (Boolean) -> Unit) {
        status = Status.INSTALLING
        controller.install(BLOCKER_URL, WebExtensionController.INSTALLATION_METHOD_MANAGER).accept(
            { extension ->
                use(extension)
                onResult(extension != null)
            },
            { error ->
                Log.w(TAG, "No se pudo instalar uBlock Origin", error)
                use(null)
                onResult(false)
            },
        )
    }

    fun setEnabled(enabled: Boolean) {
        val extension = blocker ?: return
        val source = WebExtensionController.EnableSource.USER
        val change =
            if (enabled) controller.enable(extension, source)
            else controller.disable(extension, source)
        change.accept(
            { use(it ?: extension) },
            { error ->
                Log.w(TAG, "No se pudo cambiar el estado de uBlock Origin", error)
                use(extension)
            },
        )
    }

    /** Abre el panel de uBlock Origin para la página actual. */
    fun openPanel(show: (GeckoSession) -> Unit) {
        showPopup = show
        action?.click()
    }

    /**
     * Vuelve a pedir los datos de la extensión: los del arranque se leen antes de que esté
     * lista y todavía no incluyen la dirección de sus opciones.
     */
    fun openOptions(show: (GeckoSession) -> Unit, onUnavailable: () -> Unit) {
        controller.list().accept(
            { installed ->
                val url = installed?.firstOrNull { it.id == BLOCKER_ID }?.metaData?.optionsPageUrl
                if (url.isNullOrEmpty()) {
                    onUnavailable()
                } else {
                    val session = GeckoSession()
                    session.open(runtime)
                    show(session)
                    session.loadUri(url)
                }
            },
            { error ->
                Log.w(TAG, "No se pudieron abrir las opciones", error)
                onUnavailable()
            },
        )
    }

    private fun use(extension: WebExtension?) {
        blocker = extension
        if (extension == null) action = null else extension.setActionDelegate(Actions())
        status = when {
            extension == null -> Status.NOT_INSTALLED
            extension.metaData.enabled -> Status.ENABLED
            else -> Status.DISABLED
        }
    }

    private fun updateIfDue() {
        val extension = blocker ?: return
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("last_update_check", 0L) < UPDATE_INTERVAL_MS) return
        controller.update(extension).accept(
            { updated ->
                prefs.edit().putLong("last_update_check", now).apply()
                // Es nulo cuando no hay versión nueva.
                if (updated != null) use(updated)
            },
            { error -> Log.w(TAG, "No se pudo actualizar uBlock Origin", error) },
        )
    }

    private inner class Prompts : WebExtensionController.PromptDelegate {
        /** El diálogo propio ya pidió permiso; aquí solo se admite esa extensión. */
        override fun onInstallPromptRequest(
            extension: WebExtension,
            permissions: Array<String>,
            origins: Array<String>,
            dataCollectionPermissions: Array<String>,
        ): GeckoResult<WebExtension.PermissionPromptResponse> {
            val granted = extension.id == BLOCKER_ID
            return GeckoResult.fromValue(
                WebExtension.PermissionPromptResponse(granted, false, false),
            )
        }
    }

    private inner class Actions : WebExtension.ActionDelegate {
        override fun onBrowserAction(
            extension: WebExtension,
            session: GeckoSession?,
            action: WebExtension.Action,
        ) {
            this@Extensions.action = action
        }

        override fun onTogglePopup(extension: WebExtension, action: WebExtension.Action) = popup()

        override fun onOpenPopup(extension: WebExtension, action: WebExtension.Action) = popup()

        private fun popup(): GeckoResult<GeckoSession>? {
            // Sin petición del usuario no se abre ningún panel.
            val show = showPopup ?: return null
            showPopup = null
            val session = GeckoSession()
            session.open(runtime)
            show(session)
            return GeckoResult.fromValue(session)
        }
    }

    private companion object {
        const val TAG = "Sintony"
        const val BLOCKER_ID = "uBlock0@raymondhill.net"
        const val BLOCKER_URL =
            "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"
        const val UPDATE_INTERVAL_MS = 24 * 60 * 60 * 1000L
    }
}
