package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "txn_template", indices = [Index("sortOrder")])
data class TxnTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,                    // "Chai", "Auto", "Mobile load" (1..24 chars)
    val type: String,                     // "EXPENSE" | "INCOME"
    val amountPaisa: Long? = null,        // null = ask for amount
    val accountId: Long? = null,          // plain ids, NO foreign keys (accounts/categories may be archived later)
    val categoryId: Long? = null,
    val note: String = "",
    val sortOrder: Int = 0,
    val useCount: Int = 0,
    val lastUsedEpochMs: Long = 0,
    val archived: Boolean = false
)
