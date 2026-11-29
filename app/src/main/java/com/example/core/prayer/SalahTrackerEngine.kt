package com.example.core.prayer

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class SalahDayStatus(
    val date: LocalDate,
    val completedCount: Int,
    val isComplete: Boolean,
    val isToday: Boolean
)

data class SalahTrackerSummary(
    val todayCompleted: Set<Prayer>,
    val todayCount: Int,
    val totalDailyPrayers: Int,
    val currentStreakDays: Int,
    val last7Days: List<SalahDayStatus>
)

object SalahTrackerEngine {

    const val KEY_PREFIX: String = "prayer.salah.log."

    val DAILY_PRAYERS: List<Prayer> = listOf(
        Prayer.FAJR,
        Prayer.DHUHR,
        Prayer.ASR,
        Prayer.MAGHRIB,
        Prayer.ISHA
    )

    private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun keyForDate(date: LocalDate): String = KEY_PREFIX + date.format(DATE_FMT)

    fun displayLabel(prayer: Prayer, date: LocalDate): String = when {
        prayer == Prayer.DHUHR && date.dayOfWeek == DayOfWeek.FRIDAY -> "Jumuah"
        else -> prayer.name.lowercase().replaceFirstChar { it.uppercase() }
    }

    fun parseCompleted(raw: String?): Set<Prayer> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',')
            .mapNotNull { token ->
                val clean = token.trim()
                DAILY_PRAYERS.firstOrNull { it.name.equals(clean, ignoreCase = true) }
            }
            .toSet()
    }

    fun encodeCompleted(prayers: Set<Prayer>): String =
        DAILY_PRAYERS.filter { it in prayers }.joinToString(",") { it.name }

    fun toggle(raw: String?, prayer: Prayer): String {
        val current = parseCompleted(raw).toMutableSet()
        if (!current.add(prayer)) {
            current.remove(prayer)
        }
        return encodeCompleted(current)
    }

    fun buildSummary(
        logsByKey: Map<String, String>,
        today: LocalDate = LocalDate.now()
    ): SalahTrackerSummary {
        val todaySet = parseCompleted(logsByKey[keyForDate(today)])

        val last7Days = (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val completed = parseCompleted(logsByKey[keyForDate(d)])
            SalahDayStatus(
                date = d,
                completedCount = completed.size,
                isComplete = completed.size == DAILY_PRAYERS.size,
                isToday = offset == 0
            )
        }

        // Streak counts consecutive 5/5 days ending today if today is 5/5,
        // or ending yesterday if today is still in progress.
        var streak = 0
        val startOffset = if (todaySet.size == DAILY_PRAYERS.size) 0L else 1L
        var cursor = today.minusDays(startOffset)
        while (true) {
            val completed = parseCompleted(logsByKey[keyForDate(cursor)])
            if (completed.size == DAILY_PRAYERS.size) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        return SalahTrackerSummary(
            todayCompleted = todaySet,
            todayCount = todaySet.size,
            totalDailyPrayers = DAILY_PRAYERS.size,
            currentStreakDays = streak,
            last7Days = last7Days
        )
    }
}
