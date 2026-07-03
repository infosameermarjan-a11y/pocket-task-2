package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MonochromeColorScheme = lightColorScheme(
    primary = Color(0xFF111111),       // Obsidian Black
    onPrimary = Color.White,
    background = Color.White,          // Solid pure white background
    onBackground = Color(0xFF111111),  // Obsidian Black
    surface = Color(0xFFF9F9F9),       // Ultra-light off-white
    onSurface = Color(0xFF111111),     // Obsidian Black
    outline = Color(0xFF111111),       // Obsidian Black outline
    surfaceVariant = Color(0xFFF9F9F9),
    onSurfaceVariant = Color(0xFF666666) // Soft neutral gray
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MonochromeColorScheme,
        typography = Typography,
        content = content
    )
}
