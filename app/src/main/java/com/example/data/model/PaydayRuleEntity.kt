package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "payday_rules",
    indices = [Index("ledgerId")]
)
data class PaydayRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ledgerId: Long = 1L,
    val title: String,
    val expectedIncomePaisa: Long,
    val paydayDayOfMonth: Int,
    val targetAccountId: Long,
    val allocationsJson: String = "[]",
    val isActive: Boolean = true,
    val lastExecutedMonthKey: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
