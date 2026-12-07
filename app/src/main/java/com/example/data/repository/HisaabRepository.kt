package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.room.withTransaction
import com.example.core.backup.BackupJsonValidator
import com.example.core.backup.BackupManager
import com.example.core.backup.BackupRestoreSummary
import com.example.core.backup.exportAllDataAsJson
import com.example.core.backup.restoreAllDataFromJson
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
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
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.KarzSummary
import com.example.data.model.MonthlySummary
import com.example.data.model.NeedEntity
import com.example.data.model.OccurrenceStatus
import com.example.data.model.PendingRecurringItem
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringOccurrenceEntity
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.ZakatCalculationEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

class HisaabRepository(
    context: Context,
    private val dao: HisaabDao,
    private val database: HisaabDatabase? = null
) {
    private val context: Context = context.applicationContext

    private val db: HisaabDatabase by lazy {
        database ?: runCatching {
            val field = dao.javaClass.getDeclaredField("__db")
            field.isAccessible = true
            field.get(dao) as? HisaabDatabase
        }.getOrNull() ?: HisaabDatabase.getInstance(this.context)
    }

    private val preferencesStore = AppPreferencesStore(this.context)
    private val karzLedgerRepository = KarzLedgerRepository(dao) { db }
    private val kametiZakatRepository = KametiZakatRepository(dao) { db }
    private val goalsNeedsRepository = GoalsNeedsRepository(dao) { db }
    private val seedMutex = Mutex()

    val privacyMode: Flow<Boolean> = preferencesStore.privacyMode
    fun setPrivacyMode(enabled: Boolean) = preferencesStore.setPrivacyMode(enabled)

    val themeMode: Flow<com.example.ui.theme.ThemeMode> = preferencesStore.themeMode
    fun setThemeMode(mode: com.example.ui.theme.ThemeMode) = preferencesStore.setThemeMode(mode)

    val amoledMode: Flow<Boolean> = preferencesStore.amoledMode
    fun setAmoledMode(enabled: Boolean) = preferencesStore.setAmoledMode(enabled)

    val accentPreset: Flow<com.example.ui.theme.AccentPreset> = preferencesStore.accentPreset
    fun setAccentPreset(preset: com.example.ui.theme.AccentPreset) = preferencesStore.setAccentPreset(preset)

    val reduceMotion: Flow<Boolean> = preferencesStore.reduceMotion
    fun setReduceMotion(enabled: Boolean) = preferencesStore.setReduceMotion(enabled)

    val reduceTransparency: Flow<Boolean> = preferencesStore.reduceTransparency
    fun setReduceTransparency(enabled: Boolean) = preferencesStore.setReduceTransparency(enabled)

    val useWallpaperColors: Flow<Boolean> = preferencesStore.useWallpaperColors
    fun setUseWallpaperColors(enabled: Boolean) = preferencesStore.setUseWallpaperColors(enabled)

    val homeLayoutConfig: Flow<List<com.example.core.finance.HomeSectionItemConfig>> = preferencesStore.homeLayoutConfig
    fun updateHomeLayoutConfig(items: List<com.example.core.finance.HomeSectionItemConfig>) =
        preferencesStore.updateHomeLayoutConfig(items)
    fun resetHomeLayoutConfig() = preferencesStore.resetHomeLayoutConfig()

    val dismissedAlertIds: Flow<Set<String>> = preferencesStore.dismissedAlertIds
    fun dismissSmartAlert(id: String) = preferencesStore.dismissSmartAlert(id)
    fun resetDismissedAlerts() = preferencesStore.resetDismissedAlerts()

    val lastBackupEpochMs: Flow<Long?> = preferencesStore.lastBackupEpochMs
    fun markBackupCompleted(epochMs: Long = System.currentTimeMillis()) =
        preferencesStore.markBackupCompleted(epochMs)

    val pinnedPlanRoutes: Flow<Set<String>> = preferencesStore.pinnedPlanRoutes
    fun togglePinPlanRoute(routeKey: String) = preferencesStore.togglePinPlanRoute(routeKey)

    val recentPlanRoutes: Flow<List<String>> = preferencesStore.recentPlanRoutes
    fun recordRecentPlanRoute(routeKey: String) = preferencesStore.recordRecentPlanRoute(routeKey)

    val pinnedWalletIds: Flow<Set<Long>> = preferencesStore.pinnedWalletIds
    fun togglePinWallet(accountId: Long) = preferencesStore.togglePinWallet(accountId)

    val customBankRules: Flow<List<com.example.core.sms.CustomBankRule>> = preferencesStore.customBankRules
    fun saveCustomBankRule(rule: com.example.core.sms.CustomBankRule) = preferencesStore.saveCustomBankRule(rule)
    fun deleteCustomBankRule(ruleId: String) = preferencesStore.deleteCustomBankRule(ruleId)

    fun getImportHistoryFlow(limit: Int = 50): Flow<List<com.example.data.database.ImportHistoryRecord>> =
        dao.getImportHistoryFlow(limit)

    val recentAuditLogs: Flow<List<com.example.data.model.AuditLogEntity>> = dao.getRecentAuditLogsFlow(200)

    fun reloadPreferencesFromStorage() = preferencesStore.reloadPreferencesFromStorage()

    suspend fun seedInitialDataIfNeeded() = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            if (preferencesStore.isSeededV2()) {
                com.example.core.receipt.ReceiptPathMigrator.runIfNeeded(context, db)
                checkAndGenerateRecurringOccurrences()
                return@withLock
            }

            migrateCashAndWalletIfNeeded()

            if (dao.getAccountsCount() == 0) {
                dao.insertAccount(
                    AccountEntity(
                        name = "Cash Wallet",
                        type = AccountType.CASH_WALLET,
                        openingBalancePaisa = 0L,
                        colorHex = "#7C9A6B"
                    )
                )
            }

            if (dao.getCategoriesCount() == 0) {
                val defaultCategories = listOf(
                    CategoryEntity(name = "Food & Dining", type = CategoryType.EXPENSE, iconKey = "restaurant", colorHex = "#E07A5F"),
                    CategoryEntity(name = "Groceries", type = CategoryType.EXPENSE, iconKey = "shopping_cart", colorHex = "#81B29A"),
                    CategoryEntity(name = "Fuel & Transport", type = CategoryType.EXPENSE, iconKey = "directions_car", colorHex = "#F2CC8F"),
                    CategoryEntity(name = "Bills & Utilities", type = CategoryType.EXPENSE, iconKey = "receipt_long", colorHex = "#3D5A80"),
                    CategoryEntity(name = "Rent & Housing", type = CategoryType.EXPENSE, iconKey = "home", colorHex = "#9B5DE5"),
                    CategoryEntity(name = "Healthcare", type = CategoryType.EXPENSE, iconKey = "medical_services", colorHex = "#E76F51"),
                    CategoryEntity(name = "Shopping", type = CategoryType.EXPENSE, iconKey = "shopping_bag", colorHex = "#F4A261"),
                    CategoryEntity(name = "Education", type = CategoryType.EXPENSE, iconKey = "school", colorHex = "#2A9D8F"),
                    CategoryEntity(name = "Other Expense", type = CategoryType.EXPENSE, iconKey = "more_horiz", colorHex = "#8A8F99"),
                    CategoryEntity(name = "Salary", type = CategoryType.INCOME, iconKey = "payments", colorHex = "#6BA88A"),
                    CategoryEntity(name = "Freelance", type = CategoryType.INCOME, iconKey = "laptop", colorHex = "#457B9D"),
                    CategoryEntity(name = "Gift", type = CategoryType.INCOME, iconKey = "redeem", colorHex = "#E9C46A"),
                    CategoryEntity(name = "Refund", type = CategoryType.INCOME, iconKey = "replay", colorHex = "#A8DADC"),
                    CategoryEntity(name = "Other Income", type = CategoryType.INCOME, iconKey = "more_horiz", colorHex = "#8A8F99")
                )
                dao.insertCategories(defaultCategories)
            }

            preferencesStore.markSeededV2()
            com.example.core.receipt.ReceiptPathMigrator.runIfNeeded(context, db)
            checkAndGenerateRecurringOccurrences()
        }
    }

    /**
     * Idempotent migration to safely merge separate "Cash" and "Wallet" into "Cash Wallet".
     */
    suspend fun migrateCashAndWalletIfNeeded() = withContext(Dispatchers.IO) {
        val accounts = dao.getAllAccountsList()
        val cashAcc = accounts.firstOrNull { it.name.equals("Cash", ignoreCase = true) }
        val walletAcc = accounts.firstOrNull { it.name.equals("Wallet", ignoreCase = true) }

        if (cashAcc != null && walletAcc != null) {
            // Merge Wallet into Cash, and rename Cash to "Cash Wallet"
            val mergedOpeningPaisa = cashAcc.openingBalancePaisa + walletAcc.openingBalancePaisa
            val unifiedCashWallet = cashAcc.copy(
                name = "Cash Wallet",
                type = AccountType.CASH_WALLET,
                openingBalancePaisa = mergedOpeningPaisa
            )
            dao.updateAccount(unifiedCashWallet)

            // Re-point transactions
            dao.repointTransactionsFromAccount(walletAcc.id, unifiedCashWallet.id)
            dao.repointTransactionsToAccount(walletAcc.id, unifiedCashWallet.id)
            dao.removeSelfTransfers(unifiedCashWallet.id)
            dao.repointRecurringRulesAccount(walletAcc.id, unifiedCashWallet.id)

            // Delete redundant wallet account
            dao.deleteAccountById(walletAcc.id)
        } else if (cashAcc != null && !cashAcc.name.equals("Cash Wallet", ignoreCase = true)) {
            // Rename standalone "Cash" to "Cash Wallet"
            dao.updateAccount(cashAcc.copy(name = "Cash Wallet", type = AccountType.CASH_WALLET))
        } else if (walletAcc != null && !walletAcc.name.equals("Cash Wallet", ignoreCase = true)) {
            // Rename standalone "Wallet" to "Cash Wallet"
            dao.updateAccount(walletAcc.copy(name = "Cash Wallet", type = AccountType.CASH_WALLET))
        }
    }

    val totalBalancePaisa: Flow<Long> = dao.getTotalBalanceFlow().map { it ?: 0L }

    val activeReservedTotalPaisa: Flow<Long> = dao.getActiveReservedTotalFlow().map { it ?: 0L }

    val remainingBalancePaisa: Flow<Long> = combine(
        totalBalancePaisa,
        activeReservedTotalPaisa
    ) { total, reserved ->
        total - reserved
    }.flowOn(Dispatchers.IO)

    val reservedAmounts: Flow<List<ReservedAmountEntity>> = dao.getAllReservedAmountsFlow()

    val accountsWithBalances: Flow<List<AccountWithBalance>> = combine(
        dao.getActiveAccountsFlow(),
        dao.getAllAccountBalancesFlow()
    ) { accounts, balances ->
        val balanceMap = balances.associate { it.accountId to it.balancePaisa }
        accounts.map { account ->
            AccountWithBalance(
                account = account,
                balancePaisa = balanceMap[account.id] ?: account.openingBalancePaisa
            )
        }
    }.flowOn(Dispatchers.IO)

    val allAccounts: Flow<List<AccountEntity>> = dao.getAllAccountsFlow()

    fun getCategoriesByType(type: CategoryType): Flow<List<CategoryEntity>> =
        dao.getCategoriesByTypeFlow(type)

    val allCategories: Flow<List<CategoryEntity>> = dao.getAllCategoriesFlow()

    val transactionsWithDetails: Flow<List<TransactionItem>> = combine(
        dao.getAllTransactionsFlow(),
        dao.getAllCategoriesFlow(),
        dao.getAllAccountsFlow()
    ) { transactions, categories, accounts ->
        val catMap = categories.associateBy { it.id }
        val accMap = accounts.associateBy { it.id }

        val pairedTransferGroups = transactions
            .filter { it.type == TransactionType.TRANSFER && !it.transferId.isNullOrBlank() && it.voidedAtEpochMs == null }
            .groupBy { it.transferId ?: "" }
            .filterKeys { it.isNotBlank() }
            .filterValues { it.size >= 2 }
        val emittedTransferGroups = HashSet<String>()

        transactions.mapNotNull { tx ->
            val groupId = tx.transferId
            val displayTx = if (
                tx.type == TransactionType.TRANSFER &&
                !groupId.isNullOrBlank() &&
                tx.voidedAtEpochMs == null &&
                pairedTransferGroups.containsKey(groupId)
            ) {
                if (!emittedTransferGroups.add(groupId)) {
                    return@mapNotNull null
                }
                val legs = pairedTransferGroups[groupId] ?: return@mapNotNull null
                val primary = legs.firstOrNull { it.fromAccountId != null } ?: legs.first()
                primary.copy(
                    fromAccountId = legs.firstNotNullOfOrNull { it.fromAccountId } ?: primary.fromAccountId,
                    toAccountId = legs.firstNotNullOfOrNull { it.toAccountId } ?: primary.toAccountId
                )
            } else {
                tx
            }

            val cat = displayTx.categoryId?.let { catMap[it] }
            val fromAcc = displayTx.fromAccountId?.let { accMap[it] }
            val toAcc = displayTx.toAccountId?.let { accMap[it] }

            TransactionItem(
                transaction = displayTx,
                categoryName = cat?.name,
                categoryIconKey = cat?.iconKey,
                categoryColorHex = cat?.colorHex,
                fromAccountName = fromAcc?.name,
                toAccountName = toAcc?.name
            )
        }
    }.flowOn(Dispatchers.IO)

    val monthlySummary: Flow<MonthlySummary> = run {
        val calendar = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -30)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startEpoch = calendar.timeInMillis

        combine(
            dao.getPeriodIncomeSinceFlow(startEpoch),
            dao.getPeriodExpenseSinceFlow(startEpoch)
        ) { income, expense ->
            MonthlySummary(
                incomePaisa = income ?: 0L,
                expensePaisa = expense ?: 0L
            )
        }.flowOn(Dispatchers.IO)
    }

    val activeNeeds: Flow<List<NeedEntity>> = goalsNeedsRepository.activeNeeds
    val doneNeeds: Flow<List<NeedEntity>> = goalsNeedsRepository.doneNeeds

    // --- Budgets ---
    val budgetProgressList: Flow<List<BudgetProgressItem>> = run {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfMonth = cal.timeInMillis

        combine(
            dao.getCategoriesByTypeFlow(CategoryType.EXPENSE),
            dao.getCategorySpendingSinceFlow(startOfMonth)
        ) { categories, spendings ->
            val spentMap = spendings.associate { it.categoryId to it.spentPaisa }
            categories.filter { it.monthlyLimitPaisa != null && it.monthlyLimitPaisa > 0L }.map { cat ->
                val spent = spentMap[cat.id] ?: 0L
                BudgetProgressItem(
                    category = cat,
                    spentPaisa = spent,
                    limitPaisa = cat.monthlyLimitPaisa ?: 0L
                )
            }
        }.flowOn(Dispatchers.IO)
    }

    val categorySpendingList: Flow<List<CategorySpendingItem>> = run {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val startOfMonth = cal.timeInMillis

        combine(
            dao.getCategoriesByTypeFlow(CategoryType.EXPENSE),
            dao.getCategorySpendingSinceFlow(startOfMonth)
        ) { categories, spendings ->
            val catMap = categories.associateBy { it.id }
            val totalSpent = spendings.sumOf { it.spentPaisa }

            spendings
                .filter { it.spentPaisa > 0L }
                .sortedByDescending { it.spentPaisa }
                .mapNotNull { record ->
                    catMap[record.categoryId]?.let { cat ->
                        CategorySpendingItem(
                            category = cat,
                            spentPaisa = record.spentPaisa,
                            percentageOfTotal = if (totalSpent > 0L) (record.spentPaisa.toFloat() / totalSpent.toFloat()) else 0f
                        )
                    }
                }
        }.flowOn(Dispatchers.IO)
    }

    // --- Recurring Rules & Occurrences ---
    val recurringRules: Flow<List<RecurringRuleEntity>> = dao.getAllRecurringRulesFlow()

    val pendingRecurringItems: Flow<List<PendingRecurringItem>> = combine(
        dao.getPendingOccurrencesFlow(),
        dao.getAllRecurringRulesFlow(),
        dao.getAllCategoriesFlow(),
        dao.getAllAccountsFlow()
    ) { occurrences, rules, categories, accounts ->
        val ruleMap = rules.associateBy { it.id }
        val catMap = categories.associateBy { it.id }
        val accMap = accounts.associateBy { it.id }

        occurrences.mapNotNull { occ ->
            val rule = ruleMap[occ.ruleId] ?: return@mapNotNull null
            if (!rule.isActive) return@mapNotNull null
            val cat = catMap[rule.categoryId]
            val acc = accMap[rule.accountId]
            PendingRecurringItem(
                occurrence = occ,
                rule = rule,
                categoryName = cat?.name,
                categoryIconKey = cat?.iconKey,
                accountName = acc?.name
            )
        }
    }.flowOn(Dispatchers.IO)

    // --- Karz (Debt & Loan Management) Flows ---
    val allDebtsWithDetails: Flow<List<DebtWithDetails>> = karzLedgerRepository.allDebtsWithDetails
    val karzSummary: Flow<KarzSummary> = karzLedgerRepository.karzSummary
    fun getDebtDetailsFlow(debtId: Long): Flow<DebtWithDetails?> = karzLedgerRepository.getDebtDetailsFlow(debtId)

    suspend fun checkAndGenerateRecurringOccurrences() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val activeRules = dao.getActiveRecurringRules()
        for (rule in activeRules) {
            if (rule.nextDueEpochMs <= now) {
                val existing = dao.getOccurrenceByRuleAndDate(rule.id, rule.nextDueEpochMs)
                if (existing == null) {
                    val occ = RecurringOccurrenceEntity(
                        ruleId = rule.id,
                        occurrenceDateEpochMs = rule.nextDueEpochMs,
                        status = OccurrenceStatus.PENDING
                    )
                    dao.insertOccurrence(occ)
                }
            }
        }
    }

    suspend fun confirmRecurringPayment(occurrenceId: Long): Long = withContext(Dispatchers.IO) {
        db.withTransaction {
            val occ = dao.getOccurrenceById(occurrenceId) ?: throw IllegalArgumentException("Occurrence not found")
            if (occ.status == OccurrenceStatus.CONFIRMED && occ.transactionId != null) {
                return@withTransaction occ.transactionId
            }
            require(occ.status != OccurrenceStatus.SKIPPED) { "Skipped scheduled payment cannot be confirmed" }

            val rule = dao.getRecurringRuleById(occ.ruleId) ?: throw IllegalArgumentException("Rule not found")
            val noteText = rule.title + (if (rule.note.isNotBlank()) " · ${rule.note}" else "")

            val tx = if (rule.type == TransactionType.EXPENSE) {
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amountPaisa = rule.amountPaisa,
                    fromAccountId = rule.accountId,
                    toAccountId = null,
                    categoryId = rule.categoryId,
                    note = noteText.trim(),
                    recurringOccurrenceId = occurrenceId,
                    dateEpochMs = occ.occurrenceDateEpochMs
                )
            } else {
                TransactionEntity(
                    type = TransactionType.INCOME,
                    amountPaisa = rule.amountPaisa,
                    fromAccountId = null,
                    toAccountId = rule.accountId,
                    categoryId = rule.categoryId,
                    note = noteText.trim(),
                    recurringOccurrenceId = occurrenceId,
                    dateEpochMs = occ.occurrenceDateEpochMs
                )
            }
            val txId = dao.insertTransaction(tx)

            dao.updateOccurrence(
                occ.copy(
                    status = OccurrenceStatus.CONFIRMED,
                    transactionId = txId
                )
            )

            if (rule.nextDueEpochMs <= occ.occurrenceDateEpochMs) {
                val nextDue = calculateNextDue(occ.occurrenceDateEpochMs, rule.frequency)
                dao.updateRecurringRule(rule.copy(nextDueEpochMs = nextDue))
            }

            txId
        }
    }

    suspend fun skipRecurringPayment(occurrenceId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val occ = dao.getOccurrenceById(occurrenceId) ?: return@withTransaction
            if (occ.status != OccurrenceStatus.PENDING) return@withTransaction
            val rule = dao.getRecurringRuleById(occ.ruleId) ?: return@withTransaction

            dao.updateOccurrence(occ.copy(status = OccurrenceStatus.SKIPPED))

            if (rule.nextDueEpochMs <= occ.occurrenceDateEpochMs) {
                val nextDue = calculateNextDue(occ.occurrenceDateEpochMs, rule.frequency)
                dao.updateRecurringRule(rule.copy(nextDueEpochMs = nextDue))
            }
        }
    }

    private fun calculateNextDue(currentEpochMs: Long, frequency: RecurringFrequency): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentEpochMs }
        when (frequency) {
            RecurringFrequency.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RecurringFrequency.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            RecurringFrequency.MONTHLY -> cal.add(Calendar.MONTH, 1)
            RecurringFrequency.YEARLY -> cal.add(Calendar.YEAR, 1)
        }
        return cal.timeInMillis
    }

    suspend fun addRecurringRule(
        title: String,
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        categoryId: Long,
        frequency: RecurringFrequency,
        startDateEpochMs: Long,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        require(title.isNotBlank()) { "Title cannot be blank" }
        require(amountPaisa > 0) { "Amount must be positive" }
        val rule = RecurringRuleEntity(
            title = title.trim(),
            type = type,
            amountPaisa = amountPaisa,
            accountId = accountId,
            categoryId = categoryId,
            frequency = frequency,
            startDateEpochMs = startDateEpochMs,
            nextDueEpochMs = startDateEpochMs,
            note = note.trim()
        )
        val id = dao.insertRecurringRule(rule)
        checkAndGenerateRecurringOccurrences()
        id
    }

    suspend fun updateRecurringRule(rule: RecurringRuleEntity) = withContext(Dispatchers.IO) {
        require(rule.title.isNotBlank()) { "Title cannot be blank" }
        require(rule.amountPaisa > 0) { "Amount must be positive" }
        dao.updateRecurringRule(
            rule.copy(
                title = rule.title.trim(),
                note = rule.note.trim()
            )
        )
        if (rule.isActive) {
            checkAndGenerateRecurringOccurrences()
        }
    }

    suspend fun setRecurringRuleActive(rule: RecurringRuleEntity, active: Boolean) = withContext(Dispatchers.IO) {
        dao.updateRecurringRule(rule.copy(isActive = active))
        if (active) {
            checkAndGenerateRecurringOccurrences()
        }
    }

    suspend fun deleteRecurringRule(rule: RecurringRuleEntity) = withContext(Dispatchers.IO) {
        dao.deleteRecurringRule(rule)
    }

    // --- Actions ---

    private fun normalizeReceiptPath(rawPath: String?): String? {
        if (rawPath.isNullOrBlank()) return null
        val trimmed = rawPath.trim()
        if (trimmed.startsWith("missing:")) return trimmed
        val receiptsDir = com.example.core.receipt.ReceiptPathMigrator.receiptsDir(context)
        val fileName = File(trimmed).name
        if (fileName.isBlank() || fileName == "." || fileName == "..") return null
        return if (!trimmed.contains(File.separator) || File(receiptsDir, fileName).exists()) {
            fileName
        } else {
            trimmed
        }
    }

    private suspend fun syncReceiptAttachmentsForTransaction(
        txId: Long,
        normalizedPaths: List<String>
    ) {
        val targetPaths = normalizedPaths.distinct().take(MAX_RECEIPTS_PER_TRANSACTION)
        if (targetPaths.isEmpty()) {
            dao.deleteReceiptsForTransaction(txId)
            return
        }
        val existing = dao.getReceiptsForTransactionOnce(txId)
        val existingByPath = existing.associateBy { it.localRelativePath }
        val targetSet = targetPaths.toSet()

        // Remove receipts no longer attached (keep the underlying file only if another row doesn't reference it)
        existing.filter { it.localRelativePath !in targetSet }.forEach { obsolete ->
            dao.deleteReceiptById(obsolete.id)
        }

        for (path in targetPaths) {
            val fileSize = com.example.core.receipt.ReceiptPathMigrator
                .resolveReceiptFile(context, path)
                ?.length() ?: 0L
            val matched = existingByPath[path]
            if (matched != null) {
                if (matched.fileSizeBytes != fileSize) {
                    dao.updateReceiptAttachment(matched.copy(fileSizeBytes = fileSize))
                }
            } else {
                dao.insertReceipt(
                    ReceiptAttachmentEntity(
                        transactionId = txId,
                        localRelativePath = path,
                        fileSizeBytes = fileSize
                    )
                )
            }
        }
    }

    private suspend fun upsertReceiptAttachmentForTransaction(txId: Long, normalizedPath: String?) {
        syncReceiptAttachmentsForTransaction(txId, listOfNotNull(normalizedPath))
    }

    suspend fun recordExpense(
        amountPaisa: Long,
        fromAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null,
        receiptPaths: List<String> = emptyList()
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0) { "Amount must be greater than zero" }
        val mergedReceipts = (listOfNotNull(receiptPath) + receiptPaths)
            .mapNotNull { normalizeReceiptPath(it) }
            .distinct()
            .take(MAX_RECEIPTS_PER_TRANSACTION)
        val primaryReceipt = mergedReceipts.firstOrNull()
        db.withTransaction {
            val tx = TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = amountPaisa,
                fromAccountId = fromAccountId,
                toAccountId = null,
                categoryId = categoryId,
                note = note.trim(),
                receiptPath = primaryReceipt,
                recurringOccurrenceId = recurringOccurrenceId,
                dateEpochMs = dateEpochMs
            )
            val txId = dao.insertTransaction(tx)
            if (mergedReceipts.isNotEmpty()) {
                syncReceiptAttachmentsForTransaction(txId, mergedReceipts)
            }
            txId
        }
    }

    suspend fun recordIncome(
        amountPaisa: Long,
        toAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null,
        receiptPaths: List<String> = emptyList()
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0) { "Amount must be greater than zero" }
        val mergedReceipts = (listOfNotNull(receiptPath) + receiptPaths)
            .mapNotNull { normalizeReceiptPath(it) }
            .distinct()
            .take(MAX_RECEIPTS_PER_TRANSACTION)
        val primaryReceipt = mergedReceipts.firstOrNull()
        db.withTransaction {
            val tx = TransactionEntity(
                type = TransactionType.INCOME,
                amountPaisa = amountPaisa,
                fromAccountId = null,
                toAccountId = toAccountId,
                categoryId = categoryId,
                note = note.trim(),
                receiptPath = primaryReceipt,
                recurringOccurrenceId = recurringOccurrenceId,
                dateEpochMs = dateEpochMs
            )
            val txId = dao.insertTransaction(tx)
            if (mergedReceipts.isNotEmpty()) {
                syncReceiptAttachmentsForTransaction(txId, mergedReceipts)
            }
            txId
        }
    }

    suspend fun recordTransfer(
        amountPaisa: Long,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        dateEpochMs: Long
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0) { "Amount must be greater than zero" }
        require(fromAccountId != toAccountId) { "Source and destination accounts must differ" }
        val transferGroupId = java.util.UUID.randomUUID().toString()
        val cleanNote = note.trim()
        db.withTransaction {
            val debitLeg = TransactionEntity(
                type = TransactionType.TRANSFER,
                amountPaisa = amountPaisa,
                fromAccountId = fromAccountId,
                toAccountId = null,
                categoryId = null,
                transferId = transferGroupId,
                note = cleanNote,
                dateEpochMs = dateEpochMs
            )
            val creditLeg = TransactionEntity(
                type = TransactionType.TRANSFER,
                amountPaisa = amountPaisa,
                fromAccountId = null,
                toAccountId = toAccountId,
                categoryId = null,
                transferId = transferGroupId,
                note = cleanNote,
                dateEpochMs = dateEpochMs
            )
            val debitId = dao.insertTransaction(debitLeg)
            dao.insertTransaction(creditLeg)
            debitId
        }
    }

    suspend fun deleteTransaction(txId: Long): TransactionEntity? = withContext(Dispatchers.IO) {
        val deleted = deleteTransactionGroup(txId)
        deleted.firstOrNull { it.id == txId } ?: deleted.firstOrNull()
    }

    suspend fun deleteTransactionGroup(txId: Long): List<TransactionEntity> = withContext(Dispatchers.IO) {
        db.withTransaction {
            val tx = dao.getTransactionById(txId) ?: return@withTransaction emptyList()
            val toDelete = if (tx.type == TransactionType.TRANSFER && !tx.transferId.isNullOrBlank()) {
                dao.getTransactionsByTransferId(tx.transferId).ifEmpty { listOf(tx) }
            } else {
                listOf(tx)
            }
            for (row in toDelete) {
                dao.deleteReceiptsForTransaction(row.id)
                dao.deleteTransaction(row)
            }
            toDelete
        }
    }

    suspend fun restoreTransaction(tx: TransactionEntity) = withContext(Dispatchers.IO) {
        restoreTransactions(listOf(tx))
    }

    suspend fun batchDeleteTransactions(txIds: Collection<Long>): List<TransactionEntity> = withContext(Dispatchers.IO) {
        if (txIds.isEmpty()) return@withContext emptyList()
        val deleted = mutableListOf<TransactionEntity>()
        val seenIds = HashSet<Long>()
        db.withTransaction {
            for (id in txIds.distinct()) {
                if (id in seenIds) continue
                val tx = dao.getTransactionById(id) ?: continue
                val group = if (tx.type == TransactionType.TRANSFER && !tx.transferId.isNullOrBlank()) {
                    dao.getTransactionsByTransferId(tx.transferId).ifEmpty { listOf(tx) }
                } else {
                    listOf(tx)
                }
                for (row in group) {
                    if (seenIds.add(row.id)) {
                        dao.deleteReceiptsForTransaction(row.id)
                        dao.deleteTransaction(row)
                        deleted += row
                    }
                }
            }
        }
        deleted
    }

    suspend fun restoreTransactions(txs: List<TransactionEntity>) = withContext(Dispatchers.IO) {
        if (txs.isEmpty()) return@withContext
        db.withTransaction {
            for (tx in txs) {
                val restoredId = dao.insertTransaction(tx)
                val normalized = normalizeReceiptPath(tx.receiptPath)
                if (normalized != null) {
                    upsertReceiptAttachmentForTransaction(restoredId, normalized)
                }
            }
        }
    }

    suspend fun batchAddTagToTransactions(txIds: Collection<Long>, rawTag: String): Int = withContext(Dispatchers.IO) {
        val tag = com.example.core.finance.TransactionTagCodec.normalizeTag(rawTag)
        require(tag.isNotBlank()) { "Enter a valid tag" }
        if (txIds.isEmpty()) return@withContext 0
        var updatedCount = 0
        val now = System.currentTimeMillis()
        val seenIds = HashSet<Long>()
        db.withTransaction {
            for (id in txIds.distinct()) {
                if (id in seenIds) continue
                val tx = dao.getTransactionById(id) ?: continue
                val group = if (tx.type == TransactionType.TRANSFER && !tx.transferId.isNullOrBlank()) {
                    dao.getTransactionsByTransferId(tx.transferId).ifEmpty { listOf(tx) }
                } else {
                    listOf(tx)
                }
                var groupUpdated = false
                for (row in group) {
                    if (!seenIds.add(row.id)) continue
                    val parsed = com.example.core.finance.TransactionTagCodec.parse(row.note)
                    if (tag in parsed.tags) continue
                    val encoded = com.example.core.finance.TransactionTagCodec.encode(
                        cleanNote = parsed.cleanNote,
                        tags = parsed.tags + tag
                    )
                    dao.updateTransaction(
                        row.copy(
                            note = encoded,
                            updatedAtEpochMs = now
                        )
                    )
                    groupUpdated = true
                }
                if (groupUpdated) {
                    updatedCount++
                }
            }
        }
        updatedCount
    }

    suspend fun getTransactionById(txId: Long): TransactionEntity? = withContext(Dispatchers.IO) {
        val tx = dao.getTransactionById(txId) ?: return@withContext null
        if (tx.type == TransactionType.TRANSFER && !tx.transferId.isNullOrBlank()) {
            val legs = dao.getTransactionsByTransferId(tx.transferId)
            if (legs.size >= 2) {
                return@withContext tx.copy(
                    fromAccountId = legs.firstNotNullOfOrNull { it.fromAccountId } ?: tx.fromAccountId,
                    toAccountId = legs.firstNotNullOfOrNull { it.toAccountId } ?: tx.toAccountId
                )
            }
        }
        tx
    }

    suspend fun updateTransaction(
        txId: Long,
        type: TransactionType,
        amountPaisa: Long,
        fromAccountId: Long?,
        toAccountId: Long?,
        categoryId: Long?,
        note: String,
        dateEpochMs: Long,
        receiptPath: String?,
        receiptPaths: List<String>? = null
    ) = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Amount must be greater than zero" }
        val resolvedReceipts = (receiptPaths ?: listOfNotNull(receiptPath))
            .mapNotNull { normalizeReceiptPath(it) }
            .distinct()
            .take(MAX_RECEIPTS_PER_TRANSACTION)
        val normalizedReceipt = resolvedReceipts.firstOrNull()
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = dao.getTransactionById(txId) ?: throw IllegalArgumentException("Transaction not found")
            if (type == TransactionType.TRANSFER) {
                require(fromAccountId != null && toAccountId != null && fromAccountId != toAccountId) {
                    "Source and destination accounts must differ"
                }
                val transferGroupId = existing.transferId ?: java.util.UUID.randomUUID().toString()
                val existingLegs = if (!existing.transferId.isNullOrBlank()) {
                    dao.getTransactionsByTransferId(existing.transferId)
                } else {
                    listOf(existing)
                }
                val debitLeg = existingLegs.firstOrNull { it.fromAccountId != null } ?: existing
                val creditLeg = existingLegs.firstOrNull { it.id != debitLeg.id }

                dao.updateTransaction(
                    debitLeg.copy(
                        type = TransactionType.TRANSFER,
                        amountPaisa = amountPaisa,
                        fromAccountId = fromAccountId,
                        toAccountId = null,
                        categoryId = null,
                        transferId = transferGroupId,
                        note = note.trim(),
                        dateEpochMs = dateEpochMs,
                        receiptPath = normalizedReceipt,
                        updatedAtEpochMs = now
                    )
                )
                if (creditLeg != null) {
                    dao.updateTransaction(
                        creditLeg.copy(
                            type = TransactionType.TRANSFER,
                            amountPaisa = amountPaisa,
                            fromAccountId = null,
                            toAccountId = toAccountId,
                            categoryId = null,
                            transferId = transferGroupId,
                            note = note.trim(),
                            dateEpochMs = dateEpochMs,
                            receiptPath = normalizedReceipt,
                            updatedAtEpochMs = now
                        )
                    )
                    // Clean up any extra duplicate legs beyond the pair
                    existingLegs.filter { it.id != debitLeg.id && it.id != creditLeg.id }.forEach { extra ->
                        dao.deleteReceiptsForTransaction(extra.id)
                        dao.deleteTransaction(extra)
                    }
                } else {
                    dao.insertTransaction(
                        TransactionEntity(
                            type = TransactionType.TRANSFER,
                            amountPaisa = amountPaisa,
                            fromAccountId = null,
                            toAccountId = toAccountId,
                            categoryId = null,
                            transferId = transferGroupId,
                            note = note.trim(),
                            dateEpochMs = dateEpochMs,
                            receiptPath = normalizedReceipt,
                            createdAtEpochMs = existing.createdAtEpochMs,
                            updatedAtEpochMs = now
                        )
                    )
                }
                syncReceiptAttachmentsForTransaction(debitLeg.id, resolvedReceipts)
                return@withTransaction
            }

            if (existing.type == TransactionType.TRANSFER && !existing.transferId.isNullOrBlank()) {
                dao.getTransactionsByTransferId(existing.transferId)
                    .filter { it.id != existing.id }
                    .forEach { partner ->
                        dao.deleteReceiptsForTransaction(partner.id)
                        dao.deleteTransaction(partner)
                    }
            }

            val updated = existing.copy(
                type = type,
                amountPaisa = amountPaisa,
                fromAccountId = when (type) {
                    TransactionType.EXPENSE -> fromAccountId
                    TransactionType.INCOME -> null
                    else -> fromAccountId
                },
                toAccountId = when (type) {
                    TransactionType.INCOME -> toAccountId
                    TransactionType.EXPENSE -> null
                    else -> toAccountId
                },
                categoryId = categoryId,
                transferId = null,
                note = note.trim(),
                dateEpochMs = dateEpochMs,
                receiptPath = normalizedReceipt,
                updatedAtEpochMs = now
            )
            dao.updateTransaction(updated)
            syncReceiptAttachmentsForTransaction(existing.id, resolvedReceipts)
        }
    }

    // --- Reusable Transaction Templates ---
    val topTemplates: Flow<List<com.example.data.model.TxnTemplateEntity>>
        get() = goalsNeedsRepository.topTemplates

    suspend fun saveTemplate(
        label: String,
        type: TransactionType,
        amountPaisa: Long?,
        accountId: Long?,
        categoryId: Long?,
        note: String
    ): Long = goalsNeedsRepository.saveTemplate(label, type, amountPaisa, accountId, categoryId, note)

    suspend fun markTemplateUsed(templateId: Long) = goalsNeedsRepository.markTemplateUsed(templateId)

    suspend fun archiveTemplate(templateId: Long) = goalsNeedsRepository.archiveTemplate(templateId)

    // --- Savings Goals & Money Jars ---
    data class SavingsGoalProgress(
        val goal: com.example.data.model.SavingsGoalEntity,
        val savedPaisa: Long
    ) {
        val progress: Float
            get() = if (goal.targetPaisa > 0L) (savedPaisa.toFloat() / goal.targetPaisa.toFloat()).coerceIn(0f, 1f) else 0f
        val remainingPaisa: Long
            get() = (goal.targetPaisa - savedPaisa).coerceAtLeast(0L)
        val isCompleted: Boolean
            get() = goal.targetPaisa > 0L && savedPaisa >= goal.targetPaisa
    }

    val savingsGoalsWithProgress: Flow<List<SavingsGoalProgress>>
        get() = goalsNeedsRepository.savingsGoalsWithProgress

    val totalGoalsSavedPaisa: Flow<Long>
        get() = goalsNeedsRepository.totalGoalsSavedPaisa

    fun getGoalEntriesFlow(goalId: Long): Flow<List<com.example.data.model.GoalEntryEntity>> =
        goalsNeedsRepository.getGoalEntriesFlow(goalId)

    suspend fun createSavingsGoal(
        name: String,
        targetPaisa: Long,
        targetEpochDay: Long? = null,
        initialSavedPaisa: Long = 0L
    ): Long = goalsNeedsRepository.createSavingsGoal(name, targetPaisa, targetEpochDay, initialSavedPaisa)

    suspend fun updateSavingsGoal(
        goalId: Long,
        name: String,
        targetPaisa: Long,
        targetEpochDay: Long?
    ) = goalsNeedsRepository.updateSavingsGoal(goalId, name, targetPaisa, targetEpochDay)

    suspend fun addGoalContribution(
        goalId: Long,
        amountPaisa: Long,
        note: String = "",
        deductAccountId: Long? = null
    ) = goalsNeedsRepository.addGoalContribution(goalId, amountPaisa, note, deductAccountId)

    suspend fun archiveSavingsGoal(goalId: Long) = goalsNeedsRepository.archiveSavingsGoal(goalId)


    fun getReceiptsForTransactionFlow(transactionId: Long): Flow<List<ReceiptAttachmentEntity>> =
        dao.getReceiptsForTransactionFlow(transactionId)

    suspend fun getReceiptsForTransactionOnce(transactionId: Long): List<ReceiptAttachmentEntity> =
        withContext(Dispatchers.IO) {
            dao.getReceiptsForTransactionOnce(transactionId)
        }

    suspend fun addReceiptToTransaction(txId: Long, rawPath: String): Boolean = withContext(Dispatchers.IO) {
        val normalized = normalizeReceiptPath(rawPath) ?: return@withContext false
        db.withTransaction {
            val tx = dao.getTransactionById(txId) ?: return@withTransaction false
            val existing = dao.getReceiptsForTransactionOnce(txId)
            val currentPaths = existing.map { it.localRelativePath }.ifEmpty {
                listOfNotNull(normalizeReceiptPath(tx.receiptPath))
            }
            if (currentPaths.size >= MAX_RECEIPTS_PER_TRANSACTION) return@withTransaction false
            val updatedPaths = (currentPaths + normalized).distinct().take(MAX_RECEIPTS_PER_TRANSACTION)
            syncReceiptAttachmentsForTransaction(txId, updatedPaths)
            if (tx.receiptPath.isNullOrBlank()) {
                dao.updateTransaction(tx.copy(receiptPath = updatedPaths.firstOrNull(), updatedAtEpochMs = System.currentTimeMillis()))
            }
            true
        }
    }

    suspend fun removeReceiptFromTransaction(txId: Long, receiptId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val tx = dao.getTransactionById(txId) ?: return@withTransaction
            dao.deleteReceiptById(receiptId)
            val remaining = dao.getReceiptsForTransactionOnce(txId)
            dao.updateTransaction(
                tx.copy(
                    receiptPath = remaining.firstOrNull()?.localRelativePath,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    // Receipt image save helper (downsampled to max 1600px to keep app-private storage reliable)
    suspend fun saveReceiptImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val receiptsDir = com.example.core.receipt.ReceiptPathMigrator.receiptsDir(context)
            val fileName = "receipt_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}.jpg"
            val targetFile = File(receiptsDir, fileName)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            val maxDim = 1600
            var sampleSize = 1
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                while ((bounds.outWidth / sampleSize) > maxDim || (bounds.outHeight / sampleSize) > maxDim) {
                    sampleSize *= 2
                }
            }
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            } ?: return@withContext null

            val compressed = try {
                FileOutputStream(targetFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
            } finally {
                bitmap.recycle()
            }
            if (!compressed) {
                targetFile.delete()
                return@withContext null
            }
            fileName
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    // --- Reserved Money & Needs ---
    suspend fun addReservedAmount(
        title: String,
        amountPaisa: Long,
        targetDateEpochMs: Long?,
        note: String
    ): Long = goalsNeedsRepository.addReservedAmount(title, amountPaisa, targetDateEpochMs, note)

    suspend fun toggleReservedAmountActive(reserved: ReservedAmountEntity) =
        goalsNeedsRepository.toggleReservedAmountActive(reserved)

    suspend fun deleteReservedAmount(reserved: ReservedAmountEntity) =
        goalsNeedsRepository.deleteReservedAmount(reserved)

    suspend fun addNeed(
        name: String,
        expectedPricePaisa: Long?,
        whereToGet: String,
        externalUrl: String,
        note: String
    ): Long = goalsNeedsRepository.addNeed(name, expectedPricePaisa, whereToGet, externalUrl, note)

    suspend fun updateNeed(need: NeedEntity) = goalsNeedsRepository.updateNeed(need)

    suspend fun toggleNeedDone(need: NeedEntity) = goalsNeedsRepository.toggleNeedDone(need)

    suspend fun deleteNeed(needId: Long): NeedEntity? = goalsNeedsRepository.deleteNeed(needId)

    suspend fun restoreNeed(need: NeedEntity) = goalsNeedsRepository.restoreNeed(need)

    suspend fun clearAllDoneNeeds() = goalsNeedsRepository.clearAllDoneNeeds()

    suspend fun buyNeed(
        need: NeedEntity,
        accountId: Long,
        actualAmountPaisa: Long,
        categoryId: Long? = null
    ): Long = goalsNeedsRepository.buyNeed(need, accountId, actualAmountPaisa, categoryId)

    suspend fun upsertOnboardingAccount(
        name: String,
        type: AccountType,
        openingBalancePaisa: Long,
        colorHex: String
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Account name cannot be blank" }
        val trimmedName = name.trim()
        seedMutex.withLock {
            db.withTransaction {
                val existingAccounts = dao.getAllAccountsList()
                val sameName = existingAccounts.firstOrNull {
                    it.name.equals(trimmedName, ignoreCase = true) && !it.isArchived
                }
                val emptyDefaultCash = existingAccounts.singleOrNull {
                    it.name.equals("Cash Wallet", ignoreCase = true) &&
                        it.type == AccountType.CASH_WALLET &&
                        it.openingBalancePaisa == 0L &&
                        !it.isArchived
                }?.takeIf { dao.getTransactionsCount() == 0 }

                val targetToUpdate = sameName ?: emptyDefaultCash
                if (targetToUpdate != null) {
                    val delta = openingBalancePaisa - targetToUpdate.openingBalancePaisa
                    dao.updateAccount(
                        targetToUpdate.copy(
                            name = trimmedName,
                            type = type,
                            openingBalancePaisa = openingBalancePaisa,
                            colorHex = colorHex
                        )
                    )
                    if (delta != 0L) {
                        dao.insertAuditLog(
                            com.example.data.model.AuditLogEntity(
                                entityType = "ACCOUNT_OPENING",
                                entityId = targetToUpdate.id,
                                action = "ADJUSTED",
                                amountPaisa = delta
                            )
                        )
                    }
                    targetToUpdate.id
                } else {
                    val account = AccountEntity(
                        name = trimmedName,
                        type = type,
                        openingBalancePaisa = openingBalancePaisa,
                        colorHex = colorHex
                    )
                    val id = dao.insertAccount(account)
                    if (openingBalancePaisa != 0L) {
                        dao.insertAuditLog(
                            com.example.data.model.AuditLogEntity(
                                entityType = "ACCOUNT_OPENING",
                                entityId = id,
                                action = "CREATED",
                                amountPaisa = openingBalancePaisa
                            )
                        )
                    }
                    id
                }
            }
        }
    }

    suspend fun addAccount(
        name: String,
        type: AccountType,
        openingBalancePaisa: Long,
        colorHex: String
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Account name cannot be blank" }
        db.withTransaction {
            val account = AccountEntity(
                name = name.trim(),
                type = type,
                openingBalancePaisa = openingBalancePaisa,
                colorHex = colorHex
            )
            val id = dao.insertAccount(account)
            if (openingBalancePaisa != 0L) {
                dao.insertAuditLog(
                    com.example.data.model.AuditLogEntity(
                        entityType = "ACCOUNT_OPENING",
                        entityId = id,
                        action = "CREATED",
                        amountPaisa = openingBalancePaisa
                    )
                )
            }
            id
        }
    }

    suspend fun updateAccount(account: AccountEntity) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val previous = dao.getAccountById(account.id)
            dao.updateAccount(account)
            if (previous != null && previous.openingBalancePaisa != account.openingBalancePaisa) {
                dao.insertAuditLog(
                    com.example.data.model.AuditLogEntity(
                        entityType = "ACCOUNT_OPENING",
                        entityId = account.id,
                        action = "ADJUSTED",
                        amountPaisa = account.openingBalancePaisa - previous.openingBalancePaisa
                    )
                )
            }
        }
    }

    suspend fun recordAccountReconciliation(
        accountId: Long,
        diffPaisa: Long,
        categoryId: Long,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        require(diffPaisa != 0L) { "Reconciliation difference cannot be zero" }
        val cleanNote = note.trim().ifBlank { "Account balance reconciliation" }
        val now = System.currentTimeMillis()
        db.withTransaction {
            val tx = if (diffPaisa > 0L) {
                TransactionEntity(
                    type = TransactionType.INCOME,
                    amountPaisa = diffPaisa,
                    fromAccountId = null,
                    toAccountId = accountId,
                    categoryId = categoryId,
                    note = cleanNote,
                    dateEpochMs = now
                )
            } else {
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amountPaisa = -diffPaisa,
                    fromAccountId = accountId,
                    toAccountId = null,
                    categoryId = categoryId,
                    note = cleanNote,
                    dateEpochMs = now
                )
            }
            val txId = dao.insertTransaction(tx)
            dao.insertAuditLog(
                com.example.data.model.AuditLogEntity(
                    createdAtEpochMs = now,
                    entityType = "ACCOUNT_RECONCILIATION",
                    entityId = accountId,
                    action = "ADJUSTED",
                    amountPaisa = diffPaisa
                )
            )
            txId
        }
    }

    suspend fun addCategory(
        name: String,
        type: CategoryType,
        iconKey: String,
        colorHex: String,
        monthlyLimitPaisa: Long? = null
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Category name cannot be blank" }
        val category = CategoryEntity(
            name = name.trim(),
            type = type,
            iconKey = iconKey,
            colorHex = colorHex,
            monthlyLimitPaisa = monthlyLimitPaisa
        )
        dao.insertCategory(category)
    }

    suspend fun updateCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        dao.updateCategory(category)
    }

    suspend fun deleteCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        dao.deleteCategory(category)
    }

    // --- Karz Operations (Debt & Loan Management) ---
    suspend fun createDebt(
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
        isInterestEnabled: Boolean = false,
        interestRatePercent: Double = 0.0,
        kind: com.example.data.model.DebtKind = com.example.data.model.DebtKind.MONEY,
        itemDescription: String = "",
        itemQuantity: Double? = null,
        itemUnit: String = "",
        estimatedValuePaisa: Long? = null,
        receiptPath: String? = null
    ): Long = karzLedgerRepository.createDebt(
        personName = personName,
        direction = direction,
        amountPaisa = amountPaisa,
        dateEpochMs = dateEpochMs,
        dueDateEpochMs = dueDateEpochMs,
        description = description,
        phoneNumber = phoneNumber,
        notes = notes,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        isInterestEnabled = isInterestEnabled,
        interestRatePercent = interestRatePercent,
        kind = kind,
        itemDescription = itemDescription,
        itemQuantity = itemQuantity,
        itemUnit = itemUnit,
        estimatedValuePaisa = estimatedValuePaisa,
        receiptPath = receiptPath
    )

    suspend fun recordDebtRepayment(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        returnedItemQuantity: Double? = null,
        receiptPath: String? = null
    ): Long = karzLedgerRepository.recordDebtRepayment(
        debtId = debtId,
        amountPaisa = amountPaisa,
        dateEpochMs = dateEpochMs,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        note = note,
        returnedItemQuantity = returnedItemQuantity,
        receiptPath = receiptPath
    )

    suspend fun recordAdditionalAdvance(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        additionalItemQuantity: Double? = null,
        receiptPath: String? = null
    ): Long = karzLedgerRepository.recordAdditionalAdvance(
        debtId = debtId,
        amountPaisa = amountPaisa,
        dateEpochMs = dateEpochMs,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        note = note,
        additionalItemQuantity = additionalItemQuantity,
        receiptPath = receiptPath
    )

    suspend fun settleDebtWithAdjustment(debtId: Long, reason: String) =
        karzLedgerRepository.settleDebtWithAdjustment(debtId, reason)

    suspend fun updateDebtDueDate(debtId: Long, newDueDateEpochMs: Long?) =
        karzLedgerRepository.updateDebtDueDate(debtId, newDueDateEpochMs)

    suspend fun updateDebtDetails(debtId: Long, personName: String, notes: String, phoneNumber: String) =
        karzLedgerRepository.updateDebtDetails(debtId, personName, notes, phoneNumber)

    suspend fun deleteDebt(debtId: Long) = karzLedgerRepository.deleteDebt(debtId)

    suspend fun attachReceiptToDebtEvent(eventId: Long, receiptPath: String?) =
        karzLedgerRepository.attachReceiptToDebtEvent(eventId, receiptPath)

    suspend fun scheduleKarzReminder(debtId: Long, title: String, dateEpochDay: Long): Long =
        karzLedgerRepository.scheduleKarzReminder(debtId, title, dateEpochDay)

    // --- Karz Installments ---
    fun getInstallmentsForDebtFlow(debtId: Long): Flow<List<KarzInstallmentEntity>> =
        karzLedgerRepository.getInstallmentsForDebtFlow(debtId)

    suspend fun splitDebtIntoInstallments(
        debtId: Long,
        count: Int,
        isWeekly: Boolean,
        firstDueDateEpochDay: Long
    ) = karzLedgerRepository.splitDebtIntoInstallments(debtId, count, isWeekly, firstDueDateEpochDay)

    suspend fun recordKarzInstallmentPayment(
        installment: KarzInstallmentEntity,
        amountPaisa: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        dateEpochMs: Long,
        note: String,
        receiptPath: String? = null
    ): Long = karzLedgerRepository.recordKarzInstallmentPayment(
        installment = installment,
        amountPaisa = amountPaisa,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        dateEpochMs = dateEpochMs,
        note = note,
        receiptPath = receiptPath
    )

    suspend fun rescheduleInstallment(installment: KarzInstallmentEntity, newDueDateEpochDay: Long) =
        karzLedgerRepository.rescheduleInstallment(installment, newDueDateEpochDay)

    // --- Kameti (Committee Savings) ---
    fun getAllKametisFlow(): Flow<List<KametiEntity>> = kametiZakatRepository.getAllKametisFlow()

    suspend fun getKametiById(id: Long): KametiEntity? = kametiZakatRepository.getKametiById(id)

    fun getContributionsForKametiFlow(kametiId: Long): Flow<List<KametiContributionEntity>> =
        kametiZakatRepository.getContributionsForKametiFlow(kametiId)

    fun getPayoutForKametiFlow(kametiId: Long): Flow<KametiPayoutEntity?> =
        kametiZakatRepository.getPayoutForKametiFlow(kametiId)

    suspend fun createKameti(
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
        memberNames: List<String> = emptyList()
    ): Long = kametiZakatRepository.createKameti(
        name = name,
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

    suspend fun recordKametiContribution(
        contributionId: Long,
        accountId: Long,
        amountPaisa: Long,
        dateEpochDay: Long,
        note: String,
        receiptPath: String? = null
    ): Long = kametiZakatRepository.recordKametiContribution(
        contributionId = contributionId,
        accountId = accountId,
        amountPaisa = amountPaisa,
        dateEpochDay = dateEpochDay,
        note = note,
        receiptPath = receiptPath
    )

    suspend fun updateKametiContributionDueDate(
        contributionId: Long,
        newDueDateEpochDay: Long,
        shiftFollowingPending: Boolean = false
    ) = kametiZakatRepository.updateContributionDueDate(
        contributionId = contributionId,
        newDueDateEpochDay = newDueDateEpochDay,
        shiftFollowingPending = shiftFollowingPending
    )

    suspend fun updateKametiContributionStatus(
        contributionId: Long,
        targetStatus: ContributionStatus,
        isDelayed: Boolean = false,
        reason: String = ""
    ) = kametiZakatRepository.updateContributionStatus(
        contributionId = contributionId,
        targetStatus = targetStatus,
        isDelayed = isDelayed,
        reason = reason
    )

    suspend fun attachReceiptToKametiContribution(
        contributionId: Long,
        receiptPath: String?
    ) = kametiZakatRepository.attachReceiptToContribution(contributionId, receiptPath)

    suspend fun updateKametiSchedule(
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
        note: String
    ) = kametiZakatRepository.updateKametiSchedule(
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

    suspend fun claimKametiPayout(
        payoutId: Long,
        kametiId: Long,
        accountId: Long,
        receivedAmountPaisa: Long,
        dateEpochDay: Long,
        note: String
    ): Long = kametiZakatRepository.claimKametiPayout(payoutId, kametiId, accountId, receivedAmountPaisa, dateEpochDay, note)

    suspend fun archiveKameti(kametiId: Long) = kametiZakatRepository.archiveKameti(kametiId)

    // --- Zakat & Charity ---
    fun getAllCharityRecordsFlow(): Flow<List<CharityRecordEntity>> = kametiZakatRepository.getAllCharityRecordsFlow()

    fun getAllZakatCalculationsFlow(): Flow<List<ZakatCalculationEntity>> = kametiZakatRepository.getAllZakatCalculationsFlow()

    suspend fun saveZakatCalculation(calculation: ZakatCalculationEntity): Long =
        kametiZakatRepository.saveZakatCalculation(calculation)

    suspend fun recordCharityPayment(
        category: CharityCategory,
        recipientName: String,
        amountPaisa: Long,
        dateEpochDay: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String,
        zakatCalculationId: Long? = null
    ): Long = kametiZakatRepository.recordCharityPayment(
        category = category,
        recipientName = recipientName,
        amountPaisa = amountPaisa,
        dateEpochDay = dateEpochDay,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        note = note,
        zakatCalculationId = zakatCalculationId
    )

    // --- Category Budgets ---
    fun getAllCategoryBudgetsFlow(): Flow<List<CategoryBudgetEntity>> = dao.getAllCategoryBudgetsFlow()

    suspend fun saveCategoryBudget(categoryId: Long, monthKey: String, limitPaisa: Long): Long = withContext(Dispatchers.IO) {
        val budget = CategoryBudgetEntity(
            categoryId = categoryId,
            monthKey = monthKey,
            limitPaisa = limitPaisa
        )
        dao.insertCategoryBudget(budget)
    }

    suspend fun exportDataAsJsonFile(): File = withContext(Dispatchers.IO) {
        val root = db.exportAllDataAsJson()
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val exportFile = File(exportDir, "hisaab_backup_${System.currentTimeMillis()}.json")
        exportFile.writeText(root.toString(2))
        markBackupCompleted()
        exportFile
    }

    suspend fun restoreDataFromJson(jsonString: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonString)
            BackupJsonValidator.validate(root)
            db.withTransaction {
                db.restoreAllDataFromJson(root)
            }
            val accountsCount = root.optJSONArray("accounts")?.length() ?: 0
            val categoriesCount = root.optJSONArray("categories")?.length() ?: 0
            val txCount = root.optJSONArray("transactions")?.length() ?: 0
            val needsCount = root.optJSONArray("needs")?.length() ?: 0
            val debtsCount = root.optJSONArray("debts")?.length() ?: 0
            val kametiCount = root.optJSONArray("kametis")?.length() ?: 0
            val goalsCount = root.optJSONArray("savingsGoals")?.length() ?: 0
            "Restored $accountsCount accounts, $categoriesCount categories, $txCount transactions, $needsCount needs, $debtsCount debts, $kametiCount kametis, and $goalsCount goals."
        }
    }

    suspend fun createEncryptedBackup(passphrase: CharArray): ByteArray =
        BackupManager.createEncryptedBackup(context, passphrase).also {
            markBackupCompleted()
        }

    suspend fun restoreEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupRestoreSummary> =
        BackupManager.restoreEncryptedBackup(context, bytes, passphrase)

    suspend fun hasImportFingerprint(fingerprint: String): Boolean = withContext(Dispatchers.IO) {
        dao.hasFingerprint(fingerprint)
    }

    suspend fun getDuplicateImportDetail(fingerprint: String): com.example.data.database.ImportHistoryRecord? =
        withContext(Dispatchers.IO) {
            dao.getDuplicateImportDetail(fingerprint)
        }

    suspend fun importBankTransaction(
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        note: String,
        dateEpochMs: Long,
        fingerprint: String,
        categoryId: Long? = null,
        allowDuplicate: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Imported amount must be greater than zero" }
        db.withTransaction {
            val existingTxId = dao.getTransactionIdByFingerprint(fingerprint)
            if (existingTxId != null && !allowDuplicate) {
                return@withTransaction existingTxId
            }
            val tx = if (type == TransactionType.INCOME) {
                TransactionEntity(
                    type = TransactionType.INCOME,
                    amountPaisa = amountPaisa,
                    fromAccountId = null,
                    toAccountId = accountId,
                    categoryId = categoryId,
                    note = note.trim(),
                    dateEpochMs = dateEpochMs
                )
            } else {
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amountPaisa = amountPaisa,
                    fromAccountId = accountId,
                    toAccountId = null,
                    categoryId = categoryId,
                    note = note.trim(),
                    dateEpochMs = dateEpochMs
                )
            }
            val txId = dao.insertTransaction(tx)
            val storedFingerprint = if (existingTxId != null) {
                "${fingerprint}_dup_${System.currentTimeMillis()}"
            } else {
                fingerprint
            }
            dao.insertFingerprint(
                com.example.data.model.ImportFingerprintEntity(
                    fingerprint = storedFingerprint,
                    transactionId = txId
                )
            )
            txId
        }
    }

    // --- Custom User Reminders ---
    suspend fun addUserReminder(title: String, dateEpochDay: Long): Long = withContext(Dispatchers.IO) {
        require(title.isNotBlank()) { "Reminder title cannot be blank" }
        dao.insertReminder(
            com.example.data.model.UserReminderEntity(
                title = title.trim().take(80),
                dateEpochDay = dateEpochDay,
                done = false
            )
        )
    }

    suspend fun toggleUserReminderDone(reminderId: Long) = withContext(Dispatchers.IO) {
        val existing = dao.getReminderById(reminderId) ?: return@withContext
        dao.updateReminder(existing.copy(done = !existing.done))
    }

    suspend fun deleteUserReminder(reminderId: Long) = withContext(Dispatchers.IO) {
        dao.deleteReminderById(reminderId)
    }

    private val dueRepository: DueRepository by lazy { DueRepository(dao) }

    fun observeDuesRange(fromDay: Long, toDay: Long): Flow<List<com.example.core.dues.DueItem>> =
        dueRepository.observeRange(fromDay, toDay)

    suspend fun getDiagnosticsMetrics(): DiagnosticsMetrics = withContext(Dispatchers.IO) {
        DiagnosticsMetrics(
            accountsCount = dao.getAccountsCount(),
            debtsCount = dao.getDebtsCount(),
            needsCount = dao.getNeedsCount(),
            recurringCount = dao.getRecurringRulesCount()
        )
    }

    data class DiagnosticsMetrics(
        val accountsCount: Int,
        val debtsCount: Int,
        val needsCount: Int,
        val recurringCount: Int
    )

    companion object {
        const val MAX_RECEIPTS_PER_TRANSACTION = 5

        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: HisaabRepository? = null

        fun getInstance(context: Context): HisaabRepository {
            return INSTANCE ?: synchronized(this) {
                val db = HisaabDatabase.getInstance(context)
                val repo = HisaabRepository(context.applicationContext, db.dao(), db)
                INSTANCE = repo
                repo
            }
        }
    }
}
