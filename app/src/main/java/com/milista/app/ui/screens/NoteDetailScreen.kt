package com.milista.app.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.milista.app.model.NoteWithItems
import com.milista.app.model.ShoppingItem
import com.milista.app.ui.components.AnimatedCurrencyTotal
import com.milista.app.ui.components.ConfirmDialog
import com.milista.app.ui.components.ItemEditDialog
import com.milista.app.ui.components.SoftCard
import com.milista.app.ui.components.tactilePressScale
import com.milista.app.util.CurrencyFormatter
import com.milista.app.util.DateUtils
import kotlinx.coroutines.launch
import java.io.File

/**
 * Pantalla de detalle y edición de una nota guardada.
 * Permite renombrar la nota, editar o eliminar productos, agregar nuevos ítems
 * y guardar los cambios recalculando el total.
 */
@Composable
fun NoteDetailScreen(
    noteId: Long,
    loadNote: suspend (Long) -> NoteWithItems?,
    saveImageForNote: suspend (Uri) -> String?,
    onSaveChanges: (noteId: Long, newTitle: String, createdAt: Long, items: List<ShoppingItem>) -> Unit,
    onDeleteNote: (noteId: Long) -> Unit,
    onBack: () -> Unit,
    createTempCameraFile: () -> File,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var createdAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var title by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<ShoppingItem>>(emptyList()) }
    var hasChanges by remember { mutableStateOf(false) }

    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<ShoppingItem?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteNoteDialog by remember { mutableStateOf(false) }

    // Generador local de IDs negativos para ítems recién añadidos antes de guardar
    var nextTempId by remember { mutableLongStateOf(-1L) }

    LaunchedEffect(noteId) {
        isLoading = true
        val loaded = loadNote(noteId)
        if (loaded != null) {
            title = loaded.title
            createdAt = loaded.createdAt
            items = loaded.items
            hasChanges = false
        }
        isLoading = false
    }

    val total = remember(items) { items.sumOf { it.price } }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Barra superior con volver, título editable y eliminar nota
        item(key = "detail_topbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver"
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = DateUtils.formatDateTime(createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Renombrar nota"
                        )
                    }
                    IconButton(onClick = { showDeleteNoteDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Eliminar nota",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Tarjeta de total recalculado en vivo
        item(key = "detail_total_card") {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Total de la nota",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${items.size} producto${if (items.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                    }
                    AnimatedCurrencyTotal(
                        total = total,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Botones de agregar producto y guardar cambios
        item(key = "detail_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { showAddItemDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Agregar")
                }

                val saveInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        onSaveChanges(noteId, title, createdAt, items)
                        hasChanges = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .tactilePressScale(saveInteraction),
                    interactionSource = saveInteraction,
                    shape = RoundedCornerShape(15.dp),
                    enabled = hasChanges
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar cambios")
                }
            }
        }

        item(key = "unsaved_banner") {
            AnimatedVisibility(
                visible = hasChanges,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Text(
                    text = "Tenés cambios sin guardar",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        itemsIndexed(
            items = items,
            key = { _, item -> "note_item_${item.id}" }
        ) { _, item ->
            Box(modifier = Modifier.animateItem()) {
                SwipeableShoppingItemRow(
                    item = item,
                    onTap = { editingItem = item },
                    onRequestDelete = { itemToDelete = item }
                )
            }
        }
    }

    // Editar producto existente dentro de la nota
    editingItem?.let { current ->
        ItemEditDialog(
            title = "Editar ítem de la nota",
            initialItem = current,
            createTempCameraFile = createTempCameraFile,
            onPermissionMessage = onMessage,
            onSave = { newName, newPrice, newUri, removeImg ->
                scope.launch {
                    val finalPath = when {
                        removeImg -> null
                        newUri != null -> saveImageForNote(newUri) ?: current.imagePath
                        else -> current.imagePath
                    }
                    items = items.map {
                        if (it.id == current.id) {
                            it.copy(name = newName, price = newPrice, imagePath = finalPath)
                        } else it
                    }
                    hasChanges = true
                }
            },
            onDismiss = { editingItem = null }
        )
    }

    // Agregar un nuevo producto a la nota
    if (showAddItemDialog) {
        ItemEditDialog(
            title = "Agregar ítem a la nota",
            initialItem = null,
            createTempCameraFile = createTempCameraFile,
            onPermissionMessage = onMessage,
            onSave = { newName, newPrice, newUri, _ ->
                scope.launch {
                    val savedPath = newUri?.let { saveImageForNote(it) }
                    val newId = nextTempId--
                    items = items + ShoppingItem(
                        id = newId,
                        name = newName,
                        price = newPrice,
                        imagePath = savedPath,
                        sortOrder = items.size
                    )
                    hasChanges = true
                }
            },
            onDismiss = { showAddItemDialog = false }
        )
    }

    // Confirmación al deslizar para eliminar un ítem
    itemToDelete?.let { item ->
        ConfirmDialog(
            title = "Eliminar producto",
            message = "¿Querés quitar \"${item.name}\" (${CurrencyFormatter.format(item.price)}) de esta nota?",
            confirmText = "Eliminar",
            onConfirm = {
                items = items.filterNot { it.id == item.id }
                hasChanges = true
            },
            onDismiss = { itemToDelete = null }
        )
    }

    // Renombrar la nota
    if (showRenameDialog) {
        RenameTitleDialog(
            title = "Renombrar nota",
            initialValue = title,
            onConfirm = { newTitle ->
                title = newTitle
                hasChanges = true
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    // Confirmar borrado total de la nota
    if (showDeleteNoteDialog) {
        ConfirmDialog(
            title = "Eliminar nota completa",
            message = "¿Seguro que querés eliminar \"$title\"? Esta acción no se puede deshacer.",
            confirmText = "Eliminar",
            onConfirm = { onDeleteNote(noteId) },
            onDismiss = { showDeleteNoteDialog = false }
        )
    }
}
