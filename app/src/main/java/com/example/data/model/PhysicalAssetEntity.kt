package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tracks offline physical & non-cash wealth (Gold/Silver jewelry or bars in grams/tola,
 * property, vehicles, and investments). Precious metal holdings can auto-sync pure weights
 * into the Zakat calculator when enabled in Settings.
 */
@Entity(
    tableName = "physical_assets",
    indices = [
        Index(value = ["category"]),
        Index(value = ["archived"])
    ]
)
data class PhysicalAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    /** GOLD, SILVER, PROPERTY, VEHICLE, INVESTMENT, OTHER */
    val category: String = CATEGORY_GOLD,
    /** Weight in milligrams for GOLD/SILVER (e.g., 1 tola = 11_664 mg), or count * 1000 for units */
    val quantityMg: Long = 0L,
    /** Display entry unit: GRAM, TOLA, or UNIT */
    val unit: String = UNIT_TOLA,
    /** Karat purity for metals (24, 22, 21, 18) or 100 for generic percent */
    val purityKarat: Int = 24,
    /** User-supplied rate per gram in paisa (metals) — 0 if using estimatedTotalPaisa directly */
    val ratePerGramPaisa: Long = 0L,
    /** Direct user-supplied total estimated value in paisa (used for non-metal assets or override) */
    val estimatedTotalPaisa: Long = 0L,
    val isZakatable: Boolean = true,
    val note: String = "",
    val archived: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    companion object {
        const val CATEGORY_GOLD = "GOLD"
        const val CATEGORY_SILVER = "SILVER"
        const val CATEGORY_PROPERTY = "PROPERTY"
        const val CATEGORY_VEHICLE = "VEHICLE"
        const val CATEGORY_INVESTMENT = "INVESTMENT"
        const val CATEGORY_OTHER = "OTHER"

        const val UNIT_GRAM = "GRAM"
        const val UNIT_TOLA = "TOLA"
        const val UNIT_UNIT = "UNIT"

        const val MG_PER_GRAM = 1_000L
        const val MG_PER_TOLA = 11_664L

        val ALL_CATEGORIES = listOf(
            CATEGORY_GOLD,
            CATEGORY_SILVER,
            CATEGORY_PROPERTY,
            CATEGORY_VEHICLE,
            CATEGORY_INVESTMENT,
            CATEGORY_OTHER
        )

        val GOLD_KARATS = listOf(24, 22, 21, 18)
    }
}
