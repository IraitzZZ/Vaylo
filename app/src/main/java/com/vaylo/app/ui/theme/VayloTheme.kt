package com.vaylo.app.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import com.vaylo.app.R

private val colors = darkColorScheme(
    primary = Color(0xFFFF7966), onPrimary = Color(0xFF24100E),
    primaryContainer = Color(0xFF49232A), onPrimaryContainer = Color(0xFFFFD2C9),
    secondaryContainer = Color(0xFF532832), onSecondaryContainer = Color(0xFFFFD2C9),
    background = Color(0xFF0D0B0D), surface = Color(0xFF0D0B0D),
    onSurface = Color(0xFFF4F3F5), surfaceContainer = Color(0xFF1B191E),
    surfaceContainerHigh = Color(0xFF272329), surfaceContainerHighest = Color(0xFF362C32),
    onSurfaceVariant = Color(0xFFC6BBC9), outline = Color(0xFF998892),
    outlineVariant = Color(0xFF483A41),
)

private val manrope = FontFamily(
    Font(R.font.manrope, FontWeight.Medium),
    Font(R.font.manrope, FontWeight.ExtraBold),
)
private val type = Typography().run {
    copy(
        headlineLarge = headlineLarge.copy(fontFamily = manrope, fontWeight = FontWeight.ExtraBold),
        titleLarge = titleLarge.copy(fontFamily = manrope, fontWeight = FontWeight.ExtraBold),
        titleMedium = titleMedium.copy(fontFamily = manrope, fontWeight = FontWeight.ExtraBold),
        bodyLarge = bodyLarge.copy(fontFamily = manrope),
        bodyMedium = bodyMedium.copy(fontFamily = manrope),
        labelLarge = labelLarge.copy(fontFamily = manrope, fontWeight = FontWeight.ExtraBold),
        labelMedium = labelMedium.copy(fontFamily = manrope),
    )
}

@Composable
fun VayloTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}
