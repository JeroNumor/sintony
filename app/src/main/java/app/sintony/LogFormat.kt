package app.sintony

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Un suceso del registro. Los nulos de [fields] no se escriben. */
class LogEntry(val category: String, val text: String, val fields: List<Pair<String, Any?>>)

/** Da forma a las líneas del registro y evita que contengan datos privados. */
object LogFormat {
    private val TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS xx")
    private const val FREE_TEXT_LIMIT = 100
    private const val FRAME_LIMIT = 30

    private const val REMOVED = "[eliminado]"

    /** Segunda barrera: el código que anota ya no debe pasar nada de esto. */
    private val PRIVATE = listOf(
        Regex("""\b[a-zA-Z][\w+.-]*:(//|[\w-]+:)\S+"""),
        Regex("""\bwww\.\S+"""),
        Regex("""\S+@\S+\.\S+"""),
        Regex("""\b\d{1,3}(\.\d{1,3}){3}\b"""),
        // Claves e identificadores: largos y con cifras, o tan largos que no pueden ser palabras.
        Regex("""(?=[\w+/=-]*\d)[\w+/=-]{20,}|[\w+/=-]{40,}"""),
    )

    fun line(at: Long, zone: ZoneId, entry: LogEntry): String {
        val time = TIME.format(Instant.ofEpochMilli(at).atZone(zone))
        val fields = entry.fields.filter { it.second != null }
            // El nombre va aparte para que el filtro no lo una al valor.
            .joinToString("") { (name, value) -> " $name=${redact(show(value))}" }
        return "$time  ${entry.category}  ${redact(entry.text)}$fields"
    }

    private fun show(value: Any?): String = when (value) {
        true -> "sí"
        false -> "no"
        is Enum<*> -> value.name.lowercase()
        else -> value.toString()
    }

    fun redact(text: String): String =
        PRIVATE.fold(text) { result, pattern -> pattern.replace(result, REMOVED) }

    /** Para los títulos, el único texto que no sale del propio código. */
    fun freeText(text: String?): String? = text
        ?.replace(Regex("""[\p{Cntrl}\p{Cf}\u2028\u2029"]+"""), " ")
        ?.trim()
        ?.take(FREE_TEXT_LIMIT)
        ?.takeIf { it.isNotEmpty() }
        ?.let { "\"$it\"" }

    /** Tipo y lugar del error. El mensaje se omite: puede incluir direcciones o contenido. */
    fun trace(error: Throwable): String = buildString {
        val seen = mutableSetOf<Throwable>()
        var current: Throwable? = error
        while (current != null && seen.add(current)) {
            append(if (seen.size == 1) "    " else "    causa: ")
            append(current.javaClass.name).append('\n')
            current.stackTrace.take(FRAME_LIMIT).forEach { append("      en ").append(it).append('\n') }
            current = current.cause
        }
    }.trimEnd()

    private class WebEvent(val category: String, val text: String, vararg val fields: String)

    private val MEDIA = arrayOf("id", "posicion_ms", "duracion_ms", "datos", "red")

    /** Todo lo que puede anotar la web. Sus campos solo admiten números y sí o no. */
    private val WEB_EVENTS = mapOf(
        "socket.open" to WebEvent("conexión", "canal de órdenes abierto"),
        "socket.close" to WebEvent("conexión", "canal de órdenes cerrado", "codigo", "limpio"),
        "socket.announce" to WebEvent("conexión", "se avisa a la web de que hay Internet"),
        "net.online" to WebEvent("conexión", "la web detecta Internet"),
        "net.offline" to WebEvent("conexión", "la web pierde Internet"),
        "download.start" to WebEvent("descarga", "empieza", "id", "intento"),
        "download.done" to
            WebEvent("descarga", "completa", "id", "intento", "estado", "bytes", "ms"),
        "download.status" to WebEvent("descarga", "rechazada", "id", "intento", "estado", "ms"),
        "download.stalled" to
            WebEvent("descarga", "colgada", "id", "intento", "espera_ms", "bytes", "ms"),
        "download.cancelled" to WebEvent("descarga", "cancelada por la web", "id", "bytes", "ms"),
        "download.error" to WebEvent("descarga", "error de red", "id", "intento", "bytes", "ms"),
        "download.given_up" to WebEvent("descarga", "sin más intentos", "id"),
        "media.play" to WebEvent("reproductor", "la web pide reproducir", *MEDIA),
        "media.rejected" to WebEvent("reproductor", "reproducción rechazada", *MEDIA),
        "media.playing" to WebEvent("reproductor", "suena", *MEDIA),
        "media.pause" to WebEvent("reproductor", "en pausa", *MEDIA),
        "media.waiting" to WebEvent("reproductor", "espera datos", *MEDIA),
        "media.stalled" to WebEvent("reproductor", "no llegan datos", *MEDIA),
        "media.ended" to WebEvent("reproductor", "termina", *MEDIA),
        "media.emptied" to WebEvent("reproductor", "se vacía", *MEDIA),
        "media.error" to WebEvent("reproductor", "error", *MEDIA, "codigo"),
        "media.restart" to WebEvent("reproductor", "se reinicia el decodificador", *MEDIA),
        "ui.missing" to WebEvent("página", "faltan elementos para adaptarla", "total", "primero"),
        "ui.applied" to WebEvent("página", "adaptación aplicada"),
        "ui.part" to WebEvent("página", "falla una parte de la adaptación"),
    )

    /** La página no es de fiar: devuelve nulo si el suceso no está en la lista. */
    fun webEvent(name: String, value: (String) -> Any?): LogEntry? {
        val event = WEB_EVENTS[name] ?: return null
        val fields = event.fields.mapNotNull { field ->
            when (val found = value(field)) {
                is Boolean -> field to found
                is Number -> found.toDouble().takeIf { it.isFinite() }?.let { field to it.toLong() }
                else -> null
            }
        }
        return LogEntry(event.category, event.text, fields)
    }
}
