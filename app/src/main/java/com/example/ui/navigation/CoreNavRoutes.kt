package com.example.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.ui.components.EmptyState
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.WindowClass
import com.example.ui.theme.rememberWindowClass
import com.example.BuildConfig
import com.example.core.finance.SmartAlertTarget
import com.example.core.finance.TransactionTagCodec
import com.example.core.prayer.HijriFormatter
import com.example.data.model.DebtDirection
import com.example.data.model.TransactionType
import com.example.ui.prayer.PrayerSettingsScreen
import com.example.ui.prayer.PrayerScreen
import com.example.ui.prayer.PrayerViewModel
import com.example.ui.screens.AddKarzScreen
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.BillSplitterScreen
import com.example.ui.screens.DebtDetailScreen
import com.example.ui.screens.DesignSystemCatalogueScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.DuesCalendarScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.KametiScreen
import com.example.ui.screens.KarzScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.NeedsScreen
import com.example.ui.screens.NetWorthScreen
import com.example.ui.screens.PlanRouteKeys
import com.example.ui.screens.PlansHubScreen
import com.example.ui.screens.QuickCalculatorScreen
import com.example.ui.screens.SavingsGoalsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpendingInsightsScreen
import com.example.ui.screens.TransactionDetailScreen
import com.example.ui.screens.WidgetsSettingsScreen
import com.example.ui.screens.ZakatScreen
import com.example.ui.screens.home.RedesignedHomeScreen
import com.example.ui.viewmodel.HisaabViewModel
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale


