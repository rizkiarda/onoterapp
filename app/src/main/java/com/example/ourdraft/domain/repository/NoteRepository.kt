package com.example.ourdraft.domain.repository

import com.example.ourdraft.domain.model.Note
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository untuk manajemen catatan (Local-First, siap diperluas ke Cloud Sync).
 */
interface NoteRepository {
    fun observeNotes(query: String = "", folder: String = "Semua"): Flow<List<Note>>
    fun observeFolders(): Flow<List<String>>
    suspend fun getAllNotesOnce(): List<Note>
    suspend fun getNoteById(id: Long): Note?
    suspend fun upsertNote(note: Note): Long
    suspend fun togglePin(noteId: Long, isPinned: Boolean)
    suspend fun moveNotesToFolder(noteIds: List<Long>, folder: String)
    suspend fun deleteNote(noteId: Long)
}
