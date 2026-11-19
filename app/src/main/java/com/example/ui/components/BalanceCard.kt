package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.AccountWithBalance
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@Composable
fun BalanceCard(
    totalBalancePaisa: Long,
    remainingBalancePaisa: Long,
    reservedPaisa: Long,
    accounts: List<AccountWithBalance>,
    selectedAccountId: Long?,
    onAccountSelected: (Long?) -> Unit,
    onEditAccount: (AccountEntity) -> Unit,
    onManageReserves: () -> Unit,
    privacyMode: Boolean,
    onTogglePrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    var expanded by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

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
                .padding(20.dp)
        ) {
            // Header Row: Label, Info, Privacy Button & Expand toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "TOTAL BALANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        letterSpacing = 0.8.sp
                    )
                    IconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.size(Sizes.minTouch)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Balance explanation",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onTogglePrivacy,
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("toggle_privacy_button")
                    ) {
                        Icon(
                            imageVector = if (privacyMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (privacyMode) "Reveal balances" else "Hide balances",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(9999.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(9999.dp))
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${accounts.size} Accounts",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Toggle accounts list",
                        modifier = Modifier.size(16.dp),
                        tint = colors.inkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Display Total Balance
            val totalDisplay = if (privacyMode) "Rs ••••••" else PkrFormatter.format(totalBalancePaisa)
            Text(
                text = totalDisplay,
                style = MaterialTheme.typography.displayLarge,
                color = colors.ink,
                maxLines = 1,
                modifier = Modifier.testTag("total_balance_text")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Remaining Balance Banner (Total - Reserved)
            val remainingDisplay = if (privacyMode) "Rs ••••••" else PkrFormatter.format(remainingBalancePaisa)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "REMAINING BALANCE (AVAILABLE)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = remainingDisplay,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                    }

                    if (reservedPaisa > 0L) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(9999.dp))
                                .background(colors.primaryContainer)
                                .clickable { onManageReserves() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (privacyMode) "Reserved" else "${PkrFormatter.format(reservedPaisa)} Reserved",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryContainer
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(9999.dp))
                                .background(colors.surfaceRaised)
                                .border(1.dp, colors.outline, RoundedCornerShape(9999.dp))
                                .clickable { onManageReserves() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+ Reserve Funds",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Account Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isAllSelected = selectedAccountId == null
                Box(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(9999.dp))
                        .background(if (isAllSelected) colors.primaryContainer else colors.surface)
                        .border(
                            width = 1.dp,
                            color = if (isAllSelected) colors.primary else colors.outline,
                            shape = RoundedCornerShape(9999.dp)
                        )
                        .clickable { onAccountSelected(null) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("filter_all_accounts"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isAllSelected) colors.onPrimaryContainer else colors.inkSecondary
                    )
                }

                accounts.forEach { accWithBal ->
                    val isSelected = selectedAccountId == accWithBal.account.id
                    val accountColor = runCatching {
                        Color(android.graphics.Color.parseColor(accWithBal.account.colorHex))
                    }.getOrDefault(colors.primary)

                    Row(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(9999.dp))
                            .background(if (isSelected) colors.primaryContainer else colors.surface)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.primary else colors.outline,
                                shape = RoundedCornerShape(9999.dp)
                            )
                            .clickable { onAccountSelected(if (isSelected) null else accWithBal.account.id) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("filter_account_${accWithBal.account.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accountColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (privacyMode) accWithBal.account.name else "${accWithBal.account.name} · ${PkrFormatter.format(accWithBal.balancePaisa)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.onPrimaryContainer else colors.ink
                        )
                    }
                }
            }

            // Expandable breakdown with tap-to-edit opening balance
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    accounts.forEach { item ->
                        val color = runCatching {
                            Color(android.graphics.Color.parseColor(item.account.colorHex))
                        }.getOrDefault(colors.primary)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onEditAccount(item.account) }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.account.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "${item.account.type.name} · Tap to edit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }

                            Text(
                                text = if (privacyMode) "••••••" else Money.formatPkr(item.balancePaisa),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = colors.surfaceRaised,
            titleContentColor = colors.ink,
            textContentColor = colors.inkSecondary,
            title = {
                Text(
                    text = "Balance Information",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Total Balance is the sum of all current money across your active accounts derived directly from your transactions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = "Remaining Balance is your Total Balance minus funds you have explicitly reserved for upcoming obligations.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = "Cash Wallet represents physical cash and mobile wallet funds tracked together.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Understood")
                }
            },
            shape = RoundedCornerShape(18.dp)
        )
    }
}

