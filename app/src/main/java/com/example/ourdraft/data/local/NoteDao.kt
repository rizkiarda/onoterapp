package com.example.ourdraft.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object untuk operasi CRUD & pencarian pada tabel notes.
 */
@Dao
interface NoteDao {

    @Query(
        """
        SELECT * FROM notes
        WHERE (:folder = 'Semua' OR (:folder = 'Terjadwal' AND reminderAt IS NOT NULL) OR folder = :folder)
          AND (:query = '' OR title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeNotes(query: String, folder: String): Flow<List<NoteEntity>>

    @Query("SELECT DISTINCT folder FROM notes ORDER BY folder ASC")
    fun observeFolders(): Flow<List<String>>

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun getAllNotesOnce(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity): Long

    @Query("UPDATE notes SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePinStatus(id: Long, isPinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET folder = :folder, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun moveNotesToFolder(ids: List<Long>, folder: String, updatedAt: Long)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)
}
