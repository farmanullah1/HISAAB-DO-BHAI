package com.example.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.finance.HomeDashboardConfigCodec
import com.example.core.finance.HomeSectionItemConfig
import com.example.core.finance.HomeSectionKey
import com.example.core.finance.SmartAlertItem
import com.example.data.model.AccountWithBalance
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryEntity
import com.example.data.model.CategorySpendingItem
import com.example.data.model.MonthlySummary
import com.example.data.model.NeedEntity
import com.example.data.model.PendingRecurringItem
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import com.example.data.repository.HisaabRepository
import com.example.ui.components.GlobalErrorBanner
import com.example.ui.components.LocalHisaabBanner
import com.example.ui.prayer.NextEventUi
import com.example.ui.prayer.NextPrayerCard
import com.example.ui.theme.Space
import com.example.ui.theme.WindowClass
import com.example.ui.theme.rememberWindowClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun RedesignedHomeScreen(
    totalBalancePaisa: Long,
    remainingBalancePaisa: Long,
    incomeMonthPaisa: Long,
    spentMonthPaisa: Long,
    accounts: List<AccountWithBalance>,
    selectedAccountId: Long?,
    onAccountSelected: (Long?) -> Unit,
    monthlySummary: MonthlySummary,
    transactions: List<TransactionItem>,
    pendingRecurring: List<PendingRecurringItem>,
    activeNeeds: List<NeedEntity>,
    budgets: List<BudgetProgressItem>,
    categorySpending: List<CategorySpendingItem> = emptyList(),
    savingsGoals: List<HisaabRepository.SavingsGoalProgress> = emptyList(),
    templates: List<TxnTemplateEntity> = emptyList(),
    onUseTemplate: (TxnTemplateEntity) -> Unit = {},
    onStarterPresetClick: (label: String, type: TransactionType, amountPaisa: Long?) -> Unit = { _, _, _ -> },
    smartAlerts: List<SmartAlertItem> = emptyList(),
    onAlertClick: (SmartAlertItem) -> Unit = {},
    onDismissAlert: (String) -> Unit = {},
    dismissedAlertCount: Int = 0,
    onResetDismissedAlerts: () -> Unit = {},
    onUpdateCategory: ((CategoryEntity) -> Unit)? = null,
    homeSections: List<HomeSectionItemConfig> = HomeDashboardConfigCodec.defaultConfig,
    onUpdateHomeSections: (List<HomeSectionItemConfig>) -> Unit = {},
    onResetHomeSections: () -> Unit = {},
    privacyMode: Boolean,
    onTogglePrivacy: () -> Unit,
    nextPrayerUi: NextEventUi?,
    gregorianDate: String,
    hijriDate: String,
    onNavigateToPrayer: () -> Unit,
    onNavigateToExpense: () -> Unit,
    onNavigateToIncome: () -> Unit,
    onNavigateToTransfer: () -> Unit,
    onNavigateToKarz: () -> Unit,
    onNavigateToGoals: () -> Unit = {},
    onNavigateToNetWorth: () -> Unit = {},
    onNavigateToInsights: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onConfirmRecurring: (Long) -> Unit,
    onOpenCalendar: () -> Unit,
    onViewAllNeeds: () -> Unit,
    onViewAllTransactions: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val windowClass = rememberWindowClass()
    var showCustomizeSheet by remember { mutableStateOf(false) }

    val visibleSections = remember(homeSections) {
        homeSections.filter { it.visible }
    }

    val selectedAccount = remember(accounts, selectedAccountId) {
        selectedAccountId?.let { id -> accounts.firstOrNull { it.account.id == id } }
    }

    val scopedTransactions = remember(transactions, selectedAccount) {
        if (selectedAccount == null) {
            transactions
        } else {
            val accId = selectedAccount.account.id
            transactions.filter {
                it.transaction.fromAccountId == accId || it.transaction.toAccountId == accId
            }
        }
    }

    val scopedSummary by produceState(
        initialValue = monthlySummary,
        key1 = selectedAccount,
        key2 = transactions,
        key3 = monthlySummary
    ) {
        value = if (selectedAccount == null) {
            monthlySummary
        } else {
            withContext(Dispatchers.Default) {
                val accId = selectedAccount.account.id
                val thirtyDaysAgoEpochMs = LocalDate.now()
                    .minusDays(30)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
                var income = 0L
                var expense = 0L
                for (item in transactions) {
                    val tx = item.transaction
                    if (tx.voidedAtEpochMs != null || tx.dateEpochMs < thirtyDaysAgoEpochMs) continue
                    when {
                        tx.type == TransactionType.INCOME && tx.toAccountId == accId -> income += tx.amountPaisa
                        tx.type == TransactionType.EXPENSE && tx.fromAccountId == accId -> expense += tx.amountPaisa
                    }
                }
                MonthlySummary(incomePaisa = income, expensePaisa = expense)
            }
        }
    }

    val heroTotalBalance = selectedAccount?.balancePaisa ?: totalBalancePaisa
    val heroRemainingBalance = selectedAccount?.balancePaisa ?: remainingBalancePaisa
    val heroIncomePaisa = if (selectedAccount != null) scopedSummary.incomePaisa else incomeMonthPaisa
    val heroSpentPaisa = if (selectedAccount != null) scopedSummary.expensePaisa else spentMonthPaisa
    val scopeName = selectedAccount?.account?.name

    @Composable
    fun RenderSection(key: HomeSectionKey) {
        when (key) {
            HomeSectionKey.QUICK_ACTIONS -> QuickActionsRow(
                onExpense = onNavigateToExpense,
                onIncome = onNavigateToIncome,
                onTransfer = onNavigateToTransfer,
                onKarz = onNavigateToKarz
            )
            HomeSectionKey.QUICK_PRESETS -> QuickPresetsRow(
                templates = templates,
                privacyMode = privacyMode,
                onUseTemplate = onUseTemplate,
                onStarterPresetClick = onStarterPresetClick,
                onAddNew = onNavigateToExpense
            )
            HomeSectionKey.SMART_ALERTS -> SmartAlertsCard(
                alerts = smartAlerts,
                onAlertClick = onAlertClick,
                onDismissAlert = onDismissAlert
            )
            HomeSectionKey.NEXT_PRAYER -> NextPrayerCard(
                ui = nextPrayerUi,
                onSetup = onNavigateToPrayer,
                onOpen = onNavigateToPrayer,
                onAddMosqueTime = { onNavigateToPrayer() }
            )
            HomeSectionKey.BUDGET_PACE -> BudgetsCard(
                budgets = budgets,
                categorySpending = categorySpending,
                privacyMode = privacyMode,
                onUpdateBudgetCap = onUpdateCategory?.let { updater ->
                    { category, newLimitPaisa ->
                        updater(category.copy(monthlyLimitPaisa = newLimitPaisa))
                    }
                }
            )
            HomeSectionKey.SAVINGS_GOALS -> SavingsGoalsPreviewCard(
                goals = savingsGoals,
                privacyMode = privacyMode,
                onManageGoals = onNavigateToGoals
            )
            HomeSectionKey.UPCOMING_DUES -> UpcomingCard(
                pendingRecurring = pendingRecurring,
                onConfirmRecurring = onConfirmRecurring,
                onOpenCalendar = onOpenCalendar,
                privacyMode = privacyMode
            )
            HomeSectionKey.ACCOUNTS -> AccountsRow(
                accounts = accounts,
                selectedAccountId = selectedAccountId,
                onAccountSelected = onAccountSelected,
                privacyMode = privacyMode
            )
            HomeSectionKey.MONTH_SUMMARY -> MonthSummaryCard(
                summary = scopedSummary,
                privacyMode = privacyMode,
                scopeLabel = scopeName,
                onOpenInsights = onNavigateToInsights
            )
            HomeSectionKey.NEEDS_PREVIEW -> NeedsPreviewCard(
                needs = activeNeeds,
                onViewAll = onViewAllNeeds,
                privacyMode = privacyMode
            )
            HomeSectionKey.RECENT_TRANSACTIONS -> RecentTransactionsCard(
                transactions = scopedTransactions,
                onViewAll = onViewAllTransactions,
                onTransactionClick = onTransactionClick,
                privacyMode = privacyMode,
                onAddTransaction = onNavigateToExpense
            )
        }
    }

    val bannerHost = LocalHisaabBanner.current
    val isExpanded = windowClass == WindowClass.Expanded

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HomeTopBar(
            gregorianDate = gregorianDate,
            hijriDate = hijriDate,
            privacyMode = privacyMode,
            onTogglePrivacy = onTogglePrivacy,
            onOpenPrayer = onNavigateToPrayer,
            onOpenSearch = onNavigateToSearch,
            onOpenCustomize = { showCustomizeSheet = true },
            modifier = (if (isExpanded) Modifier.fillMaxWidth() else Modifier.widthIn(max = 600.dp))
                .padding(horizontal = if (isExpanded) Space.xl else Space.l)
        )

        if (bannerHost != null) {
            Box(
                modifier = if (isExpanded) Modifier.fillMaxWidth() else Modifier.widthIn(max = 600.dp)
            ) {
                GlobalErrorBanner(
                    banner = bannerHost.banner,
                    onRetry = bannerHost.onRetry,
                    onDismiss = bannerHost.onDismiss,
                    inline = true
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (isExpanded) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(360.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Space.xl),
                    contentPadding = PaddingValues(top = Space.s, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(Space.l),
                    verticalArrangement = Arrangement.spacedBy(Space.l)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        BalanceHeroCard(
                            totalBalancePaisa = heroTotalBalance,
                            remainingBalancePaisa = heroRemainingBalance,
                            incomeMonthPaisa = heroIncomePaisa,
                            spentMonthPaisa = heroSpentPaisa,
                            privacyMode = privacyMode,
                            scopeTitle = scopeName,
                            onClearScope = { onAccountSelected(null) },
                            onOpenNetWorth = onNavigateToNetWorth
                        )
                    }

                    val midpoint = (visibleSections.size + 1) / 2
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
                            visibleSections.take(midpoint).forEach { cfg ->
                                RenderSection(cfg.key)
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
                            visibleSections.drop(midpoint).forEach { cfg ->
                                RenderSection(cfg.key)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = Space.l),
                    contentPadding = PaddingValues(top = Space.xs, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(Space.m)
                ) {
                    item(key = "home_hero_card") {
                        BalanceHeroCard(
                            totalBalancePaisa = heroTotalBalance,
                            remainingBalancePaisa = heroRemainingBalance,
                            incomeMonthPaisa = heroIncomePaisa,
                            spentMonthPaisa = heroSpentPaisa,
                            privacyMode = privacyMode,
                            scopeTitle = scopeName,
                            onClearScope = { onAccountSelected(null) },
                            onOpenNetWorth = onNavigateToNetWorth
                        )
                    }

                    items(visibleSections, key = { it.key.name }) { cfg ->
                        RenderSection(cfg.key)
                    }
                }
            }
        }
    }

    if (showCustomizeSheet) {
        HomeCustomizeSheet(
            sections = homeSections,
            dismissedAlertCount = dismissedAlertCount,
            onResetDismissedAlerts = onResetDismissedAlerts,
            onUpdateSections = onUpdateHomeSections,
            onResetDefault = onResetHomeSections,
            onDismiss = { showCustomizeSheet = false }
        )
    }
}
