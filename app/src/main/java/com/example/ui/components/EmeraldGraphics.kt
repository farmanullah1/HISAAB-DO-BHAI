package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Elev
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight vector 8-point Islamic geometric star lattice (Rub el Hizb inspired).
 * Drawn purely with simple path primitives for crisp rendering at any DPI and minimal GPU cost.
 */
@Composable
fun IslamicGeometricLattice(
    modifier: Modifier = Modifier,
    color: Color = HisaabTheme.colors.onHero,
    accentColor: Color = HisaabTheme.colors.accent,
    alpha: Float = 0.07f,
    cellSize: Dp = 56.dp,
    rightWeighted: Boolean = true
) {
    if (alpha <= 0f) return
    Spacer(
        modifier = modifier.drawWithCache {
            val step = cellSize.toPx().coerceAtLeast(24f)
            val strokeThin = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val dotRadius = 1.6.dp.toPx()
            val starOuter = step * 0.34f
            val starInner = starOuter * 0.42f
            val startCol = if (rightWeighted) (size.width * 0.25f / step).toInt() else -1
            val endCol = (size.width / step).toInt() + 1
            val endRow = (size.height / step).toInt() + 1

            data class CachedStar(val path: Path, val center: Offset, val strokeColor: Color, val dotColor: Color)
            val stars = ArrayList<CachedStar>()
            val unitCosOuter = FloatArray(8) { k -> cos((k * Math.PI / 4.0) - Math.PI / 2.0).toFloat() }
            val unitSinOuter = FloatArray(8) { k -> sin((k * Math.PI / 4.0) - Math.PI / 2.0).toFloat() }
            val unitCosInner = FloatArray(8) { k -> cos((k * Math.PI / 4.0) - Math.PI / 2.0 + Math.PI / 8.0).toFloat() }
            val unitSinInner = FloatArray(8) { k -> sin((k * Math.PI / 4.0) - Math.PI / 2.0 + Math.PI / 8.0).toFloat() }

            for (row in -1..endRow) {
                val offsetX = if (row % 2 == 0) 0f else step * 0.5f
                for (col in startCol..endCol) {
                    val cx = col * step + offsetX
                    val cy = row * step
                    val horizontalFade = if (rightWeighted) {
                        ((cx / size.width.coerceAtLeast(1f)) - 0.15f).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    val cellAlpha = alpha * horizontalFade
                    if (cellAlpha <= 0.008f) continue

                    val p = Path()
                    for (k in 0 until 8) {
                        val ox = cx + unitCosOuter[k] * starOuter
                        val oy = cy + unitSinOuter[k] * starOuter
                        val ix = cx + unitCosInner[k] * starInner
                        val iy = cy + unitSinInner[k] * starInner
                        if (k == 0) p.moveTo(ox, oy) else p.lineTo(ox, oy)
                        p.lineTo(ix, iy)
                    }
                    p.close()

                    val isAccentCell = (row + col) % 3 == 0
                    stars.add(
                        CachedStar(
                            path = p,
                            center = Offset(cx, cy),
                            strokeColor = (if (isAccentCell) accentColor else color).copy(alpha = cellAlpha),
                            dotColor = accentColor.copy(alpha = cellAlpha * 0.85f)
                        )
                    )
                }
            }

            onDrawBehind {
                for (star in stars) {
                    drawPath(path = star.path, color = star.strokeColor, style = strokeThin)
                    drawCircle(color = star.dotColor, radius = dotRadius, center = star.center)
                }
            }
        }
    )
}

/**
 * Restrained top-right emerald + antique-gold specular sheen overlay for hero cards.
 */
@Composable
fun HeroGoldSheen(
    modifier: Modifier = Modifier,
    goldColor: Color = HisaabTheme.colors.accent,
    highlightColor: Color = HisaabTheme.colors.onHero
) {
    val glass = HisaabTheme.glass
    if (!glass.isTranslucent) return
    Spacer(
        modifier = modifier.drawWithCache {
            val topRight = Offset(size.width * 0.92f, size.height * 0.08f)
            val glowRadius = (size.maxDimension * 0.55f).coerceAtLeast(1f)
            val sheenBrush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to goldColor.copy(alpha = 0.22f),
                    0.45f to goldColor.copy(alpha = 0.07f),
                    1.0f to Color.Transparent
                ),
                center = topRight,
                radius = glowRadius
            )
            val ringCenter = Offset(size.width * 0.90f, size.height * 0.90f)
            val outerStroke = Stroke(width = 1.25.dp.toPx())
            val innerStroke = Stroke(width = 1.dp.toPx())
            val outerRadius = size.minDimension * 0.62f
            val innerRadius = size.minDimension * 0.42f
            val outerColor = highlightColor.copy(alpha = 0.07f)
            val innerColor = goldColor.copy(alpha = 0.14f)

            onDrawBehind {
                drawCircle(brush = sheenBrush, center = topRight, radius = glowRadius)
                drawCircle(color = outerColor, radius = outerRadius, center = ringCenter, style = outerStroke)
                drawCircle(color = innerColor, radius = innerRadius, center = ringCenter, style = innerStroke)
            }
        }
    )
}

