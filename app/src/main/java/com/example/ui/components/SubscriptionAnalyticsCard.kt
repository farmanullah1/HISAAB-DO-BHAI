package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.SubscriptionAnnualSummary
import com.example.core.money.PkrFormatter
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.SubscriptionPriceLogEntity
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SubscriptionAnalyticsCard(
    summary: SubscriptionAnnualSummary,
    onOpenAllLogs: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass

    GlassCard(
        variant = GlassVariant.Hero,
        shape = RoundedCornerShape(Radius.xl),
        modifier = modifier
            .fillMaxWidth()
            .testTag("subscription_analytics_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ANNUAL COMMITMENTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Text(
                    text = PkrFormatter.format(summary.annualExpenseTotalPaisa),
                    style = AmountStyle.card,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Text(
                    text = "${PkrFormatter.format(summary.monthlyAveragePaisa)} / month avg · ${summary.activeExpenseRuleCount} active bills",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }

            if (summary.totalPriceHikeCount > 0 && onOpenAllLogs != null) {
                GlassButton(
                    onClick = onOpenAllLogs,
                    variant = GlassButtonVariant.Tonal,
                    testTag = "open_price_hike_history_button",
                    leadingIcon = {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                ) {
                    Text("${summary.totalPriceHikeCount} Hike${if (summary.totalPriceHikeCount == 1) "" else "s"}")
                }
            }
        }

        if (summary.nextRenewalTitle != null && summary.nextRenewalDaysAway != null) {
            Spacer(Modifier.height(Space.s))
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = glass.subtleFill,
                border = BorderStroke(1.dp, glass.borderEdge),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.m, vertical = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Next renewal: ${summary.nextRenewalTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = when (summary.nextRenewalDaysAway) {
                            0 -> "Today"
                            1 -> "Tomorrow"
                            else -> "In ${summary.nextRenewalDaysAway}d"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
            }
        }

        if (summary.netAnnualHikeImpactPaisa != 0L) {
            Spacer(Modifier.height(Space.xs))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    tint = if (summary.netAnnualHikeImpactPaisa > 0L) colors.error else colors.income,
                    modifier = Modifier.size(14.dp)
                )
                val sign = if (summary.netAnnualHikeImpactPaisa > 0L) "+" else "−"
                Text(
                    text = "Net annual price change: $sign${PkrFormatter.format(kotlin.math.abs(summary.netAnnualHikeImpactPaisa))}/yr",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (summary.netAnnualHikeImpactPaisa > 0L) colors.error else colors.income
                )
            }
        }
    }
}

@Composable
fun PriceHikeHistoryDialog(
    title: String,
    logs: List<SubscriptionPriceLogEntity>,
    rulesById: Map<Long, RecurringRuleEntity>,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

    GlassDialog(
        onDismissRequest = onDismiss,
        title = title,
        actions = {
            GlassButton(onClick = onDismiss, variant = GlassButtonVariant.Primary) {
                Text("Close")
            }
        }
    ) {
        if (logs.isEmpty()) {
            Text(
                text = "No price changes logged yet. Edit a recurring bill amount or accept a CSV bill drift suggestion to build a history.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                logs.forEachIndexed { idx, log ->
                    if (idx > 0) HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))
                    val ruleTitle = rulesById[log.recurringRuleId]?.title ?: "Recurring Bill"
                    val delta = log.newAmountPaisa - log.previousAmountPaisa
                    val isIncrease = delta > 0L
                    val dateLabel = Instant.ofEpochMilli(log.effectiveEpochMs)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                        .format(dateFmt)
                    val sourceLabel = if (log.source == SubscriptionPriceLogEntity.SOURCE_CSV_DRIFT) "CSV drift" else "Manual edit"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ruleTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$dateLabel · $sourceLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                            if (log.note.isNotBlank()) {
                                Text(
                                    text = log.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${PkrFormatter.format(log.previousAmountPaisa)} → ${PkrFormatter.format(log.newAmountPaisa)}",
                                style = AmountStyle.small,
                                color = colors.ink
                            )
                            Text(
                                text = "${if (isIncrease) "+" else "−"}${PkrFormatter.format(kotlin.math.abs(delta))}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isIncrease) colors.error else colors.income
                            )
                        }
                    }
                }
            }
        }
    }
}
