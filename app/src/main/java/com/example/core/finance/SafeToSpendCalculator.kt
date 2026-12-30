package com.example.core.finance

import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max

enum class SafeToSpendStatus {
    HEALTHY,
    TIGHT,
    OVER_PACE
}

data class SafeToSpendBreakdown(
    val availableBalancePaisa: Long,
    val reservedPaisa: Long,
    val upcomingBillsPaisa: Long,
    val bufferPaisa: Long,
    val bufferPercent: Int,
    val spendablePoolPaisa: Long,
    val dailyAllowancePaisa: Long,
    val daysRemainingInCycle: Int,
    val cycleEndEpochDay: Long,
    val includeUpcomingBills: Boolean,
    val status: SafeToSpendStatus
)

/**
 * Pure integer-paisa daily allowance engine honoring the user's salary-day cycle,
 * active wallet-scoped reserves, upcoming recurring expenses, and chosen safety cushion.
 * Uses floor division so the daily suggestion never encourages overspending.
 */
object SafeToSpendCalculator {

    fun calculate(
        currentBalancePaisa: Long,
        reservedPaisa: Long,
        activeRecurringRules: List<RecurringRuleEntity>,
        cycleStartDay: Int,
        includeUpcomingBills: Boolean = true,
        bufferPercent: Int = 10,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SafeToSpendBreakdown {
        val window = BudgetCycleCalculator.currentCycle(
            today = today,
            startDayOfMonth = cycleStartDay.coerceIn(1, 28),
            zoneId = zoneId
        )
        val cycleEndDate = window.endDate
        val daysRemaining = (cycleEndDate.toEpochDay() - today.toEpochDay() + 1L)
            .coerceAtLeast(1L)
            .toInt()

        val cycleEndMs = cycleEndDate.plusDays(1)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli() - 1L
        val todayStartMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()

        val upcomingBillsPaisa = if (includeUpcomingBills) {
            activeRecurringRules
                .asSequence()
                .filter { it.isActive && it.type == TransactionType.EXPENSE }
                .filter { rule -> rule.nextDueEpochMs in todayStartMs..cycleEndMs }
                .sumOf { it.amountPaisa.coerceAtLeast(0L) }
        } else {
            0L
        }

        val safeReserved = reservedPaisa.coerceAtLeast(0L)
        val afterReserves = currentBalancePaisa - safeReserved
        val afterBills = afterReserves - upcomingBillsPaisa
        val safeBufferPct = bufferPercent.coerceIn(0, 50)
        val bufferPaisa = if (afterBills > 0L) {
            (afterBills * safeBufferPct) / 100L
        } else {
            0L
        }
        val poolPaisa = afterBills - bufferPaisa
        val dailyAllowancePaisa = if (poolPaisa > 0L) {
            poolPaisa / daysRemaining
        } else {
            0L
        }

        val status = when {
            poolPaisa <= 0L -> SafeToSpendStatus.OVER_PACE
            dailyAllowancePaisa < 50_000L -> SafeToSpendStatus.TIGHT // < Rs 500/day
            else -> SafeToSpendStatus.HEALTHY
        }

        return SafeToSpendBreakdown(
            availableBalancePaisa = max(0L, afterReserves),
            reservedPaisa = safeReserved,
            upcomingBillsPaisa = upcomingBillsPaisa,
            bufferPaisa = bufferPaisa,
            bufferPercent = safeBufferPct,
            spendablePoolPaisa = poolPaisa,
            dailyAllowancePaisa = dailyAllowancePaisa,
            daysRemainingInCycle = daysRemaining,
            cycleEndEpochDay = cycleEndDate.toEpochDay(),
            includeUpcomingBills = includeUpcomingBills,
            status = status
        )
    }

    /** Convenience helper computing next due epoch day from millis. */
    fun dueEpochDay(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().toEpochDay()
}
