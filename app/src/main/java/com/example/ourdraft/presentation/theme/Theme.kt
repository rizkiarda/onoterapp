package com.example.ourdraft.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF8B78D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEFE9FB),
    onPrimaryContainer = Color(0xFF3D2C7A),
    secondary = Color(0xFF7C7284),
    background = Color(0xFFFDF8F5),
    surface = Color(0xFFFFFDFC),
    surfaceVariant = Color(0xFFF6EEF5)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC5B6F6),
    onPrimary = Color(0xFF271C4D),
    primaryContainer = Color(0xFF3B2F63),
    onPrimaryContainer = Color(0xFFEFE9FB),
    secondary = Color(0xFFB0A6BC),
    background = Color(0xFF1B1822),
    surface = Color(0xFF24202D),
    surfaceVariant = Color(0xFF2F2A3A)
)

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
