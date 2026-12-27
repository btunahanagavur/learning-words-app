package com.vocabolt.desktop.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.snapword.app.domain.ThemeMode

val Indigo500 = Color(0xFF5B4DF7)
val Indigo600 = Color(0xFF4536E0)
val Indigo400 = Color(0xFF8175FF)
val Indigo300 = Color(0xFFA69CFF)
val IndigoSoftLight = Color(0xFFEEECFF)
val IndigoSoftDark = Color(0xFF232048)

val Emerald500 = Color(0xFF16A34A)
val Emerald400 = Color(0xFF22C55E)
val EmeraldSoftLight = Color(0xFFDCFCE7)
val EmeraldSoftDark = Color(0xFF102E1C)

val Amber500 = Color(0xFFF59E0B)
val Amber600 = Color(0xFFD97706)
val AmberSoftLight = Color(0xFFFEF3C7)
val AmberSoftDark = Color(0xFF36270B)

val Coral500 = Color(0xFFEF4444)
val CoralSoftLight = Color(0xFFFEE2E2)
val CoralSoftDark = Color(0xFF381616)

val Sky500 = Color(0xFF0EA5E9)
val SkySoftLight = Color(0xFFE0F2FE)
val SkySoftDark = Color(0xFF0F2A3A)

val LightBg = Color(0xFFF7F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEF1F7)
val LightBorder = Color(0xFFE1E6F0)
val LightTextPrimary = Color(0xFF111827)
val LightTextSecondary = Color(0xFF5A6577)

val DarkBg = Color(0xFF0F121A)
val DarkSurface = Color(0xFF171B26)
val DarkSurfaceVariant = Color(0xFF222838)
val DarkBorder = Color(0xFF2D354A)
val DarkTextPrimary = Color(0xFFF3F4F6)
val DarkTextSecondary = Color(0xFF9BA5B8)

val AmoledBg = Color(0xFF000000)
val AmoledSurface = Color(0xFF101218)
val AmoledSurfaceVariant = Color(0xFF1A1D26)
val AmoledBorder = Color(0xFF252A38)

@Immutable
data class VocaColors(
    val isDark: Boolean,
    val cardBorder: Color,
    val streakOrange: Color,
    val streakSoftBg: Color,
    val successGreen: Color,
    val successSoftBg: Color,
    val dangerRed: Color,
    val dangerSoftBg: Color,
    val infoSky: Color,
    val infoSoftBg: Color,
    val softAccentBg: Color,
    val subtleText: Color
)

private val LightVocaColors = VocaColors(
    isDark = false,
    cardBorder = LightBorder,
    streakOrange = Amber600,
    streakSoftBg = AmberSoftLight,
    successGreen = Emerald500,
    successSoftBg = EmeraldSoftLight,
    dangerRed = Coral500,
    dangerSoftBg = CoralSoftLight,
    infoSky = Sky500,
    infoSoftBg = SkySoftLight,
    softAccentBg = IndigoSoftLight,
    subtleText = LightTextSecondary
)

private val DarkVocaColors = VocaColors(
    isDark = true,
    cardBorder = DarkBorder,
    streakOrange = Amber500,
    streakSoftBg = AmberSoftDark,
    successGreen = Emerald400,
    successSoftBg = EmeraldSoftDark,
    dangerRed = Coral500,
    dangerSoftBg = CoralSoftDark,
    infoSky = Sky500,
    infoSoftBg = SkySoftDark,
    softAccentBg = IndigoSoftDark,
    subtleText = DarkTextSecondary
)

private val AmoledVocaColors = DarkVocaColors.copy(cardBorder = AmoledBorder)

private val LightScheme = lightColorScheme(
    primary = Indigo500,
    onPrimary = Color.White,
    primaryContainer = IndigoSoftLight,
    onPrimaryContainer = Indigo600,
    secondary = Indigo500,
    onSecondary = Color.White,
    tertiary = Amber500,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = Coral500,
    onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = Indigo400,
    onPrimary = Color(0xFF110C3A),
    primaryContainer = IndigoSoftDark,
    onPrimaryContainer = Indigo300,
    secondary = Indigo400,
    onSecondary = Color(0xFF110C3A),
    tertiary = Amber500,
    onTertiary = Color(0xFF281800),
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = Coral500,
    onError = Color.White
)

private val AmoledScheme = DarkScheme.copy(
    background = AmoledBg,
    surface = AmoledSurface,
    surfaceVariant = AmoledSurfaceVariant,
    outline = AmoledBorder
)

private val VocaTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

val LocalVocaColors = staticCompositionLocalOf { LightVocaColors }

object VocaTheme {
    val colors: VocaColors
        @Composable get() = LocalVocaColors.current
}

@Composable
fun VocaBoltTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val scheme = when {
        !dark -> LightScheme
        themeMode == ThemeMode.AMOLED -> AmoledScheme
        else -> DarkScheme
    }
    val colors = when {
        !dark -> LightVocaColors
        themeMode == ThemeMode.AMOLED -> AmoledVocaColors
        else -> DarkVocaColors
    }
    CompositionLocalProvider(LocalVocaColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = VocaTypography,
            content = content
        )
    }
}
