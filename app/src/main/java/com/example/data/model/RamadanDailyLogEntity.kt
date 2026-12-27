package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Daily Ramadan spiritual checklist row (Roza, Taraweeh, Charity) keyed by Hijri year & day (1..30).
 */
@Entity(
    tableName = "ramadan_daily_log",
    indices = [Index(value = ["hijriYear", "dayOfMonth"], unique = true)]
)
data class RamadanDailyLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val hijriYear: Int,
    val dayOfMonth: Int,
    val fasted: Boolean = false,
    val taraweeh: Boolean = false,
    val charityDone: Boolean = false,
    val note: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
