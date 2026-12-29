package com.morph.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class MorphThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

private fun MorphColors.toDarkColorScheme() = darkColorScheme(
    primary = accentSolid,
    onPrimary = onAccentSolid,
    secondary = textSecondary,
    onSecondary = backgroundTop,
    background = backgroundTop,
    onBackground = textPrimary,
    surface = backgroundMid,
    onSurface = textPrimary,
    surfaceVariant = glassSurface,
    onSurfaceVariant = textSecondary,
    outline = glassBorderEnd
)

private fun MorphColors.toLightColorScheme() = lightColorScheme(
    primary = accentSolid,
    onPrimary = onAccentSolid,
    secondary = textSecondary,
    onSecondary = backgroundTop,
    background = backgroundTop,
    onBackground = textPrimary,
    surface = backgroundMid,
    onSurface = textPrimary,
    surfaceVariant = glassSurface,
    onSurfaceVariant = textSecondary,
    outline = glassBorderEnd
)

/**
 * Root theme for MORPH. Defaults to [MorphThemeMode.SYSTEM] so the app automatically
 * follows the phone's Dark/Light mode setting.
 */
@Composable
fun MorphTheme(
    themeMode: MorphThemeMode = MorphThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        MorphThemeMode.SYSTEM -> systemDark
        MorphThemeMode.DARK -> true
        MorphThemeMode.LIGHT -> false
    }

    val morphColors = if (useDark) MorphDarkColors else MorphLightColors
    val colorScheme = if (useDark) morphColors.toDarkColorScheme() else morphColors.toLightColorScheme()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalMorphColors provides morphColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MorphTypography,
            shapes = MorphShapes,
            content = content
        )
    }
}

object MorphThemeTokens {
    val colors: MorphColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMorphColors.current
}
