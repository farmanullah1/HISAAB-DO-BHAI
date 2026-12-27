package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "category_budget",
    indices = [
        Index(value = ["categoryId", "monthKey", "ledgerId"], unique = true),
        Index("ledgerId")
    ]
)
data class CategoryBudgetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val categoryId: Long,
    val monthKey: String, // "2026-10", or "*" for the default every month
    val limitPaisa: Long,
    val rolloverEnabled: Boolean = false,
    val carryoverPaisa: Long = 0L,
    val ledgerId: Long = 1L
)
