package com.snapword.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.snapword.app.domain.ThemeMode

@Immutable
data class SnapColors(
    val isDark: Boolean,
    val bg: Color,
    val panel: Color,
    val raised: Color,
    val line: Color,
    val text: Color,
    val dim: Color,
    val accent: Color,
    val accentText: Color,
    val onAccent: Color,
    val ok: Color,
    val okSoft: Color,
    val bad: Color,
    val badSoft: Color,
    // Semantic compatibility aliases pointing strictly to the new neutral + yellow palette
    val cardBorder: Color = line,
    val buttonShadow: Color = line,
    val streakOrange: Color = accentText,
    val streakSoftBg: Color = raised,
    val successGreen: Color = ok,
    val successShadow: Color = ok,
    val successSoftBg: Color = okSoft,
    val dangerRed: Color = bad,
    val dangerShadow: Color = bad,
    val dangerSoftBg: Color = badSoft,
    val infoSky: Color = accentText,
    val infoShadow: Color = line,
    val infoSoftBg: Color = raised,
    val violetAccent: Color = accentText,
    val violetSoftBg: Color = raised,
    val softAccentBg: Color = raised,
    val subtleText: Color = dim
)

private val LightSnapColors = SnapColors(
    isDark = false,
    bg = LightBg,
    panel = LightSurface,
    raised = LightSurfaceVariant,
    line = LightBorder,
    text = LightTextPrimary,
    dim = LightTextSecondary,
    accent = AccentYellow,
    accentText = AccentTextLight,
    onAccent = OnAccentDark,
    ok = OkLight,
    okSoft = OkLightSoft,
    bad = BadLight,
    badSoft = BadLightSoft
)

private val DarkSnapColors = SnapColors(
    isDark = true,
    bg = DarkBg,
    panel = DarkSurface,
    raised = DarkSurfaceVariant,
    line = DarkBorder,
    text = DarkTextPrimary,
    dim = DarkTextSecondary,
    accent = AccentYellow,
    accentText = AccentYellow,
    onAccent = OnAccentDark,
    ok = OkDark,
    okSoft = OkDarkSoft,
    bad = BadDark,
    badSoft = BadDarkSoft
)

private val AmoledSnapColors = DarkSnapColors.copy(
    bg = AmoledBg,
    panel = AmoledSurface,
    raised = AmoledSurfaceVariant,
    line = AmoledBorder,
    cardBorder = AmoledBorder,
    buttonShadow = AmoledBorder,
    streakSoftBg = AmoledSurfaceVariant,
    infoSoftBg = AmoledSurfaceVariant,
    violetSoftBg = AmoledSurfaceVariant,
    softAccentBg = AmoledSurfaceVariant
)

private val LightScheme = lightColorScheme(
    primary = AccentYellow,
    onPrimary = OnAccentDark,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = AccentTextLight,
    secondary = LightTextPrimary,
    onSecondary = LightSurface,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTextPrimary,
    tertiary = OkLight,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = BadLight,
    onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = AccentYellow,
    onPrimary = OnAccentDark,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = AccentYellow,
    secondary = DarkTextPrimary,
    onSecondary = DarkBg,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = OkDark,
    onTertiary = Color(0xFF0A1F10),
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = BadDark,
    onError = Color.White
)

private val AmoledScheme = DarkScheme.copy(
    background = AmoledBg,
    surface = AmoledSurface,
    surfaceVariant = AmoledSurfaceVariant,
    outline = AmoledBorder,
    outlineVariant = AmoledBorder
)

val LocalSnapColors = staticCompositionLocalOf { DarkSnapColors }
val LocalSnapStrings = staticCompositionLocalOf { com.snapword.app.i18n.TurkishStrings }

object SnapTheme {
    val colors: SnapColors
        @Composable get() = LocalSnapColors.current
    val strings: com.snapword.app.i18n.AppStrings
        @Composable get() = LocalSnapStrings.current
}

@Composable
fun SnapWordTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appLanguage: com.snapword.app.domain.AppLanguage = com.snapword.app.domain.AppLanguage.SYSTEM,
    updateSystemBars: Boolean = true,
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
    val snapColors = when {
        !dark -> LightSnapColors
        themeMode == ThemeMode.AMOLED -> AmoledSnapColors
        else -> DarkSnapColors
    }
    val resolvedStrings = com.snapword.app.i18n.stringsFor(appLanguage)

    val view = LocalView.current
    if (updateSystemBars && !view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(
        LocalSnapColors provides snapColors,
        LocalSnapStrings provides resolvedStrings
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SnapTypography,
            content = content
        )
    }
}
