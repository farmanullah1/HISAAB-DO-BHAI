package com.example.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalMoneyFormat
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class KarzBalancePoint(
    val dateEpochMs: Long,
    val remainingPaisa: Long,
    val eventType: DebtEventType
)

private fun DebtEventType.shortLabel(): String = when (this) {
    DebtEventType.ORIGINAL_ADVANCE -> "Started"
    DebtEventType.ADDITIONAL_ADVANCE -> "Added"
    DebtEventType.REPAYMENT -> "Payment"
    DebtEventType.WRITE_OFF -> "Write-off"
    DebtEventType.ADJUSTMENT -> "Adjusted"
}

/**
 * Computes chronological remaining balance trajectory from debt events.
 */
fun computeKarzBalanceTrajectory(
    events: List<DebtEventEntity>,
    originalPrincipalPaisa: Long
): List<KarzBalancePoint> {
    if (events.isEmpty()) return emptyList()
    val sorted = events.sortedWith(compareBy<DebtEventEntity> { it.dateEpochMs }.thenBy { it.id })
    val hasOriginalEvent = sorted.any { it.type == DebtEventType.ORIGINAL_ADVANCE }
    var running = if (hasOriginalEvent) 0L else originalPrincipalPaisa.coerceAtLeast(0L)
    val points = ArrayList<KarzBalancePoint>(sorted.size + 1)

    if (!hasOriginalEvent) {
        points.add(
            KarzBalancePoint(
                dateEpochMs = sorted.first().dateEpochMs,
                remainingPaisa = running,
                eventType = DebtEventType.ORIGINAL_ADVANCE
            )
        )
    }

    for (event in sorted) {
        when (event.type) {
            DebtEventType.ORIGINAL_ADVANCE,
            DebtEventType.ADDITIONAL_ADVANCE -> running += event.amountPaisa.coerceAtLeast(0L)
            DebtEventType.REPAYMENT,
            DebtEventType.WRITE_OFF -> running = (running - event.amountPaisa.coerceAtLeast(0L)).coerceAtLeast(0L)
            DebtEventType.ADJUSTMENT -> running = (running - event.amountPaisa).coerceAtLeast(0L)
        }
        points.add(
            KarzBalancePoint(
                dateEpochMs = event.dateEpochMs,
                remainingPaisa = running,
                eventType = event.type
            )
        )
    }
    return points
}

/**
 * Compact Solar Gold payoff trajectory card for DebtDetailScreen with interactive milestone scrubbing.
 * Uses [drawWithCache] so line/area paths and gradients are built once per layout change.
 */
