package com.example.core.finance

import com.example.data.model.PaydayRuleEntity
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure evaluator returning active payday rules that are due for the current month
 * and have neither been executed nor snoozed for that month.
 */
object PaydayDueEvaluator {

    fun currentMonthKey(today: LocalDate = LocalDate.now()): String =
        YearMonth.from(today).toString()

    fun dueRules(
        rules: List<PaydayRuleEntity>,
        snoozedKeys: Set<String>,
        activeLedgerId: Long? = null,
        today: LocalDate = LocalDate.now()
    ): List<PaydayRuleEntity> {
        val monthKey = currentMonthKey(today)
        val lastDayOfMonth = today.lengthOfMonth()
        return rules
            .filter { rule ->
                if (!rule.isActive) return@filter false
                if (activeLedgerId != null && rule.ledgerId != activeLedgerId) return@filter false
                if (rule.lastExecutedMonthKey == monthKey) return@filter false
                if ("${rule.id}:$monthKey" in snoozedKeys) return@filter false
                val effectiveDay = rule.paydayDayOfMonth.coerceIn(1, lastDayOfMonth)
                today.dayOfMonth >= effectiveDay
            }
            .sortedBy { it.paydayDayOfMonth }
    }
}
