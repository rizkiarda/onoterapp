package com.example.ourdraft.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ourdraft.domain.model.BrushType
import com.example.ourdraft.domain.model.NoteStroke
import com.example.ourdraft.domain.model.StrokePoint
import kotlin.math.hypot

/**
 * Kanvas coretan tangan interaktif (mendukung Pen, Highlighter, dan Eraser)
 * dengan penghalusan kurva Bezier kuadratik. Digunakan ulang oleh Editor utama
 * dan Floating Pop-up Note.
 */
@Composable
fun DrawingCanvas(
    strokes: List<NoteStroke>,
    activeBrush: BrushType,
    activeColorArgb: Long,
    activeStrokeWidth: Float,
    isEraserActive: Boolean,
    onStrokeAdded: (NoteStroke) -> Unit,
    onStrokeErased: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Transparent,
    enabled: Boolean = true
) {
    var activePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }

    Box(modifier = modifier.background(backgroundColor)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (enabled) {
                        Modifier.pointerInput(
                            strokes,
                            activeBrush,
                            activeColorArgb,
                            activeStrokeWidth,
                            isEraserActive
                        ) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    if (isEraserActive) {
                                        findHitStrokeIndex(strokes, offset)?.let(onStrokeErased)
                                    } else {
                                        activePoints = listOf(StrokePoint(offset.x, offset.y))
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pos = change.position
                                    if (isEraserActive) {
                                        findHitStrokeIndex(strokes, pos)?.let(onStrokeErased)
                                    } else {
                                        activePoints = activePoints + StrokePoint(pos.x, pos.y)
                                    }
                                },
                                onDragEnd = {
                                    if (!isEraserActive && activePoints.isNotEmpty()) {
                                        onStrokeAdded(
                                            NoteStroke(
                                                points = activePoints,
                                                colorArgb = activeColorArgb,
                                                strokeWidth = activeStrokeWidth,
                                                brushType = activeBrush
                                            )
                                        )
                                    }
                                    activePoints = emptyList()
                                },
                                onDragCancel = {
                                    activePoints = emptyList()
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            strokes.forEach { stroke ->
                drawSmoothStroke(stroke)
            }
            if (activePoints.isNotEmpty()) {
                drawSmoothStroke(
                    NoteStroke(
                        points = activePoints,
                        colorArgb = activeColorArgb,
                        strokeWidth = activeStrokeWidth,
                        brushType = activeBrush
                    )
                )
            }
        }
    }
}

private fun DrawScope.drawSmoothStroke(stroke: NoteStroke) {
    val points = stroke.points
    if (points.isEmpty()) return

    val baseColor = Color(stroke.colorArgb)
    val drawColor = if (stroke.brushType == BrushType.HIGHLIGHTER) {
        baseColor.copy(alpha = 0.35f)
    } else {
        baseColor
    }
    val width = if (stroke.brushType == BrushType.HIGHLIGHTER) {
        stroke.strokeWidth * 2.5f
    } else {
        stroke.strokeWidth
    }

    if (points.size == 1) {
        drawCircle(
            color = drawColor,
            radius = width / 2f,
            center = Offset(points.first().x, points.first().y)
        )
        return
    }

    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size - 1) {
            val midX = (points[i].x + points[i + 1].x) / 2f
            val midY = (points[i].y + points[i + 1].y) / 2f
            quadraticTo(points[i].x, points[i].y, midX, midY)
        }
        val last = points.last()
        lineTo(last.x, last.y)
    }

    drawPath(
        path = path,
        color = drawColor,
        style = Stroke(
            width = width,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun findHitStrokeIndex(
    strokes: List<NoteStroke>,
    touch: Offset,
    hitRadius: Float = 28f
): Int? {
    for (index in strokes.indices.reversed()) {
        val hit = strokes[index].points.any { pt ->
            hypot(pt.x - touch.x, pt.y - touch.y) <= hitRadius
        }
        if (hit) return index
    }
    return null
}
