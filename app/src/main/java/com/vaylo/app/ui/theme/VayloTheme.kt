package com.vaylo.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vaylo.app.R

internal val VayloRed = Color(0xFFC91532)

private val night = darkColorScheme(
    primary = Color(0xFFFF7587), onPrimary = Color(0xFF280811),
    primaryContainer = Color(0xFF391D26), onPrimaryContainer = Color(0xFFFFBAC4),
    secondary = Color(0xFFCFC5C9), onSecondary = Color(0xFF2C272A),
    secondaryContainer = Color(0xFF29252A), onSecondaryContainer = Color(0xFFF7F1F4),
    tertiary = Color(0xFFD8CFD3), onTertiary = Color(0xFF292428),
    tertiaryContainer = Color(0xFF302B30), onTertiaryContainer = Color(0xFFF7F1F4),
    background = Color(0xFF111013), onBackground = Color(0xFFF9F6F7),
    surface = Color(0xFF111013), onSurface = Color(0xFFF9F6F7),
    surfaceContainerLowest = Color(0xFF0D0C0F), surfaceContainerLow = Color(0xFF171519),
    surfaceContainer = Color(0xFF1D1B20), surfaceContainerHigh = Color(0xFF242126),
    surfaceContainerHighest = Color(0xFF2C292E),
    onSurfaceVariant = Color(0xFFBDB6BF), outline = Color(0xFF8F8792),
    outlineVariant = Color(0xFF39353D),
    error = Color(0xFFFFA2AD), onError = Color(0xFF3B0712),
    errorContainer = Color(0xFF541525), onErrorContainer = Color(0xFFFFDADD),
    inverseSurface = Color(0xFFF8F5F6), inverseOnSurface = Color(0xFF221E22),
    inversePrimary = VayloRed,
)

private val day = lightColorScheme(
    primary = VayloRed, onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE6EA), onPrimaryContainer = Color(0xFF8E1027),
    secondary = Color(0xFF62565C), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0EBEE), onSecondaryContainer = Color(0xFF292429),
    tertiary = Color(0xFF62565C), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0EBEE), onTertiaryContainer = Color(0xFF292429),
    background = Color(0xFFF8F6F7), onBackground = Color(0xFF19161A),
    surface = Color(0xFFF8F6F7), onSurface = Color(0xFF19161A),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFBF9FA),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFF4EFF2),
    surfaceContainerHighest = Color(0xFFEEE9ED),
    onSurfaceVariant = Color(0xFF615861), outline = Color(0xFF807581),
    outlineVariant = Color(0xFFE2DAE0),
    error = Color(0xFFAD1830), onError = Color.White,
    errorContainer = Color(0xFFFFE0E5), onErrorContainer = Color(0xFF570018),
    inverseSurface = Color(0xFF2C272C), inverseOnSurface = Color(0xFFF8F2F5),
    inversePrimary = Color(0xFFFF7587),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@OptIn(ExperimentalTextApi::class)
private val manrope = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(R.font.manrope, weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    }
)
private val type = Typography().run {
    copy(
        headlineLarge = headlineLarge.copy(fontSize = 34.sp, lineHeight = 38.sp,
            letterSpacing = (-1.25).sp, fontFamily = manrope, fontWeight = FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontSize = 27.sp, lineHeight = 32.sp,
            letterSpacing = (-.8).sp, fontFamily = manrope, fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp,
            letterSpacing = (-.5).sp, fontFamily = manrope, fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontFamily = manrope, fontWeight = FontWeight.Bold),
        bodyLarge = bodyLarge.copy(fontFamily = manrope),
        bodyMedium = bodyMedium.copy(fontFamily = manrope, lineHeight = 21.sp),
        labelLarge = labelLarge.copy(fontFamily = manrope, fontWeight = FontWeight.Bold),
        labelMedium = labelMedium.copy(fontFamily = manrope, fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun VayloTheme(appearance: String = "Sistema", content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (appearance == "Oscuro" || (appearance == "Sistema" && isSystemInDarkTheme())) night else day,
        shapes = shapes,
        typography = type,
        content = content,
    )
}
