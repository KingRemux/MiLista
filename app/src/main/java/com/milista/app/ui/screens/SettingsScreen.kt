package com.milista.app.ui.screens

import android.net.Uri
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.milista.app.model.AccentPalette
import com.milista.app.model.AppSettings
import com.milista.app.model.BackgroundType
import com.milista.app.model.CustomFontInfo
import com.milista.app.model.HomeSection
import com.milista.app.model.SystemFontOption
import com.milista.app.model.ThemeMode
import com.milista.app.ui.components.AnimatedEntrance
import com.milista.app.ui.components.ConfirmDialog
import com.milista.app.ui.components.SoftCard
import com.milista.app.ui.components.rememberBackgroundMediaPicker
import com.milista.app.ui.components.rememberFontFilePicker
import com.milista.app.ui.components.tactilePressScale
import com.milista.app.ui.theme.resolveFontFamily
import kotlin.math.roundToInt

/**
 * Pantalla completa de personalización: nombre de la app, tema, color de acento,
 * tamaño de texto, fuentes (.ttf/.otf), fondo (PNG/GIF/video con opacidad, desenfoque y sonido)
 * y orden/visibilidad de las secciones del inicio.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    customFonts: List<CustomFontInfo>,
    onUpdateAppTitle: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentColor: (Long) -> Unit,
    onSetTextScale: (Float) -> Unit,
    onSelectFont: (String) -> Unit,
    onImportFont: (Uri) -> Unit,
    onDeleteFont: (CustomFontInfo) -> Unit,
    onPickBackground: (Uri) -> Unit,
    onClearBackground: () -> Unit,
    onSetBackgroundOpacity: (Float) -> Unit,
    onSetBackgroundBlur: (Float) -> Unit,
    onSetVideoMuted: (Boolean) -> Unit,
    onToggleHomeSection: (HomeSection) -> Unit,
    onMoveSectionUp: (HomeSection) -> Unit,
    onMoveSectionDown: (HomeSection) -> Unit,
    onResetHomeLayout: () -> Unit
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var fontToDelete by remember { mutableStateOf<CustomFontInfo?>(null) }

    val openBackgroundPicker = rememberBackgroundMediaPicker(onMediaSelected = onPickBackground)
    val openFontPicker = rememberFontFilePicker(onFontSelected = onImportFont)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_header") {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text = "Personalización",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Adaptá apariencia, fuente, fondo e inicio a tu gusto",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Nombre de la aplicación
        item(key = "settings_app_name") {
            AnimatedEntrance {
                SoftCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showRenameDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nombre de la app",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = settings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar nombre",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 2. Tema y Color de acento
        item(key = "settings_theme") {
            AnimatedEntrance(delayMillis = 40) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Tema y color de acento",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Selector Sistema / Claro / Oscuro
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = mode == settings.themeMode
                                val bg by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent,
                                    animationSpec = tween(200),
                                    label = "themeModeBg"
                                )
                                val fg by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = tween(200),
                                    label = "themeModeFg"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(bg)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) { onSetThemeMode(mode) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = fg
                                    )
                                }
                            }
                        }

                        // Paleta de acentos
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AccentPalette.presets.forEach { swatch ->
                                val selected = swatch.colorHex == settings.accentColorHex
                                val color = Color(swatch.colorHex)
                                val interaction = remember { MutableInteractionSource() }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .tactilePressScale(interaction)
                                        .clickable(
                                            interactionSource = interaction,
                                            indication = null
                                        ) { onSetAccentColor(swatch.colorHex) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .then(
                                                if (selected) {
                                                    Modifier.border(
                                                        width = 3.dp,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        shape = CircleShape
                                                    )
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = swatch.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Tamaño de texto y Fuentes (sistema + .ttf/.otf)
        item(key = "settings_fonts") {
            AnimatedEntrance(delayMillis = 80) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FontDownload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Fuente y tamaño de texto",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Tamaño de texto
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Escala de texto",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${(settings.textScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.textScale,
                            onValueChange = onSetTextScale,
                            valueRange = 0.85f..1.35f,
                            steps = 9
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Text(
                            text = "Fuentes del sistema",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SystemFontOption.entries.forEach { option ->
                                val selected = settings.selectedFontId == option.id
                                val previewFamily = remember(option.id) {
                                    resolveFontFamily(option.id, emptyList())
                                }
                                FontChoiceRow(
                                    label = option.label,
                                    selected = selected,
                                    fontFamily = previewFamily,
                                    onSelect = { onSelectFont(option.id) },
                                    onDelete = null
                                )
                            }
                        }

                        if (customFonts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Fuentes personalizadas",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                customFonts.forEach { font ->
                                    val fontKey = "custom_${font.id}"
                                    val selected = settings.selectedFontId == fontKey
                                    val previewFamily = remember(font.id, font.filePath) {
                                        resolveFontFamily(fontKey, customFonts)
                                    }
                                    FontChoiceRow(
                                        label = font.name,
                                        selected = selected,
                                        fontFamily = previewFamily,
                                        onSelect = { onSelectFont(fontKey) },
                                        onDelete = { fontToDelete = font }
                                    )
                                }
                            }
                        }

                        FilledTonalButton(
                            onClick = openFontPicker,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Agregar fuente (.ttf o .otf)")
                        }
                    }
                }
            }
        }

        // 4. Fondo personalizado (PNG, GIF animado o Video en bucle)
        item(key = "settings_background") {
            AnimatedEntrance(delayMillis = 120) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wallpaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Fondo personalizado",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = when (settings.backgroundType) {
                                BackgroundType.NONE -> "Sin fondo activo. Elegí una imagen PNG/JPG, un GIF animado o un video en bucle."
                                BackgroundType.IMAGE -> "Imagen activa guardada localmente."
                                BackgroundType.GIF -> "GIF animado activo en bucle."
                                BackgroundType.VIDEO -> "Video en bucle activo (se pausa automáticamente en segundo plano)."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val pickInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = openBackgroundPicker,
                                modifier = Modifier
                                    .weight(1f)
                                    .tactilePressScale(pickInteraction),
                                interactionSource = pickInteraction,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (settings.backgroundType == BackgroundType.NONE) "Elegir fondo"
                                    else "Cambiar fondo"
                                )
                            }

                            if (settings.backgroundType != BackgroundType.NONE) {
                                TextButton(
                                    onClick = onClearBackground,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Quitar", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        if (settings.backgroundType != BackgroundType.NONE) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                            // Opacidad del fondo
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Opacidad del fondo",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${(settings.backgroundOpacity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.backgroundOpacity,
                                onValueChange = onSetBackgroundOpacity,
                                valueRange = 0.05f..1.0f
                            )

                            // Desenfoque del fondo
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Desenfoque",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${settings.backgroundBlur.roundToInt()} dp",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.backgroundBlur,
                                onValueChange = onSetBackgroundBlur,
                                valueRange = 0f..25f
                            )
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                                Text(
                                    text = "En Android 11 o inferior el desenfoque refuerza el velo de legibilidad automáticamente.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Sonido del video (silenciado por defecto)
                            if (settings.backgroundType == BackgroundType.VIDEO) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (settings.backgroundVideoMuted)
                                                Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "Sonido del video",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (settings.backgroundVideoMuted) "Silenciado" else "Activado",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = !settings.backgroundVideoMuted,
                                        onCheckedChange = { soundOn -> onSetVideoMuted(!soundOn) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Personalización de la pantalla de inicio (mostrar/ocultar y reordenar)
        item(key = "settings_home_layout") {
            AnimatedEntrance(delayMillis = 160) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pantalla de inicio",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Elegí qué secciones ver y su orden",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onResetHomeLayout) {
                                Icon(
                                    Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Restablecer", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        settings.homeOrder.forEachIndexed { index, section ->
                            val isVisible = section !in settings.hiddenHomeSections
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = section.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = if (isVisible) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                        Text(
                                            text = section.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = { onMoveSectionUp(section) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowUpward,
                                            contentDescription = "Subir",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveSectionDown(section) },
                                        enabled = index < settings.homeOrder.lastIndex,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowDownward,
                                            contentDescription = "Bajar",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Switch(
                                        checked = isVisible,
                                        onCheckedChange = { onToggleHomeSection(section) },
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        RenameTitleDialog(
            title = "Nombre de la app",
            initialValue = settings.appTitle,
            onConfirm = onUpdateAppTitle,
            onDismiss = { showRenameDialog = false }
        )
    }

    fontToDelete?.let { font ->
        ConfirmDialog(
            title = "Eliminar fuente",
            message = "¿Querés quitar la fuente \"${font.name}\" de la app?",
            confirmText = "Eliminar",
            onConfirm = { onDeleteFont(font) },
            onDismiss = { fontToDelete = null }
        )
    }
}

@Composable
private fun FontChoiceRow(
    label: String,
    selected: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = fontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Ejemplo: $ 1.250,50",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar fuente",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
