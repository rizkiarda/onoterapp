package com.example.ourdraft.data.local

import com.example.ourdraft.domain.model.BrushType
import com.example.ourdraft.domain.model.ChecklistItem
import com.example.ourdraft.domain.model.NoteStroke
import com.example.ourdraft.domain.model.StrokePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeSerializerTest {

    @Test
    fun encodeAndDecodeStrokes_preservesPointsAndBrushType() {
        val original = listOf(
            NoteStroke(
                points = listOf(StrokePoint(10f, 20f), StrokePoint(30f, 40f)),
                colorArgb = 0xFF1A73E8,
                strokeWidth = 8f,
                brushType = BrushType.HIGHLIGHTER
            )
        )

        val encoded = StrokeSerializer.encodeStrokes(original)
        val decoded = StrokeSerializer.decodeStrokes(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun encodeAndDecodeChecklist_preservesCheckedState() {
        val original = listOf(
            ChecklistItem(id = "1", text = "Selesaikan UI", isChecked = true),
            ChecklistItem(id = "2", text = "Test Floating Note", isChecked = false)
        )

        val encoded = StrokeSerializer.encodeChecklist(original)
        val decoded = StrokeSerializer.decodeChecklist(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun decodeInvalidOrBlankJson_returnsEmptyListSafely() {
        assertTrue(StrokeSerializer.decodeStrokes("").isEmpty())
        assertTrue(StrokeSerializer.decodeStrokes("invalid-json").isEmpty())
        assertTrue(StrokeSerializer.decodeChecklist("invalid-json").isEmpty())
    }
}
