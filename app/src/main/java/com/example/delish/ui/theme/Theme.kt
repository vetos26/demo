package com.example.delish.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DelishColors = lightColorScheme(
    primary = Color(0xFFFF7043),
    onPrimary = Color.White,
    secondary = Color(0xFF46745C),
    onSecondary = Color.White,
    background = Color(0xFFFFF9F3),
    onBackground = Color(0xFF25211E),
    surface = Color.White,
    onSurface = Color(0xFF25211E),
    surfaceVariant = Color(0xFFFFF0E9),
    onSurfaceVariant = Color(0xFF8C8580)
)

@Composable
fun DelishTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DelishColors,
        content = content
    )
}
