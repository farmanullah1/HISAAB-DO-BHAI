package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.accounting.LedgerInvariantChecker
import com.example.core.finance.KarzCalculator
import com.example.core.money.InstallmentSplitter
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.InstallmentStatus
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.KarzSummary
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UserReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

class KarzLedgerRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase
) : DebtRepository {

    override val allDebtsWithDetails: Flow<List<DebtWithDetails>> = combine(
        dao.getAllDebtsFlow(),
        dao.getAllDebtEventsFlow(),
        dao.getAllAccountsFlow()
    ) { debts, events, accounts ->
        val eventsMap = events.groupBy { it.debtId }
        val accountsMap = accounts.associateBy { it.id }
        debts.map { debt ->
            val debtEvents = eventsMap[debt.id] ?: emptyList()
            val accName = debt.linkedAccountId?.let { accountsMap[it]?.name }
            DebtWithDetails(
                debt = debt,
                events = debtEvents,
                linkedAccountName = accName
            )
        }
    }.flowOn(Dispatchers.IO)

    override val karzSummary: Flow<KarzSummary> = allDebtsWithDetails.map { debtsWithDetails ->
        var totalGave = 0L
        var totalTook = 0L
        var dueSoonCount = 0
        var dueSoonPaisa = 0L
        var overdueCount = 0
        var overduePaisa = 0L

        for (item in debtsWithDetails) {
            val remaining = item.outstandingPaisa
            if (item.debt.direction == DebtDirection.I_GAVE) {
                totalGave += remaining
            } else {
                totalTook += remaining
            }
            if (item.isDueSoon) {
                dueSoonCount++
                dueSoonPaisa += remaining
            }
            if (item.isOverdue) {
                overdueCount++
                overduePaisa += remaining
            }
        }

        KarzSummary(
            totalGavePaisa = totalGave,
            totalTookPaisa = totalTook,
            dueSoonCount = dueSoonCount,
            dueSoonPaisa = dueSoonPaisa,
            overdueCount = overdueCount,
            overduePaisa = overduePaisa
        )
    }.flowOn(Dispatchers.IO)

    override fun getDebtDetailsFlow(debtId: Long): Flow<DebtWithDetails?> = combine(
        dao.getAllDebtsFlow(),
        dao.getDebtEventsForDebtFlow(debtId),
        dao.getAllAccountsFlow()
    ) { debts, events, accounts ->
        val debt = debts.find { it.id == debtId } ?: return@combine null
        val accName = debt.linkedAccountId?.let { id -> accounts.find { it.id == id }?.name }
        DebtWithDetails(
            debt = debt,
            events = events,
            linkedAccountName = accName
        )
    }.flowOn(Dispatchers.IO)

    override suspend fun createDebt(
        personName: String,
        direction: DebtDirection,
        amountPaisa: Long,
        dateEpochMs: Long,
        dueDateEpochMs: Long?,
        description: String,
        phoneNumber: String,
        notes: String,
        accountId: Long?,
        recordCashMovement: Boolean,
        isInterestEnabled: Boolean,
        interestRatePercent: Double,
        kind: DebtKind,
        itemDescription: String,
        itemQuantity: Double?,
        itemUnit: String,
        estimatedValuePaisa: Long?,
        receiptPath: String?
    ): Long = withContext(Dispatchers.IO) {
        require(personName.isNotBlank()) { "Person name is required" }
        require(amountPaisa > 0L) { "Amount must be greater than zero" }

        val effectiveRecordCash = recordCashMovement && (kind == DebtKind.MONEY)

        dbProvider().withTransaction {
            val now = System.currentTimeMillis()
            // Audit: interest fields remain inactive and never silently accrue on principal.
            val debt = DebtEntity(
                personName = personName.trim(),
                direction = direction,
                originalPrincipalPaisa = amountPaisa,
                kind = kind,
                itemDescription = itemDescription.trim(),
                itemQuantity = itemQuantity?.let { KarzCalculator.roundQuantity(it) },
                itemUnit = itemUnit.trim(),
                estimatedValuePaisa = estimatedValuePaisa,
                dateEpochMs = dateEpochMs,
                dueDateEpochMs = dueDateEpochMs,
                description = description.trim(),
                phoneNumber = phoneNumber.trim(),
                notes = notes.trim(),
                status = DebtStatus.ACTIVE,
                linkedAccountId = if (effectiveRecordCash) accountId else null,
                isInterestEnabled = isInterestEnabled,
                interestRatePercent = interestRatePercent,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
            val debtId = dao.insertDebt(debt)

            var createdTxId: Long? = null
            if (effectiveRecordCash && accountId != null) {
                val txType = if (direction == DebtDirection.I_GAVE) {
                    TransactionType.DEBT_LENT
                } else {
                    TransactionType.DEBT_BORROWED
                }
                val txNote = if (direction == DebtDirection.I_GAVE) {
                    "Karz Lent to ${personName.trim()}" + if (description.isNotBlank()) " · $description" else ""
                } else {
                    "Karz Borrowed from ${personName.trim()}" + if (description.isNotBlank()) " · $description" else ""
                }
                val tx = TransactionEntity(
                    type = txType,
                    amountPaisa = amountPaisa,
                    fromAccountId = if (direction == DebtDirection.I_GAVE) accountId else null,
                    toAccountId = if (direction == DebtDirection.I_TOOK) accountId else null,
                    categoryId = null,
                    note = txNote,
                    debtId = debtId,
                    dateEpochMs = dateEpochMs
                )
                createdTxId = dao.insertTransaction(tx)
            }

            val event = DebtEventEntity(
                debtId = debtId,
                type = DebtEventType.ORIGINAL_ADVANCE,
                amountPaisa = amountPaisa,
                dateEpochMs = dateEpochMs,
                note = "Original amount" + if (description.isNotBlank()) ": $description" else "",
                accountId = if (effectiveRecordCash) accountId else null,
                transactionId = createdTxId,
                receiptPath = receiptPath?.takeIf { it.isNotBlank() },
                itemQuantity = itemQuantity?.let { KarzCalculator.roundQuantity(it) },
                itemUnit = itemUnit.trim()
            )
            dao.insertDebtEvent(event)
            LedgerInvariantChecker.verify(dao)
            debtId
        }
    }

    override suspend fun recordDebtRepayment(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String,
        returnedItemQuantity: Double?,
        receiptPath: String?
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Repayment amount must be positive" }
        dbProvider().withTransaction {
            val debt = dao.getDebtById(debtId) ?: throw IllegalArgumentException("Debt not found")
            val events = dao.getDebtEventsForDebt(debtId)
            val totalPrincipal = debt.originalPrincipalPaisa + events.filter { it.type == DebtEventType.ADDITIONAL_ADVANCE }.sumOf { it.amountPaisa }
            val currentRepaid = events.filter { it.type == DebtEventType.REPAYMENT }.sumOf { it.amountPaisa }
            val currentAdjustments = events.filter { it.type == DebtEventType.ADJUSTMENT }.sumOf { it.amountPaisa }
            val currentOutstanding = (totalPrincipal - currentRepaid + currentAdjustments).coerceAtLeast(0L)

            require(amountPaisa <= currentOutstanding) { "Repayment cannot exceed outstanding balance" }

            val normalizedReturnQty = returnedItemQuantity?.let { qty ->
                require(debt.kind == DebtKind.ITEM_SERVICE) { "Item quantity only applies to item/service debts" }
                require(qty > 0.0) { "Returned item quantity must be greater than zero" }
                val breakdown = KarzCalculator.computeQuantityBreakdown(debt, events)
                if (breakdown != null) {
                    require(qty <= breakdown.remainingQuantity + 0.001) {
                        "Returned quantity exceeds remaining ${KarzCalculator.formatQuantityWithUnit(breakdown.remainingQuantity, breakdown.unit)}"
                    }
                    qty.coerceAtMost(breakdown.remainingQuantity)
                } else {
                    qty
                }
            }

            var createdTxId: Long? = null
            if (recordCashMovement && accountId != null) {
                val txType = if (debt.direction == DebtDirection.I_GAVE) {
                    TransactionType.DEBT_REPAYMENT_IN
                } else {
                    TransactionType.DEBT_REPAYMENT_OUT
                }
                val txNote = if (debt.direction == DebtDirection.I_GAVE) {
                    "Karz Repayment received from ${debt.personName}" + if (note.isNotBlank()) " · $note" else ""
                } else {
                    "Karz Repayment paid to ${debt.personName}" + if (note.isNotBlank()) " · $note" else ""
                }
                val tx = TransactionEntity(
                    type = txType,
                    amountPaisa = amountPaisa,
                    fromAccountId = if (debt.direction == DebtDirection.I_TOOK) accountId else null,
                    toAccountId = if (debt.direction == DebtDirection.I_GAVE) accountId else null,
                    categoryId = null,
                    note = txNote,
                    debtId = debtId,
                    dateEpochMs = dateEpochMs
                )
                createdTxId = dao.insertTransaction(tx)
            }

            val humanNote = if (normalizedReturnQty != null) {
                KarzCalculator.formatHumanQuantityNote(note, normalizedReturnQty, debt.itemUnit, isReturn = true)
            } else {
                KarzCalculator.displayNote(note).ifEmpty { "Repayment" }
            }

            val event = DebtEventEntity(
                debtId = debtId,
                type = DebtEventType.REPAYMENT,
                amountPaisa = amountPaisa,
                dateEpochMs = dateEpochMs,
                note = humanNote,
                accountId = if (recordCashMovement) accountId else null,
                transactionId = createdTxId,
                receiptPath = receiptPath?.takeIf { it.isNotBlank() },
                itemQuantity = normalizedReturnQty?.let { KarzCalculator.roundQuantity(it) },
                itemUnit = if (normalizedReturnQty != null) debt.itemUnit.trim() else ""
            )
            val eventId = dao.insertDebtEvent(event)

            val newRepaid = currentRepaid + amountPaisa
            val newOutstanding = (totalPrincipal - newRepaid + currentAdjustments).coerceAtLeast(0L)
            val newStatus = if (newOutstanding == 0L) {
                DebtStatus.SETTLED
            } else {
                DebtStatus.PARTIALLY_PAID
            }

            val now = System.currentTimeMillis()
            dao.updateDebt(
                debt.copy(
                    status = newStatus,
                    settledAtEpochMs = if (newStatus == DebtStatus.SETTLED) now else null,
                    updatedAtEpochMs = now
                )
            )
            LedgerInvariantChecker.verify(dao)
            eventId
        }
    }

    override suspend fun recordAdditionalAdvance(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String,
        additionalItemQuantity: Double?,
        receiptPath: String?
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Advance amount must be greater than zero" }
        dbProvider().withTransaction {
            val debt = dao.getDebtById(debtId) ?: throw IllegalArgumentException("Debt not found")
            val events = dao.getDebtEventsForDebt(debtId)

            val normalizedAddQty = additionalItemQuantity?.let { qty ->
                require(debt.kind == DebtKind.ITEM_SERVICE) { "Item quantity only applies to item/service debts" }
                require(qty > 0.0) { "Additional item quantity must be greater than zero" }
                KarzCalculator.roundQuantity(qty)
            }

            var createdTxId: Long? = null
            if (recordCashMovement && accountId != null) {
                val txType = if (debt.direction == DebtDirection.I_GAVE) {
                    TransactionType.DEBT_LENT
                } else {
                    TransactionType.DEBT_BORROWED
                }
                val txNote = if (debt.direction == DebtDirection.I_GAVE) {
                    "Additional Karz to ${debt.personName}" + if (note.isNotBlank()) " · $note" else ""
                } else {
                    "Additional Karz from ${debt.personName}" + if (note.isNotBlank()) " · $note" else ""
                }
                val tx = TransactionEntity(
                    type = txType,
                    amountPaisa = amountPaisa,
                    fromAccountId = if (debt.direction == DebtDirection.I_GAVE) accountId else null,
                    toAccountId = if (debt.direction == DebtDirection.I_TOOK) accountId else null,
                    categoryId = null,
                    note = txNote,
                    debtId = debtId,
                    dateEpochMs = dateEpochMs
                )
                createdTxId = dao.insertTransaction(tx)
            }

            val humanNote = if (normalizedAddQty != null) {
                KarzCalculator.formatHumanQuantityNote(note, normalizedAddQty, debt.itemUnit, isReturn = false)
            } else {
                KarzCalculator.displayNote(note).ifEmpty { "Additional Advance" }
            }

            val event = DebtEventEntity(
                debtId = debtId,
                type = DebtEventType.ADDITIONAL_ADVANCE,
                amountPaisa = amountPaisa,
                dateEpochMs = dateEpochMs,
                note = humanNote,
                accountId = if (recordCashMovement) accountId else null,
                transactionId = createdTxId,
                receiptPath = receiptPath?.takeIf { it.isNotBlank() },
                itemQuantity = normalizedAddQty,
                itemUnit = if (normalizedAddQty != null) debt.itemUnit.trim() else ""
            )
            val eventId = dao.insertDebtEvent(event)

            val hasRepayments = events.any { it.type == DebtEventType.REPAYMENT }
            val newStatus = if (debt.status == DebtStatus.SETTLED || debt.status == DebtStatus.WRITTEN_OFF) {
                if (hasRepayments) DebtStatus.PARTIALLY_PAID else DebtStatus.ACTIVE
            } else {
                debt.status
            }
            dao.updateDebt(
                debt.copy(
                    status = newStatus,
                    settledAtEpochMs = null,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
            LedgerInvariantChecker.verify(dao)
            eventId
        }
    }

    override suspend fun settleDebtWithAdjustment(
        debtId: Long,
        reason: String
    ) = withContext(Dispatchers.IO) {
        require(reason.isNotBlank()) { "Settlement / write-off reason is required" }
        dbProvider().withTransaction {
            val debt = dao.getDebtById(debtId) ?: throw IllegalArgumentException("Debt not found")
            require(debt.status != DebtStatus.WRITTEN_OFF) { "Debt is already written off" }
            val events = dao.getDebtEventsForDebt(debtId)
            val totalPrincipal = debt.originalPrincipalPaisa + events.filter { it.type == DebtEventType.ADDITIONAL_ADVANCE }.sumOf { it.amountPaisa }
            val currentRepaid = events.filter { it.type == DebtEventType.REPAYMENT }.sumOf { it.amountPaisa }
            val currentAdjustments = events.filter { it.type == DebtEventType.ADJUSTMENT }.sumOf { it.amountPaisa }
            val currentOutstanding = (totalPrincipal - currentRepaid + currentAdjustments).coerceAtLeast(0L)

            val now = System.currentTimeMillis()
            if (currentOutstanding > 0L) {
                dao.insertDebtEvent(
                    DebtEventEntity(
                        debtId = debtId,
                        type = DebtEventType.WRITE_OFF,
                        amountPaisa = currentOutstanding,
                        dateEpochMs = now,
                        note = "Written off: ${reason.trim()}"
                    )
                )
            }

            dao.updateDebt(
                debt.copy(
                    status = DebtStatus.WRITTEN_OFF,
                    writtenOffReason = reason.trim(),
                    settledAtEpochMs = now,
                    updatedAtEpochMs = now
                )
            )
            LedgerInvariantChecker.verify(dao)
        }
    }

    override suspend fun updateDebtDueDate(debtId: Long, newDueDateEpochMs: Long?) = withContext(Dispatchers.IO) {
        val debt = dao.getDebtById(debtId) ?: return@withContext
        dao.updateDebt(debt.copy(dueDateEpochMs = newDueDateEpochMs, updatedAtEpochMs = System.currentTimeMillis()))
    }

    override suspend fun updateDebtDetails(
        debtId: Long,
        personName: String,
        notes: String,
        phoneNumber: String
    ) = withContext(Dispatchers.IO) {
        val debt = dao.getDebtById(debtId) ?: return@withContext
        dao.updateDebt(
            debt.copy(
                personName = personName.trim(),
                notes = notes.trim(),
                phoneNumber = phoneNumber.trim(),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteDebt(debtId: Long) = withContext(Dispatchers.IO) {
        dbProvider().withTransaction {
            dao.unlinkTransactionsFromDebt(debtId)
            dao.clearInstallmentsForDebt(debtId)
            dao.deleteDebtEventsForDebt(debtId)
            dao.deleteDebtById(debtId)
            LedgerInvariantChecker.verify(dao)
        }
    }

    override fun getInstallmentsForDebtFlow(debtId: Long): Flow<List<KarzInstallmentEntity>> =
        dao.getInstallmentsForDebtFlow(debtId)

    override suspend fun splitDebtIntoInstallments(
        debtId: Long,
        count: Int,
        isWeekly: Boolean,
        firstDueDateEpochDay: Long
    ) {
        withContext(Dispatchers.IO) {
            require(count in 2..120) { "Installment count must be between 2 and 120" }
            dbProvider().withTransaction {
                val debt = dao.getDebtById(debtId) ?: throw IllegalArgumentException("Debt not found")
                require(debt.kind == DebtKind.MONEY) { "Installments only available for money debts" }
                require(dao.getInstallmentsCountForDebt(debtId) == 0) { "Installment plan already exists for this debt" }

                val events = dao.getDebtEventsForDebt(debtId)
                val totalPrincipal = debt.originalPrincipalPaisa + events.filter { it.type == DebtEventType.ADDITIONAL_ADVANCE }.sumOf { it.amountPaisa }
                val currentRepaid = events.filter { it.type == DebtEventType.REPAYMENT }.sumOf { it.amountPaisa }
                val currentAdjustments = events.filter { it.type == DebtEventType.ADJUSTMENT }.sumOf { it.amountPaisa }
                val outstandingPaisa = (totalPrincipal - currentRepaid + currentAdjustments).coerceAtLeast(0L)
                require(outstandingPaisa > 0L) { "Debt is already settled or has no outstanding balance" }

                val splitAmounts = InstallmentSplitter.split(outstandingPaisa, count)
                val anchorDate = runCatching { LocalDate.ofEpochDay(firstDueDateEpochDay) }
                    .getOrElse { throw IllegalArgumentException("Invalid installment due date") }
                val dueDates = runCatching {
                    if (isWeekly) {
                        InstallmentSplitter.weeklyDates(anchorDate, count)
                    } else {
                        InstallmentSplitter.monthlyDates(anchorDate, count)
                    }
                }.getOrElse { throw IllegalArgumentException("Invalid installment schedule date") }

                val installments = splitAmounts.mapIndexed { index, amount ->
                    KarzInstallmentEntity(
                        debtId = debtId,
                        number = index + 1,
                        totalCount = count,
                        dueDateEpochDay = dueDates[index].toEpochDay(),
                        scheduledPaisa = amount,
                        paidPaisa = 0L,
                        status = InstallmentStatus.SCHEDULED,
                        note = "Installment ${index + 1} of $count"
                    )
                }
                dao.insertInstallments(installments)
                dao.insertAuditLog(
                    AuditLogEntity(
                        createdAtEpochMs = System.currentTimeMillis(),
                        entityType = "KARZ_INSTALLMENTS",
                        entityId = debtId,
                        action = "SPLIT",
                        amountPaisa = outstandingPaisa
                    )
                )
            }
        }
    }

    override suspend fun recordKarzInstallmentPayment(
        installment: KarzInstallmentEntity,
        amountPaisa: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        dateEpochMs: Long,
        note: String,
        receiptPath: String?
    ): Long = withContext(Dispatchers.IO) {
        require(amountPaisa > 0L) { "Payment amount must be positive" }
        dbProvider().withTransaction {
            val fresh = dao.getInstallmentById(installment.id)
                ?: throw IllegalArgumentException("Installment not found")
            require(fresh.status != InstallmentStatus.PAID) { "Installment is already paid" }
            val newPaid = fresh.paidPaisa + amountPaisa
            require(newPaid <= fresh.scheduledPaisa) { "Payment cannot exceed installment amount" }

            val newStatus = if (newPaid >= fresh.scheduledPaisa) InstallmentStatus.PAID else InstallmentStatus.PARTIAL
            dao.updateInstallment(
                fresh.copy(
                    paidPaisa = newPaid,
                    status = newStatus,
                    note = if (note.isNotBlank()) note else fresh.note
                )
            )

            val eventId = recordDebtRepayment(
                debtId = fresh.debtId,
                amountPaisa = amountPaisa,
                dateEpochMs = dateEpochMs,
                accountId = accountId,
                recordCashMovement = recordCashMovement,
                note = "Installment ${fresh.number}/${fresh.totalCount}" + if (note.isNotBlank()) " · $note" else "",
                receiptPath = receiptPath
            )

            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = System.currentTimeMillis(),
                    entityType = "KARZ_INSTALLMENT",
                    entityId = fresh.id,
                    action = "PAID",
                    amountPaisa = amountPaisa
                )
            )
            LedgerInvariantChecker.verify(dao)
            eventId
        }
    }

    override suspend fun rescheduleInstallment(
        installment: KarzInstallmentEntity,
        newDueDateEpochDay: Long
    ) {
        withContext(Dispatchers.IO) {
            runCatching { LocalDate.ofEpochDay(newDueDateEpochDay) }
                .getOrElse { throw IllegalArgumentException("Invalid installment due date") }
            dbProvider().withTransaction {
                val fresh = dao.getInstallmentById(installment.id) ?: installment
                dao.updateInstallment(
                    fresh.copy(
                        dueDateEpochDay = newDueDateEpochDay,
                        status = InstallmentStatus.RESCHEDULED
                    )
                )
                dao.insertAuditLog(
                    AuditLogEntity(
                        createdAtEpochMs = System.currentTimeMillis(),
                        entityType = "KARZ_INSTALLMENT",
                        entityId = fresh.id,
                        action = "RESCHEDULED"
                    )
                )
            }
        }
    }

    override suspend fun attachReceiptToDebtEvent(eventId: Long, receiptPath: String?) = withContext(Dispatchers.IO) {
        val event = dao.getDebtEventById(eventId) ?: throw IllegalArgumentException("Karz event not found")
        dao.updateDebtEvent(event.copy(receiptPath = receiptPath?.takeIf { it.isNotBlank() }))
    }

    override suspend fun scheduleKarzReminder(
        debtId: Long,
        title: String,
        dateEpochDay: Long
    ): Long = withContext(Dispatchers.IO) {
        require(title.isNotBlank()) { "Reminder title is required" }
        dbProvider().withTransaction {
            val reminderId = dao.insertReminder(
                UserReminderEntity(
                    title = title.trim(),
                    dateEpochDay = dateEpochDay,
                    done = false
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = System.currentTimeMillis(),
                    entityType = "KARZ_REMINDER",
                    entityId = debtId,
                    action = "SCHEDULED"
                )
            )
            reminderId
        }
    }
}
