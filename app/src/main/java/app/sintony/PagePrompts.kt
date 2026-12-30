package app.sintony

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.PromptDelegate
import org.mozilla.geckoview.GeckoSession.PromptDelegate.AlertPrompt
import org.mozilla.geckoview.GeckoSession.PromptDelegate.BasePrompt
import org.mozilla.geckoview.GeckoSession.PromptDelegate.ButtonPrompt
import org.mozilla.geckoview.GeckoSession.PromptDelegate.ChoicePrompt
import org.mozilla.geckoview.GeckoSession.PromptDelegate.PromptResponse

/**
 * Muestra las listas desplegables, los avisos y las confirmaciones de las páginas. El motor no los
 * dibuja: se los pide a la app y, si nadie responde, es como si no se hubieran tocado.
 */
class PagePrompts(private val activity: Activity) : PromptDelegate {
    override fun onChoicePrompt(
        session: GeckoSession,
        prompt: ChoicePrompt,
    ): GeckoResult<PromptResponse> {
        val rows = rows(prompt.choices)
        val multiple = prompt.type == ChoicePrompt.Type.MULTIPLE
        val adapter = Rows(activity, rows, multiple)
        val builder = dialog(prompt.title, prompt.message)
        if (!multiple) {
            val selected = rows.indexOfFirst { it.choice?.selected == true }
            return show(prompt, builder) { answer ->
                setSingleChoiceItems(adapter, selected) { _, index ->
                    rows[index].choice?.let { answer(prompt.confirm(it)) }
                }
            }
        }
        lateinit var list: ListView
        return show(
            prompt,
            builder,
            onShown = { dialog ->
                list = dialog.listView
                list.choiceMode = ListView.CHOICE_MODE_MULTIPLE
                // Sin esto, tocar una fila cerraría el diálogo.
                list.onItemClickListener = null
                rows.forEachIndexed { index, row ->
                    list.setItemChecked(index, row.choice?.selected == true)
                }
            },
        ) { answer ->
            setAdapter(adapter, null)
            setPositiveButton(ACCEPT) { _, _ ->
                val chosen = rows.indices.filter(list::isItemChecked).mapNotNull { rows[it].choice }
                answer(prompt.confirm(chosen.toTypedArray()))
            }
            setNegativeButton(CANCEL, null)
        }
    }

    override fun onAlertPrompt(
        session: GeckoSession,
        prompt: AlertPrompt,
    ): GeckoResult<PromptResponse> =
        show(prompt, dialog(prompt.title, prompt.message)) { setPositiveButton(ACCEPT, null) }

    override fun onButtonPrompt(
        session: GeckoSession,
        prompt: ButtonPrompt,
    ): GeckoResult<PromptResponse> =
        show(prompt, dialog(prompt.title, prompt.message)) { answer ->
            setPositiveButton(ACCEPT) { _, _ ->
                answer(prompt.confirm(ButtonPrompt.Type.POSITIVE))
            }
            setNegativeButton(CANCEL) { _, _ ->
                answer(prompt.confirm(ButtonPrompt.Type.NEGATIVE))
            }
        }

    private fun dialog(title: String?, message: String?): AlertDialog.Builder {
        val builder = AlertDialog.Builder(activity)
        if (!title.isNullOrEmpty()) builder.setTitle(title)
        if (!message.isNullOrEmpty()) builder.setMessage(message)
        return builder
    }

    /** La página espera hasta recibir respuesta, así que cerrar el diálogo también cuenta. */
    private fun show(
        prompt: BasePrompt,
        builder: AlertDialog.Builder,
        onShown: (AlertDialog) -> Unit = {},
        configure: AlertDialog.Builder.(answer: (PromptResponse) -> Unit) -> Unit,
    ): GeckoResult<PromptResponse> {
        if (activity.isFinishing || activity.isDestroyed) {
            return GeckoResult.fromValue(prompt.dismiss())
        }
        val result = GeckoResult<PromptResponse>()
        var dialog: AlertDialog? = null
        builder.configure { response ->
            result.complete(response)
            dialog?.dismiss()
        }
        builder.setOnDismissListener {
            if (!prompt.isComplete) result.complete(prompt.dismiss())
        }
        dialog = builder.show()
        onShown(dialog)
        // La página puede retirarlo, por ejemplo al cambiar de dirección.
        prompt.setDelegate(object : PromptDelegate.PromptInstanceDelegate {
            override fun onPromptDismiss(prompt: BasePrompt) = dialog.dismiss()
        })
        EventLog.add("página", "diálogo de la web")
        return result
    }

    /** Una opción, o el título de un grupo si [choice] es nulo. */
    private class Row(val label: String, val choice: ChoicePrompt.Choice?, val enabled: Boolean)

    private fun rows(choices: Array<ChoicePrompt.Choice>, enabled: Boolean = true): List<Row> =
        choices.filterNot { it.separator }.flatMap { choice ->
            val active = enabled && !choice.disabled
            val items = choice.items
            if (items == null) {
                listOf(Row(choice.label, choice, active))
            } else {
                listOf(Row(choice.label, null, false)) + rows(items, active)
            }
        }

    private class Rows(context: Context, private val rows: List<Row>, multiple: Boolean) :
        ArrayAdapter<String>(
            context,
            if (multiple) android.R.layout.simple_list_item_multiple_choice
            else android.R.layout.simple_list_item_single_choice,
            rows.map { it.label },
        ) {
        override fun areAllItemsEnabled() = false

        override fun isEnabled(position: Int) = rows[position].enabled

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
            super.getView(position, convertView, parent).apply {
                alpha = if (isEnabled(position)) 1f else 0.5f
            }
    }

    private companion object {
        const val ACCEPT = "Aceptar"
        const val CANCEL = "Cancelar"
    }
}