/**
 * Unified frosted squircle icon medallion used for wallets, categories, and quick-action tiles.
 */
@Composable
fun GlassIconMedallion(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = tint.copy(alpha = 0.14f),
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = RoundedCornerShape(Radius.s),
    contentDescription: String? = null
) {
    val glass = HisaabTheme.glass
    val fillBrush = remember(containerColor, tint, glass.isTranslucent) {
        Brush.linearGradient(
            listOf(
                if (glass.isTranslucent) tint.copy(alpha = 0.20f) else containerColor,
                containerColor
            )
        )
    }
    val rimColor = tint.copy(alpha = if (glass.isTranslucent) 0.30f else 0.18f)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(fillBrush)
            .border(0.75.dp, rimColor, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Cohesive Refined Emerald Glass hero banner for v9 planning screens
 * (Cashflow Forecast, Ramadan & Qada Planner, Receipt Vault).
 */
@Composable
fun SanctuaryHeroBanner(
    @DrawableRes imageRes: Int,
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    height: Dp = 136.dp,
    badgeLabel: String? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val shape = RoundedCornerShape(Radius.xl)
    val rimBrush = remember(colors.onHero, colors.accent) {
        Brush.linearGradient(
            listOf(
                colors.onHero.copy(alpha = 0.44f),
                colors.accent.copy(alpha = 0.34f),
                colors.onHero.copy(alpha = 0.12f)
            )
        )
    }
    val scrim = remember(colors.heroTop, colors.heroBottom) {
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to colors.heroBottom.copy(alpha = 0.88f),
                0.52f to colors.heroTop.copy(alpha = 0.58f),
                1.0f to Color.Transparent
            )
        )
    }
    val elevation = if (colors.isDark && colors.canvas == Color.Black) 0.dp else Elev.card

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        ambientColor = glass.shadowAmbient,
                        spotColor = glass.shadowSpot
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom)))
            .border(1.25.dp, rimBrush, shape)
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrim)
        )
        IslamicGeometricLattice(
            modifier = Modifier.fillMaxSize(),
            color = colors.onHero,
            accentColor = colors.accent,
            alpha = 0.06f,
            cellSize = 52.dp
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.72f)
                .padding(horizontal = Space.l, vertical = Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.accent.copy(alpha = 0.24f))
                        .border(0.75.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.onHero,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (badgeLabel != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(colors.onHero.copy(alpha = 0.16f))
                            .border(0.5.dp, colors.onHero.copy(alpha = 0.24f), RoundedCornerShape(Radius.pill))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onHero,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.onHero,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onHeroSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
