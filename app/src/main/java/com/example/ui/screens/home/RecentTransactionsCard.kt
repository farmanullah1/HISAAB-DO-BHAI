package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.core.finance.TransactionTagCodec
import com.example.core.money.PkrFormatter
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import androidx.compose.runtime.remember
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun RecentTransactionsCard(
    transactions: List<TransactionItem>,
    onViewAll: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    privacyMode: Boolean,
    onAddTransaction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    val recent = transactions.take(5)

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.home_recent_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
            }

            TextButton(
                onClick = onViewAll,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text(
                    text = stringResource(R.string.home_view_all),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary
                )
            }
        }

        Spacer(Modifier.height(Space.s))

        if (recent.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Space.s),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "No transactions recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (onAddTransaction != null) {
                    TextButton(
                        onClick = onAddTransaction,
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Text(
                            text = "Log first entry",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                recent.forEachIndexed { index, item ->
                    val tx = item.transaction
                    val isIncome = tx.type == TransactionType.INCOME
                    val isExpense = tx.type == TransactionType.EXPENSE
                    val isTransfer = tx.type == TransactionType.TRANSFER

                    val amountColor = when {
                        isIncome -> colors.income
                        isExpense -> colors.expense
                        else -> colors.transfer
                    }

                    val prefix = when {
                        isIncome -> "+"
                        isExpense -> "−"
                        else -> ""
                    }

                    val icon = when {
                        isIncome -> Icons.Default.ArrowDownward
                        isExpense -> Icons.Default.ArrowUpward
                        else -> Icons.Default.SwapHoriz
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .clickable { onTransactionClick(tx.id) }
                            .padding(vertical = Space.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.s)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(amountColor.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = amountColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Column {
                                val parsed = remember(tx.note) { TransactionTagCodec.parse(tx.note) }
                                val title = item.categoryName
                                    ?: parsed.cleanNote.ifBlank { tx.type.name.replace('_', ' ') }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                val accountLabel = item.fromAccountName ?: item.toAccountName ?: "Account"
                                val dateStr = remember(tx.dateEpochMs, dateFormatter) {
                                    runCatching {
                                        Instant.ofEpochMilli(tx.dateEpochMs)
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDate()
                                            .format(dateFormatter)
                                    }.getOrDefault("--")
                                }
                                val tagSuffix = parsed.tags.firstOrNull()?.let { " · #$it" }.orEmpty()

                                Text(
                                    text = "$accountLabel · $dateStr$tagSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = if (privacyMode) "₨ •••••" else "$prefix${PkrFormatter.format(tx.amountPaisa)}",
                            style = AmountStyle.row,
                            color = amountColor
                        )
                    }

                    if (index < recent.lastIndex) {
                        HorizontalDivider(color = glass.borderEdge.copy(alpha = 0.45f))
                    }
                }
            }
        }
    }
}
