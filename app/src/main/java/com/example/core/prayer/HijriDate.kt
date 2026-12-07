// core/prayer/HijriDate.kt
package com.example.core.prayer

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

object HijriFormatter {
    val months = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Awwal",
        "Jumada al-Thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    /** e.g. "<day> <month name> <year> AH"; offsetDays clamps to -2..2. */
    fun format(date: LocalDate, offsetDays: Int): String {
        return runCatching {
            val h = HijrahDate.from(date.plusDays(offsetDays.coerceIn(-2, 2).toLong()))
            val day = h.get(ChronoField.DAY_OF_MONTH)
            val month = h.get(ChronoField.MONTH_OF_YEAR)
            val year = h.get(ChronoField.YEAR)
            "$day ${months[month - 1]} $year AH"
        }.getOrDefault("")
    }
}
