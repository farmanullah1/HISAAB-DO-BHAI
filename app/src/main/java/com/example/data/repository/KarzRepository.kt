package com.example.data.repository

import com.example.data.database.HisaabDao
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtWithDetails
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.KarzSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class KarzRepository(
    private val dao: HisaabDao
) {
    fun observeDebts(): Flow<List<DebtEntity>> =
        dao.getAllDebtsFlow().distinctUntilChanged()

    fun observeDebtsWithDetails(): Flow<List<DebtWithDetails>> = combine(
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
    }.distinctUntilChanged()

    fun observeKarzSummary(): Flow<KarzSummary> = observeDebtsWithDetails().map { debtsWithDetails ->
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
    }.distinctUntilChanged()

    fun observeDebtDetails(debtId: Long): Flow<DebtWithDetails?> = combine(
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
    }.distinctUntilChanged()

    fun observeInstallmentsForDebt(debtId: Long): Flow<List<KarzInstallmentEntity>> =
        dao.getInstallmentsForDebtFlow(debtId).distinctUntilChanged()

    suspend fun insertDebt(debt: DebtEntity): Long = dao.insertDebt(debt)

    suspend fun updateDebt(debt: DebtEntity) = dao.updateDebt(debt)

    suspend fun insertDebtEvent(event: DebtEventEntity): Long = dao.insertDebtEvent(event)

    suspend fun insertInstallments(installments: List<KarzInstallmentEntity>) =
        dao.insertInstallments(installments)

    suspend fun updateInstallment(installment: KarzInstallmentEntity) =
        dao.updateInstallment(installment)
}
