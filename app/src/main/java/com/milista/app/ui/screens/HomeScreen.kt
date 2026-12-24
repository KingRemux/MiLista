package com.milista.app.ui.screens

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.milista.app.model.AppSettings
import com.milista.app.model.HistoryBar
import com.milista.app.model.HomeSection
import com.milista.app.model.ShoppingItem
import com.milista.app.ui.components.AnimatedBarChart
import com.milista.app.ui.components.AnimatedCurrencyTotal
import com.milista.app.ui.components.AnimatedEntrance
import com.milista.app.ui.components.ConfirmDialog
import com.milista.app.ui.components.ItemEditDialog
import com.milista.app.ui.components.ItemThumbnail
import com.milista.app.ui.components.SaveNoteDialog
import com.milista.app.ui.components.SmoothDialog
import com.milista.app.ui.components.SoftCard
import com.milista.app.ui.components.rememberImagePicker
import com.milista.app.ui.components.tactilePressScale
import com.milista.app.util.CurrencyFormatter
import java.io.File

/**
 * Pantalla principal modular y minimalista de Mi Lista.
 * Permite mostrar, ocultar y reordenar sus bloques desde Personalización.
 */
@Composable
fun HomeScreen(
    settings: AppSettings,
    items: List<ShoppingItem>,
    total: Double,
    miniDailyBars: List<HistoryBar>,
    noteCount: Int,
    onAddItem: (name: String, price: Double, imageUri: Uri?) -> Unit,
    onUpdateItem: (item: ShoppingItem, name: String, price: Double, newImageUri: Uri?, removeImage: Boolean) -> Unit,
    onDeleteItem: (ShoppingItem) -> Unit,
    onClearList: () -> Unit,
    onSaveAsNote: (title: String, clearAfter: Boolean) -> Unit,
    onUpdateAppTitle: (String) -> Unit,
    onOpenFolder: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    createTempCameraFile: () -> File,
    onMessage: (String) -> Unit
) {
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var itemToDelete by remember { mutableStateOf<ShoppingItem?>(null) }
    var showSaveNoteDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showRenameAppDialog by remember { mutableStateOf(false) }

    val visibleSections = remember(settings.homeOrder, settings.hiddenHomeSections) {
        settings.homeOrder.filter { it !in settings.hiddenHomeSections }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 18.dp,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Encabezado con nombre editable de la app
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showRenameAppDialog = true }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                ) {
                    Text(
                        text = settings.appTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Editar nombre",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Personalizar"
                    )
                }
            }
        }

        // Renderiza las secciones en el orden elegido por el usuario
        visibleSections.forEachIndexed { idx, section ->
            when (section) {
                HomeSection.TOTAL -> {
                    item(key = "section_total") {
                        AnimatedEntrance(delayMillis = idx * 45) {
                            TotalHeroCard(
                                total = total,
                                itemCount = items.size,
                                canSave = items.isNotEmpty(),
                                onSaveClick = { showSaveNoteDialog = true }
                            )
                        }
                    }
                }

                HomeSection.QUICK_ACTIONS -> {
                    item(key = "section_quick") {
                        AnimatedEntrance(delayMillis = idx * 45) {
                            QuickActionsRow(
                                noteCount = noteCount,
                                canSave = items.isNotEmpty(),
                                onSaveNote = {
                                    if (items.isNotEmpty()) showSaveNoteDialog = true
                                    else onMessage("Agregá productos primero para guardar una nota")
                                },
                                onOpenFolder = onOpenFolder,
                                onOpenHistory = onOpenHistory,
                                onOpenSettings = onOpenSettings
                            )
                        }
                    }
                }

                HomeSection.LIST -> {
                    item(key = "section_list_form") {
                        AnimatedEntrance(delayMillis = idx * 45) {
                            AddItemCard(
                                createTempCameraFile = createTempCameraFile,
                                onAddItem = onAddItem,
                                onPermissionDenied = onMessage
                            )
                        }
                    }

                    item(key = "section_list_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Productos (${items.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (items.isNotEmpty()) {
                                TextButton(
                                    onClick = { showClearDialog = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteSweep,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Vaciar", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    if (items.isEmpty()) {
                        item(key = "section_list_empty") {
                            SoftCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp, horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.ShoppingCart,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Tu lista está vacía",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Anotá productos con su precio y el total se calcula al instante.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items.forEachIndexed { itemIdx, shoppingItem ->
                            item(key = "active_item_${shoppingItem.id}") {
                                Box(modifier = Modifier.animateItem()) {
                                    SwipeableShoppingItemRow(
                                        item = shoppingItem,
                                        onTap = { editingItem = shoppingItem },
                                        onRequestDelete = { itemToDelete = shoppingItem }
                                    )
                                }
                            }
                        }
                    }

                    // Total general siempre al final de la lista (recalculo animado)
                    item(key = "section_list_footer_total") {
                        ListTotalFooterCard(
                            total = total,
                            itemCount = items.size,
                            onSaveAsNote = {
                                if (items.isNotEmpty()) showSaveNoteDialog = true
                                else onMessage("Agregá productos primero para guardar una nota")
                            }
                        )
                    }
                }

                HomeSection.HISTORY -> {
                    item(key = "section_history_preview") {
                        AnimatedEntrance(delayMillis = idx * 45) {
                            SoftCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onOpenHistory
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Últimos 7 días",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Totales de notas guardadas",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Ver todo",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    AnimatedBarChart(
                                        bars = miniDailyBars,
                                        chartHeight = 110.dp,
                                        showTooltip = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Diálogo para editar un producto existente
    editingItem?.let { item ->
        ItemEditDialog(
            title = "Editar producto",
            initialItem = item,
            createTempCameraFile = createTempCameraFile,
            onPermissionMessage = onMessage,
            onSave = { name, price, newUri, removeImg ->
                onUpdateItem(item, name, price, newUri, removeImg)
            },
            onDismiss = { editingItem = null }
        )
    }

    // Confirmación de borrado tras deslizar hacia un lado
    itemToDelete?.let { item ->
        ConfirmDialog(
            title = "Eliminar producto",
            message = "¿Querés quitar \"${item.name}\" (${CurrencyFormatter.format(item.price)}) de tu lista?",
            confirmText = "Eliminar",
            onConfirm = { onDeleteItem(item) },
            onDismiss = { itemToDelete = null }
        )
    }

    // Diálogo para guardar la lista actual como nota
    if (showSaveNoteDialog) {
        SaveNoteDialog(
            itemCount = items.size,
            total = total,
            onSave = { title, clearAfter ->
                onSaveAsNote(title, clearAfter)
            },
            onDismiss = { showSaveNoteDialog = false }
        )
    }

    // Confirmación para vaciar toda la lista
    if (showClearDialog) {
        ConfirmDialog(
            title = "Vaciar lista",
            message = "Se eliminarán todos los productos actuales de la lista. Las notas guardadas no se ven afectadas.",
            confirmText = "Vaciar",
            onConfirm = onClearList,
            onDismiss = { showClearDialog = false }
        )
    }

    // Diálogo para renombrar la app ("Mi Lista")
    if (showRenameAppDialog) {
        RenameTitleDialog(
            title = "Nombre de la app",
            initialValue = settings.appTitle,
            onConfirm = onUpdateAppTitle,
            onDismiss = { showRenameAppDialog = false }
        )
    }
}

@Composable
private fun TotalHeroCard(
    total: Double,
    itemCount: Int,
    canSave: Boolean,
    onSaveClick: () -> Unit
) {
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.94f),
        borderColor = Color.White.copy(alpha = 0.16f),
        elevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL ACTUAL",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$itemCount ítem${if (itemCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedCurrencyTotal(
                total = total,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onPrimary
            )

            if (canSave) {
                Spacer(modifier = Modifier.height(14.dp))
                val interaction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .tactilePressScale(interaction)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f))
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = onSaveClick
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Guardar como nota",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    noteCount: Int,
    canSave: Boolean,
    onSaveNote: () -> Unit,
    onOpenFolder: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionChip(
            icon = Icons.Rounded.BookmarkAdd,
            label = "Guardar",
            enabled = canSave,
            modifier = Modifier.weight(1f),
            onClick = onSaveNote
        )
        QuickActionChip(
            icon = Icons.Rounded.FolderOpen,
            label = if (noteCount > 0) "Notas ($noteCount)" else "Notas",
            modifier = Modifier.weight(1f),
            onClick = onOpenFolder
        )
        QuickActionChip(
            icon = Icons.Rounded.BarChart,
            label = "Historial",
            modifier = Modifier.weight(1f),
            onClick = onOpenHistory
        )
        QuickActionChip(
            icon = Icons.Rounded.Tune,
            label = "Diseño",
            modifier = Modifier.weight(1f),
            onClick = onOpenSettings
        )
    }
}

@Composable
private fun QuickActionChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    SoftCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Formulario minimalista integrado para agregar productos con nombre, precio e imagen opcional.
 */
@Composable
private fun AddItemCard(
    createTempCameraFile: () -> File,
    onAddItem: (name: String, price: Double, imageUri: Uri?) -> Unit,
    onPermissionDenied: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    val imagePicker = rememberImagePicker(
        createTempCameraFile = createTempCameraFile,
        onImageSelected = { uri -> selectedImageUri = uri },
        onPermissionDenied = onPermissionDenied
    )

    val submitItem = {
        val cleanName = name.trim()
        val parsedPrice = CurrencyFormatter.parsePrice(priceText)
        when {
            cleanName.isEmpty() -> errorMsg = "Escribí el nombre del producto"
            parsedPrice == null -> errorMsg = "Ingresá un precio válido"
            else -> {
                onAddItem(cleanName, parsedPrice, selectedImageUri)
                name = ""
                priceText = ""
                selectedImageUri = null
                errorMsg = null
                focusManager.clearFocus()
            }
        }
    }

    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedImageUri != null) {
                    Box {
                        ItemThumbnail(
                            imageUri = selectedImageUri,
                            contentDescription = "Vista previa",
                            size = 50.dp,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                                .clickable { selectedImageUri = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Quitar foto",
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    placeholder = { Text("¿Qué querés anotar?") },
                    label = { Text("Producto") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = CurrencyFormatter.sanitizeInput(it)
                        errorMsg = null
                    },
                    label = { Text("Precio") },
                    placeholder = { Text("0,00") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitItem() }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )

                FilledTonalIconButton(
                    onClick = imagePicker.pickFromGallery,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Elegir imagen de galería",
                        modifier = Modifier.size(20.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = imagePicker.takeFromCamera,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = "Tomar foto",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            val addInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = submitItem,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tactilePressScale(addInteraction),
                interactionSource = addInteraction,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Agregar producto")
            }
        }
    }
}

/**
 * Fila de producto deslizable hacia los lados para eliminar con confirmación.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableShoppingItemRow(
    item: ShoppingItem,
    onTap: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                onRequestDelete()
            }
            // Siempre devuelve false para esperar confirmación explícita en el diálogo
            false
        }
    )

    key(item.id) {
        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {
                val color by animateColorAsState(
                    targetValue = when (dismissState.targetValue) {
                        SwipeToDismissBoxValue.EndToStart,
                        SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                    },
                    animationSpec = tween(180),
                    label = "swipeBgColor"
                )
                val alignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(color)
                        .padding(horizontal = 22.dp),
                    contentAlignment = alignment
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Eliminar",
                        tint = if (dismissState.targetValue == SwipeToDismissBoxValue.Settled) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onError
                        }
                    )
                }
            }
        ) {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                elevation = 1.dp,
                onClick = onTap
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ItemThumbnail(
                        imagePath = item.imagePath,
                        contentDescription = item.name,
                        size = 52.dp,
                        shape = RoundedCornerShape(15.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tocá para editar · Deslizá para borrar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }

                    Text(
                        text = CurrencyFormatter.format(item.price),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun ListTotalFooterCard(
    total: Double,
    itemCount: Int,
    onSaveAsNote: () -> Unit
) {
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total general",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$itemCount producto${if (itemCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedCurrencyTotal(
                    total = total,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (itemCount > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(12.dp))

                val saveInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onSaveAsNote,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .tactilePressScale(saveInteraction),
                    interactionSource = saveInteraction,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar lista como nota")
                }
            }
        }
    }
}

/**
 * Diálogo reutilizable para cambiar el título de la aplicación o de una nota.
 */
@Composable
fun RenameTitleDialog(
    title: String,
    initialValue: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }

    SmoothDialog(onDismiss = onDismiss) { dismissWithAnim ->
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = dismissWithAnim,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        onConfirm(value.trim().ifBlank { "Mi Lista" })
                        dismissWithAnim()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}
