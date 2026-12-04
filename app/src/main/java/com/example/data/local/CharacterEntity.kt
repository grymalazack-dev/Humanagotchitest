package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.HumanSoul

/**
 * Room entity representing an individual Sim character in the database.
 * Includes distinct qualitative attributes such as 'personality' and 'vice'
 * to differentiate individual sims beyond just their primary numerical stats.
 */
@Entity(tableName = "characters")
data class Character(
    @PrimaryKey
    val id: String,
    val name: String,
    val age: Int,
    val occupation: String,
    val personality: String,
    val vice: String,
    val backstory: String,
    val personalityQuote: String,
    val traits: List<String> = emptyList(),
    val energy: Float = 70f,
    val hunger: Float = 75f,
    val socialNeeds: Float = 65f,
    val stress: Float = 35f,
    val physicalHealth: Float = 80f,
    val uniqueConditionName: String = "",
    val uniqueConditionValue: Float = 50f,
    val roomType: String = "CLASSROOM",
    val isCurrentlyActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

typealias CharacterEntity = Character

/**
 * Extension to convert a HumanSoul domain model into a persistent Character entity.
 */
fun HumanSoul.toCharacter(isCurrentlyActive: Boolean = true): Character {
    val primaryViceLabel = vices.firstOrNull()?.let { "${it.iconEmoji} ${it.title}" }
        ?: "Coping Mechanism"

    val primaryPersonality = when {
        traits.isNotEmpty() -> traits.joinToString(", ")
        else -> occupation
    }

    val primaryCondition = uniqueMeters.firstOrNull()

    return Character(
        id = id,
        name = name,
        age = age,
        occupation = occupation,
        personality = primaryPersonality,
        vice = primaryViceLabel,
        backstory = backstory,
        personalityQuote = personalityQuote,
        traits = traits,
        energy = energy,
        hunger = hunger,
        socialNeeds = socialNeeds,
        stress = (100f - sanity).coerceIn(0f, 100f),
        physicalHealth = physicalHealth,
        uniqueConditionName = primaryCondition?.name ?: "",
        uniqueConditionValue = primaryCondition?.value ?: 50f,
        roomType = theme.roomType.name,
        isCurrentlyActive = isCurrentlyActive,
        createdAt = System.currentTimeMillis()
    )
}
