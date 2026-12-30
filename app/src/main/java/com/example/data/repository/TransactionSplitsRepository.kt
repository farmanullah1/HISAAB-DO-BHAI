package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.finance.SplitAllocationValidator
import com.example.core.finance.SplitDraftLine
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.TransactionSplitEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Focused repository managing multi-category split lines on a parent transaction (Room v14).
 */
class TransactionSplitsRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) {
    val allSplits: Flow<List<TransactionSplitEntity>> = dao.getAllTransactionSplitsFlow()

    fun observeSplitsForTransaction(transactionId: Long): Flow<List<TransactionSplitEntity>> =
        dao.getSplitsForTransactionFlow(transactionId)

    suspend fun getSplitsForTransactionOnce(transactionId: Long): List<TransactionSplitEntity> =
        withContext(Dispatchers.IO) {
            dao.getSplitsForTransactionOnce(transactionId)
        }

    suspend fun replaceSplits(
        transactionId: Long,
        parentAmountPaisa: Long,
        lines: List<SplitDraftLine>
    ): Result<Int> = withContext(Dispatchers.IO) {
        val validation = SplitAllocationValidator.validate(parentAmountPaisa, lines)
        if (!validation.isValid) {
            return@withContext Result.failure(
                IllegalArgumentException(validation.errorMessage ?: "Invalid split allocation")
            )
        }
        val db = dbProvider()
        db.withTransaction {
            dao.deleteSplitsForTransaction(transactionId)
            if (lines.isNotEmpty()) {
                val entities = lines.map { line ->
                    TransactionSplitEntity(
                        transactionId = transactionId,
                        categoryId = line.categoryId,
                        amountPaisa = line.amountPaisa,
                        note = line.note.trim().take(120)
                    )
                }
                dao.insertTransactionSplits(entities)
            }
        }
        Result.success(lines.size)
    }

    suspend fun clearSplitsForTransaction(transactionId: Long) = withContext(Dispatchers.IO) {
        dao.deleteSplitsForTransaction(transactionId)
    }
}
