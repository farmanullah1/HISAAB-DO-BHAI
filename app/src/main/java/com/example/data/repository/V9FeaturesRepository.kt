package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.csv.ParsedCsvRow
import com.example.core.finance.PaydayAllocationCalculator
import com.example.core.finance.PaydaySplitPreview
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.CsvMappingProfileEntity
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.ImportFingerprintEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.PaydayRuleEntity
import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.QadaPrayerType
import com.example.data.model.RamadanDailyLogEntity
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
import java.time.YearMonth

class V9FeaturesRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) {
    val activeLedgerBooks: Flow<List<LedgerBookEntity>> = dao.getActiveLedgerBooksFlow()
    val allLedgerBooks: Flow<List<LedgerBookEntity>> = dao.getAllLedgerBooksFlow()
    val paydayRules: Flow<List<PaydayRuleEntity>> = dao.getAllPaydayRulesFlow()
    val qadaLogs: Flow<List<QadaPrayerLogEntity>> = dao.getAllQadaLogsFlow()
    val ramadanPlans: Flow<List<RamadanPlanEntity>> = dao.getAllRamadanPlansFlow()
    val ramadanDailyLogs: Flow<List<RamadanDailyLogEntity>> = dao.getAllRamadanDailyLogsFlow()
    val csvMappingProfiles: Flow<List<CsvMappingProfileEntity>> = dao.getAllCsvMappingProfilesFlow()
    val allReceipts: Flow<List<ReceiptAttachmentEntity>> = dao.getAllReceiptsFlow()
    val fxRateSnapshots: Flow<List<FxRateSnapshotEntity>> = dao.getAllFxRateSnapshotsFlow()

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
            dao.updatePaydayRule(rule.copy(lastExecutedMonthKey = YearMonth.now().toString()))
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

