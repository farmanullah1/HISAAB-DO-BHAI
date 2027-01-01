package com.example.core.finance

import com.example.data.model.BudgetProgressItem
import java.time.LocalDate
import java.time.YearMonth

enum class BudgetAlertStatus {
    ON_TRACK,
    APPROACHING, // >= 80% spent
    EXCEEDED     // >= 100% spent
}

data class BudgetAlertItem(
    val budget: BudgetProgressItem,
    val ratio: Float,
    val remainingPaisa: Long,
    val status: BudgetAlertStatus
)

data class BudgetPaceSummary(
    val totalLimitPaisa: Long,
    val totalSpentPaisa: Long,
    val totalRemainingPaisa: Long,
    val daysRemainingInMonth: Int,
    val dailySafeToSpendPaisa: Long,
    val overallStatus: BudgetAlertStatus,
    val alerts: List<BudgetAlertItem>
) {
    val exceededCount: Int get() = alerts.count { it.status == BudgetAlertStatus.EXCEEDED }
    val approachingCount: Int get() = alerts.count { it.status == BudgetAlertStatus.APPROACHING }
}

object BudgetPaceCalculator {

    fun calculate(
        budgets: List<BudgetProgressItem>,
        today: LocalDate = LocalDate.now(),
        approachingThresholdPct: Int = 80
    ): BudgetPaceSummary {
        val approachingRatio = approachingThresholdPct.coerceIn(50, 95) / 100f
        val daysInMonth = YearMonth.of(today.year, today.month).lengthOfMonth()
        val daysRemaining = (daysInMonth - today.dayOfMonth + 1).coerceAtLeast(1)

        val totalLimit = budgets.sumOf { it.limitPaisa }
        val totalSpent = budgets.sumOf { it.spentPaisa }
        val totalRemaining = (totalLimit - totalSpent).coerceAtLeast(0L)
        val dailySafe = if (totalLimit > 0L) totalRemaining / daysRemaining else 0L

        val alerts = budgets.map { item ->
            val ratio = if (item.limitPaisa > 0L) {
                item.spentPaisa.toFloat() / item.limitPaisa.toFloat()
            } else 0f
            val status = when {
                ratio >= 1.0f -> BudgetAlertStatus.EXCEEDED
                ratio >= approachingRatio -> BudgetAlertStatus.APPROACHING
                else -> BudgetAlertStatus.ON_TRACK
            }
            BudgetAlertItem(
                budget = item,
                ratio = ratio,
                remainingPaisa = item.limitPaisa - item.spentPaisa,
                status = status
            )
        }.sortedByDescending { it.ratio }

        val overallRatio = if (totalLimit > 0L) totalSpent.toFloat() / totalLimit.toFloat() else 0f
        val overallStatus = when {
            overallRatio >= 1.0f -> BudgetAlertStatus.EXCEEDED
            overallRatio >= approachingRatio -> BudgetAlertStatus.APPROACHING
            else -> BudgetAlertStatus.ON_TRACK
        }

        return BudgetPaceSummary(
            totalLimitPaisa = totalLimit,
            totalSpentPaisa = totalSpent,
            totalRemainingPaisa = totalRemaining,
            daysRemainingInMonth = daysRemaining,
            dailySafeToSpendPaisa = dailySafe,
            overallStatus = overallStatus,
            alerts = alerts
        )
    }
}
