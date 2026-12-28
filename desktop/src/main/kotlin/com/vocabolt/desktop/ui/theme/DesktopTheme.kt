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
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.sp
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.ThemeMode

val FigtreeFontFamily = FontFamily(
    Font("fonts/figtree_regular.ttf", FontWeight.Normal),
    Font("fonts/figtree_medium.ttf", FontWeight.Medium),
    Font("fonts/figtree_semibold.ttf", FontWeight.SemiBold),
    Font("fonts/figtree_bold.ttf", FontWeight.Bold),
    Font("fonts/figtree_extrabold.ttf", FontWeight.ExtraBold)
)

/** Fonetik/IPA satırı tüm glifleri doğru çizmek için sistem fontunu kullanır. */
val IpaFontFamily = FontFamily.SansSerif

@Immutable
data class VocaColors(
    val isDark: Boolean,
    val bg: Color,
    val panel: Color,
    val raised: Color,
    val line: Color,
    val text: Color,
    val dim: Color,
    val accent: Color,
    val accentHover: Color,
    val accentText: Color,
    val onAccent: Color,
    val ok: Color,
    val okSoft: Color,
    val bad: Color,
    val badSoft: Color,
    val bgArgb: Long,
    val lineArgb: Long,
    val panelArgb: Long
)

private fun paletteToColors(p: DesignTokens.Palette, isDark: Boolean) = VocaColors(
    isDark = isDark,
    bg = Color(p.bg),
    panel = Color(p.panel),
    raised = Color(p.raised),
    line = Color(p.line),
    text = Color(p.text),
    dim = Color(p.dim),
    accent = Color(p.accent),
    accentHover = Color(p.accentHover),
    accentText = Color(p.accentText),
    onAccent = Color(p.onAccent),
    ok = Color(p.ok),
    okSoft = Color(p.okSoft),
    bad = Color(p.bad),
    badSoft = Color(p.badSoft),
    bgArgb = p.bg,
    lineArgb = p.line,
    panelArgb = p.panel
)

private val LightVocaColors = paletteToColors(DesignTokens.Light, isDark = false)
private val DarkVocaColors = paletteToColors(DesignTokens.Dark, isDark = true)
private val AmoledVocaColors = paletteToColors(DesignTokens.Amoled, isDark = true)

private fun buildLightScheme(c: VocaColors) = lightColorScheme(
    primary = c.accent,
    onPrimary = c.onAccent,
    primaryContainer = c.raised,
    onPrimaryContainer = c.accentText,
    secondary = c.text,
    onSecondary = c.panel,
    tertiary = c.ok,
    onTertiary = Color.White,
    background = c.bg,
    onBackground = c.text,
    surface = c.panel,
    onSurface = c.text,
    surfaceVariant = c.raised,
    onSurfaceVariant = c.dim,
    outline = c.line,
    outlineVariant = c.line,
    error = c.bad,
    onError = Color.White
)

private fun buildDarkScheme(c: VocaColors) = darkColorScheme(
    primary = c.accent,
    onPrimary = c.onAccent,
    primaryContainer = c.raised,
    onPrimaryContainer = c.accentText,
    secondary = c.text,
    onSecondary = c.bg,
    tertiary = c.ok,
    onTertiary = Color(0xFF0A1F10),
    background = c.bg,
    onBackground = c.text,
    surface = c.panel,
    onSurface = c.text,
    surfaceVariant = c.raised,
    onSurfaceVariant = c.dim,
    outline = c.line,
    outlineVariant = c.line,
    error = c.bad,
    onError = Color.White
)

private val LightScheme = buildLightScheme(LightVocaColors)
private val DarkScheme = buildDarkScheme(DarkVocaColors)
private val AmoledScheme = buildDarkScheme(AmoledVocaColors)

private val VocaTypography = Typography(
    displayLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 72.sp, lineHeight = 72.sp, letterSpacing = (-2.5).sp),
    displaySmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.6).sp),
    headlineLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

val LocalVocaColors = staticCompositionLocalOf { DarkVocaColors }
val LocalVocaStrings = staticCompositionLocalOf { com.snapword.app.i18n.TurkishStrings }

object VocaTheme {
    val colors: VocaColors
        @Composable get() = LocalVocaColors.current
    val strings: com.snapword.app.i18n.AppStrings
        @Composable get() = LocalVocaStrings.current
}

fun resolveIsDark(themeMode: ThemeMode, systemDark: Boolean): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK, ThemeMode.AMOLED -> true
}

@Composable
fun VocaBoltTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appLanguage: com.snapword.app.domain.AppLanguage = com.snapword.app.domain.AppLanguage.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = resolveIsDark(themeMode, isSystemInDarkTheme())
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
    val resolvedStrings = com.snapword.app.i18n.stringsFor(appLanguage)
    CompositionLocalProvider(
        LocalVocaColors provides colors,
        LocalVocaStrings provides resolvedStrings
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = VocaTypography,
            content = content
        )
    }
}
