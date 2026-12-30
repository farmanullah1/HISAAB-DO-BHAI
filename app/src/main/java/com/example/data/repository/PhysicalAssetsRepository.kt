package com.example.data.repository

import com.example.data.database.HisaabDao
import com.example.data.model.PhysicalAssetEntity
import kotlinx.coroutines.flow.Flow

/**
 * Focused repository for offline Physical Assets (gold, silver, property, vehicles, investments).
 */
class PhysicalAssetsRepository(private val dao: HisaabDao) {
    val activeAssetsFlow: Flow<List<PhysicalAssetEntity>> = dao.getActivePhysicalAssetsFlow()
    val allAssetsFlow: Flow<List<PhysicalAssetEntity>> = dao.getAllPhysicalAssetsFlow()

    suspend fun saveAsset(asset: PhysicalAssetEntity): Long {
        val clean = asset.copy(
            name = asset.name.trim().take(80),
            note = asset.note.trim().take(200),
            quantityMg = asset.quantityMg.coerceAtLeast(0L),
            ratePerGramPaisa = asset.ratePerGramPaisa.coerceAtLeast(0L),
            estimatedTotalPaisa = asset.estimatedTotalPaisa.coerceAtLeast(0L),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        return if (clean.id == 0L) {
            dao.insertPhysicalAsset(clean)
        } else {
            dao.updatePhysicalAsset(clean)
            clean.id
        }
    }

    suspend fun deleteAsset(asset: PhysicalAssetEntity) {
        dao.deletePhysicalAsset(asset)
    }

    suspend fun setArchived(asset: PhysicalAssetEntity, archived: Boolean) {
        dao.updatePhysicalAsset(asset.copy(archived = archived, updatedAtEpochMs = System.currentTimeMillis()))
    }
}
