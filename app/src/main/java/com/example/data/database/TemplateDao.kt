package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.TxnTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TemplateDao {
    @Query("SELECT * FROM txn_template WHERE archived = 0 ORDER BY useCount DESC, lastUsedEpochMs DESC, sortOrder LIMIT 12")
    fun observeTop(): Flow<List<TxnTemplateEntity>>

    @Insert
    suspend fun insert(t: TxnTemplateEntity): Long

    @Update
    suspend fun update(t: TxnTemplateEntity)

    @Query("UPDATE txn_template SET useCount = useCount + 1, lastUsedEpochMs = :now WHERE id = :id")
    suspend fun markUsed(id: Long, now: Long)

    @Query("UPDATE txn_template SET archived = 1 WHERE id = :id")
    suspend fun archive(id: Long)
}
