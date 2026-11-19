package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Elev
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

/** Soft clay look: tonal fill + light top-left rim + soft bottom shadow. Use on TOP-LEVEL cards only (D-16). */
@Composable
fun Modifier.clay(
    shape: Shape = RoundedCornerShape(Radius.l),
    elevation: Dp = Elev.card,
    color: Color = HisaabTheme.colors.surfaceRaised,
    rim: Boolean = true
): Modifier {
    val dark = HisaabTheme.colors.isDark
    val rimBrush = remember(dark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.10f else 0.85f),
                Color.Transparent,
                Color.Black.copy(alpha = if (dark) 0.35f else 0.06f)
            )
        )
    }
    return this
        .shadow(
            elevation,
            shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.10f),
            spotColor = Color.Black.copy(alpha = 0.22f)
        )
        .clip(shape)
        .background(color)
        .then(if (rim) Modifier.border(1.dp, rimBrush, shape) else Modifier)
}

/** Tonal flat surface for list rows (no shadow). */
@Composable
fun Modifier.flatSurface(
    shape: Shape = RoundedCornerShape(Radius.m),
    color: Color = HisaabTheme.colors.surface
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
    color: Color = HisaabTheme.colors.surfaceRaised,
    elevation: Dp = Elev.card,
    contentPadding: PaddingValues = PaddingValues(Space.l),
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radius.l)
    val inkColor = HisaabTheme.colors.ink
    Column(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clay(shape, elevation, color)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current
                    ) {
                        haptics?.tick()
                        onClick()
                    }
                } else Modifier
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides inkColor) {
            content()
        }
    }
}
