package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.CategoryType
import com.example.data.model.LedgerBookEntity
import com.example.data.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Focused repository helper handling multi-ledger book CRUD, batch transaction
 * ledger reassignment (with undo), batch category reassignment (with undo),
 * and moving wallets between ledger books.
 */
class LedgerBookRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) {
    val activeLedgerBooks: Flow<List<LedgerBookEntity>> = dao.getActiveLedgerBooksFlow()
    val allLedgerBooks: Flow<List<LedgerBookEntity>> = dao.getAllLedgerBooksFlow()

    suspend fun createLedgerBook(name: String, iconKey: String, colorHex: String): Long = withContext(Dispatchers.IO) {
        val clean = name.trim().take(32)
        require(clean.isNotEmpty()) { "Book name cannot be empty" }
        val existingCount = dao.getAllLedgerBooksOnce().size
        dao.insertLedgerBook(
            LedgerBookEntity(
                name = clean,
                iconKey = iconKey,
                colorHex = colorHex,
                sortOrder = existingCount,
                isDefault = false,
                archived = false
            )
        )
    }

    suspend fun renameLedgerBook(book: LedgerBookEntity, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim().take(32)
        if (clean.isEmpty()) return@withContext
        dao.updateLedgerBook(book.copy(name = clean))
    }

    suspend fun updateLedgerBookDetails(
        book: LedgerBookEntity,
        name: String,
        iconKey: String,
        colorHex: String
    ) = withContext(Dispatchers.IO) {
        val clean = name.trim().take(32)
        require(clean.isNotEmpty()) { "Book name cannot be empty" }
        dao.updateLedgerBook(book.copy(name = clean, iconKey = iconKey, colorHex = colorHex))
    }

    suspend fun setLedgerBookArchived(book: LedgerBookEntity, archived: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (book.isDefault) return@withContext false
        if (archived) {
            val activeCount = dao.getAllLedgerBooksOnce().count { !it.archived }
            if (activeCount <= 1) return@withContext false
        }
        dao.updateLedgerBook(book.copy(archived = archived))
        true
    }

    suspend fun batchUpdateTransactionCategoryWithUndo(ids: Set<Long>, categoryId: Long): Map<Long, Long?> =
        withContext(Dispatchers.IO) {
            if (ids.isEmpty()) return@withContext emptyMap()
            val db = dbProvider()
            val previousCategories = linkedMapOf<Long, Long?>()
            db.withTransaction {
                val category = dao.getCategoryById(categoryId)
                    ?: throw IllegalStateException("Selected category no longer exists")
                val targetType = when (category.type) {
                    CategoryType.INCOME -> TransactionType.INCOME
                    CategoryType.EXPENSE -> TransactionType.EXPENSE
                }
                val now = System.currentTimeMillis()
                val selectedRows = dao.getTransactionsByIdsOnce(ids.toList())
                selectedRows.forEach { row ->
                    if (row.type == targetType && row.voidedAtEpochMs == null && row.categoryId != category.id) {
                        previousCategories[row.id] = row.categoryId
                    }
                }
                if (previousCategories.isNotEmpty()) {
                    dao.batchUpdateTransactionCategoryByType(
                        ids = previousCategories.keys.toList(),
                        categoryId = category.id,
                        expectedType = targetType,
                        updatedAtEpochMs = now
                    )
                    dao.insertAuditLog(
                        AuditLogEntity(
                            entityType = "TXN_BATCH",
                            entityId = category.id,
                            action = "REASSIGN_CATEGORY",
                            amountPaisa = previousCategories.size.toLong(),
                            createdAtEpochMs = now
                        )
                    )
                }
            }
            previousCategories
        }

