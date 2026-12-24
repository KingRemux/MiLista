package com.milista.app.data.repository

import com.milista.app.data.db.ActiveItemEntity
import com.milista.app.data.db.AppDatabase
import com.milista.app.data.db.CustomFontEntity
import com.milista.app.data.db.NoteEntity
import com.milista.app.data.db.NoteItemEntity
import com.milista.app.data.db.NoteWithItemsTuple
import com.milista.app.data.storage.InternalStorageManager
import com.milista.app.model.CustomFontInfo
import com.milista.app.model.NoteSummary
import com.milista.app.model.NoteWithItems
import com.milista.app.model.ShoppingItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repositorio central que coordina Room y el almacenamiento interno de archivos.
 */
class MiListaRepository(
    database: AppDatabase,
    private val storage: InternalStorageManager
) {
    private val activeItemDao = database.activeItemDao()
    private val noteDao = database.noteDao()
    private val fontDao = database.customFontDao()

    val activeItems: Flow<List<ShoppingItem>> = activeItemDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val noteSummaries: Flow<List<NoteSummary>> = noteDao.observeAllWithItems().map { tuples ->
        tuples.map { it.toSummary() }
    }

    val customFonts: Flow<List<CustomFontInfo>> = fontDao.observeAll().map { fonts ->
        fonts.map { CustomFontInfo(it.id, it.name, it.filePath, it.addedAt) }
    }

    fun observeNote(noteId: Long): Flow<NoteWithItems?> {
        return noteDao.observeNoteWithItems(noteId).map { it?.toDomain() }
    }

    suspend fun getNote(noteId: Long): NoteWithItems? {
        return noteDao.getNoteWithItems(noteId)?.toDomain()
    }

    suspend fun addActiveItem(name: String, price: Double, imagePath: String?): Long {
        val nextOrder = activeItemDao.getMaxSortOrder() + 1
        return activeItemDao.insert(
            ActiveItemEntity(
                name = name.trim(),
                price = price,
                imagePath = imagePath,
                sortOrder = nextOrder
            )
        )
    }

    suspend fun updateActiveItem(
        item: ShoppingItem,
        newName: String,
        newPrice: Double,
        newImagePath: String?
    ) {
        val oldPath = item.imagePath
        if (oldPath != null && oldPath != newImagePath) {
            storage.deleteFile(oldPath)
        }
        activeItemDao.update(
            ActiveItemEntity(
                id = item.id,
                name = newName.trim(),
                price = newPrice,
                imagePath = newImagePath,
                sortOrder = item.sortOrder
            )
        )
    }

    suspend fun deleteActiveItem(item: ShoppingItem) {
        activeItemDao.deleteById(item.id)
        storage.deleteFile(item.imagePath)
    }

    suspend fun clearActiveList() {
        val items = activeItemDao.getAll()
        activeItemDao.clearAll()
        items.forEach { storage.deleteFile(it.imagePath) }
    }

    /**
     * Guarda la lista activa como una nueva nota en la carpeta,
     * duplicando las imágenes en note_images para preservarlas de forma independiente.
     */
    suspend fun saveActiveListAsNote(title: String, clearListAfter: Boolean): Long {
        val items = activeItemDao.getAll()
        val now = System.currentTimeMillis()
        val total = items.sumOf { it.price }
        val noteId = noteDao.insertNote(
            NoteEntity(
                title = title.trim(),
                total = total,
                createdAt = now,
                updatedAt = now
            )
        )
        val noteItems = items.mapIndexed { index, item ->
            val copiedImage = storage.copyImageForNote(item.imagePath)
            NoteItemEntity(
                noteId = noteId,
                name = item.name,
                price = item.price,
                imagePath = copiedImage,
                sortOrder = index
            )
        }
        if (noteItems.isNotEmpty()) {
            noteDao.insertItems(noteItems)
        }
        if (clearListAfter) {
            activeItemDao.clearAll()
            items.forEach { storage.deleteFile(it.imagePath) }
        }
        return noteId
    }

    /**
     * Actualiza el título y todos los ítems de una nota guardada,
     * recalculando su total y limpiando imágenes que ya no se usan.
     */
    suspend fun saveNoteChanges(
        noteId: Long,
        newTitle: String,
        createdAt: Long,
        items: List<ShoppingItem>
    ) {
        val oldImagePaths = noteDao.getImagePathsForNote(noteId).toSet()
        val newImagePaths = items.mapNotNull { it.imagePath }.toSet()
        val unusedPaths = oldImagePaths - newImagePaths

        val updatedTotal = items.sumOf { it.price }
        val noteEntity = NoteEntity(
            id = noteId,
            title = newTitle.trim().ifBlank { "Nota sin título" },
            total = updatedTotal,
            createdAt = createdAt,
            updatedAt = System.currentTimeMillis()
        )
        val itemEntities = items.mapIndexed { idx, item ->
            NoteItemEntity(
                noteId = noteId,
                name = item.name.trim(),
                price = item.price,
                imagePath = item.imagePath,
                sortOrder = idx
            )
        }
        noteDao.replaceNoteContent(noteEntity, itemEntities)
        unusedPaths.forEach { storage.deleteFile(it) }
    }

    suspend fun deleteNote(noteId: Long) {
        val imagePaths = noteDao.getImagePathsForNote(noteId)
        noteDao.deleteNoteById(noteId)
        imagePaths.forEach { storage.deleteFile(it) }
    }

    suspend fun addCustomFont(name: String, filePath: String): Long {
        return fontDao.insert(CustomFontEntity(name = name, filePath = filePath))
    }

    suspend fun deleteCustomFont(font: CustomFontInfo) {
        fontDao.deleteById(font.id)
        storage.deleteFile(font.filePath)
    }

    private fun ActiveItemEntity.toDomain(): ShoppingItem = ShoppingItem(
        id = id,
        name = name,
        price = price,
        imagePath = imagePath,
        sortOrder = sortOrder
    )

    private fun NoteWithItemsTuple.toSummary(): NoteSummary {
        val sorted = items.sortedBy { it.sortOrder }
        return NoteSummary(
            id = note.id,
            title = note.title,
            total = note.total,
            itemCount = sorted.size,
            previewImagePath = sorted.firstOrNull { !it.imagePath.isNullOrBlank() }?.imagePath,
            createdAt = note.createdAt,
            updatedAt = note.updatedAt
        )
    }

    private fun NoteWithItemsTuple.toDomain(): NoteWithItems {
        val sorted = items.sortedBy { it.sortOrder }
        return NoteWithItems(
            id = note.id,
            title = note.title,
            total = note.total,
            createdAt = note.createdAt,
            updatedAt = note.updatedAt,
            items = sorted.map {
                ShoppingItem(
                    id = it.id,
                    name = it.name,
                    price = it.price,
                    imagePath = it.imagePath,
                    sortOrder = it.sortOrder
                )
            }
        )
    }
}
