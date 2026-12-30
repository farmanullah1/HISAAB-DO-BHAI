package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.accounting.LedgerInvariantChecker
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.CategorySpendingItem
import com.example.data.model.CategoryType
import com.example.data.model.OccurrenceStatus
import com.example.data.model.PendingRecurringItem
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringOccurrenceEntity
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UserReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.util.Calendar

/**
 * Cohesive repository for per-book budgets, monthly category spending,
 * recurring rules/occurrences, and custom user reminders.
 */
class RecurringBudgetRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase,
    private val activeLedgerId: Flow<Long>
) {
    private val db: HisaabDatabase get() = dbProvider()

    @OptIn(ExperimentalCoroutinesApi::class)
    val budgetProgressList: Flow<List<BudgetProgressItem>> = run {
        val startOfMonth = currentMonthStartMs()
        val currentMonthKey = YearMonth.now().toString()

        activeLedgerId.flatMapLatest { ledgerId ->
            combine(
                dao.getCategoriesByTypeFlow(CategoryType.EXPENSE),
                dao.getCategorySpendingSinceForLedgerFlow(startOfMonth, ledgerId),
                dao.getAllCategoryBudgetsFlow()
            ) { categories, spendings, allBudgets ->
                val spentMap = spendings.associate { it.categoryId to it.spentPaisa }
                val bookBudgetMap = allBudgets
                    .filter { it.ledgerId == ledgerId && (it.monthKey == currentMonthKey || it.monthKey == "*") }
                    .sortedBy { if (it.monthKey == currentMonthKey) 0 else 1 }
                    .distinctBy { it.categoryId }
                    .associateBy { it.categoryId }
                categories.mapNotNull { cat ->
                    val bookOverride = bookBudgetMap[cat.id]
                    val limitPaisa = bookOverride?.let { it.limitPaisa + it.carryoverPaisa }
                        ?: cat.monthlyLimitPaisa
                        ?: return@mapNotNull null
                    if (limitPaisa <= 0L) return@mapNotNull null
                    BudgetProgressItem(
                        category = cat,
                        spentPaisa = spentMap[cat.id] ?: 0L,
                        limitPaisa = limitPaisa
                    )
                }
            }
        }.flowOn(Dispatchers.IO)
    }

    val categorySpendingList: Flow<List<CategorySpendingItem>> = run {
        val startOfMonth = currentMonthStartMs()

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
                            percentageOfTotal = if (totalSpent > 0L) {
                                record.spentPaisa.toFloat() / totalSpent.toFloat()
                            } else {
                                0f
                            }
                        )
                    }
                }
        }.flowOn(Dispatchers.IO)
    }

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

    fun getAllCategoryBudgetsFlow(): Flow<List<CategoryBudgetEntity>> = dao.getAllCategoryBudgetsFlow()

    suspend fun saveCategoryBudget(
        categoryId: Long,
        monthKey: String,
        limitPaisa: Long,
        rolloverEnabled: Boolean = false,
        carryoverPaisa: Long = 0L,
        ledgerId: Long = 1L
    ): Long = withContext(Dispatchers.IO) {
        val existing = dao.getBudgetForCategory(categoryId, monthKey, ledgerId)
        val budget = CategoryBudgetEntity(
            id = existing?.id ?: 0L,
            categoryId = categoryId,
            monthKey = monthKey,
            limitPaisa = limitPaisa,
            rolloverEnabled = rolloverEnabled,
            carryoverPaisa = carryoverPaisa,
            ledgerId = ledgerId
        )
        dao.insertCategoryBudget(budget)
    }

    /**
     * Atomically shifts [shiftAmountPaisa] from source envelope cap to target envelope cap
     * inside a single Room transaction. Returns the prior limits for 1-tap Snackbar Undo.
     */
    suspend fun rebalanceCategoryBudgets(
        sourceCategoryId: Long,
        targetCategoryId: Long,
        monthKey: String,
        sourceCurrentLimitPaisa: Long,
        sourceSpentPaisa: Long,
        targetCurrentLimitPaisa: Long,
        shiftAmountPaisa: Long,
        ledgerId: Long = 1L
    ): Result<Pair<Long, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val validation = com.example.core.finance.BudgetRebalanceValidator.validate(
                sourceCategoryId = sourceCategoryId,
                targetCategoryId = targetCategoryId,
                sourceCurrentLimitPaisa = sourceCurrentLimitPaisa,
                sourceSpentPaisa = sourceSpentPaisa,
                targetCurrentLimitPaisa = targetCurrentLimitPaisa,
                shiftAmountPaisa = shiftAmountPaisa
            )
            require(validation.isValid) { validation.errorMessage ?: "Invalid rebalance" }

            db.withTransaction {
                val srcExisting = dao.getBudgetForCategory(sourceCategoryId, monthKey, ledgerId)
                val dstExisting = dao.getBudgetForCategory(targetCategoryId, monthKey, ledgerId)
                val prevSrcTotal = srcExisting?.let { it.limitPaisa + it.carryoverPaisa } ?: sourceCurrentLimitPaisa
                val prevDstTotal = dstExisting?.let { it.limitPaisa + it.carryoverPaisa } ?: targetCurrentLimitPaisa

                val srcCarry = srcExisting?.carryoverPaisa ?: 0L
                val dstCarry = dstExisting?.carryoverPaisa ?: 0L

                val newSrcBase = (validation.sourceNewLimitPaisa - srcCarry).coerceAtLeast(0L)
                val newSrcCarry = (validation.sourceNewLimitPaisa - newSrcBase).coerceAtLeast(0L)
                val newDstBase = (validation.targetNewLimitPaisa - dstCarry).coerceAtLeast(0L)

                dao.insertCategoryBudget(
                    CategoryBudgetEntity(
                        id = srcExisting?.id ?: 0L,
                        categoryId = sourceCategoryId,
                        monthKey = monthKey,
                        limitPaisa = newSrcBase,
                        rolloverEnabled = srcExisting?.rolloverEnabled ?: false,
                        carryoverPaisa = newSrcCarry,
                        ledgerId = ledgerId
                    )
                )
                dao.insertCategoryBudget(
                    CategoryBudgetEntity(
                        id = dstExisting?.id ?: 0L,
                        categoryId = targetCategoryId,
                        monthKey = monthKey,
                        limitPaisa = newDstBase,
                        rolloverEnabled = dstExisting?.rolloverEnabled ?: false,
                        carryoverPaisa = dstCarry,
                        ledgerId = ledgerId
                    )
                )
                prevSrcTotal to prevDstTotal
            }
        }
    }

    suspend fun checkAndGenerateRecurringOccurrences() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val activeRules = dao.getActiveRecurringRules()
        for (rule in activeRules) {
            if (rule.nextDueEpochMs <= now) {
                val existing = dao.getOccurrenceByRuleAndDate(rule.id, rule.nextDueEpochMs)
                if (existing == null) {
                    dao.insertOccurrence(
                        RecurringOccurrenceEntity(
                            ruleId = rule.id,
                            occurrenceDateEpochMs = rule.nextDueEpochMs,
                            status = OccurrenceStatus.PENDING
                        )
                    )
                }
            }
        }
    }

    suspend fun confirmRecurringPayment(occurrenceId: Long): Long = withContext(Dispatchers.IO) {
        db.withTransaction {
            val occ = dao.getOccurrenceById(occurrenceId)
                ?: throw IllegalArgumentException("Occurrence not found")
            if (occ.status == OccurrenceStatus.CONFIRMED && occ.transactionId != null) {
                return@withTransaction occ.transactionId
            }
            require(occ.status != OccurrenceStatus.SKIPPED) {
                "Skipped scheduled payment cannot be confirmed"
            }

            val rule = dao.getRecurringRuleById(occ.ruleId)
                ?: throw IllegalArgumentException("Rule not found")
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

    suspend fun updateRecurringRule(
        rule: RecurringRuleEntity,
        priceChangeSource: String = com.example.data.model.SubscriptionPriceLogEntity.SOURCE_MANUAL,
        priceChangeNote: String = ""
    ) = withContext(Dispatchers.IO) {
        require(rule.title.isNotBlank()) { "Title cannot be blank" }
        require(rule.amountPaisa > 0) { "Amount must be positive" }
        db.withTransaction {
            val previous = dao.getRecurringRuleById(rule.id)
            dao.updateRecurringRule(
                rule.copy(
                    title = rule.title.trim(),
                    note = rule.note.trim()
                )
            )
            if (previous != null && previous.amountPaisa != rule.amountPaisa) {
                dao.insertSubscriptionPriceLog(
                    com.example.data.model.SubscriptionPriceLogEntity(
                        recurringRuleId = rule.id,
                        previousAmountPaisa = previous.amountPaisa,
                        newAmountPaisa = rule.amountPaisa,
                        effectiveEpochMs = System.currentTimeMillis(),
                        source = priceChangeSource,
                        note = priceChangeNote.trim().take(160)
                    )
                )
            }
        }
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

    suspend fun addUserReminder(title: String, dateEpochDay: Long): Long = withContext(Dispatchers.IO) {
        require(title.isNotBlank()) { "Reminder title cannot be blank" }
        dao.insertReminder(
            UserReminderEntity(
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

    private fun currentMonthStartMs(): Long = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
