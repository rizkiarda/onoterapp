package com.example.ourdraft.data.repository

import com.example.ourdraft.data.local.NoteDao
import com.example.ourdraft.data.local.NoteEntity
import com.example.ourdraft.data.local.StrokeSerializer
import com.example.ourdraft.domain.model.Note
import com.example.ourdraft.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementasi Offline-First NoteRepository menggunakan Room SQLite.
 */
class NoteRepositoryImpl(
    private val noteDao: NoteDao
) : NoteRepository {

    override fun observeNotes(query: String, folder: String): Flow<List<Note>> =
        noteDao.observeNotes(query.trim(), folder).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeFolders(): Flow<List<String>> = noteDao.observeFolders()

    override suspend fun getAllNotesOnce(): List<Note> =
        noteDao.getAllNotesOnce().map { it.toDomain() }

    override suspend fun getNoteById(id: Long): Note? =
        noteDao.getNoteById(id)?.toDomain()

    override suspend fun upsertNote(note: Note): Long =
        noteDao.upsertNote(note.toEntity())

    override suspend fun togglePin(noteId: Long, isPinned: Boolean) {
        noteDao.updatePinStatus(
            id = noteId,
            isPinned = isPinned,
            updatedAt = System.currentTimeMillis()
        )
    }

    override suspend fun moveNotesToFolder(noteIds: List<Long>, folder: String) {
        if (noteIds.isEmpty()) return
        noteDao.moveNotesToFolder(
            ids = noteIds,
            folder = folder,
            updatedAt = System.currentTimeMillis()
        )
    }

    override suspend fun deleteNote(noteId: Long) {
        noteDao.deleteNoteById(noteId)
    }

    private fun NoteEntity.toDomain(): Note = Note(
        id = id,
        title = title,
        content = content,
        folder = folder,
        isPinned = isPinned,
        colorHex = colorHex,
        bgColorId = bgColorId,
        bgPatternId = bgPatternId,
        checklist = StrokeSerializer.decodeChecklist(checklistJson),
        strokes = StrokeSerializer.decodeStrokes(strokesJson),
        images = StrokeSerializer.decodeImages(imagesJson),
        links = StrokeSerializer.decodeLinks(linksJson),
        reminderAt = reminderAt,
        updatedAt = updatedAt
    )

    private fun Note.toEntity(): NoteEntity = NoteEntity(
        id = id,
        title = title,
        content = content,
        folder = folder,
        isPinned = isPinned,
        colorHex = colorHex,
        bgColorId = bgColorId,
        bgPatternId = bgPatternId,
        checklistJson = StrokeSerializer.encodeChecklist(checklist),
        strokesJson = StrokeSerializer.encodeStrokes(strokes),
        imagesJson = StrokeSerializer.encodeImages(images),
        linksJson = StrokeSerializer.encodeLinks(links),
        reminderAt = reminderAt,
        updatedAt = updatedAt
    )
}
