package com.example.sim

import com.example.data.local.Human
import com.example.model.CharacterAnimState
import com.example.model.HumanSoul
import com.example.model.MeterDirection
import com.example.model.UniqueMeter
import com.example.model.ViceAction

/**
 * Configurable rate constants governing how a virtual human's vital stats evolve over time.
 */
data class SimulationRules(
    val hungerDecayPerSec: Float = 0.35f,
    val awakeEnergyDecayPerSec: Float = 0.28f,
    val sleepEnergyRecoveryPerSec: Float = 2.5f,
    val socialDecayPerSec: Float = 0.16f,
    val baseHappinessDecayPerSec: Float = 0.12f,
    val lowHungerThreshold: Float = 20f,
    val lowEnergyThreshold: Float = 15f,
    val lowSocialThreshold: Float = 20f,
    val starvationHappinessPenaltyPerSec: Float = 0.40f,
    val exhaustionHappinessPenaltyPerSec: Float = 0.50f,
    val isolationHappinessPenaltyPerSec: Float = 0.35f,
    val criticalUniqueMeterHappinessPenaltyPerSec: Float = 0.50f,
    val thrivingThreshold: Float = 70f,
    val thrivingHappinessRecoveryPerSec: Float = 0.15f,
    val starvationHealthDecayPerSec: Float = 1.0f,
    val exhaustionHealthDecayPerSec: Float = 0.8f,
    val miseryHealthDecayPerSec: Float = 1.2f
)

/**
 * Snapshot produced by advancing a [HumanSoul]'s vitals for a simulation tick.
 */
data class VitalTickResult(
    val hunger: Float,
    val energy: Float,
    val socialNeeds: Float,
    val sanity: Float,
    val health: Float,
    val uniqueMeters: List<UniqueMeter>
)

/**
 * Core simulation rules engine defining how hunger, energy, social needs,
 * happiness, and health change over time for [Human] and [HumanSoul] states.
 */
