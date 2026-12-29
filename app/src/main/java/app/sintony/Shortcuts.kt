package app.sintony

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon

/** Accesos que aparecen al mantener pulsado el icono de la app. */
object Shortcuts {
    fun publish(context: Context) {
        val home = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN)
        // Funciona aunque falle la barra de la página.
        val settings = shortcut(
            context,
            "settings",
            "Ajustes",
            android.R.drawable.ic_menu_preferences,
            home,
            view(context, SettingsActivity::class.java),
        )
        val mark = shortcut(
            context,
            "mark",
            "Marcar fallo",
            android.R.drawable.ic_dialog_alert,
            view(context, MarkActivity::class.java),
        )
        context.getSystemService(ShortcutManager::class.java).dynamicShortcuts =
            if (EventLog.enabled) listOf(settings, mark) else listOf(settings)
    }

    private fun view(context: Context, activity: Class<*>) =
        Intent(context, activity).setAction(Intent.ACTION_VIEW)

    private fun shortcut(
        context: Context,
        id: String,
        label: String,
        icon: Int,
        vararg intents: Intent,
    ) = ShortcutInfo.Builder(context, id)
        .setShortLabel(label)
        .setIcon(Icon.createWithResource(context, icon))
        .setIntents(intents)
        .build()
}
