package com.milista.app.ui.components

import android.net.Uri
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.milista.app.model.ShoppingItem
import com.milista.app.util.CurrencyFormatter
import java.io.File

/**
 * Diálogo para editar (o agregar dentro de una nota) un producto: nombre, precio e imagen.
 * Acepta coma o punto decimal en el precio.
 */
@Composable
fun ItemEditDialog(
    title: String,
    initialItem: ShoppingItem? = null,
    createTempCameraFile: () -> File,
    onPermissionMessage: (String) -> Unit,
    onSave: (name: String, price: Double, newImageUri: Uri?, removeImage: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialItem?.name.orEmpty()) }
    var priceText by remember {
        mutableStateOf(
            if (initialItem != null) CurrencyFormatter.formatForInput(initialItem.price) else ""
        )
    }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var removeImage by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberImagePicker(
        createTempCameraFile = createTempCameraFile,
        onImageSelected = { uri ->
            selectedUri = uri
            removeImage = false
        },
        onPermissionDenied = onPermissionMessage
    )

    SmoothDialog(onDismiss = onDismiss) { dismissWithAnim ->
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Vista previa y controles de imagen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ItemThumbnail(
                    imagePath = if (removeImage) null else initialItem?.imagePath,
                    imageUri = selectedUri,
                    contentDescription = "Imagen del producto",
                    size = 64.dp,
                    shape = RoundedCornerShape(18.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = imagePicker.pickFromGallery,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Galería", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(
                            onClick = imagePicker.takeFromCamera,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cámara", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    val hasAnyImage = selectedUri != null || (!removeImage && !initialItem?.imagePath.isNullOrBlank())
                    if (hasAnyImage) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    selectedUri = null
                                    removeImage = true
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Quitar imagen",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "Quitar imagen",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorText = null
                },
                label = { Text("Nombre del producto") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = priceText,
                onValueChange = {
                    priceText = CurrencyFormatter.sanitizeInput(it)
                    errorText = null
                },
                label = { Text("Precio (acepta coma o punto)") },
                prefix = { Text("$ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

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
                        val trimmedName = name.trim()
                        val parsed = CurrencyFormatter.parsePrice(priceText)
                        when {
                            trimmedName.isEmpty() -> errorText = "Ingresá un nombre para el producto"
                            parsed == null -> errorText = "Ingresá un precio válido"
                            else -> {
                                onSave(trimmedName, parsed, selectedUri, removeImage)
                                dismissWithAnim()
                            }
                        }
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
