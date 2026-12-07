package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.money.InstallmentSplitter
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.CharityStatus
import com.example.data.model.ContributionStatus
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KametiStatus
import com.example.data.model.PayoutStatus
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.ZakatCalculationEntity
import com.example.core.finance.KametiCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

internal class KametiZakatRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) {

    private fun safeEpochDayToMillis(dateEpochDay: Long): Long = runCatching {
        LocalDate.ofEpochDay(dateEpochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.getOrElse { System.currentTimeMillis() }

    fun getAllKametisFlow(): Flow<List<KametiEntity>> = dao.getAllKametisFlow()

    suspend fun getKametiById(id: Long): KametiEntity? = dao.getKametiById(id)

    fun getContributionsForKametiFlow(kametiId: Long): Flow<List<KametiContributionEntity>> =
        dao.getContributionsForKametiFlow(kametiId)

    fun getPayoutForKametiFlow(kametiId: Long): Flow<KametiPayoutEntity?> =
        dao.getPayoutForKametiFlow(kametiId)

    suspend fun createKameti(
        name: String,
        memberCount: Int,
        contributionPaisa: Long,
        cadence: KametiCadence,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        note: String,
        customIntervalDays: Int? = null,
        memberNames: List<String> = emptyList()
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Committee name is required" }
        require(memberCount >= 2) { "Member count must be at least 2" }
        require(totalInstallments in 2..120) { "Total installments must be between 2 and 120" }
        require(contributionPaisa > 0L) { "Contribution amount must be greater than zero" }
        require(myPayoutInstallment in 1..totalInstallments) { "Payout installment must be between 1 and $totalInstallments" }
        if (customIntervalDays != null) {
            require(customIntervalDays in 1..365) { "Custom interval days must be between 1 and 365" }
        }

        val encodedNote = KametiCalculator.encodeKametiNote(
            userNote = note,
            memberNames = memberNames,
            customIntervalDays = customIntervalDays
        )

        dbProvider().withTransaction {
            val kameti = KametiEntity(
                name = name.trim(),
                memberCount = memberCount,
                contributionPaisa = contributionPaisa,
                cadence = cadence,
                startDateEpochDay = startDateEpochDay,
                totalInstallments = totalInstallments,
                myPayoutInstallment = myPayoutInstallment,
                expectedPayoutPaisa = expectedPayoutPaisa ?: (contributionPaisa * memberCount),
                status = KametiStatus.ACTIVE,
                note = encodedNote
            )
            val kametiId = dao.insertKameti(kameti)

            val dueDates = KametiCalculator.generateScheduleDates(
                startDateEpochDay = startDateEpochDay,
                totalInstallments = totalInstallments,
                cadence = cadence,
                customIntervalDays = customIntervalDays
            )

            val contributions = dueDates.mapIndexed { index, date ->
                KametiContributionEntity(
                    kametiId = kametiId,
                    installmentIndex = index + 1,
                    dueDateEpochDay = date.toEpochDay(),
                    expectedPaisa = contributionPaisa,
                    paidPaisa = 0L,
                    status = ContributionStatus.PENDING
                )
            }
            dao.insertContributions(contributions)

            val payoutDueDate = dueDates.getOrNull(myPayoutInstallment - 1)?.toEpochDay() ?: startDateEpochDay
            dao.insertPayout(
                KametiPayoutEntity(
                    kametiId = kametiId,
                    expectedDateEpochDay = payoutDueDate,
                    expectedPaisa = expectedPayoutPaisa ?: (contributionPaisa * memberCount),
                    status = PayoutStatus.EXPECTED
                )
            )

            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = System.currentTimeMillis(),
                    entityType = "KAMETI",
                    entityId = kametiId,
                    action = "CREATED",
                    amountPaisa = contributionPaisa
                )
            )
            kametiId
        }
    }

