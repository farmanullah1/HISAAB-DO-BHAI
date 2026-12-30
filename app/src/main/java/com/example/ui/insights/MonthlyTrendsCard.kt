package com.example.ui.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.MonthlyComparisonSummary
import com.example.core.money.PkrFormatter
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import kotlin.math.abs

/**
 * Interactive 6-month Income / Expense / Savings-Rate trend chart with tap/drag scrubbing
 * and haptic tick feedback, paired with Top Category Movers MoM comparison.
 */
@Composable
fun MonthlyTrendsAndMoversCard(
    summary: MonthlyComparisonSummary,
    privacyMode: Boolean,
    onCategoryClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current
    val reduceMotion = LocalReduceMotion.current

    var selectedIndex by remember(summary.points) {
        mutableIntStateOf((summary.points.size - 1).coerceAtLeast(0))
    }

    fun formatMoney(paisa: Long): String =
        if (privacyMode) "Rs. ••••" else PkrFormatter.formatPaisa(paisa)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("insights_mom_trend_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "6-MONTH TRENDS & SAVINGS RATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = "Avg savings rate: ${if (privacyMode) "••%" else "${summary.averageSavingsRatePercent}%"}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.averageSavingsRatePercent >= 0) colors.income else colors.expense
                    )
                }
                Text(
                    text = "Tap or drag",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }

            Spacer(Modifier.height(Space.s))

            val activePoint = summary.points.getOrNull(selectedIndex)
            AnimatedVisibility(
                visible = activePoint != null,
                enter = if (reduceMotion) fadeIn(androidx.compose.animation.core.snap()) else fadeIn(),
                exit = if (reduceMotion) fadeOut(androidx.compose.animation.core.snap()) else fadeOut()
            ) {
                activePoint?.let { pt ->
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = HisaabTheme.glass.subtleFill,
                        border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Space.m, vertical = Space.s),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(pt.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.ink)
                                Text(
                                    text = "Save ${if (privacyMode) "••%" else "${pt.savingsRatePercent}%"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pt.savingsRatePercent >= 0) colors.income else colors.expense,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("+${formatMoney(pt.incomePaisa)}", style = MaterialTheme.typography.labelSmall, color = colors.income, fontWeight = FontWeight.SemiBold)
                                Text("−${formatMoney(pt.expensePaisa)}", style = MaterialTheme.typography.labelSmall, color = colors.expense, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(Space.m))

            val points = summary.points
            val incomeColor = colors.income
            val expenseColor = colors.expense
            val rateColor = colors.primary
            val highlightBg = colors.primaryContainer.copy(alpha = 0.38f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .pointerInput(points.size) {
                        if (points.isEmpty()) return@pointerInput
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            if (idx != selectedIndex) {
                                selectedIndex = idx
                                haptics?.tick()
                            }
                        }
                    }
                    .pointerInput(points.size) {
                        if (points.isEmpty()) return@pointerInput
                        detectHorizontalDragGestures { change, _ ->
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            if (idx != selectedIndex) {
                                selectedIndex = idx
                                haptics?.tick()
                            }
                        }
                    }
            ) {
                if (points.isEmpty()) return@Canvas
                val maxFlow = points.maxOf { maxOf(it.incomePaisa, it.expensePaisa) }.coerceAtLeast(1L).toFloat()
                val slotWidth = size.width / points.size
                val barWidth = (slotWidth * 0.24f).coerceIn(6f, 26f)
                val chartHeight = size.height - 16f

                val ratePath = Path()
                points.forEachIndexed { idx, pt ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    if (idx == selectedIndex) {
                        drawRoundRect(
                            color = highlightBg,
                            topLeft = Offset(slotWidth * idx + 4f, 0f),
                            size = Size(slotWidth - 8f, size.height),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }

                    val incH = (pt.incomePaisa.toFloat() / maxFlow) * (chartHeight * 0.85f)
                    val expH = (pt.expensePaisa.toFloat() / maxFlow) * (chartHeight * 0.85f)
                    drawRoundRect(
                        color = incomeColor,
                        topLeft = Offset(centerX - barWidth - 3f, chartHeight - incH),
                        size = Size(barWidth, incH.coerceAtLeast(2f)),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = expenseColor,
                        topLeft = Offset(centerX + 3f, chartHeight - expH),
                        size = Size(barWidth, expH.coerceAtLeast(2f)),
                        cornerRadius = CornerRadius(6f, 6f)
                    )

                    val normalizedRate = ((pt.savingsRatePercent.coerceIn(-100, 100) + 100f) / 200f)
                    val rateY = chartHeight - (normalizedRate * chartHeight * 0.82f) - 10f
                    if (idx == 0) ratePath.moveTo(centerX, rateY) else ratePath.lineTo(centerX, rateY)
                }

                drawPath(
                    path = ratePath,
                    color = rateColor,
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }

            Spacer(Modifier.height(Space.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                points.forEachIndexed { idx, pt ->
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx == selectedIndex) colors.primary else colors.inkSecondary
                    )
                }
            }
        }

        if (summary.topMovers.isNotEmpty()) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("insights_top_movers_card")
            ) {
                Text(
                    text = "TOP CATEGORY MOVERS (MONTH-OVER-MONTH)",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Spacer(Modifier.height(Space.s))
                summary.topMovers.forEachIndexed { idx, mover ->
                    val increased = mover.deltaPaisa > 0L
                    val tint = if (increased) colors.expense else colors.income
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        Icon(
                            imageVector = if (increased) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mover.categoryName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatMoney(mover.previousPaisa)} → ${formatMoney(mover.currentPaisa)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                        val sign = if (increased) "+" else "−"
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$sign${formatMoney(abs(mover.deltaPaisa))}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tint
                            )
                            mover.deltaPercent?.let { pct ->
                                Text(
                                    text = "${if (pct > 0) "+" else ""}$pct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint
                                )
                            }
                        }
                    }
                    if (idx < summary.topMovers.lastIndex) {
                        HorizontalDivider(color = HisaabTheme.glass.borderEdge)
                    }
                }
            }
        }
    }
}
