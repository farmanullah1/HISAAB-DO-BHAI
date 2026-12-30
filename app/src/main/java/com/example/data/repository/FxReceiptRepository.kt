package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.finance.FxRateHistoryCalculator
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.ReceiptServiceLogEntity
import com.example.data.model.UserReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Focused repository helper handling FX rate snapshots, receipt warranty metadata,
 * and per-receipt dated service/repair log timelines (Room v13).
 */
class FxReceiptRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) {
    val allReceipts: Flow<List<ReceiptAttachmentEntity>> = dao.getAllReceiptsFlow()
    val fxRateSnapshots: Flow<List<FxRateSnapshotEntity>> = dao.getAllFxRateSnapshotsFlow()
    val allReceiptServiceLogs: Flow<List<ReceiptServiceLogEntity>> = dao.getAllReceiptServiceLogsFlow()

    fun getServiceLogsForReceipt(receiptId: Long): Flow<List<ReceiptServiceLogEntity>> =
        dao.getServiceLogsForReceiptFlow(receiptId)

    suspend fun addReceiptServiceLog(
        receiptId: Long,
        epochDay: Long = LocalDate.now().toEpochDay(),
        status: String,
        note: String,
        costPaisa: Long = 0L
    ): Long = withContext(Dispatchers.IO) {
        val validStatuses = setOf("SERVICED", "CLAIMED", "REPAIRED", "REPLACED", "INSPECTED")
        val safeStatus = status.trim().uppercase().takeIf { it in validStatuses } ?: "SERVICED"
        val cleanNote = note.trim().take(300)
        require(cleanNote.isNotEmpty()) { "Service log note cannot be empty" }
        dao.insertReceiptServiceLog(
            ReceiptServiceLogEntity(
                receiptId = receiptId,
                epochDay = epochDay,
                status = safeStatus,
                note = cleanNote,
                costPaisa = costPaisa.coerceAtLeast(0L)
            )
        )
    }

    suspend fun deleteReceiptServiceLog(log: ReceiptServiceLogEntity) = withContext(Dispatchers.IO) {
        dao.deleteReceiptServiceLog(log)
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
        val parsed = FxRateHistoryCalculator.parseCsv(csvText)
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
}
