package com.morph.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Monochrome Liquid Glass palette for MORPH.
 * Supports Obsidian (Dark) and Pearl (Light) surfaces with crisp hairline borders
 * and neutral silver/graphite accents.
 */
@Immutable
data class MorphColors(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassSurfacePressed: Color,
    val glassBorderStart: Color,
    val glassBorderEnd: Color,
    val navBarSurface: Color,
    val navBarIndicator: Color,
    val navBarBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentSolid: Color,
    val onAccentSolid: Color,
    val divider: Color,
    val shadowTint: Color,
    val badgeSurface: Color,
    val modalSurface: Color,
    val modalInputSurface: Color
)

val MorphDarkColors = MorphColors(
    isDark = true,
    backgroundTop = Color(0xFF000000),
    backgroundMid = Color(0xFF0B0B0D),
    backgroundBottom = Color(0xFF050506),
    orbPrimary = Color(0xFFFFFFFF).copy(alpha = 0.08f),
    orbSecondary = Color(0xFFB4B4BC).copy(alpha = 0.06f),
    glassSurface = Color(0xFFFFFFFF).copy(alpha = 0.07f),
    glassSurfaceElevated = Color(0xFFFFFFFF).copy(alpha = 0.12f),
    glassSurfacePressed = Color(0xFFFFFFFF).copy(alpha = 0.16f),
    glassBorderStart = Color(0xFFFFFFFF).copy(alpha = 0.24f),
    glassBorderEnd = Color(0xFFFFFFFF).copy(alpha = 0.05f),
    navBarSurface = Color(0xFF141416).copy(alpha = 0.88f),
    navBarIndicator = Color(0xFFFFFFFF).copy(alpha = 0.14f),
    navBarBorder = Color(0xFFFFFFFF).copy(alpha = 0.18f),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFFA1A1AA),
    textTertiary = Color(0xFF71717A),
    accentSolid = Color(0xFFFFFFFF),
    onAccentSolid = Color(0xFF09090B),
    divider = Color(0xFFFFFFFF).copy(alpha = 0.09f),
    shadowTint = Color(0xFF000000).copy(alpha = 0.55f),
    badgeSurface = Color(0xFFFFFFFF).copy(alpha = 0.11f),
    modalSurface = Color(0xFF141418).copy(alpha = 0.96f),
    modalInputSurface = Color(0xFFFFFFFF).copy(alpha = 0.07f)
)

val MorphLightColors = MorphColors(
    isDark = false,
    backgroundTop = Color(0xFFF6F6F7),
    backgroundMid = Color(0xFFECECEF),
    backgroundBottom = Color(0xFFF8F8FA),
    orbPrimary = Color(0xFFFFFFFF).copy(alpha = 0.90f),
    orbSecondary = Color(0xFF000000).copy(alpha = 0.05f),
    glassSurface = Color(0xFFFFFFFF).copy(alpha = 0.66f),
    glassSurfaceElevated = Color(0xFFFFFFFF).copy(alpha = 0.84f),
    glassSurfacePressed = Color(0xFFE4E4E7).copy(alpha = 0.78f),
    glassBorderStart = Color(0xFFFFFFFF).copy(alpha = 0.95f),
    glassBorderEnd = Color(0xFF000000).copy(alpha = 0.08f),
    navBarSurface = Color(0xFFFFFFFF).copy(alpha = 0.90f),
    navBarIndicator = Color(0xFF000000).copy(alpha = 0.08f),
    navBarBorder = Color(0xFF000000).copy(alpha = 0.09f),
    textPrimary = Color(0xFF0A0A0B),
    textSecondary = Color(0xFF52525B),
    textTertiary = Color(0xFF71717A),
    accentSolid = Color(0xFF0A0A0B),
    onAccentSolid = Color(0xFFFFFFFF),
    divider = Color(0xFF000000).copy(alpha = 0.08f),
    shadowTint = Color(0xFF000000).copy(alpha = 0.09f),
    badgeSurface = Color(0xFF000000).copy(alpha = 0.06f),
    modalSurface = Color(0xFFFAFAFC).copy(alpha = 0.97f),
    modalInputSurface = Color(0xFF000000).copy(alpha = 0.05f)
)

val LocalMorphColors = staticCompositionLocalOf { MorphDarkColors }
