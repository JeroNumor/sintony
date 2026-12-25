package app.sintonia

import android.app.Activity
import android.app.AlertDialog

/** Pide permiso para instalar uBlock Origin explicando qué hace y qué riesgo tiene. */
object BlockerPrompt {
    const val FAILED = "No se pudo instalar uBlock Origin. Comprueba la conexión."

    private const val MESSAGE =
        "uBlock Origin es un bloqueador libre de anuncios y rastreadores. Se descarga de la " +
            "web de complementos de Mozilla y podrá leer y modificar las páginas que abras " +
            "en esta app.\n\n" +
            "No garantiza que desaparezcan todos los anuncios; los de audio pueden seguir " +
            "sonando.\n\n" +
            "Bloquear anuncios incumple las normas de Spotify y podría afectar a tu cuenta. " +
            "Puedes desactivarlo cuando quieras en Ajustes."

    fun show(
        activity: Activity,
        extensions: Extensions,
        onDeclined: () -> Unit = {},
        onResult: (Boolean) -> Unit,
    ) {
        AlertDialog.Builder(activity)
            .setTitle("¿Instalar uBlock Origin?")
            .setMessage(MESSAGE)
            .setPositiveButton("Instalar") { _, _ ->
                extensions.welcomeSeen = true
                extensions.install(onResult)
            }
            .setNegativeButton("Ahora no") { _, _ ->
                extensions.welcomeSeen = true
                onDeclined()
            }
            .setOnCancelListener { onDeclined() }
            .show()
    }
}
