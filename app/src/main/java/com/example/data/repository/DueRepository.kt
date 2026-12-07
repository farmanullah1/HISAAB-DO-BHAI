package com.example.data.repository

import com.example.core.dues.DueItem
import com.example.core.dues.DueKind
import com.example.core.dues.DueStatus
import com.example.data.database.HisaabDao
import com.example.data.model.ContributionStatus
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.InstallmentStatus
import com.example.data.model.KametiStatus
import com.example.data.model.PayoutStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DueRepository(
    private val dao: HisaabDao
) {

    fun observeRange(fromDay: Long, toDay: Long): Flow<List<DueItem>> {
        val zone = ZoneId.systemDefault()
        val todayEpochDay = LocalDate.now(zone).toEpochDay()

        return combine(
            dao.getAllDebtsFlow(),
            dao.getAllDebtEventsFlow(),
            dao.getAllInstallmentsFlow(),
            dao.getPendingOccurrencesFlow(),
            dao.getAllRecurringRulesFlow(),
            dao.getRemindersDueBetweenFlow(fromDay, toDay),
            dao.getActiveKametisFlow(),
            dao.getAllKametiContributionsFlow(),
            dao.getAllKametiPayoutsFlow()
        ) { args ->
            @Suppress("UNCHECKED_CAST")
            val debts = args[0] as List<com.example.data.model.DebtEntity>
            @Suppress("UNCHECKED_CAST")
            val debtEvents = args[1] as List<com.example.data.model.DebtEventEntity>
            @Suppress("UNCHECKED_CAST")
            val allInstallments = args[2] as List<com.example.data.model.KarzInstallmentEntity>
            @Suppress("UNCHECKED_CAST")
            val occurrences = args[3] as List<com.example.data.model.RecurringOccurrenceEntity>
            @Suppress("UNCHECKED_CAST")
            val rules = args[4] as List<com.example.data.model.RecurringRuleEntity>
            @Suppress("UNCHECKED_CAST")
            val reminders = args[5] as List<com.example.data.model.UserReminderEntity>
            @Suppress("UNCHECKED_CAST")
            val activeKametis = args[6] as List<com.example.data.model.KametiEntity>
            @Suppress("UNCHECKED_CAST")
            val kametiContribs = args[7] as List<com.example.data.model.KametiContributionEntity>
            @Suppress("UNCHECKED_CAST")
            val kametiPayouts = args[8] as List<com.example.data.model.KametiPayoutEntity>

            val items = mutableListOf<DueItem>()
            val ruleMap = rules.associateBy { it.id }
            val debtMap = debts.associateBy { it.id }
            val eventsByDebt = debtEvents.groupBy { it.debtId }
            val activeKametiMap = activeKametis.filter { it.status == KametiStatus.ACTIVE }.associateBy { it.id }

            fun isOpenDebt(status: DebtStatus): Boolean =
                status == DebtStatus.ACTIVE || status == DebtStatus.PARTIALLY_PAID

            fun computeOutstandingPaisa(debt: com.example.data.model.DebtEntity): Long {
                val events = eventsByDebt[debt.id].orEmpty()
                val advances = events.filter { it.type == com.example.data.model.DebtEventType.ADDITIONAL_ADVANCE }.sumOf { it.amountPaisa }
                val repaid = events.filter { it.type == com.example.data.model.DebtEventType.REPAYMENT }.sumOf { it.amountPaisa }
                val adjustments = events.filter { it.type == com.example.data.model.DebtEventType.ADJUSTMENT }.sumOf { it.amountPaisa }
                return (debt.originalPrincipalPaisa + advances - repaid + adjustments).coerceAtLeast(0L)
            }

            // 1. Debts with due date in range (exclude any debt that has an installment schedule anywhere)
            val debtIdsWithInstallments = allInstallments.map { it.debtId }.toSet()
            for (debt in debts) {
                if (isOpenDebt(debt.status) && debt.dueDateEpochMs != null) {
                    val debtDay = epochMsToLocalEpochDay(debt.dueDateEpochMs, zone)
                    if (debtDay in fromDay..toDay && !debtIdsWithInstallments.contains(debt.id)) {
                        val outstanding = computeOutstandingPaisa(debt)
                        if (debt.kind == DebtKind.MONEY && outstanding <= 0L) continue
                        val kind = if (debt.direction == DebtDirection.I_GAVE) {
                            DueKind.KARZ_OWES_YOU
                        } else {
                            DueKind.KARZ_YOU_OWE
                        }
                        val status = if (debtDay < todayEpochDay) DueStatus.OVERDUE else DueStatus.PENDING
                        val amount = if (debt.kind == DebtKind.MONEY) outstanding else null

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

            // 2. Karz Installments (respect parent debt direction and active/partially-paid status)
            for (inst in allInstallments) {
                if (inst.dueDateEpochDay !in fromDay..toDay) continue
                val parentDebt = debtMap[inst.debtId]
                if (parentDebt != null && !isOpenDebt(parentDebt.status)) continue
                if (inst.paidPaisa < inst.scheduledPaisa && inst.status != InstallmentStatus.PAID) {
                    val remaining = inst.scheduledPaisa - inst.paidPaisa
                    val status = if (inst.dueDateEpochDay < todayEpochDay) DueStatus.OVERDUE else DueStatus.PENDING
                    val kind = if (parentDebt?.direction == DebtDirection.I_TOOK) {
                        DueKind.KARZ_YOU_OWE
                    } else {
                        DueKind.KARZ_OWES_YOU
                    }
                    val title = parentDebt?.personName?.takeIf { it.isNotBlank() }?.let { person ->
                        "$person · Installment #${inst.number}"
                    } ?: "Installment #${inst.number}"
                    items.add(
                        DueItem(
                            kind = kind,
                            sourceId = inst.id,
                            sourceType = "KARZ_INSTALLMENT",
                            title = title,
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
                val occDay = epochMsToLocalEpochDay(occ.occurrenceDateEpochMs, zone)
                if (rule != null && rule.isActive && occDay in fromDay..toDay) {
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

            // 5. Kameti contributions (pending/partial/missed) & expected payouts
            for (contrib in kametiContribs) {
                if (contrib.dueDateEpochDay !in fromDay..toDay) continue
                val kameti = activeKametiMap[contrib.kametiId] ?: continue
                if (contrib.status == ContributionStatus.PENDING ||
                    contrib.status == ContributionStatus.PARTIAL ||
                    contrib.status == ContributionStatus.MISSED
                ) {
                    val remaining = (contrib.expectedPaisa - contrib.paidPaisa).coerceAtLeast(0L)
                    if (remaining <= 0L) continue
                    val status = if (contrib.dueDateEpochDay < todayEpochDay || contrib.status == ContributionStatus.MISSED) {
                        DueStatus.OVERDUE
                    } else {
                        DueStatus.PENDING
                    }
                    items.add(
                        DueItem(
                            kind = DueKind.KAMETI_CONTRIBUTION,
                            sourceId = contrib.id,
                            sourceType = "KAMETI_CONTRIBUTION",
                            title = "${kameti.name} · Installment #${contrib.installmentIndex}",
                            subtitle = "Committee contribution",
                            dateEpochDay = contrib.dueDateEpochDay,
                            amountPaisa = remaining,
                            status = status
                        )
                    )
                }
            }

            for (payout in kametiPayouts) {
                if (payout.expectedDateEpochDay !in fromDay..toDay) continue
                val kameti = activeKametiMap[payout.kametiId] ?: continue
                if (payout.status == PayoutStatus.EXPECTED) {
                    items.add(
                        DueItem(
                            kind = DueKind.KAMETI_PAYOUT,
                            sourceId = payout.id,
                            sourceType = "KAMETI_PAYOUT",
                            title = "${kameti.name} · Payout Turn #${kameti.myPayoutInstallment}",
                            subtitle = "Expected committee payout",
                            dateEpochDay = payout.expectedDateEpochDay,
                            amountPaisa = payout.expectedPaisa,
                            status = if (payout.expectedDateEpochDay < todayEpochDay) DueStatus.OVERDUE else DueStatus.PENDING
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

    companion object {
        internal fun epochMsToLocalEpochDay(
            epochMs: Long,
            zone: ZoneId = ZoneId.systemDefault()
        ): Long = runCatching {
            Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate().toEpochDay()
        }.getOrElse {
            LocalDate.now(zone).toEpochDay()
        }
    }
}
