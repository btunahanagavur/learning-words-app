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
    val cardBorder: Color,
    val buttonShadow: Color,
    val streakOrange: Color,
    val streakSoftBg: Color,
    val successGreen: Color,
    val successShadow: Color,
    val successSoftBg: Color,
    val dangerRed: Color,
    val dangerShadow: Color,
    val dangerSoftBg: Color,
    val infoSky: Color,
    val infoShadow: Color,
    val infoSoftBg: Color,
    val violetAccent: Color,
    val violetSoftBg: Color,
    val softAccentBg: Color,
    val subtleText: Color
)

private val LightSnapColors = SnapColors(
    isDark = false,
    cardBorder = LightBorder,
    buttonShadow = Color(0xFFD0D7E6),
    streakOrange = Amber600,
    streakSoftBg = AmberSoftLight,
    successGreen = Emerald500,
    successShadow = Emerald600,
    successSoftBg = EmeraldSoftLight,
    dangerRed = Coral500,
    dangerShadow = Coral600,
    dangerSoftBg = CoralSoftLight,
    infoSky = Sky500,
    infoShadow = Sky600,
    infoSoftBg = SkySoftLight,
    violetAccent = Violet500,
    violetSoftBg = VioletSoftLight,
    softAccentBg = IndigoSoftLight,
    subtleText = LightTextSecondary
)

private val DarkSnapColors = SnapColors(
    isDark = true,
    cardBorder = DarkBorder,
    buttonShadow = Color(0xFF141824),
    streakOrange = Amber500,
    streakSoftBg = AmberSoftDark,
    successGreen = Emerald400,
    successShadow = Emerald600,
    successSoftBg = EmeraldSoftDark,
    dangerRed = Coral500,
    dangerShadow = Color(0xFFB91C1C),
    dangerSoftBg = CoralSoftDark,
    infoSky = Sky500,
    infoShadow = Sky600,
    infoSoftBg = SkySoftDark,
    violetAccent = Violet500,
    violetSoftBg = VioletSoftDark,
    softAccentBg = IndigoSoftDark,
    subtleText = DarkTextSecondary
)

private val AmoledSnapColors = DarkSnapColors.copy(
    cardBorder = AmoledBorder,
    buttonShadow = Color(0xFF0A0C12)
)

private val LightScheme = lightColorScheme(
    primary = Indigo500,
    onPrimary = Color.White,
    primaryContainer = IndigoSoftLight,
    onPrimaryContainer = Indigo600,
    secondary = Emerald500,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSoftLight,
    onSecondaryContainer = Emerald600,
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
    secondary = Emerald400,
    onSecondary = Color(0xFF062512),
    secondaryContainer = EmeraldSoftDark,
    onSecondaryContainer = Emerald400,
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

val LocalSnapColors = staticCompositionLocalOf { LightSnapColors }

object SnapTheme {
    val colors: SnapColors
        @Composable get() = LocalSnapColors.current
}

@Composable
fun SnapWordTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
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

    val view = LocalView.current
    if (updateSystemBars && !view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalSnapColors provides snapColors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SnapTypography,
            content = content
        )
    }
}
