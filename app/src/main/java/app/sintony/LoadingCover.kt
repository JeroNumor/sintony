package app.sintony

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar

/** Tapa la web mientras carga: sin ella se ven una pantalla en blanco y la página sin adaptar. */
class LoadingCover(context: Context) : FrameLayout(context) {
    init {
        setBackgroundColor(context.getColor(R.color.brand_ink))
        contentDescription = "Cargando"
        // Las pulsaciones no deben llegar a la página que hay debajo.
        isClickable = true

        val logo = ImageView(context).apply { setImageResource(R.drawable.logo) }
        addView(logo, LayoutParams(dp(240), dp(240), Gravity.CENTER))

        val progress = ProgressBar(context).apply {
            indeterminateTintList = ColorStateList.valueOf(context.getColor(R.color.brand_orange))
        }
        val below = LayoutParams(dp(32), dp(32), Gravity.CENTER).apply { topMargin = dp(280) }
        addView(progress, below)
    }

    fun show(visible: Boolean) {
        animate().cancel()
        if (visible) {
            alpha = 1f
            visibility = VISIBLE
        } else if (visibility == VISIBLE) {
            animate().alpha(0f).setDuration(FADE_MS).withEndAction { visibility = GONE }
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val FADE_MS = 200L
    }
}
