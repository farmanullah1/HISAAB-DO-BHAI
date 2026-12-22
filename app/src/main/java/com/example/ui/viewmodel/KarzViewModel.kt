package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.finance.ComputedParticipantShare
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.DebtWithDetails
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.KarzSummary
import com.example.data.repository.DebtRepository
import com.example.data.repository.HisaabRepository
import com.example.data.repository.TransactionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class KarzDelegate(
    private val scope: CoroutineScope,
    private val debtRepository: DebtRepository,
    private val transactionRepository: TransactionRepository,
    private val runner: ViewModelActionRunner
) {
    val debts: StateFlow<List<DebtWithDetails>> =
        runner.stateInSafe(debtRepository.allDebtsWithDetails, emptyList(), "karz entries")

    val karzSummary: StateFlow<KarzSummary> =
        runner.stateInSafe(debtRepository.karzSummary, KarzSummary(0L, 0L, 0, 0L, 0, 0L), "karz summary")

    fun getDebtDetails(debtId: Long): Flow<DebtWithDetails?> =
        runner.catchSafe(debtRepository.getDebtDetailsFlow(debtId), null, "karz details")

    fun getInstallmentsForDebt(debtId: Long): Flow<List<KarzInstallmentEntity>> =
        runner.catchSafe(debtRepository.getInstallmentsForDebtFlow(debtId), emptyList(), "installments")

    fun recordBillSplit(
        title: String,
        shares: List<ComputedParticipantShare>,
        logMyShareAsExpense: Boolean,
        accountId: Long?,
        categoryId: Long?,
        onComplete: () -> Unit = {}
    ) {
        val cleanTitle = title.ifBlank { "Shared Bill" }.trim()
        val now = System.currentTimeMillis()
        runner.launchSafe(
            errorPrefix = "Could not record split bill",
            retryAction = { recordBillSplit(title, shares, logMyShareAsExpense, accountId, categoryId, onComplete) },
            successMessage = "Split bill \"$cleanTitle\" saved to ledger"
        ) {
            if (logMyShareAsExpense && accountId != null && categoryId != null) {
                val mySharePaisa = shares.filter { it.isSelf }.sumOf { it.sharePaisa }
                if (mySharePaisa > 0L) {
                    transactionRepository.recordExpense(
                        amountPaisa = mySharePaisa,
                        fromAccountId = accountId,
                        categoryId = categoryId,
                        note = "$cleanTitle (My share)",
                        dateEpochMs = now
                    )
                }
            }

            shares
                .filter { !it.isSelf && !it.markPaidAlready && it.sharePaisa > 0L }
                .forEach { participant ->
                    debtRepository.createDebt(
                        personName = participant.name,
                        direction = DebtDirection.I_GAVE,
                        amountPaisa = participant.sharePaisa,
                        dateEpochMs = now,
                        dueDateEpochMs = null,
                        description = "Split bill: $cleanTitle",
                        phoneNumber = "",
                        notes = "Generated from Bill Splitter",
                        accountId = null,
                        recordCashMovement = false
                    )
                }
            onComplete()
        }
    }

    fun createDebt(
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
        kind: DebtKind = DebtKind.MONEY,
        itemDescription: String = "",
        itemQuantity: Double? = null,
        itemUnit: String = "",
        estimatedValuePaisa: Long? = null,
        receiptPath: String? = null,
        onSuccess: (Long) -> Unit = {}
    ) {
        if (personName.isBlank() || amountPaisa <= 0L) {
            runner.reportError("Enter a person name and valid amount")
            return
        }
        runner.launchSafe("Could not record debt") {
            val debtId = debtRepository.createDebt(
                personName = personName.trim(),
                direction = direction,
                amountPaisa = amountPaisa,
                dateEpochMs = dateEpochMs,
                dueDateEpochMs = dueDateEpochMs,
                description = description,
                phoneNumber = phoneNumber,
                notes = notes,
                accountId = accountId,
                recordCashMovement = recordCashMovement,
                kind = kind,
                itemDescription = itemDescription,
                itemQuantity = itemQuantity,
                itemUnit = itemUnit,
                estimatedValuePaisa = estimatedValuePaisa,
                receiptPath = receiptPath
            )
            onSuccess(debtId)
        }
    }

    fun recordDebtRepayment(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        returnedItemQuantity: Double? = null,
        receiptPath: String? = null,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        scope.launch {
            try {
                debtRepository.recordDebtRepayment(
                    debtId = debtId,
                    amountPaisa = amountPaisa,
                    dateEpochMs = dateEpochMs,
                    accountId = accountId,
                    recordCashMovement = recordCashMovement,
                    note = note,
                    returnedItemQuantity = returnedItemQuantity,
                    receiptPath = receiptPath
                )
                runner.refreshWidgetsSoon()
                onComplete(true, null)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                runner.reportError("Could not record repayment: ${e.message ?: "invalid amount"}")
                onComplete(false, e.message)
            }
        }
    }

    fun recordAdditionalAdvance(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        additionalItemQuantity: Double? = null,
        receiptPath: String? = null,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        scope.launch {
            try {
                debtRepository.recordAdditionalAdvance(
                    debtId = debtId,
                    amountPaisa = amountPaisa,
                    dateEpochMs = dateEpochMs,
                    accountId = accountId,
                    recordCashMovement = recordCashMovement,
                    note = note,
                    additionalItemQuantity = additionalItemQuantity,
                    receiptPath = receiptPath
                )
                runner.refreshWidgetsSoon()
                onComplete(true, null)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                runner.reportError("Could not record additional amount: ${e.message ?: "invalid amount"}")
                onComplete(false, e.message)
            }
        }
    }

    fun settleDebtWithAdjustment(debtId: Long, reason: String, onComplete: () -> Unit = {}) {
        runner.launchSafe("Could not settle debt", successMessage = "Debt marked as settled") {
            debtRepository.settleDebtWithAdjustment(debtId, reason)
            onComplete()
        }
    }

    fun updateDebtDueDate(debtId: Long, newDueDateEpochMs: Long?) {
        runner.launchSafe("Could not update due date") {
            debtRepository.updateDebtDueDate(debtId, newDueDateEpochMs)
        }
    }

    fun updateDebtDetails(debtId: Long, personName: String, notes: String, phoneNumber: String) {
        runner.launchSafe("Could not update debt details") {
            debtRepository.updateDebtDetails(debtId, personName, notes, phoneNumber)
        }
    }

    fun deleteDebt(debtId: Long, onComplete: () -> Unit = {}) {
        runner.launchSafe("Could not delete debt record") {
            debtRepository.deleteDebt(debtId)
            onComplete()
        }
    }

    fun splitDebtIntoInstallments(debtId: Long, count: Int, isWeekly: Boolean, firstDueDateEpochDay: Long, onComplete: () -> Unit = {}) {
        runner.launchSafe("Could not create installment plan", successMessage = "Split into $count installments") {
            debtRepository.splitDebtIntoInstallments(debtId, count, isWeekly, firstDueDateEpochDay)
            onComplete()
        }
    }

    fun recordKarzInstallmentPayment(
        installment: KarzInstallmentEntity,
        amountPaisa: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        dateEpochMs: Long,
        note: String,
        receiptPath: String? = null,
        onComplete: () -> Unit = {}
    ) {
        runner.launchSafe("Could not record installment payment", successMessage = "Installment payment saved") {
            debtRepository.recordKarzInstallmentPayment(installment, amountPaisa, accountId, recordCashMovement, dateEpochMs, note, receiptPath)
            onComplete()
        }
    }

    fun rescheduleInstallment(installment: KarzInstallmentEntity, newDueDateEpochDay: Long, onComplete: () -> Unit = {}) {
        runner.launchSafe("Could not reschedule installment", successMessage = "Installment rescheduled") {
            debtRepository.rescheduleInstallment(installment, newDueDateEpochDay)
            onComplete()
        }
    }

    fun attachReceiptToDebtEvent(eventId: Long, receiptPath: String?, onComplete: () -> Unit = {}) {
        runner.launchSafe("Could not update event receipt", successMessage = "Receipt saved") {
            debtRepository.attachReceiptToDebtEvent(eventId, receiptPath)
            onComplete()
        }
    }

    fun scheduleKarzReminder(debtId: Long, title: String, dateEpochDay: Long, onComplete: () -> Unit = {}) {
        runner.launchSafe("Could not schedule reminder", successMessage = "Added to Dues Calendar & reminders") {
            debtRepository.scheduleKarzReminder(debtId, title, dateEpochDay)
            onComplete()
        }
    }
}

class KarzViewModel(
    application: Application,
    repository: HisaabRepository = HisaabRepository.getInstance(application)
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, HisaabRepository.getInstance(application))

    private val runner = ViewModelActionRunner(application, viewModelScope)
    val delegate = KarzDelegate(viewModelScope, repository.debtRepository, repository.transactionRepository, runner)
    val debts = delegate.debts
    val karzSummary = delegate.karzSummary
    val bannerMessage = runner.bannerMessage
}
