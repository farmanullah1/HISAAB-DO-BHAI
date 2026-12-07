package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.backup.BackupRestoreSummary
import com.example.core.export.StatementExporter
import com.example.core.export.StatementFormat
import com.example.core.finance.ComputedParticipantShare
import com.example.core.finance.HomeDashboardConfigCodec
import com.example.core.finance.HomeSectionItemConfig
import com.example.core.finance.NetWorthCalculator
import com.example.core.finance.NetWorthSnapshot
import com.example.core.finance.SmartAlertEngine
import com.example.core.finance.SmartAlertItem
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategorySpendingItem
import com.example.data.model.CategoryType
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.ContributionStatus
import com.example.data.model.DebtDirection
import com.example.data.model.DebtWithDetails
import com.example.data.model.GoalEntryEntity
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.KarzSummary
import com.example.data.model.MonthlySummary
import com.example.data.model.NeedEntity
import com.example.data.model.PendingRecurringItem
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import com.example.data.model.ZakatCalculationEntity
import com.example.data.repository.HisaabRepository
import com.example.domain.Money
import com.example.ui.security.SecurityManager
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import com.example.widget.HisaabWidgets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class UiBannerMessage(
    val id: Long,
    val message: String,
    val isError: Boolean,
    val retryAction: (() -> Unit)? = null
)

class HisaabViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HisaabRepository.getInstance(application)
    val securityManager = SecurityManager.getInstance(application)

    private var lastDeletedTransactions: List<TransactionEntity> = emptyList()
    private var lastBatchDeletedTransactions: List<TransactionEntity> = emptyList()
    private var lastDeletedNeed: NeedEntity? = null

    private val bannerCounter = AtomicLong(0L)
    private val _bannerMessage = MutableStateFlow<UiBannerMessage?>(null)
    val bannerMessage: StateFlow<UiBannerMessage?> = _bannerMessage.asStateFlow()

    private val viewModelErrorHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        val detail = throwable.message?.takeIf { it.isNotBlank() }
        reportError(if (detail != null) "Unexpected error: $detail" else "Unexpected error occurred")
    }

    private fun <T> Flow<T>.catchSafe(fallback: T, label: String): Flow<T> =
        catch { cause ->
            if (cause is CancellationException) throw cause
            reportError("Unable to load $label")
            emit(fallback)
        }

    private fun <T> Flow<T>.stateInSafe(initialValue: T, label: String): StateFlow<T> =
        catchSafe(initialValue, label)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue)

    val lastBackupEpochMs: StateFlow<Long?> = repository.lastBackupEpochMs
        .stateInSafe(null, "backup status")

    val dismissedAlertCount: StateFlow<Int> = repository.dismissedAlertIds
        .map { it.size }
        .stateInSafe(0, "alerts")

    init {
        launchSafe(
            errorPrefix = "Unable to initialize local ledger",
            retryAction = { retrySeed() }
        ) {
            repository.seedInitialDataIfNeeded()
        }
    }

    private fun retrySeed() {
        launchSafe("Unable to initialize local ledger") {
            repository.seedInitialDataIfNeeded()
        }
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun retryBannerAction() {
        val action = _bannerMessage.value?.retryAction
        _bannerMessage.value = null
        action?.invoke()
    }

    fun reportError(message: String, retryAction: (() -> Unit)? = null) {
        _bannerMessage.value = UiBannerMessage(
            id = bannerCounter.incrementAndGet(),
            message = message,
            isError = true,
            retryAction = retryAction
        )
    }

    fun reportSuccess(message: String) {
        _bannerMessage.value = UiBannerMessage(
            id = bannerCounter.incrementAndGet(),
            message = message,
            isError = false,
            retryAction = null
        )
    }

    private fun refreshWidgetsSoon() {
        runCatching { HisaabWidgets.refreshSoon(getApplication()) }
    }

    private fun launchSafe(
        errorPrefix: String,
        retryAction: (() -> Unit)? = null,
        successMessage: String? = null,
        refreshWidgets: Boolean = true,
        onFailure: (() -> Unit)? = null,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch(viewModelErrorHandler) {
            try {
                block()
                if (refreshWidgets) {
                    refreshWidgetsSoon()
                }
                if (!successMessage.isNullOrBlank()) {
                    reportSuccess(successMessage)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val detail = t.message?.takeIf { it.isNotBlank() }
                val text = if (detail != null) "$errorPrefix: $detail" else errorPrefix
                reportError(text, retryAction)
                onFailure?.invoke()
            }
        }
    }

    val privacyMode: StateFlow<Boolean> = repository.privacyMode
        .stateInSafe(false, "privacy settings")

    fun setPrivacyMode(enabled: Boolean) {
        repository.setPrivacyMode(enabled)
    }

    val themeMode: StateFlow<ThemeMode> = repository.themeMode
        .stateInSafe(ThemeMode.LIGHT, "theme settings")

    val amoledMode: StateFlow<Boolean> = repository.amoledMode
        .stateInSafe(true, "display settings")

    fun setThemeMode(mode: ThemeMode) {
        repository.setThemeMode(mode)
    }

    fun setAmoledMode(enabled: Boolean) {
        repository.setAmoledMode(enabled)
    }

    val accentPreset: StateFlow<AccentPreset> = repository.accentPreset
        .stateInSafe(AccentPreset.EMERALD_NOOR, "theme accent")

    fun setAccentPreset(preset: AccentPreset) {
        repository.setAccentPreset(preset)
    }

    val reduceMotion: StateFlow<Boolean> = repository.reduceMotion
        .stateInSafe(false, "motion settings")

    fun setReduceMotion(enabled: Boolean) {
        repository.setReduceMotion(enabled)
    }

    val reduceTransparency: StateFlow<Boolean> = repository.reduceTransparency
        .stateInSafe(false, "transparency settings")

    fun setReduceTransparency(enabled: Boolean) {
        repository.setReduceTransparency(enabled)
    }

    val useWallpaperColors: StateFlow<Boolean> = repository.useWallpaperColors
        .stateInSafe(false, "wallpaper colors")

    fun setUseWallpaperColors(enabled: Boolean) {
        repository.setUseWallpaperColors(enabled)
    }

    val homeLayoutConfig: StateFlow<List<HomeSectionItemConfig>> = repository.homeLayoutConfig
        .stateInSafe(HomeDashboardConfigCodec.defaultConfig, "home layout")

    fun updateHomeLayoutConfig(items: List<HomeSectionItemConfig>) {
        repository.updateHomeLayoutConfig(items)
    }

    fun resetHomeLayoutConfig() {
        repository.resetHomeLayoutConfig()
    }

    val pinnedPlanRoutes: StateFlow<Set<String>> = repository.pinnedPlanRoutes
        .stateInSafe(emptySet(), "pinned plans")

    fun togglePinPlan(routeKey: String) {
        repository.togglePinPlanRoute(routeKey)
    }

    val recentPlanRoutes: StateFlow<List<String>> = repository.recentPlanRoutes
        .stateInSafe(emptyList(), "recent plans")

    fun recordPlanVisit(routeKey: String) {
        repository.recordRecentPlanRoute(routeKey)
    }

    val totalBalancePaisa: StateFlow<Long> = repository.totalBalancePaisa
        .stateInSafe(0L, "total balance")

    val remainingBalancePaisa: StateFlow<Long> = repository.remainingBalancePaisa
        .stateInSafe(0L, "available balance")

    val activeReservedTotalPaisa: StateFlow<Long> = repository.activeReservedTotalPaisa
        .stateInSafe(0L, "reserved funds")

    val reservedAmounts: StateFlow<List<ReservedAmountEntity>> = repository.reservedAmounts
        .stateInSafe(emptyList(), "reserved amounts")

    val pinnedWalletIds: StateFlow<Set<Long>> = repository.pinnedWalletIds
        .stateInSafe(emptySet(), "pinned wallets")

    fun togglePinWallet(accountId: Long) {
        repository.togglePinWallet(accountId)
    }

    val accountAuditLogs: StateFlow<List<com.example.data.model.AuditLogEntity>> = repository.recentAuditLogs
        .map { logs ->
            logs.filter { it.entityType == "ACCOUNT_OPENING" || it.entityType == "ACCOUNT_RECONCILIATION" }
        }
        .stateInSafe(emptyList(), "wallet history")

    val accountsWithBalances: StateFlow<List<AccountWithBalance>> = combine(
        repository.accountsWithBalances,
        pinnedWalletIds
    ) { accounts, pinnedIds ->
        com.example.core.finance.WalletActivityCalculator.sortPinnedFirst(accounts, pinnedIds)
    }.stateInSafe(emptyList(), "wallets")

    val activeAccounts: StateFlow<List<AccountEntity>> = accountsWithBalances
        .map { list -> list.map { it.account } }
        .stateInSafe(emptyList(), "active accounts")

    val allCategories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateInSafe(emptyList(), "categories")

    val expenseCategories: StateFlow<List<CategoryEntity>> = repository.getCategoriesByType(CategoryType.EXPENSE)
        .stateInSafe(emptyList(), "expense categories")

    val incomeCategories: StateFlow<List<CategoryEntity>> = repository.getCategoriesByType(CategoryType.INCOME)
        .stateInSafe(emptyList(), "income categories")

    val transactions: StateFlow<List<TransactionItem>> = repository.transactionsWithDetails
        .stateInSafe(emptyList(), "transactions")

    val monthlySummary: StateFlow<MonthlySummary> = repository.monthlySummary
        .stateInSafe(MonthlySummary(0L, 0L), "monthly summary")

    val activeNeeds: StateFlow<List<NeedEntity>> = repository.activeNeeds
        .stateInSafe(emptyList(), "active needs")

    val doneNeeds: StateFlow<List<NeedEntity>> = repository.doneNeeds
        .stateInSafe(emptyList(), "completed needs")

    val budgetProgressList: StateFlow<List<BudgetProgressItem>> = repository.budgetProgressList
        .stateInSafe(emptyList(), "budgets")

    val categorySpendingList: StateFlow<List<CategorySpendingItem>> = repository.categorySpendingList
        .stateInSafe(emptyList(), "category spending")

    val pendingRecurringItems: StateFlow<List<PendingRecurringItem>> = repository.pendingRecurringItems
        .stateInSafe(emptyList(), "recurring bills")

    val recurringRules: StateFlow<List<RecurringRuleEntity>> = repository.recurringRules
        .stateInSafe(emptyList(), "recurring rules")

    val debts: StateFlow<List<DebtWithDetails>> = repository.allDebtsWithDetails
        .stateInSafe(emptyList(), "karz entries")

    val karzSummary: StateFlow<KarzSummary> = repository.karzSummary
        .stateInSafe(KarzSummary(0L, 0L, 0, 0L, 0, 0L), "karz summary")

    // --- Templates ---
    val topTemplates: StateFlow<List<TxnTemplateEntity>> = repository.topTemplates
        .stateInSafe(emptyList(), "templates")

    // --- Savings Goals & Money Jars ---
    val savingsGoals: StateFlow<List<HisaabRepository.SavingsGoalProgress>> = repository.savingsGoalsWithProgress
        .stateInSafe(emptyList(), "savings jars")

    val totalGoalsSavedPaisa: StateFlow<Long> = repository.totalGoalsSavedPaisa
        .stateInSafe(0L, "savings totals")

    // --- Kameti ---
    val allKametis: StateFlow<List<KametiEntity>> = repository.getAllKametisFlow()
        .stateInSafe(emptyList(), "kameti committees")

    // --- Net Worth & Smart Alerts ---
    val netWorthSnapshot: StateFlow<NetWorthSnapshot> = combine(
        accountsWithBalances,
        savingsGoals,
        debts,
        allKametis,
        transactions
    ) { accounts, goals, debtList, kametis, txList ->
        NetWorthCalculator.calculate(accounts, goals, debtList, kametis, txList)
    }.flowOn(Dispatchers.Default).stateInSafe(
        NetWorthSnapshot(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, emptyList()),
        "net worth"
    )

    val smartAlerts: StateFlow<List<SmartAlertItem>> = combine(
        combine(debts, pendingRecurringItems, budgetProgressList, savingsGoals) { debtList, pending, budgets, goals ->
            SmartAlertCoreInputs(debtList, pending, budgets, goals)
        },
        combine(
            allKametis,
            transactions,
            repository.dismissedAlertIds,
            repository.lastBackupEpochMs
        ) { kametis, txList, dismissed, lastBackup ->
            SmartAlertContextInputs(kametis, txList, dismissed, lastBackup)
        }
    ) { core, extra ->
        SmartAlertEngine.evaluate(
            debts = core.debts,
            pendingRecurring = core.pending,
            budgets = core.budgets,
            goals = core.goals,
            kametis = extra.kametis,
            transactions = extra.transactions,
            lastBackupEpochMs = extra.lastBackupEpochMs,
            includeBackupCheck = true
        ).filterNot { it.id in extra.dismissedIds }
    }.flowOn(Dispatchers.Default).stateInSafe(emptyList(), "smart alerts")

    private data class SmartAlertCoreInputs(
        val debts: List<DebtWithDetails>,
        val pending: List<PendingRecurringItem>,
        val budgets: List<BudgetProgressItem>,
        val goals: List<HisaabRepository.SavingsGoalProgress>
    )

    private data class SmartAlertContextInputs(
        val kametis: List<KametiEntity>,
        val transactions: List<TransactionItem>,
        val dismissedIds: Set<String>,
        val lastBackupEpochMs: Long?
    )

    fun dismissSmartAlert(id: String) {
        repository.dismissSmartAlert(id)
    }

    fun resetDismissedAlerts() {
        repository.resetDismissedAlerts()
    }

    fun getDebtDetails(debtId: Long): Flow<DebtWithDetails?> =
        repository.getDebtDetailsFlow(debtId).catchSafe(null, "karz details")

    fun recordExpense(
        amountPaisa: Long,
        fromAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        onComplete: () -> Unit = {},
        onError: () -> Unit = {},
        receiptPaths: List<String> = emptyList()
    ) {
        if (amountPaisa <= 0L) {
            reportError("Enter an amount greater than zero")
            onError()
            return
        }
        launchSafe(
            errorPrefix = "Could not save expense",
            retryAction = { recordExpense(amountPaisa, fromAccountId, categoryId, note, dateEpochMs, receiptPath, receiptPaths = receiptPaths) },
            onFailure = onError
        ) {
            repository.recordExpense(amountPaisa, fromAccountId, categoryId, note, dateEpochMs, receiptPath, receiptPaths = receiptPaths)
            onComplete()
        }
    }

    fun recordIncome(
        amountPaisa: Long,
        toAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        onComplete: () -> Unit = {},
        onError: () -> Unit = {},
        receiptPaths: List<String> = emptyList()
    ) {
        if (amountPaisa <= 0L) {
            reportError("Enter an amount greater than zero")
            onError()
            return
        }
        launchSafe(
            errorPrefix = "Could not save income",
            retryAction = { recordIncome(amountPaisa, toAccountId, categoryId, note, dateEpochMs, receiptPath, receiptPaths = receiptPaths) },
            onFailure = onError
        ) {
            repository.recordIncome(amountPaisa, toAccountId, categoryId, note, dateEpochMs, receiptPath, receiptPaths = receiptPaths)
            onComplete()
        }
    }

    fun recordTransfer(
        amountPaisa: Long,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        dateEpochMs: Long,
        onComplete: () -> Unit = {},
        onError: () -> Unit = {}
    ) {
        if (amountPaisa <= 0L) {
            reportError("Enter a transfer amount greater than zero")
            onError()
            return
        }
        if (fromAccountId == toAccountId) {
            reportError("Choose two different accounts for a transfer")
            onError()
            return
        }
        launchSafe(
            errorPrefix = "Could not record transfer",
            retryAction = { recordTransfer(amountPaisa, fromAccountId, toAccountId, note, dateEpochMs) },
            onFailure = onError
        ) {
            repository.recordTransfer(amountPaisa, fromAccountId, toAccountId, note, dateEpochMs)
            onComplete()
        }
    }

    fun deleteTransaction(txId: Long) {
        launchSafe("Could not delete transaction") {
            val deleted = repository.deleteTransactionGroup(txId)
            lastDeletedTransactions = deleted
        }
    }

    fun undoDeleteTransaction() {
        val txs = lastDeletedTransactions
        if (txs.isEmpty()) return
        launchSafe("Could not restore deleted transaction") {
            repository.restoreTransactions(txs)
            lastDeletedTransactions = emptyList()
        }
    }

    fun batchDeleteTransactions(txIds: Set<Long>, onComplete: (Int) -> Unit = {}) {
        if (txIds.isEmpty()) return
        launchSafe("Could not delete selected transactions") {
            val deleted = repository.batchDeleteTransactions(txIds)
            lastBatchDeletedTransactions = deleted
            onComplete(deleted.size)
        }
    }

    fun undoBatchDeleteTransactions() {
        val txs = lastBatchDeletedTransactions
        if (txs.isEmpty()) return
        launchSafe("Could not restore deleted transactions", successMessage = "Restored ${txs.size} transactions") {
            repository.restoreTransactions(txs)
            lastBatchDeletedTransactions = emptyList()
        }
    }

    fun batchAddTagToTransactions(txIds: Set<Long>, tag: String, onComplete: (Int) -> Unit = {}) {
        if (txIds.isEmpty()) return
        launchSafe("Could not tag selected transactions") {
            val count = repository.batchAddTagToTransactions(txIds, tag)
            onComplete(count)
        }
    }

    fun updateTransaction(
        txId: Long,
        type: TransactionType,
        amountPaisa: Long,
        fromAccountId: Long?,
        toAccountId: Long?,
        categoryId: Long?,
        note: String,
        dateEpochMs: Long,
        receiptPath: String?,
        onComplete: () -> Unit = {},
        onError: () -> Unit = {},
        receiptPaths: List<String>? = null
    ) {
        if (amountPaisa <= 0L) {
            reportError("Amount must be greater than zero")
            onError()
            return
        }
        launchSafe(
            errorPrefix = "Could not update transaction",
            onFailure = onError
        ) {
            repository.updateTransaction(
                txId = txId,
                type = type,
                amountPaisa = amountPaisa,
                fromAccountId = fromAccountId,
                toAccountId = toAccountId,
                categoryId = categoryId,
                note = note,
                dateEpochMs = dateEpochMs,
                receiptPath = receiptPath,
                receiptPaths = receiptPaths
            )
            onComplete()
        }
    }

    fun getReceiptsForTransaction(transactionId: Long): Flow<List<ReceiptAttachmentEntity>> =
        repository.getReceiptsForTransactionFlow(transactionId).catchSafe(emptyList(), "receipts")

    fun addReceiptToTransaction(txId: Long, path: String) {
        launchSafe("Could not attach receipt", refreshWidgets = false) {
            val added = repository.addReceiptToTransaction(txId, path)
            if (!added) {
                reportError("Maximum ${HisaabRepository.MAX_RECEIPTS_PER_TRANSACTION} receipts per transaction")
            }
        }
    }

    fun removeReceiptFromTransaction(txId: Long, receiptId: Long) {
        launchSafe("Could not remove receipt", refreshWidgets = false) {
            repository.removeReceiptFromTransaction(txId, receiptId)
        }
    }

    fun saveTemplate(
        label: String,
        type: TransactionType,
        amountPaisa: Long?,
        accountId: Long?,
        categoryId: Long?,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        if (label.isBlank()) {
            reportError("Template name cannot be blank")
            return
        }
        launchSafe(
            errorPrefix = "Could not save template",
            successMessage = "Saved \"$label\" template",
            refreshWidgets = false
        ) {
            repository.saveTemplate(label.trim(), type, amountPaisa, accountId, categoryId, note)
            onComplete()
        }
    }

    fun markTemplateUsed(templateId: Long) {
        launchSafe("Could not update template usage", refreshWidgets = false) {
            repository.markTemplateUsed(templateId)
        }
    }

    fun archiveTemplate(templateId: Long) {
        launchSafe("Could not remove template", refreshWidgets = false) {
            repository.archiveTemplate(templateId)
        }
    }

    fun getGoalEntries(goalId: Long): Flow<List<GoalEntryEntity>> =
        repository.getGoalEntriesFlow(goalId).catchSafe(emptyList(), "goal entries")

    fun createSavingsGoal(
        name: String,
        targetPaisa: Long,
        targetEpochDay: Long? = null,
        initialSavedPaisa: Long = 0L,
        onComplete: () -> Unit = {}
    ) {
        if (name.isBlank() || targetPaisa <= 0L) {
            reportError("Enter a valid goal name and target amount")
            return
        }
        launchSafe("Could not create savings goal", successMessage = "Created savings jar \"$name\"") {
            repository.createSavingsGoal(name.trim(), targetPaisa, targetEpochDay, initialSavedPaisa)
            onComplete()
        }
    }

    fun updateSavingsGoal(
        goalId: Long,
        name: String,
        targetPaisa: Long,
        targetEpochDay: Long? = null,
        onComplete: () -> Unit = {}
    ) {
        if (name.isBlank() || targetPaisa <= 0L) {
            reportError("Enter a valid goal name and target amount")
            return
        }
        launchSafe("Could not update savings goal", successMessage = "Updated \"$name\"") {
            repository.updateSavingsGoal(goalId, name.trim(), targetPaisa, targetEpochDay)
            onComplete()
        }
    }

    fun addGoalContribution(
        goalId: Long,
        amountPaisa: Long,
        note: String = "",
        deductAccountId: Long? = null,
        onComplete: () -> Unit = {}
    ) {
        if (amountPaisa == 0L) {
            reportError("Enter a deposit or withdrawal amount")
            return
        }
        launchSafe("Could not update savings jar") {
            repository.addGoalContribution(goalId, amountPaisa, note, deductAccountId)
            onComplete()
        }
    }

    fun archiveSavingsGoal(goalId: Long) {
        launchSafe("Could not archive savings goal", successMessage = "Savings jar archived") {
            repository.archiveSavingsGoal(goalId)
        }
    }

    // --- Bill Splitter ---
    fun recordBillSplit(
        title: String,
        shares: List<ComputedParticipantShare>,
        logMyShareAsExpense: Boolean,
        accountId: Long?,
        categoryId: Long?,
        onComplete: () -> Unit = {}
    ) {
        val cleanTitle = title.ifBlank { "Shared Bill" }.trim()
        val now = System.currentTimeMillis()
        launchSafe(
            errorPrefix = "Could not record split bill",
            retryAction = { recordBillSplit(title, shares, logMyShareAsExpense, accountId, categoryId, onComplete) },
            successMessage = "Split bill \"$cleanTitle\" saved to ledger"
        ) {
            if (logMyShareAsExpense && accountId != null && categoryId != null) {
                val mySharePaisa = shares.filter { it.isSelf }.sumOf { it.sharePaisa }
                if (mySharePaisa > 0L) {
                    repository.recordExpense(
                        amountPaisa = mySharePaisa,
                        fromAccountId = accountId,
                        categoryId = categoryId,
                        note = "$cleanTitle (My share)",
                        dateEpochMs = now
                    )
                }
            }

            shares
                .filter { !it.isSelf && !it.markPaidAlready && it.sharePaisa > 0L }
                .forEach { participant ->
                    repository.createDebt(
                        personName = participant.name,
                        direction = DebtDirection.I_GAVE,
                        amountPaisa = participant.sharePaisa,
                        dateEpochMs = now,
                        dueDateEpochMs = null,
                        description = "Split bill: $cleanTitle",
                        phoneNumber = "",
                        notes = "Generated from Bill Splitter",
                        accountId = null,
                        recordCashMovement = false
                    )
                }
            onComplete()
        }
    }

    // --- Offline Statement Exports ---
    suspend fun exportStatement(
        periodLabel: String,
        filteredTransactions: List<TransactionItem>,
        format: StatementFormat,
        scopedAccountId: Long? = null
    ): File {
        val ctx = getApplication<Application>()
        val accounts = StatementExporter.scopeAccounts(accountsWithBalances.value, scopedAccountId)
        return when (format) {
            StatementFormat.PDF ->
                StatementExporter.exportPdf(ctx, periodLabel, filteredTransactions, accounts)
            StatementFormat.CSV ->
                StatementExporter.exportCsv(ctx, periodLabel, filteredTransactions, accounts)
        }
    }

    suspend fun saveReceiptImage(uri: Uri): String? {
        return try {
            repository.saveReceiptImage(uri)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            reportError("Could not attach receipt image: ${t.message ?: "unsupported file"}")
            null
        }
    }

    fun confirmRecurringPayment(occurrenceId: Long) {
        launchSafe("Could not confirm scheduled payment", successMessage = "Payment posted to ledger") {
            repository.confirmRecurringPayment(occurrenceId)
        }
    }

    fun skipRecurringPayment(occurrenceId: Long) {
        launchSafe("Could not skip scheduled payment") {
            repository.skipRecurringPayment(occurrenceId)
        }
    }

    fun addRecurringRule(
        title: String,
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        categoryId: Long,
        frequency: RecurringFrequency,
        startDateEpochMs: Long,
        note: String
    ) {
        if (title.isBlank() || amountPaisa <= 0L) {
            reportError("Enter a rule title and valid amount")
            return
        }
        launchSafe("Could not create recurring rule", successMessage = "Added recurring rule \"$title\"") {
            repository.addRecurringRule(title.trim(), type, amountPaisa, accountId, categoryId, frequency, startDateEpochMs, note)
        }
    }

    fun updateRecurringRule(rule: RecurringRuleEntity) {
        if (rule.title.isBlank() || rule.amountPaisa <= 0L) {
            reportError("Enter a rule title and valid amount")
            return
        }
        launchSafe("Could not update recurring rule", successMessage = "Updated \"${rule.title.trim()}\"") {
            repository.updateRecurringRule(rule)
        }
    }

    fun toggleRecurringRuleActive(rule: RecurringRuleEntity) {
        val nextActive = !rule.isActive
        val message = if (nextActive) "Resumed \"${rule.title}\"" else "Paused \"${rule.title}\""
        launchSafe("Could not update rule status", successMessage = message) {
            repository.setRecurringRuleActive(rule, nextActive)
        }
    }

    fun deleteRecurringRule(rule: RecurringRuleEntity) {
        launchSafe("Could not remove recurring rule") {
            repository.deleteRecurringRule(rule)
        }
    }

    fun addNeed(name: String, pricePaisa: Long?, where: String, externalUrl: String, note: String) {
        if (name.isBlank()) {
            reportError("Item name is required")
            return
        }
        launchSafe("Could not save wishlist item") {
            repository.addNeed(name.trim(), pricePaisa, where, externalUrl, note)
        }
    }

    fun updateNeed(need: NeedEntity) {
        launchSafe("Could not update wishlist item") {
            repository.updateNeed(need)
        }
    }

    fun toggleNeedDone(need: NeedEntity) {
        launchSafe("Could not update wishlist status") {
            repository.toggleNeedDone(need)
        }
    }

    fun deleteNeed(needId: Long) {
        launchSafe("Could not remove wishlist item") {
            val deleted = repository.deleteNeed(needId)
            lastDeletedNeed = deleted
        }
    }

    fun undoDeleteNeed() {
        val need = lastDeletedNeed ?: return
        launchSafe("Could not restore wishlist item") {
            repository.restoreNeed(need)
            lastDeletedNeed = null
        }
    }

    fun clearAllDoneNeeds() {
        launchSafe("Could not clear completed items", successMessage = "Completed wishlist items cleared") {
            repository.clearAllDoneNeeds()
        }
    }

    fun buyNeed(
        need: NeedEntity,
        accountId: Long,
        actualAmountPaisa: Long,
        categoryId: Long? = null,
        onComplete: (Long) -> Unit = {}
    ) {
        if (actualAmountPaisa <= 0L) {
            reportError("Enter a valid purchase amount")
            return
        }
        launchSafe("Could not record purchase", successMessage = "Logged purchase for ${need.name}") {
            val txId = repository.buyNeed(need, accountId, actualAmountPaisa, categoryId)
            onComplete(txId)
        }
    }

    fun upsertOnboardingAccount(name: String, type: AccountType, openingBalancePaisa: Long, colorHex: String) {
        if (name.isBlank()) {
            reportError("Account name cannot be blank")
            return
        }
        launchSafe("Could not save starting wallet") {
            repository.upsertOnboardingAccount(name.trim(), type, openingBalancePaisa, colorHex)
        }
    }

    fun addAccount(name: String, type: AccountType, openingBalancePaisa: Long, colorHex: String) {
        if (name.isBlank()) {
            reportError("Account name cannot be blank")
            return
        }
        launchSafe("Could not create account", successMessage = "Account \"$name\" added") {
            repository.addAccount(name.trim(), type, openingBalancePaisa, colorHex)
        }
    }

    fun updateAccount(account: AccountEntity) {
        launchSafe("Could not update account") {
            repository.updateAccount(account)
        }
    }

    fun reconcileAccount(accountId: Long, diffPaisa: Long, note: String) {
        if (diffPaisa == 0L) return
        val trimmedNote = note.trim().ifBlank { "Account balance reconciliation" }
        val cat = if (diffPaisa > 0L) {
            incomeCategories.value.firstOrNull { it.name.equals("Other", ignoreCase = true) }
                ?: incomeCategories.value.firstOrNull()
        } else {
            expenseCategories.value.firstOrNull { it.name.equals("Other", ignoreCase = true) }
                ?: expenseCategories.value.firstOrNull()
        }
        if (cat == null) {
            val missingLabel = if (diffPaisa > 0L) "an income" else "an expense"
            reportError("Create $missingLabel category in Settings before posting reconciliation")
            return
        }
        launchSafe(
            errorPrefix = "Could not record reconciliation adjustment",
            successMessage = "Reconciliation adjustment recorded"
        ) {
            repository.recordAccountReconciliation(
                accountId = accountId,
                diffPaisa = diffPaisa,
                categoryId = cat.id,
                note = trimmedNote
            )
        }
    }

    fun addCategory(name: String, type: CategoryType, iconKey: String, colorHex: String, limitPaisa: Long?) {
        if (name.isBlank()) {
            reportError("Category name cannot be blank")
            return
        }
        launchSafe("Could not create category", successMessage = "Category \"$name\" added") {
            repository.addCategory(name.trim(), type, iconKey, colorHex, limitPaisa)
        }
    }

    fun updateCategory(category: CategoryEntity) {
        launchSafe("Could not update category") {
            repository.updateCategory(category)
        }
    }

    fun addReservedAmount(title: String, amountPaisa: Long, targetDateEpochMs: Long?, note: String) {
        launchSafe("Could not add reserved amount") {
            repository.addReservedAmount(title, amountPaisa, targetDateEpochMs, note)
        }
    }

    fun toggleReservedAmountActive(reserved: ReservedAmountEntity) {
        launchSafe("Could not update reserved amount") {
            repository.toggleReservedAmountActive(reserved)
        }
    }

    fun deleteReservedAmount(reserved: ReservedAmountEntity) {
        launchSafe("Could not delete reserved amount") {
            repository.deleteReservedAmount(reserved)
        }
    }

    suspend fun createEncryptedBackup(passphrase: CharArray): File = withContext(Dispatchers.IO) {
        val bytes = repository.createEncryptedBackup(passphrase)
        val exportDir = File(getApplication<Application>().filesDir, "exports").apply { mkdirs() }
        val timeStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val backupFile = File(exportDir, "hisaab_backup_$timeStr.hisaab")
        backupFile.writeBytes(bytes)
        backupFile
    }

    suspend fun restoreEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        repository.restoreEncryptedBackup(bytes, passphrase).onSuccess {
            refreshWidgetsSoon()
        }
    }

    suspend fun exportJsonFile(): File {
        return repository.exportDataAsJsonFile()
    }

    suspend fun restoreDataFromJson(jsonString: String): Result<String> {
        return repository.restoreDataFromJson(jsonString).onSuccess {
            refreshWidgetsSoon()
        }
    }

    fun onVaultResetCompleted() {
        lastDeletedTransactions = emptyList()
        lastBatchDeletedTransactions = emptyList()
        lastDeletedNeed = null
        _bannerMessage.value = null
        repository.reloadPreferencesFromStorage()
        launchSafe("Unable to re-initialize local ledger") {
            repository.seedInitialDataIfNeeded()
        }
    }

    // --- Debts Actions ---
    fun createDebt(
        personName: String,
        direction: DebtDirection,
        amountPaisa: Long,
        dateEpochMs: Long,
        dueDateEpochMs: Long? = null,
        description: String = "",
        phoneNumber: String = "",
        notes: String = "",
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        kind: com.example.data.model.DebtKind = com.example.data.model.DebtKind.MONEY,
        itemDescription: String = "",
        itemQuantity: Double? = null,
        itemUnit: String = "",
        estimatedValuePaisa: Long? = null,
        receiptPath: String? = null,
        onSuccess: (Long) -> Unit = {}
    ) {
        if (personName.isBlank() || amountPaisa <= 0L) {
            reportError("Enter a person name and valid amount")
            return
        }
        launchSafe("Could not record debt") {
            val debtId = repository.createDebt(
                personName = personName.trim(),
                direction = direction,
                amountPaisa = amountPaisa,
                dateEpochMs = dateEpochMs,
                dueDateEpochMs = dueDateEpochMs,
                description = description,
                phoneNumber = phoneNumber,
                notes = notes,
                accountId = accountId,
                recordCashMovement = recordCashMovement,
                kind = kind,
                itemDescription = itemDescription,
                itemQuantity = itemQuantity,
                itemUnit = itemUnit,
                estimatedValuePaisa = estimatedValuePaisa,
                receiptPath = receiptPath
            )
            onSuccess(debtId)
        }
    }

    fun recordDebtRepayment(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        returnedItemQuantity: Double? = null,
        receiptPath: String? = null,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.recordDebtRepayment(
                    debtId = debtId,
                    amountPaisa = amountPaisa,
                    dateEpochMs = dateEpochMs,
                    accountId = accountId,
                    recordCashMovement = recordCashMovement,
                    note = note,
                    returnedItemQuantity = returnedItemQuantity,
                    receiptPath = receiptPath
                )
                refreshWidgetsSoon()
                onComplete(true, null)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Could not record repayment: ${e.message ?: "invalid amount"}")
                onComplete(false, e.message)
            }
        }
    }

    fun recordAdditionalAdvance(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        additionalItemQuantity: Double? = null,
        receiptPath: String? = null,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.recordAdditionalAdvance(
                    debtId = debtId,
                    amountPaisa = amountPaisa,
                    dateEpochMs = dateEpochMs,
                    accountId = accountId,
                    recordCashMovement = recordCashMovement,
                    note = note,
                    additionalItemQuantity = additionalItemQuantity,
                    receiptPath = receiptPath
                )
                refreshWidgetsSoon()
                onComplete(true, null)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Could not record additional amount: ${e.message ?: "invalid amount"}")
                onComplete(false, e.message)
            }
        }
    }

    fun settleDebtWithAdjustment(debtId: Long, reason: String, onComplete: () -> Unit = {}) {
        launchSafe("Could not settle debt", successMessage = "Debt marked as settled") {
            repository.settleDebtWithAdjustment(debtId, reason)
            onComplete()
        }
    }

    fun updateDebtDueDate(debtId: Long, newDueDateEpochMs: Long?) {
        launchSafe("Could not update due date") {
            repository.updateDebtDueDate(debtId, newDueDateEpochMs)
        }
    }

    fun updateDebtDetails(debtId: Long, personName: String, notes: String, phoneNumber: String) {
        launchSafe("Could not update debt details") {
            repository.updateDebtDetails(debtId, personName, notes, phoneNumber)
        }
    }

    fun deleteDebt(debtId: Long, onComplete: () -> Unit = {}) {
        launchSafe("Could not delete debt record") {
            repository.deleteDebt(debtId)
            onComplete()
        }
    }

    fun recordQuickExpense(
        title: String,
        amountPaisa: Long,
        categoryName: String,
        onSuccess: (String) -> Unit = {}
    ) {
        launchSafe("Could not log quick expense") {
            val accounts = activeAccounts.value
            val defaultAccount = accounts.firstOrNull { it.name.contains("Cash", ignoreCase = true) }
                ?: accounts.firstOrNull()
                ?: throw IllegalStateException("Create at least one wallet account in Settings first")

            val categories = expenseCategories.value
            val matchedCategory = categories.firstOrNull { it.name.contains(categoryName, ignoreCase = true) }
                ?: categories.firstOrNull { it.name.contains("Food", ignoreCase = true) }
                ?: categories.firstOrNull()
                ?: throw IllegalStateException("Create an expense category in Settings first")

            repository.recordExpense(
                amountPaisa = amountPaisa,
                fromAccountId = defaultAccount.id,
                categoryId = matchedCategory.id,
                note = title,
                dateEpochMs = System.currentTimeMillis()
            )
            onSuccess("Logged ${Money.formatPkr(amountPaisa)} for $title (${defaultAccount.name})")
        }
    }

    // --- Karz Installments ---
    fun getInstallmentsForDebt(debtId: Long): Flow<List<KarzInstallmentEntity>> =
        repository.getInstallmentsForDebtFlow(debtId).catchSafe(emptyList(), "installments")

    fun splitDebtIntoInstallments(
        debtId: Long,
        count: Int,
        isWeekly: Boolean,
        firstDueDateEpochDay: Long,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not create installment plan", successMessage = "Split into $count installments") {
            repository.splitDebtIntoInstallments(debtId, count, isWeekly, firstDueDateEpochDay)
            onComplete()
        }
    }

    fun recordKarzInstallmentPayment(
        installment: KarzInstallmentEntity,
        amountPaisa: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        dateEpochMs: Long,
        note: String,
        receiptPath: String? = null,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not record installment payment", successMessage = "Installment payment saved") {
            repository.recordKarzInstallmentPayment(
                installment = installment,
                amountPaisa = amountPaisa,
                accountId = accountId,
                recordCashMovement = recordCashMovement,
                dateEpochMs = dateEpochMs,
                note = note,
                receiptPath = receiptPath
            )
            onComplete()
        }
    }

    fun rescheduleInstallment(
        installment: KarzInstallmentEntity,
        newDueDateEpochDay: Long,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not reschedule installment", successMessage = "Installment rescheduled") {
            repository.rescheduleInstallment(installment, newDueDateEpochDay)
            onComplete()
        }
    }

    fun attachReceiptToDebtEvent(
        eventId: Long,
        receiptPath: String?,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not update event receipt", successMessage = "Receipt saved") {
            repository.attachReceiptToDebtEvent(eventId, receiptPath)
            onComplete()
        }
    }

    fun scheduleKarzReminder(
        debtId: Long,
        title: String,
        dateEpochDay: Long,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not schedule reminder", successMessage = "Added to Dues Calendar & reminders") {
            repository.scheduleKarzReminder(debtId, title, dateEpochDay)
            onComplete()
        }
    }

    // --- Kameti (Committee Savings) ---
    fun getContributionsForKameti(kametiId: Long): Flow<List<KametiContributionEntity>> =
        repository.getContributionsForKametiFlow(kametiId).catchSafe(emptyList(), "kameti contributions")

    fun getPayoutForKameti(kametiId: Long): Flow<KametiPayoutEntity?> =
        repository.getPayoutForKametiFlow(kametiId).catchSafe(null, "kameti payout")

    fun createKameti(
        name: String,
        memberCount: Int,
        contributionPaisa: Long,
        cadence: KametiCadence,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        note: String,
        customIntervalDays: Int? = null,
        memberNames: List<String> = emptyList(),
        onComplete: (Long) -> Unit = {}
    ) {
        launchSafe("Could not create committee pool", successMessage = "Committee \"$name\" created") {
            val id = repository.createKameti(
                name = name.trim(),
                memberCount = memberCount,
                contributionPaisa = contributionPaisa,
                cadence = cadence,
                startDateEpochDay = startDateEpochDay,
                totalInstallments = totalInstallments,
                myPayoutInstallment = myPayoutInstallment,
                expectedPayoutPaisa = expectedPayoutPaisa,
                note = note,
                customIntervalDays = customIntervalDays,
                memberNames = memberNames
            )
            onComplete(id)
        }
    }

    fun recordKametiContribution(
        contributionId: Long,
        accountId: Long,
        amountPaisa: Long,
        dateEpochDay: Long,
        note: String,
        receiptPath: String? = null,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not record committee contribution", successMessage = "Contribution recorded") {
            repository.recordKametiContribution(contributionId, accountId, amountPaisa, dateEpochDay, note, receiptPath)
            onComplete()
        }
    }

    fun updateKametiContributionDueDate(
        contributionId: Long,
        newDueDateEpochDay: Long,
        shiftFollowingPending: Boolean = false
    ) {
        launchSafe("Could not reschedule contribution", successMessage = "Contribution due date updated") {
            repository.updateKametiContributionDueDate(contributionId, newDueDateEpochDay, shiftFollowingPending)
        }
    }

    fun updateKametiContributionStatus(
        contributionId: Long,
        targetStatus: ContributionStatus,
        isDelayed: Boolean = false,
        reason: String = ""
    ) {
        launchSafe("Could not update contribution status") {
            repository.updateKametiContributionStatus(contributionId, targetStatus, isDelayed, reason)
        }
    }

    fun attachReceiptToKametiContribution(contributionId: Long, receiptPath: String?) {
        launchSafe("Could not update contribution receipt", successMessage = "Contribution receipt saved") {
            repository.attachReceiptToKametiContribution(contributionId, receiptPath)
        }
    }

    fun updateKametiSchedule(
        kametiId: Long,
        name: String,
        contributionPaisa: Long,
        cadence: KametiCadence,
        customIntervalDays: Int?,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        memberNames: List<String>,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not update committee schedule", successMessage = "Committee schedule updated") {
            repository.updateKametiSchedule(
                kametiId = kametiId,
                name = name,
                contributionPaisa = contributionPaisa,
                cadence = cadence,
                customIntervalDays = customIntervalDays,
                startDateEpochDay = startDateEpochDay,
                totalInstallments = totalInstallments,
                myPayoutInstallment = myPayoutInstallment,
                expectedPayoutPaisa = expectedPayoutPaisa,
                memberNames = memberNames,
                note = note
            )
            onComplete()
        }
    }

    fun claimKametiPayout(
        payoutId: Long,
        kametiId: Long,
        accountId: Long,
        receivedAmountPaisa: Long,
        dateEpochDay: Long,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not claim committee payout", successMessage = "Payout credited to wallet") {
            repository.claimKametiPayout(payoutId, kametiId, accountId, receivedAmountPaisa, dateEpochDay, note)
            onComplete()
        }
    }

    fun archiveKameti(kametiId: Long, onComplete: () -> Unit = {}) {
        launchSafe("Could not archive committee", successMessage = "Committee archived") {
            repository.archiveKameti(kametiId)
            onComplete()
        }
    }

    // --- Zakat & Charity ---
    val charityRecords: StateFlow<List<CharityRecordEntity>> = repository.getAllCharityRecordsFlow()
        .stateInSafe(emptyList(), "charity records")

    val zakatCalculations: StateFlow<List<ZakatCalculationEntity>> = repository.getAllZakatCalculationsFlow()
        .stateInSafe(emptyList(), "zakat snapshots")

    fun saveZakatCalculation(
        calculation: ZakatCalculationEntity,
        onComplete: (Long) -> Unit = {}
    ) {
        launchSafe(
            errorPrefix = "Could not save Zakat snapshot",
            successMessage = "Zakat snapshot saved",
            refreshWidgets = false
        ) {
            val id = repository.saveZakatCalculation(calculation)
            onComplete(id)
        }
    }

    fun recordCharityPayment(
        category: CharityCategory,
        recipientName: String,
        amountPaisa: Long,
        dateEpochDay: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String,
        zakatCalculationId: Long? = null,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not record charity payment", successMessage = "Charity payment logged") {
            repository.recordCharityPayment(
                category = category,
                recipientName = recipientName,
                amountPaisa = amountPaisa,
                dateEpochDay = dateEpochDay,
                accountId = accountId,
                recordCashMovement = recordCashMovement,
                note = note,
                zakatCalculationId = zakatCalculationId
            )
            onComplete()
        }
    }

    // --- Category Budgets ---
    val categoryBudgets: StateFlow<List<CategoryBudgetEntity>> = repository.getAllCategoryBudgetsFlow()
        .stateInSafe(emptyList(), "category budgets")

    fun saveCategoryBudget(
        categoryId: Long,
        monthKey: String,
        limitPaisa: Long,
        onComplete: () -> Unit = {}
    ) {
        launchSafe("Could not save category budget", successMessage = "Monthly budget updated") {
            repository.saveCategoryBudget(categoryId, monthKey, limitPaisa)
            onComplete()
        }
    }

    val customBankRules: StateFlow<List<com.example.core.sms.CustomBankRule>> = repository.customBankRules
        .stateInSafe(emptyList(), "bank rules")

    fun saveCustomBankRule(rule: com.example.core.sms.CustomBankRule) {
        repository.saveCustomBankRule(rule)
    }

    fun deleteCustomBankRule(ruleId: String) {
        repository.deleteCustomBankRule(ruleId)
    }

    val importHistory: StateFlow<List<com.example.data.database.ImportHistoryRecord>> = repository.getImportHistoryFlow(50)
        .stateInSafe(emptyList(), "import history")

    suspend fun hasImportFingerprint(fingerprint: String): Boolean {
        return try {
            repository.hasImportFingerprint(fingerprint)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun getDuplicateImportDetail(fingerprint: String): com.example.data.database.ImportHistoryRecord? {
        return try {
            repository.getDuplicateImportDetail(fingerprint)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    fun importBankTransaction(
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        note: String,
        dateEpochMs: Long,
        fingerprint: String,
        categoryId: Long? = null,
        allowDuplicate: Boolean = false,
        onComplete: (Long) -> Unit = {}
    ) {
        launchSafe("Could not import bank SMS entry", successMessage = "Bank message imported") {
            val txId = repository.importBankTransaction(
                type = type,
                amountPaisa = amountPaisa,
                accountId = accountId,
                note = note,
                dateEpochMs = dateEpochMs,
                fingerprint = fingerprint,
                categoryId = categoryId,
                allowDuplicate = allowDuplicate
            )
            onComplete(txId)
        }
    }

    // --- Custom User Reminders ---
    fun addUserReminder(title: String, dateEpochDay: Long, onComplete: () -> Unit = {}) {
        if (title.isBlank()) {
            reportError("Reminder title cannot be blank")
            return
        }
        launchSafe("Could not save reminder", successMessage = "Reminder saved") {
            repository.addUserReminder(title, dateEpochDay)
            onComplete()
        }
    }

    fun toggleUserReminderDone(reminderId: Long) {
        launchSafe("Could not update reminder", successMessage = "Reminder completed") {
            repository.toggleUserReminderDone(reminderId)
        }
    }

    fun deleteUserReminder(reminderId: Long) {
        launchSafe("Could not delete reminder", successMessage = "Reminder removed") {
            repository.deleteUserReminder(reminderId)
        }
    }

    fun observeDuesRange(fromDay: Long, toDay: Long): Flow<List<com.example.core.dues.DueItem>> =
        repository.observeDuesRange(fromDay, toDay).catchSafe(emptyList(), "dues calendar")
}
