package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class FitranaCommodity(val label: String) {
    WHEAT("Wheat"),
    BARLEY("Barley"),
    DATES("Dates"),
    RAISINS("Raisins");

    companion object {
        fun fromNameOrDefault(raw: String?): FitranaCommodity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WHEAT
    }
}

@Entity(
    tableName = "ramadan_plan",
    indices = [Index(value = ["hijriYear"], unique = true)]
)
data class RamadanPlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val hijriYear: Int,
    val charityGoalPaisa: Long = 0L,
    val fitranaHeadcount: Int = 1,
    val fitranaRatePaisa: Long = 0L,
    val fitranaCommodity: String = FitranaCommodity.WHEAT.name,
    val note: String = "",
    val khatamJuzMask: Int = 0,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
