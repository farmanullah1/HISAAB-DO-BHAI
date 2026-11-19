// core/prayer/PrayerAlarmPlanner.kt
package com.example.core.prayer

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class PlannedAlarm(
    val requestCode: Int,
    val triggerAt: LocalDateTime,
    val prayer: Prayer,
    val displayPrayer: Prayer,
    val kind: EventKind,
    val eventAt: LocalDateTime,
    val mosqueName: String?,
    val leadMinutes: Int
)

data class ReminderSettings(
    val enabled: Boolean,
    val atStart: Boolean,
    val startLeadMin: Int,
    val beforeJamaat: Boolean,
    val jamaatLeadMin: Int,
    val prayers: Set<Prayer>
)

object PrayerAlarmPlanner {
    /** Plans alarms for events in the next ~48 hours (today + tomorrow + day after), earliest first, max 60. */
    fun plan(
        now: LocalDateTime,
        zone: ZoneId,
        config: PrayerConfig,
        mosques: List<MosqueInfo>,
        rules: List<JamaatRule>,
        s: ReminderSettings
    ): List<PlannedAlarm> {
        if (!s.enabled) return emptyList()
        val today = now.toLocalDate()
        val out = ArrayList<PlannedAlarm>()
        for (offset in 0L..2L) {
            val date = today.plusDays(offset)
            val day = PrayerCalculator.compute(
                date,
                config.latitude,
                config.longitude,
                zone,
                config.method,
                config.madhab,
                config.adjustments
            )
            val friday = date.dayOfWeek == DayOfWeek.FRIDAY
            for (ev in PrayerEngine.eventsFor(day, mosques, rules)) {
                if (ev.prayer !in s.prayers) continue
                val display = if (ev.prayer == Prayer.DHUHR && friday) Prayer.JUMUAH else ev.prayer
                when (ev.kind) {
                    EventKind.START -> if (s.atStart) addIfFuture(out, now, ev, display, s.startLeadMin, date)
                    EventKind.JAMAAT -> if (s.beforeJamaat && ev.mosque?.isPrimary == true) addIfFuture(out, now, ev, display, s.jamaatLeadMin, date)
                }
            }
        }
        return out.sortedBy { it.triggerAt }.take(60)
    }

    private fun addIfFuture(
        out: MutableList<PlannedAlarm>,
        now: LocalDateTime,
        ev: PrayerEvent,
        display: Prayer,
        lead: Int,
        date: LocalDate
    ) {
        val trigger = ev.at.minusMinutes(lead.toLong())
        if (!trigger.isAfter(now.plusSeconds(5))) return
        val code = (date.toEpochDay().toInt() % 20000) * 100 + ev.prayer.ordinal * 10 + (if (ev.kind == EventKind.START) 0 else 1)
        out += PlannedAlarm(code, trigger, ev.prayer, display, ev.kind, ev.at, ev.mosque?.mosqueName, lead)
    }
}
