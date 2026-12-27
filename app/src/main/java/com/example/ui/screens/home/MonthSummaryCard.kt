package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.money.PkrFormatter
import com.example.data.model.MonthlySummary
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.GlassCard
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun MonthSummaryCard(
    summary: MonthlySummary,
    privacyMode: Boolean,
    scopeLabel: String? = null,
    windowLabel: String? = null,
    onOpenInsights: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val netPaisa = summary.incomePaisa - summary.expensePaisa

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val baseTitle = windowLabel ?: stringResource(R.string.home_month_summary_title)
            Text(
                text = if (scopeLabel != null) "$baseTitle · $scopeLabel" else baseTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onOpenInsights != null) {
                TextButton(
                    onClick = onOpenInsights,
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("home_open_insights_button")
                ) {
                    Text(
                        text = "Insights",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary
                    )
                }
            }
        }

        Spacer(Modifier.height(Space.m))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Income
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_action_income),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                AnimatedAmountText(
                    paisa = summary.incomePaisa,
                    hidden = privacyMode,
                    style = AmountStyle.large,
                    color = colors.income
                )
            }

            // Expense
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_action_expense),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                AnimatedAmountText(
                    paisa = summary.expensePaisa,
                    hidden = privacyMode,
                    style = AmountStyle.large,
                    color = colors.expense
                )
            }
        }

        // Visual Cashflow Proportion Bar
        val totalFlow = summary.incomePaisa + summary.expensePaisa
        val incomeFraction = if (totalFlow > 0L) (summary.incomePaisa.toFloat() / totalFlow.toFloat()).coerceIn(0.05f, 0.95f) else 0.5f

        Spacer(Modifier.height(Space.s))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(Radius.pill))
                .background(colors.surfaceSunken)
        ) {
            Box(
                modifier = Modifier
                    .weight(incomeFraction)
                    .height(8.dp)
                    .background(colors.income)
            )
            Box(
                modifier = Modifier
                    .weight(1f - incomeFraction)
                    .height(8.dp)
                    .background(colors.expense)
            )
        }

        if (!privacyMode && totalFlow > 0L) {
            val incomePct = ((summary.incomePaisa.toDouble() / totalFlow.toDouble()) * 100.0).toInt()
            val outPct = (100 - incomePct).coerceAtLeast(0)
            val daysElapsed = java.time.LocalDate.now().dayOfMonth.coerceAtLeast(1)
            val dailyOutPaisa = summary.expensePaisa / daysElapsed.toLong()
            Spacer(Modifier.height(Space.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$incomePct% in · $outPct% out",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                if (summary.expensePaisa > 0L) {
                    Text(
                        text = "Pace ${PkrFormatter.format(dailyOutPaisa)}/day",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.testTag("month_summary_daily_pace")
                    )
                }
            }
        }

        Spacer(Modifier.height(Space.m))
        HorizontalDivider(color = colors.outline.copy(alpha = 0.3f))
        Spacer(Modifier.height(Space.s))

        // Net Cash Flow Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_net_cash_flow),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (summary.incomePaisa > 0 && !privacyMode) {
                    val rate = ((netPaisa.toDouble() / summary.incomePaisa.toDouble()) * 100).toInt()
                    Spacer(Modifier.size(Space.s))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(if (rate >= 0) colors.primaryContainer else colors.expense.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (rate >= 0) "+$rate% saved" else "$rate%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (rate >= 0) colors.primary else colors.expense,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.width(Space.s))

            AnimatedAmountText(
                paisa = netPaisa,
                hidden = privacyMode,
                style = AmountStyle.card,
                color = if (netPaisa >= 0) colors.income else colors.expense,
                format = { p ->
                    val sign = if (p > 0) "+" else ""
                    sign + PkrFormatter.format(p)
                }
            )
        }
    }
}
