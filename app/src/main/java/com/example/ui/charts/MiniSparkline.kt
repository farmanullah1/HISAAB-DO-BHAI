package com.example.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion

/**
 * Lightweight inline trend sparkline for Hero and Wallet cards.
 * Uses a single-pass battery-friendly reveal respecting [LocalReduceMotion].
 */
@Composable
fun MiniSparkline(
    values: List<Long>,
    modifier: Modifier = Modifier,
    lineColor: Color = HisaabTheme.colors.accent,
    strokeWidth: Dp = 2.dp
) {
    if (values.size < 2) return
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(values, reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
    }

    val minVal = remember(values) { values.minOrNull() ?: 0L }
    val maxVal = remember(values) { values.maxOrNull() ?: 1L }
    val span = remember(minVal, maxVal) { (maxVal - minVal).toFloat().coerceAtLeast(1f) }

    Canvas(modifier = modifier) {
        val padY = 4.dp.toPx()
        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
        val w = size.width.coerceAtLeast(1f)

        val coords = values.mapIndexed { idx, v ->
            val x = (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * w
            val y = padY + usableH - (((v - minVal).toFloat() / span) * usableH)
            Offset(x, y)
        }

        val line = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.lastIndex) {
                val p0 = coords[i]
                val p1 = coords[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(coords.last().x, size.height)
            lineTo(coords.first().x, size.height)
            close()
        }

        clipRect(right = w * progress.value) {
            drawPath(
                path = fill,
                brush = Brush.verticalGradient(
                    listOf(lineColor.copy(alpha = 0.24f), Color.Transparent)
                )
            )
            drawPath(
                path = line,
                color = lineColor,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        if (progress.value >= 0.96f) {
            val end = coords.last()
            drawCircle(color = lineColor.copy(alpha = 0.30f), radius = 5.dp.toPx(), center = end)
            drawCircle(color = lineColor, radius = 2.5.dp.toPx(), center = end)
        }
    }
}
