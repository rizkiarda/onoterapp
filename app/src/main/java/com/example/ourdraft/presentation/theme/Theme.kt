package com.example.ourdraft.presentation.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF7C68D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEFE9FB),
    onPrimaryContainer = Color(0xFF382873),
    secondary = Color(0xFFD982B5),
    secondaryContainer = Color(0xFFFCE8F0),
    onSecondaryContainer = Color(0xFF4A203A),
    background = Color(0xFFFAF7FB),
    onBackground = Color(0xFF2E2938),
    surface = Color(0xEBFFFEFF),
    onSurface = Color(0xFF2E2938),
    surfaceVariant = Color(0xFFF2ECF8),
    onSurfaceVariant = Color(0xFF766E85),
    outline = Color(0x47B4A5CD)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC1B2FA),
    onPrimary = Color(0xFF221847),
    primaryContainer = Color(0xFF413568),
    onPrimaryContainer = Color(0xFFEDE7FE),
    secondary = Color(0xFFE39BC6),
    secondaryContainer = Color(0xFF3A2836),
    onSecondaryContainer = Color(0xFFFCE8F0),
    background = Color(0xFF14121B),
    onBackground = Color(0xFFF2EEF9),
    surface = Color(0xDC1F1C29),
    onSurface = Color(0xFFF2EEF9),
    surfaceVariant = Color(0xFF2E293D),
    onSurfaceVariant = Color(0xFFA49BB5),
    outline = Color(0x2EAAA0D2)
)

data class NoteBgSwatch(
    val id: String,
    val label: String,
    val color: Color?
)

val NoteBgSwatches = listOf(
    NoteBgSwatch("glass", "Glass", null),
    NoteBgSwatch("white", "Putih Solid", Color(0xFFFFFFFF)),
    NoteBgSwatch("lavender", "Lavender", Color(0xFFEFE9FB)),
    NoteBgSwatch("pink", "Blush Pink", Color(0xFFFCE8EF)),
    NoteBgSwatch("mint", "Mint", Color(0xFFE6F5EE)),
    NoteBgSwatch("sky", "Sky Blue", Color(0xFFE8F3FC)),
    NoteBgSwatch("peach", "Peach", Color(0xFFFDF0E4))
)

val NoteBgPatterns = listOf(
    "none" to "Polos",
    "lined" to "Garis",
    "grid" to "Kotak",
    "dotted" to "Titik"
)

fun resolveNoteCardColors(
    bgColorId: String,
    indexInGrid: Int,
    isDarkTheme: Boolean
): Triple<Color, Color, Color> {
    val swatch = NoteBgSwatches.find { it.id == bgColorId }
    if (swatch != null && swatch.color != null) {
        // Kartu solid pastel terang selalu memakai teks gelap agar kontras saat Night Mode
        return Triple(swatch.color, Color(0xFF2E2938), Color(0xFF5F576D))
    }
    val defaultCardColor = if (indexInGrid % 2 == 1) {
        if (isDarkTheme) Color(0xA63A2836) else Color(0xB8FCE8F0)
    } else {
        if (isDarkTheme) Color(0xC21F1C29) else Color(0xC8FFFEFF)
    }
    val textColor = if (isDarkTheme) Color(0xFFF2EEF9) else Color(0xFF2E2938)
    val mutedColor = if (isDarkTheme) Color(0xFFA49BB5) else Color(0xFF766E85)
    return Triple(defaultCardColor, textColor, mutedColor)
}

@Composable
fun OurDraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

/**
 * Latar belakang gradasi pastel ambient lembut (serasi dengan Web Preview).
 */
@Composable
fun PastelAmbientBackground(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val baseBg = if (isDarkTheme) Color(0xFF14121B) else Color(0xFFFAF7FB)
    val glow1 = if (isDarkTheme) Color(0x454C3A7D) else Color(0x8CE2D4FC)
    val glow2 = if (isDarkTheme) Color(0x35693758) else Color(0x7AFCE0EC)
    val glow3 = if (isDarkTheme) Color(0x302A554E) else Color(0x73D6F2EA)

    Box(modifier = modifier.background(baseBg)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow1, Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.12f),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.12f),
                radius = size.maxDimension * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow2, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.22f),
                    radius = size.maxDimension * 0.5f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.22f),
                radius = size.maxDimension * 0.5f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow3, Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.86f),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(size.width * 0.78f, size.height * 0.86f),
                radius = size.maxDimension * 0.55f
            )
        }
        content()
    }
}

fun DrawScope.drawNotePattern(patternId: String) {
    if (patternId == "none") return
    val lineColor = Color(0x248C7DAA)
    val dotColor = Color(0x388C7DAA)
    when (patternId) {
        "lined" -> {
            val step = 28.dp.toPx()
            var y = step
            while (y < size.height) {
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                y += step
            }
        }
        "grid" -> {
            val step = 24.dp.toPx()
            var x = step
            while (x < size.width) {
                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                y += step
            }
        }
        "dotted" -> {
            val step = 18.dp.toPx()
            val r = 1.3.dp.toPx()
            var x = step * 0.5f
            while (x < size.width) {
                var y = step * 0.5f
                while (y < size.height) {
                    drawCircle(dotColor, radius = r, center = Offset(x, y))
                    y += step
                }
                x += step
            }
        }
    }
}
