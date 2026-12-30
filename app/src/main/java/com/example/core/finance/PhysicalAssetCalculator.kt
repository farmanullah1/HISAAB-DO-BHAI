package com.example.core.finance

import com.example.data.model.PhysicalAssetEntity
import java.util.Locale

data class PhysicalAssetSummary(
    val totalValuePaisa: Long,
    val metalValuePaisa: Long,
    val propertyVehicleOtherValuePaisa: Long,
    val zakatableGoldPureMg: Long,
    val zakatableSilverPureMg: Long,
    val avgGoldRatePerGramPaisa: Long,
    val avgSilverRatePerGramPaisa: Long,
    val activeCount: Int
) {
    val zakatableGoldPureGrams: Double get() = zakatableGoldPureMg / 1_000.0
    val zakatableSilverPureGrams: Double get() = zakatableSilverPureMg / 1_000.0
}

/**
 * Computes pure precious metal weights (tola/gram + karat scaling), asset PKR valuations,
 * and aggregated zakatable gold/silver holdings for seamless Zakat auto-sync.
 */
object PhysicalAssetCalculator {

    fun toMilligrams(value: Double, unit: String): Long {
        if (value <= 0.0) return 0L
        val factor = when (unit) {
            PhysicalAssetEntity.UNIT_TOLA -> PhysicalAssetEntity.MG_PER_TOLA.toDouble()
            PhysicalAssetEntity.UNIT_GRAM -> PhysicalAssetEntity.MG_PER_GRAM.toDouble()
            else -> 1_000.0
        }
        return (value * factor).toLong().coerceAtLeast(0L)
    }

    fun pureMetalMg(asset: PhysicalAssetEntity): Long {
        if (asset.category != PhysicalAssetEntity.CATEGORY_GOLD &&
            asset.category != PhysicalAssetEntity.CATEGORY_SILVER
        ) {
            return 0L
        }
        val baseMg = asset.quantityMg.coerceAtLeast(0L)
        return when (asset.category) {
            PhysicalAssetEntity.CATEGORY_GOLD -> {
                val karat = asset.purityKarat.coerceIn(1, 24)
                (baseMg * karat) / 24L
            }
            else -> {
                // Silver purity stored as percent (e.g. 925/1000 or 99 or 100); treat <=24 as karat scale if used
                val pct = if (asset.purityKarat in 1..24) (asset.purityKarat * 100) / 24 else asset.purityKarat.coerceIn(1, 100)
                (baseMg * pct) / 100L
            }
        }
    }

    fun assetValuePaisa(asset: PhysicalAssetEntity): Long {
        val isMetal = asset.category == PhysicalAssetEntity.CATEGORY_GOLD ||
            asset.category == PhysicalAssetEntity.CATEGORY_SILVER
        if (isMetal && asset.ratePerGramPaisa > 0L && asset.quantityMg > 0L) {
            val pureMg = pureMetalMg(asset)
            return (pureMg * asset.ratePerGramPaisa) / 1_000L
        }
        return asset.estimatedTotalPaisa.coerceAtLeast(0L)
    }

    fun summarize(assets: List<PhysicalAssetEntity>): PhysicalAssetSummary {
        val active = assets.filterNot { it.archived }
        var total = 0L
        var metalTotal = 0L
        var otherTotal = 0L
        var goldPureMg = 0L
        var silverPureMg = 0L
        var goldWeightedRateSum = 0L
        var goldWeightForRate = 0L
        var silverWeightedRateSum = 0L
        var silverWeightForRate = 0L

        for (asset in active) {
            val value = assetValuePaisa(asset)
            total += value
            when (asset.category) {
                PhysicalAssetEntity.CATEGORY_GOLD -> {
                    metalTotal += value
                    val pure = pureMetalMg(asset)
                    if (asset.isZakatable) goldPureMg += pure
                    if (asset.ratePerGramPaisa > 0L && pure > 0L) {
                        goldWeightedRateSum += asset.ratePerGramPaisa * pure
                        goldWeightForRate += pure
                    }
                }
                PhysicalAssetEntity.CATEGORY_SILVER -> {
                    metalTotal += value
                    val pure = pureMetalMg(asset)
                    if (asset.isZakatable) silverPureMg += pure
                    if (asset.ratePerGramPaisa > 0L && pure > 0L) {
                        silverWeightedRateSum += asset.ratePerGramPaisa * pure
                        silverWeightForRate += pure
                    }
                }
                else -> otherTotal += value
            }
        }

        return PhysicalAssetSummary(
            totalValuePaisa = total,
            metalValuePaisa = metalTotal,
            propertyVehicleOtherValuePaisa = otherTotal,
            zakatableGoldPureMg = goldPureMg,
            zakatableSilverPureMg = silverPureMg,
            avgGoldRatePerGramPaisa = if (goldWeightForRate > 0L) goldWeightedRateSum / goldWeightForRate else 0L,
            avgSilverRatePerGramPaisa = if (silverWeightForRate > 0L) silverWeightedRateSum / silverWeightForRate else 0L,
            activeCount = active.size
        )
    }

    fun formatWeight(asset: PhysicalAssetEntity): String {
        val grams = asset.quantityMg / 1_000.0
        val tolas = asset.quantityMg / PhysicalAssetEntity.MG_PER_TOLA.toDouble()
        return when (asset.unit) {
            PhysicalAssetEntity.UNIT_TOLA -> String.format(Locale.US, "%.2f tola (%.2fg)", tolas, grams)
            PhysicalAssetEntity.UNIT_GRAM -> String.format(Locale.US, "%.2fg", grams)
            else -> String.format(Locale.US, "%.0f unit", grams.coerceAtLeast(1.0))
        }
    }

    fun categoryLabel(category: String): String = when (category) {
        PhysicalAssetEntity.CATEGORY_GOLD -> "Gold"
        PhysicalAssetEntity.CATEGORY_SILVER -> "Silver"
        PhysicalAssetEntity.CATEGORY_PROPERTY -> "Property"
        PhysicalAssetEntity.CATEGORY_VEHICLE -> "Vehicle"
        PhysicalAssetEntity.CATEGORY_INVESTMENT -> "Investment"
        else -> "Other Asset"
    }
}
