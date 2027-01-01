package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.finance.TransactionTagCodec
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.core.money.PkrFormatter
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalLedgerRowPrefs
import com.example.ui.theme.Sizes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ROW_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.US)
private val ROW_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionRow(
    item: TransactionItem,
    privacyMode: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToDebtDetail: ((Long) -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val ledgerRowPrefs = LocalLedgerRowPrefs.current
    val tx = item.transaction
    val formattedDate = remember(tx.dateEpochMs, ledgerRowPrefs.showRelativeDates) {
        val zoned = Instant.ofEpochMilli(tx.dateEpochMs).atZone(ZoneId.systemDefault())
        if (ledgerRowPrefs.showRelativeDates) {
            val today = LocalDate.now()
            val txDate = zoned.toLocalDate()
            when (txDate) {
                today -> "Today, ${zoned.format(ROW_TIME_FMT)}"
                today.minusDays(1) -> "Yesterday, ${zoned.format(ROW_TIME_FMT)}"
                else -> zoned.format(ROW_DATE_FMT)
            }
        } else {
            zoned.format(ROW_DATE_FMT)
        }
    }
    val parsedNote = remember(tx.note) { TransactionTagCodec.parse(tx.note) }

    var showDetailDialog by remember { mutableStateOf(false) }
    var showReceiptDialog by remember { mutableStateOf(false) }

    val (tintBg, amountColor, title) = when (tx.type) {
        TransactionType.INCOME -> Triple(
            colors.income.copy(alpha = 0.14f),
            colors.income,
            item.categoryName ?: "Income"
        )
        TransactionType.EXPENSE -> Triple(
            colors.expense.copy(alpha = 0.14f),
            colors.expense,
            item.categoryName ?: "Expense"
        )
        TransactionType.TRANSFER -> Triple(
            colors.primaryContainer,
            colors.ink,
            "Transfer"
        )
        TransactionType.DEBT_LENT -> Triple(
            colors.expense.copy(alpha = 0.14f),
            colors.expense,
            "Money Lent"
        )
        TransactionType.DEBT_BORROWED -> Triple(
            colors.income.copy(alpha = 0.14f),
            colors.income,
            "Money Borrowed"
        )
        TransactionType.DEBT_REPAYMENT_IN -> Triple(
            colors.income.copy(alpha = 0.14f),
            colors.income,
            "Loan Repaid to Me"
        )
        TransactionType.DEBT_REPAYMENT_OUT -> Triple(
            colors.expense.copy(alpha = 0.14f),
            colors.expense,
            "Loan Repaid by Me"
        )
    }

    val subtitle = when (tx.type) {
        TransactionType.EXPENSE,
        TransactionType.DEBT_LENT,
        TransactionType.DEBT_REPAYMENT_OUT -> "From ${item.fromAccountName ?: "Account"}"

        TransactionType.INCOME,
        TransactionType.DEBT_BORROWED,
        TransactionType.DEBT_REPAYMENT_IN -> "To ${item.toAccountName ?: "Account"}"

        TransactionType.TRANSFER -> "${item.fromAccountName ?: "Account"} to ${item.toAccountName ?: "Account"}"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                onClick = { showDetailDialog = true }
            )
            .testTag("transaction_row_${tx.id}"),
        color = colors.surfaceRaised,
        contentColor = colors.ink,
        shape = RoundedCornerShape(16.dp)
    ) {
        val rowDensityDp = com.example.ui.theme.LocalScreenCustomization.current.ledgerRowDensity.verticalPaddingDp.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = rowDensityDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (ledgerRowPrefs.showCategoryIcons) {
                // Icon container
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tintBg),
                    contentAlignment = Alignment.Center
                ) {
                    when (tx.type) {
                        TransactionType.TRANSFER -> Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Transfer",
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        TransactionType.DEBT_LENT,
                        TransactionType.DEBT_BORROWED,
                        TransactionType.DEBT_REPAYMENT_IN,
                        TransactionType.DEBT_REPAYMENT_OUT -> Icon(
                            imageVector = Icons.Default.Handshake,
                            contentDescription = "Karz",
                            tint = amountColor,
                            modifier = Modifier.size(22.dp)
                        )
                        else -> {
                            val customRes = CategoryIconHelper.getCustomDrawableRes(item.categoryIconKey)
                            if (customRes != null) {
                                Icon(
                                    painter = painterResource(id = customRes),
                                    contentDescription = title,
                                    tint = amountColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = CategoryIconHelper.getIcon(item.categoryIconKey),
                                    contentDescription = title,
                                    tint = amountColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))
            }

            // Details
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tx.receiptPath != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.outline, RoundedCornerShape(6.dp))
                                .clickable { showReceiptDialog = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Receipt,
                                    contentDescription = "View receipt",
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Receipt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }
                }

                if (ledgerRowPrefs.showWalletBadge) {
                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (parsedNote.cleanNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = parsedNote.cleanNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (parsedNote.tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        parsedNote.tags.take(3).forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9999.dp))
                                    .background(colors.primaryContainer.copy(alpha = 0.7f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = colors.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = colors.inkSecondary.copy(alpha = 0.75f)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Amount and delete button
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (privacyMode) "Rs ••••••" else PkrFormatter.formatSigned(tx.amountPaisa, tx.type),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(Sizes.minTouch)
                        .testTag("delete_transaction_${tx.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete transaction",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showReceiptDialog && tx.receiptPath != null) {
        ReceiptViewerDialog(
            filePath = tx.receiptPath,
            onDismiss = { showReceiptDialog = false }
        )
    }

    if (showDetailDialog) {
        TransactionDetailDialog(
            item = item,
            privacyMode = privacyMode,
            onDelete = onDelete,
            onNavigateToDebtDetail = onNavigateToDebtDetail,
            onTagClick = onTagClick,
            onDismiss = { showDetailDialog = false }
        )
    }
}

