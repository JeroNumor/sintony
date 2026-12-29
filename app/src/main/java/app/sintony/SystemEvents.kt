package app.sintony

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager

/** Anota lo que hace el móvil y puede afectar a la app. Solo escucha con el registro activado. */
class SystemEvents(private val context: Context) {
    private val power = context.getSystemService(PowerManager::class.java)
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private var listening = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> add("pantalla encendida")
                Intent.ACTION_SCREEN_OFF -> add("pantalla apagada")
                Intent.ACTION_POWER_CONNECTED -> add("cargador conectado")
                Intent.ACTION_POWER_DISCONNECTED -> add("cargador desconectado")
                PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED ->
                    add("reposo profundo", "activo" to power.isDeviceIdleMode)
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED ->
                    add("ahorro de batería", "activo" to power.isPowerSaveMode)
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        private var last: Pair<String, Boolean>? = null
        private var blocked = false

        // Llega a menudo, por ejemplo al variar la cobertura: solo interesan los cambios.
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val state = type(capabilities) to
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (state == last) return
            last = state
            add("red", "tipo" to state.first, "internet" to state.second)
        }

        override fun onLost(network: Network) {
            last = null
            add("sin red")
        }

        override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
            if (blocked == this.blocked) return
            this.blocked = blocked
            add("Android corta la red a la app", "activo" to blocked)
        }
    }

    private val thermalListener = PowerManager.OnThermalStatusChangedListener { status ->
        add("calentamiento", "nivel" to thermal(status))
    }

    fun addPhoneState() {
        // Android guarda la última lectura de la batería: no hace falta un receptor.
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        fun read(name: String) = battery?.getIntExtra(name, -1)?.takeIf { it >= 0 }
        val memory = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
        add(
            "móvil",
            "bateria" to read(BatteryManager.EXTRA_LEVEL),
            "grados" to read(BatteryManager.EXTRA_TEMPERATURE)?.let { it / 10 },
            "cargando" to read(BatteryManager.EXTRA_PLUGGED)?.let { it != 0 },
            "calentamiento" to thermal(power.currentThermalStatus),
            "memoria_libre_mb" to memory.availMem / BYTES_PER_MB,
            "memoria_baja" to memory.lowMemory,
        )
    }

    fun start() {
        if (listening) return
        listening = true
        add(
            "estado",
            "pantalla" to power.isInteractive,
            "ahorro" to power.isPowerSaveMode,
            "reposo" to power.isDeviceIdleMode,
        )
        // Son emisiones del sistema: no hace falta exponer el receptor.
        context.registerReceiver(
            receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            },
        )
        connectivity.registerDefaultNetworkCallback(
            networkCallback,
            Handler(Looper.getMainLooper()),
        )
        power.addThermalStatusListener(thermalListener)
        addPhoneState()
    }

    fun stop() {
        if (!listening) return
        listening = false
        context.unregisterReceiver(receiver)
        power.removeThermalStatusListener(thermalListener)
        connectivity.unregisterNetworkCallback(networkCallback)
    }

    private fun thermal(status: Int): Any = when (status) {
        PowerManager.THERMAL_STATUS_NONE -> "ninguno"
        PowerManager.THERMAL_STATUS_LIGHT -> "ligero"
        PowerManager.THERMAL_STATUS_MODERATE -> "moderado"
        PowerManager.THERMAL_STATUS_SEVERE -> "grave"
        PowerManager.THERMAL_STATUS_CRITICAL -> "crítico"
        PowerManager.THERMAL_STATUS_EMERGENCY -> "emergencia"
        PowerManager.THERMAL_STATUS_SHUTDOWN -> "apagado"
        else -> status
    }

    private fun type(capabilities: NetworkCapabilities) = when {
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "vpn"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "móvil"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "cable"
        else -> "otra"
    }

    private fun add(text: String, vararg fields: Pair<String, Any?>) =
        EventLog.add("sistema", text, *fields)

    private companion object {
        const val BYTES_PER_MB = 1024 * 1024L
    }
}
