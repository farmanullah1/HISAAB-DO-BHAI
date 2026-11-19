package com.example.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.KarzSummary
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme

@Composable
fun KarzLiabilityGauge(
    karzSummary: KarzSummary?,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val animationProgress = remember { Animatable(0f) }

    LaunchedEffect(karzSummary) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(1f, tween(800))
    }

    val receivables = karzSummary?.totalGavePaisa ?: 0L
    val payables = karzSummary?.totalTookPaisa ?: 0L
    val netBalance = karzSummary?.netKarzPaisa ?: 0L
    val totalVolume = (receivables + payables).coerceAtLeast(1L)

    val receivableRatio = (receivables.toFloat() / totalVolume.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
            .testTag("karz_liability_gauge"),
        color = colors.surfaceRaised,
        contentColor = colors.ink,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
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
                    receivables > payables * 1.5 -> Triple("Strong Asset", colors.income.copy(alpha = 0.15f), colors.income)
                    receivables >= payables -> Triple("Balanced Position", colors.primaryContainer, colors.onPrimaryContainer)
                    else -> Triple("Heavy Payable", colors.expense.copy(alpha = 0.15f), colors.expense)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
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
            Box(
                modifier = Modifier.size(width = 220.dp, height = 120.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(
                    modifier = Modifier.size(width = 220.dp, height = 120.dp)
                ) {
                    val strokeWidth = 24.dp.toPx()
                    val arcSize = Size(size.width - strokeWidth, (size.width - strokeWidth))
                    val topLeft = Offset(strokeWidth / 2f, 0f)

                    drawArc(
                        color = trackColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    val recSweep = 180f * receivableRatio * animationProgress.value
                    if (recSweep > 0) {
                        drawArc(
                            color = incomeColor,
                            startAngle = 180f,
                            sweepAngle = recSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }

                    val paySweep = 180f * (1f - receivableRatio) * animationProgress.value
                    if (paySweep > 0) {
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

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = if (netBalance >= 0) "Net Receivable" else "Net Payable",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = Money.formatPkr(kotlin.math.abs(netBalance)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (netBalance >= 0) colors.income else colors.expense
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallReceived,
                        contentDescription = null,
                        tint = colors.income,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("I Gave (Receivable)", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Text(Money.formatPkr(receivables), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.ink)
                    }
                }

                Box(modifier = Modifier.width(1.dp).height(24.dp).background(colors.outline))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallMade,
                        contentDescription = null,
                        tint = colors.expense,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("I Took (Payable)", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Text(Money.formatPkr(payables), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.ink)
                    }
                }
            }
        }
    }
}

