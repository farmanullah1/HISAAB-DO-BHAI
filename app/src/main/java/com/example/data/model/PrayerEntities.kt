package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.prayer.JamaatMode
import com.example.core.prayer.JamaatRule
import com.example.core.prayer.Prayer

@Entity(tableName = "mosque", indices = [Index("archived")])
data class MosqueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val area: String = "",
    val note: String = "",
    val isPrimary: Boolean = false,
    val sortOrder: Int = 0,
    val archived: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "mosque_jamaat",
    foreignKeys = [ForeignKey(
        entity = MosqueEntity::class,
        parentColumns = ["id"],
        childColumns = ["mosqueId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index("mosqueId"),
        Index(value = ["mosqueId", "prayer", "effectiveFromEpochDay"], unique = true)
    ]
)
data class MosqueJamaatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mosqueId: Long,
    val prayer: String,                  // Prayer.key: FAJR, DHUHR, ASR, MAGHRIB, ISHA, JUMUAH
    val mode: String,                    // "FIXED" | "AFTER_START"
    val fixedMinute: Int? = null,        // 0..1439 when FIXED
    val offsetMinutes: Int? = null,      // 0..180 when AFTER_START
    val effectiveFromEpochDay: Long
)

@Entity(tableName = "app_setting")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String
)

fun MosqueJamaatEntity.toRule() = JamaatRule(
    mosqueId = mosqueId,
    prayer = Prayer.fromKey(prayer) ?: Prayer.DHUHR,
    mode = JamaatMode.valueOf(mode),
    fixedMinute = fixedMinute,
    offsetMinutes = offsetMinutes,
    effectiveFromEpochDay = effectiveFromEpochDay
)

fun MosqueEntity.toInfo() = com.example.core.prayer.MosqueInfo(
    id = id,
    name = name,
    isPrimary = isPrimary,
    archived = archived
)
