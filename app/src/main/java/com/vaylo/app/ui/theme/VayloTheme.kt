package com.vaylo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VayloColors = darkColorScheme(
    primary = Color(0xFFFFCC80),
    onPrimary = Color(0xFF251607),
    surface = Color(0xFF17191C),
    onSurface = Color(0xFFF4F0E9),
    surfaceContainer = Color(0xFF22262A),
    onSurfaceVariant = Color(0xFFC9C6C1),
    outlineVariant = Color(0xFF464A50),
)

@Composable
fun VayloTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = VayloColors, content = content)
}
