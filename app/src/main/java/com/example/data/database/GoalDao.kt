package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.GoalEntryEntity
import com.example.data.model.GoalSaved
import com.example.data.model.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM savings_goal WHERE archived = 0 ORDER BY createdAtEpochMs")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT goalId, COALESCE(SUM(amountPaisa),0) AS saved FROM goal_entry GROUP BY goalId")
    fun observeSaved(): Flow<List<GoalSaved>>

    @Query("SELECT COALESCE(SUM(e.amountPaisa),0) FROM goal_entry e JOIN savings_goal g ON g.id = e.goalId WHERE g.archived = 0")
    fun observeTotalSetAside(): Flow<Long>

    @Query("SELECT * FROM savings_goal WHERE id = :goalId")
    suspend fun getGoalById(goalId: Long): SavingsGoalEntity?

    @Insert
    suspend fun insertGoal(g: SavingsGoalEntity): Long

    @Update
    suspend fun updateGoal(g: SavingsGoalEntity)

    @Insert
    suspend fun insertEntry(e: GoalEntryEntity): Long

    @Query("SELECT COALESCE(SUM(amountPaisa),0) FROM goal_entry WHERE goalId = :goalId")
    suspend fun savedFor(goalId: Long): Long

    @Query("SELECT * FROM goal_entry WHERE goalId = :goalId ORDER BY epochDay DESC, id DESC")
    fun observeEntriesForGoal(goalId: Long): Flow<List<GoalEntryEntity>>

    @Query("UPDATE savings_goal SET archived = 1 WHERE id = :goalId")
    suspend fun archiveGoal(goalId: Long)

    @Query("SELECT * FROM savings_goal ORDER BY id ASC")
    suspend fun allGoalsOnce(): List<SavingsGoalEntity>

    @Query("SELECT * FROM goal_entry ORDER BY id ASC")
    suspend fun allEntriesOnce(): List<GoalEntryEntity>

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertGoalWithReplace(g: SavingsGoalEntity): Long

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertEntryWithReplace(e: GoalEntryEntity): Long

    @Query("DELETE FROM goal_entry")
    suspend fun clearAllEntries()

    @Query("DELETE FROM savings_goal")
    suspend fun clearAllGoals()
}
