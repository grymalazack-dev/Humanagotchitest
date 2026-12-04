package com.example.sim

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.CrisisPool
import com.example.data.SoulArchetypes
import com.example.data.local.HumanagotchiDatabase
import com.example.data.repository.SoulRepository
import com.example.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LifeSimulationEngine(
    private val context: Context,
    val repository: SoulRepository = SoulRepository(
        HumanagotchiDatabase.getDatabase(context).activeSoulDao(),
        HumanagotchiDatabase.getDatabase(context).soulHistoryDao(),
        HumanagotchiDatabase.getDatabase(context).characterDao(),
        HumanagotchiDatabase.getDatabase(context).humanDao()
    ),
    val gameEngine: GameEngine = GameEngine(),
    val dilemmaManager: LifeDilemmaManager = LifeDilemmaManager(),
    val trendTracker: VitalsTrendTracker = VitalsTrendTracker(),
    val milestoneTracker: MilestoneTracker = MilestoneTracker(context)
) {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val _activeSoul = MutableStateFlow<HumanSoul>(SoulArchetypes.getRandomArchetype())
    val activeSoul: StateFlow<HumanSoul> = _activeSoul.asStateFlow()

    val activeDilemma: StateFlow<LifeDilemma?> = dilemmaManager.activeDilemma
    val vitalTrends: StateFlow<List<VitalTrendPoint>> = trendTracker.points
    val milestones: StateFlow<List<HumanagotchiMilestone>> = milestoneTracker.milestones
    val recentlyUnlockedMilestone: StateFlow<HumanagotchiMilestone?> = milestoneTracker.recentlyUnlocked

    private val _timeSpeed = MutableStateFlow(1f) // 0 = Pause, 1 = 1x, 2 = 2x, 5 = 5x
    val timeSpeed: StateFlow<Float> = _timeSpeed.asStateFlow()

    private val _inGameSeconds = MutableStateFlow(8 * 3600L) // Start at 08:00 AM on Day 1
    val inGameSeconds: StateFlow<Long> = _inGameSeconds.asStateFlow()

    private val _isGeneratingAiSoul = MutableStateFlow(false)
    val isGeneratingAiSoul: StateFlow<Boolean> = _isGeneratingAiSoul.asStateFlow()

    private val _lifeEvents = MutableStateFlow<List<GeminiLifeEvent>>(emptyList())
    val lifeEvents: StateFlow<List<GeminiLifeEvent>> = _lifeEvents.asStateFlow()

    private val _isGeneratingEvent = MutableStateFlow(false)
    val isGeneratingEvent: StateFlow<Boolean> = _isGeneratingEvent.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    private var simulationJob: Job? = null
    private var secondsUntilNextCrisis = 45
    private var secondsUntilNextDilemma = 30
    private var tickCount = 0

    init {
        initializeFromStorage()
    }

    private fun initializeFromStorage() {
        scope.launch {
            // Seed sample history and characters if database is empty
            repository.seedInitialHistoryIfEmpty(defaultSampleMemorials())
            repository.seedInitialCharactersIfEmpty(SoulArchetypes.ALL_ARCHETYPES)

            // Restore saved active soul from Room
            val saved = repository.getActiveSoulEntity()
            if (saved != null) {
                val restored = saved.toHumanSoul()
                _activeSoul.value = restored
                _inGameSeconds.value = saved.inGameSeconds
                trendTracker.resetAndSeed(
                    currentSimSeconds = saved.inGameSeconds,
                    hunger = restored.hunger,
                    happiness = restored.happiness,
                    energy = restored.energy,
                    seedKey = restored.id
                )

                // Offline time simulation check
                val elapsedRealMillis = System.currentTimeMillis() - saved.lastSavedTimestamp
                val elapsedSecs = (elapsedRealMillis / 1000L).coerceAtMost(3600L * 12L) // Max 12h
                if (elapsedSecs > 10L && saved.isAlive) {
                    val offlineMins = elapsedSecs / 60L
                    if (offlineMins > 1L) {
                        _actionFeedback.value = "Welcome back! ${_activeSoul.value.name} survived ${offlineMins}m while away."
                    }
                    // Apply gentle background simulation decay
                    val backgroundTicks = (elapsedSecs / 15L).coerceAtMost(40L)
                    for (i in 0 until backgroundTicks) {
                        tickSimulation(0.25f)
                    }
                    persistCurrentState()
                }
            } else {
                // First launch: generate and save initial soul
                val initialSoul = SoulArchetypes.getRandomArchetype()
                _activeSoul.value = initialSoul
                trendTracker.resetAndSeed(
                    currentSimSeconds = _inGameSeconds.value,
                    hunger = initialSoul.hunger,
                    happiness = initialSoul.happiness,
                    energy = initialSoul.energy,
                    seedKey = initialSoul.id
                )
                persistCurrentState()
            }

            if (_lifeEvents.value.isEmpty()) {
                val current = _activeSoul.value
                _lifeEvents.value = listOf(
                    GeminiLifeEvent(
                        title = "A New Existence Commences",
                        description = "${current.name} (${current.occupation}) has arrived. Their survival, happiness, and chaotic existence are now in your hands.",
                        iconEmoji = "✨",
                        category = "Genesis",
                        timestampFormatted = "Day 1, 08:00 AM",
                        isGeminiGenerated = false
                    )
                )
            }

            startSimulationLoop()
        }
    }

    fun setTimeSpeed(speed: Float) {
        _timeSpeed.value = speed
    }

    private fun startSimulationLoop() {
        simulationJob?.cancel()
        simulationJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val currentSpeed = _timeSpeed.value
                if (currentSpeed > 0f) {
                    tickSimulation(currentSpeed)
                }
            }
        }
    }

    private fun tickSimulation(speedMultiplier: Float) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return

        _inGameSeconds.value += (speedMultiplier * 2).toLong()
        tickCount++

        // Delegate time-based hunger, energy, social, sanity/happiness, and health progression to GameEngine
        val isSleeping = soul.animState == CharacterAnimState.SLEEPING
        val tickResult = gameEngine.advanceSoulVitals(soul, speedMultiplier)
        val newHunger = tickResult.hunger
        val newEnergy = tickResult.energy
        val newSocialNeeds = tickResult.socialNeeds
        val updatedUniqueMeters = tickResult.uniqueMeters
        val newSanity = tickResult.sanity
        val newHealth = tickResult.health

        // Check for death
        if (newHealth <= 0f) {
            val cause = determineCauseOfDeath(newHunger, newEnergy, newSanity, updatedUniqueMeters)
            killSoul(cause)
            return
        }

        // Update survival time
        val newSurvivalSecs = soul.survivalSeconds + (1 * speedMultiplier).toLong()

        // Thought bubble timer & generator
        var currentThought = soul.currentThought
        var thoughtTimer = soul.thoughtTimerSeconds - (1 * speedMultiplier).toInt()
        if (thoughtTimer <= 0) {
            currentThought = generateThought(newHunger, newEnergy, newSanity, updatedUniqueMeters, soul)
            thoughtTimer = (12..25).random()
        }

        // Handle active crisis countdown or spawn new crisis
        var activeCrisis = soul.activeCrisis
        if (activeCrisis != null) {
            val remainingSecs = activeCrisis.timeLimitSeconds - 1
            if (remainingSecs <= 0) {
                // Crisis timed out without player intervention!
                triggerHapticFeedback(true)
                _actionFeedback.value = "⚠️ Crisis Ignored: Severe Panic!"
                activeCrisis = null
                _activeSoul.value = soul.copy(
                    hunger = newHunger,
                    energy = (newEnergy - 20f).coerceAtLeast(0f),
                    sanity = (newSanity - 25f).coerceAtLeast(0f),
                    physicalHealth = (newHealth - 15f).coerceAtLeast(0f),
                    uniqueMeters = updatedUniqueMeters,
                    survivalSeconds = newSurvivalSecs,
                    activeCrisis = null,
                    animState = CharacterAnimState.IN_CRISIS
                )
                persistCurrentState()
                return
            } else {
                activeCrisis = activeCrisis.copy(timeLimitSeconds = remainingSecs)
            }
        } else {
            secondsUntilNextCrisis -= (1 * speedMultiplier).toInt()
            if (secondsUntilNextCrisis <= 0) {
                activeCrisis = CrisisPool.generateCrisisForSoul(soul)
                secondsUntilNextCrisis = (50..100).random()
                triggerHapticFeedback(true)
            } else if (dilemmaManager.activeDilemma.value == null) {
                secondsUntilNextDilemma -= (1 * speedMultiplier).toInt()
                if (secondsUntilNextDilemma <= 0) {
                    dilemmaManager.triggerRandomScenario(humanName = soul.name)
                    secondsUntilNextDilemma = (35..65).random()
                }
            }
        }

        // Auto wake up if full energy
        val currentAnim = if (isSleeping && newEnergy >= 95f) {
            CharacterAnimState.IDLE
        } else if (activeCrisis != null) {
            CharacterAnimState.IN_CRISIS
        } else if (newEnergy < 20f) {
            CharacterAnimState.TIRED
        } else if (newHunger < 20f) {
            CharacterAnimState.HUNGRY
        } else if (newSanity < 25f) {
            CharacterAnimState.STRESSED
        } else {
            soul.animState
        }

        val updatedSoul = soul.copy(
            hunger = newHunger,
            energy = newEnergy,
            socialNeeds = newSocialNeeds,
            sanity = newSanity,
            physicalHealth = newHealth,
            uniqueMeters = updatedUniqueMeters,
            survivalSeconds = newSurvivalSecs,
            animState = currentAnim,
            currentThought = currentThought,
            thoughtTimerSeconds = thoughtTimer,
            activeCrisis = activeCrisis
        )
        _activeSoul.value = updatedSoul
        trendTracker.recordPoint(
            simulatedSeconds = _inGameSeconds.value,
            hunger = updatedSoul.hunger,
            happiness = updatedSoul.happiness,
            energy = updatedSoul.energy
        )
        evaluateSoulMilestones(updatedSoul, resolvedCrisisOrDilemma = false)

        // Persist to Room every 5 simulation seconds to ensure zero data loss
        if (tickCount % 5 == 0) {
            persistCurrentState()
        }
    }

    private fun determineCauseOfDeath(
        hunger: Float,
        energy: Float,
        sanity: Float,
        meters: List<UniqueMeter>
    ): String {
        return when {
            hunger <= 0f -> "Severe Acute Starvation & Neglect"
            energy <= 0f -> "Complete Systemic Collapse from Sleep Deprivation"
            sanity <= 0f -> "Terminal Psychosomatic Breakdown"
            meters.any { it.name.contains("Toxicity", true) && it.isCritical } -> "Fatal Toxic Overdose"
            meters.any { it.name.contains("Craving", true) && it.isCritical } -> "Severe Unchecked Withdrawal Seizure"
            meters.any { it.name.contains("Backlog", true) && it.isCritical } -> "Catastrophic Nervous Breakdown & Fired"
            else -> "Multiple Organ Exhaustion"
        }
    }

    private fun killSoul(cause: String) {
        val soul = _activeSoul.value
        val deadSoul = soul.copy(
            isAlive = false,
            causeOfDeath = cause,
            physicalHealth = 0f,
            animState = CharacterAnimState.DEAD,
            currentThought = "Resting now..."
        )
        _activeSoul.value = deadSoul
        triggerHapticFeedback(true)

        // Save to memorial hall in Room
        val record = MemorialRecord(
            soulId = soul.id,
            name = soul.name,
            occupation = soul.occupation,
            age = soul.age,
            survivedSeconds = soul.survivalSeconds,
            outcomeStatus = cause,
            finalQuote = soul.personalityQuote
        )
        scope.launch(Dispatchers.IO) {
            repository.saveMemorial(record)
            repository.saveActiveSoul(deadSoul, _inGameSeconds.value)
        }
    }

    // --- Care Actions ---

    /**
     * Feed action: Increases hunger and reduces stress (boosts sanity), then persists to Room.
     */
    fun feed(hungerGain: Float = 35f, stressReduction: Float = 10f) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        triggerHapticFeedback(false)
        _actionFeedback.value = "🍲 Fed (+${hungerGain.toInt()}% Hunger, -${stressReduction.toInt()}% Stress)"
        _activeSoul.value = soul.copy(
            hunger = (soul.hunger + hungerGain).coerceIn(0f, 100f),
            sanity = (soul.sanity + stressReduction).coerceIn(0f, 100f),
            animState = CharacterAnimState.HAPPY,
            currentThought = "That meal hit the spot! Feeling well nourished."
        )
        persistCurrentState()
    }

    /**
     * Sleep action: Restores energy and reduces stress (boosts sanity), then persists to Room.
     */
    fun sleep(energyGain: Float = 40f, stressReduction: Float = 15f) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        triggerHapticFeedback(false)
        _actionFeedback.value = "🛌 Rested (+${energyGain.toInt()}% Energy, -${stressReduction.toInt()}% Stress)"
        _activeSoul.value = soul.copy(
            energy = (soul.energy + energyGain).coerceIn(0f, 100f),
            sanity = (soul.sanity + stressReduction).coerceIn(0f, 100f),
            animState = CharacterAnimState.SLEEPING,
            currentThought = "Zzz... resting and recovering energy."
        )
        persistCurrentState()
    }

    /**
     * Relax action: Directly reduces stress (boosts sanity) and restores mild energy, then persists to Room.
     */
    fun relax(stressReduction: Float = 30f, energyGain: Float = 5f) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        triggerHapticFeedback(false)
        _actionFeedback.value = "🧘 Relaxed (-${stressReduction.toInt()}% Stress, +${energyGain.toInt()}% Energy)"
        _activeSoul.value = soul.copy(
            sanity = (soul.sanity + stressReduction).coerceIn(0f, 100f),
            energy = (soul.energy + energyGain).coerceIn(0f, 100f),
            animState = CharacterAnimState.IDLE,
            currentThought = "Took a deep breath and released life stress."
        )
        persistCurrentState()
    }

    /**
     * Socialize action: Restores social connection needs (+35%) and reduces stress (+15% sanity),
     * consuming a tiny amount of energy (-5%).
     */
    fun socialize(socialGain: Float = 35f, stressReduction: Float = 15f) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        triggerHapticFeedback(false)
        _actionFeedback.value = "💬 Socialized (+${socialGain.toInt()}% Social, -${stressReduction.toInt()}% Stress)"
        _activeSoul.value = soul.copy(
            socialNeeds = (soul.socialNeeds + socialGain).coerceIn(0f, 100f),
            sanity = (soul.sanity + stressReduction).coerceIn(0f, 100f),
            energy = (soul.energy - 5f).coerceIn(0f, 100f),
            animState = CharacterAnimState.SOCIALIZING,
            currentThought = "Shared a heartfelt laugh. Feeling connected and grounded."
        )
        persistCurrentState()
    }

    /**
     * Triggers dynamic Gemini life event generation for the active soul.
     */
    fun generateGeminiLifeEvent(customPrompt: String? = null) {
        val soul = _activeSoul.value
        if (!soul.isAlive || _isGeneratingEvent.value) return

        _isGeneratingEvent.value = true
        _actionFeedback.value = "✨ Consulting Gemini for life events..."

        scope.launch {
            try {
                val event = GeminiLifeEventGenerator.generateLifeEvent(soul, customPrompt)
                val updatedList = listOf(event) + _lifeEvents.value.take(14)
                _lifeEvents.value = updatedList

                // Apply deltas to active soul
                val current = _activeSoul.value
                val updatedSoul = current.copy(
                    hunger = (current.hunger + event.hungerDelta).coerceIn(0f, 100f),
                    energy = (current.energy + event.energyDelta).coerceIn(0f, 100f),
                    socialNeeds = (current.socialNeeds + event.socialDelta).coerceIn(0f, 100f),
                    sanity = (current.sanity + event.sanityDelta).coerceIn(0f, 100f),
                    currentThought = "\"${event.title}\" — that really happened."
                )
                _activeSoul.value = updatedSoul
                _actionFeedback.value = "${event.iconEmoji} ${event.title}"
                triggerHapticFeedback(false)
                persistCurrentState()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("LifeSimulationEngine", "Failed to generate Gemini event: ${e.message}", e)
                _actionFeedback.value = "Gemini life event unavailable: ${e.localizedMessage ?: "fallback used"}"
            } finally {
                _isGeneratingEvent.value = false
            }
        }
    }

    fun nourish(mealType: String) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        triggerHapticFeedback(false)

        val (hungerGain, sanityGain, label) = when (mealType) {
            "QUICK_SNACK" -> Triple(20f, 5f, "Ate Granola Bar (+20 Hunger)")
            "WARM_MEAL" -> Triple(45f, 15f, "Cooked Warm Meal (+45 Hunger, +15 Sanity)")
            "GOURMET" -> Triple(65f, 25f, "Splurged on Takeout (+65 Hunger, +25 Sanity)")
            else -> Triple(30f, 10f, "Ate Food")
        }

        _actionFeedback.value = label
        _activeSoul.value = soul.copy(
            hunger = (soul.hunger + hungerGain).coerceIn(0f, 100f),
            sanity = (soul.sanity + sanityGain).coerceIn(0f, 100f),
            animState = CharacterAnimState.HAPPY,
            currentThought = "That food really hit the spot."
        )
        persistCurrentState()
    }

    fun rest(action: String) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        triggerHapticFeedback(false)

        when (action) {
            "SLEEP" -> {
                val isNowSleeping = soul.animState != CharacterAnimState.SLEEPING
                _actionFeedback.value = if (isNowSleeping) "Tucked into bed (Sleeping...)" else "Woke up"
                _activeSoul.value = soul.copy(
                    animState = if (isNowSleeping) CharacterAnimState.SLEEPING else CharacterAnimState.IDLE,
                    currentThought = if (isNowSleeping) "Zzz... counting sheep..." else "Back to reality."
                )
            }
            "POWER_NAP" -> {
                _actionFeedback.value = "20-Minute Power Nap (+25 Energy)"
                _activeSoul.value = soul.copy(
                    energy = (soul.energy + 25f).coerceIn(0f, 100f),
                    sanity = (soul.sanity + 8f).coerceIn(0f, 100f),
                    animState = CharacterAnimState.IDLE,
                    currentThought = "Groggy, but definitely re-charged."
                )
            }
            "MEDITATE" -> {
                _actionFeedback.value = "Mindful Breathing (+20 Sanity)"
                _activeSoul.value = soul.copy(
                    sanity = (soul.sanity + 20f).coerceIn(0f, 100f),
                    energy = (soul.energy + 5f).coerceIn(0f, 100f),
                    currentThought = "Inhale calm, exhale the noise."
                )
            }
        }
        persistCurrentState()
    }

    fun indulgeVice(vice: ViceAction) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        triggerHapticFeedback(false)

        _actionFeedback.value = "${vice.iconEmoji} ${vice.title} (${if (vice.healthImpact >= 0) "+" else ""}${vice.healthImpact.toInt()} Health)"

        // Apply vice delta to primary unique meter
        val updatedMeters = soul.uniqueMeters.mapIndexed { index, meter ->
            if (index == 0) {
                val newVal = when (meter.direction) {
                    MeterDirection.DECAYS_DOWN -> (meter.value + vice.uniqueMeterDelta).coerceIn(0f, 100f)
                    MeterDirection.ACCUMULATES_UP -> (meter.value - vice.uniqueMeterDelta).coerceIn(0f, 100f)
                }
                meter.copy(value = newVal)
            } else meter
        }

        _activeSoul.value = soul.copy(
            physicalHealth = (soul.physicalHealth + vice.healthImpact).coerceIn(0f, 100f),
            sanity = (soul.sanity + vice.sanityGain).coerceIn(0f, 100f),
            energy = (soul.energy + vice.energyImpact).coerceIn(0f, 100f),
            uniqueMeters = updatedMeters,
            animState = CharacterAnimState.INDULGING,
            currentThought = "Ahhh... that takes the edge off."
        )
        persistCurrentState()
    }

    fun workDuty() {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        triggerHapticFeedback(false)

        _actionFeedback.value = "💼 Put in Hard Work (-Backlog, -15 Energy)"

        val updatedMeters = soul.uniqueMeters.map { meter ->
            if (meter.direction == MeterDirection.ACCUMULATES_UP) {
                meter.copy(value = (meter.value - 25f).coerceIn(0f, 100f))
            } else {
                meter
            }
        }

        _activeSoul.value = soul.copy(
            energy = (soul.energy - 15f).coerceIn(0f, 100f),
            sanity = (soul.sanity + 10f).coerceIn(0f, 100f),
            uniqueMeters = updatedMeters,
            currentThought = "At least I got something accomplished today."
        )
        persistCurrentState()
    }

    fun emergencyAid(aidType: String) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        triggerHapticFeedback(true)

        when (aidType) {
            "NALOXONE" -> {
                _actionFeedback.value = "💉 Emergency Harm Intervention Administered!"
                val updatedMeters = soul.uniqueMeters.map {
                    if (it.name.contains("Toxicity", true)) it.copy(value = 10f) else it
                }
                _activeSoul.value = soul.copy(
                    physicalHealth = (soul.physicalHealth + 35f).coerceIn(0f, 100f),
                    sanity = (soul.sanity + 20f).coerceIn(0f, 100f),
                    uniqueMeters = updatedMeters,
                    currentThought = "Gasping for air... I'm alive. Thank God."
                )
            }
            "CALL_HELP" -> {
                _actionFeedback.value = "🚑 Emergency Services Consulted (+40 Health)"
                _activeSoul.value = soul.copy(
                    physicalHealth = (soul.physicalHealth + 40f).coerceIn(0f, 100f),
                    sanity = (soul.sanity + 30f).coerceIn(0f, 100f),
                    currentThought = "The medics stabilized my condition."
                )
            }
            "PANIC_BREATH" -> {
                _actionFeedback.value = "🫁 Emergency Grounding Technique"
                _activeSoul.value = soul.copy(
                    sanity = (soul.sanity + 35f).coerceIn(0f, 100f),
                    currentThought = "My pulse is finally slowing down."
                )
            }
        }
        persistCurrentState()
    }

    fun resolveCrisis(choice: CrisisChoice) {
        val soul = _activeSoul.value
        if (!soul.isAlive || soul.activeCrisis == null) return
        triggerHapticFeedback(false)

        _actionFeedback.value = "Resolved: ${choice.outcomeDescription}"

        val updatedMeters = soul.uniqueMeters.mapIndexed { index, meter ->
            if (index == 0 && choice.uniqueMeterDelta != 0f) {
                val newVal = (meter.value + choice.uniqueMeterDelta).coerceIn(0f, 100f)
                meter.copy(value = newVal)
            } else meter
        }

        _activeSoul.value = soul.copy(
            healthDelta(soul.physicalHealth, choice.healthDelta),
            energyDelta(soul.energy, choice.energyDelta),
            sanityDelta(soul.sanity, choice.sanityDelta),
            hungerDelta(soul.hunger, choice.hungerDelta),
            uniqueMeters = updatedMeters,
            activeCrisis = null,
            animState = CharacterAnimState.IDLE,
            currentThought = choice.outcomeDescription
        )
        evaluateSoulMilestones(_activeSoul.value, resolvedCrisisOrDilemma = true)
        persistCurrentState()
    }

    fun triggerLifeDilemma(): LifeDilemma? {
        val soul = _activeSoul.value
        if (!soul.isAlive) return null
        triggerHapticFeedback(false)
        return dilemmaManager.triggerRandomScenario(humanName = soul.name)
    }

    fun resolveLifeDilemma(choice: DilemmaChoice) {
        val soul = _activeSoul.value
        if (!soul.isAlive) return
        val currentDilemma = dilemmaManager.activeDilemma.value
        triggerHapticFeedback(false)

        val updatedSoul = dilemmaManager.applyChoiceToSoul(soul, choice)
        _activeSoul.value = updatedSoul
        _actionFeedback.value = "${currentDilemma?.iconEmoji ?: "🎲"} ${choice.outcomeDescription}"

        if (currentDilemma != null) {
            val chronicleEvent = dilemmaManager.toChronicleEvent(currentDilemma, choice)
            _lifeEvents.value = listOf(chronicleEvent) + _lifeEvents.value.take(14)
        }
        evaluateSoulMilestones(updatedSoul, resolvedCrisisOrDilemma = true)
        persistCurrentState()
    }

    fun dismissLifeDilemma() {
        dilemmaManager.dismissDilemma()
    }

    fun clearMilestoneBanner() {
        milestoneTracker.clearRecentlyUnlocked()
    }

    private fun evaluateSoulMilestones(soul: HumanSoul, resolvedCrisisOrDilemma: Boolean) {
        val elapsedSimSeconds = maxOf(
            (_inGameSeconds.value - (8L * 3600L)).coerceAtLeast(0L),
            soul.survivalSeconds
        )
        milestoneTracker.evaluateProgress(
            soul = soul,
            elapsedSimulatedSeconds = elapsedSimSeconds,
            resolvedCrisisOrDilemma = resolvedCrisisOrDilemma
        )
    }

    private fun healthDelta(current: Float, delta: Float) = (current + delta).coerceIn(0f, 100f)
    private fun energyDelta(current: Float, delta: Float) = (current + delta).coerceIn(0f, 100f)
    private fun sanityDelta(current: Float, delta: Float) = (current + delta).coerceIn(0f, 100f)
    private fun hungerDelta(current: Float, delta: Float) = (current + delta).coerceIn(0f, 100f)

    private fun HumanSoul.copy(
        newHealth: Float,
        newEnergy: Float,
        newSanity: Float,
        newHunger: Float,
        uniqueMeters: List<UniqueMeter>,
        activeCrisis: LifeCrisis?,
        animState: CharacterAnimState,
        currentThought: String
    ): HumanSoul = this.copy(
        physicalHealth = newHealth,
        energy = newEnergy,
        sanity = newSanity,
        hunger = newHunger,
        uniqueMeters = uniqueMeters,
        activeCrisis = activeCrisis,
        animState = animState,
        currentThought = currentThought
    )

    fun adoptPresetSoul(archetype: HumanSoul) {
        val current = _activeSoul.value
        if (!current.isAlive) {
            val record = MemorialRecord(
                soulId = current.id,
                name = current.name,
                occupation = current.occupation,
                age = current.age,
                survivedSeconds = current.survivalSeconds,
                outcomeStatus = current.causeOfDeath ?: "Deceased",
                finalQuote = current.personalityQuote
            )
            scope.launch(Dispatchers.IO) {
                repository.saveMemorial(record)
            }
        }

        val newSoul = archetype.copy(
            id = java.util.UUID.randomUUID().toString(),
            survivalSeconds = 0L,
            isAlive = true,
            causeOfDeath = null,
            animState = CharacterAnimState.IDLE,
            activeCrisis = null
        )
        _activeSoul.value = newSoul
        trendTracker.resetAndSeed(
            currentSimSeconds = _inGameSeconds.value,
            hunger = newSoul.hunger,
            happiness = newSoul.happiness,
            energy = newSoul.energy,
            seedKey = newSoul.id
        )
        _actionFeedback.value = "New Soul Adopted: ${archetype.name}"
        persistCurrentState()
    }

    fun generateAiSoul(customPrompt: String?) {
        scope.launch {
            _isGeneratingAiSoul.value = true
            try {
                val newSoul = GeminiSoulFabricator.fabricateSoul(customPrompt)
                adoptPresetSoul(newSoul)
            } finally {
                _isGeneratingAiSoul.value = false
            }
        }
    }

    /**
     * Persists the active character's state, vitals, and game clock to Room database,
     * and records the latest snapshot for the 24h vitals dashboard.
     */
    fun persistCurrentState() {
        val soul = _activeSoul.value
        val clock = _inGameSeconds.value
        trendTracker.recordPoint(
            simulatedSeconds = clock,
            hunger = soul.hunger,
            happiness = soul.happiness,
            energy = soul.energy
        )
        scope.launch(Dispatchers.IO) {
            repository.saveActiveSoul(soul, clock)
        }
    }

    private fun generateThought(
        hunger: Float,
        energy: Float,
        sanity: Float,
        meters: List<UniqueMeter>,
        soul: HumanSoul
    ): String {
        return when {
            hunger < 25f -> listOf("My stomach is actively protesting.", "When did I last eat a vegetable?", "Dreaming about warm bread.").random()
            energy < 20f -> listOf("My eyelids weigh 40 pounds each.", "I could sleep for 3 weeks straight.", "Can human beings hibernate?").random()
            sanity < 25f -> listOf("Everything is fine. Definitely fine.", "I just want to hide under a blanket forever.", "Why is the universe testing me today?").random()
            meters.any { it.isCritical } -> {
                val critical = meters.first { it.isCritical }
                "Warning: ${critical.name} is in danger zone!"
            }
            soul.overallWellbeing > 75f -> listOf("Actually feeling pretty good today.", "Life has moments of genuine peace.", "We might just make it after all.").random()
            else -> listOf(
                soul.personalityQuote,
                "Just gotta keep moving forward.",
                "Wonder what the weather is doing outside.",
                "One foot in front of the other."
            ).random()
        }
    }

    private fun triggerHapticFeedback(isUrgent: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            vibrator?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = if (isUrgent) {
                        VibrationEffect.createWaveform(longArrayOf(0, 80, 50, 120), -1)
                    } else {
                        VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    it.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    it.vibrate(if (isUrgent) 150L else 30L)
                }
            }
        } catch (e: Exception) {
            // Ignore haptic failures on unsupported devices
        }
    }

    fun clearFeedback() {
        _actionFeedback.value = null
    }

    private fun defaultSampleMemorials(): List<MemorialRecord> {
        return listOf(
            MemorialRecord(
                soulId = "sample_1",
                name = "Arthur Pendelton",
                occupation = "Corporate Tax Accountant",
                age = 45,
                survivedSeconds = 1420L, // ~23 mins
                outcomeStatus = "Coffee Overdose & VLOOKUP Madness",
                timestamp = System.currentTimeMillis() - 86400000L,
                finalQuote = "The cells didn't balance... they never balanced."
            ),
            MemorialRecord(
                soulId = "sample_2",
                name = "Julian Frost",
                occupation = "Starving Indie Artist",
                age = 24,
                survivedSeconds = 3600L, // 1 hour
                outcomeStatus = "Peacefully Sold First Canvas",
                timestamp = System.currentTimeMillis() - 172800000L,
                finalQuote = "I can finally buy real groceries."
            )
        )
    }
}
