package com.vocabolt.ui.theme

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
import com.snapword.app.design.DesignTokens
import com.snapword.app.domain.AppLanguage
import com.snapword.app.domain.ThemeMode
import com.snapword.app.i18n.AppStrings
import com.snapword.app.i18n.TurkishStrings
import com.snapword.app.i18n.stringsFor
import com.vocabolt.ui.resources.Res
import com.vocabolt.ui.resources.figtree_bold
import com.vocabolt.ui.resources.figtree_extrabold
import com.vocabolt.ui.resources.figtree_medium
import com.vocabolt.ui.resources.figtree_regular
import com.vocabolt.ui.resources.figtree_semibold
import org.jetbrains.compose.resources.Font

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
    val badSoft: Color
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
    badSoft = Color(p.badSoft)
)

private val LightVocaColors = paletteToColors(DesignTokens.Light, isDark = false)
private val DarkVocaColors = paletteToColors(DesignTokens.Dark, isDark = true)
private val AmoledVocaColors = paletteToColors(DesignTokens.Amoled, isDark = true)

private fun lightScheme(c: VocaColors) = lightColorScheme(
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

private fun darkScheme(c: VocaColors) = darkColorScheme(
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

val LocalVocaColors = staticCompositionLocalOf { DarkVocaColors }
val LocalVocaStrings = staticCompositionLocalOf<AppStrings> { TurkishStrings }

object VocaTheme {
    val colors: VocaColors
        @Composable get() = LocalVocaColors.current
    val strings: AppStrings
        @Composable get() = LocalVocaStrings.current
}

@Composable
private fun rememberFigtreeTypography(): Typography {
    val family = FontFamily(
        Font(Res.font.figtree_regular, FontWeight.Normal),
        Font(Res.font.figtree_medium, FontWeight.Medium),
        Font(Res.font.figtree_semibold, FontWeight.SemiBold),
        Font(Res.font.figtree_bold, FontWeight.Bold),
        Font(Res.font.figtree_extrabold, FontWeight.ExtraBold)
    )
    return Typography(
        displayLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.ExtraBold, fontSize = 60.sp, lineHeight = 64.sp, letterSpacing = (-2).sp),
        displaySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
        headlineLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp),
        headlineMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
        headlineSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
        titleLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
        titleMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        titleSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
        bodyLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        labelLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
        labelMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
    )
}

@Composable
fun VocaIosTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val colors = when {
        !dark -> LightVocaColors
        themeMode == ThemeMode.AMOLED -> AmoledVocaColors
        else -> DarkVocaColors
    }
    val scheme = when {
        !dark -> lightScheme(colors)
        themeMode == ThemeMode.AMOLED -> darkScheme(colors)
        else -> darkScheme(colors)
    }
    val resolvedStrings = stringsFor(appLanguage)
    val typography = rememberFigtreeTypography()

    CompositionLocalProvider(
        LocalVocaColors provides colors,
        LocalVocaStrings provides resolvedStrings
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            content = content
        )
    }
}
