package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Saved CSV bank statement column-mapping profile for repeatable 1-tap monthly imports.
 */
@Entity(
    tableName = "csv_mapping_profiles",
    indices = [Index(value = ["name"], unique = true)]
)
data class CsvMappingProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dateColumn: Int = 0,
    val descriptionColumn: Int = 1,
    val amountColumn: Int? = 2,
    val debitColumn: Int? = null,
    val creditColumn: Int? = null,
    val datePattern: String = "yyyy-MM-dd",
    val hasHeaderRow: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val defaultLedgerId: Long? = null,
    val defaultAccountId: Long? = null
)
