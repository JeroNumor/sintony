package app.sintony

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder

/**
 * Arranca por adelantado el proceso del motor que gestiona el DRM. Si no, empieza cuando la web
 * lo pide, y la página se queda congelada cerca de medio segundo hasta que está listo.
 */
class MediaWarmup(private val context: Context) {
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) = Unit

        override fun onServiceDisconnected(name: ComponentName) = Unit
    }
    private var bound = false

    fun start() {
        if (bound) return
        // Si el motor cambia de nombre el servicio, solo se pierde la ventaja.
        context.bindService(
            Intent().setClassName(context, SERVICE),
            connection,
            Context.BIND_AUTO_CREATE,
        )
        // Android pide soltar la conexión aunque no se haya encontrado el servicio.
        bound = true
    }

    /** Para entonces ya lo usa el motor, que decide cuándo cerrarlo. */
    fun stop() {
        if (!bound) return
        bound = false
        context.unbindService(connection)
    }

    private companion object {
        const val SERVICE = "org.mozilla.gecko.media.MediaManager"
    }
}
