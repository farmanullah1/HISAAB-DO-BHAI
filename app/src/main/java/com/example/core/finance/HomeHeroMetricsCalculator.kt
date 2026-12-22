package com.example.core.finance

import com.example.data.model.MonthlySummary
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import java.time.LocalDate
import java.time.ZoneId

enum class HeroDateWindow(val shortLabel: String, val accessibleLabel: String) {
    CALENDAR_MONTH("This Month", "this month"),
    ROLLING_30_DAYS("Last 30 Days", "in the last 30 days")
}

data class DateRange(
    val startInclusiveEpochMs: Long,
    val endExclusiveEpochMs: Long
) {
    fun contains(epochMs: Long): Boolean =
        epochMs >= startInclusiveEpochMs && epochMs < endExclusiveEpochMs
}

object HomeHeroMetricsCalculator {

    fun computeDateRange(
        window: HeroDateWindow,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DateRange {
        val endExclusive = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val startInclusive = when (window) {
            HeroDateWindow.CALENDAR_MONTH ->
                today.withDayOfMonth(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            HeroDateWindow.ROLLING_30_DAYS ->
                today.minusDays(29).atStartOfDay(zoneId).toInstant().toEpochMilli()
        }
        return DateRange(startInclusiveEpochMs = startInclusive, endExclusiveEpochMs = endExclusive)
    }

    fun computeFlowSummary(
        transactions: List<TransactionItem>,
        window: HeroDateWindow,
        accountId: Long? = null,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MonthlySummary {
        val range = computeDateRange(window = window, today = today, zoneId = zoneId)
        var income = 0L
        var expense = 0L
        for (item in transactions) {
            val tx = item.transaction
            if (tx.voidedAtEpochMs != null) continue
            if (!range.contains(tx.dateEpochMs)) continue
            when {
                tx.type == TransactionType.INCOME && (accountId == null || tx.toAccountId == accountId) ->
                    income += tx.amountPaisa
                tx.type == TransactionType.EXPENSE && (accountId == null || tx.fromAccountId == accountId) ->
                    expense += tx.amountPaisa
            }
        }
        return MonthlySummary(incomePaisa = income, expensePaisa = expense)
    }

    fun computeReservedTotalPaisa(
        reservedAmounts: List<com.example.data.model.ReservedAmountEntity>,
        accountId: Long? = null
    ): Long = reservedAmounts.sumOf { item ->
        when {
            !item.isActive -> 0L
            accountId == null -> item.amountPaisa
            item.accountId == null || item.accountId == accountId -> item.amountPaisa
            else -> 0L
        }
    }

    fun computeAvailableAfterReservedPaisa(
        currentBalancePaisa: Long,
        reservedAmounts: List<com.example.data.model.ReservedAmountEntity>,
        accountId: Long? = null
    ): Long {
        val scopedReserved = computeReservedTotalPaisa(reservedAmounts, accountId)
        return (currentBalancePaisa - scopedReserved).coerceAtLeast(0L)
    }
}
