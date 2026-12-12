package com.example.ourdraft.domain.repository

import com.example.ourdraft.domain.model.Note
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository untuk manajemen catatan (Local-First, siap diperluas ke Cloud Sync).
 */
interface NoteRepository {
    fun observeNotes(query: String = "", folder: String = "Semua"): Flow<List<Note>>
    fun observeFolders(): Flow<List<String>>
    suspend fun getNoteById(id: Long): Note?
    suspend fun upsertNote(note: Note): Long
    suspend fun togglePin(noteId: Long, isPinned: Boolean)
    suspend fun deleteNote(noteId: Long)
}
