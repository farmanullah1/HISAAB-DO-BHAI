package com.example.data.repository

import com.example.core.dues.DueItem
import com.example.core.dues.DueKind
import com.example.core.dues.DueStatus
import com.example.data.database.HisaabDao
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate

class DueRepository(
    private val dao: HisaabDao
) {

    fun observeRange(fromDay: Long, toDay: Long): Flow<List<DueItem>> {
        val todayEpochDay = LocalDate.now().toEpochDay()

        return combine(
            dao.getAllDebtsFlow(),
            dao.getInstallmentsDueBetweenFlow(fromDay, toDay),
            dao.getPendingOccurrencesFlow(),
            dao.getAllRecurringRulesFlow(),
            dao.getRemindersDueBetweenFlow(fromDay, toDay)
        ) { debts, installments, occurrences, rules, reminders ->
            val items = mutableListOf<DueItem>()
            val ruleMap = rules.associateBy { it.id }

            // 1. Debts with due date in range (skip debts that have installments)
            val debtIdsWithInstallments = installments.map { it.debtId }.toSet()
            for (debt in debts) {
                if (debt.status == DebtStatus.ACTIVE && debt.dueDateEpochMs != null) {
                    val debtDay = debt.dueDateEpochMs / 86_400_000L
                    if (debtDay in fromDay..toDay && !debtIdsWithInstallments.contains(debt.id)) {
                        val kind = if (debt.direction == DebtDirection.I_GAVE) {
                            DueKind.KARZ_OWES_YOU
                        } else {
                            DueKind.KARZ_YOU_OWE
                        }
                        val status = if (debtDay < todayEpochDay) DueStatus.OVERDUE else DueStatus.PENDING
                        val amount = if (debt.kind == DebtKind.MONEY) debt.originalPrincipalPaisa else null

                        items.add(
                            DueItem(
                                kind = kind,
                                sourceId = debt.id,
                                sourceType = "DEBT",
                                title = debt.personName,
                                subtitle = debt.description.ifBlank { "Karz due" },
                                dateEpochDay = debtDay,
                                amountPaisa = amount,
                                status = status
                            )
                        )
                    }
                }
            }

            // 2. Karz Installments
            for (inst in installments) {
                if (inst.paidPaisa < inst.scheduledPaisa && inst.status != com.example.data.model.InstallmentStatus.PAID) {
                    val remaining = inst.scheduledPaisa - inst.paidPaisa
                    val status = if (inst.dueDateEpochDay < todayEpochDay) DueStatus.OVERDUE else DueStatus.PENDING
                    items.add(
                        DueItem(
                            kind = DueKind.KARZ_OWES_YOU, // default or matched from debt
                            sourceId = inst.id,
                            sourceType = "KARZ_INSTALLMENT",
                            title = "Installment #${inst.number}",
                            subtitle = inst.note.ifBlank { null },
                            dateEpochDay = inst.dueDateEpochDay,
                            amountPaisa = remaining,
                            status = status
                        )
                    )
                }
            }

            // 3. Recurring Occurrences (bills)
            for (occ in occurrences) {
                val rule = ruleMap[occ.ruleId]
                val occDay = occ.occurrenceDateEpochMs / 86_400_000L
                if (rule != null && occDay in fromDay..toDay) {
                    val status = if (occDay < todayEpochDay) DueStatus.OVERDUE else DueStatus.PENDING
                    items.add(
                        DueItem(
                            kind = DueKind.BILL,
                            sourceId = occ.id,
                            sourceType = "RECURRING_OCCURRENCE",
                            title = rule.title,
                            subtitle = "Recurring bill",
                            dateEpochDay = occDay,
                            amountPaisa = rule.amountPaisa,
                            status = status
                        )
                    )
                }
            }

            // 4. User reminders
            for (rem in reminders) {
                if (!rem.done) {
                    val status = if (rem.dateEpochDay < todayEpochDay) DueStatus.OVERDUE else DueStatus.PENDING
                    items.add(
                        DueItem(
                            kind = DueKind.REMINDER,
                            sourceId = rem.id,
                            sourceType = "USER_REMINDER",
                            title = rem.title,
                            subtitle = null,
                            dateEpochDay = rem.dateEpochDay,
                            amountPaisa = null,
                            status = status
                        )
                    )
                }
            }

            items.sortedWith(compareBy({ it.dateEpochDay }, { it.status == DueStatus.OVERDUE }))
        }.flowOn(Dispatchers.IO)
    }

    suspend fun upcomingOnce(
        fromDay: Long,
        toDay: Long,
        includeOverdue: Boolean = true,
        limit: Int = 50
    ): List<DueItem> {
        val todayEpochDay = LocalDate.now().toEpochDay()
        val queryFrom = if (includeOverdue) minOf(fromDay, todayEpochDay - 365) else fromDay
        val all = observeRange(queryFrom, toDay).first()
        val filtered = if (includeOverdue) {
            all
        } else {
            all.filter { it.dateEpochDay >= todayEpochDay }
        }
        return filtered.take(limit)
    }
}
