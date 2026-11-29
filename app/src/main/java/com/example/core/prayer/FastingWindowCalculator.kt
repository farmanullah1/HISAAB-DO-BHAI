package com.example.core.prayer

import java.time.LocalTime

enum class FastingPhase {
    BEFORE_SEHRI,
    FASTING_ACTIVE,
    AFTER_IFTAR
}

data class FastingWindowState(
    val sehriEndsMinute: Int,
    val iftarMinute: Int,
    val phase: FastingPhase,
    val remainingMinutes: Int,
    val progressFraction: Float
)

object FastingWindowCalculator {

    fun calculate(rows: List<PrayerRow>, now: LocalTime): FastingWindowState? {
        val fajr = rows.firstOrNull { it.prayer == Prayer.FAJR }?.startMinute ?: return null
        val maghrib = rows.firstOrNull { it.prayer == Prayer.MAGHRIB }?.startMinute ?: return null
        if (maghrib <= fajr) return null

        val nowMin = now.hour * 60 + now.minute
        return when {
            nowMin < fajr -> FastingWindowState(
                sehriEndsMinute = fajr,
                iftarMinute = maghrib,
                phase = FastingPhase.BEFORE_SEHRI,
                remainingMinutes = (fajr - nowMin).coerceAtLeast(0),
                progressFraction = 0f
            )
            nowMin < maghrib -> {
                val span = (maghrib - fajr).coerceAtLeast(1)
                val elapsed = (nowMin - fajr).coerceIn(0, span)
                FastingWindowState(
                    sehriEndsMinute = fajr,
                    iftarMinute = maghrib,
                    phase = FastingPhase.FASTING_ACTIVE,
                    remainingMinutes = (maghrib - nowMin).coerceAtLeast(0),
                    progressFraction = (elapsed.toFloat() / span.toFloat()).coerceIn(0f, 1f)
                )
            }
            else -> FastingWindowState(
                sehriEndsMinute = fajr,
                iftarMinute = maghrib,
                phase = FastingPhase.AFTER_IFTAR,
                remainingMinutes = 0,
                progressFraction = 1f
            )
        }
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun formatTimetableShareText(
        cityName: String,
        gregorianDate: String,
        hijriDate: String,
        rows: List<PrayerRow>,
        prayerLabelProvider: (Prayer) -> String,
        timeFormatter: (Int) -> String
    ): String {
        val sb = StringBuilder()
        val headerCity = cityName.ifBlank { "My Location" }
        sb.appendLine("Prayer Timetable · $headerCity")
        if (hijriDate.isNotBlank()) {
            sb.appendLine("$gregorianDate · $hijriDate")
        } else {
            sb.appendLine(gregorianDate)
        }
        val sehri = rows.firstOrNull { it.prayer == Prayer.FAJR }?.startMinute
        val iftar = rows.firstOrNull { it.prayer == Prayer.MAGHRIB }?.startMinute
        if (sehri != null && iftar != null) {
            sb.appendLine("Sehri Ends: ${timeFormatter(sehri)} · Iftar: ${timeFormatter(iftar)}")
        }
        sb.appendLine()
        rows.forEach { row ->
            val label = prayerLabelProvider(row.displayPrayer)
            val start = row.startMinute?.let(timeFormatter) ?: "—"
            val jamaat = row.jamaats.firstOrNull()
            if (jamaat != null) {
                sb.appendLine("$label: $start (Jamaat ${timeFormatter(jamaat.minuteOfDay)} · ${jamaat.mosqueName})")
            } else {
                sb.appendLine("$label: $start")
            }
        }
        return sb.toString().trim()
    }
}
