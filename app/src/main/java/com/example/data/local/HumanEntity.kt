package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.HumanSoul
import com.example.model.LifeStage
import com.example.model.ViceAction
import java.util.UUID

/**
 * Core Room Entity representing a 'Human' in the Humanagotchi database.
 * Tracks name, age, hunger, energy, happiness, health, current life stage,
 * and a list of unique vices representing the virtual human's coping state.
 */
@Entity(tableName = "humans")
data class Human(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val age: Int = 28,
    val hunger: Float = 75f,
    val energy: Float = 70f,
    val happiness: Float = 70f,
    val vices: List<ViceAction> = emptyList(),
    val health: Float = 80f,
    val currentLifeStage: LifeStage = LifeStage.fromAge(age),
    val occupation: String = "",
    val socialNeeds: Float = 65f,
    val isActive: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis()
)

typealias HumanEntity = Human

/**
 * Lightweight projection containing the active human's current stats and life stage.
 */
data class HumanStats(
    val id: String,
    val name: String,
    val health: Float,
    val happiness: Float,
    val currentLifeStage: LifeStage,
    val hunger: Float,
    val energy: Float,
    val socialNeeds: Float,
    val vices: List<ViceAction> = emptyList(),
    val lastUpdated: Long
)

/**
 * Converts a [HumanSoul] simulation model into a persistent [Human] Room entity.
 */
fun HumanSoul.toHuman(isActive: Boolean = true): Human {
    return Human(
        id = id,
        name = name,
        age = age,
        hunger = hunger.coerceIn(0f, 100f),
        energy = energy.coerceIn(0f, 100f),
        happiness = happiness.coerceIn(0f, 100f),
        vices = vices,
        health = physicalHealth.coerceIn(0f, 100f),
        currentLifeStage = lifeStage,
        occupation = occupation,
        socialNeeds = socialNeeds.coerceIn(0f, 100f),
        isActive = isActive,
        lastUpdated = System.currentTimeMillis()
    )
}
