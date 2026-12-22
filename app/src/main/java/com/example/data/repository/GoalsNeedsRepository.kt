package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.accounting.LedgerInvariantChecker
import com.example.core.finance.TransactionTagCodec
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.CategoryType
import com.example.data.model.GoalEntryEntity
import com.example.data.model.NeedEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.LocalDate

internal class GoalsNeedsRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) {

    val activeNeeds: Flow<List<NeedEntity>> = dao.getActiveNeedsFlow()
    val doneNeeds: Flow<List<NeedEntity>> = dao.getDoneNeedsFlow()

    val topTemplates: Flow<List<TxnTemplateEntity>>
        get() = dbProvider().templateDao().observeTop()

    suspend fun saveTemplate(
        label: String,
        type: TransactionType,
        amountPaisa: Long?,
        accountId: Long?,
        categoryId: Long?,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        require(label.isNotBlank()) { "Template label cannot be blank" }
        val entity = TxnTemplateEntity(
            label = label.trim().take(24),
            type = type.name,
            amountPaisa = amountPaisa,
            accountId = accountId,
            categoryId = categoryId,
            note = note.trim(),
            lastUsedEpochMs = System.currentTimeMillis()
        )
        dbProvider().templateDao().insert(entity)
    }

    suspend fun markTemplateUsed(templateId: Long) = withContext(Dispatchers.IO) {
        dbProvider().templateDao().markUsed(templateId, System.currentTimeMillis())
    }

    suspend fun archiveTemplate(templateId: Long) = withContext(Dispatchers.IO) {
        dbProvider().templateDao().archive(templateId)
    }

    val savingsGoalsWithProgress: Flow<List<HisaabRepository.SavingsGoalProgress>>
        get() {
            val gDao = dbProvider().goalDao()
            return combine(gDao.observeGoals(), gDao.observeSaved()) { goals, savedList ->
                val savedMap = savedList.associate { it.goalId to it.saved }
                goals.map { goal ->
                    HisaabRepository.SavingsGoalProgress(
                        goal = goal,
                        savedPaisa = (savedMap[goal.id] ?: 0L).coerceAtLeast(0L)
                    )
                }
            }.flowOn(Dispatchers.IO)
        }

    val totalGoalsSavedPaisa: Flow<Long>
        get() = dbProvider().goalDao().observeTotalSetAside()

    fun getGoalEntriesFlow(goalId: Long): Flow<List<GoalEntryEntity>> =
        dbProvider().goalDao().observeEntriesForGoal(goalId)

