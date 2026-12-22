package com.example.data.repository

import android.net.Uri
import com.example.core.backup.BackupRestoreSummary
import com.example.core.backup.BackupVerificationReport
import com.example.data.database.ImportHistoryRecord
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.ContributionStatus
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.DebtWithDetails
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.KarzSummary
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.ZakatCalculationEntity
import kotlinx.coroutines.flow.Flow
import java.io.File

interface TransactionRepository {
    suspend fun recordExpense(
        amountPaisa: Long,
        fromAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null,
        receiptPaths: List<String> = emptyList()
    ): Long

    suspend fun recordIncome(
        amountPaisa: Long,
        toAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null,
        receiptPaths: List<String> = emptyList()
    ): Long

    suspend fun recordTransfer(
        amountPaisa: Long,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        dateEpochMs: Long
    ): Long

    suspend fun deleteTransaction(txId: Long): TransactionEntity?
    suspend fun deleteTransactionGroup(txId: Long): List<TransactionEntity>
    suspend fun restoreTransaction(tx: TransactionEntity)
    suspend fun restoreTransactions(txs: List<TransactionEntity>)
    suspend fun batchDeleteTransactions(txIds: Collection<Long>): List<TransactionEntity>
    suspend fun batchAddTagToTransactions(txIds: Collection<Long>, rawTag: String): Int
    suspend fun getTransactionById(txId: Long): TransactionEntity?

    suspend fun updateTransaction(
        txId: Long,
        type: TransactionType,
        amountPaisa: Long,
        fromAccountId: Long?,
        toAccountId: Long?,
        categoryId: Long?,
        note: String,
        dateEpochMs: Long,
        receiptPath: String?,
        receiptPaths: List<String>? = null
    )

    fun getReceiptsForTransactionFlow(transactionId: Long): Flow<List<ReceiptAttachmentEntity>>
    suspend fun getReceiptsForTransactionOnce(transactionId: Long): List<ReceiptAttachmentEntity>
    suspend fun addReceiptToTransaction(txId: Long, rawPath: String): Boolean
    suspend fun removeReceiptFromTransaction(txId: Long, receiptId: Long)
    suspend fun saveReceiptImage(uri: Uri): String?

    suspend fun hasImportFingerprint(fingerprint: String): Boolean
    suspend fun getDuplicateImportDetail(fingerprint: String): ImportHistoryRecord?
    suspend fun importBankTransaction(
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        note: String,
        dateEpochMs: Long,
        fingerprint: String,
        categoryId: Long? = null,
        allowDuplicate: Boolean = false
    ): Long
}

interface DebtRepository {
    val allDebtsWithDetails: Flow<List<DebtWithDetails>>
    val karzSummary: Flow<KarzSummary>
    fun getDebtDetailsFlow(debtId: Long): Flow<DebtWithDetails?>

    suspend fun createDebt(
        personName: String,
        direction: DebtDirection,
        amountPaisa: Long,
        dateEpochMs: Long,
        dueDateEpochMs: Long? = null,
        description: String = "",
        phoneNumber: String = "",
        notes: String = "",
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        isInterestEnabled: Boolean = false,
        interestRatePercent: Double = 0.0,
        kind: DebtKind = DebtKind.MONEY,
        itemDescription: String = "",
        itemQuantity: Double? = null,
        itemUnit: String = "",
        estimatedValuePaisa: Long? = null,
        receiptPath: String? = null
    ): Long

    suspend fun recordDebtRepayment(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        returnedItemQuantity: Double? = null,
        receiptPath: String? = null
    ): Long

    suspend fun recordAdditionalAdvance(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        additionalItemQuantity: Double? = null,
        receiptPath: String? = null
    ): Long

    suspend fun settleDebtWithAdjustment(debtId: Long, reason: String)
    suspend fun updateDebtDueDate(debtId: Long, newDueDateEpochMs: Long?)
    suspend fun updateDebtDetails(debtId: Long, personName: String, notes: String, phoneNumber: String)
    suspend fun deleteDebt(debtId: Long)
    fun getInstallmentsForDebtFlow(debtId: Long): Flow<List<KarzInstallmentEntity>>
    suspend fun splitDebtIntoInstallments(debtId: Long, count: Int, isWeekly: Boolean, firstDueDateEpochDay: Long)
    suspend fun recordKarzInstallmentPayment(
        installment: KarzInstallmentEntity,
        amountPaisa: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        dateEpochMs: Long,
        note: String,
        receiptPath: String? = null
    ): Long
    suspend fun rescheduleInstallment(installment: KarzInstallmentEntity, newDueDateEpochDay: Long)
    suspend fun attachReceiptToDebtEvent(eventId: Long, receiptPath: String?)
    suspend fun scheduleKarzReminder(debtId: Long, title: String, dateEpochDay: Long): Long
}

interface KametiRepository {
    fun getAllKametisFlow(): Flow<List<KametiEntity>>
    suspend fun getKametiById(id: Long): KametiEntity?
    fun getContributionsForKametiFlow(kametiId: Long): Flow<List<KametiContributionEntity>>
    fun getPayoutForKametiFlow(kametiId: Long): Flow<KametiPayoutEntity?>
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
    ): Long
    suspend fun recordKametiContribution(
        contributionId: Long,
        accountId: Long,
        amountPaisa: Long,
        dateEpochDay: Long,
        note: String,
        receiptPath: String? = null
    ): Long
    suspend fun updateContributionDueDate(
        contributionId: Long,
        newDueDateEpochDay: Long,
        shiftFollowingPending: Boolean = false
    )
    suspend fun updateContributionStatus(
        contributionId: Long,
        targetStatus: ContributionStatus,
        isDelayed: Boolean = false,
        reason: String = ""
    )
    suspend fun attachReceiptToContribution(contributionId: Long, receiptPath: String?)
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
    )
    suspend fun claimKametiPayout(
        payoutId: Long,
        kametiId: Long,
        accountId: Long,
        receivedAmountPaisa: Long,
        dateEpochDay: Long,
        note: String
    ): Long
    suspend fun archiveKameti(kametiId: Long)
    fun getAllCharityRecordsFlow(): Flow<List<CharityRecordEntity>>
    fun getAllZakatCalculationsFlow(): Flow<List<ZakatCalculationEntity>>
    suspend fun saveZakatCalculation(calculation: ZakatCalculationEntity): Long
    suspend fun recordCharityPayment(
        category: CharityCategory,
        recipientName: String,
        amountPaisa: Long,
        dateEpochDay: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String,
        zakatCalculationId: Long? = null
    ): Long
}

interface BackupRepository {
    suspend fun exportDataAsJsonFile(): File
    suspend fun restoreDataFromJson(jsonString: String): Result<String>
    suspend fun verifyBackupJson(jsonString: String): Result<BackupVerificationReport>
    suspend fun verifyEncryptedBackup(bytes: ByteArray, passphrase: CharArray): Result<BackupVerificationReport>
    suspend fun createEncryptedBackup(passphrase: CharArray): ByteArray
    suspend fun restoreEncryptedBackup(bytes: ByteArray, passphrase: CharArray): Result<BackupRestoreSummary>
}
