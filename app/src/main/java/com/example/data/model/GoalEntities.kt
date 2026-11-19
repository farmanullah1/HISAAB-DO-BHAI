package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "savings_goal")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                    // 1..40 chars
    val targetPaisa: Long,               // > 0
    val targetEpochDay: Long? = null,
    val createdAtEpochMs: Long,
    val archived: Boolean = false
)

@Entity(
    tableName = "goal_entry",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class GoalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amountPaisa: Long,               // signed, never 0; + = set aside, − = take back
    val epochDay: Long,
    val note: String = ""
)

data class GoalSaved(val goalId: Long, val saved: Long)
