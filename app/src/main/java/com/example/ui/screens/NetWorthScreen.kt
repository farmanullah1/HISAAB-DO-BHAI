package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.NetWorthSnapshot
import com.example.core.money.PkrFormatter
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassProgress
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTopBar
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlin.math.max

@Composable
fun NetWorthScreen(
    snapshot: NetWorthSnapshot,
    privacyMode: Boolean,
    onNavigateBack: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenDebts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            GlassTopBar(
                title = "Net Worth",
                subtitle = "Assets minus payables without double counting",
                onBack = onNavigateBack,
                backTestTag = "net_worth_back_button"
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = Sizes.maxFormWidth)
                    .padding(horizontal = Space.l)
                    .testTag("net_worth_list"),
                contentPadding = PaddingValues(top = Space.m, bottom = Space.xxl),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                item {
                    GlassCard(
                        variant = GlassVariant.Hero,
                        shape = RoundedCornerShape(Radius.xl),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "TOTAL NET WORTH",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(snapshot.netWorthPaisa),
                            style = AmountStyle.hero,
                            color = if (snapshot.netWorthPaisa >= 0) colors.ink else colors.expense
                        )
                        Spacer(Modifier.height(Space.m))

                        val totalMagnitude = max(1L, snapshot.totalAssetsPaisa + snapshot.totalLiabilitiesPaisa)
                        val assetShare = (snapshot.totalAssetsPaisa.toFloat() / totalMagnitude).coerceIn(0f, 1f)

                        GlassProgress(
                            progress = assetShare,
                            indicatorColor = colors.income,
                            trackColor = if (snapshot.totalLiabilitiesPaisa > 0L) colors.expense else colors.surfaceSunken,
                            height = 8.dp
                        )
                        Spacer(Modifier.height(Space.m))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.m)
                        ) {
                            SummaryStatChip(
                                label = "Total Assets",
                                value = if (privacyMode) "Rs. ••••" else PkrFormatter.format(snapshot.totalAssetsPaisa),
                                tone = colors.income,
                                icon = Icons.Default.ArrowDownward,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatChip(
                                label = "Total Liabilities",
                                value = if (privacyMode) "Rs. ••••" else PkrFormatter.format(snapshot.totalLiabilitiesPaisa),
                                tone = colors.expense,
                                icon = Icons.Default.ArrowUpward,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    GlassCard(
                        variant = GlassVariant.Card,
                        shape = RoundedCornerShape(Radius.xl),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Asset & Liability Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(Space.m))
                        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                            BreakdownLineRow(
                                label = "Cash & Bank Wallets",
                                subtitle = "${snapshot.accountShares.size} active accounts",
                                amountPaisa = snapshot.liquidAssetsPaisa,
                                privacyMode = privacyMode,
                                tone = colors.income,
                                icon = Icons.Default.AccountBalanceWallet,
                                actionLabel = null,
                                onAction = null
                            )
                            if (snapshot.deductedSavingsGoalsPaisa > 0L) {
                                BreakdownLineRow(
                                    label = "Wallet-Deducted Jars",
                                    subtitle = "Transferred out of wallets into dedicated jars",
                                    amountPaisa = snapshot.deductedSavingsGoalsPaisa,
                                    privacyMode = privacyMode,
                                    tone = colors.primary,
                                    icon = Icons.Default.Savings,
                                    actionLabel = "Jars",
                                    onAction = onOpenGoals
                                )
                            }
                            if (snapshot.virtualSavingsGoalsPaisa > 0L || snapshot.deductedSavingsGoalsPaisa == 0L) {
                                BreakdownLineRow(
                                    label = "Virtual Jars (Inside Wallets)",
                                    subtitle = "Earmarked inside wallet balances — not added twice",
                                    amountPaisa = snapshot.virtualSavingsGoalsPaisa,
                                    privacyMode = privacyMode,
                                    tone = colors.inkSecondary,
                                    icon = Icons.Default.Savings,
                                    actionLabel = "Jars",
                                    onAction = onOpenGoals
                                )
                            }
                            BreakdownLineRow(
                                label = "Money Lent (Receivables)",
                                subtitle = "Active amounts owed to you",
                                amountPaisa = snapshot.receivablesPaisa,
                                privacyMode = privacyMode,
                                tone = colors.debt,
                                icon = Icons.Default.Handshake,
                                actionLabel = "Debts",
                                onAction = onOpenDebts
                            )
                            BreakdownLineRow(
                                label = "Money Borrowed (Payables)",
                                subtitle = "Active debts you owe",
                                amountPaisa = -snapshot.payablesPaisa,
                                privacyMode = privacyMode,
                                tone = colors.expense,
                                icon = Icons.Default.Handshake,
                                actionLabel = "Review",
                                onAction = onOpenDebts
                            )
                        }
                    }
                }

                if (snapshot.accountShares.isNotEmpty()) {
                    item {
                        Text(
                            text = "WALLET ALLOCATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(top = Space.xs)
                        )
                    }
                    items(snapshot.accountShares, key = { it.accountId }) { acc ->
                        GlassSurface(
                            variant = GlassVariant.Subtle,
                            shape = RoundedCornerShape(Radius.m),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Space.l, vertical = Space.m),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val dotColor = runCatching {
                                        Color(android.graphics.Color.parseColor(acc.colorHex))
                                    }.getOrDefault(colors.primary)
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (privacyMode) "Rs. ••••" else PkrFormatter.format(acc.balancePaisa),
                                    style = AmountStyle.small,
                                    color = if (acc.balancePaisa >= 0) colors.ink else colors.expense
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatChip(
    label: String,
    value: String,
    tone: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    GlassSurface(
        variant = GlassVariant.Subtle,
        shape = RoundedCornerShape(Radius.m),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(Space.m)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(14.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = AmountStyle.row,
                color = tone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BreakdownLineRow(
    label: String,
    subtitle: String,
    amountPaisa: Long,
    privacyMode: Boolean,
    tone: Color,
    icon: ImageVector,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    val colors = HisaabTheme.colors
    GlassSurface(
        variant = GlassVariant.Subtle,
        shape = RoundedCornerShape(Radius.m),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.m, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tone.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(Space.m))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (privacyMode) "Rs. ••••" else PkrFormatter.format(amountPaisa),
                    style = AmountStyle.small,
                    color = tone
                )
                if (actionLabel != null && onAction != null) {
                    TextButton(
                        onClick = onAction,
                        contentPadding = PaddingValues(horizontal = Space.s, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Text(actionLabel, style = MaterialTheme.typography.labelSmall, color = colors.primary)
                    }
                }
            }
        }
    }
}
