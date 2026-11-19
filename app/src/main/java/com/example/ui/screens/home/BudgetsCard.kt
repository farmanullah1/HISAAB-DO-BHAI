package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.finance.BudgetAlertStatus
import com.example.core.finance.BudgetPaceCalculator
import com.example.core.money.PkrFormatter
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategorySpendingItem
import com.example.ui.components.ClayCard
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

@Composable
fun BudgetsCard(
    budgets: List<BudgetProgressItem>,
    categorySpending: List<CategorySpendingItem> = emptyList(),
    privacyMode: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    if (budgets.isEmpty() && categorySpending.isEmpty()) return

    val paceSummary = remember(budgets) {
        if (budgets.isNotEmpty()) BudgetPaceCalculator.calculate(budgets) else null
    }

    ClayCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    imageVector = Icons.Default.PieChart,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Budgets & Daily Pace",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
            }

            if (paceSummary != null && (paceSummary.exceededCount > 0 || paceSummary.approachingCount > 0)) {
                val isOver = paceSummary.exceededCount > 0
                val alertColor = if (isOver) colors.error else colors.warning
                val badgeText = if (isOver) {
                    "${paceSummary.exceededCount} Over Limit"
                } else {
                    "${paceSummary.approachingCount} Near Limit"
                }
                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = alertColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, alertColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = alertColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Daily Safe-to-Spend Pace Banner
        if (paceSummary != null && paceSummary.totalLimitPaisa > 0L) {
            Spacer(Modifier.height(Space.m))
            val statusColor = when (paceSummary.overallStatus) {
                BudgetAlertStatus.EXCEEDED -> colors.error
                BudgetAlertStatus.APPROACHING -> colors.warning
                BudgetAlertStatus.ON_TRACK -> colors.primary
            }
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = statusColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.m, vertical = Space.s),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Daily Safe-to-Spend",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                            Text(
                                text = "${paceSummary.daysRemainingInMonth} days left this month",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                    }

                    val dailyStr = if (privacyMode) "Rs. ••••" else PkrFormatter.format(paceSummary.dailySafeToSpendPaisa)
                    Text(
                        text = "$dailyStr / day",
                        style = AmountStyle.row,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }
        }

        // Proportional Multi-Color Category Spending Stacked Bar
        if (categorySpending.isNotEmpty()) {
            Spacer(Modifier.height(Space.m))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(colors.surfaceSunken)
            ) {
                categorySpending.take(5).forEach { item ->
                    val color = runCatching {
                        Color(android.graphics.Color.parseColor(item.category.colorHex))
                    }.getOrDefault(colors.primary)

                    if (item.percentageOfTotal > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(item.percentageOfTotal)
                                .height(10.dp)
                                .background(color)
                        )
                    }
                }
            }

            Spacer(Modifier.height(Space.s))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categorySpending.take(3).forEach { item ->
                    val catColor = runCatching {
                        Color(android.graphics.Color.parseColor(item.category.colorHex))
                    }.getOrDefault(colors.primary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(catColor)
                            )
                            Text(
                                text = item.category.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.ink
                            )
                            val pct = (item.percentageOfTotal * 100).toInt()
                            Text(
                                text = "($pct%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }

                        Text(
                            text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(item.spentPaisa),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                    }
                }
            }
        }

        // Category Budget Limits & Threshold Alerts
        if (paceSummary != null && paceSummary.alerts.isNotEmpty()) {
            if (categorySpending.isNotEmpty()) {
                Spacer(Modifier.height(Space.m))
                HorizontalDivider(color = colors.outline.copy(alpha = 0.4f))
                Spacer(Modifier.height(Space.s))
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                paceSummary.alerts.take(4).forEach { alert ->
                    val item = alert.budget
                    val fraction = alert.ratio.coerceIn(0f, 1f)
                    val isOver = alert.status == BudgetAlertStatus.EXCEEDED
                    val isWarn = alert.status == BudgetAlertStatus.APPROACHING
                    val barColor = when (alert.status) {
                        BudgetAlertStatus.EXCEEDED -> colors.danger
                        BudgetAlertStatus.APPROACHING -> colors.warning
                        BudgetAlertStatus.ON_TRACK -> colors.primary
                    }
                    val diffPaisa = kotlin.math.abs(alert.remainingPaisa)

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.category.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink
                                )
                                if (isWarn || isOver) {
                                    Surface(
                                        shape = RoundedCornerShape(Radius.pill),
                                        color = barColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "${(alert.ratio * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = barColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOver || isWarn) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = barColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                val diffText = if (privacyMode) "Rs. ••••" else PkrFormatter.format(diffPaisa)
                                Text(
                                    text = if (isOver) "$diffText over" else "$diffText left",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = barColor
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(Radius.pill)),
                            color = barColor,
                            trackColor = colors.surfaceSunken
                        )
                    }
                }
            }
        }
    }
}
