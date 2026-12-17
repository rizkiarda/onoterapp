package com.example.ourdraft.data.local

import com.example.ourdraft.domain.model.ChecklistItem
import com.example.ourdraft.domain.model.NoteLink
import com.example.ourdraft.domain.model.NoteStroke
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Serializer JSON ringan untuk menyimpan coretan vektor, checklist, gambar, dan link ke Room SQLite.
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

    fun encodeImages(images: List<String>): String =
        if (images.isEmpty()) "[]" else json.encodeToString(images)

    fun decodeImages(raw: String): List<String> =
        if (raw.isBlank() || raw == "[]") {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
        }

    fun encodeLinks(links: List<NoteLink>): String =
        if (links.isEmpty()) "[]" else json.encodeToString(links)

    fun decodeLinks(raw: String): List<NoteLink> =
        if (raw.isBlank() || raw == "[]") {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<NoteLink>>(raw) }.getOrDefault(emptyList())
        }
}
