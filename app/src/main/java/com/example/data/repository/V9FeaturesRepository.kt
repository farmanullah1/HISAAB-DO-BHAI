package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.csv.ParsedCsvRow
import com.example.core.finance.PaydayAllocationCalculator
import com.example.core.finance.PaydaySplitPreview
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.ImportFingerprintEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.PaydayRuleEntity
import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.QadaPrayerType
import com.example.data.model.RamadanPlanEntity
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UserReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

class V9FeaturesRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) {
    val activeLedgerBooks: Flow<List<LedgerBookEntity>> = dao.getActiveLedgerBooksFlow()
    val allLedgerBooks: Flow<List<LedgerBookEntity>> = dao.getAllLedgerBooksFlow()
    val paydayRules: Flow<List<PaydayRuleEntity>> = dao.getAllPaydayRulesFlow()
    val qadaLogs: Flow<List<QadaPrayerLogEntity>> = dao.getAllQadaLogsFlow()
    val ramadanPlans: Flow<List<RamadanPlanEntity>> = dao.getAllRamadanPlansFlow()
    val allReceipts: Flow<List<ReceiptAttachmentEntity>> = dao.getAllReceiptsFlow()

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

    suspend fun setLedgerBookArchived(book: LedgerBookEntity, archived: Boolean) = withContext(Dispatchers.IO) {
        if (book.isDefault) return@withContext
        dao.updateLedgerBook(book.copy(archived = archived))
    }

    suspend fun savePaydayRule(rule: PaydayRuleEntity): Long = withContext(Dispatchers.IO) {
        dao.insertPaydayRule(rule)
    }

    suspend fun deletePaydayRule(rule: PaydayRuleEntity) = withContext(Dispatchers.IO) {
        dao.deletePaydayRule(rule)
    }

    suspend fun executePaydaySplit(
        rule: PaydayRuleEntity,
        actualIncomePaisa: Long,
        categoryId: Long,
        note: String = ""
    ): PaydaySplitPreview = withContext(Dispatchers.IO) {
        val items = PaydayAllocationCalculator.decode(rule.allocationsJson)
        val preview = PaydayAllocationCalculator.compute(actualIncomePaisa, items)
        require(actualIncomePaisa > 0L) { "Income must be greater than zero" }
        require(!preview.exceedsIncome) { "Allocations exceed income" }
        val now = System.currentTimeMillis()
        val db = dbProvider()
        db.withTransaction {
            val acc = dao.getAccountById(rule.targetAccountId)
                ?: throw IllegalStateException("Target wallet no longer exists")
            val txId = dao.insertTransaction(
                TransactionEntity(
                    type = TransactionType.INCOME,
                    amountPaisa = actualIncomePaisa,
                    toAccountId = acc.id,
                    categoryId = categoryId,
                    note = note.trim().ifBlank { "${rule.title} (Payday)" },
                    dateEpochMs = now,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                    ledgerId = rule.ledgerId,
                    fxRateMicrosSnapshot = acc.fxRateMicros
                )
            )
            preview.splits.forEach { split ->
                if (split.createReserve && split.amountPaisa > 0L) {
                    dao.insertReservedAmount(
                        ReservedAmountEntity(
                            title = split.label,
                            amountPaisa = split.amountPaisa,
                            targetDateEpochMs = null,
                            accountId = acc.id,
                            note = "Payday split #$txId",
                            isActive = true,
                            ledgerId = rule.ledgerId
                        )
                    )
                }
            }
            dao.insertAuditLog(
                AuditLogEntity(
                    entityType = "PAYDAY_SPLIT",
                    entityId = txId,
                    action = "EXECUTE",
                    amountPaisa = actualIncomePaisa,
                    createdAtEpochMs = now
                )
            )
        }
        preview
    }

    suspend fun logQadaDelta(prayer: QadaPrayerType, delta: Int, note: String = "") = withContext(Dispatchers.IO) {
        if (delta == 0) return@withContext
        dao.insertQadaLog(
            QadaPrayerLogEntity(
                prayer = prayer.name,
                delta = delta,
                epochDay = LocalDate.now().toEpochDay(),
                note = note.trim().take(120)
            )
        )
    }