@Composable
fun KarzRepaymentTrendCard(
    events: List<DebtEventEntity>,
    originalPrincipalPaisa: Long,
    progressFraction: Float,
    privacyMode: Boolean,
    modifier: Modifier = Modifier
) {
    val points = remember(events, originalPrincipalPaisa) {
        computeKarzBalanceTrajectory(events, originalPrincipalPaisa)
    }
    if (points.size < 2) return

    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFormat = LocalMoneyFormat.current
    val reduceMotion = LocalReduceMotion.current
    val dateFmt = remember { SimpleDateFormat("d MMM", Locale.getDefault()) }

    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val activePoint = selectedIndex?.let { points.getOrNull(it) }

    val sweep = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(points, reduceMotion) {
        if (reduceMotion) {
            sweep.snapTo(1f)
        } else {
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
    }

    val peakPaisa = remember(points) { points.maxOf { it.remainingPaisa }.coerceAtLeast(1L) }
    val pctPaid = (progressFraction.coerceIn(0f, 1f) * 100f).toInt()
    val lineColor = if (pctPaid >= 100) colors.income else colors.primary
    val dotGold = colors.accent
    val surfaceColor = colors.surface
    val gridColor = colors.outline.copy(alpha = 0.45f)

    Surface(
        shape = RoundedCornerShape(Radius.l),
        color = glass.cardFill,
        border = BorderStroke(1.dp, glass.borderEdge),
        modifier = modifier
            .fillMaxWidth()
            .testTag("karz_repayment_trend_card")
    ) {
        Column(
            modifier = Modifier.padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Balance Payoff Trend",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    val subtitle = if (activePoint != null && !privacyMode) {
                        "${dateFmt.format(Date(activePoint.dateEpochMs))} · ${activePoint.eventType.shortLabel()} · ${moneyFormat.format(activePoint.remainingPaisa)} left"
                    } else if (activePoint != null) {
                        "${dateFmt.format(Date(activePoint.dateEpochMs))} · ${activePoint.eventType.shortLabel()} · ••••"
                    } else {
                        "${points.size} milestones · tap or drag to inspect"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activePoint != null) lineColor else colors.inkSecondary,
                        fontWeight = if (activePoint != null) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.testTag("karz_trend_scrub_readout")
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(lineColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (pctPaid >= 100) "Settled" else "$pctPaid% paid",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = lineColor
                    )
                }
            }

            if (!privacyMode) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(98.dp)
                        .testTag("karz_repayment_trend_canvas")
                        .pointerInput(points.size) {
                            detectTapGestures { offset ->
                                val padH = 8.dp.toPx()
                                val drawW = (size.width - padH * 2f).coerceAtLeast(1f)
                                val frac = ((offset.x - padH) / drawW).coerceIn(0f, 1f)
                                selectedIndex = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                            }
                        }
                        .pointerInput(points.size) {
                            detectHorizontalDragGestures(
                                onDragEnd = { },
                                onDragCancel = { },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val padH = 8.dp.toPx()
                                    val drawW = (size.width - padH * 2f).coerceAtLeast(1f)
                                    val frac = ((change.position.x - padH) / drawW).coerceIn(0f, 1f)
                                    selectedIndex = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                                }
                            )
                        }
                        .drawWithCache {
                            val padH = 8.dp.toPx()
                            val padTop = 10.dp.toPx()
                            val padBottom = 10.dp.toPx()
                            val drawW = (size.width - padH * 2f).coerceAtLeast(1f)
                            val drawH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                            val coords = Array(points.size) { idx ->
                                val xFrac = idx.toFloat() / (points.size - 1).coerceAtLeast(1)
                                val yFrac = points[idx].remainingPaisa.toFloat() / peakPaisa.toFloat()
                                Offset(
                                    x = padH + xFrac * drawW,
                                    y = padTop + (1f - yFrac.coerceIn(0f, 1f)) * drawH
                                )
                            }

                            val linePath = Path()
                            val areaPath = Path()
                            linePath.moveTo(coords[0].x, coords[0].y)
                            areaPath.moveTo(coords[0].x, padTop + drawH)
                            areaPath.lineTo(coords[0].x, coords[0].y)
                            for (i in 0 until coords.lastIndex) {
                                val p0 = coords[i]
                                val p1 = coords[i + 1]
                                val cx = (p0.x + p1.x) / 2f
                                linePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                                areaPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                            }
                            areaPath.lineTo(coords.last().x, padTop + drawH)
                            areaPath.close()

                            val areaBrush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to lineColor.copy(alpha = 0.24f),
                                    0.85f to lineColor.copy(alpha = 0.04f),
                                    1.0f to Color.Transparent
                                ),
                                startY = padTop,
                                endY = padTop + drawH
                            )
                            val strokeStyle = Stroke(
                                width = 2.25.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            val crosshairDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            val baseY = padTop + drawH
                            val midY = padTop + drawH / 2f
                            val haloR = 5.5.dp.toPx()
                            val dotR = 3.dp.toPx()
                            val coreR = 1.25.dp.toPx()
                            val activeHaloR = 8.5.dp.toPx()
                            val activeDotR = 4.5.dp.toPx()

                            onDrawBehind {
                                drawLine(
                                    color = gridColor,
                                    start = Offset(padH, midY),
                                    end = Offset(size.width - padH, midY),
                                    strokeWidth = 1f,
                                    pathEffect = dash
                                )
                                drawLine(
                                    color = gridColor,
                                    start = Offset(padH, baseY),
                                    end = Offset(size.width - padH, baseY),
                                    strokeWidth = 1.dp.toPx()
                                )
                                clipRect(right = size.width * sweep.value) {
                                    drawPath(path = areaPath, brush = areaBrush)
                                    drawPath(path = linePath, color = lineColor, style = strokeStyle)
                                    for (i in coords.indices) {
                                        val c = coords[i]
                                        val isPayment = points[i].eventType == DebtEventType.REPAYMENT ||
                                            points[i].eventType == DebtEventType.WRITE_OFF
                                        val dotColor = if (isPayment) dotGold else lineColor
                                        drawCircle(color = dotColor.copy(alpha = 0.22f), radius = haloR, center = c)
                                        drawCircle(color = dotColor, radius = dotR, center = c)
                                        drawCircle(color = surfaceColor, radius = coreR, center = c)
                                    }
                                }
                                val sel = selectedIndex?.let { coords.getOrNull(it) }
                                if (sel != null) {
                                    drawLine(
                                        color = dotGold.copy(alpha = 0.72f),
                                        start = Offset(sel.x, padTop),
                                        end = Offset(sel.x, baseY),
                                        strokeWidth = 1.25.dp.toPx(),
                                        pathEffect = crosshairDash
                                    )
                                    drawCircle(color = dotGold.copy(alpha = 0.28f), radius = activeHaloR, center = sel)
                                    drawCircle(color = dotGold, radius = activeDotR, center = sel)
                                    drawCircle(color = surfaceColor, radius = 1.75.dp.toPx(), center = sel)
                                }
                            }
                        }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dateFmt.format(Date(points.first().dateEpochMs)),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Text(
                    text = if (privacyMode) "••••" else "Peak ${moneyFormat.format(peakPaisa)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Text(
                    text = dateFmt.format(Date(points.last().dateEpochMs)),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
        }
    }
}
