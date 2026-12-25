package app.sintonia

import android.app.Application
import org.mozilla.geckoview.GeckoRuntime

class App : Application() {
    /**
     * Perezoso a propósito: Gecko arranca procesos hijos que también crean esta clase,
     * y el motor solo debe iniciarse en el proceso principal.
     */
    private val runtime: GeckoRuntime by lazy { GeckoRuntime.create(this) }

    val extensions: Extensions by lazy { Extensions(this, runtime) }

    /** Vive fuera de la actividad para que cerrarla no corte el audio. */
    val browser: BrowserSession by lazy { BrowserSession(this, runtime) }
}
