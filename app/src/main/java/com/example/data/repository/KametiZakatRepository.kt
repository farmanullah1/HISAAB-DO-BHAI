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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

internal class KametiZakatRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) {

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
        note: String
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Committee name is required" }
        require(memberCount >= 2) { "Member count must be at least 2" }
        require(contributionPaisa > 0L) { "Contribution amount must be greater than zero" }
        require(myPayoutInstallment in 1..totalInstallments) { "Payout installment must be between 1 and $totalInstallments" }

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
                note = note.trim()
            )
            val kametiId = dao.insertKameti(kameti)

            val anchorDate = LocalDate.ofEpochDay(startDateEpochDay)
            val dueDates = if (cadence == KametiCadence.WEEKLY) {
                InstallmentSplitter.weeklyDates(anchorDate, totalInstallments)
            } else {
                InstallmentSplitter.monthlyDates(anchorDate, totalInstallments)
            }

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
        note: String
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Payment amount must be greater than zero" }
        dbProvider().withTransaction {
            val contribution = dao.getContributionById(contributionId) ?: throw IllegalArgumentException("Contribution not found")
            require(contribution.status != ContributionStatus.PAID) { "Kameti installment is already paid" }
            val kameti = dao.getKametiById(contribution.kametiId) ?: throw IllegalArgumentException("Kameti not found")

            val remaining = contribution.expectedPaisa - contribution.paidPaisa
            require(amountPaisa <= remaining) { "Amount exceeds remaining installment balance" }

            val now = System.currentTimeMillis()
            val tx = TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = amountPaisa,
                fromAccountId = accountId,
                toAccountId = null,
                categoryId = null,
                sourceType = "KAMETI_CONTRIBUTION",
                sourceId = contributionId,
                note = "Kameti contribution: ${kameti.name} (Installment ${contribution.installmentIndex})" + if (note.isNotBlank()) " · $note" else "",
                dateEpochMs = LocalDate.ofEpochDay(dateEpochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            )
            val txId = dao.insertTransaction(tx)

            val newPaid = contribution.paidPaisa + amountPaisa
            dao.updateContribution(
                contribution.copy(
                    paidPaisa = newPaid,
                    status = if (newPaid >= contribution.expectedPaisa) ContributionStatus.PAID else ContributionStatus.PARTIAL,
                    lastPaidDateEpochDay = dateEpochDay,
                    note = if (note.isNotBlank()) note else contribution.note
                )
            )

            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = now,
                    entityType = "KAMETI_CONTRIBUTION",
                    entityId = contributionId,
                    action = "PAID",
                    amountPaisa = amountPaisa
                )
            )
            txId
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
            val payout = dao.getPayoutForKameti(kametiId) ?: throw IllegalArgumentException("Payout not found")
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
                dateEpochMs = LocalDate.ofEpochDay(dateEpochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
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
                    dateEpochMs = LocalDate.ofEpochDay(dateEpochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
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
