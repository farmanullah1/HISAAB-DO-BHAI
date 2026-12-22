package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.Elev
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.hisaabGlass

/**
 * Foundational Frosted Emerald Glass container with subtle rim highlight and automatic opaque fallback.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radius.l),
    variant: GlassVariant = GlassVariant.Card,
    elevation: Dp = if (variant == GlassVariant.Subtle) 0.dp else Elev.card,
    color: Color? = null,
    contentColor: Color = HisaabTheme.colors.ink,
    showRim: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .hisaabGlass(
                shape = shape,
                variant = variant,
                elevation = elevation,
                overrideColor = color,
                showRim = showRim
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Interactive or static Frosted Emerald Glass card with tactile press spring + haptics.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    variant: GlassVariant = GlassVariant.Card,
    shape: Shape = RoundedCornerShape(Radius.l),
    color: Color? = null,
    elevation: Dp = Elev.card,
    contentPadding: PaddingValues = PaddingValues(Space.l),
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    val haptics = LocalHaptics.current
    val inkColor = HisaabTheme.colors.ink
    Column(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .hisaabGlass(
                shape = shape,
                variant = variant,
                elevation = elevation,
                overrideColor = color
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current
                    ) {
                        haptics?.tick()
                        onClick()
                    }
                } else {
                    Modifier
                }
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides inkColor) {
            content()
        }
    }
}

/**
 * Frosted Emerald Glass modal dialog with restrained width, crisp border highlight,
 * and automatic opaque fallback for high legibility.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = Space.l)
                .widthIn(max = Sizes.maxDialogWidth)
                .imePadding()
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(Radius.xl),
            color = glass.sheetFill,
            contentColor = colors.ink,
            border = BorderStroke(1.dp, glass.borderEdge),
            shadowElevation = Elev.sheet
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.ink) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Space.l),
                    verticalArrangement = Arrangement.spacedBy(Space.m)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Space.m),
                        content = content
                    )

                    if (actions != null) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = Space.xs),
                            horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(Space.xs),
                            content = { actions() }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Frosted glass progress indicator respecting [LocalReduceMotion] and tabular percentage numerals.
 */
@Composable
fun GlassProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    label: String? = null,
    trailingText: String? = null,
    indicatorColor: Color = HisaabTheme.colors.primary,
    trackColor: Color = HisaabTheme.colors.surfaceSunken,
    height: Dp = 10.dp
) {
    val colors = HisaabTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(if (reduceMotion) 0 else Motion.NORMAL, easing = Motion.Emphasized),
        label = "glassProgress"
    )
    val displayProgress = if (reduceMotion) clamped else animatedProgress

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        if (!label.isNullOrBlank() || !trailingText.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!label.isNullOrBlank()) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (!trailingText.isNullOrBlank()) {
                    Text(
                        text = trailingText,
                        style = AmountStyle.small,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(Radius.pill))
                .background(trackColor)
                .border(0.75.dp, colors.outline, RoundedCornerShape(Radius.pill))
        ) {
            if (displayProgress > 0f) {
                val fillBrush = remember(indicatorColor) {
                    Brush.horizontalGradient(
                        listOf(indicatorColor, indicatorColor.copy(alpha = 0.85f))
                    )
                }
                BoxWithConstraints(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                    val fillFraction = displayProgress.coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(fillBrush)
                    )
                }
            }
        }
    }
}

@Composable
fun GlassCircularProgress(
    modifier: Modifier = Modifier,
    color: Color = HisaabTheme.colors.primary,
    trackColor: Color = HisaabTheme.colors.surfaceSunken,
    size: Dp = 28.dp,
    strokeWidth: Dp = 3.dp
) {
    CircularProgressIndicator(
        modifier = modifier.size(size),
        color = color,
        trackColor = trackColor,
        strokeWidth = strokeWidth
    )
}

/**
 * Standard Frosted Emerald Glass container framing financial charts.
 * Ensures chart vectors and labels remain crisp and unblurred inside an inner tonal frame.
 */
@Composable
fun GlassChartContainer(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = HisaabTheme.colors
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) {},
        variant = GlassVariant.Card,
        contentPadding = PaddingValues(Space.l)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }

        Spacer(Modifier.height(Space.m))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.m))
                .background(colors.surface.copy(alpha = if (HisaabTheme.glass.isTranslucent) 0.55f else 1f))
                .border(0.75.dp, colors.outline.copy(alpha = 0.7f), RoundedCornerShape(Radius.m))
                .padding(Space.m),
            content = content
        )
    }
}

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
