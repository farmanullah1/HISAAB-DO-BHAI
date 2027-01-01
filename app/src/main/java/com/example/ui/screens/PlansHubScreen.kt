package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.money.PkrFormatter
import com.example.data.model.TransactionType
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassFilterRow
import com.example.ui.components.GlassIconMedallion
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.IslamicGeometricLattice
import com.example.ui.components.StatementExportDialog
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.WindowClass
import com.example.ui.theme.rememberWindowClass
import com.example.ui.viewmodel.HisaabViewModel
import kotlinx.coroutines.launch

enum class PlanCategory(val title: String) {
    FINANCIAL_OVERVIEW("Financial Overview"),
    PLANNING_BUDGETS("Planning & Budgets"),
    PAYMENTS_SHARING("Payments & Sharing"),
    COMMUNITY_ISLAMIC("Community & Islamic Finance"),
    PRAYER_DAILY("Prayer & Daily")
}

object PlanRouteKeys {
    const val NET_WORTH = "net_worth"
    const val INSIGHTS = "insights"
    const val EXPORT = "export"
    const val GOALS = "goals"
    const val NEEDS = "needs"
    const val DUES = "dues"
    const val BILL_SPLITTER = "bill_splitter"
    const val CALCULATORS = "calculators"
    const val KAMETI = "kameti"
    const val ZAKAT = "zakat"
    const val PRAYER = "prayer"
    const val FORECAST = "forecast"
    const val RECEIPTS = "receipts"
    const val RAMADAN = "ramadan"
    const val CSV_IMPORT = "csv_import"
    const val SHARE_CARD = "share_card"

    fun labelFor(key: String): String = when (key) {
        NET_WORTH -> "Net Worth"
        INSIGHTS -> "Spending Insights"
        EXPORT -> "Export Statements"
        GOALS -> "Savings Goals"
        NEEDS -> "Wishlist & Needs"
        DUES -> "Dues Calendar"
        BILL_SPLITTER -> "Bill Splitter"
        CALCULATORS -> "Quick Calculators"
        KAMETI -> "Committee Pools"
        ZAKAT -> "Zakat & Nisab"
        PRAYER -> "Prayer Times"
        FORECAST -> "Cashflow Forecast"
        RECEIPTS -> "Receipt Vault"
        RAMADAN -> "Ramadan & Qada"
        CSV_IMPORT -> "Import CSV"
        SHARE_CARD -> "Summary Card"
        else -> key
    }
}

private data class PlanToolItem(
    val key: String,
    val category: PlanCategory,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val iconBg: Color,
    val iconTint: Color,
    val badge: String? = null,
    val testTag: String? = null,
    val onOpen: () -> Unit
)

