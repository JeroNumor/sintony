package app.sintony

import android.app.Dialog
import android.os.Bundle
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

class SettingsActivity : ComponentActivity() {
    private lateinit var blockerSwitch: Switch
    private lateinit var statusText: TextView
    private lateinit var panelButton: Button
    private lateinit var optionsButton: Button
    private var dialog: Dialog? = null

    private val extensions get() = (application as App).extensions

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Ajustes"

        blockerSwitch = Switch(this).apply {
            text = "uBlock Origin"
            textSize = 18f
            minHeight = dp(48)
        }
        statusText = TextView(this)
        panelButton = Button(this).apply {
            text = "Abrir el panel"
            setOnClickListener { extensions.openPanel(::showSession) }
        }
        optionsButton = Button(this).apply {
            text = "Listas y opciones"
            setOnClickListener { extensions.openOptions(::showSession, ::optionsUnavailable) }
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            listOf(blockerSwitch, statusText, panelButton, optionsButton).forEach {
                addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }
        }
        setContentView(content)
        content.keepClearOfSystemBars(extra = dp(24))
    }

    override fun onStart() {
        super.onStart()
        extensions.onStatusChanged = ::render
        render()
    }

    override fun onStop() {
        extensions.onStatusChanged = null
        super.onStop()
    }

    override fun onDestroy() {
        dialog?.dismiss()
        super.onDestroy()
    }

    private fun render() {
        val status = extensions.status
        val enabled = status == Extensions.Status.ENABLED
        val installed = enabled || status == Extensions.Status.DISABLED

        // Se quita el oyente para que reflejar el estado no cuente como una pulsación.
        blockerSwitch.setOnCheckedChangeListener(null)
        blockerSwitch.isChecked = enabled || status == Extensions.Status.INSTALLING
        blockerSwitch.isEnabled = installed || status == Extensions.Status.NOT_INSTALLED
        blockerSwitch.setOnCheckedChangeListener { _, checked ->
            if (installed) extensions.setEnabled(checked) else offerBlocker()
        }

        panelButton.isEnabled = enabled
        optionsButton.isEnabled = enabled
        statusText.text = when (status) {
            Extensions.Status.LOADING -> "Comprobando…"
            Extensions.Status.NOT_INSTALLED -> "No instalado"
            Extensions.Status.INSTALLING -> "Descargando…"
            Extensions.Status.ENABLED -> "Activado, versión ${extensions.version}"
            Extensions.Status.DISABLED -> "Desactivado, versión ${extensions.version}"
        }
    }

    private fun offerBlocker() {
        BlockerPrompt.show(this, extensions, onDeclined = ::render) { installed ->
            if (installed) {
                (application as App).browser.onBlockerInstalled()
            } else {
                Toast.makeText(this, BlockerPrompt.FAILED, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun optionsUnavailable() {
        Toast.makeText(this, "uBlock Origin aún no está listo. Prueba otra vez.", Toast.LENGTH_LONG)
            .show()
    }

    private fun showSession(session: GeckoSession) {
        // La petición es asíncrona: la pantalla puede haberse cerrado entretanto.
        if (isFinishing || isDestroyed) {
            session.close()
            return
        }
        val view = GeckoView(this).apply { setSession(session) }
        val container = FrameLayout(this).apply {
            addView(view)
            keepClearOfSystemBars(extra = dp(12))
        }
        dialog?.dismiss()
        dialog = Dialog(this, android.R.style.Theme_Material_NoActionBar).apply {
            setContentView(container)
            setOnDismissListener {
                view.releaseSession()
                session.close()
            }
            show()
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
