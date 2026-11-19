// core/prayer/PrayerEngine.kt
package com.example.core.prayer

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

enum class EventKind { START, JAMAAT }
enum class RowState { PAST, CURRENT, NEXT, UPCOMING }

data class PrayerEvent(
    val prayer: Prayer,
    val kind: EventKind,
    val at: LocalDateTime,
    val mosque: ResolvedJamaat?
)

data class PrayerRow(
    val prayer: Prayer,              // FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA
    val displayPrayer: Prayer,       // JUMUAH instead of DHUHR on Fridays (label only)
    val startMinute: Int?,           // null = could not be computed
    val jamaats: List<ResolvedJamaat>,   // primary first; may be empty
    val state: RowState
)

data class PrayerSnapshot(
    val date: LocalDate,
    val now: LocalDateTime,
    val rows: List<PrayerRow>,
    val current: Prayer?,            // the prayer whose time we are in (ISHA until Fajr; SUNRISE between sunrise and Dhuhr)
    val next: PrayerEvent?,          // earliest START or JAMAAT event strictly after `now` (today or tomorrow)
    val following: PrayerEvent?      // the one after `next`
)

object PrayerEngine {

    fun build(
        now: LocalDateTime,
        zone: ZoneId,
        config: PrayerConfig,
        mosques: List<MosqueInfo>,
        rules: List<JamaatRule>
    ): PrayerSnapshot {
        val today = now.toLocalDate()
        val days = listOf(today, today.plusDays(1)).map { d ->
            PrayerCalculator.compute(
                d,
                config.latitude,
                config.longitude,
                zone,
                config.method,
                config.madhab,
                config.adjustments
            )
        }
        val events = (days.flatMap { eventsFor(it, mosques, rules) }).sortedBy { it.at }
        val future = events.filter { it.at.isAfter(now) }
        val next = future.firstOrNull()
        val following = future.getOrNull(1)

        val todayDay = days[0]
        val starts = Prayer.daily.mapNotNull { p -> todayDay.minutes[p]?.let { p to startDateTime(todayDay, p, it) } }
        val lastStart = starts.filter { !it.second.isAfter(now) }.maxByOrNull { it.second }?.first
        val current = lastStart ?: if (starts.isNotEmpty()) Prayer.ISHA else null   // before today's Fajr -> last night's Isha

        val nextStartPrayer = future.firstOrNull { it.kind == EventKind.START }?.prayer
        val friday = today.dayOfWeek == DayOfWeek.FRIDAY
        val rows = Prayer.daily.map { p ->
            val start = todayDay.minutes[p]
            val state = when {
                p == current -> RowState.CURRENT
                p == nextStartPrayer && todayDay.minutes[p] != null -> RowState.NEXT
                start != null && !startDateTime(todayDay, p, start).isAfter(now) -> RowState.PAST
                else -> RowState.UPCOMING
            }
            PrayerRow(
                prayer = p,
                displayPrayer = if (p == Prayer.DHUHR && friday) Prayer.JUMUAH else p,
                startMinute = start,
                jamaats = JamaatResolver.resolve(today, p, start, mosques, rules),
                state = state
            )
        }
        return PrayerSnapshot(today, now, rows, current, next, following)
    }

    /** Isha earlier than Maghrib in minute-of-day means it falls after midnight (extreme latitudes only). */
    fun startDateTime(day: PrayerDay, p: Prayer, minute: Int): LocalDateTime {
        var dt = day.date.atStartOfDay().plusMinutes(minute.toLong())
        if (p == Prayer.ISHA) {
            val maghrib = day.minutes[Prayer.MAGHRIB]
            if (maghrib != null && minute < maghrib) dt = dt.plusDays(1)
        }
        return dt
    }

    fun eventsFor(day: PrayerDay, mosques: List<MosqueInfo>, rules: List<JamaatRule>): List<PrayerEvent> {
        val out = ArrayList<PrayerEvent>()
        for (p in Prayer.daily) {
            val start = day.minutes[p] ?: continue
            out += PrayerEvent(p, EventKind.START, startDateTime(day, p, start), null)
            if (p.canHaveJamaat) {
                for (j in JamaatResolver.resolve(day.date, p, start, mosques, rules)) {
                    var at = day.date.atStartOfDay().plusMinutes(j.minuteOfDay.toLong())
                    if (p == Prayer.ISHA && j.minuteOfDay < (day.minutes[Prayer.MAGHRIB] ?: 0)) at = at.plusDays(1)
                    out += PrayerEvent(p, EventKind.JAMAAT, at, j)
                }
            }
        }
        return out
    }
}
