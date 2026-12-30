package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Saved named What-If scenario preset for CashflowForecastScreen.
 * Introduced in Room schema v13.
 */
@Entity(
    tableName = "forecast_scenarios",
    indices = [Index("ledgerId")]
)
data class ForecastScenarioEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val ledgerId: Long = 1L,
    val delayKametiDays: Int = 0,
    val bonusIncomePaisa: Long = 0L,
    val bonusDayOffset: Int = 15,
    val oneTimeExpensePaisa: Long = 0L,
    val oneTimeExpenseDayOffset: Int = 10,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
