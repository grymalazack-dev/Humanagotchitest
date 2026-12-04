package com.example.data.local

import androidx.room.*
import com.example.model.LifeStage
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object (DAO) for [Human] entities.
 * Supports full CRUD operations (insert, read/fetch, update, delete) and
 * reactive Flow observation of current human stats.
 */
@Dao
interface HumanDao {

    // --- CREATE / INSERT ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHuman(human: Human)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHumans(humans: List<Human>)

    // --- READ / FETCH ---

    @Query("SELECT * FROM humans ORDER BY lastUpdated DESC")
    fun getAllHumansFlow(): Flow<List<Human>>

    @Query("SELECT * FROM humans ORDER BY lastUpdated DESC")
    suspend fun getAllHumans(): List<Human>

    @Query("SELECT * FROM humans WHERE id = :id LIMIT 1")
    fun getHumanByIdFlow(id: String): Flow<Human?>

    @Query("SELECT * FROM humans WHERE id = :id LIMIT 1")
    suspend fun getHumanById(id: String): Human?

    @Query("SELECT * FROM humans WHERE isActive = 1 LIMIT 1")
    fun getActiveHumanFlow(): Flow<Human?>

    @Query("SELECT * FROM humans WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveHuman(): Human?

    @Query(
        "SELECT id, name, health, happiness, currentLifeStage, hunger, energy, socialNeeds, vices, lastUpdated " +
            "FROM humans WHERE isActive = 1 LIMIT 1"
    )
    fun getCurrentHumanStatsFlow(): Flow<HumanStats?>

    @Query(
        "SELECT id, name, health, happiness, currentLifeStage, hunger, energy, socialNeeds, vices, lastUpdated " +
            "FROM humans WHERE isActive = 1 LIMIT 1"
    )
    suspend fun getCurrentHumanStats(): HumanStats?

    @Query("SELECT COUNT(*) FROM humans")
    suspend fun getHumanCount(): Int

    // --- UPDATE ---

    @Update
    suspend fun updateHuman(human: Human)

    @Query(
        "UPDATE humans SET health = :health, happiness = :happiness, " +
            "currentLifeStage = :lifeStage, lastUpdated = :timestamp WHERE id = :id"
    )
    suspend fun updateHumanStatus(
        id: String,
        health: Float,
        happiness: Float,
        lifeStage: LifeStage,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query(
        "UPDATE humans SET health = :health, happiness = :happiness, " +
            "hunger = :hunger, energy = :energy, socialNeeds = :socialNeeds, " +
            "lastUpdated = :timestamp WHERE id = :id"
    )
    suspend fun updateHumanStats(
        id: String,
        health: Float,
        happiness: Float,
        hunger: Float,
        energy: Float,
        socialNeeds: Float,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE humans SET isActive = 0")
    suspend fun clearActiveFlags()

    @Query("UPDATE humans SET isActive = 1 WHERE id = :id")
    suspend fun markHumanActive(id: String)

    @Transaction
    suspend fun setActiveHuman(id: String) {
        clearActiveFlags()
        markHumanActive(id)
    }

    // --- DELETE ---

    @Delete
    suspend fun deleteHuman(human: Human)

    @Query("DELETE FROM humans WHERE id = :id")
    suspend fun deleteHumanById(id: String)

    @Query("DELETE FROM humans")
    suspend fun clearAllHumans()
}
