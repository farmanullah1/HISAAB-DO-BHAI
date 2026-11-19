package com.example.core.prayer

enum class JamaatMode { FIXED, AFTER_START }

data class MosqueInfo(
    val id: Long,
    val name: String,
    val isPrimary: Boolean,
    val archived: Boolean
)

data class JamaatRule(
    val mosqueId: Long,
    val prayer: Prayer,
    val mode: JamaatMode,
    val fixedMinute: Int?,
    val offsetMinutes: Int?,
    val effectiveFromEpochDay: Long
)

data class ResolvedJamaat(
    val mosqueId: Long,
    val mosqueName: String,
    val minuteOfDay: Int,
    val isPrimary: Boolean
)

data class PrayerConfig(
    val latitude: Double,
    val longitude: Double,
    val method: CalcMethod,
    val madhab: AsrMadhab,
    val adjustments: PrayerAdjustments
)
