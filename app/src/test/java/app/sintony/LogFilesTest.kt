package app.sintony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File

class LogFilesTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private val folder get() = File(temporary.root, "log")

    private fun LogFiles.text() = ByteArrayOutputStream().also(::copyTo).toString("UTF-8")

    @Test
    fun `no crea nada hasta que se escribe`() {
        assertTrue(LogFiles(folder, 100).isEmpty)
        assertFalse(folder.exists())
    }

    @Test
    fun `continua el archivo al volver a abrir la app`() {
        LogFiles(folder, 100).append("uno")
        val files = LogFiles(folder, 100)
        files.append("dos")
        assertEquals("uno\ndos\n", files.text())
    }

    @Test
    fun `no supera el limite y conserva lo ultimo en orden`() {
        val files = LogFiles(folder, 100)
        repeat(200) { files.append("linea $it") }
        val lines = files.text().lines().filter { it.isNotEmpty() }
        assertTrue(files.text().length <= 200)
        assertEquals("linea 199", lines.last())
        assertEquals(lines.map { it.substringAfter(' ').toInt() }.sorted(), lines.map { it.substringAfter(' ').toInt() })
    }

    @Test
    fun `el limite se respeta tambien al reabrir`() {
        LogFiles(folder, 100).append("x".repeat(95))
        val files = LogFiles(folder, 100)
        files.append("y".repeat(20))
        assertTrue(File(folder, "current.txt").length() <= 100)
        assertTrue(files.text().contains("y"))
    }

    @Test
    fun `caduca lo antiguo con sus lineas sin fecha`() {
        val files = LogFiles(folder, 1000)
        listOf("2026-12-01 a", "    en x", "2026-12-20 b", "    en y", "2026-12-21 c").forEach(files::append)
        files.dropBefore("2026-12-20")
        files.append("2026-12-22 d")
        assertEquals("2026-12-20 b\n    en y\n2026-12-21 c\n2026-12-22 d\n", files.text())
        files.dropBefore("2027-01-01")
        assertTrue(files.isEmpty)
    }

    @Test
    fun `se puede borrar y seguir`() {
        val files = LogFiles(folder, 100)
        files.append("uno")
        files.clear()
        assertTrue(files.isEmpty)
        files.append("dos")
        assertEquals("dos\n", files.text())
    }
}
