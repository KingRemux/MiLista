package com.milista.app.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.milista.app.util.CurrencyFormatter
import com.milista.app.util.DateUtils

/**
 * Diálogo para guardar la lista actual como una nota dentro de la carpeta.
 */
@Composable
fun SaveNoteDialog(
    itemCount: Int,
    total: Double,
    onSave: (title: String, clearAfter: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(DateUtils.defaultNoteTitle()) }
    var clearAfter by remember { mutableStateOf(true) }

    SmoothDialog(onDismiss = onDismiss) { dismissWithAnim ->
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = "Guardar como nota",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$itemCount producto${if (itemCount == 1) "" else "s"} · Total ${CurrencyFormatter.format(total)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nombre de la nota") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = clearAfter,
                    onCheckedChange = { clearAfter = it }
                )
                Text(
                    text = "Vaciar la lista actual al guardar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = dismissWithAnim,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancelar")
                }

                val saveInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        onSave(title.trim().ifBlank { DateUtils.defaultNoteTitle() }, clearAfter)
                        dismissWithAnim()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .tactilePressScale(saveInteraction),
                    interactionSource = saveInteraction,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}
