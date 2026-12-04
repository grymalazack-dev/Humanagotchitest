package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.Human
import com.example.data.local.HumanDao
import com.example.data.local.HumanStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Repository contract for persisting and loading [Human] state backed by [AppDatabase].
 */
interface GameRepository {
    val activeHumanFlow: Flow<Human?>
    val allHumansFlow: Flow<List<Human>>
    val currentHumanStatsFlow: Flow<HumanStats?>

    suspend fun saveHuman(human: Human)
    suspend fun loadActiveHuman(): Human?
    suspend fun loadHumanById(id: String): Human?
    suspend fun loadAllHumans(): List<Human>
    suspend fun updateHuman(human: Human)
    suspend fun updateHumanStats(
        id: String,
        health: Float,
        happiness: Float,
        hunger: Float,
        energy: Float,
        socialNeeds: Float
    )
    suspend fun setActiveHuman(id: String)
    suspend fun deleteHumanById(id: String)
    suspend fun clearAllHumans()
}

/**
 * Room-backed [GameRepository] implementation using the injected [AppDatabase]
 * so [Human] state persists reliably across app restarts.
 */
class GameRepositoryImpl(
    private val appDatabase: AppDatabase
) : GameRepository {

    private val humanDao: HumanDao
        get() = appDatabase.humanDao()

    override val activeHumanFlow: Flow<Human?> =
        humanDao.getActiveHumanFlow()

    override val allHumansFlow: Flow<List<Human>> =
        humanDao.getAllHumansFlow()

    override val currentHumanStatsFlow: Flow<HumanStats?> =
        humanDao.getCurrentHumanStatsFlow()

    override suspend fun saveHuman(human: Human) = withContext(Dispatchers.IO) {
        appDatabase.withTransaction {
            val entityToSave = human.copy(lastUpdated = System.currentTimeMillis())
            if (entityToSave.isActive) {
                humanDao.clearActiveFlags()
            }
            humanDao.insertHuman(entityToSave)
        }
    }

    override suspend fun loadActiveHuman(): Human? = withContext(Dispatchers.IO) {
        humanDao.getActiveHuman() ?: humanDao.getAllHumans().firstOrNull()
    }

    override suspend fun loadHumanById(id: String): Human? = withContext(Dispatchers.IO) {
        humanDao.getHumanById(id)
    }

    override suspend fun loadAllHumans(): List<Human> = withContext(Dispatchers.IO) {
        humanDao.getAllHumans()
    }

    override suspend fun updateHuman(human: Human) = withContext(Dispatchers.IO) {
        val updated = human.copy(lastUpdated = System.currentTimeMillis())
        if (humanDao.getHumanById(updated.id) == null) {
            humanDao.insertHuman(updated)
        } else {
            humanDao.updateHuman(updated)
        }
    }

    override suspend fun updateHumanStats(
        id: String,
        health: Float,
        happiness: Float,
        hunger: Float,
        energy: Float,
        socialNeeds: Float
    ) = withContext(Dispatchers.IO) {
        humanDao.updateHumanStats(
            id = id,
            health = health,
            happiness = happiness,
            hunger = hunger,
            energy = energy,
            socialNeeds = socialNeeds
        )
    }

    override suspend fun setActiveHuman(id: String) = withContext(Dispatchers.IO) {
        humanDao.setActiveHuman(id)
    }

    override suspend fun deleteHumanById(id: String) = withContext(Dispatchers.IO) {
        humanDao.deleteHumanById(id)
    }

    override suspend fun clearAllHumans() = withContext(Dispatchers.IO) {
        humanDao.clearAllHumans()
    }
}

typealias RoomGameRepository = GameRepositoryImpl
