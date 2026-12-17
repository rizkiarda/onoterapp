package com.example.ourdraft.domain.model

import kotlinx.serialization.Serializable

/**
 * Jenis kuas yang tersedia pada kanvas coretan OurDraft.
 */
@Serializable
enum class BrushType {
    PEN,
    HIGHLIGHTER
}

/**
 * Titik koordinat pada satu garis coretan.
 */
@Serializable
data class StrokePoint(
    val x: Float,
    val y: Float
)

/**
 * Representasi satu garis coretan vektor pada kanvas.
 */
@Serializable
data class NoteStroke(
    val points: List<StrokePoint>,
    val colorArgb: Long,
    val strokeWidth: Float,
    val brushType: BrushType = BrushType.PEN
)

/**
 * Item checklist to-do di dalam catatan.
 */
@Serializable
data class ChecklistItem(
    val id: String,
    val text: String,
    val isChecked: Boolean = false
)

/**
 * Item link eksternal yang disematkan ke dalam catatan.
 */
@Serializable
data class NoteLink(
    val label: String,
    val url: String
)

/**
 * Entitas domain utama untuk satu catatan/memo.
 */
data class Note(
    val id: Long = 0L,
    val title: String = "",
    val content: String = "",
    val folder: String = "Semua Catatan",
    val isPinned: Boolean = false,
    val colorHex: Long = 0xFFFFFFFF,
    val bgColorId: String = "glass",
    val bgPatternId: String = "none",
    val checklist: List<ChecklistItem> = emptyList(),
    val strokes: List<NoteStroke> = emptyList(),
    val images: List<String> = emptyList(),
    val links: List<NoteLink> = emptyList(),
    val reminderAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
