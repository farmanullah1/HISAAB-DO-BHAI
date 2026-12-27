package com.example.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.KarzSummary
import com.example.core.money.PkrFormatter
import com.example.ui.components.GlassCard
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KarzLiabilityGauge(
    karzSummary: KarzSummary?,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val reduceMotion = LocalReduceMotion.current
    val animationProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(karzSummary, reduceMotion) {
        if (reduceMotion) {
            animationProgress.snapTo(1f)
        } else {
            animationProgress.snapTo(0f)
            animationProgress.animateTo(1f, tween(Motion.SLOW))
        }
    }

    val receivables = karzSummary?.totalGavePaisa ?: 0L
    val payables = karzSummary?.totalTookPaisa ?: 0L
    val netBalance = karzSummary?.netKarzPaisa ?: 0L
    val hasActiveDebt = (receivables + payables) > 0L
    val totalVolume = (receivables + payables).coerceAtLeast(1L)
    val receivableRatio = if (hasActiveDebt) (receivables.toFloat() / totalVolume.toFloat()).coerceIn(0f, 1f) else 0f

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("karz_liability_gauge"),
        contentPadding = PaddingValues(Space.l)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Column(modifier = Modifier.padding(end = Space.s)) {
                    Text(
                        text = "DEBT RATIO & LIQUIDITY GAUGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Receivables vs payables balance",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }

                val (badgeText, badgeBg, badgeColor) = when {
                    !hasActiveDebt -> Triple("No Active Debt", glass.subtleFill, colors.inkSecondary)
                    receivables > payables * 1.5 -> Triple("Strong Asset", colors.income.copy(alpha = 0.15f), colors.income)
                    receivables >= payables -> Triple("Balanced Position", colors.primaryContainer, colors.onPrimaryContainer)
                    else -> Triple("Heavy Payable", colors.expense.copy(alpha = 0.15f), colors.expense)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.s))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val trackColor = colors.surfaceSunken
            val incomeColor = colors.income
            val expenseColor = colors.expense
            val goldAccent = colors.accent
            val tickColor = colors.outlineStrong.copy(alpha = 0.55f)
            Box(
                modifier = Modifier.size(width = 232.dp, height = 128.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(
                    modifier = Modifier.size(width = 232.dp, height = 128.dp)
                ) {
                    val strokeWidth = 22.dp.toPx()
                    val pad = 12.dp.toPx()
                    val arcDim = size.width - strokeWidth - pad * 2f
                    if (arcDim <= 0f || size.height <= 0f) return@Canvas
                    val arcSize = Size(arcDim, arcDim)
                    val topLeft = Offset((size.width - arcDim) / 2f, pad)
                    val cx = size.width / 2f
                    val cy = pad + arcDim / 2f
                    val outerTickR = arcDim / 2f + strokeWidth / 2f + 6.dp.toPx()

                    // Subtle outer dial ticks
                    for (t in 0..10) {
                        val angleRad = Math.PI + (t / 10.0) * Math.PI
                        val tickLen = if (t % 5 == 0) 6.dp.toPx() else 3.5.dp.toPx()
                        val sx = cx + (cos(angleRad) * (outerTickR - tickLen)).toFloat()
                        val sy = cy + (sin(angleRad) * (outerTickR - tickLen)).toFloat()
                        val ex = cx + (cos(angleRad) * outerTickR).toFloat()
                        val ey = cy + (sin(angleRad) * outerTickR).toFloat()
                        drawLine(
                            color = if (t == 5) goldAccent.copy(alpha = 0.7f) else tickColor,
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = if (t % 5 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    drawArc(
                        color = trackColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    if (hasActiveDebt) {
                        val recSweep = 180f * receivableRatio * animationProgress.value
                        if (recSweep > 0f) {
                            drawArc(
                                color = incomeColor.copy(alpha = 0.16f),
                                startAngle = 180f,
                                sweepAngle = recSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.horizontalGradient(listOf(incomeColor, goldAccent.copy(alpha = 0.85f))),
                                startAngle = 180f,
                                sweepAngle = recSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }

                        val paySweep = 180f * (1f - receivableRatio) * animationProgress.value
                        if (paySweep > 0f) {
                            drawArc(
                                color = expenseColor.copy(alpha = 0.14f),
                                startAngle = 0f,
                                sweepAngle = -paySweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth + 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = expenseColor,
                                startAngle = 0f,
                                sweepAngle = -paySweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = when {
                            !hasActiveDebt -> "Net Balance"
                            netBalance >= 0 -> "Net Receivable"
                            else -> "Net Payable"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = PkrFormatter.formatPaisa(kotlin.math.abs(netBalance)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            !hasActiveDebt -> colors.ink
                            netBalance >= 0 -> colors.income
                            else -> colors.expense
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(glass.subtleFill)
                    .border(1.dp, colors.outline, RoundedCornerShape(Radius.m))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallReceived,
                        contentDescription = null,
                        tint = colors.income,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("I Gave (Receivable)", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Text(PkrFormatter.formatPaisa(receivables), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.ink)
                    }
                }

                Box(modifier = Modifier.width(1.dp).height(24.dp).background(colors.outline))

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallMade,
                        contentDescription = null,
                        tint = colors.expense,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("I Took (Payable)", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Text(PkrFormatter.formatPaisa(payables), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.ink)
                    }
                }
            }
        }
    }
}

