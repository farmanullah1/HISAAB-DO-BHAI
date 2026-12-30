package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Unified local auto-categorization rule shared by CSV statement and bank SMS imports.
 * Introduced in Room schema v14.
 */
@Entity(
    tableName = "auto_category_rules",
    indices = [
        Index("priority"),
        Index("isEnabled")
    ]
)
data class AutoCategoryRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val merchantPattern: String,
    /** One of: CONTAINS, STARTS_WITH, EXACT */
    val matchMode: String = MATCH_CONTAINS,
    val categoryId: Long,
    /** One of: EXPENSE, INCOME */
    val transactionType: String = TYPE_EXPENSE,
    val priority: Int = 100,
    val isEnabled: Boolean = true,
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    companion object {
        const val MATCH_CONTAINS = "CONTAINS"
        const val MATCH_STARTS_WITH = "STARTS_WITH"
        const val MATCH_EXACT = "EXACT"
        const val TYPE_EXPENSE = "EXPENSE"
        const val TYPE_INCOME = "INCOME"

        val ALL_MATCH_MODES = listOf(MATCH_CONTAINS, MATCH_STARTS_WITH, MATCH_EXACT)
    }
}
