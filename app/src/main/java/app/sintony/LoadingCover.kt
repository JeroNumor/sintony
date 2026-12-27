package app.sintony

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

/**
 * Tapa la web mientras carga: sin ella se ven una pantalla en blanco y la página sin adaptar. Si
 * la carga falla, lo explica y permite volver a intentarlo.
 */
class LoadingCover(context: Context, onRetry: () -> Unit) : FrameLayout(context) {
    private val orange = ColorStateList.valueOf(context.getColor(R.color.brand_orange))
    private val ink = context.getColor(R.color.brand_ink)

    private val loading = FrameLayout(context).apply {
        contentDescription = "Cargando"
        val logo = ImageView(context).apply { setImageResource(R.drawable.logo) }
        addView(logo, LayoutParams(dp(240), dp(240), Gravity.CENTER))
        val progress = ProgressBar(context).apply { indeterminateTintList = orange }
        val below = LayoutParams(dp(32), dp(32), Gravity.CENTER).apply { topMargin = dp(280) }
        addView(progress, below)
    }

    private val failure = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(32), dp(32), dp(32), dp(32))
        // Los lectores de pantalla lo anuncian al aparecer.
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        addView(message("No se ha podido cargar Spotify", size = 20f, Color.WHITE))
        addView(message("Comprueba tu conexión a Internet.", size = 16f, Color.LTGRAY))
        val retry = Button(context).apply {
            text = "Reintentar"
            isAllCaps = false
            textSize = 16f
            setTextColor(ink)
            backgroundTintList = orange
            minHeight = dp(48)
            setPadding(dp(24), 0, dp(24), 0)
            setOnClickListener { onRetry() }
        }
        val spaced = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
        addView(retry, spaced.apply { topMargin = dp(16) })
    }

    init {
        setBackgroundColor(ink)
        // Las pulsaciones no deben llegar a la página que hay debajo.
        isClickable = true
        addView(loading, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        addView(failure, LayoutParams(MATCH_PARENT, MATCH_PARENT))
    }

    fun show(page: BrowserSession.Page, animate: Boolean = true) {
        animate().cancel()
        if (page == BrowserSession.Page.READY) {
            if (animate && visibility == VISIBLE) {
                animate().alpha(0f).setDuration(FADE_MS).withEndAction { visibility = GONE }
            } else {
                visibility = GONE
            }
            return
        }
        val failed = page == BrowserSession.Page.FAILED
        loading.visibility = if (failed) GONE else VISIBLE
        failure.visibility = if (failed) VISIBLE else GONE
        alpha = 1f
        visibility = VISIBLE
    }

    private fun message(value: String, size: Float, color: Int) = TextView(context).apply {
        text = value
        textSize = size
        gravity = Gravity.CENTER
        setTextColor(color)
        setPadding(0, 0, 0, dp(8))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val FADE_MS = 200L
    }
}
