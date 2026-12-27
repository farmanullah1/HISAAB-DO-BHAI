package com.example.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.WalletActivityCalculator
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.AccountWithBalance
import com.example.data.model.AuditLogEntity
import com.example.data.model.TransactionItem
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDetailSheet(
    accounts: List<AccountWithBalance>,
    initialAccountId: Long,
    pinnedWalletIds: Set<Long>,
    transactions: List<TransactionItem>,
    auditLogs: List<AuditLogEntity>,
    privacyMode: Boolean,
    onSelectWallet: (Long) -> Unit,
    onTogglePinWallet: (Long) -> Unit,
    onEditAccount: ((AccountEntity) -> Unit)?,
    onReconcileAccount: (() -> Unit)?,
    onManageReserves: ((Long) -> Unit)? = null,
    walletReservedPaisa: Long = 0L,
    onTransactionClick: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selected = accounts.firstOrNull { it.account.id == initialAccountId } ?: accounts.firstOrNull()
    androidx.compose.runtime.LaunchedEffect(selected) {
        if (selected == null) {
            onDismiss()
        }
    }
    if (selected == null) {
        return
    }

    val summary = remember(selected, pinnedWalletIds, transactions, auditLogs) {
        WalletActivityCalculator.summarizeWallet(
            accountWithBalance = selected,
            isPinned = selected.account.id in pinnedWalletIds,
            transactions = transactions,
            auditLogs = auditLogs
        )
    }

    val dateFormatter = remember { SimpleDateFormat("d MMM yyyy, hh:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.sheetFill,
        scrimColor = colors.ink.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.l)
                .padding(bottom = Space.xxl)
                .testTag("wallet_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            if (accounts.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    accounts.forEach { item ->
                        val isCurrent = item.account.id == selected.account.id
                        Box(
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(if (isCurrent) colors.primaryContainer else glass.subtleFill)
                                .border(
                                    1.dp,
                                    if (isCurrent) colors.primary else glass.borderEdge,
                                    RoundedCornerShape(Radius.pill)
                                )
                                .clickable(role = Role.Tab) { onSelectWallet(item.account.id) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (item.account.id in pinnedWalletIds) "★ ${item.account.name}" else item.account.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) colors.onPrimaryContainer else colors.ink
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selected.account.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = WalletActivityCalculator.accountTypeLabel(selected.account.type),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onTogglePinWallet(selected.account.id) },
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("wallet_detail_pin_button")
                    ) {
                        Icon(
                            imageVector = if (summary.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (summary.isPinned) "Unpin wallet" else "Pin wallet",
                            tint = if (summary.isPinned) colors.primary else colors.inkSecondary
                        )
                    }
                    if (onEditAccount != null) {
                        IconButton(
                            onClick = { onEditAccount(selected.account) },
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .testTag("wallet_detail_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit wallet",
                                tint = colors.ink
                            )
                        }
                    }
                }
            }

            GlassCard(
                variant = GlassVariant.Subtle,
                shape = RoundedCornerShape(Radius.l),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text(
                        text = "CURRENT BALANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(selected.balancePaisa),
                        style = AmountStyle.large,
                        fontWeight = FontWeight.Bold,
                        color = if (selected.balancePaisa >= 0L) colors.ink else colors.expense
                    )
                    Text(
                        text = "Opening balance: " + if (privacyMode) "Rs. •••••" else PkrFormatter.format(selected.account.openingBalancePaisa),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )

                    HorizontalDivider(color = glass.borderEdge)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WalletStatColumn(
                            label = "30d Income",
                            amountPaisa = summary.monthIncomePaisa,
                            tone = colors.income,
                            privacyMode = privacyMode
                        )
                        WalletStatColumn(
                            label = "30d Expense",
                            amountPaisa = summary.monthExpensePaisa,
                            tone = colors.expense,
                            privacyMode = privacyMode
                        )
                        WalletStatColumn(
                            label = "30d Net Flow",
                            amountPaisa = summary.netMonthFlowPaisa,
                            tone = if (summary.netMonthFlowPaisa >= 0L) colors.income else colors.expense,
                            privacyMode = privacyMode,
                            signed = true
                        )
                    }
                    if (summary.monthTransferInPaisa > 0L || summary.monthTransferOutPaisa > 0L) {
                        Text(
                            text = "30d Transfers · In: ${if (privacyMode) "••••" else PkrFormatter.format(summary.monthTransferInPaisa)} · Out: ${if (privacyMode) "••••" else PkrFormatter.format(summary.monthTransferOutPaisa)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            if (onReconcileAccount != null || onManageReserves != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    if (onReconcileAccount != null) {
                        GlassButton(
                            onClick = onReconcileAccount,
                            variant = GlassButtonVariant.Tonal,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_detail_reconcile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Balance,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(Space.xs))
                            Text("Reconcile", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (onManageReserves != null) {
                        GlassButton(
                            onClick = { onManageReserves(selected.account.id) },
                            variant = GlassButtonVariant.Tonal,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_detail_reserves_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Savings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(Space.xs))
                            Text(
                                text = if (walletReservedPaisa > 0L && !privacyMode) {
                                    "Reserves"
                                } else {
                                    "Manage Reserves"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (walletReservedPaisa > 0L) {
                    Text(
                        text = "Reserved in this wallet: " + if (privacyMode) "Rs. ••••" else PkrFormatter.format(walletReservedPaisa),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary
                    )
                }
            }

            if (summary.openingAdjustments.isNotEmpty()) {
                Text(
                    text = "BALANCE & OPENING AUDIT TRAIL",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    summary.openingAdjustments.take(5).forEach { log ->
                        val delta = log.amountPaisa ?: 0L
                        val prefix = if (delta > 0L) "+" else ""
                        val actionLabel = when {
                            log.entityType == "ACCOUNT_RECONCILIATION" -> "Reconciliation adjustment"
                            log.action == "CREATED" -> "Opening balance set"
                            else -> "Opening balance adjusted"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius.m))
                                .background(glass.subtleFill)
                                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink
                                )
                                Text(
                                    text = dateFormatter.format(Date(log.createdAtEpochMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Text(
                                text = if (privacyMode) "Rs. ••••" else "$prefix${PkrFormatter.format(delta)}",
                                style = AmountStyle.small,
                                fontWeight = FontWeight.SemiBold,
                                color = if (delta >= 0L) colors.income else colors.expense
                            )
                        }
                    }
                }
            }

            Text(
                text = "RECENT WALLET ACTIVITY",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )

            if (summary.recentTransactions.isEmpty()) {
                Text(
                    text = "No transactions recorded for this wallet yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    summary.recentTransactions.take(8).forEach { item ->
                        val tx = item.transaction
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.m))
                                .background(glass.subtleFill)
                                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                                .clickable {
                                    onDismiss()
                                    onTransactionClick(tx.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.categoryName ?: tx.type.name.replace('_', ' '),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (tx.note.isNotBlank()) {
                                    Text(
                                        text = tx.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.size(Space.s))
                            Text(
                                text = if (privacyMode) "••••" else PkrFormatter.formatSigned(tx.amountPaisa, tx.type),
                                style = AmountStyle.small,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletStatColumn(
    label: String,
    amountPaisa: Long,
    tone: Color,
    privacyMode: Boolean,
    signed: Boolean = false
) {
    val colors = HisaabTheme.colors
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary
        )
        val formatted = if (privacyMode) {
            "Rs. ••••"
        } else {
            val prefix = if (signed && amountPaisa > 0L) "+" else ""
            prefix + PkrFormatter.format(amountPaisa)
        }
        Text(
            text = formatted,
            style = AmountStyle.row,
            fontWeight = FontWeight.SemiBold,
            color = tone
        )
    }
}
