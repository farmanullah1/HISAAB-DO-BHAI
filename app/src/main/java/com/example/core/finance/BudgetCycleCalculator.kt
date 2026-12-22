package com.example.core.finance

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BudgetCycleWindow(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val cycleKey: String,
    val label: String
)

/**
 * Computes monthly budget & hero windows starting on a user-chosen salary day (`1..28`).
 * Day `1` matches standard calendar months exactly.
 */
object BudgetCycleCalculator {

    val PRESET_START_DAYS: List<Int> = listOf(1, 5, 10, 15, 20, 25, 28)

    fun clampStartDay(day: Int): Int = day.coerceIn(1, 28)

    fun currentCycle(
        today: LocalDate = LocalDate.now(),
        startDayOfMonth: Int = 1,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): BudgetCycleWindow {
        val startDay = clampStartDay(startDayOfMonth)
        val cycleStart = if (startDay == 1) {
            today.withDayOfMonth(1)
        } else if (today.dayOfMonth >= startDay) {
            today.withDayOfMonth(startDay)
        } else {
            today.minusMonths(1).let { prev ->
                prev.withDayOfMonth(startDay.coerceAtMost(prev.lengthOfMonth()))
            }
        }
        val nextStart = if (startDay == 1) {
            cycleStart.plusMonths(1).withDayOfMonth(1)
        } else {
            cycleStart.plusMonths(1).let { next ->
                next.withDayOfMonth(startDay.coerceAtMost(next.lengthOfMonth()))
            }
        }
        val cycleEnd = nextStart.minusDays(1)
        val startMs = cycleStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = nextStart.atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)
        val label = if (startDay == 1) {
            cycleStart.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
        } else {
            "${cycleStart.format(fmt)} – ${cycleEnd.format(fmt)}"
        }
        val key = YearMonth.from(cycleStart).toString() + if (startDay == 1) "" else "-d$startDay"
        return BudgetCycleWindow(
            startDate = cycleStart,
            endDate = cycleEnd,
            startEpochMs = startMs,
            endEpochMs = endMs,
            cycleKey = key,
            label = label
        )
    }

    fun windowForEpochMs(
        epochMs: Long,
        startDayOfMonth: Int = 1,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): BudgetCycleWindow {
        val date = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()
        return currentCycle(today = date, startDayOfMonth = startDayOfMonth, zoneId = zoneId)
    }

    fun daysRemainingInCycle(
        today: LocalDate = LocalDate.now(),
        startDayOfMonth: Int = 1
    ): Int {
        val window = currentCycle(today = today, startDayOfMonth = startDayOfMonth)
        return (window.endDate.toEpochDay() - today.toEpochDay() + 1L).toInt().coerceAtLeast(1)
    }
}
