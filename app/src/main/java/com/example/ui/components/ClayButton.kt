package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

enum class GlassButtonVariant {
    Primary,
    Tonal,
    Quiet,
    Danger,
    Accent
}

enum class ClayButtonVariant {
    Primary,
    Tonal,
    Quiet,
    Danger,
    Accent;

    internal fun toGlass(): GlassButtonVariant = when (this) {
        Primary -> GlassButtonVariant.Primary
        Tonal -> GlassButtonVariant.Tonal
        Quiet -> GlassButtonVariant.Quiet
        Danger -> GlassButtonVariant.Danger
        Accent -> GlassButtonVariant.Accent
    }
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
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: GlassButtonVariant = GlassButtonVariant.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    testTag: String = "glass_button",
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val haptics = LocalHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)

    val (containerColor, contentColor, border) = when (variant) {
        GlassButtonVariant.Primary -> Triple(
            colors.primary,
            colors.onPrimary,
            BorderStroke(0.75.dp, glass.borderHighlight.copy(alpha = 0.25f))
        )
        GlassButtonVariant.Tonal -> Triple(
            colors.primaryContainer.copy(alpha = if (glass.isTranslucent) 0.88f else 1f),
            colors.onPrimaryContainer,
            BorderStroke(1.dp, colors.primary.copy(alpha = 0.18f))
        )
        GlassButtonVariant.Quiet -> Triple(
            glass.subtleFill,
            colors.ink,
            BorderStroke(1.dp, glass.borderEdge)
        )
        GlassButtonVariant.Danger -> Triple(
            colors.error,
            MaterialTheme.colorScheme.onError,
            null
        )
        GlassButtonVariant.Accent -> Triple(
            colors.accent,
            colors.onAccent,
            BorderStroke(0.75.dp, colors.onAccent.copy(alpha = 0.12f))
        )
    }

    val isClickable = enabled && !loading
    val minHeight = if (variant == GlassButtonVariant.Primary) 52.dp else Sizes.minTouch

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

/**
 * Frosted glass circular icon button enforcing a 48dp minimum touch target and press spring.
 */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: GlassButtonVariant = GlassButtonVariant.Quiet,
    testTag: String? = null,
    content: @Composable () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val haptics = LocalHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction, pressedScale = 0.94f)

    val (containerColor, contentColor, borderColor) = when (variant) {
        GlassButtonVariant.Primary -> Triple(colors.primary, colors.onPrimary, colors.primary.copy(alpha = 0.25f))
        GlassButtonVariant.Tonal -> Triple(colors.primaryContainer, colors.onPrimaryContainer, colors.primary.copy(alpha = 0.2f))
        GlassButtonVariant.Quiet -> Triple(glass.subtleFill, colors.ink, glass.borderEdge)
        GlassButtonVariant.Danger -> Triple(colors.error.copy(alpha = 0.14f), colors.error, colors.error.copy(alpha = 0.35f))
        GlassButtonVariant.Accent -> Triple(colors.accentContainer, colors.ink, colors.accent.copy(alpha = 0.35f))
    }

    Surface(
        onClick = {
            if (enabled) {
                haptics?.tick()
                onClick()
            }
        },
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .defaultMinSize(minWidth = Sizes.minTouch, minHeight = Sizes.minTouch)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { role = Role.Button }
            .alpha(if (enabled) 1f else 0.38f),
        enabled = enabled,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        interactionSource = interaction
    ) {
        Box(
            modifier = Modifier.size(Sizes.minTouch),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
    }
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
    GlassButton(
        onClick = onClick,
        modifier = modifier,
        variant = effectiveVariant.toGlass(),
        enabled = enabled,
        loading = loading,
        testTag = testTag,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        content = content
    )
}
