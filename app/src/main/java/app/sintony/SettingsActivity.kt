package app.sintony

import android.app.AlertDialog
import android.app.Dialog
import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.FileProvider
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import java.io.File
import kotlin.concurrent.thread

class SettingsActivity : ComponentActivity() {
    private lateinit var blockerSwitch: Switch
    private lateinit var statusText: TextView
    private lateinit var panelButton: Button
    private lateinit var optionsButton: Button
    private lateinit var logSwitch: Switch
    private lateinit var titlesSwitch: Switch
    private lateinit var markButton: Button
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
            (listOf(blockerSwitch, statusText, panelButton, optionsButton) + logSection()).forEach {
                addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }
        }
        val scroll = ScrollView(this).apply { addView(content) }
        setContentView(scroll)
        scroll.keepClearOfSystemBars(extra = dp(24))
    }

    private fun logSection(): List<View> {
        logSwitch = Switch(this).apply {
            text = "Registro de fallos"
            textSize = 18f
            minHeight = dp(48)
        }
        titlesSwitch = Switch(this).apply {
            text = "Incluir títulos y artistas"
            minHeight = dp(48)
        }
        markButton = Button(this).apply {
            text = "Marcar fallo"
            setOnClickListener { MarkActivity.mark(this@SettingsActivity) }
        }
        return listOf(
            // Separa las dos secciones.
            Space(this).apply { minimumHeight = dp(32) },
            logSwitch,
            TextView(this).apply { text = LOG_EXPLANATION },
            titlesSwitch,
            markButton,
            Button(this).apply {
                text = "Compartir registro"
                setOnClickListener { shareLog() }
            },
            Button(this).apply {
                text = "Borrar registro"
                setOnClickListener { confirmClearLog() }
            },
        )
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
        renderLog()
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

    private fun renderLog() {
        val enabled = EventLog.enabled
        logSwitch.setOnCheckedChangeListener(null)
        logSwitch.isChecked = enabled
        logSwitch.setOnCheckedChangeListener { _, checked ->
            EventLog.setEnabled(checked)
            Shortcuts.publish(this)
            renderLog()
        }
        titlesSwitch.setOnCheckedChangeListener(null)
        titlesSwitch.isChecked = EventLog.includeTitles
        titlesSwitch.isEnabled = enabled
        titlesSwitch.setOnCheckedChangeListener { _, checked -> EventLog.includeTitles = checked }
        markButton.isEnabled = enabled
    }

    private fun shareLog() {
        val export = EventLog.exportToShare()
        // Es una copia de 2 MB como mucho, pero puede esperar a lo que se esté escribiendo.
        thread {
            val file = runCatching { export.get() }.getOrNull()
            runOnUiThread {
                when {
                    isFinishing || isDestroyed -> Unit
                    file == null -> toast("No se pudo preparar el registro.")
                    else -> share(file)
                }
            }
        }
    }

    private fun share(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            // Android concede el permiso de lectura a la app elegida a partir de aquí.
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, "Compartir registro"))
    }

    private fun confirmClearLog() {
        AlertDialog.Builder(this)
            .setTitle("¿Borrar el registro?")
            .setMessage("Se perderá todo lo anotado hasta ahora.")
            .setPositiveButton("Borrar") { _, _ ->
                EventLog.clear()
                toast("Registro borrado")
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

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
        session.promptDelegate = PagePrompts(this)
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

    private companion object {
        const val LOG_EXPLANATION =
            "Anota lo que ocurre en la app para poder investigar un fallo: reproducción, " +
                "descargas, conexión y estado del móvil. Se guarda solo en este móvil, un máximo " +
                "de 7 días, y no se envía a nadie si no lo compartes. No incluye tu cuenta, " +
                "contraseñas, cookies ni direcciones."
    }
}
