package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Glass surface variants controlling fill opacity, rim strength, and elevation.
 * Always degrades gracefully to an opaque tonal surface when [HisaabGlassTokens.isTranslucent] is false.
 */
enum class GlassVariant {
    /** Standard translucent card surface. */
    Card,

    /** Quiet nested panel or secondary row surface. */
    Subtle,

    /** Floating navigation pills, top bars, rails, and inline feedback banners. */
    Chrome,

    /** Modal bottom sheets and dialogs requiring maximum text clarity. */
    Sheet,

    /** High-impact hero container with deep emerald gradient. */
    Hero
}

@Immutable
data class HisaabGlassTokens(
    val cardFill: Color,
    val subtleFill: Color,
    val chromeFill: Color,
    val sheetFill: Color,
    val heroFill: Color,
    val inputFill: Color,
    val borderHighlight: Color,
    val borderEdge: Color,
    val borderShadow: Color,
    val ambientGlowPrimary: Color,
    val ambientGlowAccent: Color,
    val shadowAmbient: Color,
    val shadowSpot: Color,
    val isTranslucent: Boolean,
    val isBlurSupported: Boolean
) {
    fun fillFor(variant: GlassVariant): Color = when (variant) {
        GlassVariant.Card -> cardFill
        GlassVariant.Subtle -> subtleFill
        GlassVariant.Chrome -> chromeFill
        GlassVariant.Sheet -> sheetFill
        GlassVariant.Hero -> heroFill
    }
}

val LocalReduceTransparency = compositionLocalOf { false }

val LocalHisaabGlass = staticCompositionLocalOf {
    computeGlassTokens(
        colors = HisaabLight,
        amoled = false,
        reduceTransparency = false,
        reduceMotion = false
    )
}

