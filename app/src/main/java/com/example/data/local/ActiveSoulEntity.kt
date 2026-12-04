package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.*

/**
 * Room entity representing the currently active soul being maintained.
 * Uses a single fixed slot (ID = "PRIMARY_ACTIVE_SOUL") so there is always
 * one continuous active existence persisted across app kills and restarts.
 */
@Entity(tableName = "active_soul")
data class ActiveSoulEntity(
    @PrimaryKey
    val slotId: String = PRIMARY_SLOT_ID,
    val soulId: String,
    val name: String,
    val age: Int,
    val occupation: String,
    val backstory: String,
    val personalityQuote: String,
    val traits: List<String>,
    val theme: LifeTheme,
    val hunger: Float,
    val energy: Float,
    val socialNeeds: Float = 65f,
    val sanity: Float,
    val physicalHealth: Float,
    val uniqueMeters: List<UniqueMeter>,
    val vices: List<ViceAction>,
    val isAlive: Boolean,
    val causeOfDeath: String?,
    val survivalSeconds: Long,
    val animState: CharacterAnimState,
    val currentThought: String,
    val thoughtTimerSeconds: Int,
    val inGameSeconds: Long,
    val lastSavedTimestamp: Long = System.currentTimeMillis()
) {
    companion object {
        const val PRIMARY_SLOT_ID = "PRIMARY_ACTIVE_SOUL"
    }

    fun toHumanSoul(): HumanSoul {
        return HumanSoul(
            id = soulId,
            name = name,
            age = age,
            occupation = occupation,
            backstory = backstory,
            personalityQuote = personalityQuote,
            traits = traits,
            theme = theme,
            hunger = hunger,
            energy = energy,
            socialNeeds = socialNeeds,
            sanity = sanity,
            physicalHealth = physicalHealth,
            uniqueMeters = uniqueMeters,
            vices = vices,
            isAlive = isAlive,
            causeOfDeath = causeOfDeath,
            survivalSeconds = survivalSeconds,
            animState = animState,
            currentThought = currentThought,
            thoughtTimerSeconds = thoughtTimerSeconds,
            activeCrisis = null // Crises are ephemeral and re-evaluated
        )
    }
}

fun HumanSoul.toActiveSoulEntity(inGameSeconds: Long): ActiveSoulEntity {
    return ActiveSoulEntity(
        slotId = ActiveSoulEntity.PRIMARY_SLOT_ID,
        soulId = id,
        name = name,
        age = age,
        occupation = occupation,
        backstory = backstory,
        personalityQuote = personalityQuote,
        traits = traits,
        theme = theme,
        hunger = hunger,
        energy = energy,
        socialNeeds = socialNeeds,
        sanity = sanity,
        physicalHealth = physicalHealth,
        uniqueMeters = uniqueMeters,
        vices = vices,
        isAlive = isAlive,
        causeOfDeath = causeOfDeath,
        survivalSeconds = survivalSeconds,
        animState = animState,
        currentThought = currentThought,
        thoughtTimerSeconds = thoughtTimerSeconds,
        inGameSeconds = inGameSeconds,
        lastSavedTimestamp = System.currentTimeMillis()
    )
}
