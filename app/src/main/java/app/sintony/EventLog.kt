package app.sintony

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Future
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * Registro de lo que ocurre en la app, para investigar fallos. Está apagado hasta que el usuario
 * lo activa, no sale del móvil si nadie lo comparte y no guarda datos privados: solo admite
 * sucesos escritos en el código.
 */
object EventLog {
    private const val TAG = "Sintony"
    private const val LIMIT_BYTES = 1024 * 1024L
    private const val KEEP_DAYS = 7L
    private const val CRASH_WAIT_MS = 1_000L
    private const val EXITS = 10

    /** Margen para lo que la web anotó antes de poder comunicarse con la app. */
    private const val LATE_LIMIT_MS = 5 * 60 * 1000L

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var files: LogFiles
    private lateinit var system: SystemEvents

    /** Un solo hilo, que no existe mientras no haya nada que escribir. */
    private val worker = ThreadPoolExecutor(0, 1, 30, TimeUnit.SECONDS, LinkedBlockingQueue())

    /** Versiones de los componentes, para la cabecera. */
    private val components = java.util.concurrent.ConcurrentHashMap<String, String>()

    @Volatile
    var enabled = false
        private set

    var includeTitles: Boolean
        get() = prefs.getBoolean("titles", false)
        set(value) {
            prefs.edit().putBoolean("titles", value).apply()
            add("registro", "títulos y artistas", "incluidos" to value)
        }

    /** Lo usa la sesión para avisar a la página. */
    var onEnabledChanged: (() -> Unit)? = null

    /** Se puede llamar más de una vez, pero solo desde el proceso principal. */
    @Synchronized
    fun start(context: Context) {
        if (::context.isInitialized) return
        this.context = context
        prefs = context.getSharedPreferences("log", Context.MODE_PRIVATE)
        files = LogFiles(File(context.filesDir, "log"), LIMIT_BYTES)
        system = SystemEvents(context)
        enabled = prefs.getBoolean("enabled", false)
        if (!files.isEmpty) {
            run { files.dropBefore(LocalDate.now().minusDays(KEEP_DAYS).toString()) }
        }
        if (enabled) begin("arranque de la app")
    }

    fun setEnabled(value: Boolean) {
        if (value == enabled) return
        prefs.edit().putBoolean("enabled", value).apply()
        if (value) {
            enabled = true
            begin("registro activado")
        } else {
            add("registro", "registro desactivado")
            enabled = false
            system.stop()
            run { files.close() }
        }
        onEnabledChanged?.invoke()
    }

    private fun begin(reason: String) {
        add("registro", reason, "version" to BuildConfig.VERSION_NAME)
        addReboot()
        addPreviousExits()
        system.start()
    }

    fun add(category: String, text: String, vararg fields: Pair<String, Any?>) {
        if (enabled) write(System.currentTimeMillis(), LogEntry(category, text, fields.toList()))
    }

    /** Suceso de la página: solo se admite si está en la lista de [LogFormat]. */
    fun addFromWeb(name: String, at: Long, value: (String) -> Any?) {
        if (!enabled) return
        val entry = LogFormat.webEvent(name, value) ?: return
        val now = System.currentTimeMillis()
        write(if (at in now - LATE_LIMIT_MS..now) at else now, entry)
    }

    fun mark() = add("usuario", "===== FALLO MARCADO =====")

    /** Espera a que se escriba, porque la app está a punto de cerrarse. */
    fun addCrash(error: Throwable) {
        if (!enabled) return
        add("app", "error no controlado")
        val written = run {
            files.append(LogFormat.trace(error))
            files.sync()
        }
        runCatching { written.get(CRASH_WAIT_MS, TimeUnit.MILLISECONDS) }
    }

    fun setComponent(name: String, version: String) {
        if (components.put(name, version) != version) add("componentes", name, "version" to version)
    }

    private fun write(at: Long, entry: LogEntry) {
        run {
            files.append(LogFormat.line(at, ZoneId.systemDefault(), entry))
            // Los sucesos suelen llegar en grupo: basta con asegurar el último.
            if (worker.queue.isEmpty()) files.sync()
        }
    }

    private fun run(task: () -> Unit): Future<*> = worker.submit {
        // Un fallo del registro, como quedarse sin espacio, nunca debe afectar a la app.
        try {
            task()
        } catch (e: Exception) {
            Log.w(TAG, "Fallo en el registro", e)
        }
    }

