package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class QadaPrayerType(val label: String) {
    FAJR("Fajr"),
    DHUHR("Dhuhr"),
    ASR("Asr"),
    MAGHRIB("Maghrib"),
    ISHA("Isha"),
    WITR("Witr");

    companion object {
        fun fromNameOrNull(raw: String?): QadaPrayerType? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

@Entity(
    tableName = "qada_prayer_log",
    indices = [Index("prayer"), Index("epochDay")]
)
data class QadaPrayerLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val prayer: String,
    val delta: Int,
    val epochDay: Long,
    val note: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
