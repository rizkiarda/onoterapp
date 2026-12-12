package com.example.ourdraft.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tabel SQLite Room untuk menyimpan catatan secara permanen di perangkat.
 */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val content: String,
    val folder: String,
    val isPinned: Boolean,
    val colorHex: Long,
    val checklistJson: String,
    val strokesJson: String,
    val reminderAt: Long? = null,
    val updatedAt: Long
)