    suspend fun createSavingsGoal(
        name: String,
        targetPaisa: Long,
        targetEpochDay: Long? = null,
        initialSavedPaisa: Long = 0L
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Goal name cannot be blank" }
        require(targetPaisa > 0L) { "Target amount must be greater than zero" }
        val db = dbProvider()
        val gDao = db.goalDao()
        db.withTransaction {
            val id = gDao.insertGoal(
                SavingsGoalEntity(
                    name = name.trim().take(40),
                    targetPaisa = targetPaisa,
                    targetEpochDay = targetEpochDay,
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
            if (initialSavedPaisa > 0L) {
                gDao.insertEntry(
                    GoalEntryEntity(
                        goalId = id,
                        amountPaisa = initialSavedPaisa,
                        epochDay = LocalDate.now().toEpochDay(),
                        note = "Opening deposit"
                    )
                )
            }
            id
        }
    }

    suspend fun updateSavingsGoal(
        goalId: Long,
        name: String,
        targetPaisa: Long,
        targetEpochDay: Long?
    ) = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Goal name cannot be blank" }
        require(targetPaisa > 0L) { "Target amount must be greater than zero" }
        val gDao = dbProvider().goalDao()
        val existing = gDao.getGoalById(goalId) ?: throw IllegalArgumentException("Savings jar not found")
        gDao.updateGoal(
            existing.copy(
                name = name.trim().take(40),
                targetPaisa = targetPaisa,
                targetEpochDay = targetEpochDay
            )
        )
    }

    suspend fun addGoalContribution(
        goalId: Long,
        amountPaisa: Long,
        note: String = "",
        deductAccountId: Long? = null
    ) = withContext(Dispatchers.IO) {
        require(amountPaisa != 0L) { "Amount cannot be zero" }
        val db = dbProvider()
        val gDao = db.goalDao()
        val todayEpochDay = LocalDate.now().toEpochDay()
        val cleanNote = note.trim()

        db.withTransaction {
            val currentSaved = gDao.savedFor(goalId)
            val clamped = if (amountPaisa < 0L && -amountPaisa > currentSaved) -currentSaved else amountPaisa
            if (clamped == 0L) return@withTransaction

            gDao.insertEntry(
                GoalEntryEntity(
                    goalId = goalId,
                    amountPaisa = clamped,
                    epochDay = todayEpochDay,
                    note = cleanNote.ifEmpty { if (clamped > 0L) "Deposit" else "Withdrawal" }
                )
            )

            if (clamped > 0L && deductAccountId != null) {
                val goal = gDao.getGoalById(goalId)
                val expenseCategories = dao.getAllCategoriesList()
                    .filter { it.type == CategoryType.EXPENSE }
                val cat = expenseCategories.firstOrNull {
                    it.name.contains("Saving", ignoreCase = true) || it.name.contains("Other", ignoreCase = true)
                } ?: expenseCategories.firstOrNull()
                val baseLabel = if (cleanNote.isNotBlank()) {
                    "Savings jar: ${goal?.name ?: "Goal"} ($cleanNote)"
                } else {
                    "Savings jar: ${goal?.name ?: "Goal"}"
                }
                val encodedNote = TransactionTagCodec.encode(
                    cleanNote = baseLabel,
                    tags = listOf("savings-jar")
                )
                dao.insertTransaction(
                    TransactionEntity(
                        type = TransactionType.EXPENSE,
                        amountPaisa = clamped,
                        fromAccountId = deductAccountId,
                        toAccountId = null,
                        categoryId = cat?.id,
                        note = encodedNote,
                        dateEpochMs = System.currentTimeMillis()
                    )
                )
            }
            LedgerInvariantChecker.verify(dao)
        }
    }

    suspend fun archiveSavingsGoal(goalId: Long) = withContext(Dispatchers.IO) {
        dbProvider().goalDao().archiveGoal(goalId)
    }

    suspend fun addReservedAmount(
        title: String,
        amountPaisa: Long,
        targetDateEpochMs: Long?,
        note: String,
        accountId: Long? = null
    ): Long = withContext(Dispatchers.IO) {
        require(title.isNotBlank()) { "Reservation title cannot be blank" }
        require(amountPaisa > 0) { "Reserved amount must be greater than zero" }
        dao.insertReservedAmount(
            ReservedAmountEntity(
                title = title.trim(),
                amountPaisa = amountPaisa,
                targetDateEpochMs = targetDateEpochMs,
                accountId = accountId,
                note = note.trim()
            )
        )
    }

    suspend fun updateReservedAmount(reserved: ReservedAmountEntity) = withContext(Dispatchers.IO) {
        dao.updateReservedAmount(reserved)
    }

    suspend fun toggleReservedAmountActive(reserved: ReservedAmountEntity) = withContext(Dispatchers.IO) {
        dao.updateReservedAmount(reserved.copy(isActive = !reserved.isActive))
    }

    suspend fun deleteReservedAmount(reserved: ReservedAmountEntity) = withContext(Dispatchers.IO) {
        dao.deleteReservedAmount(reserved)
    }

    suspend fun addNeed(
        name: String,
        expectedPricePaisa: Long?,
        whereToGet: String,
        externalUrl: String,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Need name cannot be blank" }
        dao.insertNeed(
            NeedEntity(
                name = name.trim(),
                expectedPricePaisa = expectedPricePaisa,
                whereToGet = whereToGet.trim(),
                externalUrl = externalUrl.trim(),
                note = note.trim()
            )
        )
    }

    suspend fun updateNeed(need: NeedEntity) = withContext(Dispatchers.IO) {
        dao.updateNeed(need)
    }

    suspend fun toggleNeedDone(need: NeedEntity) = withContext(Dispatchers.IO) {
        val updated = if (need.isDone) {
            need.copy(isDone = false, doneAtEpochMs = null)
        } else {
            need.copy(isDone = true, doneAtEpochMs = System.currentTimeMillis())
        }
        dao.updateNeed(updated)
    }

    suspend fun deleteNeed(needId: Long): NeedEntity? = withContext(Dispatchers.IO) {
        val need = dao.getNeedById(needId) ?: return@withContext null
        dao.deleteNeed(need)
        need
    }

    suspend fun restoreNeed(need: NeedEntity) = withContext(Dispatchers.IO) {
        dao.insertNeed(need)
    }

    suspend fun clearAllDoneNeeds() = withContext(Dispatchers.IO) {
        dao.clearAllDoneNeeds()
    }

    suspend fun buyNeed(
        need: NeedEntity,
        accountId: Long,
        actualAmountPaisa: Long,
        categoryId: Long? = null
    ): Long = withContext(Dispatchers.IO) {
        require(actualAmountPaisa > 0) { "Amount must be greater than zero" }
        dbProvider().withTransaction {
            val currentNeed = dao.getNeedById(need.id) ?: need
            require(!currentNeed.isDone) { "This item has already been purchased" }

            val cats = dao.getAllCategoriesList()
            val effCatId = categoryId ?: (
                cats.firstOrNull {
                    it.type == CategoryType.EXPENSE && (it.name.contains("Shopping", ignoreCase = true) || it.name.contains("General", ignoreCase = true))
                }?.id
                    ?: cats.firstOrNull { it.type == CategoryType.EXPENSE }?.id
                    ?: 1L
                )

            val now = System.currentTimeMillis()
            val tx = TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = actualAmountPaisa,
                fromAccountId = accountId,
                toAccountId = null,
                categoryId = effCatId,
                note = currentNeed.name + (if (currentNeed.note.isNotBlank()) " · ${currentNeed.note}" else ""),
                dateEpochMs = now
            )
            val txId = dao.insertTransaction(tx)
            dao.updateNeed(currentNeed.copy(isDone = true, doneAtEpochMs = now))
            LedgerInvariantChecker.verify(dao)
            txId
        }
    }
}
