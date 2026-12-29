package app.sintony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class LogFormatTest {
    private val zone = ZoneId.of("Europe/Madrid")

    private fun line(vararg fields: Pair<String, Any?>) =
        LogFormat.line(1_798_550_103_120L, zone, LogEntry("audio", "suena", fields.toList()))

    @Test
    fun `una linea lleva fecha, categoria, texto y campos`() {
        assertEquals(
            "2026-12-29 14:15:03.120 +0100  audio  suena ms=8000 activo=sí bucle=all",
            line("ms" to 8000, "activo" to true, "nulo" to null, "bucle" to MobileUi.Repeat.ALL),
        )
    }

    @Test
    fun `se eliminan los datos privados`() {
        val secrets = listOf(
            "https://audio-fa.scdn.co/audio/abc?token=1",
            "spotify:track:4uLU6hMCjMI75M1A2tKUQC",
            "www.ejemplo.com/ruta",
            "persona@ejemplo.com",
            "192.168.1.20",
            "sp_dc=AQBx7f_0dQ9kLmNopQrStUvWx",
            "Bearer BQDx81kf93jfkslA02kdlsPQ",
            "4uLU6hMCjMI75M1A2tKUQC",
            "123e4567-e89b-12d3-a456-426614174000",
        )
        for (secret in secrets) {
            val sensitive = secret.substringAfter("Bearer ").substringAfter("sp_dc=")
            assertFalse(secret, line("dato" to secret).contains(sensitive))
            val text = LogFormat.line(0, zone, LogEntry("app", "x $secret y", emptyList()))
            assertFalse(secret, text.contains(sensitive))
        }
    }

    @Test
    fun `los textos y versiones normales se conservan`() {
        for (text in listOf("cerrada_por_el_usuario", "0.1.8", "1.78.2 enabled", "\"Rapapá\"")) {
            assertEquals(text, LogFormat.redact(text))
        }
    }

    @Test
    fun `un titulo no puede falsear lineas`() {
        assertEquals("\"a b c\"", LogFormat.freeText("a\n\"b\"\u2028c"))
        assertEquals(102, LogFormat.freeText("ñ".repeat(500))?.length)
        assertNull(LogFormat.freeText(" \n "))
    }

    @Test
    fun `el error se guarda sin su mensaje`() {
        val error = IllegalStateException("clave secreta", RuntimeException("otra clave"))
        val trace = LogFormat.trace(error)
        assertTrue(trace.contains("java.lang.IllegalStateException"))
        assertTrue(trace.contains("causa: java.lang.RuntimeException"))
        assertTrue(trace.contains("LogFormatTest"))
        assertFalse(trace.contains("clave"))
    }

    @Test
    fun `de la web solo se admiten sucesos conocidos`() {
        assertNull(LogFormat.webEvent("cookies") { 1 })
        assertNull(LogFormat.webEvent("") { 1 })
    }

    @Test
    fun `de la web solo se admiten numeros y si o no`() {
        val values = mapOf(
            "id" to 3,
            "intento" to "texto de la web",
            "estado" to Double.NaN,
            "bytes" to 12.7,
            "ms" to listOf(1),
            "url" to 5,
        )
        val entry = LogFormat.webEvent("download.done", values::get)!!
        assertEquals(listOf("id" to 3L, "bytes" to 12L), entry.fields)
    }
}
