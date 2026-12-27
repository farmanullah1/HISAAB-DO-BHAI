package com.example.ui.charts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.zakat.ZakatYearComparisonPoint
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import kotlin.math.max

/**
 * Grouped bar comparison of yearly eligible wealth vs. Nisab threshold,
 * accompanied by payable vs. paid Zakat summary rows.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZakatHistoryComparisonChart(
    points: List<ZakatYearComparisonPoint>,
    privacyMode: Boolean,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val displayPoints = points.takeLast(5)
    val maxVal = max(
        1L,
        displayPoints.maxOf { max(it.eligibleWealthPaisa, it.nisabThresholdPaisa) }
    ).toFloat()

    Surface(
        shape = RoundedCornerShape(Radius.l),
        color = glass.cardFill,
        border = BorderStroke(1.dp, glass.borderEdge),
        modifier = modifier
            .fillMaxWidth()
            .testTag("zakat_yoy_comparison_card")
            .semantics {
                contentDescription = "Year-over-year Zakat and Nisab comparison across ${displayPoints.size} years"
            }
    ) {
        Column(
            modifier = Modifier.padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Text(
                text = "Year-over-Year Nisab Comparison",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.m),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendDot(color = colors.primary, label = "Eligible wealth")
                LegendDot(color = colors.accent, label = "Nisab threshold")
            }

            if (!privacyMode) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .testTag("zakat_yoy_chart_canvas")
                ) {
                    val slotCount = displayPoints.size
                    val bottomPad = 6.dp.toPx()
                    val topPad = 8.dp.toPx()
                    val drawH = (size.height - bottomPad - topPad).coerceAtLeast(1f)
                    val slotW = size.width / slotCount.toFloat()
                    val barW = (slotW * 0.28f).coerceIn(8.dp.toPx(), 26.dp.toPx())
                    val gap = 4.dp.toPx()

                    drawLine(
                        color = colors.outlineStrong.copy(alpha = 0.5f),
                        start = Offset(0f, size.height - bottomPad),
                        end = Offset(size.width, size.height - bottomPad),
                        strokeWidth = 1.dp.toPx()
                    )

                    displayPoints.forEachIndexed { idx, pt ->
                        val centerX = slotW * idx + slotW / 2f
                        val wealthH = ((pt.eligibleWealthPaisa.toFloat() / maxVal) * drawH).coerceAtLeast(2.dp.toPx())
                        val nisabH = ((pt.nisabThresholdPaisa.toFloat() / maxVal) * drawH).coerceAtLeast(2.dp.toPx())
                        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                        drawRoundRect(
                            color = colors.primary,
                            topLeft = Offset(centerX - gap / 2f - barW, size.height - bottomPad - wealthH),
                            size = Size(barW, wealthH),
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = colors.accent,
                            topLeft = Offset(centerX + gap / 2f, size.height - bottomPad - nisabH),
                            size = Size(barW, nisabH),
                            cornerRadius = corner
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                displayPoints.forEach { pt ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = pt.year.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (privacyMode) {
                                "••••"
                            } else if (pt.zakatPayablePaisa > 0L) {
                                "${formatCompactPkr(pt.zakatPaidPaisa)}/${formatCompactPkr(pt.zakatPayablePaisa)}"
                            } else {
                                "Below"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pt.zakatPayablePaisa > 0L && pt.zakatPaidPaisa >= pt.zakatPayablePaisa) {
                                colors.income
                            } else {
                                colors.inkSecondary
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = "Bottom readout shows Zakat Paid / Payable per year.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
        }
    }
}

private fun formatCompactPkr(paisa: Long): String {
    val rupees = paisa / 100.0
    return when {
        rupees >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", rupees / 1_000_000.0)
        rupees >= 1_000 -> String.format(java.util.Locale.US, "%.0fk", rupees / 1_000.0)
        else -> String.format(java.util.Locale.US, "%.0f", rupees)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HisaabTheme.colors.inkSecondary
        )
    }
}