internal fun NavGraphBuilder.homeAndOverviewRoutes(
    navController: NavHostController,
    viewModel: HisaabViewModel,
    prayerViewModel: PrayerViewModel,
    homeSelectedAccountId: Long?,
    onHomeAccountSelected: (Long?) -> Unit
) {
    composable(NavScreen.Home.route) {
        val totalBalancePaisa by viewModel.totalBalancePaisa.collectAsStateWithLifecycle()
        val remainingBalancePaisa by viewModel.remainingBalancePaisa.collectAsStateWithLifecycle()
        val accountsWithBalances by viewModel.accountsWithBalances.collectAsStateWithLifecycle()
        val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
        val pendingRecurring by viewModel.pendingRecurringItems.collectAsStateWithLifecycle()
        val activeNeeds by viewModel.activeNeeds.collectAsStateWithLifecycle()
        val budgetProgressList by viewModel.budgetProgressList.collectAsStateWithLifecycle()
        val categorySpendingList by viewModel.categorySpendingList.collectAsStateWithLifecycle()
        val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
        val topTemplates by viewModel.topTemplates.collectAsStateWithLifecycle()
        val smartAlerts by viewModel.smartAlerts.collectAsStateWithLifecycle()
        val dismissedAlertCount by viewModel.dismissedAlertCount.collectAsStateWithLifecycle()
        val homeLayoutConfig by viewModel.homeLayoutConfig.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        val pinnedPlanRoutes by viewModel.pinnedPlanRoutes.collectAsStateWithLifecycle()
        val pinnedWalletIds by viewModel.pinnedWalletIds.collectAsStateWithLifecycle()
        val netWorthSnapshot by viewModel.netWorthSnapshot.collectAsStateWithLifecycle()
        val accountAuditLogs by viewModel.accountAuditLogs.collectAsStateWithLifecycle()
        val heroDateWindow by viewModel.heroDateWindow.collectAsStateWithLifecycle()
        val categoryBudgets by viewModel.categoryBudgets.collectAsStateWithLifecycle()
        val reservedAmounts by viewModel.reservedAmounts.collectAsStateWithLifecycle()
        val lastBackupEpochMs by viewModel.lastBackupEpochMs.collectAsStateWithLifecycle()
        val backupReminderSnoozeUntil by viewModel.backupReminderSnoozeUntilEpochMs.collectAsStateWithLifecycle()
        val homeQuickActions by viewModel.homeQuickActions.collectAsStateWithLifecycle()
        val activeLedgerBooks by viewModel.activeLedgerBooks.collectAsStateWithLifecycle()
        val allLedgerBooks by viewModel.allLedgerBooks.collectAsStateWithLifecycle()
        val activeLedgerId by viewModel.activeLedgerId.collectAsStateWithLifecycle()
        val budgetCycleStartDay by viewModel.budgetCycleStartDay.collectAsStateWithLifecycle()
        val paydayRules by viewModel.paydayRules.collectAsStateWithLifecycle()
        val snoozedPaydayMonthKeys by viewModel.snoozedPaydayMonthKeys.collectAsStateWithLifecycle()
        val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
        val recurringRules by viewModel.recurringRules.collectAsStateWithLifecycle()
        val safeToSpendEnabled by viewModel.safeToSpendEnabled.collectAsStateWithLifecycle()
        val safeToSpendIncludeBills by viewModel.safeToSpendIncludeBills.collectAsStateWithLifecycle()
        val safeToSpendBufferPercent by viewModel.safeToSpendBufferPercent.collectAsStateWithLifecycle()
        val activeReservedTotalPaisa by viewModel.activeReservedTotalPaisa.collectAsStateWithLifecycle()
        val prayerState by prayerViewModel.state.collectAsStateWithLifecycle()
        val nextPrayerUi = (prayerState as? UiState.Content)?.data?.nextEventUi
        val currentMonthKey = remember { com.example.core.finance.BudgetEnvelopeCalculator.monthKey() }
        val safeToSpendBreakdown = remember(
            safeToSpendEnabled,
            totalBalancePaisa,
            activeReservedTotalPaisa,
            recurringRules,
            budgetCycleStartDay,
            safeToSpendIncludeBills,
            safeToSpendBufferPercent
        ) {
            if (!safeToSpendEnabled) null
            else com.example.core.finance.SafeToSpendCalculator.calculate(
                currentBalancePaisa = totalBalancePaisa,
                reservedPaisa = activeReservedTotalPaisa,
                activeRecurringRules = recurringRules,
                cycleStartDay = budgetCycleStartDay,
                includeUpcomingBills = safeToSpendIncludeBills,
                bufferPercent = safeToSpendBufferPercent
            )
        }

        val today = LocalDate.now()
        val hijri = remember(today) {
            runCatching { HijriFormatter.format(today, 0) }.getOrDefault("")
        }
        val gregorian = remember(today) {
            SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
        }

        RedesignedHomeScreen(
            totalBalancePaisa = totalBalancePaisa,
            remainingBalancePaisa = remainingBalancePaisa,
            incomeMonthPaisa = monthlySummary.incomePaisa,
            spentMonthPaisa = monthlySummary.expensePaisa,
            accounts = accountsWithBalances,
            selectedAccountId = homeSelectedAccountId,
            onAccountSelected = onHomeAccountSelected,
            monthlySummary = monthlySummary,
            heroDateWindow = heroDateWindow,
            onToggleHeroDateWindow = { viewModel.toggleHeroDateWindow() },
            transactions = transactions,
            pendingRecurring = pendingRecurring,
            activeNeeds = activeNeeds,
            budgets = budgetProgressList,
            categoryBudgets = categoryBudgets,
            onSaveBudgetEnvelope = { catId, monthKey, limitPaisa, rollover, carryover ->
                viewModel.saveCategoryBudget(catId, monthKey, limitPaisa, rollover, carryover)
            },
            reservedAmounts = reservedAmounts,
            onAddReservedAmount = { title, amountPaisa, note, accountId ->
                viewModel.addReservedAmount(title, amountPaisa, null, note, accountId)
            },
            onToggleReservedActive = { item -> viewModel.toggleReservedAmountActive(item) },
            onDeleteReservedAmount = { item -> viewModel.deleteReservedAmount(item) },
            lastBackupEpochMs = lastBackupEpochMs,
            backupReminderSnoozeUntilEpochMs = backupReminderSnoozeUntil,
            onSnoozeBackupReminder = { viewModel.snoozeBackupReminderUntil(it) },
            onNavigateToBackup = { navController.navigate(NavScreen.Settings.createRoute(openBackup = true)) },
            categorySpending = categorySpendingList,
            savingsGoals = savingsGoals,
            templates = topTemplates,
            onUseTemplate = { tpl ->
                viewModel.markTemplateUsed(tpl.id)
                val txType = runCatching { TransactionType.valueOf(tpl.type) }
                    .getOrDefault(TransactionType.EXPENSE)
                navController.navigate(
                    NavScreen.Add.createRoute(
                        type = txType,
                        amountPaisa = tpl.amountPaisa,
                        note = tpl.note.ifBlank { tpl.label },
                        accountId = tpl.accountId ?: homeSelectedAccountId,
                        categoryId = tpl.categoryId
                    )
                )
            },
            onStarterPresetClick = { label, type, amountPaisa ->
                navController.navigate(
                    NavScreen.Add.createRoute(
                        type = type,
                        amountPaisa = amountPaisa,
                        note = label,
                        accountId = homeSelectedAccountId
                    )
                )
            },
            smartAlerts = smartAlerts,
            onAlertClick = { alert ->
                when (alert.target) {
                    SmartAlertTarget.DEBT_DETAIL -> {
                        val id = alert.targetId
                        if (id != null) navController.navigate("debt_detail/$id")
                        else navController.navigate(NavScreen.Karz.route)
                    }
                    SmartAlertTarget.KARZ -> navController.navigate(NavScreen.Karz.route)
                    SmartAlertTarget.DUES -> navController.navigate(NavScreen.Dues.route)
                    SmartAlertTarget.LEDGER -> navController.navigate(NavScreen.Ledger.createRoute())
                    SmartAlertTarget.GOALS -> navController.navigate(NavScreen.Goals.route)
                    SmartAlertTarget.KAMETI -> navController.navigate(NavScreen.Kameti.route)
                    SmartAlertTarget.INSIGHTS -> navController.navigate(NavScreen.Insights.route)
                    SmartAlertTarget.ZAKAT -> navController.navigate(NavScreen.Zakat.route)
                    SmartAlertTarget.SETTINGS -> navController.navigate(NavScreen.Settings.route)
                }
            },
            onDismissAlert = { viewModel.dismissSmartAlert(it) },
            dismissedAlertCount = dismissedAlertCount,
            onResetDismissedAlerts = { viewModel.resetDismissedAlerts() },
            onUpdateCategory = { viewModel.updateCategory(it) },
            homeSections = homeLayoutConfig,
            onUpdateHomeSections = { viewModel.updateHomeLayoutConfig(it) },
            onResetHomeSections = { viewModel.resetHomeLayoutConfig() },
            privacyMode = privacyMode,
            onTogglePrivacy = { viewModel.setPrivacyMode(!privacyMode) },
            nextPrayerUi = nextPrayerUi,
            gregorianDate = gregorian,
            hijriDate = hijri,
            onNavigateToPrayer = { navController.navigate(NavScreen.Prayer.route) },
            onNavigateToExpense = {
                navController.navigate(NavScreen.Add.createRoute(TransactionType.EXPENSE, accountId = homeSelectedAccountId))
            },
            onNavigateToIncome = {
                navController.navigate(NavScreen.Add.createRoute(TransactionType.INCOME, accountId = homeSelectedAccountId))
            },
            onNavigateToTransfer = {
                navController.navigate(NavScreen.Add.createRoute(TransactionType.TRANSFER, accountId = homeSelectedAccountId))
            },
            onNavigateToKarz = { navController.navigate(NavScreen.Karz.route) },
            onNavigateToGoals = { navController.navigate(NavScreen.Goals.route) },
            onNavigateToNetWorth = { navController.navigate(NavScreen.NetWorth.route) },
            onNavigateToInsights = { navController.navigate(NavScreen.Insights.route) },
            onNavigateToSearch = { navController.navigate(NavScreen.Search.route) },
            onConfirmRecurring = { viewModel.confirmRecurringPayment(it) },
            onOpenCalendar = { navController.navigate(NavScreen.Dues.route) },
            onViewAllNeeds = { navController.navigate(NavScreen.Needs.route) },
            onViewAllTransactions = { navController.navigate(NavScreen.Ledger.createRoute()) },
            onTransactionClick = { txId -> navController.navigate("transaction_detail/$txId") },
            pinnedPlanRoutes = pinnedPlanRoutes,
            onOpenPinnedPlan = { routeKey ->
                viewModel.recordPlanVisit(routeKey)
                when (routeKey) {
                    PlanRouteKeys.NET_WORTH -> navController.navigate(NavScreen.NetWorth.route)
                    PlanRouteKeys.INSIGHTS -> navController.navigate(NavScreen.Insights.route)
                    PlanRouteKeys.EXPORT -> navController.navigate(NavScreen.Plans.route)
                    PlanRouteKeys.GOALS -> navController.navigate(NavScreen.Goals.route)
                    PlanRouteKeys.NEEDS -> navController.navigate(NavScreen.Needs.route)
                    PlanRouteKeys.DUES -> navController.navigate(NavScreen.Dues.route)
                    PlanRouteKeys.BILL_SPLITTER -> navController.navigate(NavScreen.BillSplitter.createRoute())
                    PlanRouteKeys.CALCULATORS -> navController.navigate(NavScreen.Calculators.route)
                    PlanRouteKeys.KAMETI -> navController.navigate(NavScreen.Kameti.route)
                    PlanRouteKeys.ZAKAT -> navController.navigate(NavScreen.Zakat.route)
                    PlanRouteKeys.PRAYER -> navController.navigate(NavScreen.Prayer.route)
                }
            },
            pinnedWalletIds = pinnedWalletIds,
            onTogglePinWallet = { viewModel.togglePinWallet(it) },
            virtualSavingsPaisa = netWorthSnapshot.virtualSavingsGoalsPaisa,
            netWorthPaisa = netWorthSnapshot.netWorthPaisa,
            accountAuditLogs = accountAuditLogs,
            onUpdateAccount = { viewModel.updateAccount(it) },
            onReconcileAccount = { accId, diff, note -> viewModel.reconcileAccount(accId, diff, note) },
            homeQuickActionSlots = homeQuickActions,
            onQuickActionSlot = { key ->
                when (key) {
                    com.example.core.finance.HomeQuickActionKey.EXPENSE ->
                        navController.navigate(NavScreen.Add.createRoute(TransactionType.EXPENSE, accountId = homeSelectedAccountId))
                    com.example.core.finance.HomeQuickActionKey.INCOME ->
                        navController.navigate(NavScreen.Add.createRoute(TransactionType.INCOME, accountId = homeSelectedAccountId))
                    com.example.core.finance.HomeQuickActionKey.TRANSFER ->
                        navController.navigate(NavScreen.Add.createRoute(TransactionType.TRANSFER, accountId = homeSelectedAccountId))
                    com.example.core.finance.HomeQuickActionKey.KARZ ->
                        navController.navigate(NavScreen.Karz.route)
                    com.example.core.finance.HomeQuickActionKey.FORECAST ->
                        navController.navigate(NavScreen.Forecast.route)
                    com.example.core.finance.HomeQuickActionKey.RECEIPTS ->
                        navController.navigate(NavScreen.ReceiptVault.route)
                    com.example.core.finance.HomeQuickActionKey.SPLIT_BILL ->
                        navController.navigate(NavScreen.BillSplitter.createRoute())
                    com.example.core.finance.HomeQuickActionKey.IMPORT ->
                        navController.navigate(NavScreen.Plans.route)
                }
            },
            ledgerBooks = activeLedgerBooks,
            allLedgerBooks = allLedgerBooks,
            activeLedgerId = activeLedgerId,
            budgetCycleStartDay = budgetCycleStartDay,
            onSelectLedgerBook = { viewModel.setActiveLedgerId(it) },
            onCreateLedgerBook = { name, iconKey, colorHex ->
                viewModel.createLedgerBook(name, iconKey, colorHex) { newId ->
                    viewModel.setActiveLedgerId(newId)
                }
            },
            onUpdateLedgerBook = { book, name, iconKey, colorHex ->
                viewModel.updateLedgerBookDetails(book, name, iconKey, colorHex)
            },
            onArchiveLedgerBook = { book, archived ->
                viewModel.archiveLedgerBook(book, archived)
            },
            onMoveAccountsToLedger = { accountIds, targetLedgerId, targetBookName ->
                viewModel.moveAccountsToLedger(accountIds, targetLedgerId, targetBookName)
            },
            paydayRules = paydayRules,
            snoozedPaydayMonthKeys = snoozedPaydayMonthKeys,
            onExecutePaydayRule = { rule ->
                val catId = incomeCategories.firstOrNull()?.id ?: 1L
                viewModel.executePaydaySplit(rule, rule.expectedIncomePaisa, catId)
            },
            onSnoozePaydayRule = { ruleId ->
                viewModel.snoozePaydayRuleForMonth(ruleId)
            },
            onNavigateToPayday = { navController.navigate(NavScreen.Plans.route) },
            safeToSpendBreakdown = safeToSpendBreakdown,
            onOpenSettings = { navController.navigate(NavScreen.Settings.route) },
            onRebalanceBudgets = { source, target, shiftPaisa ->
                viewModel.rebalanceCategoryBudgets(
                    sourceCategoryId = source.category.id,
                    targetCategoryId = target.category.id,
                    monthKey = currentMonthKey,
                    sourceCurrentLimitPaisa = source.limitPaisa,
                    sourceSpentPaisa = source.spentPaisa,
                    targetCurrentLimitPaisa = target.limitPaisa,
                    shiftAmountPaisa = shiftPaisa,
                    ledgerId = activeLedgerId
                )
            }
        )
    }

    composable(NavScreen.Search.route) {
        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
        val debts by viewModel.debts.collectAsStateWithLifecycle()
        val kametis by viewModel.allKametis.collectAsStateWithLifecycle()
        val activeNeeds by viewModel.activeNeeds.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()

        GlobalSearchScreen(
            transactions = transactions,
            debts = debts,
            kametis = kametis,
            needs = activeNeeds,
            privacyMode = privacyMode,
            onNavigateBack = { navController.safePopBackStack() },
            onTransactionClick = { txId -> navController.navigate("transaction_detail/$txId") },
            onDebtClick = { debtId -> navController.navigate("debt_detail/$debtId") },
            onKametiClick = { navController.navigate(NavScreen.Kameti.route) },
            onNeedClick = { navController.navigate(NavScreen.Needs.route) }
        )
    }

    composable(NavScreen.Insights.route) {
        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
        val activeLedgerBooks by viewModel.activeLedgerBooks.collectAsStateWithLifecycle()
        val activeLedgerId by viewModel.activeLedgerId.collectAsStateWithLifecycle()
        val allSplits by viewModel.allTransactionSplits.collectAsStateWithLifecycle()
        val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()

        SpendingInsightsScreen(
            transactions = transactions,
            privacyMode = privacyMode,
            onNavigateBack = { navController.safePopBackStack() },
            onOpenLedger = { navController.navigate(NavScreen.Ledger.createRoute()) },
            accounts = activeAccounts,
            ledgerBooks = activeLedgerBooks,
            activeLedgerId = activeLedgerId,
            onFilterLedgerByCategory = { category ->
                navController.navigate(NavScreen.Ledger.createRoute(category = category))
            },
            onFilterLedgerByTag = { tag ->
                navController.navigate(NavScreen.Ledger.createRoute(query = "#$tag"))
            },
            splits = allSplits,
            categories = expenseCategories
        )
    }

    composable(NavScreen.NetWorth.route) {
        val netWorthSnapshot by viewModel.netWorthSnapshot.collectAsStateWithLifecycle()
        val accountsWithBalances by viewModel.accountsWithBalances.collectAsStateWithLifecycle()
        val fxRateSnapshots by viewModel.fxRateSnapshots.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        val physicalAssets by viewModel.physicalAssets.collectAsStateWithLifecycle()

        NetWorthScreen(
            snapshot = netWorthSnapshot,
            privacyMode = privacyMode,
            accounts = accountsWithBalances,
            onUpdateAccount = { viewModel.updateAccount(it) },
            fxRateSnapshots = fxRateSnapshots,
            onLogFxRate = { code, rateMicros, epochDay, note ->
                viewModel.logFxRateSnapshot(code, rateMicros, epochDay, note)
            },
            onUpdateFxRateSnapshot = { snap, rateMicros, epochDay, note ->
                viewModel.updateFxRateSnapshot(snap, rateMicros, epochDay, note)
            },
            onDeleteFxRateSnapshot = { viewModel.deleteFxRateSnapshot(it) },
            onImportFxRatesCsv = { viewModel.importFxRateSnapshots(it) },
            physicalAssets = physicalAssets,
            onSavePhysicalAsset = { viewModel.savePhysicalAsset(it) },
            onDeletePhysicalAsset = { viewModel.deletePhysicalAsset(it) },
            onNavigateBack = { navController.safePopBackStack() },
            onOpenGoals = { navController.navigate(NavScreen.Goals.route) },
            onOpenDebts = { navController.navigate(NavScreen.Karz.route) }
        )
    }
}

