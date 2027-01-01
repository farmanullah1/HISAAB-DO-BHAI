package com.example.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.screens.PlanRouteKeys
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.core.finance.HeroDateWindow
import com.example.core.finance.HomeDashboardConfigCodec
import com.example.core.finance.HomeHeroMetricsCalculator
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
import com.example.ui.components.EntranceTracker
import com.example.ui.components.GlobalErrorBanner
import com.example.ui.components.LocalHisaabBanner
import com.example.ui.components.staggeredEntrance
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
    categoryBudgets: List<com.example.data.model.CategoryBudgetEntity> = emptyList(),
    onSaveBudgetEnvelope: ((categoryId: Long, monthKey: String, limitPaisa: Long, rolloverEnabled: Boolean, carryoverPaisa: Long) -> Unit)? = null,
    reservedAmounts: List<com.example.data.model.ReservedAmountEntity> = emptyList(),
    onAddReservedAmount: ((title: String, amountPaisa: Long, note: String, accountId: Long?) -> Unit)? = null,
    onToggleReservedActive: ((com.example.data.model.ReservedAmountEntity) -> Unit)? = null,
    onDeleteReservedAmount: ((com.example.data.model.ReservedAmountEntity) -> Unit)? = null,
    lastBackupEpochMs: Long? = null,
    backupReminderSnoozeUntilEpochMs: Long? = null,
    onSnoozeBackupReminder: ((Long) -> Unit)? = null,
    onNavigateToBackup: (() -> Unit)? = null,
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
    pinnedPlanRoutes: Set<String> = emptySet(),
    onOpenPinnedPlan: (String) -> Unit = {},
    pinnedWalletIds: Set<Long> = emptySet(),
    onTogglePinWallet: (Long) -> Unit = {},
    virtualSavingsPaisa: Long = 0L,
    netWorthPaisa: Long? = null,
    accountAuditLogs: List<com.example.data.model.AuditLogEntity> = emptyList(),
    onUpdateAccount: ((com.example.data.model.AccountEntity) -> Unit)? = null,
    onReconcileAccount: ((accountId: Long, diffPaisa: Long, note: String) -> Unit)? = null,
    heroDateWindow: HeroDateWindow = HeroDateWindow.CALENDAR_MONTH,
    onToggleHeroDateWindow: (() -> Unit)? = null,
    homeQuickActionSlots: List<com.example.core.finance.HomeQuickActionKey> = com.example.core.finance.HomeQuickActionKey.DEFAULT_SLOTS,
    onQuickActionSlot: ((com.example.core.finance.HomeQuickActionKey) -> Unit)? = null,
    ledgerBooks: List<com.example.data.model.LedgerBookEntity> = emptyList(),
    allLedgerBooks: List<com.example.data.model.LedgerBookEntity> = ledgerBooks,
    activeLedgerId: Long = 1L,
    budgetCycleStartDay: Int = 1,
    onSelectLedgerBook: ((Long) -> Unit)? = null,
    onCreateLedgerBook: ((name: String, iconKey: String, colorHex: String) -> Unit)? = null,
    onUpdateLedgerBook: ((com.example.data.model.LedgerBookEntity, String, String, String) -> Unit)? = null,
    onArchiveLedgerBook: ((com.example.data.model.LedgerBookEntity, Boolean) -> Unit)? = null,
    onMoveAccountsToLedger: ((Set<Long>, Long, String) -> Unit)? = null,
    paydayRules: List<com.example.data.model.PaydayRuleEntity> = emptyList(),
    snoozedPaydayMonthKeys: Set<String> = emptySet(),
    onExecutePaydayRule: ((com.example.data.model.PaydayRuleEntity) -> Unit)? = null,
    onSnoozePaydayRule: ((Long) -> Unit)? = null,
    onNavigateToPayday: (() -> Unit)? = null,
    safeToSpendBreakdown: com.example.core.finance.SafeToSpendBreakdown? = null,
    onOpenSettings: () -> Unit = {},
    onRebalanceBudgets: ((BudgetProgressItem, BudgetProgressItem, Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val windowClass = rememberWindowClass()
    val entranceTracker = remember { EntranceTracker() }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showBookSwitcher by remember { mutableStateOf(false) }
    var showBookManager by remember { mutableStateOf(false) }
    var inspectingWalletId by remember { mutableStateOf<Long?>(null) }
    var editingWallet by remember { mutableStateOf<com.example.data.model.AccountEntity?>(null) }
    var showReconcileWalletDialog by remember { mutableStateOf(false) }
    var showReservedMoneyDialog by remember { mutableStateOf(false) }
    var reserveInitialAccountId by remember { mutableStateOf<Long?>(null) }
    var showSafeToSpendDialog by remember { mutableStateOf(false) }
    val duePaydayRules = remember(paydayRules, snoozedPaydayMonthKeys, activeLedgerId) {
        com.example.core.finance.PaydayDueEvaluator.dueRules(
            rules = paydayRules,
            snoozedKeys = snoozedPaydayMonthKeys,
            activeLedgerId = activeLedgerId
        )
    }

    val zakatDefaults = com.example.ui.theme.LocalZakatDefaults.current
    val alertPrefs = com.example.ui.theme.LocalAlertCategoryPrefs.current
    val screenConfig = com.example.ui.theme.LocalScreenCustomization.current
    val visibleSections = remember(homeSections, zakatDefaults.showPrayerBanner, screenConfig.homeShowQuickActions) {
        homeSections.filter {
            it.visible &&
                (it.key != HomeSectionKey.NEXT_PRAYER || zakatDefaults.showPrayerBanner) &&
                (it.key != HomeSectionKey.QUICK_ACTIONS || screenConfig.homeShowQuickActions)
        }
    }
    val filteredSmartAlerts = remember(smartAlerts, alertPrefs) {
        smartAlerts.filter { alert ->
            when (alert.target) {
                com.example.core.finance.SmartAlertTarget.INSIGHTS,
                com.example.core.finance.SmartAlertTarget.LEDGER -> alertPrefs.budgetWarnings
                com.example.core.finance.SmartAlertTarget.DUES,
                com.example.core.finance.SmartAlertTarget.KAMETI -> alertPrefs.billReminders
                com.example.core.finance.SmartAlertTarget.DEBT_DETAIL,
                com.example.core.finance.SmartAlertTarget.KARZ -> alertPrefs.karzOverdue
                com.example.core.finance.SmartAlertTarget.GOALS -> alertPrefs.goalPace
                com.example.core.finance.SmartAlertTarget.SETTINGS -> alertPrefs.backupNudge
                else -> true
            }
        }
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
        key3 = heroDateWindow
    ) {
        value = withContext(Dispatchers.Default) {
            HomeHeroMetricsCalculator.computeFlowSummary(
                transactions = transactions,
                window = heroDateWindow,
                accountId = selectedAccount?.account?.id
            )
        }
    }

    val heroTotalBalance = selectedAccount?.balancePaisa ?: totalBalancePaisa
    val heroRemainingBalance = if (reservedAmounts.isNotEmpty()) {
        HomeHeroMetricsCalculator.computeAvailableAfterReservedPaisa(
            currentBalancePaisa = heroTotalBalance,
            reservedAmounts = reservedAmounts,
            accountId = selectedAccount?.account?.id
        )
    } else {
        selectedAccount?.balancePaisa ?: remainingBalancePaisa
    }
    val heroIncomePaisa = scopedSummary.incomePaisa
    val heroSpentPaisa = scopedSummary.expensePaisa
    val scopeName = selectedAccount?.account?.name

    val heroTrendPoints = remember(scopedTransactions, heroTotalBalance, selectedAccount) {
        val zone = java.time.ZoneId.systemDefault()
        val today = java.time.LocalDate.now(zone)
        val dailyNet = LongArray(7)
        val scopedId = selectedAccount?.account?.id
        scopedTransactions.forEach { item ->
            val tx = item.transaction
            if (tx.voidedAtEpochMs != null) return@forEach
            val d = java.time.Instant.ofEpochMilli(tx.dateEpochMs).atZone(zone).toLocalDate()
            val daysAgo = java.time.temporal.ChronoUnit.DAYS.between(d, today).toInt()
            if (daysAgo in 0..6) {
                val idx = 6 - daysAgo
                val delta = when (tx.type) {
                    com.example.data.model.TransactionType.INCOME,
                    com.example.data.model.TransactionType.DEBT_BORROWED,
                    com.example.data.model.TransactionType.DEBT_REPAYMENT_IN -> tx.amountPaisa
                    com.example.data.model.TransactionType.EXPENSE,
                    com.example.data.model.TransactionType.DEBT_LENT,
                    com.example.data.model.TransactionType.DEBT_REPAYMENT_OUT -> -tx.amountPaisa
                    com.example.data.model.TransactionType.TRANSFER -> when {
                        scopedId == null -> 0L
                        tx.toAccountId == scopedId -> tx.amountPaisa
                        tx.fromAccountId == scopedId -> -tx.amountPaisa
                        else -> 0L
                    }
                }
                dailyNet[idx] += delta
            }
        }
        val hasActivity = dailyNet.any { it != 0L }
        if (!hasActivity) {
            emptyList()
        } else {
            val totalDelta = dailyNet.sum()
            var running = heroTotalBalance - totalDelta
            dailyNet.map { d ->
                running += d
                running
            }
        }
    }

    @Composable
    fun RenderSection(key: HomeSectionKey) {
        when (key) {
            HomeSectionKey.QUICK_ACTIONS -> QuickActionsRow(
                onExpense = onNavigateToExpense,
                onIncome = onNavigateToIncome,
                onTransfer = onNavigateToTransfer,
                onKarz = onNavigateToKarz,
                slots = homeQuickActionSlots,
                onSlotAction = onQuickActionSlot ?: { key ->
                    when (key) {
                        com.example.core.finance.HomeQuickActionKey.EXPENSE -> onNavigateToExpense()
                        com.example.core.finance.HomeQuickActionKey.INCOME -> onNavigateToIncome()
                        com.example.core.finance.HomeQuickActionKey.TRANSFER -> onNavigateToTransfer()
                        com.example.core.finance.HomeQuickActionKey.KARZ -> onNavigateToKarz()
                        else -> onNavigateToExpense()
                    }
                }
            )
            HomeSectionKey.QUICK_PRESETS -> QuickPresetsRow(
                templates = templates,
                privacyMode = privacyMode,
                onUseTemplate = onUseTemplate,
                onStarterPresetClick = onStarterPresetClick,
                onAddNew = onNavigateToExpense
            )
            HomeSectionKey.SMART_ALERTS -> SmartAlertsCard(
                alerts = filteredSmartAlerts,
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
                categoryBudgets = categoryBudgets,
                onUpdateBudgetCap = onUpdateCategory?.let { updater ->
                    { category, newLimitPaisa ->
                        updater(category.copy(monthlyLimitPaisa = newLimitPaisa))
                    }
                },
                onSaveBudgetEnvelope = onSaveBudgetEnvelope,
                onRebalanceBudgets = onRebalanceBudgets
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
                privacyMode = privacyMode,
                pinnedWalletIds = pinnedWalletIds,
                onInspectWallet = { inspectingWalletId = it },
                onStaleFxClick = onUpdateAccount?.let { _ -> { acc -> editingWallet = acc } }
            )
            HomeSectionKey.MONTH_SUMMARY -> MonthSummaryCard(
                summary = scopedSummary,
                privacyMode = privacyMode,
                scopeLabel = scopeName,
                windowLabel = heroDateWindow.shortLabel,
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
        val activeBookName = remember(ledgerBooks, activeLedgerId) {
            ledgerBooks.firstOrNull { it.id == activeLedgerId }?.name
        }
        HomeTopBar(
            gregorianDate = gregorianDate,
            hijriDate = hijriDate,
            privacyMode = privacyMode,
            onTogglePrivacy = onTogglePrivacy,
            onOpenPrayer = onNavigateToPrayer,
            onOpenSearch = onNavigateToSearch,
            onOpenCustomize = { showCustomizeSheet = true },
            onOpenSettings = onOpenSettings,
            activeBookName = if (onSelectLedgerBook != null) (activeBookName ?: "Personal") else null,
            onOpenBooks = if (onSelectLedgerBook != null) ({ showBookSwitcher = true }) else null,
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
                    contentPadding = PaddingValues(top = Space.s, bottom = Space.xxl),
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
                            onOpenNetWorth = onNavigateToNetWorth,
                            virtualSavingsPaisa = if (selectedAccount == null) virtualSavingsPaisa else 0L,
                            netWorthPaisa = if (selectedAccount == null) netWorthPaisa else null,
                            heroDateWindow = heroDateWindow,
                            onToggleHeroDateWindow = onToggleHeroDateWindow,
                            onManageReserves = onAddReservedAmount?.let {
                                {
                                    reserveInitialAccountId = selectedAccount?.account?.id
                                    showReservedMoneyDialog = true
                                }
                            },
                            trendPoints = heroTrendPoints
                        )
                    }

                    if (screenConfig.homeShowSafeToSpend && safeToSpendBreakdown != null && selectedAccount == null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SafeToSpendPill(
                                breakdown = safeToSpendBreakdown,
                                privacyMode = privacyMode,
                                onClick = { showSafeToSpendDialog = true }
                            )
                        }
                    }

                    if (duePaydayRules.isNotEmpty() && onExecutePaydayRule != null && onSnoozePaydayRule != null) {
                        val firstDue = duePaydayRules.first()
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            PaydayDueBanner(
                                rule = firstDue,
                                extraDueCount = duePaydayRules.size - 1,
                                privacyMode = privacyMode,
                                onExecute = { onExecutePaydayRule(firstDue) },
                                onEdit = { onNavigateToPayday?.invoke() },
                                onDismiss = { onSnoozePaydayRule(firstDue.id) }
                            )
                        }
                    }

                    if (onNavigateToBackup != null && onSnoozeBackupReminder != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            com.example.ui.components.BackupReminderCard(
                                lastBackupEpochMs = lastBackupEpochMs,
                                snoozeUntilEpochMs = backupReminderSnoozeUntilEpochMs,
                                onBackupNow = onNavigateToBackup,
                                onSnoozeNextMonth = onSnoozeBackupReminder
                            )
                        }
                    }

                    if (pinnedPlanRoutes.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HomePinnedPlansStrip(
                                pinnedPlanRoutes = pinnedPlanRoutes,
                                onOpenPinnedPlan = onOpenPinnedPlan
                            )
                        }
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
                    contentPadding = PaddingValues(top = Space.s, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(Space.l)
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
                            onOpenNetWorth = onNavigateToNetWorth,
                            virtualSavingsPaisa = if (selectedAccount == null) virtualSavingsPaisa else 0L,
                            netWorthPaisa = if (selectedAccount == null) netWorthPaisa else null,
                            heroDateWindow = heroDateWindow,
                            onToggleHeroDateWindow = onToggleHeroDateWindow,
                            onManageReserves = onAddReservedAmount?.let {
                                {
                                    reserveInitialAccountId = selectedAccount?.account?.id
                                    showReservedMoneyDialog = true
                                }
                            },
                            trendPoints = heroTrendPoints,
                            modifier = Modifier.staggeredEntrance(0, entranceTracker)
                        )
                    }

                    if (screenConfig.homeShowSafeToSpend && safeToSpendBreakdown != null && selectedAccount == null) {
                        item(key = "home_safe_to_spend") {
                            SafeToSpendPill(
                                breakdown = safeToSpendBreakdown,
                                privacyMode = privacyMode,
                                onClick = { showSafeToSpendDialog = true }
                            )
                        }
                    }

                    if (duePaydayRules.isNotEmpty() && onExecutePaydayRule != null && onSnoozePaydayRule != null) {
                        val firstDue = duePaydayRules.first()
                        item(key = "home_payday_due_banner") {
                            PaydayDueBanner(
                                rule = firstDue,
                                extraDueCount = duePaydayRules.size - 1,
                                privacyMode = privacyMode,
                                onExecute = { onExecutePaydayRule(firstDue) },
                                onEdit = { onNavigateToPayday?.invoke() },
                                onDismiss = { onSnoozePaydayRule(firstDue.id) }
                            )
                        }
                    }

                    if (onNavigateToBackup != null && onSnoozeBackupReminder != null) {
                        item(key = "home_backup_reminder") {
                            com.example.ui.components.BackupReminderCard(
                                lastBackupEpochMs = lastBackupEpochMs,
                                snoozeUntilEpochMs = backupReminderSnoozeUntilEpochMs,
                                onBackupNow = onNavigateToBackup,
                                onSnoozeNextMonth = onSnoozeBackupReminder
                            )
                        }
                    }

                    if (pinnedPlanRoutes.isNotEmpty()) {
                        item(key = "home_pinned_plans") {
                            HomePinnedPlansStrip(
                                pinnedPlanRoutes = pinnedPlanRoutes,
                                onOpenPinnedPlan = onOpenPinnedPlan
                            )
                        }
                    }

                    itemsIndexed(visibleSections, key = { _, cfg -> cfg.key.name }) { idx, cfg ->
                        Box(modifier = Modifier.staggeredEntrance(idx + 1, entranceTracker)) {
                            RenderSection(cfg.key)
                        }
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

    if (showBookSwitcher && onSelectLedgerBook != null && onCreateLedgerBook != null) {
        com.example.ui.components.BookSwitcherDialog(
            books = ledgerBooks,
            activeLedgerId = activeLedgerId,
            onSelectBook = {
                onSelectLedgerBook(it)
                showBookSwitcher = false
            },
            onCreateBook = onCreateLedgerBook,
            onManageBooks = if (onUpdateLedgerBook != null && onArchiveLedgerBook != null) {
                { showBookManager = true }
            } else null,
            onDismiss = { showBookSwitcher = false }
        )
    }

    if (showBookManager && onSelectLedgerBook != null && onCreateLedgerBook != null && onUpdateLedgerBook != null && onArchiveLedgerBook != null) {
        com.example.ui.components.LedgerBookManagerSheet(
            allBooks = allLedgerBooks,
            activeLedgerId = activeLedgerId,
            transactions = transactions.map { it.transaction },
            budgetCycleStartDay = budgetCycleStartDay,
            privacyMode = privacyMode,
            onSelectBook = onSelectLedgerBook,
            onCreateBook = onCreateLedgerBook,
            onUpdateBook = onUpdateLedgerBook,
            onArchiveBook = onArchiveLedgerBook,
            onDismiss = { showBookManager = false },
            accounts = accounts.map { it.account },
            onMoveAccountsToLedger = onMoveAccountsToLedger
        )
    }

    inspectingWalletId?.let { walletId ->
        val walletReserved = remember(reservedAmounts, walletId) {
            reservedAmounts.filter { it.isActive && it.accountId == walletId }.sumOf { it.amountPaisa }
        }
        WalletDetailSheet(
            accounts = accounts,
            initialAccountId = walletId,
            pinnedWalletIds = pinnedWalletIds,
            transactions = transactions,
            auditLogs = accountAuditLogs,
            privacyMode = privacyMode,
            onSelectWallet = { inspectingWalletId = it },
            onTogglePinWallet = onTogglePinWallet,
            onEditAccount = onUpdateAccount?.let { _ -> { acc -> editingWallet = acc } },
            onReconcileAccount = onReconcileAccount?.let { _ -> { showReconcileWalletDialog = true } },
            onManageReserves = onAddReservedAmount?.let {
                { accId ->
                    reserveInitialAccountId = accId
                    showReservedMoneyDialog = true
                }
            },
            walletReservedPaisa = walletReserved,
            onTransactionClick = onTransactionClick,
            onDismiss = { inspectingWalletId = null }
        )
    }

    editingWallet?.let { acc ->
        com.example.ui.components.AddAccountDialog(
            initialAccount = acc,
            onDismiss = { editingWallet = null },
            onSave = { name, type, opening, colorHex, allowOverdraft ->
                onUpdateAccount?.invoke(
                    acc.copy(
                        name = name,
                        type = type,
                        openingBalancePaisa = opening,
                        colorHex = colorHex,
                        allowOverdraft = allowOverdraft
                    )
                )
                editingWallet = null
            },
            onSaveWithCurrency = { name, type, opening, colorHex, allowOverdraft, currencyCode, fxRateMicros ->
                onUpdateAccount?.invoke(
                    acc.copy(
                        name = name,
                        type = type,
                        openingBalancePaisa = opening,
                        colorHex = colorHex,
                        allowOverdraft = allowOverdraft,
                        currencyCode = currencyCode,
                        fxRateMicros = fxRateMicros
                    )
                )
                editingWallet = null
            }
        )
    }

    if (showReconcileWalletDialog) {
        com.example.ui.components.ReconciliationDialog(
            accounts = accounts,
            onDismiss = { showReconcileWalletDialog = false },
            onRecordAdjustment = onReconcileAccount
        )
    }

    if (showReservedMoneyDialog && onAddReservedAmount != null) {
        com.example.ui.components.ReservedMoneyDialog(
            reservedAmounts = reservedAmounts,
            accounts = accounts.map { it.account },
            initialAccountId = reserveInitialAccountId,
            onAddReserve = { title, amountPaisa, note ->
                onAddReservedAmount(title, amountPaisa, note, reserveInitialAccountId ?: selectedAccount?.account?.id)
            },
            onAddReserveScoped = { title, amountPaisa, note, accountId ->
                onAddReservedAmount(title, amountPaisa, note, accountId)
            },
            onToggleActive = { item -> onToggleReservedActive?.invoke(item) },
            onDelete = { item -> onDeleteReservedAmount?.invoke(item) },
            onDismiss = {
                showReservedMoneyDialog = false
                reserveInitialAccountId = null
            }
        )
    }

    if (showSafeToSpendDialog && safeToSpendBreakdown != null) {
        SafeToSpendBreakdownDialog(
            breakdown = safeToSpendBreakdown,
            privacyMode = privacyMode,
            onDismiss = { showSafeToSpendDialog = false },
            onOpenSettings = onOpenSettings
        )
    }
}

@Composable
private fun HomePinnedPlansStrip(
    pinnedPlanRoutes: Set<String>,
    onOpenPinnedPlan: (String) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val ordered = remember(pinnedPlanRoutes) { pinnedPlanRoutes.toList().sorted() }
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_pinned_plans_strip"),
        horizontalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        items(ordered, key = { it }) { key ->
            Surface(
                shape = RoundedCornerShape(Radius.pill),
                color = glass.subtleFill,
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.pill))
                    .clickable(role = Role.Button) { onOpenPinnedPlan(key) }
                    .testTag("home_pinned_shortcut_$key")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = PlanRouteKeys.labelFor(key),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                }
            }
        }
    }
}
