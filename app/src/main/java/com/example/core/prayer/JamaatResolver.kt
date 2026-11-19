// core/prayer/JamaatResolver.kt
package com.example.core.prayer

import java.time.LocalDate

object JamaatResolver {
    /**
     * Returns the jamaat time of every non-archived mosque for `prayer` on `date`, primary first.
     * On Fridays the DHUHR slot uses the mosque's JUMUAH rule when it has one, otherwise its DHUHR rule.
     * AFTER_START rules need the calculated start minute; if it is missing the rule yields nothing.
     */
    fun resolve(
        date: LocalDate,
        prayer: Prayer,
        startMinute: Int?,
        mosques: List<MosqueInfo>,
        rules: List<JamaatRule>
    ): List<ResolvedJamaat> {
        if (!prayer.canHaveJamaat) return emptyList()
        val friday = date.dayOfWeek == java.time.DayOfWeek.FRIDAY
        val day = date.toEpochDay()
        val slots = if (prayer == Prayer.DHUHR && friday) listOf(Prayer.JUMUAH, Prayer.DHUHR) else listOf(prayer)
        return mosques.filter { !it.archived }.mapNotNull { m ->
            var rule: JamaatRule? = null
            for (slot in slots) {
                rule = rules.filter { it.mosqueId == m.id && it.prayer == slot && it.effectiveFromEpochDay <= day }
                    .maxByOrNull { it.effectiveFromEpochDay }
                if (rule != null) break
            }
            val r = rule ?: return@mapNotNull null
            val minute = when (r.mode) {
                JamaatMode.FIXED -> r.fixedMinute
                JamaatMode.AFTER_START -> if (startMinute != null && r.offsetMinutes != null) startMinute + r.offsetMinutes else null
            } ?: return@mapNotNull null
            ResolvedJamaat(m.id, m.name, Math.floorMod(minute, 1440), m.isPrimary)
        }.sortedWith(
            compareByDescending<ResolvedJamaat> { it.isPrimary }
                .thenBy { it.minuteOfDay }
                .thenBy { it.mosqueName.lowercase() }
        )
    }
}