    suspend fun restoreTransactionCategories(previousByTxId: Map<Long, Long?>): Int = withContext(Dispatchers.IO) {
        if (previousByTxId.isEmpty()) return@withContext 0
        val db = dbProvider()
        var restored = 0
        val now = System.currentTimeMillis()
        db.withTransaction {
            previousByTxId.forEach { (txId, oldCatId) ->
                restored += dao.updateTransactionCategoryById(txId, oldCatId, now)
            }
            if (restored > 0) {
                dao.insertAuditLog(
                    AuditLogEntity(
                        entityType = "TXN_BATCH",
                        entityId = 0L,
                        action = "UNDO_CATEGORY",
                        amountPaisa = restored.toLong(),
                        createdAtEpochMs = now
                    )
                )
            }
        }
        restored
    }

    suspend fun moveTransactionsToLedgerWithUndo(ids: Set<Long>, targetLedgerId: Long): Map<Long, Long> =
        withContext(Dispatchers.IO) {
            if (ids.isEmpty()) return@withContext emptyMap()
            val db = dbProvider()
            val previousByTxId = linkedMapOf<Long, Long>()
            db.withTransaction {
                val targetBook = dao.getLedgerBookById(targetLedgerId)
                    ?: throw IllegalStateException("Target ledger book no longer exists")
                val idList = ids.toList()
                val selectedRows = dao.getTransactionsByIdsOnce(idList)
                if (selectedRows.isEmpty()) return@withTransaction
                val transferIds = selectedRows.mapNotNull { it.transferId?.takeIf(String::isNotBlank) }.distinct()
                val pairedRows = if (transferIds.isNotEmpty()) {
                    dao.getTransactionsByTransferIdsOnce(transferIds)
                } else {
                    emptyList()
                }
                val allRows = (selectedRows + pairedRows).distinctBy { it.id }
                val toMove = allRows.filter { it.ledgerId != targetBook.id }
                if (toMove.isEmpty()) return@withTransaction
                toMove.forEach { previousByTxId[it.id] = it.ledgerId }

                dao.moveTransactionsToLedger(idList, targetBook.id)
                if (transferIds.isNotEmpty()) {
                    dao.moveTransferPairsToLedger(transferIds, targetBook.id)
                }
                dao.insertAuditLog(
                    AuditLogEntity(
                        entityType = "LEDGER_MOVE",
                        entityId = targetBook.id,
                        action = "MOVE_TXNS",
                        amountPaisa = previousByTxId.size.toLong(),
                        createdAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
            previousByTxId
        }

    suspend fun restoreTransactionLedgers(previousByTxId: Map<Long, Long>): Int = withContext(Dispatchers.IO) {
        if (previousByTxId.isEmpty()) return@withContext 0
        val db = dbProvider()
        var restored = 0
        val now = System.currentTimeMillis()
        db.withTransaction {
            previousByTxId.forEach { (txId, prevLedgerId) ->
                restored += dao.updateTransactionLedgerById(txId, prevLedgerId, now)
            }
            if (restored > 0) {
                dao.insertAuditLog(
                    AuditLogEntity(
                        entityType = "LEDGER_MOVE",
                        entityId = 0L,
                        action = "UNDO_MOVE_TXNS",
                        amountPaisa = restored.toLong(),
                        createdAtEpochMs = now
                    )
                )
            }
        }
        restored
    }

    suspend fun moveAccountsToLedger(accountIds: Set<Long>, targetLedgerId: Long): Int = withContext(Dispatchers.IO) {
        if (accountIds.isEmpty()) return@withContext 0
        val db = dbProvider()
        var moved = 0
        db.withTransaction {
            val targetBook = dao.getLedgerBookById(targetLedgerId)
                ?: throw IllegalStateException("Target ledger book no longer exists")
            moved = dao.moveAccountsToLedger(accountIds.toList(), targetBook.id)
            dao.insertAuditLog(
                AuditLogEntity(
                    entityType = "LEDGER_MOVE",
                    entityId = targetBook.id,
                    action = "MOVE_ACCOUNTS",
                    amountPaisa = moved.toLong(),
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
        }
        moved
    }
}
