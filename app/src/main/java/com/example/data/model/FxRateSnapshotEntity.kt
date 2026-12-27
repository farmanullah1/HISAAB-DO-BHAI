package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fx_rate_snapshots",
    indices = [
        Index(value = ["currencyCode", "epochDay"])
    ]
)
data class FxRateSnapshotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val currencyCode: String,
    val rateMicros: Long,
    val epochDay: Long,
    val note: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
