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
    private val onBroken: () -> Unit,
    private val openSettings: () -> Unit,
) {
    enum class Repeat { OFF, ALL, ONE }

    /** Los modos son nulos cuando la página no los muestra. */
    data class State(
        /** Hay algo abierto por encima de la página: biblioteca, menú, reproductor completo. */
        val layer: Boolean = false,
        val shuffle: Boolean? = null,
        val repeat: Repeat? = null,
    )

    private var port: WebExtension.Port? = null

    var state = State()
        private set(value) {
            if (field == value) return
            field = value
            EventLog.add(
                "página",
                "controles",
                "capa" to value.layer,
                "aleatorio" to value.shuffle,
                "bucle" to value.repeat,
            )
            onState(value)
        }

    /** Llama a [onFinished] siempre: sin adaptación, la web original sigue siendo útil. */
    fun install(onFinished: () -> Unit) {
        runtime.webExtensionController.ensureBuiltIn(LOCATION, ID).accept(
            { extension ->
                if (extension != null) {
                    EventLog.setComponent("Adaptación", extension.metaData.version)
                    session.webExtensionController.setMessageDelegate(extension, Messages(), APP)
                }
                onFinished()
            },
            { error ->
                Log.w(TAG, "No se pudo instalar la adaptación móvil", error)
                EventLog.add("página", "no se instala la adaptación")
                onFinished()
            },
        )
    }

    fun send(command: String) {
        port?.postMessage(JSONObject().put("command", command))
    }

    /** La página solo recoge sucesos si el registro está activado. */
    fun sendLogState() {
        port?.postMessage(
            JSONObject().put("command", "log").put("enabled", EventLog.enabled),
        )
    }

    private inner class Messages : WebExtension.MessageDelegate {
        override fun onConnect(port: WebExtension.Port) {
            this@MobileUi.port = port
            // Lo que dijera la página anterior ya no vale.
            state = State()
            port.setDelegate(Connection())
            EventLog.add("página", "adaptación conectada")
            sendLogState()
        }
    }

    private inner class Connection : WebExtension.PortDelegate {
        override fun onPortMessage(message: Any, port: WebExtension.Port) {
            val json = message as? JSONObject ?: return
            when (json.optString("type")) {
                "settings" -> openSettings()
                "ready" -> onReady()
                "broken" -> onBroken()
                "log" -> Log.i(TAG, "Adaptación: ${json.optString("text")}")
                "event" -> EventLog.addFromWeb(json.optString("name"), json.optLong("at"), json::opt)
                "state" -> state = State(
                    layer = json.optBoolean("layer"),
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
            EventLog.add("página", "adaptación desconectada")
            state = State()
        }
    }

    companion object {
        const val BACK = "back"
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