    suspend fun upsertRamadanDailyLog(entry: RamadanDailyLogEntity): Long = withContext(Dispatchers.IO) {
        val safeDay = entry.dayOfMonth.coerceIn(1, 30)
        dao.upsertRamadanDailyLog(
            entry.copy(
                dayOfMonth = safeDay,
                note = entry.note.trim().take(160),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleKhatamJuz(hijriYear: Int, juzNumber: Int): Int = withContext(Dispatchers.IO) {
        require(juzNumber in 1..30) { "Juz number must be between 1 and 30" }
        val bit = 1 shl (juzNumber - 1)
        val existing = dao.getRamadanPlanForYear(hijriYear) ?: RamadanPlanEntity(hijriYear = hijriYear)
        val nextMask = existing.khatamJuzMask xor bit
        dao.upsertRamadanPlan(existing.copy(khatamJuzMask = nextMask, updatedAtEpochMs = System.currentTimeMillis()))
        nextMask
    }

    suspend fun saveCsvMappingProfile(profile: CsvMappingProfileEntity): Long = withContext(Dispatchers.IO) {
        val clean = profile.name.trim().take(40)
        require(clean.isNotEmpty()) { "Profile name cannot be empty" }
        dao.upsertCsvMappingProfile(profile.copy(name = clean, updatedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun deleteCsvMappingProfile(profile: CsvMappingProfileEntity) = withContext(Dispatchers.IO) {
        dao.deleteCsvMappingProfile(profile)
    }

    suspend fun updateReceiptWarranty(
        receipt: ReceiptAttachmentEntity,
        itemName: String?,
        vendorName: String?,
        expiryEpochDay: Long?,
        reminderEnabled: Boolean,
        alertLeadDays: Int = receipt.warrantyAlertLeadDays,
        claimStatus: String = receipt.warrantyClaimStatus,
        serviceLogNote: String = receipt.serviceLogNote
    ) = withContext(Dispatchers.IO) {
        val safeLead = if (alertLeadDays in setOf(7, 14, 30)) alertLeadDays else 14
        val validStatuses = setOf("ACTIVE", "CLAIMED", "REPLACED", "EXPIRED")
        val safeStatus = claimStatus.trim().uppercase().takeIf { it in validStatuses } ?: "ACTIVE"
        val safeLog = serviceLogNote.trim().take(500)
        val db = dbProvider()
        db.withTransaction {
            var reminderId = receipt.linkedReminderId
            if (reminderEnabled && expiryEpochDay != null) {
                val reminderDay = (expiryEpochDay - safeLead).coerceAtLeast(LocalDate.now().toEpochDay())
                val title = "Warranty (${safeLead}d alert): ${itemName?.trim().takeUnless { it.isNullOrBlank() } ?: "Receipt #${receipt.transactionId}"}"
                if (reminderId != null) {
                    val existing = dao.getReminderById(reminderId)
                    if (existing != null) {
                        dao.updateReminder(existing.copy(title = title, dateEpochDay = reminderDay, done = false))
                    } else {
                        reminderId = dao.insertReminder(UserReminderEntity(title = title, dateEpochDay = reminderDay))
                    }
                } else {
                    reminderId = dao.insertReminder(UserReminderEntity(title = title, dateEpochDay = reminderDay))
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
                    linkedReminderId = reminderId,
                    warrantyAlertLeadDays = safeLead,
                    warrantyClaimStatus = safeStatus,
                    serviceLogNote = safeLog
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

    suspend fun logFxRateSnapshot(
        currencyCode: String,
        fxRateMicros: Long,
        epochDay: Long = LocalDate.now().toEpochDay(),
        note: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val code = currencyCode.trim().uppercase().take(8)
        require(code.isNotEmpty() && code != "PKR") { "Select a foreign currency code" }
        require(fxRateMicros > 0L) { "FX rate must be greater than zero" }
        dao.insertFxRateSnapshot(
            FxRateSnapshotEntity(
                currencyCode = code,
                rateMicros = fxRateMicros,
                epochDay = epochDay,
                note = note.trim().take(120)
            )
        )
    }

    suspend fun updateFxRateSnapshot(
        snapshot: FxRateSnapshotEntity,
        fxRateMicros: Long,
        epochDay: Long,
        note: String
    ) = withContext(Dispatchers.IO) {
        require(fxRateMicros > 0L) { "FX rate must be greater than zero" }
        dao.updateFxRateSnapshot(
            snapshot.copy(
                rateMicros = fxRateMicros,
                epochDay = epochDay,
                note = note.trim().take(120)
            )
        )
    }

    suspend fun deleteFxRateSnapshot(snapshot: FxRateSnapshotEntity) = withContext(Dispatchers.IO) {
        dao.deleteFxRateSnapshot(snapshot)
    }

    suspend fun importFxRateSnapshots(csvText: String): Int = withContext(Dispatchers.IO) {
        val parsed = com.example.core.finance.FxRateHistoryCalculator.parseCsv(csvText)
        if (parsed.isEmpty()) return@withContext 0
        val db = dbProvider()
        var inserted = 0
        db.withTransaction {
            val existingKeys = dao.getAllFxRateSnapshotsOnce()
                .mapTo(HashSet()) { Triple(it.currencyCode.uppercase(), it.epochDay, it.rateMicros) }
            parsed.forEach { snap ->
                val key = Triple(snap.currencyCode.uppercase(), snap.epochDay, snap.rateMicros)
                if (existingKeys.add(key)) {
                    dao.insertFxRateSnapshot(snap)
                    inserted++
                }
            }
        }
        inserted
    }

    suspend fun batchUpdateTransactionCategory(ids: Set<Long>, categoryId: Long): Int =
        batchUpdateTransactionCategoryWithUndo(ids, categoryId).size

    suspend fun batchUpdateTransactionCategoryWithUndo(ids: Set<Long>, categoryId: Long): Map<Long, Long?> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyMap()
        val db = dbProvider()
        val previousCategories = linkedMapOf<Long, Long?>()
        db.withTransaction {
            val category = dao.getCategoryById(categoryId)
                ?: throw IllegalStateException("Selected category no longer exists")
            val targetType = when (category.type) {
                com.example.data.model.CategoryType.INCOME -> TransactionType.INCOME
                com.example.data.model.CategoryType.EXPENSE -> TransactionType.EXPENSE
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

    suspend fun moveTransactionsToLedger(ids: Set<Long>, targetLedgerId: Long): Int =
        moveTransactionsToLedgerWithUndo(ids, targetLedgerId).size

    /**
     * Moves selected transactions (and any paired transfer legs sharing [TransactionEntity.transferId])
     * to [targetLedgerId], returning a map of `txId -> previousLedgerId` for every moved row so
     * the caller can offer an exact Undo action.
     */
    suspend fun moveTransactionsToLedgerWithUndo(ids: Set<Long>, targetLedgerId: Long): Map<Long, Long> = withContext(Dispatchers.IO) {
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
