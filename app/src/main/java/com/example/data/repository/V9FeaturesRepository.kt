package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.csv.ParsedCsvRow
import com.example.core.finance.PaydayAllocationCalculator
import com.example.core.finance.PaydaySplitPreview
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.CsvMappingProfileEntity
import com.example.data.model.ForecastScenarioEntity
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.ImportFingerprintEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.PaydayRuleEntity
import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.QadaPrayerType
import com.example.data.model.RamadanDailyLogEntity
import com.example.data.model.RamadanPlanEntity
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.ReceiptServiceLogEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

/**
 * Slim facade uniting [LedgerBookRepository], [FxReceiptRepository],
 * [ForecastScenarioRepository], plus payday, Qada, Ramadan, and CSV import workflows.
 */
class V9FeaturesRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) {
    val ledgerBooks = LedgerBookRepository(dao, dbProvider)
    val fxReceipts = FxReceiptRepository(dao, dbProvider)
    val forecastScenariosRepo = ForecastScenarioRepository(dao)
    val smartRulesRepo = SmartRulesRepository(dao)
    val transactionSplitsRepo = TransactionSplitsRepository(dao, dbProvider)

    val activeLedgerBooks: Flow<List<LedgerBookEntity>> = ledgerBooks.activeLedgerBooks
    val allLedgerBooks: Flow<List<LedgerBookEntity>> = ledgerBooks.allLedgerBooks
    val paydayRules: Flow<List<PaydayRuleEntity>> = dao.getAllPaydayRulesFlow()
    val qadaLogs: Flow<List<QadaPrayerLogEntity>> = dao.getAllQadaLogsFlow()
    val ramadanPlans: Flow<List<RamadanPlanEntity>> = dao.getAllRamadanPlansFlow()
    val ramadanDailyLogs: Flow<List<RamadanDailyLogEntity>> = dao.getAllRamadanDailyLogsFlow()
    val csvMappingProfiles: Flow<List<CsvMappingProfileEntity>> = dao.getAllCsvMappingProfilesFlow()
    val allReceipts: Flow<List<ReceiptAttachmentEntity>> = fxReceipts.allReceipts
    val fxRateSnapshots: Flow<List<FxRateSnapshotEntity>> = fxReceipts.fxRateSnapshots
    val allReceiptServiceLogs: Flow<List<ReceiptServiceLogEntity>> = fxReceipts.allReceiptServiceLogs
    val forecastScenarios: Flow<List<ForecastScenarioEntity>> = forecastScenariosRepo.scenarios

    suspend fun createLedgerBook(name: String, iconKey: String, colorHex: String): Long =
        ledgerBooks.createLedgerBook(name, iconKey, colorHex)

    suspend fun renameLedgerBook(book: LedgerBookEntity, newName: String) =
        ledgerBooks.renameLedgerBook(book, newName)

    suspend fun updateLedgerBookDetails(book: LedgerBookEntity, name: String, iconKey: String, colorHex: String) =
        ledgerBooks.updateLedgerBookDetails(book, name, iconKey, colorHex)