    suspend fun upsertRamadanPlan(plan: RamadanPlanEntity): Long = withContext(Dispatchers.IO) {
        dao.upsertRamadanPlan(plan.copy(updatedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun updateReceiptWarranty(
        receipt: ReceiptAttachmentEntity,
        itemName: String?,
        vendorName: String?,
        expiryEpochDay: Long?,
        reminderEnabled: Boolean
    ) = withContext(Dispatchers.IO) {
        val db = dbProvider()
        db.withTransaction {
            var reminderId = receipt.linkedReminderId
            if (reminderEnabled && expiryEpochDay != null) {
                val title = "Warranty expires: ${itemName?.trim().takeUnless { it.isNullOrBlank() } ?: "Receipt #${receipt.transactionId}"}"
                if (reminderId != null) {
                    val existing = dao.getReminderById(reminderId)
                    if (existing != null) {
                        dao.updateReminder(existing.copy(title = title, dateEpochDay = expiryEpochDay, done = false))
                    } else {
                        reminderId = dao.insertReminder(UserReminderEntity(title = title, dateEpochDay = expiryEpochDay))
                    }
                } else {
                    reminderId = dao.insertReminder(UserReminderEntity(title = title, dateEpochDay = expiryEpochDay))
                }
            } else if (reminderId != null) {
                dao.deleteReminderById(reminderId)
                reminderId = null
            }
            dao.updateReceiptAttachment(
                receipt.copy(
                    warrantyItemName = itemName?.trim()?.takeIf { it.isNotEmpty() },
                    vendorName = vendorName?.trim()?.takeIf { it.isNotEmpty() },
                    warrantyExpiryEpochDay = expiryEpochDay,
                    warrantyReminderEnabled = reminderEnabled && expiryEpochDay != null,
                    linkedReminderId = reminderId
                )
            )
        }
    }

    suspend fun getExistingFingerprints(): Set<String> = withContext(Dispatchers.IO) {
        dao.getAllImportFingerprintsOnce().mapTo(HashSet()) { it.fingerprint }
    }

    suspend fun commitCsvImport(
        rows: List<ParsedCsvRow>,
        accountId: Long,
        defaultExpenseCategoryId: Long,
        defaultIncomeCategoryId: Long,
        ledgerId: Long
    ): Int = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) return@withContext 0
        val db = dbProvider()
        var inserted = 0
        db.withTransaction {
            val acc = dao.getAccountById(accountId)
                ?: throw IllegalStateException("Selected wallet does not exist")
            val now = System.currentTimeMillis()
            rows.forEach { row ->
                if (row.isDuplicate || row.amountPaisa <= 0L) return@forEach
                if (dao.hasFingerprint(row.fingerprint)) return@forEach
                val tx = when (row.type) {
                    TransactionType.INCOME -> TransactionEntity(
                        type = TransactionType.INCOME,
                        amountPaisa = row.amountPaisa,
                        toAccountId = acc.id,
                        categoryId = defaultIncomeCategoryId,
                        note = row.description.take(180),
                        sourceType = "CSV_IMPORT",
                        dateEpochMs = row.dateEpochMs,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                        ledgerId = ledgerId,
                        fxRateMicrosSnapshot = acc.fxRateMicros
                    )
                    else -> TransactionEntity(
                        type = TransactionType.EXPENSE,
                        amountPaisa = row.amountPaisa,
                        fromAccountId = acc.id,
                        categoryId = defaultExpenseCategoryId,
                        note = row.description.take(180),
                        sourceType = "CSV_IMPORT",
                        dateEpochMs = row.dateEpochMs,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                        ledgerId = ledgerId,
                        fxRateMicrosSnapshot = acc.fxRateMicros
                    )
                }
                val txId = dao.insertTransaction(tx)
                dao.insertFingerprint(
                    ImportFingerprintEntity(
                        fingerprint = row.fingerprint,
                        transactionId = txId,
                        createdAtEpochMs = now
                    )
                )
                inserted++
            }
            if (inserted > 0) {
                dao.insertAuditLog(
                    AuditLogEntity(
                        entityType = "CSV_IMPORT",
                        entityId = accountId,
                        action = "IMPORT",
                        amountPaisa = inserted.toLong(),
                        createdAtEpochMs = now
                    )
                )
            }
        }
        inserted
    }
}
