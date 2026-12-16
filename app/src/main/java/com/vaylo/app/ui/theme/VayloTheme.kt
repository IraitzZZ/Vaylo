package com.vaylo.app.ui.theme

import androidx.compose.material3.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import com.vaylo.app.R

private val night = darkColorScheme(
    primary = Color(0xFF92C2FF), onPrimary = Color(0xFF03234A),
    primaryContainer = Color(0xFF193451), onPrimaryContainer = Color(0xFFDCEBFF),
    secondaryContainer = Color(0xFF24446B), onSecondaryContainer = Color(0xFFE2EFFF),
    background = Color(0xFF080B10), surface = Color(0xFF080B10),
    onSurface = Color(0xFFF6F8FD), surfaceContainer = Color(0xFF181D25),
    surfaceContainerHigh = Color(0xFF202833), surfaceContainerHighest = Color(0xFF28313D),
    onSurfaceVariant = Color(0xFFB5BECD), outline = Color(0xFF8994A6),
    outlineVariant = Color(0xFF343E4C),
)

private val day = lightColorScheme(
    primary = Color(0xFF005DCB), onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEBFF), onPrimaryContainer = Color(0xFF123665),
    secondaryContainer = Color(0xFFDDEBFF), onSecondaryContainer = Color(0xFF003C87),
    background = Color(0xFFF1F3F8), surface = Color(0xFFF1F3F8),
    onSurface = Color(0xFF101825), surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF9FAFF), surfaceContainerHighest = Color(0xFFE9EDF4),
    onSurfaceVariant = Color(0xFF515E72), outline = Color(0xFF758195),
    outlineVariant = Color(0xFFD8DFE9),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val manrope = FontFamily(
    Font(R.font.manrope, FontWeight.Medium),
    Font(R.font.manrope, FontWeight.ExtraBold),
)
private val type = Typography().run {
    copy(
        headlineLarge = headlineLarge.copy(fontSize = 35.sp, lineHeight = 40.sp, letterSpacing = (-1.4).sp, fontFamily = manrope, fontWeight = FontWeight.ExtraBold),
        titleLarge = titleLarge.copy(fontSize = 21.sp, letterSpacing = (-.65).sp, fontFamily = manrope, fontWeight = FontWeight.ExtraBold),
        titleMedium = titleMedium.copy(fontFamily = manrope, fontWeight = FontWeight.ExtraBold),
        bodyLarge = bodyLarge.copy(fontFamily = manrope),
        bodyMedium = bodyMedium.copy(fontFamily = manrope),
        labelLarge = labelLarge.copy(fontFamily = manrope, fontWeight = FontWeight.ExtraBold),
        labelMedium = labelMedium.copy(fontFamily = manrope),
    )
}

@Composable
fun VayloTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) night else day, shapes = shapes, typography = type, content = content)
}
