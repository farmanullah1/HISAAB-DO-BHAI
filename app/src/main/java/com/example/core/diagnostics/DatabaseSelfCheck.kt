package com.example.core.diagnostics

import android.content.Context
import androidx.room.withTransaction
import com.example.data.database.HisaabDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

data class IntegrityFinding(
    val id: String,
    val title: String,
    val description: String,
    val count: Int,
    val canRepair: Boolean = false,
    val repairPreview: String? = null
)

object DatabaseSelfCheck {

    suspend fun runCheck(
        context: Context,
        database: HisaabDatabase? = null
    ): List<IntegrityFinding> = withContext(Dispatchers.IO) {
        val findings = mutableListOf<IntegrityFinding>()
        val db = database ?: HisaabDatabase.getInstance(context)
        val dao = db.dao()
        val prayerDao = db.prayerDao()

        val allTxs = dao.getAllTransactionsFlow().first()
        val allDebts = dao.getAllDebtsFlow().first()
        val allReceipts = dao.getAllReceiptsOnce()
        val allRules = prayerDao.rulesOnce()
        val allOccurrences = dao.getAllRecurringOccurrencesOnce()

        // 1. Negative or zero amounts where not allowed
        val negativeTxs = allTxs.filter { it.amountPaisa <= 0 }
        if (negativeTxs.isNotEmpty()) {
            findings.add(
                IntegrityFinding(
                    id = "negative_amounts",
                    title = "Non-positive transaction amounts",
                    description = "Found ${negativeTxs.size} transactions with amount <= 0.",
                    count = negativeTxs.size,
                    canRepair = false
                )
            )
        }

        // 2. Orphaned Transfers
        val transfers = allTxs.filter {
            it.type == TransactionType.TRANSFER &&
                it.transferId != null &&
                it.voidedAtEpochMs == null &&
                !it.note.contains("[Single transfer counterpart]")
        }
        val transferCounts = transfers.groupBy { it.transferId }.mapValues { it.value.size }
        val orphanedTransferIds = transferCounts.filter { it.value != 2 }.keys
        if (orphanedTransferIds.isNotEmpty()) {
            findings.add(
                IntegrityFinding(
                    id = "orphaned_transfers",
                    title = "Incomplete transfer pairs",
                    description = "Found ${orphanedTransferIds.size} transfers missing their paired debit/credit counterpart.",
                    count = orphanedTransferIds.size,
                    canRepair = true,
                    repairPreview = "Flag orphaned transfers in note and create audit log entry."
                )
            )
        }

        // 3. Orphaned Settlements
        val debtIds = allDebts.map { it.id }.toSet()
        val orphanedSettlements = allTxs.filter { it.debtId != null && !debtIds.contains(it.debtId) }
        if (orphanedSettlements.isNotEmpty()) {
            findings.add(
                IntegrityFinding(
                    id = "orphaned_settlements",
                    title = "Settlement linked to deleted Karz",
                    description = "Found ${orphanedSettlements.size} transactions referencing a non-existent Karz record.",
                    count = orphanedSettlements.size,
                    canRepair = true,
                    repairPreview = "Unlink deleted Karz reference and retain transaction amount."
                )
            )
        }

        // 4. Missing receipt files
        val receiptsDir = File(context.filesDir, "receipts")
        val missingReceipts = allReceipts.filter {
            !it.localRelativePath.startsWith("missing:") &&
                !File(receiptsDir, it.localRelativePath).exists()
        }
        if (missingReceipts.isNotEmpty()) {
            findings.add(
                IntegrityFinding(
                    id = "missing_receipts",
                    title = "Receipt files not found on device",
                    description = "Found ${missingReceipts.size} attachment records whose image file is missing.",
                    count = missingReceipts.size,
                    canRepair = true,
                    repairPreview = "Mark attachment as 'missing:filename' so UI gracefully shows missing status."
                )
            )
        }

        // 5. Duplicate confirmed recurring occurrences
        val duplicateConfirmedCount = allOccurrences
            .filter { it.status == com.example.data.model.OccurrenceStatus.CONFIRMED }
            .groupBy { it.ruleId to it.occurrenceDateEpochMs }
            .values
            .sumOf { (it.size - 1).coerceAtLeast(0) }
        if (duplicateConfirmedCount > 0) {
            findings.add(
                IntegrityFinding(
                    id = "duplicate_confirmed_occurrences",
                    title = "Duplicate confirmed recurring schedules",
                    description = "Found $duplicateConfirmedCount duplicate confirmed schedule slots.",
                    count = duplicateConfirmedCount,
                    canRepair = true,
                    repairPreview = "Remove duplicate schedule entries while retaining posted transactions."
                )
            )
        }

        // 6. Out-of-range mosque jamaat rules
        val invalidRules = allRules.filter {
            (it.fixedMinute != null && it.fixedMinute !in 0..1439) ||
                (it.offsetMinutes != null && it.offsetMinutes !in 0..180)
        }
        if (invalidRules.isNotEmpty()) {
            findings.add(
                IntegrityFinding(
                    id = "invalid_jamaat_rules",
                    title = "Out-of-range mosque jamaat timings",
                    description = "Found ${invalidRules.size} rules with minutes outside 0..1439 or offset outside 0..180.",
                    count = invalidRules.size,
                    canRepair = true,
                    repairPreview = "Clamp invalid minute offsets to valid boundaries."
                )
            )
        }

        findings
    }

