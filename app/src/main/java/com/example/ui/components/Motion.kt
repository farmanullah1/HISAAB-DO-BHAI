package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import kotlinx.coroutines.delay

/** Loading placeholder. Only call while actually loading (an idle infinite animation wastes battery). */
@Composable
fun Modifier.shimmer(): Modifier {
    val c = HisaabTheme.colors
    if (LocalReduceMotion.current) return this.background(c.surfaceSunken, RoundedCornerShape(Radius.s))
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "x")
    val base = c.surfaceSunken
    val hi = c.surface
    return this.drawBehind {
        val w = size.width
        val startX = -w + 2f * w * x
        drawRect(Brush.linearGradient(listOf(base, hi, base), Offset(startX, 0f), Offset(startX + w, 0f)))
    }
}

class EntranceTracker {
    val played = mutableSetOf<Int>()
}

/** Fade + rise on first appearance. Pass one EntranceTracker per screen (remember{}) so scrolling doesn't replay it. */
@Composable
fun Modifier.staggeredEntrance(index: Int, tracker: EntranceTracker): Modifier {
    if (LocalReduceMotion.current || tracker.played.contains(index)) return this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(8) * 40L)
        p.animateTo(1f, tween(Motion.NORMAL, easing = Motion.Emphasized))
        tracker.played.add(index)
    }
    return this.graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 24.dp.toPx()
    }
}

@Composable
fun SuccessCheck(
    modifier: Modifier = Modifier.size(64.dp),
    color: Color = HisaabTheme.colors.success
) {
    val p = remember { Animatable(0f) }
    val reduce = LocalReduceMotion.current
    LaunchedEffect(Unit) {
        if (reduce) p.snapTo(1f) else p.animateTo(1f, tween(450, easing = Motion.Emphasized))
    }
    Canvas(modifier) {
        drawCircle(color.copy(alpha = 0.15f * p.value))
        val path = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.44f, size.height * 0.67f)
            lineTo(size.width * 0.74f, size.height * 0.36f)
        }
        val measure = PathMeasure().apply { setPath(path, false) }
        val seg = Path()
        measure.getSegment(0f, measure.length * p.value, seg, true)
        drawPath(
            seg,
            color,
            style = Stroke(
                width = size.minDimension * 0.08f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
