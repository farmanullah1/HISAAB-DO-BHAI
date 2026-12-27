package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.backup.BackupRestoreSummary
import com.example.core.backup.BackupVerificationReport
import com.example.core.export.StatementExporter
import com.example.core.export.StatementFormat
import com.example.core.money.PkrFormatter
import com.example.data.database.ImportHistoryRecord
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.repository.BackupRepository
import com.example.data.repository.HisaabRepository
import com.example.data.repository.TransactionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LedgerTransactionsDelegate(
    private val application: Application,
    private val repository: HisaabRepository,
    private val transactionRepository: TransactionRepository,
    private val backupRepository: BackupRepository,
    private val runner: ViewModelActionRunner,
    val activeAccounts: StateFlow<List<AccountEntity>>,
    val accountsWithBalances: StateFlow<List<AccountWithBalance>>,
    val expenseCategories: StateFlow<List<CategoryEntity>>,
    val incomeCategories: StateFlow<List<CategoryEntity>>
) {
    private var lastDeletedTransactions: List<TransactionEntity> = emptyList()
    private var lastBatchDeletedTransactions: List<TransactionEntity> = emptyList()

    val transactions: StateFlow<List<TransactionItem>> =
        runner.stateInSafe(repository.transactionsWithDetails, emptyList(), "transactions")

    val allCategories: StateFlow<List<CategoryEntity>> =
        runner.stateInSafe(repository.allCategories, emptyList(), "categories")

    val recurringRules: StateFlow<List<RecurringRuleEntity>> =
        runner.stateInSafe(repository.recurringRules, emptyList(), "recurring rules")

    val categoryBudgets: StateFlow<List<CategoryBudgetEntity>> =
        runner.stateInSafe(repository.getAllCategoryBudgetsFlow(), emptyList(), "category budgets")

    val importHistory: StateFlow<List<ImportHistoryRecord>> =
        runner.stateInSafe(repository.getImportHistoryFlow(50), emptyList(), "import history")

    fun clearUndoCaches() {
        lastDeletedTransactions = emptyList()
        lastBatchDeletedTransactions = emptyList()
    }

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
            runner.reportError("Enter an amount greater than zero")
            onError()
            return
        }
        runner.launchSafe(
            errorPrefix = "Could not save expense",
            retryAction = { recordExpense(amountPaisa, fromAccountId, categoryId, note, dateEpochMs, receiptPath, receiptPaths = receiptPaths) },
            onFailure = onError
        ) {
            transactionRepository.recordExpense(amountPaisa, fromAccountId, categoryId, note, dateEpochMs, receiptPath, receiptPaths = receiptPaths)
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
            runner.reportError("Enter an amount greater than zero")
            onError()
            return
        }
        runner.launchSafe(
            errorPrefix = "Could not save income",
            retryAction = { recordIncome(amountPaisa, toAccountId, categoryId, note, dateEpochMs, receiptPath, receiptPaths = receiptPaths) },
            onFailure = onError
        ) {
            transactionRepository.recordIncome(amountPaisa, toAccountId, categoryId, note, dateEpochMs, receiptPath, receiptPaths = receiptPaths)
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
            runner.reportError("Enter a transfer amount greater than zero")
            onError()
            return
        }
        if (fromAccountId == toAccountId) {
            runner.reportError("Choose two different accounts for a transfer")
            onError()
            return
        }
        runner.launchSafe(
            errorPrefix = "Could not record transfer",
            retryAction = { recordTransfer(amountPaisa, fromAccountId, toAccountId, note, dateEpochMs) },
            onFailure = onError
        ) {
            transactionRepository.recordTransfer(amountPaisa, fromAccountId, toAccountId, note, dateEpochMs)
            onComplete()
        }
    }

    fun deleteTransaction(txId: Long) {
        runner.launchSafe("Could not delete transaction") {
            lastDeletedTransactions = transactionRepository.deleteTransactionGroup(txId)
        }
    }

    fun undoDeleteTransaction() {
        val txs = lastDeletedTransactions
        if (txs.isEmpty()) return
        runner.launchSafe("Could not restore deleted transaction") {
            transactionRepository.restoreTransactions(txs)
            lastDeletedTransactions = emptyList()
        }
    }

    fun batchDeleteTransactions(txIds: Set<Long>, onComplete: (Int) -> Unit = {}) {
        if (txIds.isEmpty()) return
        runner.launchSafe("Could not delete selected transactions") {
            val deleted = transactionRepository.batchDeleteTransactions(txIds)
            lastBatchDeletedTransactions = deleted
            onComplete(deleted.size)
        }
    }

    fun undoBatchDeleteTransactions() {
        val txs = lastBatchDeletedTransactions
        if (txs.isEmpty()) return
        runner.launchSafe("Could not restore deleted transactions", successMessage = "Restored ${txs.size} transactions") {
            transactionRepository.restoreTransactions(txs)
            lastBatchDeletedTransactions = emptyList()
        }
    }

    fun batchAddTagToTransactions(txIds: Set<Long>, tag: String, onComplete: (Int) -> Unit = {}) {
        if (txIds.isEmpty()) return
        runner.launchSafe("Could not tag selected transactions") {
            val count = transactionRepository.batchAddTagToTransactions(txIds, tag)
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
            runner.reportError("Amount must be greater than zero")
            onError()
            return
        }
        runner.launchSafe(errorPrefix = "Could not update transaction", onFailure = onError) {
            transactionRepository.updateTransaction(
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
        runner.catchSafe(transactionRepository.getReceiptsForTransactionFlow(transactionId), emptyList(), "receipts")

    fun addReceiptToTransaction(txId: Long, path: String) {
        runner.launchSafe("Could not attach receipt", refreshWidgets = false) {
            val added = transactionRepository.addReceiptToTransaction(txId, path)
            if (!added) {
                runner.reportError("Maximum ${HisaabRepository.MAX_RECEIPTS_PER_TRANSACTION} receipts per transaction")
            }
        }
    }

    fun removeReceiptFromTransaction(txId: Long, receiptId: Long) {
        runner.launchSafe("Could not remove receipt", refreshWidgets = false) {
            transactionRepository.removeReceiptFromTransaction(txId, receiptId)
        }
    }

    suspend fun saveReceiptImage(uri: Uri): String? {
        return try {
            transactionRepository.saveReceiptImage(uri)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            runner.reportError("Could not attach receipt image: ${t.message ?: "unsupported file"}")
            null
        }
    }

    suspend fun exportStatement(
        periodLabel: String,
        filteredTransactions: List<TransactionItem>,
        format: StatementFormat,
        scopedAccountId: Long? = null
    ): File {
        val accounts = StatementExporter.scopeAccounts(accountsWithBalances.value, scopedAccountId)
        return when (format) {
            StatementFormat.PDF ->
                StatementExporter.exportPdf(application, periodLabel, filteredTransactions, accounts)
            StatementFormat.CSV ->
                StatementExporter.exportCsv(application, periodLabel, filteredTransactions, accounts)
        }
    }

    fun confirmRecurringPayment(occurrenceId: Long) {
        runner.launchSafe("Could not confirm scheduled payment", successMessage = "Payment posted to ledger") {
            repository.confirmRecurringPayment(occurrenceId)
        }
    }

    fun skipRecurringPayment(occurrenceId: Long) {
        runner.launchSafe("Could not skip scheduled payment") {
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
            runner.reportError("Enter a rule title and valid amount")
            return
        }
        runner.launchSafe("Could not create recurring rule", successMessage = "Added recurring rule \"$title\"") {
            repository.addRecurringRule(title.trim(), type, amountPaisa, accountId, categoryId, frequency, startDateEpochMs, note)
        }
    }

    fun updateRecurringRule(rule: RecurringRuleEntity) {
        if (rule.title.isBlank() || rule.amountPaisa <= 0L) {
            runner.reportError("Enter a rule title and valid amount")
            return
        }
        runner.launchSafe("Could not update recurring rule", successMessage = "Updated \"${rule.title.trim()}\"") {
            repository.updateRecurringRule(rule)
        }
    }

    fun toggleRecurringRuleActive(rule: RecurringRuleEntity) {
        val nextActive = !rule.isActive
        val message = if (nextActive) "Resumed \"${rule.title}\"" else "Paused \"${rule.title}\""
        runner.launchSafe("Could not update rule status", successMessage = message) {
            repository.setRecurringRuleActive(rule, nextActive)
        }
    }

    fun deleteRecurringRule(rule: RecurringRuleEntity) {
        runner.launchSafe("Could not remove recurring rule") {
            repository.deleteRecurringRule(rule)
        }
    }

    fun upsertOnboardingAccount(
        name: String,
        type: AccountType,
        openingBalancePaisa: Long,
        colorHex: String,
        allowOverdraft: Boolean = false
    ) {
        if (name.isBlank()) {
            runner.reportError("Account name cannot be blank")
            return
        }
        runner.launchSafe("Could not save starting wallet") {
            repository.upsertOnboardingAccount(name.trim(), type, openingBalancePaisa, colorHex, allowOverdraft)
        }
    }

    fun addAccount(
        name: String,
        type: AccountType,
        openingBalancePaisa: Long,
        colorHex: String,
        allowOverdraft: Boolean = false
    ) {
        if (name.isBlank()) {
            runner.reportError("Account name cannot be blank")
            return
        }
        runner.launchSafe("Could not create account", successMessage = "Account \"$name\" added") {
            repository.addAccount(name.trim(), type, openingBalancePaisa, colorHex, allowOverdraft)
        }
    }

    fun updateAccount(account: AccountEntity) {
        runner.launchSafe("Could not update account") {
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
            runner.reportError("Create $missingLabel category in Settings before posting reconciliation")
            return
        }
        runner.launchSafe(
            errorPrefix = "Could not record reconciliation adjustment",
            successMessage = "Reconciliation adjustment recorded"
        ) {
            repository.recordAccountReconciliation(accountId, diffPaisa, cat.id, trimmedNote)
        }
    }

    fun addCategory(name: String, type: CategoryType, iconKey: String, colorHex: String, limitPaisa: Long?) {
        if (name.isBlank()) {
            runner.reportError("Category name cannot be blank")
            return
        }
        runner.launchSafe("Could not create category", successMessage = "Category \"$name\" added") {
            repository.addCategory(name.trim(), type, iconKey, colorHex, limitPaisa)
        }
    }

    fun updateCategory(category: CategoryEntity) {
        runner.launchSafe("Could not update category") {
            repository.updateCategory(category)
        }
    }

    fun saveCategoryBudget(
        categoryId: Long,
        monthKey: String,
        limitPaisa: Long,
        rolloverEnabled: Boolean = false,
        carryoverPaisa: Long = 0L,
        ledgerId: Long = 1L,
        onComplete: () -> Unit = {}
    ) {
        runner.launchSafe("Could not save category budget", successMessage = "Monthly budget updated") {
            repository.saveCategoryBudget(categoryId, monthKey, limitPaisa, rolloverEnabled, carryoverPaisa, ledgerId)
            onComplete()
        }
    }

    fun recordQuickExpense(
        title: String,
        amountPaisa: Long,
        categoryName: String,
        onSuccess: (String) -> Unit = {}
    ) {
        runner.launchSafe("Could not log quick expense") {
            val accounts = activeAccounts.value
            val defaultAccount = accounts.firstOrNull { it.name.contains("Cash", ignoreCase = true) }
                ?: accounts.firstOrNull()
                ?: throw IllegalStateException("Create at least one wallet account in Settings first")

            val categories = expenseCategories.value
            val matchedCategory = categories.firstOrNull { it.name.contains(categoryName, ignoreCase = true) }
                ?: categories.firstOrNull { it.name.contains("Food", ignoreCase = true) }
                ?: categories.firstOrNull()
                ?: throw IllegalStateException("Create an expense category in Settings first")

            transactionRepository.recordExpense(
                amountPaisa = amountPaisa,
                fromAccountId = defaultAccount.id,
                categoryId = matchedCategory.id,
                note = title,
                dateEpochMs = System.currentTimeMillis()
            )
            onSuccess("Logged ${PkrFormatter.formatPaisa(amountPaisa)} for $title (${defaultAccount.name})")
        }
    }

    suspend fun hasImportFingerprint(fingerprint: String): Boolean {
        return try {
            transactionRepository.hasImportFingerprint(fingerprint)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun getDuplicateImportDetail(fingerprint: String): ImportHistoryRecord? {
        return try {
            transactionRepository.getDuplicateImportDetail(fingerprint)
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
        runner.launchSafe("Could not import bank SMS entry", successMessage = "Bank message imported") {
            val txId = transactionRepository.importBankTransaction(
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

    suspend fun createEncryptedBackup(passphrase: CharArray): File = withContext(Dispatchers.IO) {
        val bytes = backupRepository.createEncryptedBackup(passphrase)
        val exportDir = File(application.filesDir, "exports").apply { mkdirs() }
        val timeStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val backupFile = File(exportDir, "hisaab_backup_$timeStr.hisaab")
        backupFile.writeBytes(bytes)
        backupFile
    }

    suspend fun verifyEncryptedBackup(bytes: ByteArray, passphrase: CharArray): Result<BackupVerificationReport> =
        withContext(Dispatchers.IO) { backupRepository.verifyEncryptedBackup(bytes, passphrase) }

    suspend fun restoreEncryptedBackup(bytes: ByteArray, passphrase: CharArray): Result<BackupRestoreSummary> =
        withContext(Dispatchers.IO) {
            backupRepository.restoreEncryptedBackup(bytes, passphrase).onSuccess {
                runner.refreshWidgetsSoon()
            }
        }

    suspend fun exportJsonFile(): File = backupRepository.exportDataAsJsonFile()

    suspend fun verifyBackupJson(jsonString: String): Result<BackupVerificationReport> =
        backupRepository.verifyBackupJson(jsonString)

    suspend fun restoreDataFromJson(jsonString: String): Result<String> =
        backupRepository.restoreDataFromJson(jsonString).onSuccess {
            runner.refreshWidgetsSoon()
        }
}

class TransactionsViewModel(
    application: Application,
    repository: HisaabRepository = HisaabRepository.getInstance(application)
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, HisaabRepository.getInstance(application))

    private val runner = ViewModelActionRunner(application, viewModelScope)
    private val accountsWithBalances: StateFlow<List<AccountWithBalance>> =
        runner.stateInSafe(repository.accountsWithBalances, emptyList(), "wallets")
    private val activeAccounts: StateFlow<List<AccountEntity>> =
        runner.stateInSafe(accountsWithBalances.map { list -> list.map { it.account } }, emptyList(), "active accounts")
    private val expenseCategories: StateFlow<List<CategoryEntity>> =
        runner.stateInSafe(repository.getCategoriesByType(CategoryType.EXPENSE), emptyList(), "expense categories")
    private val incomeCategories: StateFlow<List<CategoryEntity>> =
        runner.stateInSafe(repository.getCategoriesByType(CategoryType.INCOME), emptyList(), "income categories")

    val delegate = LedgerTransactionsDelegate(
        application = application,
        repository = repository,
        transactionRepository = repository.transactionRepository,
        backupRepository = repository.backupRepository,
        runner = runner,
        activeAccounts = activeAccounts,
        accountsWithBalances = accountsWithBalances,
        expenseCategories = expenseCategories,
        incomeCategories = incomeCategories
    )
    val bannerMessage = runner.bannerMessage
}
