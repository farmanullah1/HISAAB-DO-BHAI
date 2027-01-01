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


internal fun NavGraphBuilder.planningAndUtilityRoutes(
    navController: NavHostController,
    viewModel: HisaabViewModel,
    prayerViewModel: PrayerViewModel
) {
    composable(NavScreen.Plans.route) {
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        PlansHubScreen(
            viewModel = viewModel,
            privacyMode = privacyMode,
            onNavigateToGoals = { navController.navigate(NavScreen.Goals.route) },
            onNavigateToNetWorth = { navController.navigate(NavScreen.NetWorth.route) },
            onNavigateToBillSplitter = { navController.navigate(NavScreen.BillSplitter.createRoute()) },
            onNavigateToInsights = { navController.navigate(NavScreen.Insights.route) },
            onNavigateToCalculators = { navController.navigate(NavScreen.Calculators.route) },
            onNavigateToKameti = { navController.navigate(NavScreen.Kameti.route) },
            onNavigateToZakat = { navController.navigate(NavScreen.Zakat.route) },
            onNavigateToNeeds = { navController.navigate(NavScreen.Needs.route) },
            onNavigateToPrayer = { navController.navigate(NavScreen.Prayer.route) },
            onNavigateToDues = { navController.navigate(NavScreen.Dues.route) },
            onNavigateToSearch = { navController.navigate(NavScreen.Search.route) },
            onNavigateToForecast = { navController.navigate(NavScreen.Forecast.route) },
            onNavigateToReceiptVault = { navController.navigate(NavScreen.ReceiptVault.route) },
            onNavigateToRamadan = { navController.navigate(NavScreen.Ramadan.route) },
            onNavigateToDiagnostics = { navController.navigate(NavScreen.Diagnostics.route) },
            onNavigateToLedgerUncategorized = {
                navController.navigate(NavScreen.Ledger.createRoute(uncategorized = true))
            },
            onError = { viewModel.reportError(it) }
        )
    }

    composable(NavScreen.Forecast.route) {
        val totalBalance by viewModel.totalBalancePaisa.collectAsStateWithLifecycle()
        val reservedTotal by viewModel.activeReservedTotalPaisa.collectAsStateWithLifecycle()
        val accountsWithBalances by viewModel.accountsWithBalances.collectAsStateWithLifecycle()
        val reservedAmounts by viewModel.reservedAmounts.collectAsStateWithLifecycle()
        val recurringRules by viewModel.recurringRules.collectAsStateWithLifecycle()
        val kametiContributions by viewModel.allKametiContributions.collectAsStateWithLifecycle()
        val kametiPayouts by viewModel.allKametiPayouts.collectAsStateWithLifecycle()
        val debts by viewModel.debts.collectAsStateWithLifecycle()
        val paydayRules by viewModel.paydayRules.collectAsStateWithLifecycle()
        val accounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
        val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
        val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
        val activeLedgerId by viewModel.activeLedgerId.collectAsStateWithLifecycle()
        val activeLedgerBooks by viewModel.activeLedgerBooks.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        val activeBookName = remember(activeLedgerBooks, activeLedgerId) {
            activeLedgerBooks.firstOrNull { it.id == activeLedgerId }?.name
        }
        val forecastScenarios by viewModel.forecastScenarios.collectAsStateWithLifecycle()
        val scopedScenarios = remember(forecastScenarios, activeLedgerId) {
            forecastScenarios.filter { it.ledgerId == activeLedgerId || it.ledgerId == 1L }
        }
        com.example.ui.screens.CashflowForecastScreen(
            startingBalancePaisa = totalBalance,
            reservedPaisa = reservedTotal,
            recurringRules = recurringRules,
            kametiContributions = kametiContributions,
            kametiPayouts = kametiPayouts,
            debts = debts.map { it.debt },
            paydayRules = paydayRules,
            accounts = accounts,
            incomeCategories = incomeCategories,
            activeLedgerId = activeLedgerId,
            privacyMode = privacyMode,
            onSavePaydayRule = { viewModel.savePaydayRule(it) },
            onExecutePaydayRule = { rule, amt, catId ->
                viewModel.executePaydaySplit(rule, amt, catId)
            },
            onNavigateBack = { navController.safePopBackStack() },
            accountsWithBalances = accountsWithBalances,
            reservedAmounts = reservedAmounts,
            expenseCategories = expenseCategories,
            activeBookName = activeBookName,
            onCreateRecurringRule = { title, type, amountPaisa, accountId, categoryId, frequency, startDateEpochMs, note ->
                viewModel.addRecurringRule(
                    title = title,
                    type = type,
                    amountPaisa = amountPaisa,
                    accountId = accountId,
                    categoryId = categoryId,
                    frequency = frequency,
                    startDateEpochMs = startDateEpochMs,
                    note = note
                )
            },
            savedScenarios = scopedScenarios,
            onSaveScenario = { name, delayDays, bonusPaisa, bonusDay, expPaisa, expDay ->
                viewModel.saveForecastScenario(
                    name = name,
                    ledgerId = activeLedgerId,
                    delayKametiDays = delayDays,
                    bonusIncomePaisa = bonusPaisa,
                    bonusDayOffset = bonusDay,
                    oneTimeExpensePaisa = expPaisa,
                    oneTimeExpenseDayOffset = expDay
                )
            },
            onDeleteScenario = { sc -> viewModel.deleteForecastScenario(sc) }
        )
    }

    composable(NavScreen.ReceiptVault.route) {
        val receipts by viewModel.allReceipts.collectAsStateWithLifecycle()
        val serviceLogs by viewModel.allReceiptServiceLogs.collectAsStateWithLifecycle()
        val serviceLogsByReceiptId = remember(serviceLogs) {
            serviceLogs.groupBy { it.receiptId }
        }
        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
        val context = androidx.compose.ui.platform.LocalContext.current
        com.example.ui.screens.ReceiptVaultScreen(
            receipts = receipts,
            onUpdateWarranty = { receipt, item, vendor, expiryDay, remind, leadDays, claimStatus, serviceLog ->
                viewModel.updateReceiptWarranty(receipt, item, vendor, expiryDay, remind, leadDays, claimStatus, serviceLog)
            },
            onShareClaimCard = { receipt ->
                val tx = transactions.firstOrNull { it.transaction.id == receipt.transactionId }?.transaction
                val data = com.example.core.export.WarrantyClaimData.fromEntities(
                    receipt = receipt,
                    transaction = tx,
                    filesDir = context.filesDir
                )
                com.example.core.export.WarrantyClaimRenderer.writeAndShare(context, data)
            },
            onExportPdfPacket = { selectedReceipts ->
                val txMap = transactions.associate { it.transaction.id to it.transaction }
                val packetItems = com.example.core.export.WarrantyPacketItem.fromEntities(
                    receipts = selectedReceipts,
                    transactionsById = txMap,
                    filesDir = context.filesDir
                )
                com.example.core.export.WarrantyPacketPdfExporter.exportAndShare(context, packetItems)
                    .onFailure { viewModel.reportError("Could not export PDF packet: ${it.message}") }
            },
            onExportCsv = { visibleReceipts ->
                val txMap = transactions.associate { it.transaction.id to it.transaction }
                com.example.core.export.WarrantyInventoryCsvExporter.exportAndShare(context, visibleReceipts, txMap)
                    .onFailure { viewModel.reportError("Could not export warranty CSV: ${it.message}") }
            },
            transactionsById = remember(transactions) { transactions.associate { it.transaction.id to it.transaction } },
            serviceLogsByReceiptId = serviceLogsByReceiptId,
            onAddServiceLog = { receiptId, status, note, costPaisa ->
                viewModel.addReceiptServiceLog(
                    receiptId = receiptId,
                    status = status,
                    note = note,
                    costPaisa = costPaisa
                )
            },
            onDeleteServiceLog = { log -> viewModel.deleteReceiptServiceLog(log) },
            onNavigateBack = { navController.safePopBackStack() }
        )
    }

    composable(NavScreen.Ramadan.route) {
        val ramadanPlans by viewModel.ramadanPlans.collectAsStateWithLifecycle()
        val ramadanDailyLogs by viewModel.ramadanDailyLogs.collectAsStateWithLifecycle()
        val qadaLogs by viewModel.qadaLogs.collectAsStateWithLifecycle()
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        com.example.ui.screens.RamadanPlannerScreen(
            ramadanPlans = ramadanPlans,
            qadaLogs = qadaLogs,
            ramadanDailyLogs = ramadanDailyLogs,
            onSaveRamadanPlan = { viewModel.upsertRamadanPlan(it) },
            onUpsertDailyLog = { viewModel.upsertRamadanDailyLog(it) },
            onToggleKhatamJuz = { year, juz -> viewModel.toggleKhatamJuz(year, juz) },
            onLogQadaDelta = { prayer, delta -> viewModel.logQadaDelta(prayer, delta) },
            onNavigateBack = { navController.safePopBackStack() },
            defaultPrivacyMode = privacyMode
        )
    }

    composable(NavScreen.Goals.route) {
        val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
        SavingsGoalsScreen(
            viewModel = viewModel,
            privacyMode = privacyMode,
            onNavigateBack = { navController.safePopBackStack() }
        )
    }

    composable(NavScreen.Calculators.route) {
        QuickCalculatorScreen(
            onNavigateBack = { navController.safePopBackStack() },
            onSaveInstallmentAsDebt = { amountPaisa, description ->
                navController.navigate(
                    NavScreen.createAddKarzRoute(
                        direction = DebtDirection.I_TOOK.name,
                        amountPaisa = amountPaisa,
                        description = description
                    )
                )
            },
            onLogDownPayment = { amountPaisa, note ->
                navController.navigate(
                    NavScreen.Add.createRoute(
                        type = TransactionType.EXPENSE,
                        amountPaisa = amountPaisa,
                        note = note
                    )
                )
            },
            onCreateSavingsGoal = { name, targetPaisa ->
                viewModel.createSavingsGoal(name, targetPaisa) {
                    navController.navigate(NavScreen.Goals.route)
                }
            },
            onSendToBillSplitter = { totalPaisa, peopleCount ->
                navController.navigate(
                    NavScreen.BillSplitter.createRoute(
                        totalPaisa = totalPaisa,
                        peopleCount = peopleCount
                    )
                )
            }
        )
    }

    composable(
        route = NavScreen.BillSplitter.routePattern,
        arguments = listOf(
            navArgument("totalPaisa") { type = NavType.LongType; defaultValue = -1L },
            navArgument("peopleCount") { type = NavType.IntType; defaultValue = -1 }
        )
    ) { backStackEntry ->
        val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
        val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
        val initialTotal = backStackEntry.arguments?.getLong("totalPaisa")?.takeIf { it > 0L }
        val initialPeople = backStackEntry.arguments?.getInt("peopleCount")?.takeIf { it > 0 }

        BillSplitterScreen(
            accounts = activeAccounts,
            expenseCategories = expenseCategories,
            initialTotalPaisa = initialTotal,
            initialPeopleCount = initialPeople,
            onSaveSplit = { title, shares, logMyShare, accountId, categoryId ->
                viewModel.recordBillSplit(
                    title = title,
                    shares = shares,
                    logMyShareAsExpense = logMyShare,
                    accountId = accountId,
                    categoryId = categoryId
                ) {
                    navController.safePopBackStack()
                }
            },
            onNavigateBack = { navController.safePopBackStack() }
        )
    }

    composable(NavScreen.Needs.route) {
        val activeNeeds by viewModel.activeNeeds.collectAsStateWithLifecycle()
        val doneNeeds by viewModel.doneNeeds.collectAsStateWithLifecycle()
        val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()

        NeedsScreen(
            activeNeeds = activeNeeds,
            doneNeeds = doneNeeds,
            onNavigateBack = { navController.safePopBackStack() },
            onAddNeed = { name, price, where, url, note -> viewModel.addNeed(name, price, where, url, note) },
            onUpdateNeed = { viewModel.updateNeed(it) },
            onToggleDone = { viewModel.toggleNeedDone(it) },
            onDeleteNeed = { viewModel.deleteNeed(it) },
            onUndoDeleteNeed = { viewModel.undoDeleteNeed() },
            onClearAllDone = { viewModel.clearAllDoneNeeds() },
            accounts = activeAccounts,
            onBuyNeed = { need, accountId, actualAmountPaisa ->
                viewModel.buyNeed(need, accountId, actualAmountPaisa)
            },
            onSaveAsGoal = { need ->
                val target = need.expectedPricePaisa ?: 0L
                if (target > 0L) viewModel.createSavingsGoal(need.name, target)
            },
            onError = { viewModel.reportError(it) }
        )
    }

    composable(NavScreen.Prayer.route) {
        PrayerScreen(
            viewModel = prayerViewModel,
            onNavigateBack = { navController.safePopBackStack() },
            onOpenSettings = { navController.navigate(NavScreen.PrayerSettings.route) }
        )
    }

    composable(NavScreen.PrayerSettings.route) {
        PrayerSettingsScreen(
            viewModel = prayerViewModel,
            onNavigateBack = { navController.safePopBackStack() },
            onError = { viewModel.reportError(it) }
        )
    }

    composable(NavScreen.Dues.route) {
        DuesCalendarScreen(
            observeDuesRange = viewModel::observeDuesRange,
            onNavigateBack = { navController.safePopBackStack() },
            onOpenSource = { dueItem ->
                when (dueItem.sourceType) {
                    "DEBT" -> navController.navigate("debt_detail/${dueItem.sourceId}")
                    "KARZ_INSTALLMENT" -> navController.navigate(NavScreen.Karz.route)
                    "RECURRING_OCCURRENCE" -> navController.navigate(NavScreen.RecurringRules.createRoute())
                    "USER_REMINDER" -> Unit
                    else -> navController.navigate(NavScreen.Home.route)
                }
            },
            onConfirmRecurring = { occurrenceId -> viewModel.confirmRecurringPayment(occurrenceId) },
            onAddReminder = { title, dateEpochDay -> viewModel.addUserReminder(title, dateEpochDay) },
            onToggleReminderDone = { reminderId -> viewModel.toggleUserReminderDone(reminderId) },
            onDeleteReminder = { reminderId -> viewModel.deleteUserReminder(reminderId) },
            onError = { viewModel.reportError(it) }
        )
    }

    composable(
        route = NavScreen.RecurringRules.routePattern,
        arguments = listOf(
            navArgument("ruleId") {
                type = NavType.LongType
                defaultValue = -1L
            }
        )
    ) { backStackEntry ->
        val rawRuleId = backStackEntry.arguments?.getLong("ruleId") ?: -1L
        val highlightRuleId = rawRuleId.takeIf { it > 0L }
        val rules by viewModel.recurringRules.collectAsStateWithLifecycle()
        val accounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
        val categories by viewModel.allCategories.collectAsStateWithLifecycle()
        val csvDriftThresholdPercent by viewModel.csvDriftThresholdPercent.collectAsStateWithLifecycle()
        val categoryDriftThresholds by viewModel.categoryDriftThresholds.collectAsStateWithLifecycle()
        val subscriptionPriceLogs by viewModel.subscriptionPriceLogs.collectAsStateWithLifecycle()
        com.example.ui.screens.RecurringRulesScreen(
            rules = rules,
            accounts = accounts,
            categories = categories,
            highlightRuleId = highlightRuleId,
            onAddRule = { title, type, amount, accId, catId, freq, start, note ->
                viewModel.addRecurringRule(title, type, amount, accId, catId, freq, start, note)
            },
            onUpdateRule = { viewModel.updateRecurringRule(it) },
            onToggleActive = { viewModel.toggleRecurringRuleActive(it) },
            onDeleteRule = { viewModel.deleteRecurringRule(it) },
            onLogNow = { rule ->
                navController.navigate(
                    NavScreen.Add.createRoute(
                        type = rule.type,
                        amountPaisa = rule.amountPaisa,
                        note = rule.note.ifBlank { rule.title },
                        accountId = rule.accountId,
                        categoryId = rule.categoryId
                    )
                )
            },
            onNavigateBack = { navController.safePopBackStack() },
            driftThresholdPercent = csvDriftThresholdPercent,
            onSelectDriftThreshold = { viewModel.setCsvDriftThresholdPercent(it) },
            categoryDriftThresholds = categoryDriftThresholds,
            onSetCategoryDriftThreshold = { catId, pct ->
                viewModel.setCategoryDriftThreshold(catId, pct)
            },
            priceLogs = subscriptionPriceLogs
        )
    }

    composable(NavScreen.Diagnostics.route) {
        DiagnosticsScreen(
            onNavigateBack = { navController.safePopBackStack() },
            onOpenDesignCatalogue = if (BuildConfig.DEBUG) {
                { navController.navigate(NavScreen.DesignCatalogue.route) }
            } else {
                null
            },
            onError = { viewModel.reportError(it) }
        )
    }

    if (BuildConfig.DEBUG) {
        composable(NavScreen.DesignCatalogue.route) {
            DesignSystemCatalogueScreen(
                onNavigateBack = { navController.safePopBackStack() }
            )
        }
    }

    composable(NavScreen.Widgets.route) {
        WidgetsSettingsScreen(
            onNavigateBack = { navController.safePopBackStack() },
            onError = { viewModel.reportError(it) }
        )
    }

    composable(
        route = NavScreen.Settings.routePattern,
        arguments = listOf(
            navArgument("openBackup") {
                type = NavType.BoolType
                defaultValue = false
            }
        )
    ) { backStackEntry ->
        val openBackupArg = backStackEntry.arguments?.getBoolean("openBackup") ?: false
        val accountsWithBalances by viewModel.accountsWithBalances.collectAsStateWithLifecycle()
        val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
        val recurringRules by viewModel.recurringRules.collectAsStateWithLifecycle()
        val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
        val amoledMode by viewModel.amoledMode.collectAsStateWithLifecycle()
        val accentPreset by viewModel.accentPreset.collectAsStateWithLifecycle()
        val useWallpaperColors by viewModel.useWallpaperColors.collectAsStateWithLifecycle()
        val reduceMotion by viewModel.reduceMotion.collectAsStateWithLifecycle()
        val reduceTransparency by viewModel.reduceTransparency.collectAsStateWithLifecycle()
        val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
        val glassIntensity by viewModel.glassIntensity.collectAsStateWithLifecycle()
        val uiDensity by viewModel.uiDensity.collectAsStateWithLifecycle()
        val fontScalePreset by viewModel.fontScalePreset.collectAsStateWithLifecycle()
        val moneyFormat by viewModel.moneyFormatConfig.collectAsStateWithLifecycle()
        val datePrefs by viewModel.dateDisplayPrefs.collectAsStateWithLifecycle()
        val budgetCycleStartDay by viewModel.budgetCycleStartDay.collectAsStateWithLifecycle()
        val keypadPreset by viewModel.keypadPreset.collectAsStateWithLifecycle()
        val homeQuickActions by viewModel.homeQuickActions.collectAsStateWithLifecycle()
        val maskedWalletIds by viewModel.maskedWalletIds.collectAsStateWithLifecycle()
        val quietHoursPreset by viewModel.quietHoursPreset.collectAsStateWithLifecycle()
        val quietHoursBypassPrayer by viewModel.quietHoursBypassPrayer.collectAsStateWithLifecycle()
        val lastBackupEpochMs by viewModel.lastBackupEpochMs.collectAsStateWithLifecycle()
        val backupReminderSnoozeUntil by viewModel.backupReminderSnoozeUntilEpochMs.collectAsStateWithLifecycle()
        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
        val pinnedWalletIds by viewModel.pinnedWalletIds.collectAsStateWithLifecycle()
        val safeToSpendEnabled by viewModel.safeToSpendEnabled.collectAsStateWithLifecycle()
        val safeToSpendIncludeBills by viewModel.safeToSpendIncludeBills.collectAsStateWithLifecycle()
        val safeToSpendBufferPercent by viewModel.safeToSpendBufferPercent.collectAsStateWithLifecycle()
        val zakatAutoSyncAssets by viewModel.zakatAutoSyncAssets.collectAsStateWithLifecycle()
        val rememberLedgerFilters by viewModel.rememberLedgerFilters.collectAsStateWithLifecycle()
        val csvDriftThresholdPercent by viewModel.csvDriftThresholdPercent.collectAsStateWithLifecycle()
        val cornerRadius by viewModel.cornerRadius.collectAsStateWithLifecycle()
        val cardSurfaceStyle by viewModel.cardSurfaceStyle.collectAsStateWithLifecycle()
        val backdropStyle by viewModel.backdropStyle.collectAsStateWithLifecycle()
        val fontPreset by viewModel.fontPreset.collectAsStateWithLifecycle()
        val monoNumerals by viewModel.monoNumerals.collectAsStateWithLifecycle()
        val startupTab by viewModel.startupTab.collectAsStateWithLifecycle()
        val navBarStyle by viewModel.navBarStyle.collectAsStateWithLifecycle()
        val heroCardStyle by viewModel.heroCardStyle.collectAsStateWithLifecycle()
        val greetingStyle by viewModel.greetingStyle.collectAsStateWithLifecycle()
        val hapticStrength by viewModel.hapticStrength.collectAsStateWithLifecycle()
        val confirmSoundsEnabled by viewModel.confirmSoundsEnabled.collectAsStateWithLifecycle()
        val entryWorkflowPrefs by viewModel.entryWorkflowPrefs.collectAsStateWithLifecycle()
        val ledgerRowPrefs by viewModel.ledgerRowPrefs.collectAsStateWithLifecycle()
        val alertCategoryPrefs by viewModel.alertCategoryPrefs.collectAsStateWithLifecycle()
        val zakatDefaults by viewModel.zakatDefaults.collectAsStateWithLifecycle()
        val privacyExtras by viewModel.privacyExtras.collectAsStateWithLifecycle()
        val includePrefsInBackup by viewModel.includePrefsInBackup.collectAsStateWithLifecycle()
        val savedPresets by viewModel.savedCustomizationPresets.collectAsStateWithLifecycle()
        val customThemeOverrides by viewModel.customThemeOverrides.collectAsStateWithLifecycle()
        val navChromeConfig by viewModel.navChromeConfig.collectAsStateWithLifecycle()
        val screenCustomization by viewModel.screenCustomization.collectAsStateWithLifecycle()
        val homeLayoutConfig by viewModel.homeLayoutConfig.collectAsStateWithLifecycle()
        val dismissedAlertCount by viewModel.dismissedAlertCount.collectAsStateWithLifecycle()

        SettingsScreen(
            accounts = accountsWithBalances,
            categories = allCategories,
            recurringRules = recurringRules,
            themeMode = themeMode,
            amoledMode = amoledMode,
            accentPreset = accentPreset,
            useWallpaperColors = useWallpaperColors,
            reduceMotion = reduceMotion,
            reduceTransparency = reduceTransparency,
            appLanguage = appLanguage,
            glassIntensity = glassIntensity,
            uiDensity = uiDensity,
            fontScalePreset = fontScalePreset,
            moneyFormat = moneyFormat,
            datePrefs = datePrefs,
            budgetCycleStartDay = budgetCycleStartDay,
            keypadPreset = keypadPreset,
            homeQuickActions = homeQuickActions,
            maskedWalletIds = maskedWalletIds,
            quietHoursPreset = quietHoursPreset,
            quietHoursBypassPrayer = quietHoursBypassPrayer,
            safeToSpendEnabled = safeToSpendEnabled,
            safeToSpendIncludeBills = safeToSpendIncludeBills,
            safeToSpendBufferPercent = safeToSpendBufferPercent,
            zakatAutoSyncAssets = zakatAutoSyncAssets,
            rememberLedgerFilters = rememberLedgerFilters,
            csvDriftThresholdPercent = csvDriftThresholdPercent,
            onSafeToSpendEnabledChange = { viewModel.setSafeToSpendEnabled(it) },
            onSafeToSpendIncludeBillsChange = { viewModel.setSafeToSpendIncludeBills(it) },
            onSafeToSpendBufferPercentChange = { viewModel.setSafeToSpendBufferPercent(it) },
            onZakatAutoSyncAssetsChange = { viewModel.setZakatAutoSyncAssets(it) },
            onRememberLedgerFiltersChange = { viewModel.setRememberLedgerFilters(it) },
            onCsvDriftThresholdChange = { viewModel.setCsvDriftThresholdPercent(it) },
            onThemeModeChange = { viewModel.setThemeMode(it) },
            onAmoledModeChange = { viewModel.setAmoledMode(it) },
            onAccentPresetChange = { viewModel.setAccentPreset(it) },
            onUseWallpaperColorsChange = { viewModel.setUseWallpaperColors(it) },
            onReduceMotionChange = { viewModel.setReduceMotion(it) },
            onReduceTransparencyChange = { viewModel.setReduceTransparency(it) },
            onAppLanguageChange = { viewModel.setAppLanguage(it) },
            onGlassIntensityChange = { viewModel.setGlassIntensity(it) },
            onUiDensityChange = { viewModel.setUiDensity(it) },
            onFontScalePresetChange = { viewModel.setFontScalePreset(it) },
            onMoneyFormatChange = { viewModel.setMoneyFormatConfig(it) },
            onDatePrefsChange = { viewModel.setDateDisplayPrefs(it) },
            onBudgetCycleStartDayChange = { viewModel.setBudgetCycleStartDay(it) },
            onKeypadPresetChange = { viewModel.setKeypadPreset(it) },
            onHomeQuickActionsChange = { viewModel.setHomeQuickActions(it) },
            onToggleMaskedWallet = { viewModel.toggleMaskedWallet(it) },
            onQuietHoursChange = { viewModel.setQuietHoursPreset(it) },
            onQuietHoursBypassPrayerChange = { viewModel.setQuietHoursBypassPrayer(it) },
            cornerRadius = cornerRadius,
            cardSurfaceStyle = cardSurfaceStyle,
            backdropStyle = backdropStyle,
            fontPreset = fontPreset,
            monoNumerals = monoNumerals,
            startupTab = startupTab,
            navBarStyle = navBarStyle,
            heroCardStyle = heroCardStyle,
            greetingStyle = greetingStyle,
            hapticStrength = hapticStrength,
            confirmSoundsEnabled = confirmSoundsEnabled,
            entryWorkflowPrefs = entryWorkflowPrefs,
            ledgerRowPrefs = ledgerRowPrefs,
            alertCategoryPrefs = alertCategoryPrefs,
            zakatDefaults = zakatDefaults,
            privacyExtras = privacyExtras,
            includePrefsInBackup = includePrefsInBackup,
            savedCustomizationPresets = savedPresets,
            homeLayoutConfig = homeLayoutConfig,
            dismissedAlertCount = dismissedAlertCount,
            onCornerRadiusChange = { viewModel.setCornerRadius(it) },
            onCardSurfaceStyleChange = { viewModel.setCardSurfaceStyle(it) },
            onBackdropStyleChange = { viewModel.setBackdropStyle(it) },
            onFontPresetChange = { viewModel.setFontPreset(it) },
            onMonoNumeralsChange = { viewModel.setMonoNumerals(it) },
            onStartupTabChange = { viewModel.setStartupTab(it) },
            onNavBarStyleChange = { viewModel.setNavBarStyle(it) },
            onHeroCardStyleChange = { viewModel.setHeroCardStyle(it) },
            onGreetingStyleChange = { viewModel.setGreetingStyle(it) },
            onHapticStrengthChange = { viewModel.setHapticStrength(it) },
            onConfirmSoundsChange = { viewModel.setConfirmSoundsEnabled(it) },
            onEntryWorkflowChange = { viewModel.setEntryWorkflowPrefs(it) },
            onLedgerRowPrefsChange = { viewModel.setLedgerRowPrefs(it) },
            onAlertCategoryPrefsChange = { viewModel.setAlertCategoryPrefs(it) },
            onZakatDefaultsChange = { viewModel.setZakatDefaults(it) },
            onPrivacyExtrasChange = { viewModel.setPrivacyExtras(it) },
            onIncludePrefsInBackupChange = { viewModel.setIncludePrefsInBackup(it) },
            onSaveCurrentPreset = { viewModel.saveCurrentAsPreset(it) },
            onDeletePreset = { viewModel.deleteSavedPreset(it) },
            onExportPresetJson = { viewModel.exportCustomizationPresetJson() },
            onImportPresetJson = { viewModel.importCustomizationPresetJson(it) },
            onApplyPresetPayload = { viewModel.applyCustomizationPayload(it) },
            onResetAllCustomizations = { viewModel.resetAllCustomizations() },
            customThemeOverrides = customThemeOverrides,
            navChromeConfig = navChromeConfig,
            screenCustomization = screenCustomization,
            onCustomThemeOverridesChange = { viewModel.setCustomThemeOverrides(it) },
            onNavChromeConfigChange = { viewModel.setNavChromeConfig(it) },
            onScreenCustomizationChange = { viewModel.setScreenCustomization(it) },
            onUpdateHomeLayoutConfig = { viewModel.updateHomeLayoutConfig(it) },
            onResetHomeLayoutConfig = { viewModel.resetHomeLayoutConfig() },
            onResetDismissedAlerts = { viewModel.resetDismissedAlerts() },
            onAddAccount = { name, type, opening, color, allowOverdraft ->
                viewModel.addAccount(name, type, opening, color, allowOverdraft)
            },
            onUpdateAccount = { viewModel.updateAccount(it) },
            onAddCategory = { name, type, icon, color, limit ->
                viewModel.addCategory(name, type, icon, color, limit)
            },
            onUpdateCategory = { viewModel.updateCategory(it) },
            onAddRecurringRule = { title, type, amount, accId, catId, freq, start, note ->
                viewModel.addRecurringRule(title, type, amount, accId, catId, freq, start, note)
            },
            onDeleteRecurringRule = { viewModel.deleteRecurringRule(it) },
            onUpdateRecurringRule = { viewModel.updateRecurringRule(it) },
            onToggleRecurringRuleActive = { viewModel.toggleRecurringRuleActive(it) },
            onExportEncryptedBackup = { passphrase -> viewModel.createEncryptedBackup(passphrase) },
            onVerifyEncryptedBackup = { bytes, passphrase -> viewModel.verifyEncryptedBackup(bytes, passphrase) },
            onRestoreEncryptedBackup = { bytes, passphrase -> viewModel.restoreEncryptedBackup(bytes, passphrase) },
            onExportJson = { viewModel.exportJsonFile() },
            onVerifyJson = { viewModel.verifyBackupJson(it) },
            onRestoreJson = { viewModel.restoreDataFromJson(it) },
            lastBackupEpochMs = lastBackupEpochMs,
            backupReminderSnoozeUntilEpochMs = backupReminderSnoozeUntil,
            onSnoozeBackupReminder = { viewModel.snoozeBackupReminderUntil(it) },
            allTransactions = transactions,
            onGenerateStatement = { period, filtered, fmt, scopedAccountId ->
                viewModel.exportStatement(period, filtered, fmt, scopedAccountId)
            },
            onNavigateToPrayerSettings = { navController.navigate(NavScreen.PrayerSettings.route) },
            onNavigateToWidgets = { navController.navigate(NavScreen.Widgets.route) },
            onNavigateToDiagnostics = { navController.navigate(NavScreen.Diagnostics.route) },
            onNavigateToRecurringRules = { navController.navigate(NavScreen.RecurringRules.createRoute()) },
            onReconcileAccount = { accId, diff, note -> viewModel.reconcileAccount(accId, diff, note) },
            pinnedWalletIds = pinnedWalletIds,
            openBackupOnStart = openBackupArg,
            onBackupShortcutHandled = {
                backStackEntry.arguments?.putBoolean("openBackup", false)
            },
            onError = { viewModel.reportError(it) }
        )
    }
}
