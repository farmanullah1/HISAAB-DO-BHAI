package com.example.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalMoneyFormat
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ForecastChartPoint(
    val epochDay: Long,
    val balancePaisa: Long,
    val hasMilestone: Boolean = false,
    val milestoneLabel: String? = null
)

/**
 * Smooth cubic-bezier projected balance area chart with emerald gradient fill,
 * optional dashed baseline comparison curve for What-If scenarios,
 * dashed zero-floor alert line, gold milestone markers, and tap/drag scrubber tooltip.
 * All paths, gradients, and coordinates are cached via [drawWithCache] for zero GC churn.
 */
@Composable
fun CashflowForecastChart(
    points: List<ForecastChartPoint>,
    modifier: Modifier = Modifier,
    baselinePoints: List<ForecastChartPoint>? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFormat = LocalMoneyFormat.current
    val reduceMotion = LocalReduceMotion.current

    if (points.size < 2) return

    val hasBaselineOverlay = remember(baselinePoints, points) {
        baselinePoints != null && baselinePoints.size >= 2
    }

    var selectedIndex by remember(points) { mutableIntStateOf(-1) }
    val sweep = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(points, reduceMotion) {
        if (reduceMotion) {
            sweep.snapTo(1f)
        } else {
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }

    val minVal = remember(points, baselinePoints) {
        val activeMin = points.minOf { it.balancePaisa }
        val baseMin = baselinePoints?.takeIf { it.isNotEmpty() }?.minOf { it.balancePaisa } ?: activeMin
        minOf(0L, activeMin, baseMin)
    }
    val maxVal = remember(points, baselinePoints) {
        val activeMax = points.maxOf { it.balancePaisa }
        val baseMax = baselinePoints?.takeIf { it.isNotEmpty() }?.maxOf { it.balancePaisa } ?: activeMax
        maxOf(activeMax, baseMax).coerceAtLeast(minVal + 10_000L)
    }
    val range = remember(minVal, maxVal) { (maxVal - minVal).toFloat().coerceAtLeast(1f) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM", Locale.US) }

    val selectedPoint = selectedIndex.takeIf { it in points.indices }?.let { points[it] }
    val displayPoint = selectedPoint ?: points.last()
    val matchingBaselinePoint = remember(selectedIndex, baselinePoints, points) {
        if (!hasBaselineOverlay || baselinePoints == null) null
        else {
            val idx = if (selectedIndex in baselinePoints.indices) selectedIndex else baselinePoints.lastIndex
            baselinePoints.getOrNull(idx)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cashflow_forecast_chart")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.m))
                .background(glass.subtleFill)
                .border(0.75.dp, colors.outline, RoundedCornerShape(Radius.m))
                .padding(horizontal = Space.m, vertical = Space.s),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val dayOffset = (displayPoint.epochDay - points.first().epochDay).coerceAtLeast(0L)
                Text(
                    text = if (selectedPoint != null) {
                        "${LocalDate.ofEpochDay(selectedPoint.epochDay).format(dateFmt)} · Day +$dayOffset"
                    } else {
                        "Projected End (${LocalDate.ofEpochDay(displayPoint.epochDay).format(dateFmt)})"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                if (selectedPoint?.milestoneLabel != null) {
                    Text(
                        text = selectedPoint.milestoneLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = moneyFormat.format(displayPoint.balancePaisa),
                    style = AmountStyle.row,
                    fontWeight = FontWeight.Bold,
                    color = if (displayPoint.balancePaisa < 0L) colors.expense else colors.primary
                )
                if (hasBaselineOverlay && matchingBaselinePoint != null) {
                    val diff = displayPoint.balancePaisa - matchingBaselinePoint.balancePaisa
                    val diffPrefix = if (diff >= 0L) "+" else "−"
                    Text(
                        text = "Base: ${moneyFormat.format(matchingBaselinePoint.balancePaisa)} ($diffPrefix${moneyFormat.format(kotlin.math.abs(diff))})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (diff >= 0L) colors.income else colors.expense,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (hasBaselineOverlay) {
            Spacer(Modifier.height(Space.xs))
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.m),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("forecast_baseline_legend")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                    )
                    Text(
                        text = "What-If Scenario",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(colors.outlineStrong)
                    )
                    Text(
                        text = "Baseline",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(Space.m))

        val lineColor = colors.primary
        val accentGold = colors.accent
        val dangerColor = colors.expense
        val gridColor = colors.outline.copy(alpha = 0.55f)
        val baselineColor = colors.outlineStrong.copy(alpha = 0.85f)
        val surfaceColor = colors.surface

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val idx = (frac * (points.size - 1)).toInt().coerceIn(0, points.lastIndex)
                        selectedIndex = if (selectedIndex == idx) -1 else idx
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        selectedIndex = (frac * (points.size - 1)).toInt().coerceIn(0, points.lastIndex)
                    }
                }
                .drawWithCache {
                    val topPad = 14.dp.toPx()
                    val bottomPad = 16.dp.toPx()
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                    val chartW = size.width.coerceAtLeast(1f)

                    fun xFor(i: Int, count: Int): Float = (i.toFloat() / (count - 1).coerceAtLeast(1)) * chartW
                    fun yFor(v: Long): Float = topPad + chartH - (((v - minVal).toFloat() / range) * chartH)

                    val gridDash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    val baseDash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    val gridYs = FloatArray(3) { g -> topPad + (chartH * (g + 1) / 4f) }
                    val showZeroLine = minVal < 0L
                    val zeroY = if (showZeroLine) yFor(0L) else 0f

                    val coords = Array(points.size) { idx ->
                        Offset(xFor(idx, points.size), yFor(points[idx].balancePaisa))
                    }
                    val linePath = Path()
                    val areaPath = Path()
                    linePath.moveTo(coords[0].x, coords[0].y)
                    areaPath.moveTo(coords[0].x, topPad + chartH)
                    areaPath.lineTo(coords[0].x, coords[0].y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        linePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        areaPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                    areaPath.lineTo(coords.last().x, topPad + chartH)
                    areaPath.close()

                    val baselineCoords: Array<Offset>? = if (hasBaselineOverlay && baselinePoints != null) {
                        Array(baselinePoints.size) { idx ->
                            Offset(xFor(idx, baselinePoints.size), yFor(baselinePoints[idx].balancePaisa))
                        }
                    } else null
                    val baselinePath: Path? = baselineCoords?.let { bCoords ->
                        Path().apply {
                            moveTo(bCoords[0].x, bCoords[0].y)
                            for (i in 0 until bCoords.lastIndex) {
                                val p0 = bCoords[i]
                                val p1 = bCoords[i + 1]
                                val cx = (p0.x + p1.x) / 2f
                                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                            }
                        }
                    }

                    val areaBrush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to lineColor.copy(alpha = 0.28f),
                            0.65f to lineColor.copy(alpha = 0.08f),
                            1.0f to Color.Transparent
                        ),
                        startY = topPad,
                        endY = topPad + chartH
                    )
                    val lineStroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val baseStroke = Stroke(
                        width = 1.75.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = baseDash
                    )
                    val zeroStrokeW = 1.5.dp.toPx()
                    val milestoneHalo = 8.dp.toPx()
                    val milestoneDot = 4.dp.toPx()
                    val milestoneCore = 1.6.dp.toPx()
                    val scrubHalo = 10.dp.toPx()
                    val scrubDot = 5.dp.toPx()
                    val scrubCore = 2.2.dp.toPx()
                    val milestoneIndices = points.indices.filter { points[it].hasMilestone }

                    onDrawBehind {
                        for (gy in gridYs) {
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, gy),
                                end = Offset(chartW, gy),
                                strokeWidth = 1f,
                                pathEffect = gridDash
                            )
                        }

                        if (showZeroLine) {
                            drawLine(
                                color = dangerColor.copy(alpha = 0.65f),
                                start = Offset(0f, zeroY),
                                end = Offset(chartW, zeroY),
                                strokeWidth = zeroStrokeW,
                                pathEffect = gridDash
                            )
                        }

                        clipRect(right = chartW * sweep.value) {
                            if (baselinePath != null) {
                                drawPath(
                                    path = baselinePath,
                                    color = baselineColor,
                                    style = baseStroke
                                )
                            }
                            drawPath(path = areaPath, brush = areaBrush)
                            drawPath(path = linePath, color = lineColor, style = lineStroke)

                            for (idx in milestoneIndices) {
                                val c = coords[idx]
                                drawCircle(color = accentGold.copy(alpha = 0.24f), radius = milestoneHalo, center = c)
                                drawCircle(color = accentGold, radius = milestoneDot, center = c)
                                drawCircle(color = surfaceColor, radius = milestoneCore, center = c)
                            }
                        }

                        if (selectedIndex in coords.indices) {
                            val sel = coords[selectedIndex]
                            drawLine(
                                color = accentGold.copy(alpha = 0.7f),
                                start = Offset(sel.x, topPad),
                                end = Offset(sel.x, topPad + chartH),
                                strokeWidth = zeroStrokeW
                            )
                            if (baselineCoords != null && selectedIndex in baselineCoords.indices) {
                                val bSel = baselineCoords[selectedIndex]
                                drawCircle(color = baselineColor.copy(alpha = 0.3f), radius = milestoneHalo, center = bSel)
                                drawCircle(color = baselineColor, radius = milestoneDot, center = bSel)
                                drawCircle(color = surfaceColor, radius = milestoneCore, center = bSel)
                            }
                            drawCircle(color = accentGold.copy(alpha = 0.25f), radius = scrubHalo, center = sel)
                            drawCircle(color = accentGold, radius = scrubDot, center = sel)
                            drawCircle(color = surfaceColor, radius = scrubCore, center = sel)
                        }
                    }
                }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = LocalDate.ofEpochDay(points.first().epochDay).format(dateFmt),
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
            Text(
                text = "Tap or drag to inspect",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary.copy(alpha = 0.75f)
            )
            Text(
                text = LocalDate.ofEpochDay(points.last().epochDay).format(dateFmt),
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
        }
    }
}