fun computeGlassTokens(
    colors: HisaabColors,
    amoled: Boolean,
    reduceTransparency: Boolean,
    reduceMotion: Boolean,
    sdkInt: Int = Build.VERSION.SDK_INT,
    glassIntensity: GlassIntensityPreset = GlassIntensityPreset.RICH,
    glassOpacityScale: Float = 1.0f,
    borderOpacityScale: Float = 1.0f
): HisaabGlassTokens {
    val effectiveIntensity = if (reduceTransparency) GlassIntensityPreset.SOLID else glassIntensity
    val translucent = effectiveIntensity != GlassIntensityPreset.SOLID
    val isSubtle = effectiveIntensity == GlassIntensityPreset.SUBTLE
    val isAmoledCanvas = colors.isDark && amoled && colors.canvas == Color.Black
    val blurSupported = sdkInt >= Build.VERSION_CODES.S && translucent && !reduceMotion && !isAmoledCanvas && !isSubtle
    val fillScale = glassOpacityScale.coerceIn(0.2f, 1.0f)
    val rimScale = borderOpacityScale.coerceIn(0.0f, 1.0f)

    val cardFill = when {
        !translucent -> colors.surfaceRaised
        !colors.isDark -> Color.White.copy(alpha = if (isSubtle) 0.90f else 0.78f)
        isAmoledCanvas -> colors.surfaceRaised.copy(alpha = if (isSubtle) 0.96f else 0.90f)
        else -> colors.surfaceRaised.copy(alpha = if (isSubtle) 0.88f else 0.74f)
    }

    val subtleFill = when {
        !translucent -> colors.surface
        !colors.isDark -> colors.surface.copy(alpha = if (isSubtle) 0.86f else 0.66f)
        isAmoledCanvas -> colors.surface.copy(alpha = if (isSubtle) 0.94f else 0.88f)
        else -> colors.surface.copy(alpha = if (isSubtle) 0.84f else 0.64f)
    }

    val chromeFill = when {
        !translucent -> colors.surfaceRaised
        !colors.isDark -> Color.White.copy(alpha = if (isSubtle) 0.94f else 0.84f)
        isAmoledCanvas -> colors.surfaceRaised.copy(alpha = if (isSubtle) 0.96f else 0.90f)
        else -> colors.surfaceRaised.copy(alpha = if (isSubtle) 0.92f else 0.80f)
    }

    val sheetFill = when {
        !translucent -> colors.surfaceRaised
        !colors.isDark -> Color.White.copy(alpha = if (isSubtle) 0.97f else 0.94f)
        isAmoledCanvas -> colors.surfaceRaised
        else -> colors.surfaceRaised.copy(alpha = if (isSubtle) 0.98f else 0.94f)
    }

    val heroFill = when {
        !translucent -> colors.surfaceRaised
        !colors.isDark -> colors.primaryContainer.copy(alpha = if (isSubtle) 0.36f else 0.50f).compositeOver(cardFill)
        isAmoledCanvas -> colors.primary.copy(alpha = if (isSubtle) 0.10f else 0.14f).compositeOver(colors.surfaceRaised)
        else -> colors.primary.copy(alpha = if (isSubtle) 0.12f else 0.16f).compositeOver(cardFill)
    }

    val inputFill = when {
        !translucent -> colors.surface
        !colors.isDark -> Color.White.copy(alpha = if (isSubtle) 0.94f else 0.82f)
        isAmoledCanvas -> colors.surface
        else -> colors.surface.copy(alpha = if (isSubtle) 0.92f else 0.82f)
    }

    // Specular Liquid Glass rim: crisp luminous top-left light fading gently to warm tinted shadow
    val borderHighlight = when {
        !translucent -> colors.outline
        !colors.isDark -> Color.White.copy(alpha = if (isSubtle) 0.82f else 0.99f)
        isAmoledCanvas -> Color.White.copy(alpha = if (isSubtle) 0.16f else 0.24f)
        else -> Color.White.copy(alpha = if (isSubtle) 0.16f else 0.26f)
    }

    val borderEdge = when {
        !translucent -> colors.outline
        !colors.isDark -> colors.outline.copy(alpha = 0.72f)
        isAmoledCanvas -> colors.outlineStrong.copy(alpha = 0.78f)
        else -> colors.outlineStrong.copy(alpha = 0.58f)
    }

    val borderShadow = when {
        !translucent -> colors.outline
        !colors.isDark -> colors.accent.copy(alpha = if (isSubtle) 0.14f else 0.24f)
        else -> colors.accent.copy(alpha = if (isSubtle) 0.12f else 0.18f)
    }

    val glowScale = if (isSubtle) 0.55f else 1.0f

    return HisaabGlassTokens(
        cardFill = cardFill.copy(alpha = (cardFill.alpha * fillScale).coerceIn(0.18f, 1f)),
        subtleFill = subtleFill.copy(alpha = (subtleFill.alpha * fillScale).coerceIn(0.14f, 1f)),
        chromeFill = chromeFill.copy(alpha = (chromeFill.alpha * fillScale).coerceIn(0.28f, 1f)),
        sheetFill = sheetFill.copy(alpha = (sheetFill.alpha * fillScale).coerceIn(0.65f, 1f)),
        heroFill = heroFill,
        inputFill = inputFill,
        borderHighlight = borderHighlight.copy(alpha = (borderHighlight.alpha * rimScale).coerceIn(0f, 1f)),
        borderEdge = borderEdge.copy(alpha = (borderEdge.alpha * rimScale).coerceIn(0f, 1f)),
        borderShadow = borderShadow.copy(alpha = (borderShadow.alpha * rimScale).coerceIn(0f, 1f)),
        ambientGlowPrimary = colors.accent.copy(
            alpha = when {
                !translucent -> 0f
                isAmoledCanvas -> 0.08f * glowScale
                colors.isDark -> 0.14f * glowScale
                else -> 0.16f * glowScale
            }
        ),
        ambientGlowAccent = colors.primary.copy(
            alpha = when {
                !translucent -> 0f
                isAmoledCanvas -> 0.05f * glowScale
                colors.isDark -> 0.08f * glowScale
                else -> 0.07f * glowScale
            }
        ),
        shadowAmbient = if (colors.isDark) Color.Black.copy(alpha = 0.34f) else colors.primary.copy(alpha = 0.06f),
        shadowSpot = if (colors.isDark) Color.Black.copy(alpha = 0.48f) else Color.Black.copy(alpha = 0.09f),
        isTranslucent = translucent,
        isBlurSupported = blurSupported
    )
}