class GameEngine(
    val rules: SimulationRules = SimulationRules()
) {

    /**
     * Hunger steadily depletes over time as metabolism burns calories.
     */
    fun calculateNextHunger(currentHunger: Float, elapsedSeconds: Float): Float {
        if (elapsedSeconds <= 0f) return currentHunger.coerceIn(0f, 100f)
        return (currentHunger - (rules.hungerDecayPerSec * elapsedSeconds)).coerceIn(0f, 100f)
    }

    /**
     * Energy drains while awake and recovers steadily while sleeping.
     */
    fun calculateNextEnergy(
        currentEnergy: Float,
        isSleeping: Boolean,
        elapsedSeconds: Float
    ): Float {
        if (elapsedSeconds <= 0f) return currentEnergy.coerceIn(0f, 100f)
        val delta = if (isSleeping) {
            rules.sleepEnergyRecoveryPerSec * elapsedSeconds
        } else {
            -(rules.awakeEnergyDecayPerSec * elapsedSeconds)
        }
        return (currentEnergy + delta).coerceIn(0f, 100f)
    }

    /**
     * Social connection gradually decays over time without interaction.
     */
    fun calculateNextSocialNeeds(currentSocial: Float, elapsedSeconds: Float): Float {
        if (elapsedSeconds <= 0f) return currentSocial.coerceIn(0f, 100f)
        return (currentSocial - (rules.socialDecayPerSec * elapsedSeconds)).coerceIn(0f, 100f)
    }

    /**
     * Happiness erodes slowly by default and drops sharply when hunger, energy,
     * social needs, or unique vices/meters enter critical thresholds.
     * When all core needs are thriving (>= 70%), happiness gently recovers.
     */
    fun calculateNextHappiness(
        currentHappiness: Float,
        hunger: Float,
        energy: Float,
        socialNeeds: Float = 65f,
        criticalUniqueMetersCount: Int = 0,
        elapsedSeconds: Float
    ): Float {
        if (elapsedSeconds <= 0f) return currentHappiness.coerceIn(0f, 100f)

        var deltaPerSec = 0f

        if (hunger < rules.lowHungerThreshold) {
            deltaPerSec -= rules.starvationHappinessPenaltyPerSec
        }
        if (energy < rules.lowEnergyThreshold) {
            deltaPerSec -= rules.exhaustionHappinessPenaltyPerSec
        }
        if (socialNeeds < rules.lowSocialThreshold) {
            deltaPerSec -= rules.isolationHappinessPenaltyPerSec
        }
        if (criticalUniqueMetersCount > 0) {
            deltaPerSec -= rules.criticalUniqueMeterHappinessPenaltyPerSec * criticalUniqueMetersCount
        }

        // Baseline drift: thrive when all primary needs are high; otherwise mild boredom/drift
        deltaPerSec += if (
            hunger >= rules.thrivingThreshold &&
            energy >= rules.thrivingThreshold &&
            socialNeeds >= rules.thrivingThreshold &&
            criticalUniqueMetersCount == 0
        ) {
            rules.thrivingHappinessRecoveryPerSec
        } else {
            -rules.baseHappinessDecayPerSec
        }

        return (currentHappiness + (deltaPerSec * elapsedSeconds)).coerceIn(0f, 100f)
    }

    /**
     * Physical health degrades when hunger, energy, or happiness/sanity hit zero.
     */
    fun calculateNextHealth(
        currentHealth: Float,
        hunger: Float,
        energy: Float,
        happinessOrSanity: Float,
        elapsedSeconds: Float
    ): Float {
        if (elapsedSeconds <= 0f) return currentHealth.coerceIn(0f, 100f)
        var healthDelta = 0f
        if (hunger <= 0f) healthDelta -= rules.starvationHealthDecayPerSec * elapsedSeconds
        if (energy <= 0f) healthDelta -= rules.exhaustionHealthDecayPerSec * elapsedSeconds
        if (happinessOrSanity <= 0f) healthDelta -= rules.miseryHealthDecayPerSec * elapsedSeconds
        return (currentHealth + healthDelta).coerceIn(0f, 100f)
    }

    /**
     * Advances a [Human] Room entity by [elapsedSeconds] according to the simulation rules.
     */
    fun advanceHuman(
        human: Human,
        isSleeping: Boolean = false,
        elapsedSeconds: Float = 1f
    ): Human {
        val nextHunger = calculateNextHunger(human.hunger, elapsedSeconds)
        val nextEnergy = calculateNextEnergy(human.energy, isSleeping, elapsedSeconds)
        val nextSocial = calculateNextSocialNeeds(human.socialNeeds, elapsedSeconds)
        val nextHappiness = calculateNextHappiness(
            currentHappiness = human.happiness,
            hunger = nextHunger,
            energy = nextEnergy,
            socialNeeds = nextSocial,
            elapsedSeconds = elapsedSeconds
        )
        val nextHealth = calculateNextHealth(
            currentHealth = human.health,
            hunger = nextHunger,
            energy = nextEnergy,
            happinessOrSanity = nextHappiness,
            elapsedSeconds = elapsedSeconds
        )

        return human.copy(
            hunger = nextHunger,
            energy = nextEnergy,
            socialNeeds = nextSocial,
            happiness = nextHappiness,
            health = nextHealth,
            lastUpdated = System.currentTimeMillis()
        )
    }

    /**
     * Applies a specific [ViceAction] to a [Human], trading physical health or energy
     * for an immediate surge in happiness.
     */
    fun applyVice(human: Human, vice: ViceAction): Human {
        val nextHappiness = (human.happiness + vice.satisfactionGain).coerceIn(0f, 100f)
        val nextHealth = (human.health + vice.healthImpact).coerceIn(0f, 100f)
        val nextEnergy = (human.energy + vice.energyImpact).coerceIn(0f, 100f)
        return human.copy(
            happiness = nextHappiness,
            health = nextHealth,
            energy = nextEnergy,
            lastUpdated = System.currentTimeMillis()
        )
    }

    /**
     * Advances all core vitals and unique meters for a [HumanSoul] tick.
     */
    fun advanceSoulVitals(soul: HumanSoul, speedMultiplier: Float): VitalTickResult {
        val isSleeping = soul.animState == CharacterAnimState.SLEEPING
        val newHunger = calculateNextHunger(soul.hunger, speedMultiplier)
        val newEnergy = calculateNextEnergy(soul.energy, isSleeping, speedMultiplier)
        val newSocialNeeds = calculateNextSocialNeeds(soul.socialNeeds, speedMultiplier)

        val updatedUniqueMeters = soul.uniqueMeters.map { meter ->
            val delta = meter.decayRatePerSec * speedMultiplier
            val updatedVal = when (meter.direction) {
                MeterDirection.DECAYS_DOWN -> (meter.value - delta).coerceIn(0f, 100f)
                MeterDirection.ACCUMULATES_UP -> (meter.value + delta).coerceIn(0f, 100f)
            }
            meter.copy(value = updatedVal)
        }

        val criticalCount = updatedUniqueMeters.count { it.isCritical }
        var sanityDelta = 0f
        if (newHunger < rules.lowHungerThreshold) sanityDelta -= rules.starvationHappinessPenaltyPerSec * speedMultiplier
        if (newEnergy < rules.lowEnergyThreshold) sanityDelta -= rules.exhaustionHappinessPenaltyPerSec * speedMultiplier
        if (newSocialNeeds < rules.lowSocialThreshold) sanityDelta -= rules.isolationHappinessPenaltyPerSec * speedMultiplier
        if (criticalCount > 0) {
            sanityDelta -= (rules.criticalUniqueMeterHappinessPenaltyPerSec * criticalCount) * speedMultiplier
        }
        if (newHunger >= rules.thrivingThreshold &&
            newEnergy >= rules.thrivingThreshold &&
            newSocialNeeds >= rules.thrivingThreshold &&
            criticalCount == 0
        ) {
            sanityDelta += rules.thrivingHappinessRecoveryPerSec * speedMultiplier
        }

        val newSanity = (soul.sanity + sanityDelta).coerceIn(0f, 100f)
        val newHealth = calculateNextHealth(
            currentHealth = soul.physicalHealth,
            hunger = newHunger,
            energy = newEnergy,
            happinessOrSanity = newSanity,
            elapsedSeconds = speedMultiplier
        )

        return VitalTickResult(
            hunger = newHunger,
            energy = newEnergy,
            socialNeeds = newSocialNeeds,
            sanity = newSanity,
            health = newHealth,
            uniqueMeters = updatedUniqueMeters
        )
    }

    companion object {
        private val defaultEngine = GameEngine()

        fun calculateNextHunger(currentHunger: Float, elapsedSeconds: Float): Float =
            defaultEngine.calculateNextHunger(currentHunger, elapsedSeconds)

        fun calculateNextEnergy(currentEnergy: Float, isSleeping: Boolean, elapsedSeconds: Float): Float =
            defaultEngine.calculateNextEnergy(currentEnergy, isSleeping, elapsedSeconds)

        fun calculateNextSocialNeeds(currentSocial: Float, elapsedSeconds: Float): Float =
            defaultEngine.calculateNextSocialNeeds(currentSocial, elapsedSeconds)

        fun calculateNextHappiness(
            currentHappiness: Float,
            hunger: Float,
            energy: Float,
            socialNeeds: Float = 65f,
            criticalUniqueMetersCount: Int = 0,
            elapsedSeconds: Float
        ): Float = defaultEngine.calculateNextHappiness(
            currentHappiness = currentHappiness,
            hunger = hunger,
            energy = energy,
            socialNeeds = socialNeeds,
            criticalUniqueMetersCount = criticalUniqueMetersCount,
            elapsedSeconds = elapsedSeconds
        )

        fun advanceHuman(human: Human, isSleeping: Boolean = false, elapsedSeconds: Float = 1f): Human =
            defaultEngine.advanceHuman(human, isSleeping, elapsedSeconds)

        fun applyVice(human: Human, vice: ViceAction): Human =
            defaultEngine.applyVice(human, vice)
    }
}
