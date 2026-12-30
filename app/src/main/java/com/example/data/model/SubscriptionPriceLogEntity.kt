package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Audit trail of recurring bill / subscription amount changes (manual edits or accepted CSV drift).
 */
@Entity(
    tableName = "subscription_price_logs",
    foreignKeys = [
        ForeignKey(
            entity = RecurringRuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["recurringRuleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["recurringRuleId"]),
        Index(value = ["effectiveEpochMs"])
    ]
)
data class SubscriptionPriceLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recurringRuleId: Long,
    val previousAmountPaisa: Long,
    val newAmountPaisa: Long,
    val effectiveEpochMs: Long = System.currentTimeMillis(),
    /** MANUAL_EDIT or CSV_DRIFT */
    val source: String = SOURCE_MANUAL,
    val note: String = ""
) {
    companion object {
        const val SOURCE_MANUAL = "MANUAL_EDIT"
        const val SOURCE_CSV_DRIFT = "CSV_DRIFT"
    }
}
