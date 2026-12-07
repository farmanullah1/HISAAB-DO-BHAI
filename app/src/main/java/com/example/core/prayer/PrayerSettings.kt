// core/prayer/PrayerSettings.kt
package com.example.core.prayer

data class PrayerSettings(
    val cityKey: String? = null,
    val cityName: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val method: CalcMethod = CalcMethod.KARACHI,
    val madhab: AsrMadhab = AsrMadhab.HANAFI,
    val adjustments: PrayerAdjustments = PrayerAdjustments.NONE,
    val timeFormat: String = "SYSTEM",
    val hijriOffsetDays: Int = 0,
    val remindersEnabled: Boolean = false,
    val remindAtStart: Boolean = true,
    val startLeadMinutes: Int = 0,
    val remindJamaat: Boolean = true,
    val jamaatLeadMinutes: Int = 15,
    val remindJumuah: Boolean = true,
    val jumuahLeadMinutes: Int = 30,
    val remindPrayers: Set<Prayer> = setOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
    val exactAlarms: Boolean = false
) {
    val isConfigured: Boolean get() = latitude != null && longitude != null
    fun toConfig(): PrayerConfig? {
        val lat = latitude
        val lng = longitude
        return if (lat != null && lng != null) PrayerConfig(lat, lng, method, madhab, adjustments) else null
    }

    fun toMap(): Map<String, String> = buildMap {
        cityKey?.let { put("prayer.cityKey", it) }
        put("prayer.cityName", cityName)
        latitude?.let { put("prayer.lat", it.toString()) }
        longitude?.let { put("prayer.lng", it.toString()) }
        put("prayer.method", method.key)
        put("prayer.madhab", madhab.key)
        put("prayer.adj", listOf(adjustments.fajr, adjustments.sunrise, adjustments.dhuhr, adjustments.asr, adjustments.maghrib, adjustments.isha).joinToString(","))
        put("prayer.timeFormat", timeFormat)
        put("prayer.hijriOffset", hijriOffsetDays.toString())
        put("prayer.remind.enabled", remindersEnabled.toString())
        put("prayer.remind.atStart", remindAtStart.toString())
        put("prayer.remind.startLead", startLeadMinutes.toString())
        put("prayer.remind.jamaat", remindJamaat.toString())
        put("prayer.remind.jamaatLead", jamaatLeadMinutes.toString())
        put("prayer.remind.jumuah", remindJumuah.toString())
        put("prayer.remind.jumuahLead", jumuahLeadMinutes.toString())
        put("prayer.remind.prayers", remindPrayers.joinToString(",") { it.key })
        put("prayer.remind.exact", exactAlarms.toString())
    }

    companion object {
        fun fromMap(m: Map<String, String>): PrayerSettings {
            val adj = m["prayer.adj"]?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 6 }
            return PrayerSettings(
                cityKey = m["prayer.cityKey"],
                cityName = m["prayer.cityName"].orEmpty(),
                latitude = m["prayer.lat"]?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 },
                longitude = m["prayer.lng"]?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 },
                method = CalcMethod.fromKey(m["prayer.method"]),
                madhab = AsrMadhab.fromKey(m["prayer.madhab"]),
                adjustments = adj?.let { PrayerAdjustments(it[0], it[1], it[2], it[3], it[4], it[5]) } ?: PrayerAdjustments.NONE,
                timeFormat = m["prayer.timeFormat"] ?: "SYSTEM",
                hijriOffsetDays = (m["prayer.hijriOffset"]?.toIntOrNull() ?: 0).coerceIn(-2, 2),
                remindersEnabled = m["prayer.remind.enabled"] == "true",
                remindAtStart = m["prayer.remind.atStart"] != "false",
                startLeadMinutes = m["prayer.remind.startLead"]?.toIntOrNull() ?: 0,
                remindJamaat = m["prayer.remind.jamaat"] != "false",
                jamaatLeadMinutes = m["prayer.remind.jamaatLead"]?.toIntOrNull() ?: 15,
                remindJumuah = m["prayer.remind.jumuah"] != "false",
                jumuahLeadMinutes = m["prayer.remind.jumuahLead"]?.toIntOrNull() ?: 30,
                remindPrayers = m["prayer.remind.prayers"]?.split(",")?.mapNotNull { Prayer.fromKey(it) }?.toSet()
                    ?: setOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
                exactAlarms = m["prayer.remind.exact"] == "true"
            )
        }
    }
}