    /** Escribe la cabecera y todo lo anotado en [target]. Falla si no se puede. */
    fun export(target: File): Future<File> = worker.submit<File> {
        target.parentFile?.mkdirs()
        target.outputStream().use { output ->
            output.write(header().toByteArray())
            files.copyTo(output)
        }
        target
    }

    /** Copia lista para compartir. Sustituye a las anteriores. */
    fun exportToShare(): Future<File> {
        val time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm"))
        run { sharedFolder().deleteRecursively() }
        return export(File(sharedFolder(), "Sintony-registro-$time.txt"))
    }

    fun clear() {
        run {
            files.clear()
            sharedFolder().deleteRecursively()
        }
        add("registro", "registro borrado")
    }

    private fun sharedFolder() = File(context.cacheDir, "shared")

    private fun header(): String {
        val power = context.getSystemService(PowerManager::class.java)
        val gecko = org.mozilla.geckoview.BuildConfig.MOZ_APP_VERSION
        val lines = listOf(
            "Sintony" to "${BuildConfig.VERSION_NAME} (${BuildConfig.BUILD_TYPE})",
            "GeckoView" to "$gecko ${org.mozilla.geckoview.BuildConfig.MOZ_APP_BUILDID}",
            *components.toSortedMap().toList().toTypedArray(),
            "Móvil" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            "Sin restricciones de batería" to
                if (power.isIgnoringBatteryOptimizations(context.packageName)) "sí" else "no",
            "Registro activado" to if (enabled) "sí" else "no",
        )
        return lines.joinToString("\n", "Registro de Sintony\n", "\n\n") { "${it.first}: ${it.second}" }
    }

    /** Avisa si el móvil se ha reiniciado desde la última vez que se anotó algo. */
    private fun addReboot() {
        val boots = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
        val last = prefs.getInt("boots", boots)
        prefs.edit().putInt("boots", boots).apply()
        if (boots == last) return
        val on = SystemClock.elapsedRealtime() / 1000
        add("sistema", "EL MÓVIL SE HA REINICIADO", "veces" to boots - last, "encendido_s" to on)
    }

    /** Batería, temperatura y memoria: anotarlas a menudo permite ver cómo iban antes de un fallo. */
    fun addPhoneState() {
        if (enabled) system.addPhoneState()
    }

    /** Android recuerda por qué terminaron los procesos de la app, también los del motor. */
    private fun addPreviousExits() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val since = prefs.getLong("last_exit", 0L)
        val exits = context.getSystemService(ActivityManager::class.java)
            .getHistoricalProcessExitReasons(null, 0, EXITS)
            .filter { it.timestamp > since }
            .sortedBy { it.timestamp }
        for (exit in exits) {
            // Los del motor son como «sandboxed_tab_disable_art_image_38».
            val process = exit.processName.substringAfter(':', "principal")
                .removePrefix("sandboxed_")
                .replace("_disable_art_image_", "")
            write(
                exit.timestamp,
                LogEntry(
                    "app",
                    "proceso terminado",
                    listOf(
                        "proceso" to process,
                        "motivo" to reason(exit.reason),
                        "codigo" to exit.status,
                        "importancia" to exit.importance,
                    ),
                ),
            )
        }
        exits.lastOrNull()?.let { prefs.edit().putLong("last_exit", it.timestamp).apply() }
    }

    private fun reason(code: Int): Any = when (code) {
        ApplicationExitInfo.REASON_EXIT_SELF -> "salida_propia"
        ApplicationExitInfo.REASON_SIGNALED -> "señal"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "falta_de_memoria"
        ApplicationExitInfo.REASON_CRASH -> "error_app"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "error_nativo"
        ApplicationExitInfo.REASON_ANR -> "no_responde"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "consumo_excesivo"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "cerrada_por_el_usuario"
        ApplicationExitInfo.REASON_USER_STOPPED -> "perfil_detenido"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "dependencia_cerrada"
        ApplicationExitInfo.REASON_FREEZER -> "congelador"
        ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "app_actualizada"
        ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE -> "app_desactivada"
        ApplicationExitInfo.REASON_OTHER -> "sistema"
        else -> code
    }
}