internal fun NavGraphBuilder.ledgerAndTransactionRoutes(
    navController: NavHostController,
    viewModel: HisaabViewModel,
    homeSelectedAccountId: Long?
) {
    composable(
        route = NavScreen.Add.routePattern,
        arguments = listOf(
            navArgument("type") { type = NavType.StringType; defaultValue = TransactionType.EXPENSE.name },
            navArgument("editTxId") { type = NavType.LongType; defaultValue = -1L },
            navArgument("amountPaisa") { type = NavType.LongType; defaultValue = -1L },
            navArgument("note") { type = NavType.StringType; defaultValue = "" },
            navArgument("accountId") { type = NavType.LongType; defaultValue = -1L },
            navArgument("categoryId") { type = NavType.LongType; defaultValue = -1L }
        )
    ) { backStackEntry ->
        val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
        val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
        val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
        val topTemplates by viewModel.topTemplates.collectAsStateWithLifecycle()
        val keypadPreset by viewModel.keypadPreset.collectAsStateWithLifecycle()

        val typeStr = backStackEntry.arguments?.getString("type") ?: TransactionType.EXPENSE.name
        val initialType = runCatching { TransactionType.valueOf(typeStr) }.getOrDefault(TransactionType.EXPENSE)
        val editTxId = backStackEntry.arguments?.getLong("editTxId") ?: -1L
        val initialAmount = backStackEntry.arguments?.getLong("amountPaisa")?.takeIf { it > 0L }
        val initialNote = backStackEntry.arguments?.getString("note").orEmpty()
        val initialAccountId = backStackEntry.arguments?.getLong("accountId")?.takeIf { it > 0L }
            ?: homeSelectedAccountId
        val initialCategoryId = backStackEntry.arguments?.getLong("categoryId")?.takeIf { it > 0L }
        val editingTx = remember(transactions, editTxId) {
            if (editTxId > 0L) transactions.find { it.transaction.id == editTxId }?.transaction else null
        }
        val editReceipts by remember(editTxId) {
            if (editTxId > 0L) viewModel.getReceiptsForTransaction(editTxId)
            else kotlinx.coroutines.flow.flowOf(emptyList())
        }.collectAsStateWithLifecycle(initialValue = emptyList())
        val initialReceiptPaths = remember(editReceipts, editingTx?.receiptPath) {
            editReceipts.map { it.localRelativePath }.ifEmpty { listOfNotNull(editingTx?.receiptPath) }
        }

        AddTransactionScreen(
            accounts = activeAccounts,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            initialType = initialType,
            editingTransaction = editingTx,
            initialAmountPaisa = initialAmount,
            initialNote = initialNote,
            initialAccountId = initialAccountId,
            initialCategoryId = initialCategoryId,
            templates = topTemplates,
            onUseTemplate = { viewModel.markTemplateUsed(it) },
            onSaveTemplate = { label, type, amount, accId, catId, note ->
                viewModel.saveTemplate(label, type, amount, accId, catId, note)
            },
            onArchiveTemplate = { viewModel.archiveTemplate(it) },
            onSaveExpense = { amount, fromAcc, cat, note, date, receipt, onDone, onErr ->
                viewModel.recordExpense(
                    amountPaisa = amount,
                    fromAccountId = fromAcc,
                    categoryId = cat,
                    note = note,
                    dateEpochMs = date,
                    receiptPath = receipt,
                    onComplete = onDone,
                    onError = onErr
                )
            },
            onSaveIncome = { amount, toAcc, cat, note, date, receipt, onDone, onErr ->
                viewModel.recordIncome(
                    amountPaisa = amount,
                    toAccountId = toAcc,
                    categoryId = cat,
                    note = note,
                    dateEpochMs = date,
                    receiptPath = receipt,
                    onComplete = onDone,
                    onError = onErr
                )
            },
            onSaveTransfer = { amount, fromAcc, toAcc, note, date, onDone, onErr ->
                viewModel.recordTransfer(
                    amountPaisa = amount,
                    fromAccountId = fromAcc,
                    toAccountId = toAcc,
                    note = note,
                    dateEpochMs = date,
                    onComplete = onDone,
                    onError = onErr
                )
            },
            onUpdateTransaction = { txId, type, amount, fromAcc, toAcc, catId, note, date, receipt, onDone, onErr ->
                viewModel.updateTransaction(
                    txId = txId,
                    type = type,
                    amountPaisa = amount,
                    fromAccountId = fromAcc,
                    toAccountId = toAcc,
                    categoryId = catId,
                    note = note,
                    dateEpochMs = date,
                    receiptPath = receipt,
                    onComplete = onDone,
                    onError = onErr
                )
            },
            onSaveReceiptImage = { uri -> viewModel.saveReceiptImage(uri) },
            onTransactionSaved = {
                if (editingTx != null) {
                    navController.safePopBackStack()
                } else {
                    navController.navigate(NavScreen.Home.route) {
                        popUpTo(NavScreen.Home.route) { inclusive = true }
                    }
                }
            },
            onNavigateBack = { navController.safePopBackStack() },
            onError = { viewModel.reportError(it) },
            priorTransactions = transactions,
            initialReceiptPaths = initialReceiptPaths,
            onSaveExpenseWithReceipts = { amount, fromAcc, cat, note, date, receipts, onDone, onErr ->
                viewModel.recordExpense(
                    amountPaisa = amount,
                    fromAccountId = fromAcc,
                    categoryId = cat,
                    note = note,
                    dateEpochMs = date,
                    receiptPath = receipts.firstOrNull(),
                    onComplete = onDone,
                    onError = onErr,
                    receiptPaths = receipts
                )
            },
            onSaveIncomeWithReceipts = { amount, toAcc, cat, note, date, receipts, onDone, onErr ->
                viewModel.recordIncome(
                    amountPaisa = amount,
                    toAccountId = toAcc,
                    categoryId = cat,
                    note = note,
                    dateEpochMs = date,
                    receiptPath = receipts.firstOrNull(),
                    onComplete = onDone,
                    onError = onErr,
                    receiptPaths = receipts
                )
            },
            onUpdateTransactionWithReceipts = { txId, type, amount, fromAcc, toAcc, catId, note, date, receipts, onDone, onErr ->
                viewModel.updateTransaction(
                    txId = txId,
                    type = type,
                    amountPaisa = amount,
                    fromAccountId = fromAcc,
                    toAccountId = toAcc,
                    categoryId = catId,
                    note = note,
                    dateEpochMs = date,
                    receiptPath = receipts.firstOrNull(),
                    onComplete = onDone,
                    onError = onErr,
                    receiptPaths = receipts
                )
            },
            keypadIncrements = keypadPreset.increments
        )
    }

    composable(
        route = NavScreen.Ledger.routePattern,
        arguments = listOf(
            navArgument("category") { type = NavType.StringType; defaultValue = "" },
            navArgument("query") { type = NavType.StringType; defaultValue = "" },
            navArgument("uncategorized") { type = NavType.BoolType; defaultValue = false }
        )
    ) { backStackEntry ->
        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        val accounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
        val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
        val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
        val importHistory by viewModel.importHistory.collectAsStateWithLifecycle()
        val customBankRules by viewModel.customBankRules.collectAsStateWithLifecycle()
        val activeLedgerBooks by viewModel.activeLedgerBooks.collectAsStateWithLifecycle()
        val activeLedgerId by viewModel.activeLedgerId.collectAsStateWithLifecycle()
        val allReceipts by viewModel.allReceipts.collectAsStateWithLifecycle()
        val rememberLedgerFilters by viewModel.rememberLedgerFilters.collectAsStateWithLifecycle()
        val autoCategoryRules by viewModel.autoCategoryRules.collectAsStateWithLifecycle()
        val receiptTxIds = remember(allReceipts) { allReceipts.map { it.transactionId }.toSet() }
        val initialCategory = backStackEntry.arguments?.getString("category")?.takeIf { it.isNotBlank() }
        val initialQuery = backStackEntry.arguments?.getString("query").orEmpty()
        val initialUncategorized = backStackEntry.arguments?.getBoolean("uncategorized") ?: false
        val savedDateWindow = remember(rememberLedgerFilters) { viewModel.getLastLedgerDateWindow() }
        val savedAccountId = remember(rememberLedgerFilters) { viewModel.getLastLedgerAccountId() }

        LedgerScreen(
            transactions = transactions,
            privacyMode = privacyMode,
            onNavigateBack = { navController.safePopBackStack() },
            onNavigateToAdd = { navController.navigate(NavScreen.Add.createRoute()) },
            onDeleteTransaction = { viewModel.deleteTransaction(it) },
            onUndoDelete = { viewModel.undoDeleteTransaction() },
            onEditTransaction = { txId -> navController.navigate(NavScreen.Add.createRoute(editTxId = txId)) },
            onSaveAsTemplate = { label, item ->
                val tx = item.transaction
                val accId = if (tx.type == TransactionType.INCOME) tx.toAccountId else tx.fromAccountId
                viewModel.saveTemplate(label, tx.type, tx.amountPaisa, accId, tx.categoryId, tx.note)
            },
            onDuplicateTransaction = { item ->
                val tx = item.transaction
                val accId = if (tx.type == TransactionType.INCOME) tx.toAccountId else tx.fromAccountId
                navController.navigate(
                    NavScreen.Add.createRoute(
                        type = tx.type,
                        amountPaisa = tx.amountPaisa,
                        note = tx.note,
                        accountId = accId,
                        categoryId = tx.categoryId
                    )
                )
            },
            onMakeRecurring = { item, freq ->
                val tx = item.transaction
                val accountId = if (tx.type == TransactionType.INCOME) tx.toAccountId else tx.fromAccountId
                val categoryId = tx.categoryId
                if (accountId != null && categoryId != null) {
                    val parsed = TransactionTagCodec.parse(tx.note)
                    val title = parsed.cleanNote.ifBlank {
                        item.categoryName ?: tx.type.name.lowercase().replaceFirstChar { it.uppercase() }
                    }.take(40)
                    viewModel.addRecurringRule(
                        title = title,
                        type = tx.type,
                        amountPaisa = tx.amountPaisa,
                        accountId = accountId,
                        categoryId = categoryId,
                        frequency = freq,
                        startDateEpochMs = System.currentTimeMillis(),
                        note = tx.note
                    )
                } else {
                    viewModel.reportError("Select an account and category to make this transaction recurring")
                }
            },
            onGenerateStatement = { period, filtered, format, scopedAccountId ->
                viewModel.exportStatement(period, filtered, format, scopedAccountId)
            },
            accounts = accounts,
            checkDuplicateFingerprint = { viewModel.hasImportFingerprint(it) },
            onImportBankTransaction = { type, amountPaisa, accountId, note, dateEpochMs, fingerprint ->
                viewModel.importBankTransaction(type, amountPaisa, accountId, note, dateEpochMs, fingerprint)
            },
            onBatchAddTag = { ids, tag -> viewModel.batchAddTagToTransactions(ids, tag) },
            onBatchDeleteTransactions = { ids -> viewModel.batchDeleteTransactions(ids) },
            onUndoBatchDelete = { viewModel.undoBatchDeleteTransactions() },
            initialCategoryFilter = initialCategory,
            initialSearchQuery = initialQuery,
            onError = { viewModel.reportError(it) },
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            importHistory = importHistory,
            customBankRules = customBankRules,
            getDuplicateImportDetail = { viewModel.getDuplicateImportDetail(it) },
            onSaveCustomBankRule = { viewModel.saveCustomBankRule(it) },
            onDeleteCustomBankRule = { viewModel.deleteCustomBankRule(it) },
            onImportBankTransactionEnhanced = { type, amountPaisa, accountId, categoryId, note, dateEpochMs, fingerprint, allowDuplicate ->
                val resolvedCategoryId = categoryId ?: com.example.core.finance.AutoCategoryMatcher
                    .match(note, type, autoCategoryRules)
                    ?.categoryId
                viewModel.importBankTransaction(
                    type = type,
                    amountPaisa = amountPaisa,
                    accountId = accountId,
                    note = note,
                    dateEpochMs = dateEpochMs,
                    fingerprint = fingerprint,
                    categoryId = resolvedCategoryId,
                    allowDuplicate = allowDuplicate
                )
            },
            observeReceiptsForTransaction = { txId -> viewModel.getReceiptsForTransaction(txId) },
            onSaveReceiptImage = { uri -> viewModel.saveReceiptImage(uri) },
            onAddReceiptPath = { txId, path -> viewModel.addReceiptToTransaction(txId, path) },
            onRemoveReceipt = { txId, receiptId -> viewModel.removeReceiptFromTransaction(txId, receiptId) },
            ledgerBooks = activeLedgerBooks,
            activeLedgerId = activeLedgerId,
            onBatchMoveToLedger = { ids, targetLedgerId, targetBookName ->
                viewModel.moveTransactionsToLedger(ids, targetLedgerId, targetBookName)
            },
            onUndoBatchMoveToLedger = {
                viewModel.undoLastBatchMoveToLedger()
            },
            onBatchUpdateCategory = { ids, catId, catName ->
                viewModel.batchUpdateTransactionCategory(ids, catId, catName)
            },
            onUndoBatchCategoryUpdate = {
                viewModel.undoLastBatchCategoryUpdate()
            },
            receiptTxIds = receiptTxIds,
            onOpenReceiptVault = { navController.navigate(NavScreen.ReceiptVault.route) },
            initialOnlyUncategorized = initialUncategorized,
            rememberLedgerFilters = rememberLedgerFilters,
            onToggleRememberFilters = { enabled -> viewModel.setRememberLedgerFilters(enabled) },
            initialDateWindowName = savedDateWindow,
            onDateWindowChanged = { windowName -> viewModel.setLastLedgerDateWindow(windowName) },
            initialAccountId = savedAccountId,
            onAccountFilterChanged = { accId -> viewModel.setLastLedgerAccountId(accId) },
            autoCategoryRules = autoCategoryRules,
            onSaveAutoCategoryRule = { pattern, mode, catId, txType, prio ->
                viewModel.saveAutoCategoryRule(pattern, mode, catId, txType, prio)
            },
            onToggleAutoCategoryRule = { rule, enabled ->
                viewModel.setAutoCategoryRuleEnabled(rule, enabled)
            },
            onAdjustAutoCategoryRulePriority = { rule, prio ->
                viewModel.setAutoCategoryRulePriority(rule, prio)
            },
            onDeleteAutoCategoryRule = { rule ->
                viewModel.deleteAutoCategoryRule(rule)
            }
        )
    }

    composable("transaction_detail/{txId}") { backStackEntry ->
        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
        val txId = backStackEntry.arguments?.getString("txId")?.toLongOrNull() ?: 0L
        val item = remember(transactions, txId) { transactions.find { it.transaction.id == txId } }
        val receipts by remember(txId) {
            if (txId > 0L) viewModel.getReceiptsForTransaction(txId)
            else kotlinx.coroutines.flow.flowOf(emptyList())
        }.collectAsStateWithLifecycle(initialValue = emptyList())
        val splits by remember(txId) {
            if (txId > 0L) viewModel.observeSplitsForTransaction(txId)
            else kotlinx.coroutines.flow.flowOf(emptyList())
        }.collectAsStateWithLifecycle(initialValue = emptyList())
        val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()

        TransactionDetailScreen(
            item = item,
            onNavigateBack = { navController.safePopBackStack() },
            onDelete = { viewModel.deleteTransaction(it) },
            onUndoDelete = { viewModel.undoDeleteTransaction() },
            onEdit = { id -> navController.navigate(NavScreen.Add.createRoute(editTxId = id)) },
            onSaveAsTemplate = { label, txItem ->
                val tx = txItem.transaction
                val accId = if (tx.type == TransactionType.INCOME) tx.toAccountId else tx.fromAccountId
                viewModel.saveTemplate(label, tx.type, tx.amountPaisa, accId, tx.categoryId, tx.note)
            },
            onDuplicate = { txItem ->
                val tx = txItem.transaction
                val accId = if (tx.type == TransactionType.INCOME) tx.toAccountId else tx.fromAccountId
                navController.navigate(
                    NavScreen.Add.createRoute(
                        type = tx.type,
                        amountPaisa = tx.amountPaisa,
                        note = tx.note,
                        accountId = accId,
                        categoryId = tx.categoryId
                    )
                )
            },
            onMakeRecurring = { txItem, freq ->
                val tx = txItem.transaction
                val accountId = if (tx.type == TransactionType.INCOME) tx.toAccountId else tx.fromAccountId
                val categoryId = tx.categoryId
                if (accountId != null && categoryId != null) {
                    val parsed = TransactionTagCodec.parse(tx.note)
                    val title = parsed.cleanNote.ifBlank {
                        txItem.categoryName ?: tx.type.name.lowercase().replaceFirstChar { it.uppercase() }
                    }.take(40)
                    viewModel.addRecurringRule(
                        title = title,
                        type = tx.type,
                        amountPaisa = tx.amountPaisa,
                        accountId = accountId,
                        categoryId = categoryId,
                        frequency = freq,
                        startDateEpochMs = System.currentTimeMillis(),
                        note = tx.note
                    )
                } else {
                    viewModel.reportError("Select an account and category to make this transaction recurring")
                }
            },
            onTagClick = { tag -> navController.navigate(NavScreen.Ledger.createRoute(query = "#$tag")) },
            onError = { viewModel.reportError(it) },
            receipts = receipts,
            onSaveReceiptImage = { uri -> viewModel.saveReceiptImage(uri) },
            onAddReceiptPath = { id, path -> viewModel.addReceiptToTransaction(id, path) },
            onRemoveReceipt = { id, receiptId -> viewModel.removeReceiptFromTransaction(id, receiptId) },
            categories = expenseCategories,
            splits = splits,
            onSaveSplits = { id, amountPaisa, lines ->
                viewModel.saveTransactionSplits(id, amountPaisa, lines)
            }
        )
    }
}

