package com.example.core.finance

import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.SubscriptionPriceLogEntity
import com.example.data.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class SubscriptionAnnualSummary(
    val activeExpenseRuleCount: Int,
    val annualExpenseTotalPaisa: Long,
    val monthlyAveragePaisa: Long,
    val annualIncomeTotalPaisa: Long,
    val nextRenewalTitle: String?,
    val nextRenewalDaysAway: Int?,
    val totalPriceHikeCount: Int,
    val netAnnualHikeImpactPaisa: Long
)

/**
 * Normalizes active recurring rules into annual/monthly commitment figures,
 * finds the soonest renewal countdown, and quantifies cumulative price-hike impact.
 */
object SubscriptionAnalyticsEngine {

    fun annualizedMultiplier(frequency: RecurringFrequency): Int = when (frequency) {
        RecurringFrequency.DAILY -> 365
        RecurringFrequency.WEEKLY -> 52
        RecurringFrequency.MONTHLY -> 12
        RecurringFrequency.YEARLY -> 1
    }

    fun annualizedAmountPaisa(rule: RecurringRuleEntity): Long =
        rule.amountPaisa.coerceAtLeast(0L) * annualizedMultiplier(rule.frequency)

    fun summarize(
        rules: List<RecurringRuleEntity>,
        priceLogs: List<SubscriptionPriceLogEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SubscriptionAnnualSummary {
        val activeRules = rules.filter { it.isActive }
        val activeExpenses = activeRules.filter { it.type == TransactionType.EXPENSE }
        val activeIncomes = activeRules.filter { it.type == TransactionType.INCOME }

        val annualExpense = activeExpenses.sumOf { annualizedAmountPaisa(it) }
        val annualIncome = activeIncomes.sumOf { annualizedAmountPaisa(it) }

        val todayEpochDay = today.toEpochDay()
        val soonest = activeExpenses.minByOrNull { it.nextDueEpochMs }
        val soonestDays = soonest?.let {
            val dueDay = Instant.ofEpochMilli(it.nextDueEpochMs).atZone(zoneId).toLocalDate().toEpochDay()
            (dueDay - todayEpochDay).coerceAtLeast(0L).toInt()
        }

        val ruleMap = rules.associateBy { it.id }
        var hikeCount = 0
        var netAnnualImpact = 0L
        for (log in priceLogs) {
            val delta = log.newAmountPaisa - log.previousAmountPaisa
            if (delta > 0L) hikeCount++
            val rule = ruleMap[log.recurringRuleId]
            if (rule != null && rule.type == TransactionType.EXPENSE) {
                netAnnualImpact += delta * annualizedMultiplier(rule.frequency)
            }
        }

        return SubscriptionAnnualSummary(
            activeExpenseRuleCount = activeExpenses.size,
            annualExpenseTotalPaisa = annualExpense,
            monthlyAveragePaisa = annualExpense / 12L,
            annualIncomeTotalPaisa = annualIncome,
            nextRenewalTitle = soonest?.title,
            nextRenewalDaysAway = soonestDays,
            totalPriceHikeCount = hikeCount,
            netAnnualHikeImpactPaisa = netAnnualImpact
        )
    }
}