    suspend fun repairFinding(
        context: Context,
        findingId: String,
        database: HisaabDatabase? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val db = database ?: HisaabDatabase.getInstance(context)
        val dao = db.dao()
        val prayerDao = db.prayerDao()

        runCatching {
            db.withTransaction {
                when (findingId) {
                    "orphaned_transfers" -> {
                        val allTxs = dao.getAllTransactionsFlow().first()
                        val transfers = allTxs.filter { it.type == TransactionType.TRANSFER && it.transferId != null && it.voidedAtEpochMs == null }
                        val orphanedIds = transfers.groupBy { it.transferId }.filter { it.value.size != 2 }.keys
                        for (tx in transfers.filter { orphanedIds.contains(it.transferId) }) {
                            val nextNote = if (tx.note.contains("[Single transfer counterpart]")) {
                                tx.note
                            } else {
                                "${tx.note} [Single transfer counterpart]".trim()
                            }
                            dao.updateTransaction(tx.copy(note = nextNote))
                        }
                        dao.insertAuditLog(
                            AuditLogEntity(
                                entityType = "TRANSACTION",
                                entityId = 0L,
                                action = "REPAIR_ORPHANED_TRANSFERS",
                                amountPaisa = null
                            )
                        )
                        "Repaired ${orphanedIds.size} orphaned transfers with audit logs."
                    }
                    "orphaned_settlements" -> {
                        val allTxs = dao.getAllTransactionsFlow().first()
                        val debtIds = dao.getAllDebtsFlow().first().map { it.id }.toSet()
                        val orphaned = allTxs.filter { it.debtId != null && !debtIds.contains(it.debtId) }
                        for (tx in orphaned) {
                            val nextNote = if (tx.note.contains("[Unlinked Karz]")) {
                                tx.note
                            } else {
                                "${tx.note} [Unlinked Karz]".trim()
                            }
                            dao.updateTransaction(tx.copy(debtId = null, note = nextNote))
                        }
                        dao.insertAuditLog(
                            AuditLogEntity(
                                entityType = "TRANSACTION",
                                entityId = 0L,
                                action = "REPAIR_ORPHANED_SETTLEMENTS",
                                amountPaisa = null
                            )
                        )
                        "Unlinked ${orphaned.size} orphaned settlement references."
                    }
                    "missing_receipts" -> {
                        val allReceipts = dao.getAllReceiptsOnce()
                        val receiptsDir = File(context.filesDir, "receipts")
                        var fixed = 0
                        for (r in allReceipts) {
                            val name = r.localRelativePath.removePrefix("missing:")
                            if (!File(receiptsDir, name).exists() && !r.localRelativePath.startsWith("missing:")) {
                                dao.updateReceiptAttachment(r.copy(localRelativePath = "missing:$name"))
                                fixed++
                            }
                        }
                        "Marked $fixed missing receipts cleanly."
                    }
                    "duplicate_confirmed_occurrences" -> {
                        val confirmedGroups = dao.getAllRecurringOccurrencesOnce()
                            .filter { it.status == com.example.data.model.OccurrenceStatus.CONFIRMED }
                            .groupBy { it.ruleId to it.occurrenceDateEpochMs }
                        var removed = 0
                        for (group in confirmedGroups.values) {
                            if (group.size > 1) {
                                val sorted = group.sortedBy { it.id }
                                sorted.drop(1).forEach { duplicate ->
                                    dao.deleteOccurrenceById(duplicate.id)
                                    removed++
                                }
                            }
                        }
                        dao.insertAuditLog(
                            AuditLogEntity(
                                entityType = "RECURRING_OCCURRENCE",
                                entityId = 0L,
                                action = "REPAIR_DUPLICATE_OCCURRENCES",
                                amountPaisa = null
                            )
                        )
                        "Removed $removed duplicate confirmed schedule entries."
                    }
                    "invalid_jamaat_rules" -> {
                        val allRules = prayerDao.rulesOnce()
                        var fixed = 0
                        for (r in allRules) {
                            val clampedFix = r.fixedMinute?.coerceIn(0, 1439)
                            val clampedOff = r.offsetMinutes?.coerceIn(0, 180)
                            if (clampedFix != r.fixedMinute || clampedOff != r.offsetMinutes) {
                                prayerDao.upsertRule(r.copy(fixedMinute = clampedFix, offsetMinutes = clampedOff))
                                fixed++
                            }
                        }
                        "Clamped $fixed jamaat rules to valid time boundaries."
                    }
                    else -> "No repair action needed."
                }
            }
        }
    }
}
