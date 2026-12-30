package com.morph.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.morph.app.ui.audio.LiquidSoundPlayer
import com.morph.app.ui.theme.MorphThemeTokens

/**
 * Calm monochrome ambient background with subtle drifting light orbs.
 * Optimized for GPU drawing and battery efficiency (slow linear drift, no blur passes).
 */
@Composable
fun MorphGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = MorphThemeTokens.colors
    val infiniteTransition = rememberInfiniteTransition(label = "morph_ambient_bg")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.backgroundTop,
                        colors.backgroundMid,
                        colors.backgroundBottom
                    )
                )
            )

            // Soft top-left ambient sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbPrimary, Color.Transparent),
                    center = Offset(
                        x = w * (0.18f + 0.14f * drift),
                        y = h * (0.16f + 0.08f * drift)
                    ),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(
                    x = w * (0.18f + 0.14f * drift),
                    y = h * (0.16f + 0.08f * drift)
                )
            )

            // Soft bottom-right ambient depth orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbSecondary, Color.Transparent),
                    center = Offset(
                        x = w * (0.86f - 0.12f * drift),
                        y = h * (0.76f - 0.09f * drift)
                    ),
                    radius = w * 0.90f
                ),
                radius = w * 0.90f,
                center = Offset(
                    x = w * (0.86f - 0.12f * drift),
                    y = h * (0.76f - 0.09f * drift)
                )
            )
        }

        content()
    }
}

/**
 * Primary Liquid Glass card container with translucent frosted fill,
 * diagonal specular hairline border, subtle shadow, and optional spring press response.
 */
@Composable
fun MorphGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MorphThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_card_scale"
    )

    val fillColor by animateColorAsState(
        targetValue = when {
            onClick != null && isPressed -> colors.glassSurfacePressed
            elevated -> colors.glassSurfaceElevated
            else -> colors.glassSurface
        },
        animationSpec = tween(durationMillis = 160),
        label = "glass_card_fill"
    )

    val borderBrush = remember(colors.glassBorderStart, colors.glassBorderEnd) {
        Brush.linearGradient(
            colors = listOf(
                colors.glassBorderStart,
                colors.glassBorderEnd,
                colors.glassBorderStart.copy(alpha = colors.glassBorderStart.alpha * 0.25f)
            )
        )
    }

    val surfaceBrush = remember(fillColor, colors.glassBorderStart) {
        Brush.verticalGradient(
            colors = listOf(
                fillColor.copy(alpha = (fillColor.alpha + 0.05f).coerceAtMost(0.96f)),
                fillColor
            )
        )
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (elevated) 16.dp else 8.dp,
                shape = shape,
                ambientColor = colors.shadowTint,
                spotColor = colors.shadowTint
            )
            .clip(shape)
            .background(surfaceBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * High-opacity frosted modal surface specifically for floating dialogs/sheets.
 * Prevents underlying text and calendar numbers from bleeding through while
 * preserving the crisp Liquid Glass hairline rim and soft shadow.
 */
@Composable
fun MorphModalCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    contentPadding: PaddingValues = PaddingValues(22.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MorphThemeTokens.colors
    val borderBrush = remember(colors.glassBorderStart, colors.glassBorderEnd) {
        Brush.linearGradient(
            colors = listOf(
                colors.glassBorderStart,
                colors.glassBorderEnd,
                colors.glassBorderStart.copy(alpha = colors.glassBorderStart.alpha * 0.3f)
            )
        )
    }

    Column(
        modifier = modifier
            .shadow(
                elevation = 28.dp,
                shape = shape,
                ambientColor = colors.shadowTint,
                spotColor = colors.shadowTint
            )
            .clip(shape)
            .background(colors.modalSurface)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Circular frosted glass icon button with spring press animation.
 */
@Composable
fun MorphGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp
) {
    val colors = MorphThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "glass_icon_btn_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (isPressed) colors.glassSurfacePressed else colors.glassSurfaceElevated)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(colors.glassBorderStart, colors.glassBorderEnd)),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.textPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Crisp monochrome pill button for primary or secondary actions.
 */
@Composable
fun MorphPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    icon: ImageVector? = null,
    playSound: Boolean = primary
) {
    val colors = MorphThemeTokens.colors
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pill_btn_scale"
    )

    val containerColor = if (primary) colors.accentSolid else colors.glassSurfaceElevated
    val contentColor = if (primary) colors.onAccentSolid else colors.textPrimary

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .then(
                if (!primary) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(colors.glassBorderStart, colors.glassBorderEnd)),
                        shape = RoundedCornerShape(999.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (playSound) LiquidSoundPlayer.playTapWithHaptic(view)
                    onClick()
                }
            )
            .padding(horizontal = 18.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor
        )
    }
}

/**
 * Minimal section header with optional trailing pill badge.
 */
@Composable
fun MorphSectionBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = MorphThemeTokens.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.badgeSurface)
            .border(
                width = 0.75.dp,
                color = colors.glassBorderEnd,
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
    }
}
