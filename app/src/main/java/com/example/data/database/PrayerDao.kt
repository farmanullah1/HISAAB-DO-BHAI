package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerDao {
    @Query("SELECT * FROM mosque WHERE archived = 0 ORDER BY isPrimary DESC, sortOrder, name COLLATE NOCASE")
    fun observeMosques(): Flow<List<MosqueEntity>>

    @Query("SELECT * FROM mosque ORDER BY isPrimary DESC, sortOrder, name COLLATE NOCASE")
    suspend fun allMosquesOnce(): List<MosqueEntity>

    @Query("SELECT * FROM mosque_jamaat")
    fun observeRules(): Flow<List<MosqueJamaatEntity>>

    @Query("SELECT * FROM mosque_jamaat")
    suspend fun rulesOnce(): List<MosqueJamaatEntity>

    @Insert
    suspend fun insertMosque(m: MosqueEntity): Long

    @Update
    suspend fun updateMosque(m: MosqueEntity)

    @Query("UPDATE mosque SET isPrimary = 0")
    suspend fun clearPrimary()

    @Query("SELECT COUNT(*) FROM mosque WHERE archived = 0")
    suspend fun activeMosqueCount(): Int

    @Query("DELETE FROM mosque WHERE id = :id")
    suspend fun deleteMosque(id: Long)   // cascades jamaat rows

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(r: MosqueJamaatEntity): Long

    @Query("DELETE FROM mosque_jamaat WHERE mosqueId = :mosqueId AND prayer = :prayer AND effectiveFromEpochDay = :day")
    suspend fun deleteRule(mosqueId: Long, prayer: String, day: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMosqueWithReplace(m: MosqueEntity): Long

    @Query("DELETE FROM mosque_jamaat")
    suspend fun clearAllRules()

    @Query("DELETE FROM mosque")
    suspend fun clearAllMosques()
}
