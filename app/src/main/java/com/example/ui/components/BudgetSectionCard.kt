package com.example.ui.components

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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BudgetProgressItem
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme

@Composable
fun BudgetSectionCard(
    budgets: List<BudgetProgressItem>,
    modifier: Modifier = Modifier
) {
    if (budgets.isEmpty()) return
    val colors = HisaabTheme.colors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, colors.outline, RoundedCornerShape(18.dp)),
        color = colors.surfaceRaised,
        contentColor = colors.ink,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = "MONTHLY BUDGET PROGRESS",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
                letterSpacing = 0.8.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                budgets.forEach { item ->
                    val isExceeded = item.isOverBudget
                    val isWarning = item.isWarningThreshold

                    val cardBackground = when {
                        isExceeded -> colors.error.copy(alpha = 0.12f)
                        isWarning -> colors.warning.copy(alpha = 0.12f)
                        else -> colors.surface
                    }

                    val progressColor = when {
                        isExceeded -> colors.error
                        isWarning -> colors.warning
                        else -> colors.income
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardBackground)
                            .border(
                                width = 1.dp,
                                color = if (isExceeded) colors.error.copy(alpha = 0.45f) else colors.outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = CategoryIconHelper.getIcon(item.category.iconKey),
                                        contentDescription = null,
                                        tint = progressColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.category.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.ink
                                    )
                                }

                                if (isExceeded) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Over budget",
                                            tint = colors.error,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Exceeded",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.error
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "${(item.percentageUsed * 100).toInt()}% used",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LinearProgressIndicator(
                                progress = { (item.percentageUsed).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(9999.dp)),
                                color = progressColor,
                                trackColor = colors.outline.copy(alpha = 0.4f),
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Spent: ${Money.formatPkr(item.spentPaisa)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                                Text(
                                    text = "Limit: ${Money.formatPkr(item.limitPaisa)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

