package com.example.sim

import android.content.Context
import com.example.data.local.Human
import com.example.model.HumanSoul
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Prestige tier for a Humanagotchi achievement badge.
 */
enum class MilestoneTier(
    val displayName: String,
    val accentColorHex: Long
) {
    BRONZE("Bronze", 0xFFCD7F32),
    SILVER("Silver", 0xFFC0C0C0),
    GOLD("Gold", 0xFFFFD600),
    PRISMATIC("Prismatic", 0xFF00E5FF)
}

/**
 * Achievement badge definition and unlock state.
 */
data class HumanagotchiMilestone(
    val id: String,
    val title: String,
    val description: String,
    val badgeEmoji: String,
    val tier: MilestoneTier,
    val conditionSummary: String,
    val isUnlocked: Boolean = false,
    val unlockedAtMillis: Long? = null
)

/**
 * Evaluates survival milestones (including 7 days of survival) and high stability thresholds,
 * unlocking unique visual badges and persisting unlock state across sessions when [Context] is provided.
 */
class MilestoneTracker(
    context: Context? = null
) {
    private val prefs = context?.applicationContext
        ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _milestones = MutableStateFlow(loadInitialMilestones())
    val milestones: StateFlow<List<HumanagotchiMilestone>> = _milestones.asStateFlow()

    private val _recentlyUnlocked = MutableStateFlow<HumanagotchiMilestone?>(null)
    val recentlyUnlocked: StateFlow<HumanagotchiMilestone?> = _recentlyUnlocked.asStateFlow()

    private var consecutiveHighStabilityCount: Int = 0
    private var resolvedEventsCount: Int = 0

    val unlockedCount: Int
        get() = _milestones.value.count { it.isUnlocked }

    /**
     * Evaluates a live [HumanSoul] against survival duration and stability thresholds.
     * Returns any newly unlocked [HumanagotchiMilestone] badges during this evaluation.
     */
    fun evaluateProgress(
        soul: HumanSoul,
        elapsedSimulatedSeconds: Long,
        resolvedCrisisOrDilemma: Boolean = false
    ): List<HumanagotchiMilestone> {
        if (!soul.isAlive) return emptyList()

        if (resolvedCrisisOrDilemma) {
            resolvedEventsCount++
        }

        val stability = soul.overallWellbeing
        if (stability >= HIGH_STABILITY_THRESHOLD) {
            consecutiveHighStabilityCount++
        } else {
            consecutiveHighStabilityCount = 0
        }

        val survivalDays = (elapsedSimulatedSeconds / SECONDS_PER_DAY).toInt()
        return unlockMatching(
            survivalDays = survivalDays,
            stability = stability,
            hunger = soul.hunger,
            energy = soul.energy,
            happiness = soul.happiness,
            health = soul.physicalHealth,
            hasCriticalUniqueMeter = soul.uniqueMeters.any { it.isCritical }
        )
    }

    /**
     * Evaluates a Room [Human] entity against survival days and stability thresholds.
     */
    fun evaluateHuman(
        human: Human,
        survivalDays: Int,
        resolvedDilemma: Boolean = false
    ): List<HumanagotchiMilestone> {
        if (resolvedDilemma) {
            resolvedEventsCount++
        }
        val stability = ((human.hunger + human.energy + human.happiness + human.health) / 4f)
            .coerceIn(0f, 100f)
        if (stability >= HIGH_STABILITY_THRESHOLD) {
            consecutiveHighStabilityCount++
        } else {
            consecutiveHighStabilityCount = 0
        }

        return unlockMatching(
            survivalDays = survivalDays,
            stability = stability,
            hunger = human.hunger,
            energy = human.energy,
            happiness = human.happiness,
            health = human.health,
            hasCriticalUniqueMeter = false
        )
    }

    private fun unlockMatching(
        survivalDays: Int,
        stability: Float,
        hunger: Float,
        energy: Float,
        happiness: Float,
        health: Float,
        hasCriticalUniqueMeter: Boolean
    ): List<HumanagotchiMilestone> {
        val current = _milestones.value
        val alreadyUnlockedCount = current.count { it.isUnlocked }
        val now = System.currentTimeMillis()
        val newlyUnlocked = mutableListOf<HumanagotchiMilestone>()

        val updated = current.map { milestone ->
            if (milestone.isUnlocked) {
                milestone
            } else {
                val conditionMet = when (milestone.id) {
                    ID_FIRST_DAY_SURVIVOR -> survivalDays >= 1
                    ID_SEVEN_DAY_SURVIVOR -> survivalDays >= 7
                    ID_ZEN_STABILITY -> (stability >= 85f && !hasCriticalUniqueMeter) ||
                        (stability >= HIGH_STABILITY_THRESHOLD && consecutiveHighStabilityCount >= 3)
                    ID_PEAK_VITALITY -> stability >= 90f &&
                        hunger >= 85f &&
                        energy >= 85f &&
                        happiness >= 85f &&
                        !hasCriticalUniqueMeter
                    ID_CRISIS_SURVIVOR -> resolvedEventsCount >= 1 && health >= 50f
                    ID_MASTER_CARETAKER -> (alreadyUnlockedCount + newlyUnlocked.size >= 4) ||
                        (survivalDays >= 7 && stability >= HIGH_STABILITY_THRESHOLD)
                    else -> false
                }

                if (conditionMet) {
                    val unlocked = milestone.copy(isUnlocked = true, unlockedAtMillis = now)
                    newlyUnlocked.add(unlocked)
                    persistUnlock(unlocked.id, now)
                    unlocked
                } else {
                    milestone
                }
            }
        }

        if (newlyUnlocked.isNotEmpty()) {
            _milestones.value = updated
            _recentlyUnlocked.value = newlyUnlocked.last()
        }

        return newlyUnlocked
    }

    fun clearRecentlyUnlocked() {
        _recentlyUnlocked.value = null
    }

    fun resetAll() {
        consecutiveHighStabilityCount = 0
        resolvedEventsCount = 0
        prefs?.edit()?.clear()?.apply()
        _milestones.value = defaultMilestones
        _recentlyUnlocked.value = null
    }

    private fun loadInitialMilestones(): List<HumanagotchiMilestone> {
        if (prefs == null) return defaultMilestones
        return defaultMilestones.map { milestone ->
            val unlockedAt = prefs.getLong("${KEY_PREFIX}${milestone.id}", -1L)
            if (unlockedAt > 0L) {
                milestone.copy(isUnlocked = true, unlockedAtMillis = unlockedAt)
            } else {
                milestone
            }
        }
    }

    private fun persistUnlock(id: String, timestamp: Long) {
        prefs?.edit()?.putLong("${KEY_PREFIX}$id", timestamp)?.apply()
    }

    companion object {
        const val SECONDS_PER_DAY = 86_400L
        const val HIGH_STABILITY_THRESHOLD = 80f

        const val ID_FIRST_DAY_SURVIVOR = "first_day_survivor"
        const val ID_SEVEN_DAY_SURVIVOR = "seven_day_survivor"
        const val ID_ZEN_STABILITY = "zen_stability"
        const val ID_PEAK_VITALITY = "peak_vitality"
        const val ID_CRISIS_SURVIVOR = "crisis_survivor"
        const val ID_MASTER_CARETAKER = "master_caretaker"

        private const val PREFS_NAME = "humanagotchi_milestones"
        private const val KEY_PREFIX = "unlocked_"

        val defaultMilestones: List<HumanagotchiMilestone> = listOf(
            HumanagotchiMilestone(
                id = ID_FIRST_DAY_SURVIVOR,
                title = "First Sunrise",
                description = "Guided your human safely through their first full 24 hours.",
                badgeEmoji = "🌱",
                tier = MilestoneTier.BRONZE,
                conditionSummary = "Survive 1 simulated day"
            ),
            HumanagotchiMilestone(
                id = ID_SEVEN_DAY_SURVIVOR,
                title = "7-Day Survivor",
                description = "Sustained a full week of survival against hunger, fatigue, and chaos.",
                badgeEmoji = "🏆",
                tier = MilestoneTier.GOLD,
                conditionSummary = "Reach 7 days of survival"
            ),
            HumanagotchiMilestone(
                id = ID_ZEN_STABILITY,
                title = "Zen Equilibrium",
                description = "Maintained high emotional and physical stability without critical warnings.",
                badgeEmoji = "💎",
                tier = MilestoneTier.SILVER,
                conditionSummary = "85%+ stability (or 80%+ sustained)"
            ),
            HumanagotchiMilestone(
                id = ID_PEAK_VITALITY,
                title = "Peak Vitality",
                description = "Achieved harmonious peak hunger, energy, and happiness simultaneously.",
                badgeEmoji = "⚡",
                tier = MilestoneTier.PRISMATIC,
                conditionSummary = "90%+ stability & all core vitals >= 85%"
            ),
            HumanagotchiMilestone(
                id = ID_CRISIS_SURVIVOR,
                title = "Unbreakable Spirit",
                description = "Navigated a life dilemma or crisis while keeping health above 50%.",
                badgeEmoji = "🛡️",
                tier = MilestoneTier.SILVER,
                conditionSummary = "Resolve a dilemma/crisis cleanly"
            ),
            HumanagotchiMilestone(
                id = ID_MASTER_CARETAKER,
                title = "Humanagotchi Legend",
                description = "Mastered long-term survival and thriving psychological equilibrium.",
                badgeEmoji = "👑",
                tier = MilestoneTier.PRISMATIC,
                conditionSummary = "Unlock 4 badges or 7 days @ 80%+ stability"
            )
        )
    }
}