@Composable
fun PlansHubScreen(
    viewModel: HisaabViewModel,
    privacyMode: Boolean,
    onNavigateToGoals: () -> Unit = {},
    onNavigateToNetWorth: () -> Unit = {},
    onNavigateToBillSplitter: () -> Unit = {},
    onNavigateToInsights: () -> Unit = {},
    onNavigateToCalculators: () -> Unit = {},
    onNavigateToKameti: () -> Unit,
    onNavigateToZakat: () -> Unit,
    onNavigateToNeeds: () -> Unit,
    onNavigateToPrayer: () -> Unit = {},
    onNavigateToDues: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToForecast: () -> Unit = {},
    onNavigateToReceiptVault: () -> Unit = {},
    onNavigateToRamadan: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onNavigateToDiagnostics: () -> Unit = {},
    onNavigateToLedgerUncategorized: () -> Unit = {},
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val windowClass = rememberWindowClass()
    val shortLandscape = com.example.ui.theme.isShortHeight()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val kametis by viewModel.allKametis.collectAsStateWithLifecycle()
    val activeNeeds by viewModel.activeNeeds.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val totalGoalsSaved by viewModel.totalGoalsSavedPaisa.collectAsStateWithLifecycle()
    val netWorthSnapshot by viewModel.netWorthSnapshot.collectAsStateWithLifecycle()
    val smartAlerts by viewModel.smartAlerts.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
    val pinnedRoutes by viewModel.pinnedPlanRoutes.collectAsStateWithLifecycle()
    val recentRoutes by viewModel.recentPlanRoutes.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
    val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
    val categorySpendingList by viewModel.categorySpendingList.collectAsStateWithLifecycle()
    val activeBooks by viewModel.activeLedgerBooks.collectAsStateWithLifecycle()
    val activeLedgerId by viewModel.activeLedgerId.collectAsStateWithLifecycle()
    val csvMappingProfiles by viewModel.csvMappingProfiles.collectAsStateWithLifecycle()
    val recurringRules by viewModel.recurringRules.collectAsStateWithLifecycle()
    val csvDriftThresholdPercent by viewModel.csvDriftThresholdPercent.collectAsStateWithLifecycle()
    val categoryDriftThresholds by viewModel.categoryDriftThresholds.collectAsStateWithLifecycle()
    val autoCategoryRules by viewModel.autoCategoryRules.collectAsStateWithLifecycle()
    val lastDismissedSnapshotPeriod by viewModel.lastDismissedCycleSnapshotPeriod.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val prevMonth = remember { java.time.YearMonth.now().minusMonths(1) }
    val prevPeriodStr = remember(prevMonth) { prevMonth.toString() }
    var prevSnapshotExists by remember(prevPeriodStr) {
        mutableStateOf(
            com.example.core.export.MonthlySnapshotArchive.listSnapshots(context.filesDir)
                .any { it.period == prevPeriodStr }
        )
    }
    val showCycleCloseBanner = !prevSnapshotExists && lastDismissedSnapshotPeriod != prevPeriodStr

    var showExportDialog by remember { mutableStateOf(false) }
    var showCsvImportDialog by remember { mutableStateOf(false) }
    var showShareCardDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pinnedOnlyFilter by remember { mutableStateOf(false) }

    val screenConfig = com.example.ui.theme.LocalScreenCustomization.current
    val columns = when (screenConfig.plansGridLayout) {
        com.example.core.preferences.PlansLayoutPreset.LIST -> when (windowClass) {
            WindowClass.Expanded -> 2
            WindowClass.Medium -> 2
            else -> 1
        }
        com.example.core.preferences.PlansLayoutPreset.GRID_2 -> when (windowClass) {
            WindowClass.Expanded -> 4
            WindowClass.Medium -> 3
            else -> 2
        }
        com.example.core.preferences.PlansLayoutPreset.COMPACT_TILES -> when (windowClass) {
            WindowClass.Expanded -> 5
            WindowClass.Medium -> 4
            else -> 3
        }
    }

    fun openTool(key: String, action: () -> Unit) {
        viewModel.recordPlanVisit(key)
        action()
    }

    val allTools = remember(
        netWorthSnapshot,
        privacyMode,
        savingsGoals,
        totalGoalsSaved,
        kametis,
        activeNeeds,
        colors
    ) {
        listOf(
            PlanToolItem(
                key = PlanRouteKeys.NET_WORTH,
                category = PlanCategory.FINANCIAL_OVERVIEW,
                title = "Net Worth",
                subtitle = if (privacyMode) "Assets vs liabilities" else PkrFormatter.format(netWorthSnapshot.netWorthPaisa),
                keywords = "assets liabilities wealth overview balance",
                icon = Icons.Default.AccountBalance,
                iconBg = colors.income.copy(alpha = 0.14f),
                iconTint = colors.income,
                badge = "Overview",
                testTag = "plan_tile_net_worth",
                onOpen = { openTool(PlanRouteKeys.NET_WORTH, onNavigateToNetWorth) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.INSIGHTS,
                category = PlanCategory.FINANCIAL_OVERVIEW,
                title = "Spending Insights",
                subtitle = "Trends, burn rate & tags",
                keywords = "analytics charts trends spending categories",
                icon = Icons.Default.Insights,
                iconBg = colors.expense.copy(alpha = 0.14f),
                iconTint = colors.expense,
                badge = "Analytics",
                testTag = "plan_tile_insights",
                onOpen = { openTool(PlanRouteKeys.INSIGHTS, onNavigateToInsights) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.EXPORT,
                category = PlanCategory.FINANCIAL_OVERVIEW,
                title = "Export Statements",
                subtitle = "PDF & CSV reports",
                keywords = "pdf csv statement bank report backup",
                icon = Icons.Default.PictureAsPdf,
                iconBg = colors.expense.copy(alpha = 0.12f),
                iconTint = colors.expense,
                badge = "PDF / CSV",
                testTag = "plan_tile_export",
                onOpen = {
                    viewModel.recordPlanVisit(PlanRouteKeys.EXPORT)
                    showExportDialog = true
                }
            ),
            PlanToolItem(
                key = PlanRouteKeys.FORECAST,
                category = PlanCategory.FINANCIAL_OVERVIEW,
                title = "Cashflow Forecast",
                subtitle = "30/60/90d runway & payday",
                keywords = "forecast payday salary runway balance projection",
                icon = Icons.Default.Timeline,
                iconBg = colors.income.copy(alpha = 0.14f),
                iconTint = colors.income,
                badge = "New",
                testTag = "plan_tile_forecast",
                onOpen = { openTool(PlanRouteKeys.FORECAST, onNavigateToForecast) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.CSV_IMPORT,
                category = PlanCategory.FINANCIAL_OVERVIEW,
                title = "Import Bank CSV",
                subtitle = "Offline statement import",
                keywords = "csv bank statement import dedupe upload",
                icon = Icons.Default.UploadFile,
                iconBg = colors.primaryContainer,
                iconTint = colors.primary,
                badge = "CSV",
                testTag = "plan_tile_csv_import",
                onOpen = {
                    viewModel.recordPlanVisit(PlanRouteKeys.CSV_IMPORT)
                    showCsvImportDialog = true
                }
            ),
            PlanToolItem(
                key = PlanRouteKeys.SHARE_CARD,
                category = PlanCategory.FINANCIAL_OVERVIEW,
                title = "Share Summary Card",
                subtitle = "Monthly PNG recap",
                keywords = "share png card summary image recap",
                icon = Icons.Default.Share,
                iconBg = colors.accent.copy(alpha = 0.14f),
                iconTint = colors.accent,
                badge = "PNG",
                testTag = "plan_tile_share_card",
                onOpen = {
                    viewModel.recordPlanVisit(PlanRouteKeys.SHARE_CARD)
                    showShareCardDialog = true
                }
            ),
            PlanToolItem(
                key = PlanRouteKeys.RECEIPTS,
                category = PlanCategory.PLANNING_BUDGETS,
                title = "Receipt Vault",
                subtitle = "Warranties & expiry alerts",
                keywords = "receipt warranty gallery photo expiry",
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                iconBg = colors.primary.copy(alpha = 0.12f),
                iconTint = colors.primary,
                badge = "Vault",
                testTag = "plan_tile_receipt_vault",
                onOpen = { openTool(PlanRouteKeys.RECEIPTS, onNavigateToReceiptVault) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.RAMADAN,
                category = PlanCategory.COMMUNITY_ISLAMIC,
                title = "Ramadan & Qada",
                subtitle = "Fitrana, goals & missed prayers",
                keywords = "ramadan fitrana qada charity salah hijri",
                icon = Icons.Default.NightlightRound,
                iconBg = colors.primaryContainer,
                iconTint = colors.primary,
                badge = "Hijri",
                testTag = "plan_tile_ramadan",
                onOpen = { openTool(PlanRouteKeys.RAMADAN, onNavigateToRamadan) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.GOALS,
                category = PlanCategory.PLANNING_BUDGETS,
                title = "Savings Goals",
                subtitle = if (savingsGoals.isEmpty()) "Create target jars" else if (privacyMode) "${savingsGoals.size} Active Jars" else "${PkrFormatter.format(totalGoalsSaved)} saved",
                keywords = "jars savings target fund sinking",
                icon = HisaabIcons.Kameti,
                iconBg = colors.primaryContainer,
                iconTint = colors.primary,
                badge = if (savingsGoals.isNotEmpty()) "${savingsGoals.size} Jars" else null,
                testTag = "plan_tile_goals",
                onOpen = { openTool(PlanRouteKeys.GOALS, onNavigateToGoals) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.NEEDS,
                category = PlanCategory.PLANNING_BUDGETS,
                title = "Wishlist & Needs",
                subtitle = if (activeNeeds.isEmpty()) "Planned purchases" else "${activeNeeds.size} Unbought items",
                keywords = "shopping wishlist needs buy later",
                icon = HisaabIcons.Needs,
                iconBg = colors.primary.copy(alpha = 0.12f),
                iconTint = colors.primary,
                badge = if (activeNeeds.isNotEmpty()) "${activeNeeds.size} Items" else null,
                testTag = "plan_tile_needs",
                onOpen = { openTool(PlanRouteKeys.NEEDS, onNavigateToNeeds) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.DUES,
                category = PlanCategory.PAYMENTS_SHARING,
                title = "Dues Calendar",
                subtitle = "Debts, bills & reminders",
                keywords = "calendar recurring schedule bills due",
                icon = HisaabIcons.Calendar,
                iconBg = colors.accent.copy(alpha = 0.12f),
                iconTint = colors.accent,
                testTag = "plan_tile_dues",
                onOpen = { openTool(PlanRouteKeys.DUES, onNavigateToDues) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.BILL_SPLITTER,
                category = PlanCategory.PAYMENTS_SHARING,
                title = "Bill Splitter",
                subtitle = "Split & sync debts",
                keywords = "split friends dinner karz group expense",
                icon = Icons.AutoMirrored.Filled.CallSplit,
                iconBg = colors.transfer.copy(alpha = 0.14f),
                iconTint = colors.transfer,
                badge = "Split",
                testTag = "plan_tile_bill_splitter",
                onOpen = { openTool(PlanRouteKeys.BILL_SPLITTER, onNavigateToBillSplitter) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.CALCULATORS,
                category = PlanCategory.PAYMENTS_SHARING,
                title = "Quick Calculators",
                subtitle = "EMI, goal target & discount",
                keywords = "emi discount math calculator installment",
                icon = Icons.Default.Calculate,
                iconBg = colors.accent.copy(alpha = 0.14f),
                iconTint = colors.accent,
                badge = "3 Tools",
                testTag = "plan_tile_calculators",
                onOpen = { openTool(PlanRouteKeys.CALCULATORS, onNavigateToCalculators) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.KAMETI,
                category = PlanCategory.COMMUNITY_ISLAMIC,
                title = "Committee Pools",
                subtitle = if (kametis.isEmpty()) "Start committee pool" else "${kametis.size} Active Circles",
                keywords = "kameti committee pool bc saving circle",
                icon = HisaabIcons.Kameti,
                iconBg = colors.committee.copy(alpha = 0.14f),
                iconTint = colors.committee,
                badge = if (kametis.isNotEmpty()) "${kametis.size} Active" else null,
                testTag = "plan_tile_kameti",
                onOpen = { openTool(PlanRouteKeys.KAMETI, onNavigateToKameti) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.ZAKAT,
                category = PlanCategory.COMMUNITY_ISLAMIC,
                title = "Zakat & Nisab",
                subtitle = "Silver & gold estimator",
                keywords = "zakat nisab charity sadaqah gold silver",
                icon = HisaabIcons.Zakat,
                iconBg = colors.accent.copy(alpha = 0.16f),
                iconTint = colors.primary,
                badge = "2.5% Nisab",
                testTag = "plan_tile_zakat",
                onOpen = { openTool(PlanRouteKeys.ZAKAT, onNavigateToZakat) }
            ),
            PlanToolItem(
                key = PlanRouteKeys.PRAYER,
                category = PlanCategory.PRAYER_DAILY,
                title = "Prayer Times",
                subtitle = "Daily prayers & jamaat",
                keywords = "namaz salah prayer fajr dhuhr asr maghrib isha mosque",
                icon = HisaabIcons.Home,
                iconBg = colors.prayer.copy(alpha = 0.12f),
                iconTint = colors.prayer,
                testTag = "plan_tile_prayer",
                onOpen = { openTool(PlanRouteKeys.PRAYER, onNavigateToPrayer) }
            )
        )
    }

    val toolByKey = remember(allTools) { allTools.associateBy { it.key } }
    val pinnedTools = remember(allTools, pinnedRoutes) {
        allTools.filter { it.key in pinnedRoutes }
    }
    val recentTools = remember(toolByKey, recentRoutes) {
        recentRoutes.mapNotNull { toolByKey[it] }
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredTools = remember(allTools, normalizedQuery, pinnedOnlyFilter, pinnedRoutes) {
        allTools.filter { tool ->
            val matchesPin = !pinnedOnlyFilter || (tool.key in pinnedRoutes)
            val matchesQuery = normalizedQuery.isBlank() ||
                tool.title.lowercase().contains(normalizedQuery) ||
                tool.subtitle.lowercase().contains(normalizedQuery) ||
                tool.keywords.contains(normalizedQuery) ||
                tool.category.title.lowercase().contains(normalizedQuery)
            matchesPin && matchesQuery
        }
    }

    val groupedTools = remember(filteredTools) {
        PlanCategory.entries.mapNotNull { category ->
            val items = filteredTools.filter { it.category == category }
            if (items.isEmpty()) null else category to items
        }
    }

    if (showExportDialog) {
        StatementExportDialog(
            allTransactions = transactions,
            accounts = activeAccounts,
            onGenerateFile = { period, filtered, fmt, scopedAccountId ->
                viewModel.exportStatement(period, filtered, fmt, scopedAccountId)
            },
            onDismiss = { showExportDialog = false },
            onSuccess = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onError = onError
        )
    }

    if (showCsvImportDialog) {
        com.example.ui.components.CsvImportWizardDialog(
            accounts = activeAccounts,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            loadExistingFingerprints = { viewModel.getExistingImportFingerprints() },
            onCommit = { rows, accId, expId, incId ->
                viewModel.commitCsvImport(rows, accId, expId, incId)
            },
            onCommitWithLedger = { rows, accId, expId, incId, lid ->
                viewModel.commitCsvImport(rows, accId, expId, incId, ledgerId = lid)
            },
            ledgerBooks = activeBooks,
            activeLedgerId = activeLedgerId,
            recurringRules = recurringRules,
            savedProfiles = csvMappingProfiles,
            onSaveProfile = { profile -> viewModel.saveCsvMappingProfile(profile) },
            onDeleteProfile = { profile -> viewModel.deleteCsvMappingProfile(profile) },
            onCreateRecurringRule = { title, amountPaisa, accId, catId, freq, startMs ->
                viewModel.addRecurringRule(
                    title = title,
                    type = TransactionType.EXPENSE,
                    amountPaisa = amountPaisa,
                    accountId = accId,
                    categoryId = catId,
                    frequency = freq,
                    startDateEpochMs = startMs,
                    note = "From CSV import suggestion"
                )
                scope.launch { snackbarHostState.showSnackbar("Recurring rule added: $title") }
            },
            driftThresholdPercent = csvDriftThresholdPercent,
            onSelectDriftThreshold = { pct -> viewModel.setCsvDriftThresholdPercent(pct) },
            categoryDriftThresholds = categoryDriftThresholds,
            onUpdateRecurringRule = { updated ->
                viewModel.updateRecurringRuleFromCsvDrift(updated)
                scope.launch { snackbarHostState.showSnackbar("Updated rule amount: ${updated.title}") }
            },
            onCommitted = { importedCount ->
                scope.launch {
                    val res = snackbarHostState.showSnackbar(
                        message = "Imported $importedCount rows",
                        actionLabel = "Review Uncategorized",
                        duration = SnackbarDuration.Long
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        onNavigateToLedgerUncategorized()
                    }
                }
            },
            onDismiss = { showCsvImportDialog = false },
            autoCategoryRules = autoCategoryRules
        )
    }

    if (showShareCardDialog) {
        val bookName = activeBooks.firstOrNull { it.id == activeLedgerId }?.name ?: "Personal"
        val periodLabel = java.time.YearMonth.now().toString()
        val nowYm = java.time.YearMonth.now()
        val zone = java.time.ZoneId.systemDefault()
        val monthStartMs = nowYm.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthTxns = remember(transactions, monthStartMs) {
            transactions.filter { it.transaction.dateEpochMs >= monthStartMs && it.transaction.voidedAtEpochMs == null }
        }
        val bookTxns = remember(monthTxns, activeLedgerId) {
            monthTxns.filter { it.transaction.ledgerId == activeLedgerId }
        }
        val bookIncome = bookTxns.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amountPaisa }
        val bookExpense = bookTxns.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amountPaisa }
        val bookTopCats = bookTxns
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .groupBy { it.categoryName ?: "Other" }
            .mapValues { (_, list) -> list.sumOf { it.transaction.amountPaisa } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }
        val allBooksCard = com.example.core.export.MonthlySummaryCardData(
            bookName = "All Books",
            periodLabel = periodLabel,
            incomePaisa = monthlySummary.incomePaisa,
            expensePaisa = monthlySummary.expensePaisa,
            topCategories = categorySpendingList.take(5).map { it.category.name to it.spentPaisa },
            hideExactAmounts = privacyMode
        )
        val scopedCard = com.example.core.export.MonthlySummaryCardData(
            bookName = bookName,
            periodLabel = periodLabel,
            incomePaisa = bookIncome,
            expensePaisa = bookExpense,
            topCategories = bookTopCats,
            hideExactAmounts = privacyMode
        )
        com.example.ui.components.MonthlySummaryPngDialog(
            data = if (activeBooks.size >= 2) scopedCard else allBooksCard.copy(bookName = bookName),
            allBooksData = if (activeBooks.size >= 2) allBooksCard else null,
            onDismiss = { showShareCardDialog = false }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                GlassSnackbar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() }
                )
            }
        },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlassTopBar(
                title = "Plans & Tools",
                subtitle = "Goals, net worth, splits & schedules",
                customizeStudioTab = "Screens",
                actions = {
                    IconButton(onClick = onNavigateToSearch, modifier = Modifier.size(Sizes.minTouch)) {
                        Icon(Icons.Default.Search, contentDescription = "Global Search", tint = colors.ink)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Space.l)
                .testTag("plans_grid"),
            contentPadding = PaddingValues(top = Space.s, bottom = Space.xxl),
            horizontalArrangement = Arrangement.spacedBy(Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            if (showCycleCloseBanner) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "cycle_close_banner") {
                    com.example.ui.screens.plans.PlansCycleCloseBanner(
                        visible = showCycleCloseBanner,
                        periodLabel = prevPeriodStr,
                        onArchiveClick = {
                            viewModel.archiveMonthlySnapshot(prevMonth) { ok, msg ->
                                if (ok) prevSnapshotExists = true
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        onDismissClick = {
                            viewModel.dismissCycleSnapshotPrompt(prevPeriodStr)
                        }
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                val heroShape = RoundedCornerShape(Radius.xl)
                val heroGradient = remember(colors.heroTop, colors.heroBottom) {
                    Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom))
                }
                val heroRim = remember(colors.onHero, colors.accent) {
                    Brush.linearGradient(
                        listOf(
                            colors.onHero.copy(alpha = 0.26f),
                            colors.accent.copy(alpha = 0.24f),
                            colors.onHero.copy(alpha = 0.08f)
                        )
                    )
                }
                val heroScrim = remember(colors.heroTop, colors.heroBottom) {
                    Brush.horizontalGradient(
                        listOf(
                            colors.heroBottom.copy(alpha = 0.92f),
                            colors.heroTop.copy(alpha = 0.68f),
                            Color.Transparent
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .background(heroGradient)
                        .border(1.dp, heroRim, heroShape)
                        .testTag("plans_workspace_hero_card")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_plans_gold),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.80f,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(heroScrim)
                    )
                    IslamicGeometricLattice(
                        modifier = Modifier.matchParentSize(),
                        color = colors.onHero,
                        accentColor = colors.accent,
                        alpha = 0.06f,
                        cellSize = 52.dp,
                        rightWeighted = true
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = Space.l,
                                vertical = if (shortLandscape) Space.m else Space.l
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                                Text(
                                    text = "FINANCIAL WORKSPACE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onHeroSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (smartAlerts.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(Radius.pill),
                                    color = colors.onHero.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${smartAlerts.size} Alert${if (smartAlerts.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onHero,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(Space.s))
                        Text(
                            text = "Goals, Net Worth & Shared Expenses",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onHero
                        )
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            text = "Pin frequent tools for quick access, search any workspace, or export offline PDF/CSV statements.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onHero.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter plans, Zakat, splitter, PDF…") },
                        singleLine = true,
                        shape = RoundedCornerShape(Radius.m),
                        colors = hisaabOutlinedTextFieldColors(),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = if (searchQuery.isNotBlank()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(Sizes.minTouch)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        tint = colors.inkSecondary
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plans_search_input")
                    )

                    GlassFilterRow(
                        options = listOf(
                            FilterPillOption(false, "All (${allTools.size})", testTag = "plans_filter_all"),
                            FilterPillOption(true, "Pinned (${pinnedTools.size})", testTag = "plans_filter_pinned")
                        ),
                        selectedValue = pinnedOnlyFilter,
                        onSelect = { pinnedOnlyFilter = it },
                        contentPadding = PaddingValues(0.dp)
                    )
                }
            }

            val showPinned = screenConfig.plansShowPinnedStrip && pinnedTools.isNotEmpty()
            val showRecent = screenConfig.plansShowRecentStrip && recentTools.isNotEmpty()
            if (normalizedQuery.isBlank() && !pinnedOnlyFilter && (showPinned || showRecent)) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        if (showPinned) {
                            ShortcutStripRow(
                                label = "Pinned Favorites",
                                icon = Icons.Default.PushPin,
                                tools = pinnedTools
                            )
                        }
                        if (showRecent) {
                            ShortcutStripRow(
                                label = "Recently Used",
                                icon = Icons.Default.History,
                                tools = recentTools
                            )
                        }
                    }
                }
            }

            if (groupedTools.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GlassEmptyState(
                        icon = if (pinnedOnlyFilter) Icons.Default.PushPin else Icons.Default.Search,
                        title = if (pinnedOnlyFilter) "No pinned tools yet" else "No matching tools",
                        description = if (pinnedOnlyFilter) {
                            "Tap the pin icon on any tool card to keep it handy here and on Home."
                        } else {
                            "Try clearing your filter or search for another keyword."
                        },
                        actionTitle = if (pinnedOnlyFilter) "Show All Tools" else "Clear Search",
                        onAction = {
                            if (pinnedOnlyFilter) {
                                pinnedOnlyFilter = false
                            } else {
                                searchQuery = ""
                            }
                        },
                        illustrationRes = R.drawable.img_empty_liquid_gold_1798366510551,
                        actionTestTag = "plans_empty_reset_button"
                    )
                }
            } else {
                groupedTools.forEach { (category, categoryItems) ->
                    item(
                        key = "header_${category.name}",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        Text(
                            text = category.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                            modifier = Modifier.padding(top = Space.xs)
                        )
                    }

                    items(
                        items = categoryItems,
                        key = { it.key }
                    ) { tool ->
                        PlanTile(
                            title = tool.title,
                            subtitle = tool.subtitle,
                            icon = tool.icon,
                            iconBg = tool.iconBg,
                            iconTint = tool.iconTint,
                            badge = tool.badge,
                            isPinned = tool.key in pinnedRoutes,
                            onTogglePin = { viewModel.togglePinPlan(tool.key) },
                            pinTestTag = "pin_plan_${tool.key}",
                            testTag = tool.testTag,
                            onClick = tool.onOpen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutStripRow(
    label: String,
    icon: ImageVector,
    tools: List<PlanToolItem>
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkSecondary
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            items(tools, key = { "${label}_${it.key}" }) { tool ->
                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = glass.subtleFill,
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.pill))
                        .clickable(role = Role.Button, onClick = tool.onOpen)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.xs)
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = null,
                            tint = tool.iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tool.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    badge: String? = null,
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    pinTestTag: String? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val colors = HisaabTheme.colors

    GlassCard(
        onClick = onClick,
        variant = GlassVariant.Card,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconMedallion(
                    icon = icon,
                    tint = iconTint,
                    containerColor = iconBg,
                    size = 40.dp,
                    iconSize = 20.dp,
                    shape = RoundedCornerShape(Radius.m)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (badge != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(colors.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .then(if (pinTestTag != null) Modifier.testTag(pinTestTag) else Modifier)
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (isPinned) "Unpin $title" else "Pin $title",
                            tint = if (isPinned) colors.primary else colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(Space.s))

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
