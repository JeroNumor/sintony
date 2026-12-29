package app.sintony

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.Toast

/** Marca un fallo desde el icono de la app, sin llegar a abrirla. */
class MarkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mark(this)
        finish()
    }

    companion object {
        fun mark(context: Context) {
            EventLog.mark()
            // El acceso puede seguir en la pantalla de inicio con el registro ya apagado.
            val text =
                if (EventLog.enabled) "Fallo marcado en el registro"
                else "El registro está desactivado"
            Toast.makeText(context.applicationContext, text, Toast.LENGTH_SHORT).show()
        }
    }
}
