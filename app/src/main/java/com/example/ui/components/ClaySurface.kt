package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.Elev
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.hisaabGlass

/**
 * Evolved surface modifier bridging existing Clay callers directly onto Frosted Emerald Glass
 * with directional rim highlight and opaque fallback when [LocalReduceTransparency] is active.
 */
@Composable
fun Modifier.clay(
    shape: Shape = RoundedCornerShape(Radius.l),
    elevation: Dp = Elev.card,
    color: Color = Color.Unspecified,
    rim: Boolean = true
): Modifier = hisaabGlass(
    shape = shape,
    variant = GlassVariant.Card,
    elevation = elevation,
    overrideColor = when (color) {
        Color.Unspecified, HisaabTheme.colors.surfaceRaised -> null
        else -> color
    },
    showRim = rim
)

/** Tonal surface for nested list rows (no shadow). */
@Composable
fun Modifier.flatSurface(
    shape: Shape = RoundedCornerShape(Radius.m),
    color: Color = HisaabTheme.glass.subtleFill
): Modifier = this.clip(shape).background(color)

@Composable
fun rememberPressScale(
    source: InteractionSource,
    pressedScale: Float = 0.97f
): State<Float> {
    val pressed by source.collectIsPressedAsState()
    val reduce = LocalReduceMotion.current
    return animateFloatAsState(
        if (pressed && !reduce) pressedScale else 1f,
        Motion.pressSpring(),
        label = "pressScale"
    )
}

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = Color.Unspecified,
    elevation: Dp = Elev.card,
    contentPadding: PaddingValues = PaddingValues(Space.l),
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedColor = when (color) {
        Color.Unspecified, HisaabTheme.colors.surfaceRaised -> null
        else -> color
    }
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        variant = GlassVariant.Card,
        color = resolvedColor,
        elevation = elevation,
        contentPadding = contentPadding,
        content = content
    )
}
