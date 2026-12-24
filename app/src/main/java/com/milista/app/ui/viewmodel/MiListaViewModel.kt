package com.milista.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.milista.app.MiListaApplication
import com.milista.app.model.AppSettings
import com.milista.app.model.BackgroundType
import com.milista.app.model.CustomFontInfo
import com.milista.app.model.HistoryBar
import com.milista.app.model.HistoryPeriod
import com.milista.app.model.HomeSection
import com.milista.app.model.NoteSummary
import com.milista.app.model.NoteWithItems
import com.milista.app.model.ShoppingItem
import com.milista.app.model.SystemFontOption
import com.milista.app.model.ThemeMode
import com.milista.app.util.DateUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel principal de Mi Lista. Centraliza la lista activa, notas guardadas,
 * historial de totales y todas las opciones de personalización.
 */
class MiListaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MiListaApplication
    private val repository = app.repository
    private val preferences = app.preferences
    val storageManager = app.storageManager

    // Mensajes breves para mostrar en Snackbar
    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val settings: StateFlow<AppSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    val activeItems: StateFlow<List<ShoppingItem>> = repository.activeItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val activeTotal: StateFlow<Double> = activeItems.combine(MutableStateFlow(Unit)) { items, _ ->
        items.sumOf { it.price }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0.0
    )

    val notes: StateFlow<List<NoteSummary>> = repository.noteSummaries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val customFonts: StateFlow<List<CustomFontInfo>> = repository.customFonts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _selectedPeriod = MutableStateFlow(HistoryPeriod.DAY)
    val selectedPeriod: StateFlow<HistoryPeriod> = _selectedPeriod.asStateFlow()

    val historyBars: StateFlow<List<HistoryBar>> =
        combine(notes, _selectedPeriod) { noteList, period ->
            DateUtils.buildHistoryBars(noteList, period)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    // Mini resumen diario para el módulo de historial en la pantalla de inicio
    val miniDailyBars: StateFlow<List<HistoryBar>> =
        notes.combine(MutableStateFlow(Unit)) { noteList, _ ->
            DateUtils.buildHistoryBars(noteList, HistoryPeriod.DAY)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private fun emitMessage(message: String) {
        viewModelScope.launch { _events.emit(message) }
    }

    // --- Operaciones de la lista activa ---

    fun addActiveItem(name: String, price: Double, imageUri: Uri?) {
        viewModelScope.launch {
            val savedPath = imageUri?.let { storageManager.saveItemImageFromUri(it, forNote = false) }
            repository.addActiveItem(name, price, savedPath)
            emitMessage("Producto agregado")
        }
    }

    fun updateActiveItem(
        item: ShoppingItem,
        newName: String,
        newPrice: Double,
        newImageUri: Uri?,
        removeImage: Boolean
    ) {
        viewModelScope.launch {
            val finalPath = when {
                removeImage -> null
                newImageUri != null -> storageManager.saveItemImageFromUri(newImageUri, forNote = false)
                    ?: item.imagePath
                else -> item.imagePath
            }
            repository.updateActiveItem(item, newName, newPrice, finalPath)
            emitMessage("Producto actualizado")
        }
    }

    fun deleteActiveItem(item: ShoppingItem) {
        viewModelScope.launch {
            repository.deleteActiveItem(item)
            emitMessage("Producto eliminado")
        }
    }

    fun clearActiveList() {
        viewModelScope.launch {
            repository.clearActiveList()
            emitMessage("Lista vaciada")
        }
    }

    // --- Operaciones de notas guardadas ---

    fun saveActiveListAsNote(
        title: String,
        clearListAfter: Boolean,
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            if (activeItems.value.isEmpty()) {
                emitMessage("Agregá al menos un producto antes de guardar")
                return@launch
            }
            val noteId = repository.saveActiveListAsNote(
                title = title.ifBlank { DateUtils.defaultNoteTitle() },
                clearListAfter = clearListAfter
            )
            emitMessage("Nota guardada en la carpeta")
            onSaved(noteId)
        }
    }

    suspend fun loadNote(noteId: Long): NoteWithItems? = repository.getNote(noteId)

    suspend fun saveNoteItemImage(uri: Uri): String? =
        storageManager.saveItemImageFromUri(uri, forNote = true)

    fun saveNoteChanges(
        noteId: Long,
        newTitle: String,
        createdAt: Long,
        items: List<ShoppingItem>,
        onFinished: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveNoteChanges(noteId, newTitle, createdAt, items)
            emitMessage("Cambios de la nota guardados")
            onFinished()
        }
    }

    fun deleteNote(noteId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
            emitMessage("Nota eliminada")
            onDeleted()
        }
    }

    // --- Historial ---

    fun selectHistoryPeriod(period: HistoryPeriod) {
        _selectedPeriod.value = period
    }

    // --- Personalización ---

    fun updateAppTitle(newTitle: String) {
        viewModelScope.launch {
            preferences.setAppTitle(newTitle)
            emitMessage("Nombre actualizado")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setAccentColor(colorHex: Long) {
        viewModelScope.launch { preferences.setAccentColor(colorHex) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { preferences.setTextScale(scale) }
    }

    fun selectFont(fontId: String) {
        viewModelScope.launch { preferences.setSelectedFontId(fontId) }
    }

    fun importCustomFont(uri: Uri) {
        viewModelScope.launch {
            val result = storageManager.saveFontFromUri(uri)
            if (result == null) {
                emitMessage("No se pudo cargar la fuente. Verificá que sea .ttf o .otf")
                return@launch
            }
            val (name, path) = result
            val newId = repository.addCustomFont(name, path)
            preferences.setSelectedFontId("custom_$newId")
            emitMessage("Fuente \"$name\" agregada y aplicada")
        }
    }

    fun deleteCustomFont(font: CustomFontInfo) {
        viewModelScope.launch {
            val current = settings.value.selectedFontId
            if (current == "custom_${font.id}") {
                preferences.setSelectedFontId(SystemFontOption.DEFAULT.id)
            }
            repository.deleteCustomFont(font)
            emitMessage("Fuente eliminada")
        }
    }

    fun setCustomBackground(uri: Uri) {
        viewModelScope.launch {
            val previousPath = settings.value.backgroundPath
            val saved = storageManager.saveBackgroundFromUri(uri)
            if (saved == null) {
                emitMessage("No se pudo cargar el archivo de fondo")
                return@launch
            }
            val (newPath, type) = saved
            preferences.setBackground(newPath, type)
            if (previousPath != null && previousPath != newPath) {
                storageManager.deleteFile(previousPath)
            }
            val typeLabel = when (type) {
                BackgroundType.VIDEO -> "Video en bucle aplicado (silenciado)"
                BackgroundType.GIF -> "GIF animado aplicado"
                BackgroundType.IMAGE -> "Imagen de fondo aplicada"
                BackgroundType.NONE -> "Fondo actualizado"
            }
            emitMessage(typeLabel)
        }
    }

    fun clearBackground() {
        viewModelScope.launch {
            val previousPath = settings.value.backgroundPath
            preferences.setBackground(null, BackgroundType.NONE)
            storageManager.deleteFile(previousPath)
            emitMessage("Fondo eliminado")
        }
    }

    fun setBackgroundOpacity(opacity: Float) {
        viewModelScope.launch { preferences.setBackgroundOpacity(opacity) }
    }

    fun setBackgroundBlur(blur: Float) {
        viewModelScope.launch { preferences.setBackgroundBlur(blur) }
    }

    fun setBackgroundVideoMuted(muted: Boolean) {
        viewModelScope.launch { preferences.setBackgroundVideoMuted(muted) }
    }

    fun toggleHomeSectionVisibility(section: HomeSection) {
        viewModelScope.launch {
            val current = settings.value.hiddenHomeSections.toMutableSet()
            if (section in current) {
                current.remove(section)
            } else {
                // Evita ocultar todas las secciones al mismo tiempo
                val visibleCount = HomeSection.entries.size - current.size
                if (visibleCount <= 1) {
                    emitMessage("Debe quedar al menos una sección visible")
                    return@launch
                }
                current.add(section)
            }
            preferences.setHiddenHomeSections(current)
        }
    }

    fun moveHomeSectionUp(section: HomeSection) {
        viewModelScope.launch {
            val order = settings.value.homeOrder.toMutableList()
            val idx = order.indexOf(section)
            if (idx > 0) {
                order.removeAt(idx)
                order.add(idx - 1, section)
                preferences.setHomeOrder(order)
            }
        }
    }

    fun moveHomeSectionDown(section: HomeSection) {
        viewModelScope.launch {
            val order = settings.value.homeOrder.toMutableList()
            val idx = order.indexOf(section)
            if (idx in 0 until order.lastIndex) {
                order.removeAt(idx)
                order.add(idx + 1, section)
                preferences.setHomeOrder(order)
            }
        }
    }

    fun resetHomeLayout() {
        viewModelScope.launch {
            preferences.setHomeOrder(HomeSection.defaultOrder)
            preferences.setHiddenHomeSections(emptySet())
            emitMessage("Inicio restablecido")
        }
    }

    fun createTempCameraFile(): File = storageManager.createCameraTempFile()
}
