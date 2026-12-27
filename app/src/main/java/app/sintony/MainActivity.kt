package app.sintony

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.mozilla.geckoview.GeckoView

class MainActivity : ComponentActivity() {
    private lateinit var geckoView: GeckoView

    private val browser get() = (application as App).browser
    private val extensions get() = (application as App).extensions

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        geckoView = GeckoView(this)
        val container = FrameLayout(this).apply { addView(geckoView) }
        // La tapa ocupa toda la ventana, como el icono de arranque, para quedar alineada con él.
        val cover = LoadingCover(this, onRetry = browser::retry)
        setContentView(
            FrameLayout(this).apply {
                addView(container)
                addView(cover)
            },
        )
        container.keepClearOfSystemBars()
        geckoView.coverUntilFirstPaint(getColor(R.color.brand_ink))
        geckoView.setSession(browser.session)

        val goBack = object : OnBackPressedCallback(browser.handlesBack) {
            override fun handleOnBackPressed() = browser.goBack()
        }
        onBackPressedDispatcher.addCallback(this, goBack)
        browser.onHandlesBackChanged = { goBack.isEnabled = it }
        browser.onReopened = {
            geckoView.releaseSession()
            geckoView.setSession(browser.session)
        }

        cover.show(browser.page, animate = false)
        browser.onPageChanged = { cover.show(it) }

        publishSettingsShortcut()
        if (!extensions.welcomeSeen) offerBlocker()
    }

    private fun offerBlocker() {
        BlockerPrompt.show(this, extensions) { installed ->
            if (installed) {
                browser.onBlockerInstalled()
            } else {
                Toast.makeText(this, BlockerPrompt.FAILED, Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Acceso a Ajustes manteniendo pulsado el icono; funciona aunque falle la barra. */
    private fun publishSettingsShortcut() {
        val open = Intent(this, SettingsActivity::class.java).setAction(Intent.ACTION_VIEW)
        val shortcut = ShortcutInfo.Builder(this, "settings")
            .setShortLabel("Ajustes")
            .setIcon(Icon.createWithResource(this, android.R.drawable.ic_menu_preferences))
            .setIntents(arrayOf(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN), open))
            .build()
        getSystemService(ShortcutManager::class.java).dynamicShortcuts = listOf(shortcut)
    }

    override fun onDestroy() {
        browser.onHandlesBackChanged = null
        browser.onReopened = null
        browser.onPageChanged = null
        // Suelta la vista sin cerrar la sesión.
        geckoView.releaseSession()
        super.onDestroy()
    }
}

/**
 * Aparta el contenido de las barras del sistema, con [extra] píxeles más por cada lado.
 * Debe aplicarse a un contenedor, nunca a GeckoView: allí movería la imagen, pero no las
 * coordenadas táctiles, y las pulsaciones caerían desplazadas.
 */
internal fun View.keepClearOfSystemBars(extra: Int = 0) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime(),
        )
        view.setPadding(
            bars.left + extra,
            bars.top + extra,
            bars.right + extra,
            bars.bottom + extra,
        )
        WindowInsetsCompat.CONSUMED
    }
}
