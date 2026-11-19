package com.example.data.repository

import com.example.data.database.HisaabDao
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.MonthlySummary
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.Calendar

class TransactionRepository(
    private val dao: HisaabDao
) {
    fun observeTransactions(): Flow<List<TransactionItem>> =
        combine(
            dao.getAllTransactionsFlow(),
            dao.getAllCategoriesFlow(),
            dao.getAllAccountsFlow()
        ) { transactions, categories, accounts ->
            val catMap = categories.associateBy { it.id }
            val accMap = accounts.associateBy { it.id }

            transactions.map { tx ->
                val cat = tx.categoryId?.let { catMap[it] }
                val fromAcc = tx.fromAccountId?.let { accMap[it] }
                val toAcc = tx.toAccountId?.let { accMap[it] }

                TransactionItem(
                    transaction = tx,
                    categoryName = cat?.name,
                    categoryIconKey = cat?.iconKey,
                    categoryColorHex = cat?.colorHex,
                    fromAccountName = fromAcc?.name,
                    toAccountName = toAcc?.name
                )
            }
        }.distinctUntilChanged()

    fun observeRecentTransactions(limit: Int = 5): Flow<List<TransactionItem>> =
        observeTransactions().map { it.take(limit) }.distinctUntilChanged()

    fun observeMonthlySummary(nowEpochMs: Long = System.currentTimeMillis()): Flow<MonthlySummary> {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = nowEpochMs
            add(Calendar.DAY_OF_YEAR, -30)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startEpoch = calendar.timeInMillis

        return combine(
            dao.getPeriodIncomeFlow(startEpoch, nowEpochMs),
            dao.getPeriodExpenseFlow(startEpoch, nowEpochMs)
        ) { income, expense ->
            MonthlySummary(
                incomePaisa = income ?: 0L,
                expensePaisa = expense ?: 0L
            )
        }.distinctUntilChanged()
    }

    fun observeAllCategories(): Flow<List<CategoryEntity>> =
        dao.getAllCategoriesFlow().distinctUntilChanged()

    fun observeCategoriesByType(type: CategoryType): Flow<List<CategoryEntity>> =
        dao.getCategoriesByTypeFlow(type).distinctUntilChanged()

    fun observeBudgetProgress(): Flow<List<BudgetProgressItem>> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfMonth = cal.timeInMillis
        val now = System.currentTimeMillis()

        return combine(
            dao.getCategoriesByTypeFlow(CategoryType.EXPENSE),
            dao.getCategorySpendingFlow(startOfMonth, now)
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
        }.distinctUntilChanged()
    }

    suspend fun recordExpense(
        amountPaisa: Long,
        fromAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null
    ): Long {
        require(amountPaisa > 0) { "Amount must be greater than zero" }
        val tx = TransactionEntity(
            type = TransactionType.EXPENSE,
            amountPaisa = amountPaisa,
            fromAccountId = fromAccountId,
            toAccountId = null,
            categoryId = categoryId,
            note = note.trim(),
            receiptPath = receiptPath,
            recurringOccurrenceId = recurringOccurrenceId,
            dateEpochMs = dateEpochMs
        )
        val txId = dao.insertTransaction(tx)
        if (receiptPath != null) {
            dao.insertReceipt(
                ReceiptAttachmentEntity(
                    transactionId = txId,
                    localRelativePath = receiptPath
                )
            )
        }
        return txId
    }

    suspend fun recordIncome(
        amountPaisa: Long,
        toAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null
    ): Long {
        require(amountPaisa > 0) { "Amount must be greater than zero" }
        val tx = TransactionEntity(
            type = TransactionType.INCOME,
            amountPaisa = amountPaisa,
            fromAccountId = null,
            toAccountId = toAccountId,
            categoryId = categoryId,
            note = note.trim(),
            receiptPath = receiptPath,
            recurringOccurrenceId = recurringOccurrenceId,
            dateEpochMs = dateEpochMs
        )
        val txId = dao.insertTransaction(tx)
        if (receiptPath != null) {
            dao.insertReceipt(
                ReceiptAttachmentEntity(
                    transactionId = txId,
                    localRelativePath = receiptPath
                )
            )
        }
        return txId
    }

    suspend fun recordTransfer(
        amountPaisa: Long,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        dateEpochMs: Long
    ): Long {
        require(amountPaisa > 0) { "Amount must be greater than zero" }
        require(fromAccountId != toAccountId) { "From and To accounts cannot be identical" }
        val tx = TransactionEntity(
            type = TransactionType.TRANSFER,
            amountPaisa = amountPaisa,
            fromAccountId = fromAccountId,
            toAccountId = toAccountId,
            categoryId = null,
            note = note.trim(),
            dateEpochMs = dateEpochMs
        )
        return dao.insertTransaction(tx)
    }

    suspend fun deleteTransaction(id: Long) {
        val tx = dao.getTransactionById(id)
        if (tx != null) {
            dao.deleteTransaction(tx)
        }
    }
}
