package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

enum class ClayButtonVariant {
    Primary,
    Tonal,
    Quiet,
    Danger,
    Accent
}

object ClayButtonStyle {
    val Filled = ClayButtonVariant.Primary
    val Primary = ClayButtonVariant.Primary
    val Tonal = ClayButtonVariant.Tonal
    val Quiet = ClayButtonVariant.Quiet
    val Danger = ClayButtonVariant.Danger
    val Accent = ClayButtonVariant.Accent
}

@Composable
fun ClayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ClayButtonVariant = ClayButtonVariant.Primary,
    style: ClayButtonVariant = variant,
    enabled: Boolean = true,
    loading: Boolean = false,
    testTag: String = "clay_button",
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val effectiveVariant = if (style != ClayButtonVariant.Primary) style else variant
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)

    val (containerColor, contentColor, border) = when (effectiveVariant) {
        ClayButtonVariant.Primary -> Triple(colors.primary, colors.onPrimary, null)
        ClayButtonVariant.Tonal -> Triple(colors.primaryContainer, colors.onPrimaryContainer, null)
        ClayButtonVariant.Quiet -> Triple(Color.Transparent, colors.ink, BorderStroke(1.dp, colors.outline))
        ClayButtonVariant.Danger -> Triple(colors.error, MaterialTheme.colorScheme.onError, null)
        ClayButtonVariant.Accent -> Triple(colors.accent, colors.onAccent, null)
    }

    val isClickable = enabled && !loading
    val minHeight = if (effectiveVariant == ClayButtonVariant.Primary) 52.dp else Sizes.minTouch

    Surface(
        onClick = {
            if (isClickable) {
                haptics?.tick()
                onClick()
            }
        },
        modifier = modifier
            .testTag(testTag)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (enabled) 1f else 0.38f),
        enabled = isClickable,
        shape = RoundedCornerShape(Radius.pill),
        color = containerColor,
        contentColor = contentColor,
        border = border,
        interactionSource = interaction
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = minHeight)
                .padding(horizontal = Space.xl, vertical = Space.s),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leadingIcon?.invoke()
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                            content()
                        }
                    }
                    trailingIcon?.invoke()
                }
            }
        }
    }
}
