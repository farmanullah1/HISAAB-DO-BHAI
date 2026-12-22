package com.example.core.i18n

import com.example.core.prayer.HijriFormatter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class WeekStartDay(val label: String, val dayOfWeek: DayOfWeek) {
    MONDAY("Mon", DayOfWeek.MONDAY),
    SUNDAY("Sun", DayOfWeek.SUNDAY),
    SATURDAY("Sat", DayOfWeek.SATURDAY);

    companion object {
        fun fromNameOrDefault(raw: String?): WeekStartDay =
            entries.firstOrNull { it.name == raw } ?: MONDAY
    }
}

data class DateDisplayPrefs(
    val showHijriEverywhere: Boolean = false,
    val weekStartDay: WeekStartDay = WeekStartDay.MONDAY
) {
    fun formatDate(date: LocalDate, pattern: String = "d MMM yyyy"): String {
        val gregorian = date.format(DateTimeFormatter.ofPattern(pattern, Locale.US))
        if (!showHijriEverywhere) return gregorian
        val hijri = HijriFormatter.format(date, offsetDays = 0).ifBlank { return gregorian }
        return "$gregorian · $hijri"
    }

    fun orderedDaysOfWeek(): List<DayOfWeek> {
        val startIndex = weekStartDay.dayOfWeek.value - 1
        return (0 until 7).map { offset ->
            DayOfWeek.of(((startIndex + offset) % 7) + 1)
        }
    }

    fun startOfWeek(date: LocalDate): LocalDate {
        val diff = (7 + date.dayOfWeek.value - weekStartDay.dayOfWeek.value) % 7
        return date.minusDays(diff.toLong())
    }
}
