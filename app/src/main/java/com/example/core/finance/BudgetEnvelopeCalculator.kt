package com.example.core.finance

import com.example.data.model.CategoryBudgetEntity
import java.time.YearMonth
import java.time.format.DateTimeFormatter

data class ResolvedBudgetEnvelope(
    val categoryId: Long,
    val monthKey: String,
    val baseLimitPaisa: Long,
    val carryoverPaisa: Long,
    val effectiveLimitPaisa: Long,
    val rolloverEnabled: Boolean,
    val isMonthOverride: Boolean
)

/**
 * Pure integer-paisa calculator for monthly category budget envelopes and unused-balance rollover.
 */
object BudgetEnvelopeCalculator {

    private val monthKeyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM")

    fun monthKey(yearMonth: YearMonth = YearMonth.now()): String =
        yearMonth.format(monthKeyFormatter)

    fun previousMonthKey(monthKey: String): String? = runCatching {
        YearMonth.parse(monthKey, monthKeyFormatter).minusMonths(1).format(monthKeyFormatter)
    }.getOrNull()

    /**
     * Resolves the effective envelope cap for [categoryId] in [targetMonthKey].
     * A month-specific row overrides the default `"*"` row.
     */
    fun resolveEnvelope(
        categoryId: Long,
        fallbackCategoryLimitPaisa: Long?,
        budgets: List<CategoryBudgetEntity>,
        targetMonthKey: String = monthKey()
    ): ResolvedBudgetEnvelope? {
        val monthOverride = budgets.firstOrNull {
            it.categoryId == categoryId && it.monthKey == targetMonthKey
        }
        val defaultRule = budgets.firstOrNull {
            it.categoryId == categoryId && it.monthKey == "*"
        }
        val source = monthOverride ?: defaultRule
        val baseLimit = source?.limitPaisa ?: fallbackCategoryLimitPaisa ?: return null
        if (baseLimit <= 0L) return null

        val rollover = monthOverride?.rolloverEnabled ?: defaultRule?.rolloverEnabled ?: false
        val carryover = if (rollover) (monthOverride?.carryoverPaisa ?: 0L) else 0L
        val effective = (baseLimit + carryover).coerceAtLeast(0L)

        return ResolvedBudgetEnvelope(
            categoryId = categoryId,
            monthKey = targetMonthKey,
            baseLimitPaisa = baseLimit,
            carryoverPaisa = carryover,
            effectiveLimitPaisa = effective,
            rolloverEnabled = rollover,
            isMonthOverride = monthOverride != null
        )
    }

    /**
     * Computes unused paisa rolling from the previous month into the current month.
     * Overspend never produces negative carryover if [allowNegativeCarryover] is false.
     */
    fun computeRolloverCarryover(
        previousEffectiveLimitPaisa: Long,
        previousSpentPaisa: Long,
        rolloverEnabled: Boolean,
        allowNegativeCarryover: Boolean = false
    ): Long {
        if (!rolloverEnabled || previousEffectiveLimitPaisa <= 0L) return 0L
        val remaining = previousEffectiveLimitPaisa - previousSpentPaisa
        return if (allowNegativeCarryover) remaining else remaining.coerceAtLeast(0L)
    }
}
