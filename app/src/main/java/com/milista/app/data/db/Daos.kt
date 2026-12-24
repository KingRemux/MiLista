package com.milista.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Relación uno-a-muchos entre una nota y sus productos.
 */
data class NoteWithItemsTuple(
    @Embedded val note: NoteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val items: List<NoteItemEntity>
)

@Dao
interface ActiveItemDao {

    @Query("SELECT * FROM active_items ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<ActiveItemEntity>>

    @Query("SELECT * FROM active_items ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<ActiveItemEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM active_items")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ActiveItemEntity): Long

    @Update
    suspend fun update(item: ActiveItemEntity)

    @Delete
    suspend fun delete(item: ActiveItemEntity)

    @Query("DELETE FROM active_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM active_items")
    suspend fun clearAll()
}

@Dao
interface NoteDao {

    @Transaction
    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeAllWithItems(): Flow<List<NoteWithItemsTuple>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId")
    fun observeNoteWithItems(noteId: Long): Flow<NoteWithItemsTuple?>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getNoteWithItems(noteId: Long): NoteWithItemsTuple?

    @Insert
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)

    @Insert
    suspend fun insertItems(items: List<NoteItemEntity>)

    @Query("DELETE FROM note_items WHERE noteId = :noteId")
    suspend fun deleteItemsByNoteId(noteId: Long)

    @Query("SELECT imagePath FROM note_items WHERE noteId = :noteId AND imagePath IS NOT NULL")
    suspend fun getImagePathsForNote(noteId: Long): List<String>

    @Transaction
    suspend fun replaceNoteContent(note: NoteEntity, items: List<NoteItemEntity>) {
        updateNote(note)
        deleteItemsByNoteId(note.id)
        if (items.isNotEmpty()) {
            insertItems(items.mapIndexed { idx, item ->
                item.copy(id = 0L, noteId = note.id, sortOrder = idx)
            })
        }
    }
}

@Dao
interface CustomFontDao {

    @Query("SELECT * FROM custom_fonts ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<CustomFontEntity>>

    @Query("SELECT * FROM custom_fonts ORDER BY addedAt DESC")
    suspend fun getAll(): List<CustomFontEntity>

    @Insert
    suspend fun insert(font: CustomFontEntity): Long

    @Query("DELETE FROM custom_fonts WHERE id = :id")
    suspend fun deleteById(id: Long)
}
