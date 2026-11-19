package com.example.core.prayer

import java.time.LocalDate

enum class Prayer(val key: String, val canHaveJamaat: Boolean = true, val hasStart: Boolean = true) {
    FAJR("FAJR"),
    SUNRISE("SUNRISE", canHaveJamaat = false),
    DHUHR("DHUHR"),
    ASR("ASR"),
    MAGHRIB("MAGHRIB"),
    ISHA("ISHA"),
    JUMUAH("JUMUAH", hasStart = false);          // jamaat-only slot used on Fridays in place of Dhuhr

    companion object {
        val daily: List<Prayer> = listOf(FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA)
        val fard: List<Prayer> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)
        private val byKey = entries.associateBy { it.key }
        fun fromKey(key: String): Prayer? = byKey[key]
    }
}

enum class CalcMethod(
    val key: String,
    val label: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaAfterMaghribMin: Int? = null
) {
    KARACHI("karachi", "University of Islamic Sciences, Karachi", 18.0, 18.0),
    MWL("mwl", "Muslim World League", 18.0, 17.0),
    ISNA("isna", "ISNA (North America)", 15.0, 15.0),
    EGYPT("egypt", "Egyptian General Authority of Survey", 19.5, 17.5),
    MAKKAH("makkah", "Umm al-Qura, Makkah", 18.5, null, 90);

    companion object {
        fun fromKey(k: String?) = entries.firstOrNull { it.key == k } ?: KARACHI
    }
}

enum class AsrMadhab(val key: String, val factor: Int, val label: String) {
    HANAFI("hanafi", 2, "Hanafi (shadow = 2× object)"),
    SHAFI("shafi", 1, "Shafi / Maliki / Hanbali (shadow = 1× object)");

    companion object {
        fun fromKey(k: String?) = entries.firstOrNull { it.key == k } ?: HANAFI
    }
}

/** Minutes added to the calculated start time of each prayer (can be negative). */
data class PrayerAdjustments(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
) {
    fun forPrayer(p: Prayer): Int = when (p) {
        Prayer.FAJR -> fajr
        Prayer.SUNRISE -> sunrise
        Prayer.DHUHR, Prayer.JUMUAH -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }

    companion object {
        val NONE = PrayerAdjustments()
        const val MAX_ABS = 60
    }
}

/** minutes = minute-of-day (0..1439) of each START time. A prayer is absent if it cannot be computed (extreme latitudes). */
data class PrayerDay(val date: LocalDate, val minutes: Map<Prayer, Int>)
