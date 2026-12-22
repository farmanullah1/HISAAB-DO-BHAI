package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.room.withTransaction
import com.example.core.accounting.LedgerInvariantChecker
import com.example.core.finance.TransactionTagCodec
import com.example.core.receipt.ReceiptPathMigrator
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.database.ImportHistoryRecord
import com.example.data.model.ImportFingerprintEntity
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class TransactionLedgerRepository(
    context: Context,
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) : TransactionRepository {

    private val appContext = context.applicationContext

    private fun normalizeReceiptPath(rawPath: String?): String? {
        if (rawPath.isNullOrBlank()) return null
        val trimmed = rawPath.trim()
        if (trimmed.startsWith("missing:")) return trimmed
        val receiptsDir = ReceiptPathMigrator.receiptsDir(appContext)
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

        existing.filter { it.localRelativePath !in targetSet }.forEach { obsolete ->
            dao.deleteReceiptById(obsolete.id)
        }

        for (path in targetPaths) {
            val fileSize = ReceiptPathMigrator
                .resolveReceiptFile(appContext, path)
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

    override suspend fun recordExpense(
        amountPaisa: Long,
        fromAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String?,
        recurringOccurrenceId: Long?,
        receiptPaths: List<String>
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0) { "Amount must be greater than zero" }
        val mergedReceipts = (listOfNotNull(receiptPath) + receiptPaths)
            .mapNotNull { normalizeReceiptPath(it) }
            .distinct()
            .take(MAX_RECEIPTS_PER_TRANSACTION)
        val primaryReceipt = mergedReceipts.firstOrNull()
        dbProvider().withTransaction {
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
            LedgerInvariantChecker.verify(dao)
            txId
        }
    }

    override suspend fun recordIncome(
        amountPaisa: Long,
        toAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String?,
        recurringOccurrenceId: Long?,
        receiptPaths: List<String>
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0) { "Amount must be greater than zero" }
        val mergedReceipts = (listOfNotNull(receiptPath) + receiptPaths)
            .mapNotNull { normalizeReceiptPath(it) }
            .distinct()
            .take(MAX_RECEIPTS_PER_TRANSACTION)
        val primaryReceipt = mergedReceipts.firstOrNull()
        dbProvider().withTransaction {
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
            LedgerInvariantChecker.verify(dao)
            txId
        }
    }

    override suspend fun recordTransfer(
        amountPaisa: Long,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        dateEpochMs: Long
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0) { "Amount must be greater than zero" }
        require(fromAccountId != toAccountId) { "Source and destination accounts must differ" }
        val transferGroupId = UUID.randomUUID().toString()
        val cleanNote = note.trim()
        dbProvider().withTransaction {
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
            LedgerInvariantChecker.verify(dao)
            debitId
        }
    }

    override suspend fun deleteTransaction(txId: Long): TransactionEntity? = withContext(Dispatchers.IO) {
        val deleted = deleteTransactionGroup(txId)
        deleted.firstOrNull { it.id == txId } ?: deleted.firstOrNull()
    }

    override suspend fun deleteTransactionGroup(txId: Long): List<TransactionEntity> = withContext(Dispatchers.IO) {
        dbProvider().withTransaction {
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
            LedgerInvariantChecker.verify(dao)
            toDelete
        }
    }

    override suspend fun restoreTransaction(tx: TransactionEntity) = withContext(Dispatchers.IO) {
        restoreTransactions(listOf(tx))
    }

    override suspend fun batchDeleteTransactions(txIds: Collection<Long>): List<TransactionEntity> = withContext(Dispatchers.IO) {
        if (txIds.isEmpty()) return@withContext emptyList()
        val deleted = mutableListOf<TransactionEntity>()
        val seenIds = HashSet<Long>()
        dbProvider().withTransaction {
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
            if (deleted.isNotEmpty()) {
                LedgerInvariantChecker.verify(dao)
            }
        }
        deleted
    }

    override suspend fun restoreTransactions(txs: List<TransactionEntity>) = withContext(Dispatchers.IO) {
        if (txs.isEmpty()) return@withContext
        dbProvider().withTransaction {
            for (tx in txs) {
                val restoredId = dao.insertTransaction(tx)
                val normalized = normalizeReceiptPath(tx.receiptPath)
                if (normalized != null) {
                    upsertReceiptAttachmentForTransaction(restoredId, normalized)
                }
            }
            LedgerInvariantChecker.verify(dao)
        }
    }

    override suspend fun batchAddTagToTransactions(txIds: Collection<Long>, rawTag: String): Int = withContext(Dispatchers.IO) {
        val tag = TransactionTagCodec.normalizeTag(rawTag)
        require(tag.isNotBlank()) { "Enter a valid tag" }
        if (txIds.isEmpty()) return@withContext 0
        var updatedCount = 0
        val now = System.currentTimeMillis()
        val seenIds = HashSet<Long>()
        dbProvider().withTransaction {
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
                    val parsed = TransactionTagCodec.parse(row.note)
                    if (tag in parsed.tags) continue
                    val encoded = TransactionTagCodec.encode(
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

    override suspend fun getTransactionById(txId: Long): TransactionEntity? = withContext(Dispatchers.IO) {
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

    override suspend fun updateTransaction(
        txId: Long,
        type: TransactionType,
        amountPaisa: Long,
        fromAccountId: Long?,
        toAccountId: Long?,
        categoryId: Long?,
        note: String,
        dateEpochMs: Long,
        receiptPath: String?,
        receiptPaths: List<String>?
    ) = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Amount must be greater than zero" }
        val resolvedReceipts = (receiptPaths ?: listOfNotNull(receiptPath))
            .mapNotNull { normalizeReceiptPath(it) }
            .distinct()
            .take(MAX_RECEIPTS_PER_TRANSACTION)
        val normalizedReceipt = resolvedReceipts.firstOrNull()
        val now = System.currentTimeMillis()
        dbProvider().withTransaction {
            val existing = dao.getTransactionById(txId) ?: throw IllegalArgumentException("Transaction not found")
            if (type == TransactionType.TRANSFER) {
                require(fromAccountId != null && toAccountId != null && fromAccountId != toAccountId) {
                    "Source and destination accounts must differ"
                }
                val transferGroupId = existing.transferId ?: UUID.randomUUID().toString()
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
                LedgerInvariantChecker.verify(dao)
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
            LedgerInvariantChecker.verify(dao)
        }
    }

    override fun getReceiptsForTransactionFlow(transactionId: Long): Flow<List<ReceiptAttachmentEntity>> =
        dao.getReceiptsForTransactionFlow(transactionId)

    override suspend fun getReceiptsForTransactionOnce(transactionId: Long): List<ReceiptAttachmentEntity> =
        withContext(Dispatchers.IO) {
            dao.getReceiptsForTransactionOnce(transactionId)
        }

    override suspend fun addReceiptToTransaction(txId: Long, rawPath: String): Boolean = withContext(Dispatchers.IO) {
        val normalized = normalizeReceiptPath(rawPath) ?: return@withContext false
        dbProvider().withTransaction {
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

    override suspend fun removeReceiptFromTransaction(txId: Long, receiptId: Long) = withContext(Dispatchers.IO) {
        dbProvider().withTransaction {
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

    override suspend fun saveReceiptImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val receiptsDir = ReceiptPathMigrator.receiptsDir(appContext)
            val fileName = "receipt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
            val targetFile = File(receiptsDir, fileName)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { input ->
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
            val bitmap = appContext.contentResolver.openInputStream(uri)?.use { input ->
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

    override suspend fun hasImportFingerprint(fingerprint: String): Boolean = withContext(Dispatchers.IO) {
        dao.hasFingerprint(fingerprint)
    }

    override suspend fun getDuplicateImportDetail(fingerprint: String): ImportHistoryRecord? =
        withContext(Dispatchers.IO) {
            dao.getDuplicateImportDetail(fingerprint)
        }

    override suspend fun importBankTransaction(
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        note: String,
        dateEpochMs: Long,
        fingerprint: String,
        categoryId: Long?,
        allowDuplicate: Boolean
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Imported amount must be greater than zero" }
        dbProvider().withTransaction {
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
                ImportFingerprintEntity(
                    fingerprint = storedFingerprint,
                    transactionId = txId
                )
            )
            LedgerInvariantChecker.verify(dao)
            txId
        }
    }

    companion object {
        const val MAX_RECEIPTS_PER_TRANSACTION = 5
    }
}
