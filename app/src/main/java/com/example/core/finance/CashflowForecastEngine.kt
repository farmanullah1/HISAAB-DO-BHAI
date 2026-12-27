package com.example.core.finance

import com.example.data.model.ContributionStatus
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtStatus
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.PayoutStatus
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class ForecastEventKind {
    RECURRING_INCOME,
    RECURRING_EXPENSE,
    KAMETI_CONTRIBUTION,
    KAMETI_PAYOUT,
    KARZ_RECEIVABLE,
    KARZ_PAYABLE,
    SCENARIO_BONUS,
    SCENARIO_EXPENSE
}

data class ForecastScenarioOptions(
    val delayKametiDays: Int = 0,
    val bonusIncomePaisa: Long = 0L,
    val bonusDayOffset: Int = 15,
    val oneTimeExpensePaisa: Long = 0L,
    val oneTimeExpenseDayOffset: Int = 10
) {
    val isActive: Boolean
        get() = delayKametiDays > 0 || bonusIncomePaisa > 0L || oneTimeExpensePaisa > 0L
}

data class ForecastEvent(
    val date: LocalDate,
    val title: String,
    val amountPaisa: Long,
    val isInflow: Boolean,
    val kind: ForecastEventKind
)

data class ForecastDayPoint(
    val date: LocalDate,
    val projectedBalancePaisa: Long,
    val inflowPaisa: Long,
    val outflowPaisa: Long
)

data class CashflowForecastSnapshot(
    val horizonDays: Int,
    val startingBalancePaisa: Long,
    val reservedPaisa: Long,
    val endingBalancePaisa: Long,
    val totalProjectedInflowPaisa: Long,
    val totalProjectedOutflowPaisa: Long,
    val lowestProjectedBalancePaisa: Long,
    val lowestBalanceDate: LocalDate,
    val hasDeficitRisk: Boolean,
    val points: List<ForecastDayPoint>,
    val events: List<ForecastEvent>
)

/**
 * Pure-Kotlin 30 / 60 / 90-day cashflow runway engine using strictly integer `Long` paisa math.
 */
object CashflowForecastEngine {

