package com.example.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

data class AccountBalanceRecord(
    val accountId: Long,
    val balancePaisa: Long
)

data class CategorySpentRecord(
    val categoryId: Long,
    val spentPaisa: Long
)

@Dao
interface HisaabDao {

    // --- Accounts ---
    @Query("SELECT * FROM accounts ORDER BY isArchived ASC, id ASC")
    fun getAllAccountsFlow(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE isArchived = 0 ORDER BY id ASC")
    fun getActiveAccountsFlow(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY id ASC")
    suspend fun getAllAccountsList(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: Long): AccountEntity?

    @Query("SELECT * FROM accounts WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getAccountByName(name: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Delete
    suspend fun deleteAccount(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccountById(id: Long)

    @Query("""
        SELECT COALESCE(openingBalancePaisa, 0) +
          COALESCE((SELECT SUM(amountPaisa) FROM transactions WHERE type IN ('INCOME', 'DEBT_BORROWED', 'DEBT_REPAYMENT_IN') AND toAccountId = :id AND voidedAtEpochMs IS NULL), 0) -
          COALESCE((SELECT SUM(amountPaisa) FROM transactions WHERE type IN ('EXPENSE', 'DEBT_LENT', 'DEBT_REPAYMENT_OUT') AND fromAccountId = :id AND voidedAtEpochMs IS NULL), 0) +
          COALESCE((SELECT SUM(amountPaisa) FROM transactions WHERE type = 'TRANSFER' AND toAccountId = :id AND voidedAtEpochMs IS NULL), 0) -
          COALESCE((SELECT SUM(amountPaisa) FROM transactions WHERE type = 'TRANSFER' AND fromAccountId = :id AND voidedAtEpochMs IS NULL), 0)
        FROM accounts WHERE id = :id
    """)
    fun getAccountBalanceFlow(id: Long): Flow<Long?>

    @Query("""
        SELECT 
          a.id AS accountId,
          COALESCE(a.openingBalancePaisa, 0) +
          COALESCE((SELECT SUM(t1.amountPaisa) FROM transactions t1 WHERE t1.type IN ('INCOME', 'DEBT_BORROWED', 'DEBT_REPAYMENT_IN') AND t1.toAccountId = a.id AND t1.voidedAtEpochMs IS NULL), 0) -
          COALESCE((SELECT SUM(t2.amountPaisa) FROM transactions t2 WHERE t2.type IN ('EXPENSE', 'DEBT_LENT', 'DEBT_REPAYMENT_OUT') AND t2.fromAccountId = a.id AND t2.voidedAtEpochMs IS NULL), 0) +
          COALESCE((SELECT SUM(t3.amountPaisa) FROM transactions t3 WHERE t3.type = 'TRANSFER' AND t3.toAccountId = a.id AND t3.voidedAtEpochMs IS NULL), 0) -
          COALESCE((SELECT SUM(t4.amountPaisa) FROM transactions t4 WHERE t4.type = 'TRANSFER' AND t4.fromAccountId = a.id AND t4.voidedAtEpochMs IS NULL), 0) AS balancePaisa
        FROM accounts a
    """)
    fun getAllAccountBalancesFlow(): Flow<List<AccountBalanceRecord>>

    @Query("""
        SELECT 
          COALESCE((SELECT SUM(openingBalancePaisa) FROM accounts WHERE isArchived = 0), 0) +
          COALESCE((SELECT SUM(amountPaisa) FROM transactions WHERE type IN ('INCOME', 'DEBT_BORROWED', 'DEBT_REPAYMENT_IN') AND toAccountId IN (SELECT id FROM accounts WHERE isArchived = 0) AND voidedAtEpochMs IS NULL), 0) -
          COALESCE((SELECT SUM(amountPaisa) FROM transactions WHERE type IN ('EXPENSE', 'DEBT_LENT', 'DEBT_REPAYMENT_OUT') AND fromAccountId IN (SELECT id FROM accounts WHERE isArchived = 0) AND voidedAtEpochMs IS NULL), 0) +
          COALESCE((SELECT SUM(amountPaisa) FROM transactions WHERE type = 'TRANSFER' AND toAccountId IN (SELECT id FROM accounts WHERE isArchived = 0) AND voidedAtEpochMs IS NULL), 0) -
          COALESCE((SELECT SUM(amountPaisa) FROM transactions WHERE type = 'TRANSFER' AND fromAccountId IN (SELECT id FROM accounts WHERE isArchived = 0) AND voidedAtEpochMs IS NULL), 0)
    """)
    fun getTotalBalanceFlow(): Flow<Long?>

    // --- Reserved Money / Remaining Balance ---
    @Query("SELECT * FROM reserved_amounts ORDER BY id DESC")
    fun getAllReservedAmountsFlow(): Flow<List<ReservedAmountEntity>>

    @Query("SELECT * FROM reserved_amounts WHERE isActive = 1 ORDER BY id DESC")
    fun getActiveReservedAmountsFlow(): Flow<List<ReservedAmountEntity>>

    @Query("SELECT COALESCE(SUM(amountPaisa), 0) FROM reserved_amounts WHERE isActive = 1")
    fun getActiveReservedTotalFlow(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReservedAmount(reserved: ReservedAmountEntity): Long

    @Update
    suspend fun updateReservedAmount(reserved: ReservedAmountEntity)

    @Delete
    suspend fun deleteReservedAmount(reserved: ReservedAmountEntity)

    // --- Categories ---
    @Query("SELECT * FROM categories WHERE type = :type ORDER BY id ASC")
    fun getCategoriesByTypeFlow(type: CategoryType): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type ASC, id ASC")
    fun getAllCategoriesFlow(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getAllCategoriesList(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    // Category Spending for Budgets
    @Query("""
        SELECT categoryId, COALESCE(SUM(amountPaisa), 0) AS spentPaisa
        FROM transactions
        WHERE type = 'EXPENSE' AND categoryId IS NOT NULL AND voidedAtEpochMs IS NULL
          AND dateEpochMs >= :startEpochMs AND dateEpochMs <= :endEpochMs
        GROUP BY categoryId
    """)
    fun getCategorySpendingFlow(startEpochMs: Long, endEpochMs: Long): Flow<List<CategorySpentRecord>>

    @Query("""
        SELECT categoryId, COALESCE(SUM(amountPaisa), 0) AS spentPaisa
        FROM transactions
        WHERE type = 'EXPENSE' AND categoryId IS NOT NULL AND voidedAtEpochMs IS NULL
          AND dateEpochMs >= :startEpochMs
        GROUP BY categoryId
    """)
    fun getCategorySpendingSinceFlow(startEpochMs: Long): Flow<List<CategorySpentRecord>>

    @Query("""
        SELECT categoryId, COALESCE(SUM(amountPaisa), 0) AS spentPaisa
        FROM transactions
        WHERE type = 'EXPENSE' AND categoryId IS NOT NULL AND voidedAtEpochMs IS NULL
          AND dateEpochMs >= :startEpochMs AND ledgerId = :ledgerId
        GROUP BY categoryId
    """)
    fun getCategorySpendingSinceForLedgerFlow(startEpochMs: Long, ledgerId: Long): Flow<List<CategorySpentRecord>>

    // --- Transactions ---
    @Query("SELECT * FROM transactions ORDER BY dateEpochMs DESC, id DESC")
    fun getAllTransactionsFlow(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE transferId = :transferId ORDER BY id ASC")
    suspend fun getTransactionsByTransferId(transferId: String): List<TransactionEntity>

    @Query("UPDATE transactions SET debtId = NULL WHERE debtId = :debtId")
    suspend fun unlinkTransactionsFromDebt(debtId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    // Migration transaction re-pointing
    @Query("UPDATE transactions SET fromAccountId = :newAccountId WHERE fromAccountId = :oldAccountId")
    suspend fun repointTransactionsFromAccount(oldAccountId: Long, newAccountId: Long)

    @Query("UPDATE transactions SET toAccountId = :newAccountId WHERE toAccountId = :oldAccountId")
    suspend fun repointTransactionsToAccount(oldAccountId: Long, newAccountId: Long)

    @Query("DELETE FROM transactions WHERE type = 'TRANSFER' AND fromAccountId = :accountId AND toAccountId = :accountId")
    suspend fun removeSelfTransfers(accountId: Long)

    @Query("UPDATE recurring_rules SET accountId = :newAccountId WHERE accountId = :oldAccountId")
    suspend fun repointRecurringRulesAccount(oldAccountId: Long, newAccountId: Long)

    @Query("""
        SELECT COALESCE(SUM(amountPaisa), 0) 
        FROM transactions 
        WHERE type = 'INCOME' AND voidedAtEpochMs IS NULL AND dateEpochMs >= :startEpochMs AND dateEpochMs <= :endEpochMs
    """)
    fun getPeriodIncomeFlow(startEpochMs: Long, endEpochMs: Long): Flow<Long?>

    @Query("""
        SELECT COALESCE(SUM(amountPaisa), 0) 
        FROM transactions 
        WHERE type = 'INCOME' AND voidedAtEpochMs IS NULL AND dateEpochMs >= :startEpochMs
    """)
    fun getPeriodIncomeSinceFlow(startEpochMs: Long): Flow<Long?>

    @Query("""
        SELECT COALESCE(SUM(amountPaisa), 0) 
        FROM transactions 
        WHERE type = 'EXPENSE' AND voidedAtEpochMs IS NULL AND dateEpochMs >= :startEpochMs AND dateEpochMs <= :endEpochMs
    """)
    fun getPeriodExpenseFlow(startEpochMs: Long, endEpochMs: Long): Flow<Long?>

    @Query("""
        SELECT COALESCE(SUM(amountPaisa), 0) 
        FROM transactions 
        WHERE type = 'EXPENSE' AND voidedAtEpochMs IS NULL AND dateEpochMs >= :startEpochMs
    """)
    fun getPeriodExpenseSinceFlow(startEpochMs: Long): Flow<Long?>

    // --- Needs / Shopping Planner ---
    @Query("SELECT * FROM needs ORDER BY id ASC")
    fun getAllNeedsFlow(): Flow<List<NeedEntity>>

    @Query("SELECT * FROM needs WHERE isDone = 0 ORDER BY id DESC")
    fun getActiveNeedsFlow(): Flow<List<NeedEntity>>

    @Query("SELECT * FROM needs WHERE isDone = 1 ORDER BY doneAtEpochMs DESC, id DESC")
    fun getDoneNeedsFlow(): Flow<List<NeedEntity>>

    @Query("SELECT * FROM needs WHERE id = :id")
    suspend fun getNeedById(id: Long): NeedEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNeed(need: NeedEntity): Long

    @Update
    suspend fun updateNeed(need: NeedEntity)

    @Delete
    suspend fun deleteNeed(need: NeedEntity)

    @Query("DELETE FROM needs WHERE isDone = 1")
    suspend fun clearAllDoneNeeds()

    @Query("SELECT COUNT(*) FROM needs WHERE isDone = 0")
    suspend fun countOpenNeeds(): Int

    @Query("SELECT * FROM needs WHERE isDone = 0 ORDER BY id DESC LIMIT :limit")
    suspend fun topOpenNeeds(limit: Int): List<NeedEntity>

    // --- Receipt Attachments ---
    @Query("SELECT * FROM receipt_attachments WHERE transactionId = :transactionId ORDER BY id ASC LIMIT 1")
    fun getReceiptForTransactionFlow(transactionId: Long): Flow<ReceiptAttachmentEntity?>

    @Query("SELECT * FROM receipt_attachments WHERE transactionId = :transactionId ORDER BY id ASC")
    fun getReceiptsForTransactionFlow(transactionId: Long): Flow<List<ReceiptAttachmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(attachment: ReceiptAttachmentEntity): Long

    @Delete
    suspend fun deleteReceipt(attachment: ReceiptAttachmentEntity)

    @Query("DELETE FROM receipt_attachments WHERE id = :receiptId")
    suspend fun deleteReceiptById(receiptId: Long)

    @Query("SELECT * FROM receipt_attachments WHERE transactionId = :transactionId ORDER BY id ASC LIMIT 1")
    suspend fun getReceiptForTransactionOnce(transactionId: Long): ReceiptAttachmentEntity?

    @Query("SELECT * FROM receipt_attachments WHERE transactionId = :transactionId ORDER BY id ASC")
    suspend fun getReceiptsForTransactionOnce(transactionId: Long): List<ReceiptAttachmentEntity>

    @Query("DELETE FROM receipt_attachments WHERE transactionId = :transactionId")
    suspend fun deleteReceiptsForTransaction(transactionId: Long)

    @Query("SELECT * FROM receipt_attachments ORDER BY createdAtEpochMs DESC")
    fun getAllReceiptsFlow(): Flow<List<ReceiptAttachmentEntity>>

    @Query("SELECT * FROM receipt_attachments")
    suspend fun getAllReceiptsOnce(): List<ReceiptAttachmentEntity>

    @Update
    suspend fun updateReceiptAttachment(attachment: ReceiptAttachmentEntity)

    // --- Recurring Rules & Occurrences ---
    @Query("SELECT * FROM recurring_rules ORDER BY isActive DESC, nextDueEpochMs ASC, id DESC")
    fun getAllRecurringRulesFlow(): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules WHERE isActive = 1")
    suspend fun getActiveRecurringRules(): List<RecurringRuleEntity>

    @Query("SELECT * FROM recurring_rules WHERE id = :id")
    suspend fun getRecurringRuleById(id: Long): RecurringRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringRule(rule: RecurringRuleEntity): Long

    @Update
    suspend fun updateRecurringRule(rule: RecurringRuleEntity)

    @Delete
    suspend fun deleteRecurringRule(rule: RecurringRuleEntity)

    @Query("SELECT * FROM recurring_occurrences WHERE status = 'PENDING' ORDER BY occurrenceDateEpochMs ASC")
    fun getPendingOccurrencesFlow(): Flow<List<RecurringOccurrenceEntity>>

    @Query("SELECT * FROM recurring_occurrences WHERE id = :id")
    suspend fun getOccurrenceById(id: Long): RecurringOccurrenceEntity?

    @Query("SELECT * FROM recurring_occurrences WHERE ruleId = :ruleId AND occurrenceDateEpochMs = :dateEpochMs LIMIT 1")
    suspend fun getOccurrenceByRuleAndDate(ruleId: Long, dateEpochMs: Long): RecurringOccurrenceEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOccurrence(occurrence: RecurringOccurrenceEntity): Long

    @Update
    suspend fun updateOccurrence(occurrence: RecurringOccurrenceEntity)

    @Query("DELETE FROM recurring_occurrences WHERE id = :id")
    suspend fun deleteOccurrenceById(id: Long)

    // Counts for integrity check
    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun getAccountsCount(): Int

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoriesCount(): Int

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun getTransactionsCount(): Int

    // --- Karz (Debts & Loans) ---
    @Query("SELECT * FROM debts ORDER BY updatedAtEpochMs DESC, id DESC")
    fun getAllDebtsFlow(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts ORDER BY id ASC")
    suspend fun getAllDebtsOnce(): List<DebtEntity>

    @Query("SELECT * FROM debts WHERE direction = :direction ORDER BY updatedAtEpochMs DESC, id DESC")
    fun getDebtsByDirectionFlow(direction: DebtDirection): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun getDebtById(id: Long): DebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: DebtEntity): Long

    @Update
    suspend fun updateDebt(debt: DebtEntity)

    @Delete
    suspend fun deleteDebt(debt: DebtEntity)

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun deleteDebtById(id: Long)

    @Query("SELECT * FROM debt_events ORDER BY dateEpochMs ASC, id ASC")
    fun getAllDebtEventsFlow(): Flow<List<DebtEventEntity>>

    @Query("SELECT * FROM debt_events ORDER BY id ASC")
    suspend fun getAllDebtEventsOnce(): List<DebtEventEntity>

    @Query("SELECT * FROM debt_events WHERE debtId = :debtId ORDER BY dateEpochMs ASC, id ASC")
    fun getDebtEventsForDebtFlow(debtId: Long): Flow<List<DebtEventEntity>>

    @Query("SELECT * FROM debt_events WHERE debtId = :debtId ORDER BY dateEpochMs ASC, id ASC")
    suspend fun getDebtEventsForDebt(debtId: Long): List<DebtEventEntity>

    @Query("SELECT * FROM debt_events WHERE id = :eventId")
    suspend fun getDebtEventById(eventId: Long): DebtEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebtEvent(event: DebtEventEntity): Long

    @Update
    suspend fun updateDebtEvent(event: DebtEventEntity)

    @Delete
    suspend fun deleteDebtEvent(event: DebtEventEntity)

    @Query("DELETE FROM debt_events WHERE debtId = :debtId")
    suspend fun deleteDebtEventsForDebt(debtId: Long)

    // --- Bulk Clear & Backup Helpers ---
    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    @Query("DELETE FROM receipt_attachments")
    suspend fun clearAllReceipts()

    @Query("DELETE FROM debt_events")
    suspend fun clearAllDebtEvents()

    @Query("DELETE FROM debts")
    suspend fun clearAllDebts()

    @Query("DELETE FROM accounts")
    suspend fun clearAllAccounts()

    @Query("DELETE FROM categories")
    suspend fun clearAllCategories()

    @Query("DELETE FROM needs")
    suspend fun clearAllNeeds()

    @Query("DELETE FROM reserved_amounts")
    suspend fun clearAllReservedAmounts()

    @Query("DELETE FROM recurring_rules")
    suspend fun clearAllRecurringRules()

    @Query("DELETE FROM user_reminder")
    suspend fun clearAllReminders()

    @Query("DELETE FROM recurring_occurrences")
    suspend fun clearAllRecurringOccurrences()

    @Query("DELETE FROM karz_installment")
    suspend fun clearAllKarzInstallments()

    @Query("DELETE FROM kameti_payout")
    suspend fun clearAllKametiPayouts()

    @Query("DELETE FROM kameti_contribution")
    suspend fun clearAllKametiContributions()

    @Query("DELETE FROM kameti")
    suspend fun clearAllKametis()

    @Query("DELETE FROM charity_record")
    suspend fun clearAllCharityRecords()

    @Query("DELETE FROM zakat_calculation")
    suspend fun clearAllZakatCalculations()

    @Query("DELETE FROM category_budget")
    suspend fun clearAllCategoryBudgets()

    @Query("DELETE FROM audit_log")
    suspend fun clearAllAuditLogs()

    @Query("DELETE FROM import_fingerprint")
    suspend fun clearAllImportFingerprints()

    @Query("SELECT * FROM kameti_contribution ORDER BY id ASC")
    suspend fun getAllKametiContributionsOnce(): List<KametiContributionEntity>

    @Query("SELECT * FROM kameti_payout ORDER BY id ASC")
    suspend fun getAllKametiPayoutsOnce(): List<KametiPayoutEntity>

    @Query("SELECT * FROM recurring_occurrences ORDER BY id ASC")
    suspend fun getAllRecurringOccurrencesOnce(): List<RecurringOccurrenceEntity>

    @Query("SELECT * FROM import_fingerprint ORDER BY id ASC")
    suspend fun getAllImportFingerprintsOnce(): List<ImportFingerprintEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOccurrencesWithReplace(occurrences: List<RecurringOccurrenceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFingerprintsWithReplace(fps: List<ImportFingerprintEntity>)

    @Query("SELECT * FROM user_reminder")
    suspend fun getAllRemindersOnce(): List<UserReminderEntity>

    @Query("SELECT COUNT(*) FROM debts")
    suspend fun getDebtsCount(): Int

    @Query("SELECT COUNT(*) FROM debt_events")
    suspend fun getDebtEventsCount(): Int

    @Query("SELECT COUNT(*) FROM needs")
    suspend fun getNeedsCount(): Int

    @Query("SELECT COUNT(*) FROM recurring_rules")
    suspend fun getRecurringRulesCount(): Int

    // --- Kameti (Committee) ---
    @Query("SELECT * FROM kameti WHERE archived = 0 ORDER BY id DESC")
    fun getActiveKametisFlow(): Flow<List<com.example.data.model.KametiEntity>>

    @Query("SELECT * FROM kameti ORDER BY id DESC")
    fun getAllKametisFlow(): Flow<List<com.example.data.model.KametiEntity>>

    @Query("SELECT * FROM kameti ORDER BY id ASC")
    suspend fun getAllKametisOnce(): List<com.example.data.model.KametiEntity>

    @Query("SELECT * FROM kameti WHERE id = :id")
    suspend fun getKametiById(id: Long): com.example.data.model.KametiEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKameti(kameti: com.example.data.model.KametiEntity): Long

    @Update
    suspend fun updateKameti(kameti: com.example.data.model.KametiEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContributions(contributions: List<com.example.data.model.KametiContributionEntity>)

    @Query("SELECT * FROM kameti_contribution WHERE kametiId = :kametiId ORDER BY installmentIndex ASC")
    fun getContributionsForKametiFlow(kametiId: Long): Flow<List<com.example.data.model.KametiContributionEntity>>

    @Query("SELECT * FROM kameti_contribution WHERE kametiId = :kametiId ORDER BY installmentIndex ASC")
    suspend fun getContributionsForKametiOnce(kametiId: Long): List<com.example.data.model.KametiContributionEntity>

    @Query("SELECT * FROM kameti_contribution ORDER BY dueDateEpochDay ASC, installmentIndex ASC")
    fun getAllKametiContributionsFlow(): Flow<List<com.example.data.model.KametiContributionEntity>>

    @Query("SELECT * FROM kameti_contribution WHERE id = :id")
    suspend fun getContributionById(id: Long): com.example.data.model.KametiContributionEntity?

    @Update
    suspend fun updateContribution(contribution: com.example.data.model.KametiContributionEntity)

    @Query("DELETE FROM kameti_contribution WHERE id = :id")
    suspend fun deleteContributionById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayout(payout: com.example.data.model.KametiPayoutEntity): Long

    @Query("SELECT * FROM kameti_payout WHERE kametiId = :kametiId LIMIT 1")
    fun getPayoutForKametiFlow(kametiId: Long): Flow<com.example.data.model.KametiPayoutEntity?>

    @Query("SELECT * FROM kameti_payout ORDER BY expectedDateEpochDay ASC")
    fun getAllKametiPayoutsFlow(): Flow<List<com.example.data.model.KametiPayoutEntity>>

    @Query("SELECT * FROM kameti_payout WHERE kametiId = :kametiId LIMIT 1")
    suspend fun getPayoutForKameti(kametiId: Long): com.example.data.model.KametiPayoutEntity?

    @Update
    suspend fun updatePayout(payout: com.example.data.model.KametiPayoutEntity)

    // --- Karz Installments ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallments(installments: List<com.example.data.model.KarzInstallmentEntity>)

    @Query("SELECT * FROM karz_installment WHERE debtId = :debtId ORDER BY number ASC")
    fun getInstallmentsForDebtFlow(debtId: Long): Flow<List<com.example.data.model.KarzInstallmentEntity>>

    @Query("SELECT * FROM karz_installment ORDER BY dueDateEpochDay ASC")
    fun getAllInstallmentsFlow(): Flow<List<com.example.data.model.KarzInstallmentEntity>>

    @Query("SELECT * FROM karz_installment ORDER BY id ASC")
    suspend fun getAllInstallmentsOnce(): List<com.example.data.model.KarzInstallmentEntity>

    @Query("SELECT * FROM karz_installment WHERE dueDateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dueDateEpochDay ASC")
    fun getInstallmentsDueBetweenFlow(startEpochDay: Long, endEpochDay: Long): Flow<List<com.example.data.model.KarzInstallmentEntity>>

    @Query("SELECT * FROM karz_installment WHERE id = :id")
    suspend fun getInstallmentById(id: Long): com.example.data.model.KarzInstallmentEntity?

    @Query("SELECT COUNT(*) FROM karz_installment WHERE debtId = :debtId")
    suspend fun getInstallmentsCountForDebt(debtId: Long): Int

    @Query("DELETE FROM karz_installment WHERE debtId = :debtId")
    suspend fun clearInstallmentsForDebt(debtId: Long)

    @Update
    suspend fun updateInstallment(installment: com.example.data.model.KarzInstallmentEntity)

    // --- Charity & Zakat ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharityRecord(record: com.example.data.model.CharityRecordEntity): Long

    @Query("SELECT * FROM charity_record ORDER BY id DESC")
    fun getAllCharityRecordsFlow(): Flow<List<com.example.data.model.CharityRecordEntity>>

    @Update
    suspend fun updateCharityRecord(record: com.example.data.model.CharityRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZakatCalculation(calculation: com.example.data.model.ZakatCalculationEntity): Long

    @Query("SELECT * FROM zakat_calculation ORDER BY createdAtEpochMs DESC")
    fun getAllZakatCalculationsFlow(): Flow<List<com.example.data.model.ZakatCalculationEntity>>

    // --- Category Budgets ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategoryBudget(budget: com.example.data.model.CategoryBudgetEntity): Long

    @Query("SELECT * FROM category_budget ORDER BY id ASC")
    fun getAllCategoryBudgetsFlow(): Flow<List<com.example.data.model.CategoryBudgetEntity>>

    @Query("SELECT * FROM category_budget WHERE categoryId = :categoryId AND (monthKey = :monthKey OR monthKey = '*') AND ledgerId = :ledgerId LIMIT 1")
    suspend fun getBudgetForCategory(categoryId: Long, monthKey: String, ledgerId: Long = 1L): com.example.data.model.CategoryBudgetEntity?

    // --- Audit Log ---
    @Insert
    suspend fun insertAuditLog(log: com.example.data.model.AuditLogEntity): Long

    @Query("SELECT * FROM audit_log ORDER BY createdAtEpochMs DESC LIMIT :limit")
    fun getRecentAuditLogsFlow(limit: Int = 100): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_log ORDER BY createdAtEpochMs DESC")
    suspend fun getAllAuditLogsOnce(): List<AuditLogEntity>

    // --- User Reminders ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: com.example.data.model.UserReminderEntity): Long

    @Query("SELECT * FROM user_reminder WHERE id = :id")
    suspend fun getReminderById(id: Long): com.example.data.model.UserReminderEntity?

    @Query("SELECT * FROM user_reminder WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay ASC")
    fun getRemindersDueBetweenFlow(startEpochDay: Long, endEpochDay: Long): Flow<List<com.example.data.model.UserReminderEntity>>

    @Update
    suspend fun updateReminder(reminder: com.example.data.model.UserReminderEntity)

    @Query("DELETE FROM user_reminder WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    // --- Import Fingerprints ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFingerprint(fp: com.example.data.model.ImportFingerprintEntity): Long

    @Query("SELECT COUNT(*) > 0 FROM import_fingerprint WHERE fingerprint = :fingerprint")
    suspend fun hasFingerprint(fingerprint: String): Boolean

    @Query("SELECT transactionId FROM import_fingerprint WHERE fingerprint = :fingerprint LIMIT 1")
    suspend fun getTransactionIdByFingerprint(fingerprint: String): Long?

    @Query("""
        SELECT f.id AS fingerprintId,
               f.fingerprint AS fingerprint,
               f.transactionId AS transactionId,
               f.createdAtEpochMs AS importedAtEpochMs,
               t.type AS txType,
               t.amountPaisa AS amountPaisa,
               t.note AS note,
               t.dateEpochMs AS dateEpochMs,
               t.voidedAtEpochMs AS voidedAtEpochMs
        FROM import_fingerprint f
        LEFT JOIN transactions t ON f.transactionId = t.id
        ORDER BY f.createdAtEpochMs DESC
        LIMIT :limit
    """)
    fun getImportHistoryFlow(limit: Int = 50): Flow<List<ImportHistoryRecord>>

    @Query("""
        SELECT f.id AS fingerprintId,
               f.fingerprint AS fingerprint,
               f.transactionId AS transactionId,
               f.createdAtEpochMs AS importedAtEpochMs,
               t.type AS txType,
               t.amountPaisa AS amountPaisa,
               t.note AS note,
               t.dateEpochMs AS dateEpochMs,
               t.voidedAtEpochMs AS voidedAtEpochMs
        FROM import_fingerprint f
        LEFT JOIN transactions t ON f.transactionId = t.id
        WHERE f.fingerprint = :fingerprint
        LIMIT 1
    """)
    suspend fun getDuplicateImportDetail(fingerprint: String): ImportHistoryRecord?

    // --- Ledger Books (Room v9) ---
    @Query("SELECT * FROM ledger_books WHERE archived = 0 ORDER BY sortOrder ASC, id ASC")
    fun getActiveLedgerBooksFlow(): Flow<List<LedgerBookEntity>>

    @Query("SELECT * FROM ledger_books ORDER BY archived ASC, sortOrder ASC, id ASC")
    fun getAllLedgerBooksFlow(): Flow<List<LedgerBookEntity>>

    @Query("SELECT * FROM ledger_books ORDER BY id ASC")
    suspend fun getAllLedgerBooksOnce(): List<LedgerBookEntity>

    @Query("SELECT * FROM ledger_books WHERE id = :id LIMIT 1")
    suspend fun getLedgerBookById(id: Long): LedgerBookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerBook(book: LedgerBookEntity): Long

    @Update
    suspend fun updateLedgerBook(book: LedgerBookEntity)

    @Query("DELETE FROM ledger_books")
    suspend fun clearAllLedgerBooks()

    // --- Payday Rules (Room v9) ---
    @Query("SELECT * FROM payday_rules ORDER BY isActive DESC, id DESC")
    fun getAllPaydayRulesFlow(): Flow<List<PaydayRuleEntity>>

    @Query("SELECT * FROM payday_rules ORDER BY id ASC")
    suspend fun getAllPaydayRulesOnce(): List<PaydayRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaydayRule(rule: PaydayRuleEntity): Long

    @Update
    suspend fun updatePaydayRule(rule: PaydayRuleEntity)

    @Delete
    suspend fun deletePaydayRule(rule: PaydayRuleEntity)

    @Query("DELETE FROM payday_rules")
    suspend fun clearAllPaydayRules()

    // --- Qada Prayer Logs (Room v9) ---
    @Query("SELECT * FROM qada_prayer_log ORDER BY createdAtEpochMs DESC, id DESC")
    fun getAllQadaLogsFlow(): Flow<List<QadaPrayerLogEntity>>

    @Query("SELECT * FROM qada_prayer_log ORDER BY id ASC")
    suspend fun getAllQadaLogsOnce(): List<QadaPrayerLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQadaLog(entry: QadaPrayerLogEntity): Long

    @Delete
    suspend fun deleteQadaLog(entry: QadaPrayerLogEntity)

    @Query("DELETE FROM qada_prayer_log")
    suspend fun clearAllQadaLogs()

    // --- Ramadan Plans (Room v9) ---
    @Query("SELECT * FROM ramadan_plan ORDER BY hijriYear DESC")
    fun getAllRamadanPlansFlow(): Flow<List<RamadanPlanEntity>>

    @Query("SELECT * FROM ramadan_plan ORDER BY hijriYear ASC")
    suspend fun getAllRamadanPlansOnce(): List<RamadanPlanEntity>

    @Query("SELECT * FROM ramadan_plan WHERE hijriYear = :hijriYear LIMIT 1")
    suspend fun getRamadanPlanForYear(hijriYear: Int): RamadanPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRamadanPlan(plan: RamadanPlanEntity): Long

    @Query("DELETE FROM ramadan_plan")
    suspend fun clearAllRamadanPlans()

    // --- Ramadan Daily Logs (Room v10) ---
    @Query("SELECT * FROM ramadan_daily_log WHERE hijriYear = :hijriYear ORDER BY dayOfMonth ASC")
    fun getRamadanDailyLogsForYearFlow(hijriYear: Int): Flow<List<RamadanDailyLogEntity>>

    @Query("SELECT * FROM ramadan_daily_log ORDER BY hijriYear ASC, dayOfMonth ASC")
    fun getAllRamadanDailyLogsFlow(): Flow<List<RamadanDailyLogEntity>>

    @Query("SELECT * FROM ramadan_daily_log ORDER BY hijriYear ASC, dayOfMonth ASC")
    suspend fun getAllRamadanDailyLogsOnce(): List<RamadanDailyLogEntity>

    @Query("SELECT * FROM ramadan_daily_log WHERE hijriYear = :hijriYear AND dayOfMonth = :dayOfMonth LIMIT 1")
    suspend fun getRamadanDailyLog(hijriYear: Int, dayOfMonth: Int): RamadanDailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRamadanDailyLog(entry: RamadanDailyLogEntity): Long

    @Query("DELETE FROM ramadan_daily_log")
    suspend fun clearAllRamadanDailyLogs()

    // --- CSV Mapping Profiles (Room v10) ---
    @Query("SELECT * FROM csv_mapping_profiles ORDER BY updatedAtEpochMs DESC, name ASC")
    fun getAllCsvMappingProfilesFlow(): Flow<List<CsvMappingProfileEntity>>

    @Query("SELECT * FROM csv_mapping_profiles ORDER BY id ASC")
    suspend fun getAllCsvMappingProfilesOnce(): List<CsvMappingProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCsvMappingProfile(profile: CsvMappingProfileEntity): Long

    @Delete
    suspend fun deleteCsvMappingProfile(profile: CsvMappingProfileEntity)

    @Query("DELETE FROM csv_mapping_profiles")
    suspend fun clearAllCsvMappingProfiles()

    // --- FX Rate Snapshots (Room v11) ---
    @Query("SELECT * FROM fx_rate_snapshots ORDER BY epochDay DESC, id DESC")
    fun getAllFxRateSnapshotsFlow(): Flow<List<com.example.data.model.FxRateSnapshotEntity>>

    @Query("SELECT * FROM fx_rate_snapshots ORDER BY epochDay ASC, id ASC")
    suspend fun getAllFxRateSnapshotsOnce(): List<com.example.data.model.FxRateSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFxRateSnapshot(snapshot: com.example.data.model.FxRateSnapshotEntity): Long

    @Update
    suspend fun updateFxRateSnapshot(snapshot: com.example.data.model.FxRateSnapshotEntity)

    @Delete
    suspend fun deleteFxRateSnapshot(snapshot: com.example.data.model.FxRateSnapshotEntity)

    @Query("DELETE FROM fx_rate_snapshots")
    suspend fun clearAllFxRateSnapshots()

    // --- Batch Ledger Reassignment (Room v11/v12) ---
    @Query("SELECT * FROM transactions WHERE id IN (:ids)")
    suspend fun getTransactionsByIdsOnce(ids: List<Long>): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE transferId IN (:transferIds)")
    suspend fun getTransactionsByTransferIdsOnce(transferIds: List<String>): List<TransactionEntity>

    @Query("UPDATE transactions SET ledgerId = :targetLedgerId WHERE id IN (:ids)")
    suspend fun moveTransactionsToLedger(ids: List<Long>, targetLedgerId: Long): Int

    @Query("UPDATE transactions SET ledgerId = :ledgerId, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :id")
    suspend fun updateTransactionLedgerById(id: Long, ledgerId: Long, updatedAtEpochMs: Long): Int

    @Query("UPDATE transactions SET ledgerId = :targetLedgerId WHERE transferId IN (:transferIds) AND ledgerId != :targetLedgerId")
    suspend fun moveTransferPairsToLedger(transferIds: List<String>, targetLedgerId: Long): Int

    @Query("UPDATE transactions SET categoryId = :categoryId, updatedAtEpochMs = :updatedAtEpochMs WHERE id IN (:ids) AND type = :expectedType AND voidedAtEpochMs IS NULL")
    suspend fun batchUpdateTransactionCategoryByType(
        ids: List<Long>,
        categoryId: Long,
        expectedType: TransactionType,
        updatedAtEpochMs: Long
    ): Int

    @Query("UPDATE transactions SET categoryId = :categoryId, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :id AND voidedAtEpochMs IS NULL")
    suspend fun updateTransactionCategoryById(id: Long, categoryId: Long?, updatedAtEpochMs: Long): Int

    @Query("UPDATE accounts SET ledgerId = :targetLedgerId WHERE id IN (:accountIds)")
    suspend fun moveAccountsToLedger(accountIds: List<Long>, targetLedgerId: Long): Int

    // --- Receipt Service Logs (Room v13) ---
    @Query("SELECT * FROM receipt_service_logs WHERE receiptId = :receiptId ORDER BY epochDay DESC, id DESC")
    fun getServiceLogsForReceiptFlow(receiptId: Long): Flow<List<ReceiptServiceLogEntity>>

    @Query("SELECT * FROM receipt_service_logs ORDER BY epochDay DESC, id DESC")
    fun getAllReceiptServiceLogsFlow(): Flow<List<ReceiptServiceLogEntity>>

    @Query("SELECT * FROM receipt_service_logs ORDER BY id ASC")
    suspend fun getAllReceiptServiceLogsOnce(): List<ReceiptServiceLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceiptServiceLog(log: ReceiptServiceLogEntity): Long

    @Delete
    suspend fun deleteReceiptServiceLog(log: ReceiptServiceLogEntity)

    @Query("DELETE FROM receipt_service_logs")
    suspend fun clearAllReceiptServiceLogs()

    // --- Saved Forecast What-If Scenarios (Room v13) ---
    @Query("SELECT * FROM forecast_scenarios ORDER BY createdAtEpochMs DESC, id DESC")
    fun getAllForecastScenariosFlow(): Flow<List<ForecastScenarioEntity>>

    @Query("SELECT * FROM forecast_scenarios ORDER BY id ASC")
    suspend fun getAllForecastScenariosOnce(): List<ForecastScenarioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertForecastScenario(scenario: ForecastScenarioEntity): Long

    @Delete
    suspend fun deleteForecastScenario(scenario: ForecastScenarioEntity)

    @Query("DELETE FROM forecast_scenarios")
    suspend fun clearAllForecastScenarios()

    // --- Unified Auto-Categorization Rules (Room v14) ---
    @Query("SELECT * FROM auto_category_rules ORDER BY priority ASC, id ASC")
    fun getAllAutoCategoryRulesFlow(): Flow<List<com.example.data.model.AutoCategoryRuleEntity>>

    @Query("SELECT * FROM auto_category_rules ORDER BY priority ASC, id ASC")
    suspend fun getAllAutoCategoryRulesOnce(): List<com.example.data.model.AutoCategoryRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutoCategoryRule(rule: com.example.data.model.AutoCategoryRuleEntity): Long

    @Update
    suspend fun updateAutoCategoryRule(rule: com.example.data.model.AutoCategoryRuleEntity)

    @Delete
    suspend fun deleteAutoCategoryRule(rule: com.example.data.model.AutoCategoryRuleEntity)

    @Query("DELETE FROM auto_category_rules")
    suspend fun clearAllAutoCategoryRules()

    // --- Multi-Category Transaction Splits (Room v14) ---
    @Query("SELECT * FROM transaction_splits ORDER BY id ASC")
    fun getAllTransactionSplitsFlow(): Flow<List<com.example.data.model.TransactionSplitEntity>>

    @Query("SELECT * FROM transaction_splits ORDER BY id ASC")
    suspend fun getAllTransactionSplitsOnce(): List<com.example.data.model.TransactionSplitEntity>

    @Query("SELECT * FROM transaction_splits WHERE transactionId = :transactionId ORDER BY id ASC")
    fun getSplitsForTransactionFlow(transactionId: Long): Flow<List<com.example.data.model.TransactionSplitEntity>>

    @Query("SELECT * FROM transaction_splits WHERE transactionId = :transactionId ORDER BY id ASC")
    suspend fun getSplitsForTransactionOnce(transactionId: Long): List<com.example.data.model.TransactionSplitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionSplit(split: com.example.data.model.TransactionSplitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactionSplits(splits: List<com.example.data.model.TransactionSplitEntity>)

    @Query("DELETE FROM transaction_splits WHERE transactionId = :transactionId")
    suspend fun deleteSplitsForTransaction(transactionId: Long)

    @Query("DELETE FROM transaction_splits")
    suspend fun clearAllTransactionSplits()

    // --- Physical Assets, Gold, Silver & Property (Room v15) ---
    @Query("SELECT * FROM physical_assets WHERE archived = 0 ORDER BY category ASC, id DESC")
    fun getActivePhysicalAssetsFlow(): Flow<List<PhysicalAssetEntity>>

    @Query("SELECT * FROM physical_assets ORDER BY archived ASC, category ASC, id DESC")
    fun getAllPhysicalAssetsFlow(): Flow<List<PhysicalAssetEntity>>

    @Query("SELECT * FROM physical_assets ORDER BY id ASC")
    suspend fun getAllPhysicalAssetsOnce(): List<PhysicalAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhysicalAsset(asset: PhysicalAssetEntity): Long

    @Update
    suspend fun updatePhysicalAsset(asset: PhysicalAssetEntity)

    @Delete
    suspend fun deletePhysicalAsset(asset: PhysicalAssetEntity)

    @Query("DELETE FROM physical_assets")
    suspend fun clearAllPhysicalAssets()

    // --- Subscription Price-Hike Logs (Room v15) ---
    @Query("SELECT * FROM subscription_price_logs ORDER BY effectiveEpochMs DESC, id DESC")
    fun getAllSubscriptionPriceLogsFlow(): Flow<List<SubscriptionPriceLogEntity>>

    @Query("SELECT * FROM subscription_price_logs WHERE recurringRuleId = :ruleId ORDER BY effectiveEpochMs DESC, id DESC")
    fun getPriceLogsForRuleFlow(ruleId: Long): Flow<List<SubscriptionPriceLogEntity>>

    @Query("SELECT * FROM subscription_price_logs ORDER BY id ASC")
    suspend fun getAllSubscriptionPriceLogsOnce(): List<SubscriptionPriceLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscriptionPriceLog(log: SubscriptionPriceLogEntity): Long

    @Query("DELETE FROM subscription_price_logs")
    suspend fun clearAllSubscriptionPriceLogs()
}

data class ImportHistoryRecord(
    val fingerprintId: Long,
    val fingerprint: String,
    val transactionId: Long,
    val importedAtEpochMs: Long,
    val txType: TransactionType?,
    val amountPaisa: Long?,
    val note: String?,
    val dateEpochMs: Long?,
    val voidedAtEpochMs: Long?
)

