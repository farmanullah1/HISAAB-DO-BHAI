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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sell
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.core.graphics.toColorInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.finance.SpendingInsightsCalculator
import com.example.core.finance.SpendingPeriod
import com.example.data.model.AccountEntity
import com.example.core.money.PkrFormatter
import com.example.data.model.TransactionItem
import com.example.ui.charts.BarGroup
import com.example.ui.charts.ChartSlice
import com.example.ui.charts.ClayBarChart
import com.example.ui.charts.ClayDonutChart
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.EmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassProgress
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.util.showDatePickerSafely
import java.util.Locale
import kotlin.math.abs

@Composable
fun SpendingInsightsScreen(
    transactions: List<TransactionItem>,
    privacyMode: Boolean,
    onNavigateBack: () -> Unit,
    onOpenLedger: () -> Unit,
    accounts: List<AccountEntity> = emptyList(),
    ledgerBooks: List<com.example.data.model.LedgerBookEntity> = emptyList(),
    activeLedgerId: Long = 1L,
    onFilterLedgerByCategory: (String) -> Unit = {},
    onFilterLedgerByTag: (String) -> Unit = {},
    splits: List<com.example.data.model.TransactionSplitEntity> = emptyList(),
    categories: List<com.example.data.model.CategoryEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    var selectedPeriod by remember { mutableStateOf(SpendingPeriod.THIS_MONTH) }
    var selectedLedgerId by remember(ledgerBooks, activeLedgerId) {
        mutableStateOf<Long?>(if (ledgerBooks.size >= 2) activeLedgerId else null)
    }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    val today = remember { java.time.LocalDate.now() }
    var customStartDate by remember { mutableStateOf(today.minusDays(29)) }
    var customEndDate by remember { mutableStateOf(today) }
    val budgetCycleStartDay = com.example.ui.theme.LocalBudgetCycleStartDay.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val customFmt = remember { java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy") }

    val scopedTransactions = remember(transactions, selectedLedgerId) {
        if (selectedLedgerId == null) transactions
        else transactions.filter { it.transaction.ledgerId == selectedLedgerId }
    }
    val scopedAccounts = remember(accounts, selectedLedgerId) {
        if (selectedLedgerId == null) accounts
        else accounts.filter { it.ledgerId == selectedLedgerId }
    }
    val bookOptions = remember(ledgerBooks) {
        listOf(
            FilterPillOption<Long?>(
                value = null,
                label = "All Books",
                testTag = "insights_book_all"
            )
        ) + ledgerBooks.map { book ->
            FilterPillOption<Long?>(
                value = book.id,
                label = book.name,
                testTag = "insights_book_${book.id}"
            )
        }
    }

    val splitsByTxId = remember(splits) { splits.groupBy { it.transactionId } }
    val categoryNamesById = remember(categories) { categories.associate { it.id to it.name } }

    val snapshot by produceState(
        initialValue = SpendingInsightsCalculator.calculate(
            emptyList(),
            selectedPeriod,
            accountId = selectedAccountId,
            customStartDate = customStartDate,
            customEndDate = customEndDate,
            cycleStartDayOfMonth = budgetCycleStartDay
        ),
        key1 = scopedTransactions,
        key2 = selectedPeriod,
        key3 = listOf(selectedAccountId, customStartDate, customEndDate, budgetCycleStartDay, splitsByTxId, categoryNamesById)
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            SpendingInsightsCalculator.calculate(
                transactions = scopedTransactions,
                period = selectedPeriod,
                accountId = selectedAccountId,
                customStartDate = customStartDate,
                customEndDate = customEndDate,
                cycleStartDayOfMonth = budgetCycleStartDay,
                splitsByTxId = splitsByTxId,
                categoryNamesById = categoryNamesById
            )
        }
    }

    val trendSummary by produceState(
        initialValue = com.example.core.finance.MonthlyComparisonSummary(emptyList(), emptyList(), 0),
        key1 = scopedTransactions,
        key2 = splitsByTxId,
        key3 = categoryNamesById
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            com.example.core.finance.MonthlyTrendComparator.compute(
                transactions = scopedTransactions.map { it.transaction },
                categoryNamesById = categoryNamesById,
                splitsByTxId = splitsByTxId,
                monthsCount = 6
            )
        }
    }

    val periodOptions = remember {
        SpendingPeriod.entries.map { period ->
            FilterPillOption(
                value = period,
                label = period.label,
                testTag = "insights_period_${period.name.lowercase()}"
            )
        }
    }

    val walletOptions = remember(scopedAccounts) {
        listOf(
            FilterPillOption<Long?>(
                value = null,
                label = "All Wallets",
                testTag = "insights_wallet_all"
            )
        ) + scopedAccounts.map { acc ->
            FilterPillOption<Long?>(
                value = acc.id,
                label = acc.name,
                testTag = "insights_wallet_${acc.id}"
            )
        }
    }
    val selectedWalletName = remember(scopedAccounts, selectedAccountId) {
        scopedAccounts.firstOrNull { it.id == selectedAccountId }?.name
    }

    val fallbackPalette = remember(colors) {
        listOf(
            colors.primary,
            colors.expense,
            colors.accent,
            colors.transfer,
            colors.committee,
            colors.income,
            colors.warning
        )
    }

    fun formatMoney(paisa: Long): String =
        if (privacyMode) "Rs. •••••" else PkrFormatter.formatPaisa(paisa)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = "Spending Insights",
                subtitle = "Trends, burn rate & tag breakdown",
                onBack = onNavigateBack,
                backTestTag = "insights_back_button"
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HisaabFilterRow(
                options = periodOptions,
                selectedValue = selectedPeriod,
                onSelect = { selectedPeriod = it },
                modifier = Modifier
                    .widthIn(max = Sizes.maxFormWidth)
                    .padding(vertical = Space.xs)
            )

            if (selectedPeriod == SpendingPeriod.CUSTOM) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = Sizes.maxFormWidth)
                        .padding(horizontal = Space.l, vertical = Space.xs),
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    GlassButton(
                        onClick = {
                            context.showDatePickerSafely(
                                year = customStartDate.year,
                                monthZeroIndexed = customStartDate.monthValue - 1,
                                dayOfMonth = customStartDate.dayOfMonth,
                                onDateSet = { y, m, d ->
                                    val picked = java.time.LocalDate.of(y, m + 1, d)
                                    customStartDate = if (picked.isAfter(customEndDate)) customEndDate else picked
                                }
                            )
                        },
                        variant = GlassButtonVariant.Tonal,
                        testTag = "insights_custom_start_button",
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("From: ${customStartDate.format(customFmt)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    GlassButton(
                        onClick = {
                            context.showDatePickerSafely(
                                year = customEndDate.year,
                                monthZeroIndexed = customEndDate.monthValue - 1,
                                dayOfMonth = customEndDate.dayOfMonth,
                                onDateSet = { y, m, d ->
                                    val picked = java.time.LocalDate.of(y, m + 1, d)
                                    customEndDate = if (picked.isBefore(customStartDate)) customStartDate else picked
                                }
                            )
                        },
                        variant = GlassButtonVariant.Tonal,
                        testTag = "insights_custom_end_button",
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("To: ${customEndDate.format(customFmt)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (ledgerBooks.size >= 2) {
                HisaabFilterRow(
                    options = bookOptions,
                    selectedValue = selectedLedgerId,
                    onSelect = { nextBookId ->
                        selectedLedgerId = nextBookId
                        selectedAccountId = null
                    },
                    modifier = Modifier
                        .widthIn(max = Sizes.maxFormWidth)
                        .padding(bottom = Space.xs)
                )
            }

            if (scopedAccounts.size > 1) {
                HisaabFilterRow(
                    options = walletOptions,
                    selectedValue = selectedAccountId,
                    onSelect = { selectedAccountId = it },
                    modifier = Modifier
                        .widthIn(max = Sizes.maxFormWidth)
                        .padding(bottom = Space.xs)
                )
            }

            if (snapshot.transactionCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = Sizes.maxFormWidth),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        icon = Icons.Default.Insights,
                        title = if (selectedWalletName != null) {
                            "No $selectedWalletName activity in ${selectedPeriod.label}"
                        } else {
                            "No activity in ${selectedPeriod.label}"
                        },
                        body = if (selectedWalletName != null) {
                            "No income or expense entries recorded for $selectedWalletName during this timeframe."
                        } else {
                            "Log income or expenses in your ledger to unlock category trends, burn rate projections, and tag summaries."
                        },
                        actionLabel = if (selectedWalletName != null) "Show All Wallets" else "Open Ledger",
                        illustrationRes = R.drawable.img_empty_liquid_gold_1798366510551,
                        actionTestTag = "insights_empty_action_button",
                        onAction = {
                            if (selectedWalletName != null) {
                                selectedAccountId = null
                            } else {
                                onOpenLedger()
                            }
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = Sizes.maxFormWidth)
                        .testTag("insights_list"),
                    contentPadding = PaddingValues(
                        start = Space.l,
                        end = Space.l,
                        top = Space.s,
                        bottom = Space.xxl
                    ),
                    verticalArrangement = Arrangement.spacedBy(Space.m)
                ) {
                    // 1. Cashflow Hero Card
                    item(key = "hero_cashflow") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.s),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Net Cashflow",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.inkSecondary
                                    )
                                    Spacer(Modifier.height(Space.xs))
                                    AnimatedAmountText(
                                        paisa = snapshot.netPaisa,
                                        hidden = privacyMode,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (snapshot.netPaisa >= 0L) colors.income else colors.expense,
                                        format = { PkrFormatter.formatPaisa(it) }
                                    )
                                }

                                snapshot.expenseDeltaPercent?.let { delta ->
                                    val isUp = delta > 0.5f
                                    val isDown = delta < -0.5f
                                    val badgeColor = when {
                                        isUp -> colors.expense
                                        isDown -> colors.income
                                        else -> colors.inkSecondary
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(Radius.pill),
                                        color = badgeColor.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = Space.m, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isUp) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                                contentDescription = null,
                                                tint = badgeColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = String.format(
                                                    Locale.US,
                                                    "%s%.0f%% vs prior",
                                                    if (delta >= 0f) "+" else "-",
                                                    abs(delta)
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = badgeColor
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(Space.m))
                            HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                            Spacer(Modifier.height(Space.m))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.m)
                            ) {
                                InsightMetricColumn(
                                    label = "Income",
                                    value = formatMoney(snapshot.incomePaisa),
                                    valueColor = colors.income,
                                    modifier = Modifier.weight(1f)
                                )
                                InsightMetricColumn(
                                    label = "Expenses",
                                    value = formatMoney(snapshot.expensePaisa),
                                    valueColor = colors.expense,
                                    modifier = Modifier.weight(1f)
                                )
                                InsightMetricColumn(
                                    label = "Savings Rate",
                                    value = String.format(Locale.US, "%.0f%%", snapshot.savingsRatePercent),
                                    valueColor = if (snapshot.savingsRatePercent >= 0f) colors.primary else colors.expense,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 2. Daily Burn & Pace Card
                    item(key = "burn_pace") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Spending Pace & Forecast",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                            Spacer(Modifier.height(Space.m))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.m)
                            ) {
                                InsightMetricColumn(
                                    label = "Daily Average",
                                    value = formatMoney(snapshot.dailyBurnRatePaisa),
                                    valueColor = colors.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                InsightMetricColumn(
                                    label = if (selectedPeriod == SpendingPeriod.THIS_MONTH) "Projected Total" else "Period Total",
                                    value = formatMoney(snapshot.projectedMonthEndExpensePaisa),
                                    valueColor = colors.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                InsightMetricColumn(
                                    label = "Days Elapsed",
                                    value = "${snapshot.daysElapsed}/${snapshot.daysInPeriod}",
                                    valueColor = colors.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            snapshot.topCategory?.let { top ->
                                Spacer(Modifier.height(Space.m))
                                Surface(
                                    shape = RoundedCornerShape(Radius.m),
                                    color = colors.surfaceSunken,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Space.m, vertical = Space.s),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Top category: ${top.categoryName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(Space.s))
                                        Text(
                                            text = "${formatMoney(top.spentPaisa)} (${String.format(Locale.US, "%.0f%%", top.sharePercent)})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.primary
                                        )
                                    }
                                }
                            }

                            if (snapshot.busiestDayOfWeek != null || snapshot.largestExpense != null) {
                                Spacer(Modifier.height(Space.s))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                                ) {
                                    snapshot.busiestDayOfWeek?.let { busy ->
                                        Surface(
                                            shape = RoundedCornerShape(Radius.m),
                                            color = colors.surfaceSunken,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s)) {
                                                Text(
                                                    text = "Busiest Day",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.inkSecondary
                                                )
                                                Text(
                                                    text = busy.dayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.ink
                                                )
                                                Text(
                                                    text = formatMoney(busy.spentPaisa),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    snapshot.largestExpense?.let { big ->
                                        Surface(
                                            shape = RoundedCornerShape(Radius.m),
                                            color = colors.surfaceSunken,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s)) {
                                                Text(
                                                    text = "Largest Expense",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.inkSecondary
                                                )
                                                Text(
                                                    text = big.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = formatMoney(big.amountPaisa),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.expense,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Category Breakdown Card
                    if (snapshot.categoryShares.isNotEmpty()) {
                        item(key = "category_breakdown") {
                            val slices = remember(snapshot.categoryShares, fallbackPalette) {
                                snapshot.categoryShares.mapIndexed { idx, share ->
                                    val parsedColor = share.colorHex
                                        ?.let { hex -> runCatching { Color(hex.toColorInt()) }.getOrNull() }
                                        ?: fallbackPalette[idx % fallbackPalette.size]
                                    ChartSlice(
                                        label = share.categoryName,
                                        valuePaisa = share.spentPaisa,
                                        color = parsedColor
                                    )
                                }
                            }

                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Category Breakdown",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                                Spacer(Modifier.height(Space.m))

                                if (privacyMode) {
                                    PrivacyChartNotice()
                                } else {
                                    ClayDonutChart(
                                        slices = slices,
                                        totalExpensePaisa = snapshot.expensePaisa
                                    )
                                }

                                Spacer(Modifier.height(Space.m))
                                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                                Spacer(Modifier.height(Space.s))

                                snapshot.categoryShares.forEachIndexed { idx, share ->
                                    val dotColor = slices.getOrNull(idx)?.color ?: colors.primary
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = Sizes.minTouch)
                                            .clip(RoundedCornerShape(Radius.s))
                                            .clickable { onFilterLedgerByCategory(share.categoryName) }
                                            .padding(vertical = Space.xs, horizontal = Space.xs)
                                            .testTag("insights_category_row_${share.categoryName}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                                Spacer(Modifier.width(Space.s))
                                                Text(
                                                    text = share.categoryName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(Modifier.width(Space.s))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "${String.format(Locale.US, "%.0f%%", share.sharePercent)} · ${formatMoney(share.spentPaisa)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.ink
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = "Filter ledger by ${share.categoryName}",
                                                    tint = colors.inkSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        GlassProgress(
                                            progress = (share.sharePercent / 100f).coerceIn(0f, 1f),
                                            indicatorColor = dotColor,
                                            height = 6.dp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3b. Account Breakdown Card
                    if (selectedAccountId == null && snapshot.accountShares.isNotEmpty()) {
                        item(key = "account_breakdown") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Spend by Wallet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink
                                    )
                                }
                                Spacer(Modifier.height(Space.m))

                                snapshot.accountShares.forEachIndexed { idx, accShare ->
                                    val barColor = fallbackPalette[idx % fallbackPalette.size]
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = Space.xs)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = accShare.accountName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(Space.s))
                                            Text(
                                                text = "${String.format(Locale.US, "%.0f%%", accShare.sharePercent)} · ${formatMoney(accShare.spentPaisa)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.ink
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        GlassProgress(
                                            progress = (accShare.sharePercent / 100f).coerceIn(0f, 1f),
                                            indicatorColor = barColor,
                                            height = 6.dp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (trendSummary.points.any { it.incomePaisa > 0L || it.expensePaisa > 0L }) {
                        item(key = "mom_trends_movers") {
                            com.example.ui.insights.MonthlyTrendsAndMoversCard(
                                summary = trendSummary,
                                privacyMode = privacyMode,
                                onCategoryClick = onFilterLedgerByCategory
                            )
                        }
                    }

                    // 4. Cashflow Trend Card
                    if (snapshot.weeklyBuckets.isNotEmpty()) {
                        item(key = "cashflow_trend") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = when (selectedPeriod) {
                                        SpendingPeriod.THREE_MONTHS -> "3-Month Cashflow"
                                        SpendingPeriod.SIX_MONTHS -> "6-Month Cashflow"
                                        SpendingPeriod.THIS_YEAR -> "Year-to-Date Cashflow"
                                        else -> "Weekly Cashflow"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                                Spacer(Modifier.height(Space.m))

                                if (privacyMode) {
                                    PrivacyChartNotice()
                                    Spacer(Modifier.height(Space.s))
                                    snapshot.weeklyBuckets.forEach { bucket ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(Space.s),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = bucket.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "In ${formatMoney(bucket.incomePaisa)} · Ex ${formatMoney(bucket.expensePaisa)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.inkSecondary
                                            )
                                        }
                                    }
                                } else {
                                    ClayBarChart(
                                        barGroups = snapshot.weeklyBuckets.map {
                                            BarGroup(
                                                label = it.label,
                                                incomePaisa = it.incomePaisa,
                                                expensePaisa = it.expensePaisa
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 5. Top Tags Card
                    if (snapshot.topTags.isNotEmpty()) {
                        item(key = "top_tags") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sell,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Top Tags",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink
                                    )
                                }
                                Spacer(Modifier.height(Space.m))

                                snapshot.topTags.forEachIndexed { index, tagItem ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = colors.outline.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(vertical = Space.xs)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = Sizes.minTouch)
                                            .clip(RoundedCornerShape(Radius.s))
                                            .clickable { onFilterLedgerByTag(tagItem.tag) }
                                            .padding(horizontal = Space.xs, vertical = Space.xs)
                                            .testTag("insights_tag_row_${tagItem.tag}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "#${tagItem.tag}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${tagItem.count} ${if (tagItem.count == 1) "entry" else "entries"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.inkSecondary
                                            )
                                        }
                                        Spacer(Modifier.width(Space.s))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = formatMoney(tagItem.spentPaisa),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.expense
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Filter ledger by #${tagItem.tag}",
                                                tint = colors.inkSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "open_ledger_cta") {
                        GlassButton(
                            onClick = onOpenLedger,
                            variant = GlassButtonVariant.Tonal,
                            testTag = "insights_open_ledger_button",
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Review Full Ledger (${snapshot.transactionCount} entries)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightMetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PrivacyChartNotice() {
    val colors = HisaabTheme.colors
    Surface(
        shape = RoundedCornerShape(Radius.m),
        color = colors.surfaceSunken,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = colors.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Amounts hidden while Privacy Mode is active.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
        }
    }
}
