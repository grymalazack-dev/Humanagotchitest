package com.example.data.repository

import com.example.data.local.ActiveSoulDao
import com.example.data.local.ActiveSoulEntity
import com.example.data.local.SoulHistoryDao
import com.example.data.local.toActiveSoulEntity
import com.example.data.local.toHistoryEntity
import com.example.model.HumanSoul
import com.example.model.MemorialRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

import com.example.data.local.Character
import com.example.data.local.CharacterDao
import com.example.data.local.Human
import com.example.data.local.HumanDao
import com.example.data.local.HumanStats
import com.example.data.local.toCharacter
import com.example.data.local.toHuman
import kotlinx.coroutines.flow.emptyFlow

class SoulRepository(
    private val activeSoulDao: ActiveSoulDao,
    private val soulHistoryDao: SoulHistoryDao,
    private val characterDao: CharacterDao? = null,
    private val humanDao: HumanDao? = null
) {

    /**
     * Reactive stream of all Human entities persisted in Room.
     */
    val allHumansFlow: Flow<List<Human>> =
        humanDao?.getAllHumansFlow() ?: emptyFlow()

    /**
     * Reactive stream of the currently active Human entity.
     */
    val activeHumanFlow: Flow<Human?> =
        humanDao?.getActiveHumanFlow() ?: emptyFlow()

    /**
     * Reactive stream of the active human's current vital stats projection.
     */
    val currentHumanStatsFlow: Flow<HumanStats?> =
        humanDao?.getCurrentHumanStatsFlow() ?: emptyFlow()

    /**
     * Reactive stream of all Character entities with unique personality and vice attributes.
     */
    val allCharactersFlow: Flow<List<Character>> =
        characterDao?.getAllCharactersFlow() ?: emptyFlow()

    /**
     * Reactive stream of the currently active Character entity.
     */
    val activeCharacterFlow: Flow<Character?> =
        characterDao?.getActiveCharacterFlow() ?: emptyFlow()

    /**
     * Reactive stream of the raw ActiveSoulEntity directly from the Room database.
     */
    val activeSoulEntityFlow: Flow<ActiveSoulEntity?> = activeSoulDao.getActiveSoulFlow()

    /**
     * Reactive stream of the currently active soul, emitting updates whenever database changes.
     */
    val activeSoulFlow: Flow<HumanSoul?> = activeSoulEntityFlow.map { entity ->
        entity?.toHumanSoul()
    }

    /**
     * Reactive stream of all soul history and memorials, sorted descending by date.
     */
    val historyFlow: Flow<List<MemorialRecord>> = soulHistoryDao.getAllHistoryFlow().map { list ->
        list.map { it.toMemorialRecord() }
    }

    /**
     * Reads the current active soul entity from Room.
     */
    suspend fun getActiveSoulEntity(): ActiveSoulEntity? = withContext(Dispatchers.IO) {
        activeSoulDao.getActiveSoul()
    }

    /**
     * Persists or updates the active soul and its simulated in-game clock into Room.
     */
    suspend fun saveActiveSoul(soul: HumanSoul, inGameSeconds: Long) = withContext(Dispatchers.IO) {
        val entity = soul.toActiveSoulEntity(inGameSeconds)
        activeSoulDao.insertOrUpdate(entity)
        characterDao?.insertCharacter(soul.toCharacter(isCurrentlyActive = true))
        humanDao?.let { hDao ->
            hDao.clearActiveFlags()
            hDao.insertHuman(soul.toHuman(isActive = true))
        }
    }

    /**
     * Updates character vitals (hunger, energy, stress/sanity) directly in the Room database.
     * Stress reduction corresponds to an increase in sanity.
     */
    suspend fun updateVitals(
        hungerDelta: Float = 0f,
        energyDelta: Float = 0f,
        socialDelta: Float = 0f,
        stressReduction: Float = 0f,
        newAnimState: com.example.model.CharacterAnimState? = null,
        newThought: String? = null
    ): ActiveSoulEntity? = withContext(Dispatchers.IO) {
        val current = activeSoulDao.getActiveSoul() ?: return@withContext null
        val updated = current.copy(
            hunger = (current.hunger + hungerDelta).coerceIn(0f, 100f),
            energy = (current.energy + energyDelta).coerceIn(0f, 100f),
            socialNeeds = (current.socialNeeds + socialDelta).coerceIn(0f, 100f),
            sanity = (current.sanity + stressReduction).coerceIn(0f, 100f),
            animState = newAnimState ?: current.animState,
            currentThought = newThought ?: current.currentThought,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        activeSoulDao.insertOrUpdate(updated)
        characterDao?.let { cDao ->
            val char = cDao.getCharacterById(current.soulId)
            if (char != null) {
                cDao.insertCharacter(
                    char.copy(
                        energy = updated.energy,
                        hunger = updated.hunger,
                        socialNeeds = updated.socialNeeds,
                        stress = (100f - updated.sanity).coerceIn(0f, 100f),
                        physicalHealth = updated.physicalHealth
                    )
                )
            }
        }
        humanDao?.let { hDao ->
            val existingHuman = hDao.getHumanById(current.soulId)
            val happinessScore = updated.toHumanSoul().happiness
            if (existingHuman != null) {
                hDao.insertHuman(
                    existingHuman.copy(
                        health = updated.physicalHealth,
                        happiness = happinessScore,
                        hunger = updated.hunger,
                        energy = updated.energy,
                        socialNeeds = updated.socialNeeds,
                        isActive = true,
                        lastUpdated = System.currentTimeMillis()
                    )
                )
            } else {
                hDao.insertHuman(updated.toHumanSoul().toHuman(isActive = true))
            }
        }
        updated
    }

    /**
     * Feed action: boosts hunger, reduces stress in Room database.
     */
    suspend fun feedCharacter(
        hungerGain: Float = 35f,
        stressReduction: Float = 10f
    ): ActiveSoulEntity? = updateVitals(
        hungerDelta = hungerGain,
        stressReduction = stressReduction,
        newAnimState = com.example.model.CharacterAnimState.HAPPY,
        newThought = "Enjoyed a hearty meal. Full and nourished!"
    )

    /**
     * Sleep action: restores energy, reduces stress in Room database.
     */
    suspend fun sleepCharacter(
        energyGain: Float = 40f,
        stressReduction: Float = 15f
    ): ActiveSoulEntity? = updateVitals(
        energyDelta = energyGain,
        stressReduction = stressReduction,
        newAnimState = com.example.model.CharacterAnimState.SLEEPING,
        newThought = "Zzz... catching up on deep rest."
    )

    /**
     * Socialize action: fulfills social connection needs, boosts sanity in Room database.
     */
    suspend fun socializeCharacter(
        socialGain: Float = 35f,
        stressReduction: Float = 15f
    ): ActiveSoulEntity? = updateVitals(
        socialDelta = socialGain,
        stressReduction = stressReduction,
        energyDelta = -5f,
        newAnimState = com.example.model.CharacterAnimState.SOCIALIZING,
        newThought = "Reached out to a confidant. The burden feels shared."
    )

    /**
     * Relax action: reduces stress significantly, restores mild energy in Room database.
     */
    suspend fun relaxCharacter(
        stressReduction: Float = 30f,
        energyGain: Float = 5f
    ): ActiveSoulEntity? = updateVitals(
        energyDelta = energyGain,
        stressReduction = stressReduction,
        newAnimState = com.example.model.CharacterAnimState.IDLE,
        newThought = "Mind is calm and grounded. Stress washed away."
    )

    /**
     * Clears the active soul from Room.
     */
    suspend fun clearActiveSoul() = withContext(Dispatchers.IO) {
        activeSoulDao.clearActiveSoul()
    }

    /**
     * Reads the complete memorial history from Room.
     */
    suspend fun getAllHistory(): List<MemorialRecord> = withContext(Dispatchers.IO) {
        soulHistoryDao.getAllHistory().map { it.toMemorialRecord() }
    }

    /**
     * Saves a deceased or departed soul record to the memorial history.
     */
    suspend fun saveMemorial(record: MemorialRecord) = withContext(Dispatchers.IO) {
        soulHistoryDao.insertHistory(record.toHistoryEntity())
    }

    /**
     * Seeds initial default memorial records if the history table is completely empty.
     */
    suspend fun seedInitialHistoryIfEmpty(samples: List<MemorialRecord>) = withContext(Dispatchers.IO) {
        if (soulHistoryDao.getHistoryCount() == 0) {
            val entities = samples.map { it.toHistoryEntity() }
            soulHistoryDao.insertAllHistory(entities)
        }
    }

    /**
     * Saves or updates a Character entity in the Room database.
     */
    suspend fun saveCharacter(character: Character) = withContext(Dispatchers.IO) {
        characterDao?.insertCharacter(character)
    }

    /**
     * Reads a specific Character entity by ID.
     */
    suspend fun getCharacterById(id: String): Character? = withContext(Dispatchers.IO) {
        characterDao?.getCharacterById(id)
    }

    /**
     * Sets a Character as the active Sim.
     */
    suspend fun setActiveCharacter(id: String) = withContext(Dispatchers.IO) {
        characterDao?.setActiveCharacter(id)
    }

    /**
     * Seeds initial Character records in Room if table is empty.
     */
    suspend fun seedInitialCharactersIfEmpty(archetypes: List<HumanSoul>) = withContext(Dispatchers.IO) {
        if (characterDao != null && characterDao.getCharacterCount() == 0) {
            val entities = archetypes.mapIndexed { index, soul ->
                soul.toCharacter(isCurrentlyActive = index == 0)
            }
            characterDao.insertAll(entities)
        }
        if (humanDao != null && humanDao.getHumanCount() == 0) {
            val humans = archetypes.mapIndexed { index, soul ->
                soul.toHuman(isActive = index == 0)
            }
            humanDao.insertAllHumans(humans)
        }
    }

    /**
     * Inserts or updates a Human entity in Room.
     */
    suspend fun saveHuman(human: Human) = withContext(Dispatchers.IO) {
        humanDao?.insertHuman(human)
    }

    /**
     * Fetches a Human entity by ID.
     */
    suspend fun getHumanById(id: String): Human? = withContext(Dispatchers.IO) {
        humanDao?.getHumanById(id)
    }

    /**
     * Fetches the currently active Human entity.
     */
    suspend fun getActiveHuman(): Human? = withContext(Dispatchers.IO) {
        humanDao?.getActiveHuman()
    }

    /**
     * Fetches all Human entities persisted in Room.
     */
    suspend fun getAllHumans(): List<Human> = withContext(Dispatchers.IO) {
        humanDao?.getAllHumans() ?: emptyList()
    }

    /**
     * Fetches the active human's current vital stats snapshot.
     */
    suspend fun getCurrentHumanStats(): HumanStats? = withContext(Dispatchers.IO) {
        humanDao?.getCurrentHumanStats()
    }

    /**
     * Updates an existing Human entity in Room.
     */
    suspend fun updateHuman(human: Human) = withContext(Dispatchers.IO) {
        humanDao?.updateHuman(human)
    }

    /**
     * Updates vital stats directly for a specific Human ID in Room.
     */
    suspend fun updateHumanStats(
        id: String,
        health: Float,
        happiness: Float,
        hunger: Float,
        energy: Float,
        socialNeeds: Float
    ) = withContext(Dispatchers.IO) {
        humanDao?.updateHumanStats(
            id = id,
            health = health,
            happiness = happiness,
            hunger = hunger,
            energy = energy,
            socialNeeds = socialNeeds
        )
    }

    /**
     * Sets a Human as active in Room.
     */
    suspend fun setActiveHuman(id: String) = withContext(Dispatchers.IO) {
        humanDao?.setActiveHuman(id)
    }

    /**
     * Deletes a Human entity by ID.
     */
    suspend fun deleteHumanById(id: String) = withContext(Dispatchers.IO) {
        humanDao?.deleteHumanById(id)
    }
}
