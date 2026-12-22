package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ledger_books")
data class LedgerBookEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val iconKey: String = "wallet",
    val colorHex: String = "#176B4B",
    val sortOrder: Int = 0,
    val isDefault: Boolean = false,
    val archived: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
