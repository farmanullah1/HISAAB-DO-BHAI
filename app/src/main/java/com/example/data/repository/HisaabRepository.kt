package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.room.withTransaction
import com.example.core.accounting.LedgerInvariantChecker
import com.example.core.backup.BackupDryRunInspector
import com.example.core.backup.BackupJsonValidator
import com.example.core.backup.BackupManager
import com.example.core.backup.BackupRestoreSummary
import com.example.core.backup.BackupVerificationReport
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
    private val transactionLedgerRepository = TransactionLedgerRepository(this.context, dao) { db }
    private val karzLedgerRepository = KarzLedgerRepository(dao) { db }
    private val kametiZakatRepository = KametiZakatRepository(dao) { db }
    private val goalsNeedsRepository = GoalsNeedsRepository(dao) { db }
    private val hisaabBackupRepository = HisaabBackupRepository(this.context, dao, { db }) { markBackupCompleted() }
    private val v9FeaturesRepository = V9FeaturesRepository(dao) { db }
    private val seedMutex = Mutex()

    val transactionRepository: TransactionRepository get() = transactionLedgerRepository
    val debtRepository: DebtRepository get() = karzLedgerRepository
    val kametiRepository: KametiRepository get() = kametiZakatRepository
    val backupRepository: BackupRepository get() = hisaabBackupRepository
    val v9Features: V9FeaturesRepository get() = v9FeaturesRepository

    val privacyMode: Flow<Boolean> = preferencesStore.privacyMode
    fun setPrivacyMode(enabled: Boolean) = preferencesStore.setPrivacyMode(enabled)

    val themeMode: Flow<com.example.ui.theme.ThemeMode> = preferencesStore.themeMode
    fun setThemeMode(mode: com.example.ui.theme.ThemeMode) = preferencesStore.setThemeMode(mode)

    val amoledMode: Flow<Boolean> = preferencesStore.amoledMode
    fun setAmoledMode(enabled: Boolean) = preferencesStore.setAmoledMode(enabled)

    val accentPreset: Flow<com.example.ui.theme.AccentPreset> = preferencesStore.accentPreset
    fun setAccentPreset(preset: com.example.ui.theme.AccentPreset) = preferencesStore.setAccentPreset(preset)

    val heroDateWindow: Flow<com.example.core.finance.HeroDateWindow> = preferencesStore.heroDateWindow
    fun setHeroDateWindow(window: com.example.core.finance.HeroDateWindow) = preferencesStore.setHeroDateWindow(window)

    val appLanguage: Flow<com.example.core.i18n.AppLanguage> = preferencesStore.appLanguage
    fun setAppLanguage(language: com.example.core.i18n.AppLanguage) = preferencesStore.setAppLanguage(language)

    val activeLedgerId: Flow<Long> = preferencesStore.activeLedgerId
    fun setActiveLedgerId(ledgerId: Long) = preferencesStore.setActiveLedgerId(ledgerId)

    val moneyFormatConfig: Flow<com.example.core.money.MoneyFormatConfig> = preferencesStore.moneyFormatConfig
    fun setMoneyFormatConfig(config: com.example.core.money.MoneyFormatConfig) = preferencesStore.setMoneyFormatConfig(config)

    val dateDisplayPrefs: Flow<com.example.core.i18n.DateDisplayPrefs> = preferencesStore.dateDisplayPrefs
    fun setDateDisplayPrefs(value: com.example.core.i18n.DateDisplayPrefs) = preferencesStore.setDateDisplayPrefs(value)

    val budgetCycleStartDay: Flow<Int> = preferencesStore.budgetCycleStartDay
    fun setBudgetCycleStartDay(day: Int) = preferencesStore.setBudgetCycleStartDay(day)

    val glassIntensity: Flow<com.example.ui.theme.GlassIntensityPreset> = preferencesStore.glassIntensity
    fun setGlassIntensity(preset: com.example.ui.theme.GlassIntensityPreset) = preferencesStore.setGlassIntensity(preset)

    val uiDensity: Flow<com.example.ui.theme.UiDensityPreset> = preferencesStore.uiDensity
    fun setUiDensity(preset: com.example.ui.theme.UiDensityPreset) = preferencesStore.setUiDensity(preset)

    val fontScalePreset: Flow<com.example.ui.theme.FontScalePreset> = preferencesStore.fontScalePreset
    fun setFontScalePreset(preset: com.example.ui.theme.FontScalePreset) = preferencesStore.setFontScalePreset(preset)

    val homeQuickActions: Flow<List<com.example.core.finance.HomeQuickActionKey>> = preferencesStore.homeQuickActions
    fun setHomeQuickActions(actions: List<com.example.core.finance.HomeQuickActionKey>) = preferencesStore.setHomeQuickActions(actions)

    val keypadPreset: Flow<com.example.core.finance.KeypadIncrementPreset> = preferencesStore.keypadPreset
    fun setKeypadPreset(preset: com.example.core.finance.KeypadIncrementPreset) = preferencesStore.setKeypadPreset(preset)

    val maskedWalletIds: Flow<Set<Long>> = preferencesStore.maskedWalletIds
    fun toggleMaskedWallet(accountId: Long) = preferencesStore.toggleMaskedWallet(accountId)

    val quietHoursPreset: Flow<com.example.core.finance.QuietHoursPreset> = preferencesStore.quietHoursPreset
    fun setQuietHoursPreset(preset: com.example.core.finance.QuietHoursPreset) = preferencesStore.setQuietHoursPreset(preset)

    val quietHoursBypassPrayer: Flow<Boolean> = preferencesStore.quietHoursBypassPrayer
    fun setQuietHoursBypassPrayer(bypass: Boolean) = preferencesStore.setQuietHoursBypassPrayer(bypass)

    val activeLedgerBooks = v9FeaturesRepository.activeLedgerBooks
    val allLedgerBooks = v9FeaturesRepository.allLedgerBooks
    val paydayRules = v9FeaturesRepository.paydayRules
    val qadaLogs = v9FeaturesRepository.qadaLogs
    val ramadanPlans = v9FeaturesRepository.ramadanPlans
    val allReceipts = v9FeaturesRepository.allReceipts
    fun getAllKametiContributionsFlow() = dao.getAllKametiContributionsFlow()
    fun getAllKametiPayoutsFlow() = dao.getAllKametiPayoutsFlow()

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

    val backupReminderSnoozeUntilEpochMs: Flow<Long?> = preferencesStore.backupReminderSnoozeUntilEpochMs
    fun snoozeBackupReminderUntil(epochMs: Long?) =
        preferencesStore.snoozeBackupReminderUntil(epochMs)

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
        db.withTransaction {
            val accounts = dao.getAllAccountsList()
            val cashAcc = accounts.firstOrNull { it.name.equals("Cash", ignoreCase = true) }
            val walletAcc = accounts.firstOrNull { it.name.equals("Wallet", ignoreCase = true) }

            if (cashAcc != null && walletAcc != null) {
                val mergedOpeningPaisa = cashAcc.openingBalancePaisa + walletAcc.openingBalancePaisa
                val unifiedCashWallet = cashAcc.copy(
                    name = "Cash Wallet",
                    type = AccountType.CASH_WALLET,
                    openingBalancePaisa = mergedOpeningPaisa,
                    allowOverdraft = cashAcc.allowOverdraft || walletAcc.allowOverdraft
                )
                dao.updateAccount(unifiedCashWallet)

                dao.repointTransactionsFromAccount(walletAcc.id, unifiedCashWallet.id)
                dao.repointTransactionsToAccount(walletAcc.id, unifiedCashWallet.id)
                dao.removeSelfTransfers(unifiedCashWallet.id)
                dao.repointRecurringRulesAccount(walletAcc.id, unifiedCashWallet.id)

                dao.deleteAccountById(walletAcc.id)
                LedgerInvariantChecker.verify(dao)
            } else if (cashAcc != null && !cashAcc.name.equals("Cash Wallet", ignoreCase = true)) {
                dao.updateAccount(cashAcc.copy(name = "Cash Wallet", type = AccountType.CASH_WALLET))
                LedgerInvariantChecker.verify(dao)
            } else if (walletAcc != null && !walletAcc.name.equals("Cash Wallet", ignoreCase = true)) {
                dao.updateAccount(walletAcc.copy(name = "Cash Wallet", type = AccountType.CASH_WALLET))
                LedgerInvariantChecker.verify(dao)
            }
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

    val monthlySummary: Flow<MonthlySummary> = combine(
        transactionsWithDetails,
        heroDateWindow
    ) { transactions, window ->
        com.example.core.finance.HomeHeroMetricsCalculator.computeFlowSummary(
            transactions = transactions,
            window = window,
            accountId = null
        )
    }.flowOn(Dispatchers.Default)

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

            LedgerInvariantChecker.verify(dao)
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
    suspend fun recordExpense(
        amountPaisa: Long,
        fromAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null,
        receiptPaths: List<String> = emptyList()
    ): Long = transactionLedgerRepository.recordExpense(
        amountPaisa = amountPaisa,
        fromAccountId = fromAccountId,
        categoryId = categoryId,
        note = note,
        dateEpochMs = dateEpochMs,
        receiptPath = receiptPath,
        recurringOccurrenceId = recurringOccurrenceId,
        receiptPaths = receiptPaths
    )

    suspend fun recordIncome(
        amountPaisa: Long,
        toAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null,
        receiptPaths: List<String> = emptyList()
    ): Long = transactionLedgerRepository.recordIncome(
        amountPaisa = amountPaisa,
        toAccountId = toAccountId,
        categoryId = categoryId,
        note = note,
        dateEpochMs = dateEpochMs,
        receiptPath = receiptPath,
        recurringOccurrenceId = recurringOccurrenceId,
        receiptPaths = receiptPaths
    )

    suspend fun recordTransfer(
        amountPaisa: Long,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        dateEpochMs: Long
    ): Long = transactionLedgerRepository.recordTransfer(
        amountPaisa = amountPaisa,
        fromAccountId = fromAccountId,
        toAccountId = toAccountId,
        note = note,
        dateEpochMs = dateEpochMs
    )

    suspend fun deleteTransaction(txId: Long): TransactionEntity? =
        transactionLedgerRepository.deleteTransaction(txId)

    suspend fun deleteTransactionGroup(txId: Long): List<TransactionEntity> =
        transactionLedgerRepository.deleteTransactionGroup(txId)

    suspend fun restoreTransaction(tx: TransactionEntity) =
        transactionLedgerRepository.restoreTransaction(tx)

    suspend fun batchDeleteTransactions(txIds: Collection<Long>): List<TransactionEntity> =
        transactionLedgerRepository.batchDeleteTransactions(txIds)

    suspend fun restoreTransactions(txs: List<TransactionEntity>) =
        transactionLedgerRepository.restoreTransactions(txs)

    suspend fun batchAddTagToTransactions(txIds: Collection<Long>, rawTag: String): Int =
        transactionLedgerRepository.batchAddTagToTransactions(txIds, rawTag)

    suspend fun getTransactionById(txId: Long): TransactionEntity? =
        transactionLedgerRepository.getTransactionById(txId)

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
    ) = transactionLedgerRepository.updateTransaction(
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
        transactionLedgerRepository.getReceiptsForTransactionFlow(transactionId)

    suspend fun getReceiptsForTransactionOnce(transactionId: Long): List<ReceiptAttachmentEntity> =
        transactionLedgerRepository.getReceiptsForTransactionOnce(transactionId)

    suspend fun addReceiptToTransaction(txId: Long, rawPath: String): Boolean =
        transactionLedgerRepository.addReceiptToTransaction(txId, rawPath)

    suspend fun removeReceiptFromTransaction(txId: Long, receiptId: Long) =
        transactionLedgerRepository.removeReceiptFromTransaction(txId, receiptId)

    suspend fun saveReceiptImage(uri: Uri): String? =
        transactionLedgerRepository.saveReceiptImage(uri)

    // --- Reserved Money & Needs ---
    suspend fun addReservedAmount(
        title: String,
        amountPaisa: Long,
        targetDateEpochMs: Long?,
        note: String,
        accountId: Long? = null
    ): Long = goalsNeedsRepository.addReservedAmount(title, amountPaisa, targetDateEpochMs, note, accountId)

    suspend fun updateReservedAmount(reserved: ReservedAmountEntity) =
        goalsNeedsRepository.updateReservedAmount(reserved)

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
        colorHex: String,
        allowOverdraft: Boolean = false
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
                            colorHex = colorHex,
                            allowOverdraft = allowOverdraft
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
                    LedgerInvariantChecker.verify(dao)
                    targetToUpdate.id
                } else {
                    val account = AccountEntity(
                        name = trimmedName,
                        type = type,
                        openingBalancePaisa = openingBalancePaisa,
                        colorHex = colorHex,
                        allowOverdraft = allowOverdraft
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
                    LedgerInvariantChecker.verify(dao)
                    id
                }
            }
        }
    }

    suspend fun addAccount(
        name: String,
        type: AccountType,
        openingBalancePaisa: Long,
        colorHex: String,
        allowOverdraft: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Account name cannot be blank" }
        db.withTransaction {
            val account = AccountEntity(
                name = name.trim(),
                type = type,
                openingBalancePaisa = openingBalancePaisa,
                colorHex = colorHex,
                allowOverdraft = allowOverdraft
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
            LedgerInvariantChecker.verify(dao)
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
            LedgerInvariantChecker.verify(dao)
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
            LedgerInvariantChecker.verify(dao)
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

    suspend fun saveCategoryBudget(
        categoryId: Long,
        monthKey: String,
        limitPaisa: Long,
        rolloverEnabled: Boolean = false,
        carryoverPaisa: Long = 0L
    ): Long = withContext(Dispatchers.IO) {
        val existing = dao.getBudgetForCategory(categoryId, monthKey)
        val budget = CategoryBudgetEntity(
            id = existing?.id ?: 0L,
            categoryId = categoryId,
            monthKey = monthKey,
            limitPaisa = limitPaisa,
            rolloverEnabled = rolloverEnabled,
            carryoverPaisa = carryoverPaisa
        )
        dao.insertCategoryBudget(budget)
    }

    suspend fun exportDataAsJsonFile(): File =
        hisaabBackupRepository.exportDataAsJsonFile()

    suspend fun restoreDataFromJson(jsonString: String): Result<String> =
        hisaabBackupRepository.restoreDataFromJson(jsonString)

    suspend fun verifyBackupJson(jsonString: String): Result<BackupVerificationReport> =
        hisaabBackupRepository.verifyBackupJson(jsonString)

    suspend fun verifyEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupVerificationReport> =
        hisaabBackupRepository.verifyEncryptedBackup(bytes, passphrase)

    suspend fun createEncryptedBackup(passphrase: CharArray): ByteArray =
        hisaabBackupRepository.createEncryptedBackup(passphrase)

    suspend fun restoreEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupRestoreSummary> =
        hisaabBackupRepository.restoreEncryptedBackup(bytes, passphrase)

    suspend fun hasImportFingerprint(fingerprint: String): Boolean =
        transactionLedgerRepository.hasImportFingerprint(fingerprint)

    suspend fun getDuplicateImportDetail(fingerprint: String): com.example.data.database.ImportHistoryRecord? =
        transactionLedgerRepository.getDuplicateImportDetail(fingerprint)

    suspend fun importBankTransaction(
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        note: String,
        dateEpochMs: Long,
        fingerprint: String,
        categoryId: Long? = null,
        allowDuplicate: Boolean = false
    ): Long = transactionLedgerRepository.importBankTransaction(
        type = type,
        amountPaisa = amountPaisa,
        accountId = accountId,
        note = note,
        dateEpochMs = dateEpochMs,
        fingerprint = fingerprint,
        categoryId = categoryId,
        allowDuplicate = allowDuplicate
    )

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
