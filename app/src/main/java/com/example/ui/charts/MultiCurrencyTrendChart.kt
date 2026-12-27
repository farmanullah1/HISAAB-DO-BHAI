package com.example.ui.charts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.finance.FxCurrencyTrendSeries
import com.example.core.finance.FxRateHistoryCalculator
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * Multi-currency normalized % change comparison chart overlaid against a 0% baseline,
 * supporting tap and horizontal drag scrubbing to inspect dated PKR rates and % deltas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiCurrencyTrendChart(
    series: List<FxCurrencyTrendSeries>,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val palette = listOf(
        colors.primary,
        colors.accent,
        colors.transfer,
        colors.committee,
        colors.expense
    )
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US) }

    val allPercents = remember(series) { series.flatMap { it.points.map { pt -> pt.percentChange } } }
    val minPct = (allPercents.minOrNull() ?: -1.0).coerceAtMost(0.0)
    val maxPct = (allPercents.maxOrNull() ?: 1.0).coerceAtLeast(0.0)
    val rangePct = max(0.5, maxPct - minPct)

    val allDays = remember(series) {
        series.flatMap { s -> s.points.map { it.epochDay } }.distinct().sorted()
    }
    val minDay = allDays.firstOrNull() ?: 0L
    val maxDay = allDays.lastOrNull() ?: 1L
    val daySpan = max(1L, maxDay - minDay).toFloat()

    var scrubbedEpochDay by remember(series) { mutableStateOf<Long?>(null) }

    fun nearestDayForX(x: Float, widthPx: Float, padHPx: Float): Long? {
        if (allDays.isEmpty()) return null
        val drawW = (widthPx - padHPx * 2f).coerceAtLeast(1f)
        val frac = ((x - padHPx) / drawW).coerceIn(0f, 1f)
        val targetDay = minDay + frac * daySpan
        return allDays.minByOrNull { abs(it - targetDay) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Multi-currency FX trend comparison chart showing ${series.joinToString { it.currencyCode }}. Tap or drag to inspect dates."
            },
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        val activeDay = scrubbedEpochDay
        if (activeDay != null) {
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = glass.subtleFill,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fx_chart_scrub_tooltip")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = LocalDate.ofEpochDay(activeDay).format(dateFmt),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(Radius.pill))
                                .clickable { scrubbedEpochDay = null }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("fx_chart_scrub_clear")
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Space.m),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        series.forEachIndexed { idx, s ->
                            val pt = s.points.lastOrNull { it.epochDay <= activeDay } ?: s.points.firstOrNull()
                            if (pt != null) {
                                val lineColor = palette[idx % palette.size]
                                val ratePkr = pt.rateMicros / 1_000_000.0
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(lineColor)
                                    )
                                    Text(
                                        text = "${s.currencyCode} ${String.format(Locale.US, "%.2f", ratePkr)} (${FxRateHistoryCalculator.formatDeltaPercent(pt.percentChange)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.ink,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .testTag("fx_multi_currency_chart_canvas")
                .pointerInput(allDays) {
                    detectTapGestures { offset ->
                        val padH = 8.dp.toPx()
                        val picked = nearestDayForX(offset.x, size.width.toFloat(), padH)
                        scrubbedEpochDay = if (scrubbedEpochDay == picked) null else picked
                    }
                }
                .pointerInput(allDays) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val padH = 8.dp.toPx()
                        scrubbedEpochDay = nearestDayForX(change.position.x, size.width.toFloat(), padH)
                    }
                }
        ) {
            val padH = 8.dp.toPx()
            val padV = 10.dp.toPx()
            val drawW = (size.width - padH * 2f).coerceAtLeast(1f)
            val drawH = (size.height - padV * 2f).coerceAtLeast(1f)

            fun yFor(pct: Double): Float {
                val frac = ((pct - minPct) / rangePct).toFloat().coerceIn(0f, 1f)
                return padV + (1f - frac) * drawH
            }

            fun xFor(day: Long): Float {
                val frac = ((day - minDay).toFloat() / daySpan).coerceIn(0f, 1f)
                return padH + frac * drawW
            }

            val zeroDash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            val scrubDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            val zeroY = yFor(0.0)
            drawLine(
                color = colors.outlineStrong.copy(alpha = 0.65f),
                start = Offset(padH, zeroY),
                end = Offset(size.width - padH, zeroY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = zeroDash
            )

            activeDay?.let { day ->
                val cx = xFor(day)
                drawLine(
                    color = colors.accent.copy(alpha = 0.85f),
                    start = Offset(cx, padV * 0.5f),
                    end = Offset(cx, size.height - padV * 0.5f),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = scrubDash
                )
            }

            val reusablePath = Path()
            val strokeStyle = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            series.forEachIndexed { idx, s ->
                val lineColor = palette[idx % palette.size]
                reusablePath.reset()
                s.points.forEachIndexed { pIdx, pt ->
                    val x = xFor(pt.epochDay)
                    val y = yFor(pt.percentChange)
                    if (pIdx == 0) reusablePath.moveTo(x, y) else reusablePath.lineTo(x, y)
                }
                if (s.points.size >= 2) {
                    drawPath(
                        path = reusablePath,
                        color = lineColor,
                        style = strokeStyle
                    )
                }
                val highlighted = activeDay?.let { day ->
                    s.points.lastOrNull { it.epochDay <= day } ?: s.points.firstOrNull()
                } ?: s.points.last()
                val hx = xFor(highlighted.epochDay)
                val hy = yFor(highlighted.percentChange)
                if (activeDay != null) {
                    drawCircle(
                        color = lineColor.copy(alpha = 0.25f),
                        radius = 7.dp.toPx(),
                        center = Offset(hx, hy)
                    )
                }
                drawCircle(
                    color = lineColor,
                    radius = if (activeDay != null) 4.dp.toPx() else 3.5.dp.toPx(),
                    center = Offset(hx, hy)
                )
            }
        }

        if (activeDay == null) {
            Text(
                text = "Tap or drag chart to inspect rates by date",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            series.forEachIndexed { idx, s ->
                val lineColor = palette[idx % palette.size]
                val latestPct = s.points.lastOrNull()?.percentChange ?: 0.0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(lineColor)
                    )
                    Text(
                        text = "${s.currencyCode} ${FxRateHistoryCalculator.formatDeltaPercent(latestPct)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                }
            }
        }
    }
}
