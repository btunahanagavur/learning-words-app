package com.snapword.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.snapword.app.design.DesignTokens
import com.snapword.app.ui.theme.SnapTheme

/**
 * VocaBolt düz ve hızlı tepkili birincil/ikincil buton (DesignTokens uyumlu).
 */
@Composable
fun TactileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = SnapTheme.colors.accent,
    shadowColor: Color = Color.Transparent,
    contentColor: Color = SnapTheme.colors.onAccent,
    border: BorderStroke? = null,
    cornerRadius: Dp = DesignTokens.CONTROL_RADIUS_DP.dp,
    depth: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (pressed && enabled && depth > 0.dp) depth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 60),
        label = "tactileOffset"
    )

    val effectiveContainer = if (enabled) containerColor else SnapTheme.colors.raised
    val effectiveContent = if (enabled) contentColor else SnapTheme.colors.dim
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .padding(bottom = depth)
            .clip(shape)
    ) {
        if (depth > 0.dp && shadowColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = depth)
                    .background(if (enabled) shadowColor else SnapTheme.colors.line, shape)
            )
        }
        Box(
            modifier = Modifier
                .offset(y = offsetY)
                .fillMaxWidth()
                .clip(shape)
                .background(effectiveContainer, shape)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides effectiveContent) {
                ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun TactileSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = SnapTheme.colors.text,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
    content: @Composable RowScope.() -> Unit
) {
    TactileButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        containerColor = SnapTheme.colors.panel,
        shadowColor = Color.Transparent,
        contentColor = contentColor,
        border = BorderStroke(1.dp, SnapTheme.colors.line),
        depth = 0.dp,
        contentPadding = contentPadding,
        content = content
    )
}
