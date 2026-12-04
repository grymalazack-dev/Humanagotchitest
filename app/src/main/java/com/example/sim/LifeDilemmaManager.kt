package com.example.sim

import com.example.data.local.Human
import com.example.model.CharacterAnimState
import com.example.model.GeminiLifeEvent
import com.example.model.HumanSoul
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

/**
 * Action option presented inside a [LifeDilemma] that directly modifies a human's
 * hunger, energy, and happiness stats.
 */
data class DilemmaChoice(
    val id: String,
    val label: String,
    val outcomeDescription: String,
    val hungerDelta: Float = 0f,
    val energyDelta: Float = 0f,
    val happinessDelta: Float = 0f
)

/**
 * Random textual life scenario that interrupts routine care and asks the user to choose an action.
 */
data class LifeDilemma(
    val id: String,
    val title: String,
    val scenarioText: String,
    val iconEmoji: String,
    val choices: List<DilemmaChoice>
)

/**
 * Manages random textual life scenarios (e.g., "Your human found a mysterious job offer")
 * and applies player-selected choices to both [Human] Room entities and [HumanSoul] state.
 */
class LifeDilemmaManager(
    val scenarios: List<LifeDilemma> = defaultScenarios,
    private val random: Random = Random.Default
) {
    private val _activeDilemma = MutableStateFlow<LifeDilemma?>(null)
    val activeDilemma: StateFlow<LifeDilemma?> = _activeDilemma.asStateFlow()

    private val _lastOutcomeMessage = MutableStateFlow<String?>(null)
    val lastOutcomeMessage: StateFlow<String?> = _lastOutcomeMessage.asStateFlow()

    private var lastTriggeredScenarioId: String? = null

    /**
     * Triggers a random textual dilemma scenario and sets it as [activeDilemma].
     * Avoids repeating the immediately preceding scenario when multiple scenarios exist.
     */
    fun triggerRandomScenario(
        humanName: String? = null,
        excludeScenarioId: String? = lastTriggeredScenarioId
    ): LifeDilemma {
        val pool = if (scenarios.size > 1 && excludeScenarioId != null) {
            scenarios.filterNot { it.id == excludeScenarioId }
        } else {
            scenarios
        }
        val picked = pool[random.nextInt(pool.size)]
        val formatted = if (!humanName.isNullOrBlank()) {
            picked.copy(
                scenarioText = picked.scenarioText.replaceFirst(
                    "Your human",
                    humanName
                )
            )
        } else {
            picked
        }
        lastTriggeredScenarioId = picked.id
        _activeDilemma.value = formatted
        return formatted
    }

    /**
     * Applies the chosen [DilemmaChoice] to a Room [Human] entity and clears the active dilemma.
     */
    fun applyChoice(human: Human, choice: DilemmaChoice): Human {
        val nextHunger = (human.hunger + choice.hungerDelta).coerceIn(0f, 100f)
        val nextEnergy = (human.energy + choice.energyDelta).coerceIn(0f, 100f)
        val nextHappiness = (human.happiness + choice.happinessDelta).coerceIn(0f, 100f)

        _activeDilemma.value = null
        _lastOutcomeMessage.value = choice.outcomeDescription

        return human.copy(
            hunger = nextHunger,
            energy = nextEnergy,
            happiness = nextHappiness,
            lastUpdated = System.currentTimeMillis()
        )
    }

    /**
     * Applies the chosen [DilemmaChoice] to the live [HumanSoul] simulation state
     * and clears the active dilemma.
     */
    fun applyChoiceToSoul(soul: HumanSoul, choice: DilemmaChoice): HumanSoul {
        val nextHunger = (soul.hunger + choice.hungerDelta).coerceIn(0f, 100f)
        val nextEnergy = (soul.energy + choice.energyDelta).coerceIn(0f, 100f)
        val nextSanity = (soul.sanity + choice.happinessDelta).coerceIn(0f, 100f)
        val nextAnim = when {
            choice.happinessDelta >= 15f -> CharacterAnimState.HAPPY
            choice.energyDelta <= -20f -> CharacterAnimState.TIRED
            choice.hungerDelta <= -15f -> CharacterAnimState.HUNGRY
            else -> CharacterAnimState.IDLE
        }

        _activeDilemma.value = null
        _lastOutcomeMessage.value = choice.outcomeDescription

        return soul.copy(
            hunger = nextHunger,
            energy = nextEnergy,
            sanity = nextSanity,
            animState = nextAnim,
            currentThought = choice.outcomeDescription
        )
    }

    /**
     * Converts a resolved dilemma and choice into a chronicle entry for the life events feed.
     */
    fun toChronicleEvent(
        dilemma: LifeDilemma,
        choice: DilemmaChoice,
        timestampFormatted: String = "Just now"
    ): GeminiLifeEvent {
        return GeminiLifeEvent(
            title = "${dilemma.title}: ${choice.label}",
            description = choice.outcomeDescription,
            iconEmoji = dilemma.iconEmoji,
            category = "Life Dilemma",
            hungerDelta = choice.hungerDelta,
            energyDelta = choice.energyDelta,
            sanityDelta = choice.happinessDelta,
            timestampFormatted = timestampFormatted,
            isGeminiGenerated = false
        )
    }

    fun dismissDilemma() {
        _activeDilemma.value = null
    }

    fun clearOutcomeMessage() {
        _lastOutcomeMessage.value = null
    }

    companion object {
        val defaultScenarios: List<LifeDilemma> = listOf(
            LifeDilemma(
                id = "mysterious_job_offer",
                title = "Mysterious Job Offer",
                scenarioText = "Your human found a mysterious job offer slipped under the door — double the salary, vague duties, interview tonight.",
                iconEmoji = "💼",
                choices = listOf(
                    DilemmaChoice(
                        id = "accept_interview",
                        label = "Take the Midnight Interview",
                        outcomeDescription = "Landed a thrilling side gig with creative freedom, though staying up drained some stamina.",
                        energyDelta = -18f,
                        happinessDelta = 24f
                    ),
                    DilemmaChoice(
                        id = "decline_and_cook",
                        label = "Decline & Cook Comfort Soup",
                        outcomeDescription = "Skipped the shady offer and made a warm pot of soup at home instead.",
                        hungerDelta = 24f,
                        energyDelta = 6f,
                        happinessDelta = 8f
                    ),
                    DilemmaChoice(
                        id = "research_sender",
                        label = "Investigate Over Espresso",
                        outcomeDescription = "Spent hours digging into public records — skipped lunch, gained peace of mind.",
                        hungerDelta = -10f,
                        energyDelta = -8f,
                        happinessDelta = 12f
                    )
                )
            ),
            LifeDilemma(
                id = "midnight_pizza_delivery",
                title = "Wrong-Address Feast",
                scenarioText = "Your human opened the door to a steaming extra-large wood-fired pizza labeled 'Keep it, our mistake.'",
                iconEmoji = "🍕",
                choices = listOf(
                    DilemmaChoice(
                        id = "devour_pizza",
                        label = "Eat Half Right Now",
                        outcomeDescription = "Pure melted mozzarella joy! Full belly, slight food coma.",
                        hungerDelta = 35f,
                        energyDelta = -8f,
                        happinessDelta = 18f
                    ),
                    DilemmaChoice(
                        id = "share_neighbors",
                        label = "Share Slices Down the Hall",
                        outcomeDescription = "Turned an ordinary night into an impromptu hallway hangout.",
                        hungerDelta = 16f,
                        energyDelta = -4f,
                        happinessDelta = 24f
                    ),
                    DilemmaChoice(
                        id = "fridge_and_sleep",
                        label = "Box It & Go to Bed Early",
                        outcomeDescription = "Saved tomorrow's lunch and caught extra deep sleep.",
                        energyDelta = 22f,
                        happinessDelta = 6f
                    )
                )
            ),
            LifeDilemma(
                id = "rainy_old_friend",
                title = "Familiar Face in the Rain",
                scenarioText = "Your human spotted an old friend waving from across a rainy intersection near a cozy corner diner.",
                iconEmoji = "🌧️",
                choices = listOf(
                    DilemmaChoice(
                        id = "diner_catchup",
                        label = "Share Pancakes & Catch Up",
                        outcomeDescription = "Laughed over syrupy pancakes for two hours. Heart and stomach are full.",
                        hungerDelta = 22f,
                        energyDelta = -10f,
                        happinessDelta = 26f
                    ),
                    DilemmaChoice(
                        id = "quick_wave_walk",
                        label = "Wave & Hurry Home to Nap",
                        outcomeDescription = "Kept it brief and curled up under a dry blanket.",
                        energyDelta = 18f,
                        happinessDelta = -4f
                    )
                )
            ),
            LifeDilemma(
                id = "getaway_voucher",
                title = "Last-Minute Travel Voucher",
                scenarioText = "Your human won a flash-sale mountain bus voucher departing in 45 minutes — no time to pack snacks.",
                iconEmoji = "🎟️",
                choices = listOf(
                    DilemmaChoice(
                        id = "hop_on_bus",
                        label = "Hop on the Bus Spontaneously",
                        outcomeDescription = "Watched clouds roll over pine ridges. Exhausting ride, unforgettable thrill.",
                        hungerDelta = -16f,
                        energyDelta = -20f,
                        happinessDelta = 30f
                    ),
                    DilemmaChoice(
                        id = "trade_for_groceries",
                        label = "Trade Voucher for Groceries",
                        outcomeDescription = "Swapped the ticket with a neighbor for fresh produce and fresh bread.",
                        hungerDelta = 30f,
                        happinessDelta = 10f
                    )
                )
            ),
            LifeDilemma(
                id = "stray_kitten_doorstep",
                title = "Tiny Visitor on the Mat",
                scenarioText = "Your human found a shivering calico kitten curled inside an empty delivery box outside the door.",
                iconEmoji = "🐈",
                choices = listOf(
                    DilemmaChoice(
                        id = "foster_overnight",
                        label = "Make a Towel Nest & Stay Up",
                        outcomeDescription = "Stayed awake watching the kitten purr peacefully beside a warm mug.",
                        energyDelta = -16f,
                        happinessDelta = 28f
                    ),
                    DilemmaChoice(
                        id = "find_owner_and_snack",
                        label = "Reunite With Neighbor & Accept Pie",
                        outcomeDescription = "Found the relieved owner two floors up and received a homemade berry tart.",
                        hungerDelta = 18f,
                        energyDelta = -6f,
                        happinessDelta = 20f
                    )
                )
            ),
            LifeDilemma(
                id = "rooftop_jazz_lounge",
                title = "Secret Rooftop Jazz Set",
                scenarioText = "Your human heard brass music drifting from a stairwell and discovered a tiny candlelit rooftop jam session.",
                iconEmoji = "🎷",
                choices = listOf(
                    DilemmaChoice(
                        id = "stay_until_encore",
                        label = "Stay Until the Final Encore",
                        outcomeDescription = "Swayed under string lights until 2 AM. Soul feels electric, legs feel heavy.",
                        energyDelta = -22f,
                        happinessDelta = 26f
                    ),
                    DilemmaChoice(
                        id = "listen_one_song",
                        label = "Listen for One Song & Rest",
                        outcomeDescription = "Soaked in one golden saxophone solo and still got a solid night's sleep.",
                        energyDelta = 12f,
                        happinessDelta = 12f
                    )
                )
            ),
            LifeDilemma(
                id = "broken_alarm_morning",
                title = "Silent Morning Alarm",
                scenarioText = "Your human woke up 40 minutes late after a phone update silenced the morning alarm before an important errand.",
                iconEmoji = "⏰",
                choices = listOf(
                    DilemmaChoice(
                        id = "sprint_skip_breakfast",
                        label = "Sprint Out Skipping Breakfast",
                        outcomeDescription = "Made the appointment on the dot, but running on empty left a grumpy stomach.",
                        hungerDelta = -20f,
                        energyDelta = -15f,
                        happinessDelta = 10f
                    ),
                    DilemmaChoice(
                        id = "calm_omelet_reschedule",
                        label = "Cook an Omelet & Reschedule",
                        outcomeDescription = "Chose sanity over panic and enjoyed a peaceful breakfast.",
                        hungerDelta = 25f,
                        energyDelta = 10f,
                        happinessDelta = 14f
                    )
                )
            )
        )
    }
}
