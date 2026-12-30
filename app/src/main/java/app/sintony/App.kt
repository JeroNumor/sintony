package app.sintony

import android.app.Application
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

class App : Application() {
    /**
     * Perezoso a propósito: Gecko arranca procesos hijos que también crean esta clase,
     * y el motor solo debe iniciarse en el proceso principal.
     */
    private val runtime: GeckoRuntime by lazy {
        // Solo la versión de desarrollo se puede inspeccionar desde el ordenador.
        val settings = GeckoRuntimeSettings.Builder()
            .remoteDebuggingEnabled(BuildConfig.DEBUG)
            .build()
        GeckoRuntime.create(this, settings)
    }

    override fun onCreate() {
        super.onCreate()
        // Los procesos hijos del motor no escriben en el registro.
        if (getProcessName() != packageName) return
        EventLog.start(this)
        val system = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            EventLog.addCrash(error)
            system?.uncaughtException(thread, error)
        }
    }

    val extensions: Extensions by lazy { Extensions(this, runtime) }

    /** Vive fuera de la actividad para que cerrarla no corte el audio. */
    val browser: BrowserSession by lazy { BrowserSession(this, runtime) }
}
