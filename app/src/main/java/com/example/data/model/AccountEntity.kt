package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "accounts",
    indices = [Index("ledgerId")]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: AccountType,
    val openingBalancePaisa: Long = 0L,
    val colorHex: String,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val allowOverdraft: Boolean = false,
    val ledgerId: Long = 1L,
    val currencyCode: String = "PKR",
    val fxRateMicros: Long = 1_000_000L,
    val rateUpdatedEpochDay: Long? = null
)