    fun forecast(
        startingBalancePaisa: Long,
        reservedPaisa: Long,
        horizonDays: Int,
        recurringRules: List<RecurringRuleEntity>,
        kametiContributions: List<KametiContributionEntity> = emptyList(),
        kametiPayouts: List<KametiPayoutEntity> = emptyList(),
        debts: List<DebtEntity> = emptyList(),
        outstandingByDebtId: Map<Long, Long> = emptyMap(),
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        scenario: ForecastScenarioOptions = ForecastScenarioOptions()
    ): CashflowForecastSnapshot {
        val safeHorizon = horizonDays.coerceIn(7, 180)
        val endDate = today.plusDays(safeHorizon.toLong())
        val events = mutableListOf<ForecastEvent>()

        // 1. Expand active recurring rules
        for (rule in recurringRules) {
            if (!rule.isActive || rule.amountPaisa <= 0L) continue
            if (rule.type != TransactionType.INCOME && rule.type != TransactionType.EXPENSE) continue
            var nextDate = Instant.ofEpochMilli(rule.nextDueEpochMs).atZone(zoneId).toLocalDate()
            if (nextDate.isBefore(today)) nextDate = today
            var guard = 0
            while (!nextDate.isAfter(endDate) && guard < 200) {
                events += ForecastEvent(
                    date = nextDate,
                    title = rule.title,
                    amountPaisa = rule.amountPaisa,
                    isInflow = rule.type == TransactionType.INCOME,
                    kind = if (rule.type == TransactionType.INCOME) {
                        ForecastEventKind.RECURRING_INCOME
                    } else {
                        ForecastEventKind.RECURRING_EXPENSE
                    }
                )
                nextDate = advanceRecurringDate(nextDate, rule.frequency)
                guard++
            }
        }

        // 2. Unpaid Kameti contributions
        for (c in kametiContributions) {
            if (c.status == ContributionStatus.PAID || c.status == ContributionStatus.SKIPPED) continue
            val remaining = (c.expectedPaisa - c.paidPaisa).coerceAtLeast(0L)
            if (remaining <= 0L) continue
            val due = LocalDate.ofEpochDay(c.dueDateEpochDay)
            if (due in today..endDate) {
                events += ForecastEvent(
                    date = due,
                    title = "Kameti #${c.installmentIndex}",
                    amountPaisa = remaining,
                    isInflow = false,
                    kind = ForecastEventKind.KAMETI_CONTRIBUTION
                )
            }
        }

        // 3. Expected Kameti payouts (optionally delayed by what-if scenario)
        val kametiDelay = scenario.delayKametiDays.coerceIn(0, 120).toLong()
        for (p in kametiPayouts) {
            if (p.status == PayoutStatus.RECEIVED) continue
            val expected = p.expectedPaisa ?: continue
            if (expected <= 0L) continue
            val date = LocalDate.ofEpochDay(p.expectedDateEpochDay).plusDays(kametiDelay)
            if (date in today..endDate) {
                events += ForecastEvent(
                    date = date,
                    title = if (kametiDelay > 0L) "Kameti Payout (+${kametiDelay}d)" else "Kameti Payout",
                    amountPaisa = expected,
                    isInflow = true,
                    kind = ForecastEventKind.KAMETI_PAYOUT
                )
            }
        }

        // 3b. Optional one-time bonus inflow for what-if scenario
        if (scenario.bonusIncomePaisa > 0L) {
            val bonusDate = today.plusDays(scenario.bonusDayOffset.coerceIn(0, safeHorizon).toLong())
            events += ForecastEvent(
                date = bonusDate,
                title = "Scenario Bonus Inflow",
                amountPaisa = scenario.bonusIncomePaisa,
                isInflow = true,
                kind = ForecastEventKind.SCENARIO_BONUS
            )
        }

        // 3c. Optional one-time unexpected expense for what-if scenario
        if (scenario.oneTimeExpensePaisa > 0L) {
            val expDate = today.plusDays(scenario.oneTimeExpenseDayOffset.coerceIn(0, safeHorizon).toLong())
            events += ForecastEvent(
                date = expDate,
                title = "Scenario One-Time Expense",
                amountPaisa = scenario.oneTimeExpensePaisa,
                isInflow = false,
                kind = ForecastEventKind.SCENARIO_EXPENSE
            )
        }

        // 4. Open Karz due dates
        for (d in debts) {
            if (d.status == DebtStatus.SETTLED || d.status == DebtStatus.WRITTEN_OFF) continue
            val dueMs = d.dueDateEpochMs ?: continue
            val dueDate = Instant.ofEpochMilli(dueMs).atZone(zoneId).toLocalDate()
            if (dueDate !in today..endDate) continue
            val outstanding = outstandingByDebtId[d.id] ?: d.originalPrincipalPaisa
            if (outstanding <= 0L) continue
            val isInflow = d.direction == DebtDirection.I_GAVE
            events += ForecastEvent(
                date = dueDate,
                title = "${if (isInflow) "Karz in" else "Karz due"}: ${d.personName}",
                amountPaisa = outstanding,
                isInflow = isInflow,
                kind = if (isInflow) ForecastEventKind.KARZ_RECEIVABLE else ForecastEventKind.KARZ_PAYABLE
            )
        }

        val sortedEvents = events.sortedWith(compareBy<ForecastEvent> { it.date }.thenBy { it.title })
        val byDate = sortedEvents.groupBy { it.date }

        var running = (startingBalancePaisa - reservedPaisa.coerceAtLeast(0L))
        var totalIn = 0L
        var totalOut = 0L
        var lowestBal = running
        var lowestDate = today
        val points = mutableListOf<ForecastDayPoint>()

        for (offset in 0..safeHorizon) {
            val date = today.plusDays(offset.toLong())
            val dayEvents = byDate[date].orEmpty()
            var dayIn = 0L
            var dayOut = 0L
            for (ev in dayEvents) {
                if (ev.isInflow) {
                    dayIn += ev.amountPaisa
                } else {
                    dayOut += ev.amountPaisa
                }
            }
            totalIn += dayIn
            totalOut += dayOut
            running = running + dayIn - dayOut
            if (running < lowestBal) {
                lowestBal = running
                lowestDate = date
            }
            points += ForecastDayPoint(
                date = date,
                projectedBalancePaisa = running,
                inflowPaisa = dayIn,
                outflowPaisa = dayOut
            )
        }

        return CashflowForecastSnapshot(
            horizonDays = safeHorizon,
            startingBalancePaisa = startingBalancePaisa,
            reservedPaisa = reservedPaisa.coerceAtLeast(0L),
            endingBalancePaisa = running,
            totalProjectedInflowPaisa = totalIn,
            totalProjectedOutflowPaisa = totalOut,
            lowestProjectedBalancePaisa = lowestBal,
            lowestBalanceDate = lowestDate,
            hasDeficitRisk = lowestBal < 0L,
            points = points,
            events = sortedEvents
        )
    }

    private fun advanceRecurringDate(date: LocalDate, frequency: RecurringFrequency): LocalDate = when (frequency) {
        RecurringFrequency.DAILY -> date.plusDays(1)
        RecurringFrequency.WEEKLY -> date.plusWeeks(1)
        RecurringFrequency.MONTHLY -> date.plusMonths(1)
        RecurringFrequency.YEARLY -> date.plusYears(1)
    }
}
