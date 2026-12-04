package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SoulHistoryDao {

    @Query("SELECT * FROM soul_history ORDER BY timestamp DESC")
    fun getAllHistoryFlow(): Flow<List<SoulHistoryEntity>>

    @Query("SELECT * FROM soul_history ORDER BY timestamp DESC")
    suspend fun getAllHistory(): List<SoulHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(record: SoulHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHistory(records: List<SoulHistoryEntity>)

    @Query("DELETE FROM soul_history WHERE soulId = :soulId")
    suspend fun deleteHistoryById(soulId: String)

    @Query("DELETE FROM soul_history")
    suspend fun clearAllHistory()

    @Query("SELECT COUNT(*) FROM soul_history")
    suspend fun getHistoryCount(): Int
}
