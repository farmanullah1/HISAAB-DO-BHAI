package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.MainActivity
import com.example.R
import com.example.core.finance.SmartAlertTarget
import com.example.data.model.DebtDirection
import com.example.data.model.TransactionType
import com.example.ui.components.GlobalErrorBanner
import com.example.ui.navigation.AdaptiveScaffold
import com.example.ui.navigation.NavItem
import com.example.ui.navigation.NavScreen
import com.example.ui.screens.AddKarzScreen
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.BillSplitterScreen
import com.example.ui.screens.DebtDetailScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.KametiScreen
import com.example.ui.screens.KarzScreen
import com.example.ui.screens.NeedsScreen
import com.example.ui.screens.NetWorthScreen
import com.example.ui.screens.PlansHubScreen
import com.example.ui.screens.QuickCalculatorScreen
import com.example.ui.screens.SavingsGoalsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpendingInsightsScreen
import com.example.ui.screens.ZakatScreen
import com.example.ui.screens.home.RedesignedHomeScreen
import com.example.ui.security.BiometricLockScreen
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.viewmodel.HisaabViewModel

@Composable
fun HisaabApp(
    viewModel: HisaabViewModel = viewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val totalBalancePaisa by viewModel.totalBalancePaisa.collectAsStateWithLifecycle()
    val remainingBalancePaisa by viewModel.remainingBalancePaisa.collectAsStateWithLifecycle()
    val accountsWithBalances by viewModel.accountsWithBalances.collectAsStateWithLifecycle()
    val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
    val activeNeeds by viewModel.activeNeeds.collectAsStateWithLifecycle()
    val doneNeeds by viewModel.doneNeeds.collectAsStateWithLifecycle()
    val pendingRecurring by viewModel.pendingRecurringItems.collectAsStateWithLifecycle()
    val budgetProgressList by viewModel.budgetProgressList.collectAsStateWithLifecycle()
    val categorySpendingList by viewModel.categorySpendingList.collectAsStateWithLifecycle()
    val recurringRules by viewModel.recurringRules.collectAsStateWithLifecycle()
    val debts by viewModel.debts.collectAsStateWithLifecycle()
    val karzSummary by viewModel.karzSummary.collectAsStateWithLifecycle()
    val kametis by viewModel.allKametis.collectAsStateWithLifecycle()
    val topTemplates by viewModel.topTemplates.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val homeLayoutConfig by viewModel.homeLayoutConfig.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val netWorthSnapshot by viewModel.netWorthSnapshot.collectAsStateWithLifecycle()
    val smartAlerts by viewModel.smartAlerts.collectAsStateWithLifecycle()

    val privacyMode by viewModel.privacyMode.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val amoledMode by viewModel.amoledMode.collectAsStateWithLifecycle()
    val accentPreset by viewModel.accentPreset.collectAsStateWithLifecycle()
    val useWallpaperColors by viewModel.useWallpaperColors.collectAsStateWithLifecycle()
    val reduceMotion by viewModel.reduceMotion.collectAsStateWithLifecycle()
    val isLocked by viewModel.securityManager.isLocked.collectAsStateWithLifecycle()

    val prayerViewModel: com.example.ui.prayer.PrayerViewModel = viewModel()
    val prayerState by prayerViewModel.state.collectAsStateWithLifecycle()
    val nextPrayerUi = (prayerState as? com.example.ui.viewmodel.UiState.Content)?.data?.nextEventUi

    val context = androidx.compose.ui.platform.LocalContext.current
    val db = remember { com.example.data.database.HisaabDatabase.getInstance(context) }
    val dueRepository = remember { com.example.data.repository.DueRepository(db.dao()) }
    val prefs = remember { context.getSharedPreferences("hisaab_prefs", android.content.Context.MODE_PRIVATE) }
    var isOnboardingDone by remember { mutableStateOf(prefs.getBoolean("onboarding_completed", false)) }

    val pendingDeepLink by MainActivity.pendingDeepLink.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        runCatching { com.example.widget.HisaabWidgets.ensurePeriodic(context) }
        runCatching { com.example.core.finance.android.FinanceReminderScheduler.ensureChannel(context) }
    }

    LaunchedEffect(isLocked, pendingDeepLink) {
        if (!isLocked) {
            val link = pendingDeepLink ?: return@LaunchedEffect
            MainActivity.pendingDeepLink.value = null
            when {
                link.startsWith("hisaab://home") -> navController.navigate(NavScreen.Home.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
                link.startsWith("hisaab://add") -> navController.navigate(NavScreen.Add.createRoute())
                link.startsWith("hisaab://karz") -> navController.navigate(NavScreen.Karz.route)
                link.startsWith("hisaab://prayer/settings") -> navController.navigate(NavScreen.PrayerSettings.route)
                link.startsWith("hisaab://prayer") -> navController.navigate(NavScreen.Prayer.route)
                link.startsWith("hisaab://plans") -> navController.navigate(NavScreen.Plans.route)
                link.startsWith("hisaab://goals") -> navController.navigate(NavScreen.Goals.route)
                link.startsWith("hisaab://search") -> navController.navigate(NavScreen.Search.route)
                link.startsWith("hisaab://needs") -> navController.navigate(NavScreen.Needs.route)
                link.startsWith("hisaab://dues") -> navController.navigate(NavScreen.Dues.route)
                link.startsWith("hisaab://ledger") -> navController.navigate(NavScreen.Ledger.route)
                link.startsWith("hisaab://widgets") -> navController.navigate(NavScreen.Widgets.route)
                link.startsWith("hisaab://diagnostics") -> navController.navigate(NavScreen.Diagnostics.route)
                link.startsWith("hisaab://networth") -> navController.navigate(NavScreen.NetWorth.route)
                link.startsWith("hisaab://splitter") -> navController.navigate(NavScreen.BillSplitter.route)
                link.startsWith("hisaab://insights") -> navController.navigate(NavScreen.Insights.route)
                link.startsWith("hisaab://calculators") -> navController.navigate(NavScreen.Calculators.route)
                link.startsWith("hisaab://settings") -> navController.navigate(NavScreen.Settings.route)
            }
        }
    }

    val navItems = remember {
        listOf(
            NavItem(
                route = NavScreen.Home.route,
                label = R.string.nav_home,
                icon = HisaabIcons.Home,
                selectedIcon = HisaabIcons.Home
            ),
            NavItem(
                route = NavScreen.Karz.route,
                label = R.string.nav_karz,
                icon = HisaabIcons.Karz,
                selectedIcon = HisaabIcons.Karz
            ),
            NavItem(
                route = NavScreen.Plans.route,
                label = R.string.nav_plans,
                icon = HisaabIcons.Plans,
                selectedIcon = HisaabIcons.Plans
            ),
            NavItem(
                route = NavScreen.Settings.route,
                label = R.string.nav_settings,
                icon = HisaabIcons.Settings,
                selectedIcon = HisaabIcons.Settings
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isOnboardingDone) {
            com.example.ui.screens.OnboardingScreen(
                onFinished = { isOnboardingDone = true },
                onCreateAccount = { name, type, opening ->
                    viewModel.addAccount(name, type, opening, "#7C9A6B")
                }
            )
        } else if (isLocked) {
            BiometricLockScreen(
                securityManager = viewModel.securityManager,
                onUnlocked = { viewModel.securityManager.unlock() }
            )
        } else {
            val showNavigationChrome = NavScreen.isTopLevelRoute(currentRoute)
            val appColors = HisaabTheme.colors
            AdaptiveScaffold(
                items = navItems,
                currentRoute = currentRoute,
                showNavigationChrome = showNavigationChrome,
                onNavigate = { route ->
                    if (currentRoute != route) {
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                fab = {
                    if (currentRoute == NavScreen.Home.route) {
                        FloatingActionButton(
                            onClick = { navController.navigate(NavScreen.Add.createRoute()) },
                            containerColor = appColors.primary,
                            contentColor = appColors.onPrimary,
                            modifier = Modifier.testTag("home_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add transaction"
                            )
                        }
                    }
                }
            ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = NavScreen.Home.route,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(NavScreen.Home.route) {
                            val hijri = remember {
                                try {
                                    com.example.core.prayer.HijriFormatter.format(java.time.LocalDate.now(), 0)
                                } catch (e: Exception) {
                                    ""
                                }
                            }
                            val gregorian = remember {
                                java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault()).format(java.util.Date())
                            }
                            var selectedAccountId by remember { mutableStateOf<Long?>(null) }

                            RedesignedHomeScreen(
                                totalBalancePaisa = totalBalancePaisa,
                                remainingBalancePaisa = remainingBalancePaisa,
                                incomeMonthPaisa = monthlySummary.incomePaisa,
                                spentMonthPaisa = monthlySummary.expensePaisa,
                                accounts = accountsWithBalances,
                                selectedAccountId = selectedAccountId,
                                onAccountSelected = { selectedAccountId = it },
                                monthlySummary = monthlySummary,
                                transactions = transactions,
                                pendingRecurring = pendingRecurring,
                                activeNeeds = activeNeeds,
                                budgets = budgetProgressList,
                                categorySpending = categorySpendingList,
                                savingsGoals = savingsGoals,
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
                                        SmartAlertTarget.LEDGER -> navController.navigate(NavScreen.Ledger.route)
                                        SmartAlertTarget.GOALS -> navController.navigate(NavScreen.Goals.route)
                                    }
                                },
                                onDismissAlert = { viewModel.dismissSmartAlert(it) },
                                homeSections = homeLayoutConfig,
                                onUpdateHomeSections = { viewModel.updateHomeLayoutConfig(it) },
                                onResetHomeSections = { viewModel.resetHomeLayoutConfig() },
                                privacyMode = privacyMode,
                                onTogglePrivacy = { viewModel.setPrivacyMode(!privacyMode) },
                                nextPrayerUi = nextPrayerUi,
                                gregorianDate = gregorian,
                                hijriDate = hijri,
                                onNavigateToPrayer = { navController.navigate(NavScreen.Prayer.route) },
                                onNavigateToExpense = { navController.navigate(NavScreen.Add.createRoute(TransactionType.EXPENSE)) },
                                onNavigateToIncome = { navController.navigate(NavScreen.Add.createRoute(TransactionType.INCOME)) },
                                onNavigateToTransfer = { navController.navigate(NavScreen.Add.createRoute(TransactionType.TRANSFER)) },
                                onNavigateToKarz = { navController.navigate(NavScreen.Karz.route) },
                                onNavigateToGoals = { navController.navigate(NavScreen.Goals.route) },
                                onNavigateToNetWorth = { navController.navigate(NavScreen.NetWorth.route) },
                                onNavigateToInsights = { navController.navigate(NavScreen.Insights.route) },
                                onNavigateToSearch = { navController.navigate(NavScreen.Search.route) },
                                onConfirmRecurring = { viewModel.confirmRecurringPayment(it) },
                                onOpenCalendar = { navController.navigate(NavScreen.Dues.route) },
                                onViewAllNeeds = { navController.navigate(NavScreen.Needs.route) },
                                onViewAllTransactions = { navController.navigate(NavScreen.Ledger.route) },
                                onTransactionClick = { txId -> navController.navigate("transaction_detail/$txId") }
                            )
                        }

                        composable(NavScreen.Search.route) {
                            GlobalSearchScreen(
                                transactions = transactions,
                                debts = debts,
                                kametis = kametis,
                                needs = activeNeeds,
                                privacyMode = privacyMode,
                                onNavigateBack = { navController.popBackStack() },
                                onTransactionClick = { txId -> navController.navigate("transaction_detail/$txId") },
                                onDebtClick = { debtId -> navController.navigate("debt_detail/$debtId") },
                                onKametiClick = { navController.navigate(NavScreen.Kameti.route) },
                                onNeedClick = { navController.navigate(NavScreen.Needs.route) }
                            )
                        }

                        composable(NavScreen.Goals.route) {
                            SavingsGoalsScreen(
                                viewModel = viewModel,
                                privacyMode = privacyMode,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(NavScreen.Karz.route) {
                            KarzScreen(
                                summary = karzSummary,
                                debts = debts,
                                privacyMode = privacyMode,
                                onNavigateToAddGave = {
                                    navController.navigate("add_karz/I_GAVE")
                                },
                                onNavigateToAddTook = {
                                    navController.navigate("add_karz/I_TOOK")
                                },
                                onDebtSelected = { debtId ->
                                    navController.navigate("debt_detail/$debtId")
                                }
                            )
                        }

                        composable("add_karz/{direction}") { backStackEntry ->
                            val directionStr = backStackEntry.arguments?.getString("direction") ?: "I_GAVE"
                            val dir = if (directionStr == "I_TOOK") DebtDirection.I_TOOK else DebtDirection.I_GAVE
                            AddKarzScreen(
                                initialDirection = dir,
                                accounts = activeAccounts,
                                onSaveDebt = { person, direction, amount, date, due, desc, phone, notes, accId, trackCash ->
                                    viewModel.createDebt(person, direction, amount, date, due, desc, phone, notes, accId, trackCash) {
                                        navController.popBackStack()
                                    }
                                },
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable("debt_detail/{debtId}") { backStackEntry ->
                            val debtId = backStackEntry.arguments?.getString("debtId")?.toLongOrNull() ?: 0L
                            val debtDetailsFlow = remember(debtId) { viewModel.getDebtDetails(debtId) }
                            val debtDetails by debtDetailsFlow.collectAsStateWithLifecycle(initialValue = null)
                            val installmentsFlow = remember(debtId) { viewModel.getInstallmentsForDebt(debtId) }
                            val installments by installmentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

                            DebtDetailScreen(
                                debtDetails = debtDetails,
                                accounts = activeAccounts,
                                privacyMode = privacyMode,
                                installments = installments,
                                onSplitInstallments = { id, count, isWeekly, firstDue ->
                                    viewModel.splitDebtIntoInstallments(id, count, isWeekly, firstDue)
                                },
                                onPayInstallment = { inst, amount, accId, trackCash, note ->
                                    viewModel.recordKarzInstallmentPayment(inst, amount, accId, trackCash, System.currentTimeMillis(), note)
                                },
                                onRecordRepayment = { id, amount, date, accId, trackCash, note ->
                                    viewModel.recordDebtRepayment(id, amount, date, accId, trackCash, note)
                                },
                                onRecordAdvance = { id, amount, date, accId, trackCash, note ->
                                    viewModel.recordAdditionalAdvance(id, amount, date, accId, trackCash, note)
                                },
                                onSettleWithAdjustment = { id, reason ->
                                    viewModel.settleDebtWithAdjustment(id, reason)
                                },
                                onChangeDueDate = { id, newDue ->
                                    viewModel.updateDebtDueDate(id, newDue)
                                },
                                onDeleteDebt = { id ->
                                    viewModel.deleteDebt(id) {
                                        navController.popBackStack()
                                    }
                                },
                                onError = { viewModel.reportError(it) },
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = NavScreen.Add.routePattern,
                            arguments = listOf(
                                navArgument("type") {
                                    type = NavType.StringType
                                    defaultValue = TransactionType.EXPENSE.name
                                },
                                navArgument("editTxId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                }
                            )
                        ) { backStackEntry ->
                            val typeStr = backStackEntry.arguments?.getString("type") ?: TransactionType.EXPENSE.name
                            val initialType = runCatching { TransactionType.valueOf(typeStr) }.getOrDefault(TransactionType.EXPENSE)
                            val editTxId = backStackEntry.arguments?.getLong("editTxId") ?: -1L
                            val editingTx = remember(transactions, editTxId) {
                                if (editTxId > 0L) transactions.find { it.transaction.id == editTxId }?.transaction else null
                            }

                            AddTransactionScreen(
                                accounts = activeAccounts,
                                expenseCategories = expenseCategories,
                                incomeCategories = incomeCategories,
                                initialType = initialType,
                                editingTransaction = editingTx,
                                templates = topTemplates,
                                onUseTemplate = { viewModel.markTemplateUsed(it) },
                                onSaveTemplate = { label, type, amount, accId, catId, note ->
                                    viewModel.saveTemplate(label, type, amount, accId, catId, note)
                                },
                                onArchiveTemplate = { viewModel.archiveTemplate(it) },
                                onSaveExpense = { amount, fromAcc, cat, note, date, receipt ->
                                    viewModel.recordExpense(amount, fromAcc, cat, note, date, receipt)
                                },
                                onSaveIncome = { amount, toAcc, cat, note, date, receipt ->
                                    viewModel.recordIncome(amount, toAcc, cat, note, date, receipt)
                                },
                                onSaveTransfer = { amount, fromAcc, toAcc, note, date ->
                                    viewModel.recordTransfer(amount, fromAcc, toAcc, note, date)
                                },
                                onUpdateTransaction = { txId, type, amount, fromAcc, toAcc, catId, note, date, receipt ->
                                    viewModel.updateTransaction(txId, type, amount, fromAcc, toAcc, catId, note, date, receipt)
                                },
                                onSaveReceiptImage = { uri ->
                                    viewModel.saveReceiptImage(uri)
                                },
                                onTransactionSaved = {
                                    if (editingTx != null) {
                                        navController.popBackStack()
                                    } else {
                                        navController.navigate(NavScreen.Home.route) {
                                            popUpTo(NavScreen.Home.route) { inclusive = true }
                                        }
                                    }
                                },
                                onNavigateBack = { navController.popBackStack() },
                                onError = { viewModel.reportError(it) }
                            )
                        }

                        composable(NavScreen.Plans.route) {
                            PlansHubScreen(
                                viewModel = viewModel,
                                privacyMode = privacyMode,
                                onNavigateToGoals = { navController.navigate(NavScreen.Goals.route) },
                                onNavigateToNetWorth = { navController.navigate(NavScreen.NetWorth.route) },
                                onNavigateToBillSplitter = { navController.navigate(NavScreen.BillSplitter.route) },
                                onNavigateToInsights = { navController.navigate(NavScreen.Insights.route) },
                                onNavigateToCalculators = { navController.navigate(NavScreen.Calculators.route) },
                                onNavigateToKameti = { navController.navigate(NavScreen.Kameti.route) },
                                onNavigateToZakat = { navController.navigate(NavScreen.Zakat.route) },
                                onNavigateToNeeds = { navController.navigate(NavScreen.Needs.route) },
                                onNavigateToPrayer = { navController.navigate(NavScreen.Prayer.route) },
                                onNavigateToDues = { navController.navigate(NavScreen.Dues.route) },
                                onNavigateToSearch = { navController.navigate(NavScreen.Search.route) },
                                onNavigateToDiagnostics = { navController.navigate(NavScreen.Diagnostics.route) },
                                onError = { viewModel.reportError(it) }
                            )
                        }

                        composable(NavScreen.Insights.route) {
                            SpendingInsightsScreen(
                                transactions = transactions,
                                privacyMode = privacyMode,
                                onNavigateBack = { navController.popBackStack() },
                                onOpenLedger = { navController.navigate(NavScreen.Ledger.route) }
                            )
                        }

                        composable(NavScreen.Calculators.route) {
                            QuickCalculatorScreen(
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(NavScreen.NetWorth.route) {
                            NetWorthScreen(
                                snapshot = netWorthSnapshot,
                                privacyMode = privacyMode,
                                onNavigateBack = { navController.popBackStack() },
                                onOpenGoals = { navController.navigate(NavScreen.Goals.route) },
                                onOpenDebts = { navController.navigate(NavScreen.Karz.route) }
                            )
                        }

                        composable(NavScreen.BillSplitter.route) {
                            BillSplitterScreen(
                                accounts = activeAccounts,
                                expenseCategories = expenseCategories,
                                onSaveSplit = { title, shares, logMyShare, accountId, categoryId ->
                                    viewModel.recordBillSplit(
                                        title = title,
                                        shares = shares,
                                        logMyShareAsExpense = logMyShare,
                                        accountId = accountId,
                                        categoryId = categoryId
                                    ) {
                                        navController.popBackStack()
                                    }
                                },
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(NavScreen.Kameti.route) {
                            KametiScreen(
                                viewModel = viewModel,
                                accounts = activeAccounts,
                                privacyMode = privacyMode,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(NavScreen.Zakat.route) {
                            ZakatScreen(
                                viewModel = viewModel,
                                accounts = activeAccounts,
                                privacyMode = privacyMode,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(NavScreen.Needs.route) {
                            NeedsScreen(
                                activeNeeds = activeNeeds,
                                doneNeeds = doneNeeds,
                                onNavigateBack = { navController.popBackStack() },
                                onAddNeed = { name, price, where, url, note ->
                                    viewModel.addNeed(name, price, where, url, note)
                                },
                                onUpdateNeed = { viewModel.updateNeed(it) },
                                onToggleDone = { viewModel.toggleNeedDone(it) },
                                onDeleteNeed = { viewModel.deleteNeed(it) },
                                onUndoDeleteNeed = { viewModel.undoDeleteNeed() },
                                onClearAllDone = { viewModel.clearAllDoneNeeds() },
                                accounts = activeAccounts,
                                onBuyNeed = { need, accountId, actualAmountPaisa ->
                                    viewModel.buyNeed(need, accountId, actualAmountPaisa)
                                },
                                onError = { viewModel.reportError(it) }
                            )
                        }

                        composable(NavScreen.Prayer.route) {
                            com.example.ui.prayer.PrayerScreen(
                                viewModel = prayerViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onOpenSettings = { navController.navigate(NavScreen.PrayerSettings.route) }
                            )
                        }

                        composable(NavScreen.PrayerSettings.route) {
                            com.example.ui.prayer.PrayerSettingsScreen(
                                viewModel = prayerViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onError = { viewModel.reportError(it) }
                            )
                        }

                        composable(NavScreen.Ledger.route) {
                            val accounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
                            com.example.ui.screens.LedgerScreen(
                                transactions = transactions,
                                privacyMode = privacyMode,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToAdd = { navController.navigate(NavScreen.Add.createRoute()) },
                                onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                onUndoDelete = { viewModel.undoDeleteTransaction() },
                                onEditTransaction = { txId ->
                                    navController.navigate(NavScreen.Add.createRoute(editTxId = txId))
                                },
                                onSaveAsTemplate = { label, item ->
                                    val tx = item.transaction
                                    val accId = if (tx.type == TransactionType.INCOME) tx.toAccountId else tx.fromAccountId
                                    viewModel.saveTemplate(label, tx.type, tx.amountPaisa, accId, tx.categoryId, tx.note)
                                },
                                onGenerateStatement = { period, filtered, format ->
                                    viewModel.exportStatement(period, filtered, format)
                                },
                                accounts = accounts,
                                checkDuplicateFingerprint = { viewModel.hasImportFingerprint(it) },
                                onImportBankTransaction = { type, amountPaisa, accountId, note, dateEpochMs, fingerprint ->
                                    viewModel.importBankTransaction(type, amountPaisa, accountId, note, dateEpochMs, fingerprint)
                                },
                                onError = { viewModel.reportError(it) }
                            )
                        }

                        composable("transaction_detail/{txId}") { backStackEntry ->
                            val txId = backStackEntry.arguments?.getString("txId")?.toLongOrNull() ?: 0L
                            val item = remember(transactions, txId) { transactions.find { it.transaction.id == txId } }
                            com.example.ui.screens.TransactionDetailScreen(
                                item = item,
                                onNavigateBack = { navController.popBackStack() },
                                onDelete = { viewModel.deleteTransaction(it) },
                                onUndoDelete = { viewModel.undoDeleteTransaction() },
                                onEdit = { id ->
                                    navController.navigate(NavScreen.Add.createRoute(editTxId = id))
                                },
                                onSaveAsTemplate = { label, txItem ->
                                    val tx = txItem.transaction
                                    val accId = if (tx.type == TransactionType.INCOME) tx.toAccountId else tx.fromAccountId
                                    viewModel.saveTemplate(label, tx.type, tx.amountPaisa, accId, tx.categoryId, tx.note)
                                },
                                onError = { viewModel.reportError(it) }
                            )
                        }

                        composable(NavScreen.Dues.route) {
                            com.example.ui.screens.DuesCalendarScreen(
                                dueRepository = dueRepository,
                                onNavigateBack = { navController.popBackStack() },
                                onOpenSource = { dueItem ->
                                    when (dueItem.sourceType) {
                                        "DEBT" -> navController.navigate("debt_detail/${dueItem.sourceId}")
                                        "KARZ_INSTALLMENT" -> navController.navigate(NavScreen.Karz.route)
                                        "RECURRING_OCCURRENCE" -> navController.navigate(NavScreen.Settings.route)
                                        else -> navController.navigate(NavScreen.Home.route)
                                    }
                                },
                                onError = { viewModel.reportError(it) }
                            )
                        }

                        composable(NavScreen.Diagnostics.route) {
                            com.example.ui.screens.DiagnosticsScreen(
                                dao = db.dao(),
                                onNavigateBack = { navController.popBackStack() },
                                onError = { viewModel.reportError(it) }
                            )
                        }

                        composable(NavScreen.Widgets.route) {
                            com.example.ui.screens.WidgetsSettingsScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onError = { viewModel.reportError(it) }
                            )
                        }

                        composable(NavScreen.Settings.route) {
                            SettingsScreen(
                                accounts = accountsWithBalances,
                                categories = allCategories,
                                recurringRules = recurringRules,
                                themeMode = themeMode,
                                amoledMode = amoledMode,
                                accentPreset = accentPreset,
                                useWallpaperColors = useWallpaperColors,
                                reduceMotion = reduceMotion,
                                onThemeModeChange = { viewModel.setThemeMode(it) },
                                onAmoledModeChange = { viewModel.setAmoledMode(it) },
                                onAccentPresetChange = { viewModel.setAccentPreset(it) },
                                onUseWallpaperColorsChange = { viewModel.setUseWallpaperColors(it) },
                                onReduceMotionChange = { viewModel.setReduceMotion(it) },
                                onAddAccount = { name, type, opening, color ->
                                    viewModel.addAccount(name, type, opening, color)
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
                                onExportEncryptedBackup = { passphrase -> viewModel.createEncryptedBackup(passphrase) },
                                onRestoreEncryptedBackup = { bytes, passphrase -> viewModel.restoreEncryptedBackup(bytes, passphrase) },
                                onExportJson = { viewModel.exportJsonFile() },
                                onRestoreJson = { viewModel.restoreDataFromJson(it) },
                                allTransactions = transactions,
                                onGenerateStatement = { period, filtered, fmt ->
                                    viewModel.exportStatement(period, filtered, fmt)
                                },
                                onNavigateToPrayerSettings = { navController.navigate(NavScreen.PrayerSettings.route) },
                                onNavigateToWidgets = { navController.navigate(NavScreen.Widgets.route) },
                                onNavigateToDiagnostics = { navController.navigate(NavScreen.Diagnostics.route) },
                                onReconcileAccount = { accId, diff, note ->
                                    viewModel.reconcileAccount(accId, diff, note)
                                },
                                onError = { viewModel.reportError(it) }
                            )
                        }
                    }
                }
            }
        }
        }

        GlobalErrorBanner(
            banner = bannerMessage,
            onRetry = { viewModel.retryBannerAction() },
            onDismiss = { viewModel.dismissBanner() },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
