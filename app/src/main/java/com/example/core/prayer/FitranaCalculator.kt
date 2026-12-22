package com.example.core.prayer

import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.QadaPrayerType
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

object FitranaCalculator {
    /**
     * Exact integer multiplication: household headcount * per-person rate in paisa.
     */
    fun totalFitranaPaisa(headcount: Int, ratePerPersonPaisa: Long): Long {
        val safeCount = headcount.coerceAtLeast(1).toLong()
        val safeRate = ratePerPersonPaisa.coerceAtLeast(0L)
        return Math.multiplyExact(safeCount, safeRate)
    }

    /**
     * Estimates days until next 1st Ramadan (Hijri month 9) using the offline Hijri calendar.
     * Returns 0 if currently inside Ramadan.
     */
    fun daysUntilRamadan(today: LocalDate = LocalDate.now(), offsetDays: Int = 0): Int {
        val adjusted = today.plusDays(offsetDays.coerceIn(-2, 2).toLong())
        val todayHijri = HijrahDate.from(adjusted)
        if (todayHijri.get(ChronoField.MONTH_OF_YEAR) == 9) return 0
        for (offset in 1..366) {
            val probe = HijrahDate.from(adjusted.plusDays(offset.toLong()))
            if (probe.get(ChronoField.MONTH_OF_YEAR) == 9 && probe.get(ChronoField.DAY_OF_MONTH) == 1) {
                return offset
            }
        }
        return 354
    }

    fun isRamadan(today: LocalDate = LocalDate.now(), offsetDays: Int = 0): Boolean =
        HijrahDate.from(today.plusDays(offsetDays.coerceIn(-2, 2).toLong()))
            .get(ChronoField.MONTH_OF_YEAR) == 9

    /**
     * Aggregates signed Qada log rows into current owed counts per prayer (clamped >= 0).
     */
    fun aggregateQadaCounts(logs: List<QadaPrayerLogEntity>): Map<QadaPrayerType, Int> {
        val totals = QadaPrayerType.entries.associateWith { 0 }.toMutableMap()
        for (entry in logs) {
            val type = QadaPrayerType.fromNameOrNull(entry.prayer) ?: continue
            totals[type] = (totals[type] ?: 0) + entry.delta
        }
        return totals.mapValues { (_, v) -> v.coerceAtLeast(0) }
    }
}