    suspend fun setLedgerBookArchived(book: LedgerBookEntity, archived: Boolean): Boolean =
        ledgerBooks.setLedgerBookArchived(book, archived)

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
    ) = fxReceipts.updateReceiptWarranty(
        receipt = receipt,
        itemName = itemName,
        vendorName = vendorName,
        expiryEpochDay = expiryEpochDay,
        reminderEnabled = reminderEnabled,
        alertLeadDays = alertLeadDays,
        claimStatus = claimStatus,
        serviceLogNote = serviceLogNote
    )

    fun getServiceLogsForReceipt(receiptId: Long): Flow<List<ReceiptServiceLogEntity>> =
        fxReceipts.getServiceLogsForReceipt(receiptId)

    suspend fun addReceiptServiceLog(
        receiptId: Long,
        epochDay: Long = LocalDate.now().toEpochDay(),
        status: String,
        note: String,
        costPaisa: Long = 0L
    ): Long = fxReceipts.addReceiptServiceLog(receiptId, epochDay, status, note, costPaisa)

    suspend fun deleteReceiptServiceLog(log: ReceiptServiceLogEntity) =
        fxReceipts.deleteReceiptServiceLog(log)

    suspend fun saveForecastScenario(
        name: String,
        ledgerId: Long,
        delayKametiDays: Int,
        bonusIncomePaisa: Long,
        bonusDayOffset: Int,
        oneTimeExpensePaisa: Long,
        oneTimeExpenseDayOffset: Int
    ): Long = forecastScenariosRepo.saveScenario(
        name = name,
        ledgerId = ledgerId,
        delayKametiDays = delayKametiDays,
        bonusIncomePaisa = bonusIncomePaisa,
        bonusDayOffset = bonusDayOffset,
        oneTimeExpensePaisa = oneTimeExpensePaisa,
        oneTimeExpenseDayOffset = oneTimeExpenseDayOffset
    )

    suspend fun deleteForecastScenario(scenario: ForecastScenarioEntity) =
        forecastScenariosRepo.deleteScenario(scenario)

    suspend fun getExistingFingerprints(): Set<String> = withContext(Dispatchers.IO) {
        dao.getAllImportFingerprintsOnce().mapTo(HashSet()) { it.fingerprint }
    }

    suspend fun commitCsvImport(
        rows: List<ParsedCsvRow>,
        accountId: Long,
        defaultExpenseCategoryId: Long?,
        defaultIncomeCategoryId: Long?,
        ledgerId: Long
    ): Int = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) return@withContext 0
        val db = dbProvider()
        var inserted = 0
        db.withTransaction {
            val acc = dao.getAccountById(accountId)
                ?: throw IllegalStateException("Selected wallet does not exist")
            val now = System.currentTimeMillis()
            val rules = dao.getAllAutoCategoryRulesOnce()
            rows.forEach { row ->
                if (row.isDuplicate || row.amountPaisa <= 0L) return@forEach
                if (dao.hasFingerprint(row.fingerprint)) return@forEach
                val matchedCatId = com.example.core.finance.AutoCategoryMatcher
                    .match(row.description, row.type, rules)
                    ?.categoryId
                val tx = when (row.type) {
                    TransactionType.INCOME -> TransactionEntity(
                        type = TransactionType.INCOME,
                        amountPaisa = row.amountPaisa,
                        toAccountId = acc.id,
                        categoryId = matchedCatId ?: defaultIncomeCategoryId,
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
                        categoryId = matchedCatId ?: defaultExpenseCategoryId,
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
    ): Long = fxReceipts.logFxRateSnapshot(currencyCode, fxRateMicros, epochDay, note)

    suspend fun updateFxRateSnapshot(
        snapshot: FxRateSnapshotEntity,
        fxRateMicros: Long,
        epochDay: Long,
        note: String
    ) = fxReceipts.updateFxRateSnapshot(snapshot, fxRateMicros, epochDay, note)

    suspend fun deleteFxRateSnapshot(snapshot: FxRateSnapshotEntity) =
        fxReceipts.deleteFxRateSnapshot(snapshot)

    suspend fun importFxRateSnapshots(csvText: String): Int =
        fxReceipts.importFxRateSnapshots(csvText)

    suspend fun batchUpdateTransactionCategory(ids: Set<Long>, categoryId: Long): Int =
        ledgerBooks.batchUpdateTransactionCategoryWithUndo(ids, categoryId).size

    suspend fun batchUpdateTransactionCategoryWithUndo(ids: Set<Long>, categoryId: Long): Map<Long, Long?> =
        ledgerBooks.batchUpdateTransactionCategoryWithUndo(ids, categoryId)

    suspend fun restoreTransactionCategories(previousByTxId: Map<Long, Long?>): Int =
        ledgerBooks.restoreTransactionCategories(previousByTxId)

    suspend fun moveTransactionsToLedger(ids: Set<Long>, targetLedgerId: Long): Int =
        ledgerBooks.moveTransactionsToLedgerWithUndo(ids, targetLedgerId).size

    suspend fun moveTransactionsToLedgerWithUndo(ids: Set<Long>, targetLedgerId: Long): Map<Long, Long> =
        ledgerBooks.moveTransactionsToLedgerWithUndo(ids, targetLedgerId)

    suspend fun restoreTransactionLedgers(previousByTxId: Map<Long, Long>): Int =
        ledgerBooks.restoreTransactionLedgers(previousByTxId)

    suspend fun moveAccountsToLedger(accountIds: Set<Long>, targetLedgerId: Long): Int =
        ledgerBooks.moveAccountsToLedger(accountIds, targetLedgerId)
}
