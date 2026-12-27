package app.sintony

import android.util.Log
import org.json.JSONObject
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension

/** Instala la extensión propia que adapta la web al móvil y se comunica con ella. */
class MobileUi(
    private val runtime: GeckoRuntime,
    private val session: GeckoSession,
    private val onState: (State) -> Unit,
    private val onReady: () -> Unit,
    private val openSettings: () -> Unit,
) {
    enum class Repeat { OFF, ALL, ONE }

    /** Los modos son nulos cuando la página no los muestra. */
    data class State(
        val library: Boolean = false,
        val shuffle: Boolean? = null,
        val repeat: Repeat? = null,
    )

    private var port: WebExtension.Port? = null

    var state = State()
        private set(value) {
            if (field == value) return
            field = value
            onState(value)
        }

    /** Llama a [onFinished] siempre: sin adaptación, la web original sigue siendo útil. */
    fun install(onFinished: () -> Unit) {
        runtime.webExtensionController.ensureBuiltIn(LOCATION, ID).accept(
            { extension ->
                if (extension != null) {
                    session.webExtensionController.setMessageDelegate(extension, Messages(), APP)
                }
                onFinished()
            },
            { error ->
                Log.w(TAG, "No se pudo instalar la adaptación móvil", error)
                onFinished()
            },
        )
    }

    fun send(command: String) {
        port?.postMessage(JSONObject().put("command", command))
    }

    private inner class Messages : WebExtension.MessageDelegate {
        override fun onConnect(port: WebExtension.Port) {
            this@MobileUi.port = port
            port.setDelegate(Connection())
        }
    }

    private inner class Connection : WebExtension.PortDelegate {
        override fun onPortMessage(message: Any, port: WebExtension.Port) {
            val json = message as? JSONObject ?: return
            when (json.optString("type")) {
                "settings" -> openSettings()
                "ready" -> onReady()
                "log" -> Log.i(TAG, "Adaptación: ${json.optString("text")}")
                "state" -> state = State(
                    library = json.optBoolean("library"),
                    shuffle = json.opt("shuffle") as? Boolean,
                    repeat = when (json.optString("repeat")) {
                        "off" -> Repeat.OFF
                        "all" -> Repeat.ALL
                        "one" -> Repeat.ONE
                        else -> null
                    },
                )
            }
        }

        override fun onDisconnect(port: WebExtension.Port) {
            // Al recargar, la página nueva puede conectarse antes de que se cierre la vieja.
            if (this@MobileUi.port !== port) return
            this@MobileUi.port = null
            state = State()
        }
    }

    companion object {
        const val CLOSE_LIBRARY = "closeLibrary"
        const val SHUFFLE = "shuffle"
        const val REPEAT = "repeat"

        /** Pide a la página que vuelva a comunicar su estado. */
        const val SYNC = "sync"

        private const val TAG = "Sintony"
        private const val APP = "sintony"
        private const val ID = "mobile-ui@sintony.app"
        private const val LOCATION = "resource://android/assets/mobile-ui/"
    }
}
