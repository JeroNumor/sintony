package app.sintony

import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

/**
 * Guarda el registro en dos archivos: al llenarse el actual pasa a ser el anterior, que se pierde.
 * Debe usarse siempre desde el mismo hilo.
 */
class LogFiles(private val folder: File, private val limitBytes: Long) {
    private val current = File(folder, "current.txt")
    private val previous = File(folder, "previous.txt")
    private var output: FileOutputStream? = null
    private var size = 0L

    val isEmpty get() = current.length() == 0L && previous.length() == 0L

    /** Sin búfer: lo escrito sobrevive aunque Android cierre la app justo después. */
    fun append(line: String) {
        val bytes = (line + "\n").toByteArray()
        val stream = output ?: open()
        if (size > 0 && size + bytes.size > limitBytes) {
            rotate()
            open().write(bytes)
        } else {
            stream.write(bytes)
        }
        size += bytes.size
    }

    /** Lo lleva al almacenamiento, para que sobreviva también a un reinicio del móvil. */
    fun sync() {
        output?.fd?.sync()
    }

    private fun open(): FileOutputStream {
        folder.mkdirs()
        size = current.length()
        return FileOutputStream(current, true).also { output = it }
    }

    private fun rotate() {
        sync()
        close()
        previous.delete()
        current.renameTo(previous)
    }

    fun close() {
        output?.close()
        output = null
    }

    fun copyTo(target: OutputStream) {
        for (file in listOf(previous, current)) {
            if (file.exists()) file.inputStream().use { it.copyTo(target) }
        }
    }

    /** Borra lo anterior a [date], con el formato de fecha de las líneas: 2026-12-29. */
    fun dropBefore(date: String) {
        close()
        for (file in listOf(previous, current)) {
            if (!file.exists()) continue
            val lines = file.readLines()
            // Las líneas sin fecha pertenecen al suceso anterior.
            val first = lines.indexOfFirst { DATED.containsMatchIn(it) && it.take(10) >= date }
            when {
                first < 0 -> file.delete()
                first > 0 -> file.writeText(lines.drop(first).joinToString("\n", postfix = "\n"))
            }
        }
    }

    fun clear() {
        close()
        previous.delete()
        current.delete()
    }

    private companion object {
        val DATED = Regex("""^\d{4}-\d{2}-\d{2} """)
    }
}