    suspend fun recordKametiContribution(
        contributionId: Long,
        accountId: Long,
        amountPaisa: Long,
        dateEpochDay: Long,
        note: String,
        receiptPath: String? = null
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Payment amount must be greater than zero" }
        dbProvider().withTransaction {
            val contribution = dao.getContributionById(contributionId) ?: throw IllegalArgumentException("Contribution not found")
            require(contribution.status != ContributionStatus.PAID) { "Kameti installment is already paid" }
            val kameti = dao.getKametiById(contribution.kametiId) ?: throw IllegalArgumentException("Kameti not found")

            val remaining = contribution.expectedPaisa - contribution.paidPaisa
            require(amountPaisa <= remaining) { "Amount exceeds remaining installment balance" }

            val now = System.currentTimeMillis()
            val cleanNote = KametiCalculator.displayNote(note)
            val tx = TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = amountPaisa,
                fromAccountId = accountId,
                toAccountId = null,
                categoryId = null,
                sourceType = "KAMETI_CONTRIBUTION",
                sourceId = contributionId,
                note = "Kameti contribution: ${kameti.name} (Installment ${contribution.installmentIndex})" + if (cleanNote.isNotBlank()) " · $cleanNote" else "",
                dateEpochMs = safeEpochDayToMillis(dateEpochDay),
                receiptPath = receiptPath
            )
            val txId = dao.insertTransaction(tx)

            val newPaid = contribution.paidPaisa + amountPaisa
            val nextStatus = if (newPaid >= contribution.expectedPaisa) ContributionStatus.PAID else ContributionStatus.PARTIAL
            val existingReceipt = KametiCalculator.parseReceiptPath(contribution.note)
            val mergedReceipt = receiptPath ?: existingReceipt
            val baseUserNote = cleanNote.ifBlank { KametiCalculator.displayNote(contribution.note) }
            val encodedNote = KametiCalculator.encodeContributionNote(
                userNote = baseUserNote,
                receiptPath = mergedReceipt,
                isDelayed = nextStatus != ContributionStatus.PAID && KametiCalculator.isExplicitlyDelayed(contribution.note)
            )

            dao.updateContribution(
                contribution.copy(
                    paidPaisa = newPaid,
                    status = nextStatus,
                    lastPaidDateEpochDay = dateEpochDay,
                    note = encodedNote
                )
            )

            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = now,
                    entityType = "KAMETI_CONTRIBUTION",
                    entityId = contributionId,
                    action = if (nextStatus == ContributionStatus.PAID) "PAID" else "PARTIAL_PAID",
                    amountPaisa = amountPaisa
                )
            )
            txId
        }
    }

    suspend fun updateContributionDueDate(
        contributionId: Long,
        newDueDateEpochDay: Long,
        shiftFollowingPending: Boolean = false
    ) = withContext(Dispatchers.IO) {
        dbProvider().withTransaction {
            val target = dao.getContributionById(contributionId)
                ?: throw IllegalArgumentException("Contribution not found")
            require(target.status != ContributionStatus.PAID) {
                "Cannot reschedule an installment that is already paid"
            }
            val kameti = dao.getKametiById(target.kametiId)
                ?: throw IllegalArgumentException("Kameti not found")
            val deltaDays = newDueDateEpochDay - target.dueDateEpochDay

            val allContribs = dao.getContributionsForKametiOnce(target.kametiId)
            allContribs.forEach { c ->
                when {
                    c.id == target.id -> {
                        dao.updateContribution(c.copy(dueDateEpochDay = newDueDateEpochDay))
                    }
                    shiftFollowingPending && c.installmentIndex > target.installmentIndex && c.status == ContributionStatus.PENDING -> {
                        dao.updateContribution(c.copy(dueDateEpochDay = c.dueDateEpochDay + deltaDays))
                    }
                }
            }

            val payout = dao.getPayoutForKameti(target.kametiId)
            if (payout != null && payout.status == PayoutStatus.EXPECTED) {
                val updatedContribs = dao.getContributionsForKametiOnce(target.kametiId)
                val turnContrib = updatedContribs.firstOrNull { it.installmentIndex == kameti.myPayoutInstallment }
                if (turnContrib != null) {
                    dao.updatePayout(payout.copy(expectedDateEpochDay = turnContrib.dueDateEpochDay))
                }
            }

            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = System.currentTimeMillis(),
                    entityType = "KAMETI_CONTRIBUTION",
                    entityId = contributionId,
                    action = "RESCHEDULED",
                    amountPaisa = target.expectedPaisa
                )
            )
        }
    }

    suspend fun updateContributionStatus(
        contributionId: Long,
        targetStatus: ContributionStatus,
        isDelayed: Boolean = false,
        reason: String = ""
    ) = withContext(Dispatchers.IO) {
        dbProvider().withTransaction {
            val contribution = dao.getContributionById(contributionId)
                ?: throw IllegalArgumentException("Contribution not found")
            require(contribution.status != ContributionStatus.PAID) {
                "Paid installment status cannot be overwritten"
            }
            if (contribution.paidPaisa > 0L && (targetStatus == ContributionStatus.MISSED || targetStatus == ContributionStatus.SKIPPED)) {
                throw IllegalArgumentException("Partially paid installment cannot be marked missed or skipped")
            }

            val finalStatus = when (targetStatus) {
                ContributionStatus.PAID -> throw IllegalArgumentException("Use recordKametiContribution to mark paid with wallet movement")
                ContributionStatus.PARTIAL -> ContributionStatus.PARTIAL
                ContributionStatus.MISSED, ContributionStatus.SKIPPED, ContributionStatus.PENDING -> targetStatus
            }
            val cleanUserNote = KametiCalculator.displayNote(reason).ifBlank {
                KametiCalculator.displayNote(contribution.note)
            }
            val encodedNote = KametiCalculator.encodeContributionNote(
                userNote = cleanUserNote,
                receiptPath = KametiCalculator.parseReceiptPath(contribution.note),
                isDelayed = isDelayed
            )
            dao.updateContribution(contribution.copy(status = finalStatus, note = encodedNote))
            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = System.currentTimeMillis(),
                    entityType = "KAMETI_CONTRIBUTION",
                    entityId = contributionId,
                    action = if (isDelayed) "MARKED_DELAYED" else "STATUS_${finalStatus.name}",
                    amountPaisa = contribution.expectedPaisa
                )
            )
        }
    }

    suspend fun attachReceiptToContribution(
        contributionId: Long,
        receiptPath: String?
    ) = withContext(Dispatchers.IO) {
        dbProvider().withTransaction {
            val contribution = dao.getContributionById(contributionId)
                ?: throw IllegalArgumentException("Contribution not found")
            val encodedNote = KametiCalculator.encodeContributionNote(
                userNote = KametiCalculator.displayNote(contribution.note),
                receiptPath = receiptPath,
                isDelayed = KametiCalculator.isExplicitlyDelayed(contribution.note)
            )
            dao.updateContribution(contribution.copy(note = encodedNote))
            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = System.currentTimeMillis(),
                    entityType = "KAMETI_CONTRIBUTION",
                    entityId = contributionId,
                    action = if (receiptPath != null) "RECEIPT_ATTACHED" else "RECEIPT_REMOVED",
                    amountPaisa = contribution.paidPaisa
                )
            )
        }
    }

    suspend fun updateKametiSchedule(
        kametiId: Long,
        name: String,
        contributionPaisa: Long,
        cadence: KametiCadence,
        customIntervalDays: Int?,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        memberNames: List<String>,
        note: String
    ) = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Committee name is required" }
        dbProvider().withTransaction {
            val existing = dao.getKametiById(kametiId) ?: throw IllegalArgumentException("Kameti not found")
            val existingContribs = dao.getContributionsForKametiOnce(kametiId)
            val payout = dao.getPayoutForKameti(kametiId)

            val validation = KametiCalculator.validateScheduleUpdate(
                kameti = existing,
                contributions = existingContribs,
                payout = payout,
                newTotalInstallments = totalInstallments,
                newMyPayoutInstallment = myPayoutInstallment,
                newContributionPaisa = contributionPaisa,
                customIntervalDays = customIntervalDays
            )
            if (!validation.isValid) {
                throw IllegalArgumentException(validation.errorMessage ?: "Invalid Kameti schedule update")
            }

            val encodedNote = KametiCalculator.encodeKametiNote(
                userNote = note,
                memberNames = memberNames,
                customIntervalDays = customIntervalDays
            )
            val resolvedExpectedPayout = expectedPayoutPaisa ?: (contributionPaisa * existing.memberCount)
            val updatedKameti = existing.copy(
                name = name.trim(),
                contributionPaisa = contributionPaisa,
                cadence = cadence,
                startDateEpochDay = startDateEpochDay,
                totalInstallments = totalInstallments,
                myPayoutInstallment = myPayoutInstallment,
                expectedPayoutPaisa = resolvedExpectedPayout,
                note = encodedNote,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            dao.updateKameti(updatedKameti)

            val regeneratedDates = KametiCalculator.generateScheduleDates(
                startDateEpochDay = startDateEpochDay,
                totalInstallments = totalInstallments,
                cadence = cadence,
                customIntervalDays = customIntervalDays
            )

            // Delete trailing slots beyond totalInstallments (validated above as unpaid/unlocked)
            existingContribs.filter { it.installmentIndex > totalInstallments }.forEach { extra ->
                require(extra.paidPaisa == 0L && extra.status != ContributionStatus.PAID) {
                    "Cannot remove installment #${extra.installmentIndex} with recorded payments"
                }
                dao.deleteContributionById(extra.id)
            }

            val byIndex = existingContribs.associateBy { it.installmentIndex }
            val toInsert = mutableListOf<KametiContributionEntity>()
            for (idx in 1..totalInstallments) {
                val targetDate = regeneratedDates.getOrNull(idx - 1)?.toEpochDay() ?: startDateEpochDay
                val current = byIndex[idx]
                if (current == null) {
                    toInsert += KametiContributionEntity(
                        kametiId = kametiId,
                        installmentIndex = idx,
                        dueDateEpochDay = targetDate,
                        expectedPaisa = contributionPaisa,
                        paidPaisa = 0L,
                        status = ContributionStatus.PENDING
                    )
                } else if (current.status == ContributionStatus.PENDING && current.paidPaisa == 0L) {
                    dao.updateContribution(
                        current.copy(
                            dueDateEpochDay = targetDate,
                            expectedPaisa = contributionPaisa
                        )
                    )
                }
            }
            if (toInsert.isNotEmpty()) {
                dao.insertContributions(toInsert)
            }

            if (payout != null && payout.status == PayoutStatus.EXPECTED) {
                val turnDate = regeneratedDates.getOrNull(myPayoutInstallment - 1)?.toEpochDay() ?: startDateEpochDay
                dao.updatePayout(
                    payout.copy(
                        expectedDateEpochDay = turnDate,
                        expectedPaisa = resolvedExpectedPayout
                    )
                )
            }

            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = System.currentTimeMillis(),
                    entityType = "KAMETI",
                    entityId = kametiId,
                    action = "SCHEDULE_UPDATED",
                    amountPaisa = contributionPaisa
                )
            )
        }
    }

    suspend fun claimKametiPayout(
        @Suppress("UNUSED_PARAMETER") payoutId: Long,
        kametiId: Long,
        accountId: Long,
        receivedAmountPaisa: Long,
        dateEpochDay: Long,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        require(receivedAmountPaisa > 0L) { "Payout amount must be greater than zero" }
        dbProvider().withTransaction {
            val kameti = dao.getKametiById(kametiId) ?: throw IllegalArgumentException("Kameti not found")
            val existingPayout = dao.getPayoutForKameti(kametiId)
            val payout = if (existingPayout != null) {
                existingPayout
            } else {
                val created = KametiPayoutEntity(
                    kametiId = kametiId,
                    expectedDateEpochDay = dateEpochDay,
                    expectedPaisa = kameti.expectedPayoutPaisa ?: (kameti.contributionPaisa * kameti.memberCount),
                    status = PayoutStatus.EXPECTED
                )
                val insertedId = dao.insertPayout(created)
                created.copy(id = insertedId)
            }
            require(payout.status != PayoutStatus.RECEIVED) { "Kameti payout has already been claimed" }

            val now = System.currentTimeMillis()
            val tx = TransactionEntity(
                type = TransactionType.INCOME,
                amountPaisa = receivedAmountPaisa,
                fromAccountId = null,
                toAccountId = accountId,
                categoryId = null,
                sourceType = "KAMETI_PAYOUT",
                sourceId = payout.id,
                note = "Kameti Payout Received: ${kameti.name}" + if (note.isNotBlank()) " · $note" else "",
                dateEpochMs = safeEpochDayToMillis(dateEpochDay)
            )
            val txId = dao.insertTransaction(tx)

            dao.updatePayout(
                payout.copy(
                    receivedPaisa = receivedAmountPaisa,
                    receivedDateEpochDay = dateEpochDay,
                    status = PayoutStatus.RECEIVED,
                    transactionId = txId
                )
            )

            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = now,
                    entityType = "KAMETI_PAYOUT",
                    entityId = payout.id,
                    action = "RECEIVED",
                    amountPaisa = receivedAmountPaisa
                )
            )
            txId
        }
    }

    suspend fun archiveKameti(kametiId: Long) = withContext(Dispatchers.IO) {
        val kameti = dao.getKametiById(kametiId) ?: return@withContext
        dao.updateKameti(kameti.copy(archived = true, status = KametiStatus.COMPLETED, updatedAtEpochMs = System.currentTimeMillis()))
    }

    fun getAllCharityRecordsFlow(): Flow<List<CharityRecordEntity>> = dao.getAllCharityRecordsFlow()

    fun getAllZakatCalculationsFlow(): Flow<List<ZakatCalculationEntity>> = dao.getAllZakatCalculationsFlow()

    suspend fun saveZakatCalculation(calculation: ZakatCalculationEntity): Long = withContext(Dispatchers.IO) {
        dao.insertZakatCalculation(calculation)
    }

    suspend fun recordCharityPayment(
        category: CharityCategory,
        recipientName: String,
        amountPaisa: Long,
        dateEpochDay: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String,
        zakatCalculationId: Long? = null
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Charity amount must be positive" }
        dbProvider().withTransaction {
            var txId: Long? = null
            if (recordCashMovement && accountId != null) {
                val tx = TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amountPaisa = amountPaisa,
                    fromAccountId = accountId,
                    toAccountId = null,
                    categoryId = null,
                    note = "${category.name}: ${recipientName.trim()}" + if (note.isNotBlank()) " · $note" else "",
                    dateEpochMs = safeEpochDayToMillis(dateEpochDay)
                )
                txId = dao.insertTransaction(tx)
            }

            val record = CharityRecordEntity(
                category = category,
                recipientName = recipientName.trim(),
                amountPaisa = amountPaisa,
                status = CharityStatus.PAID,
                paidDateEpochDay = dateEpochDay,
                accountId = if (recordCashMovement) accountId else null,
                transactionId = txId,
                zakatCalculationId = if (category == CharityCategory.ZAKAT) zakatCalculationId else null,
                note = note.trim()
            )
            dao.insertCharityRecord(record)
        }
    }
}
