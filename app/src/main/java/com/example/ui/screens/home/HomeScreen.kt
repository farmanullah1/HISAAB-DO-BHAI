package com.example.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.data.model.CategorySpendingItem
import com.example.data.model.MonthlySummary
import com.example.data.model.NeedEntity
import com.example.data.model.PendingRecurringItem
import com.example.data.model.TransactionItem
import com.example.data.repository.HisaabRepository
import com.example.ui.prayer.NextEventUi
import com.example.ui.prayer.NextPrayerCard
import com.example.ui.theme.Space
import com.example.ui.theme.WindowClass
import com.example.ui.theme.rememberWindowClass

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
    smartAlerts: List<SmartAlertItem> = emptyList(),
    onAlertClick: (SmartAlertItem) -> Unit = {},
    onDismissAlert: (String) -> Unit = {},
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

    @Composable
    fun RenderSection(key: HomeSectionKey) {
        when (key) {
            HomeSectionKey.QUICK_ACTIONS -> QuickActionsRow(
                onExpense = onNavigateToExpense,
                onIncome = onNavigateToIncome,
                onTransfer = onNavigateToTransfer,
                onKarz = onNavigateToKarz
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
                privacyMode = privacyMode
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
                summary = monthlySummary,
                privacyMode = privacyMode,
                onOpenInsights = onNavigateToInsights
            )
            HomeSectionKey.NEEDS_PREVIEW -> NeedsPreviewCard(
                needs = activeNeeds,
                onViewAll = onViewAllNeeds,
                privacyMode = privacyMode
            )
            HomeSectionKey.RECENT_TRANSACTIONS -> RecentTransactionsCard(
                transactions = transactions,
                onViewAll = onViewAllTransactions,
                onTransactionClick = onTransactionClick,
                privacyMode = privacyMode
            )
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (windowClass == WindowClass.Expanded) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(360.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Space.xl),
                contentPadding = PaddingValues(top = Space.s, bottom = Space.xxl),
                horizontalArrangement = Arrangement.spacedBy(Space.l),
                verticalArrangement = Arrangement.spacedBy(Space.l)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    HomeTopBar(
                        gregorianDate = gregorianDate,
                        hijriDate = hijriDate,
                        privacyMode = privacyMode,
                        onTogglePrivacy = onTogglePrivacy,
                        onOpenPrayer = onNavigateToPrayer,
                        onOpenSearch = onNavigateToSearch,
                        onOpenCustomize = { showCustomizeSheet = true }
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    BalanceHeroCard(
                        totalBalancePaisa = totalBalancePaisa,
                        remainingBalancePaisa = remainingBalancePaisa,
                        incomeMonthPaisa = incomeMonthPaisa,
                        spentMonthPaisa = spentMonthPaisa,
                        privacyMode = privacyMode,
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
                contentPadding = PaddingValues(top = Space.xs, bottom = Space.xxxl),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                item(key = "home_top_bar") {
                    HomeTopBar(
                        gregorianDate = gregorianDate,
                        hijriDate = hijriDate,
                        privacyMode = privacyMode,
                        onTogglePrivacy = onTogglePrivacy,
                        onOpenPrayer = onNavigateToPrayer,
                        onOpenSearch = onNavigateToSearch,
                        onOpenCustomize = { showCustomizeSheet = true }
                    )
                }

                item(key = "home_hero_card") {
                    BalanceHeroCard(
                        totalBalancePaisa = totalBalancePaisa,
                        remainingBalancePaisa = remainingBalancePaisa,
                        incomeMonthPaisa = incomeMonthPaisa,
                        spentMonthPaisa = spentMonthPaisa,
                        privacyMode = privacyMode,
                        onOpenNetWorth = onNavigateToNetWorth
                    )
                }

                items(visibleSections, key = { it.key.name }) { cfg ->
                    RenderSection(cfg.key)
                }
            }
        }
    }

    if (showCustomizeSheet) {
        HomeCustomizeSheet(
            sections = homeSections,
            onUpdateSections = onUpdateHomeSections,
            onResetDefault = onResetHomeSections,
            onDismiss = { showCustomizeSheet = false }
        )
    }
}