/** Resolves effective opaque background by compositing a translucent surface over [canvas]. */
fun effectiveSurfaceColor(surface: Color, canvas: Color): Color = surface.compositeOver(canvas)

/**
 * Applies Frosted Emerald Glass surface styling with directional rim highlight, subtle shadow,
 * and automatic opaque fallback when [LocalReduceTransparency] is active.
 */
@Composable
fun Modifier.hisaabGlass(
    shape: Shape = RoundedCornerShape(Radius.l),
    variant: GlassVariant = GlassVariant.Card,
    elevation: Dp = if (variant == GlassVariant.Subtle) 0.dp else Elev.card,
    overrideColor: Color? = null,
    showRim: Boolean = true
): Modifier {
    val glass = HisaabTheme.glass
    val colors = HisaabTheme.colors
    val surfaceStyle = LocalCardSurfaceStyle.current
    val fillColor = overrideColor ?: when (surfaceStyle) {
        com.example.core.preferences.CardSurfaceStyle.FLAT_MINIMAL,
        com.example.core.preferences.CardSurfaceStyle.HIGH_CONTRAST -> {
            if (variant == GlassVariant.Subtle) colors.surface else colors.surfaceRaised
        }
        else -> glass.fillFor(variant)
    }
    val borderWidth = when (surfaceStyle) {
        com.example.core.preferences.CardSurfaceStyle.HIGH_CONTRAST -> 1.5.dp
        else -> 1.dp
    }
    val rimBrush = remember(glass.borderHighlight, glass.borderEdge, glass.borderShadow, colors.outlineStrong, surfaceStyle) {
        when (surfaceStyle) {
            com.example.core.preferences.CardSurfaceStyle.HIGH_CONTRAST ->
                Brush.linearGradient(listOf(colors.outlineStrong, colors.outlineStrong))
            com.example.core.preferences.CardSurfaceStyle.FLAT_MINIMAL ->
                Brush.linearGradient(listOf(colors.outline.copy(alpha = 0.55f), colors.outline.copy(alpha = 0.55f)))
            else ->
                Brush.linearGradient(
                    listOf(
                        glass.borderHighlight,
                        glass.borderEdge,
                        glass.borderShadow
                    )
                )
        }
    }
    val elevScale = LocalCustomThemeOverrides.current.cardElevationScale.coerceIn(0f, 2f)
    val effectiveElevation = when {
        colors.isDark && colors.canvas == Color.Black -> 0.dp
        surfaceStyle == com.example.core.preferences.CardSurfaceStyle.FLAT_MINIMAL -> 0.dp
        surfaceStyle == com.example.core.preferences.CardSurfaceStyle.HIGH_CONTRAST -> 0.dp
        surfaceStyle == com.example.core.preferences.CardSurfaceStyle.ELEVATED && variant != GlassVariant.Subtle -> (elevation + 3.dp) * elevScale
        else -> elevation * elevScale
    }
    val drawRim = showRim && (surfaceStyle != com.example.core.preferences.CardSurfaceStyle.FLAT_MINIMAL || variant == GlassVariant.Card || variant == GlassVariant.Hero)
    return this
        .then(
            if (effectiveElevation > 0.dp) {
                Modifier.shadow(
                    elevation = effectiveElevation,
                    shape = shape,
                    clip = false,
                    ambientColor = glass.shadowAmbient,
                    spotColor = glass.shadowSpot
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .then(if (fillColor != Color.Transparent) Modifier.background(fillColor) else Modifier)
        .then(if (drawRim) Modifier.border(borderWidth, rimBrush, shape) else Modifier)
}

/**
 * Renders the root atmosphere according to [LocalBackdropStyle]: ambient glow orbs, soft gradient wash,
 * minimal solid canvas, or subtle geometric grid.
 */
@Composable
fun GlassAtmosphereBackdrop(
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val backdropStyle = LocalBackdropStyle.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        when (backdropStyle) {
            com.example.core.preferences.BackdropStyle.MINIMAL_SOLID -> Unit
            com.example.core.preferences.BackdropStyle.SOFT_GRADIENT -> {
                val topTint = colors.primaryContainer.copy(alpha = if (colors.isDark) 0.14f else 0.42f)
                val bottomTint = colors.accentContainer.copy(alpha = if (colors.isDark) 0.08f else 0.28f)
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val brush = Brush.linearGradient(
                                colors = listOf(topTint, Color.Transparent, bottomTint),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                            onDrawBehind {
                                drawRect(brush = brush)
                            }
                        }
                )
            }
            com.example.core.preferences.BackdropStyle.SUBTLE_GRID -> {
                val lineColor = colors.outline.copy(alpha = if (colors.isDark) 0.18f else 0.30f)
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val step = 36.dp.toPx().coerceAtLeast(16f)
                            onDrawBehind {
                                var x = 0f
                                while (x < size.width) {
                                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                                    x += step
                                }
                                var y = 0f
                                while (y < size.height) {
                                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                    y += step
                                }
                            }
                        }
                )
            }
            com.example.core.preferences.BackdropStyle.AMBIENT_GLOW -> {
                if (glass.isTranslucent && (glass.ambientGlowPrimary.alpha > 0f || glass.ambientGlowAccent.alpha > 0f)) {
                    val glowPrimary = glass.ambientGlowPrimary
                    val glowAccent = glass.ambientGlowAccent
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val topRightCenter = Offset(size.width * 0.86f, size.height * 0.08f)
                                val topRightRadius = (size.maxDimension * 0.62f).coerceAtLeast(1f)
                                val topRightBrush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.0f to glowPrimary,
                                        0.45f to glowPrimary.copy(alpha = glowPrimary.alpha * 0.45f),
                                        1.0f to Color.Transparent
                                    ),
                                    center = topRightCenter,
                                    radius = topRightRadius
                                )
                                val midLeftCenter = Offset(size.width * 0.12f, size.height * 0.44f)
                                val midLeftRadius = (size.maxDimension * 0.48f).coerceAtLeast(1f)
                                val midLeftBrush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.0f to glowAccent,
                                        0.5f to glowAccent.copy(alpha = glowAccent.alpha * 0.4f),
                                        1.0f to Color.Transparent
                                    ),
                                    center = midLeftCenter,
                                    radius = midLeftRadius
                                )
                                val bottomCenter = Offset(size.width * 0.72f, size.height * 0.88f)
                                val bottomRadius = (size.maxDimension * 0.44f).coerceAtLeast(1f)
                                val bottomBrush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.0f to glowPrimary.copy(alpha = glowPrimary.alpha * 0.55f),
                                        0.55f to glowPrimary.copy(alpha = glowPrimary.alpha * 0.18f),
                                        1.0f to Color.Transparent
                                    ),
                                    center = bottomCenter,
                                    radius = bottomRadius
                                )
                                onDrawBehind {
                                    drawCircle(brush = topRightBrush, center = topRightCenter, radius = topRightRadius)
                                    drawCircle(brush = midLeftBrush, center = midLeftCenter, radius = midLeftRadius)
                                    drawCircle(brush = bottomBrush, center = bottomCenter, radius = bottomRadius)
                                }
                            }
                    )
                }
            }
        }
    }
}
