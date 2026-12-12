package com.example.ourdraft.data.local

import com.example.ourdraft.domain.model.ChecklistItem
import com.example.ourdraft.domain.model.NoteStroke
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Serializer JSON ringan untuk menyimpan coretan vektor dan checklist ke Room SQLite.
 */
object StrokeSerializer {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeStrokes(strokes: List<NoteStroke>): String =
        if (strokes.isEmpty()) "[]" else json.encodeToString(strokes)

    fun decodeStrokes(raw: String): List<NoteStroke> =
        if (raw.isBlank() || raw == "[]") {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<NoteStroke>>(raw) }.getOrDefault(emptyList())
        }

    fun encodeChecklist(items: List<ChecklistItem>): String =
        if (items.isEmpty()) "[]" else json.encodeToString(items)

    fun decodeChecklist(raw: String): List<ChecklistItem> =
        if (raw.isBlank() || raw == "[]") {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<ChecklistItem>>(raw) }.getOrDefault(emptyList())
        }
}
