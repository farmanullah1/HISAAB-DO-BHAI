package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AppSettingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingDao {
    @Query("SELECT * FROM app_setting WHERE substr(`key`, 1, length(:prefix)) = :prefix")
    fun observe(prefix: String): Flow<List<AppSettingEntity>>

    @Query("SELECT * FROM app_setting WHERE substr(`key`, 1, length(:prefix)) = :prefix")
    suspend fun getAll(prefix: String): List<AppSettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(values: List<AppSettingEntity>)

    @Query("DELETE FROM app_setting WHERE `key` IN (:keys)")
    suspend fun remove(keys: List<String>)

    @Query("DELETE FROM app_setting")
    suspend fun clearAll()
}
