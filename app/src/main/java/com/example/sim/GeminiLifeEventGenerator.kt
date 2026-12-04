package com.example.sim

import android.util.Log
import com.example.model.GeminiLifeEvent
import com.example.model.HumanSoul
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

/**
 * Generates dynamic, text-based life events and dilemma narratives for the Humanagotchi
 * using Gemini AI (gemini-3.8-flash) via Firebase AI Logic, with fallback procedural narratives.
 */
object GeminiLifeEventGenerator {
    private const val TAG = "GeminiLifeEvents"
    private const val AI_TIMEOUT_MS = 45_000L

    private val lifeEventSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Punchy headline under 6 words"),
                "description" to Schema.string(description = "2-3 vivid sentences describing what happened"),
                "iconEmoji" to Schema.string(description = "Single fitting emoji"),
                "category" to Schema.enumeration(
                    values = listOf(
                        "Social Connection",
                        "Daily Friction",
                        "Street Encounter",
                        "Career Meltdown",
                        "Epiphany"
                    ),
                    description = "Event category"
                ),
                "hungerDelta" to Schema.double(description = "Change in hunger between -25 and 25"),
                "energyDelta" to Schema.double(description = "Change in energy between -25 and 25"),
                "socialDelta" to Schema.double(description = "Change in social needs between -30 and 30"),
                "sanityDelta" to Schema.double(description = "Change in sanity/happiness between -25 and 25")
            )
        )
    }

    private val generativeModel by lazy {
        try {
            val config = generationConfig {
                responseMimeType = "application/json"
                responseSchema = lifeEventSchema
            }
            Firebase.ai.generativeModel("gemini-3.8-flash", generationConfig = config)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase AI model: ${e.message}", e)
            null
        }
    }

    /**
     * Generates a text-based life event tailored to the active HumanSoul.
     */
    suspend fun generateLifeEvent(
        soul: HumanSoul,
        customPrompt: String? = null
    ): GeminiLifeEvent = withContext(Dispatchers.IO) {
        val model = generativeModel
        if (model != null) {
            try {
                val timeStamp = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                val promptText = """
                    You are generating a short, poignant, darkly funny, or relatable text-based life event for a virtual human in a Tamagotchi-style life maintenance simulator.
                    
                    CHARACTER PROFILE:
                    - Name: ${soul.name} (Age ${soul.age})
                    - Occupation: ${soul.occupation}
                    - Personality / Traits: ${soul.traits.joinToString(", ")}
                    - Current Thought: "${soul.currentThought}"
                    - Current Vitals:
                      * Hunger: ${soul.hunger.toInt()}%
                      * Energy: ${soul.energy.toInt()}%
                      * Social Needs: ${soul.socialNeeds.toInt()}%
                      * Sanity: ${soul.sanity.toInt()}%
                    - Primary Vices: ${soul.vices.joinToString { it.title }}
                    ${if (!customPrompt.isNullOrBlank()) "Additional scenario cue: $customPrompt" else ""}
                    
                    TASK:
                    Create a singular, self-contained life occurrence that happened to them right now. 
                    Can be a funny encounter, a social dilemma, a career twist, a sudden craving, or a touching random moment.
                """.trimIndent()

                val response = withTimeout(AI_TIMEOUT_MS) {
                    model.generateContent(promptText)
                }

                val jsonText = response.text
                if (!jsonText.isNullOrBlank()) {
                    val parsed = parseEventJson(jsonText, timeStamp)
                    if (parsed != null) {
                        return@withContext parsed
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini life event generation timed out after ${AI_TIMEOUT_MS}ms", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini life event generation failed: ${e.message}. Using procedural fallback.", e)
            }
        }

        // Procedural narrative fallback tailored to character state
        createProceduralEvent(soul)
    }

    private fun parseEventJson(rawJson: String, timeStamp: String): GeminiLifeEvent? {
        return try {
            val json = JSONObject(rawJson)
            val title = json.optString("title", "A Sudden Ripple in Daily Routine")
            val desc = json.optString("description", "A brief encounter made the clock stand still for a moment.")
            val emoji = json.optString("iconEmoji", "✨")
            val category = json.optString("category", "Daily Chronicle")
            val hungerDelta = json.optDouble("hungerDelta", 0.0).toFloat().coerceIn(-25f, 25f)
            val energyDelta = json.optDouble("energyDelta", 0.0).toFloat().coerceIn(-25f, 25f)
            val socialDelta = json.optDouble("socialDelta", 0.0).toFloat().coerceIn(-30f, 30f)
            val sanityDelta = json.optDouble("sanityDelta", 0.0).toFloat().coerceIn(-25f, 25f)

            GeminiLifeEvent(
                id = UUID.randomUUID().toString(),
                title = title,
                description = desc,
                iconEmoji = emoji,
                category = category,
                hungerDelta = hungerDelta,
                energyDelta = energyDelta,
                socialDelta = socialDelta,
                sanityDelta = sanityDelta,
                timestampFormatted = timeStamp,
                isGeminiGenerated = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing Gemini life event JSON: ${e.message}")
            null
        }
    }

    /**
     * Procedural life events with rich variety across occupations and emotional states.
     */
    fun createProceduralEvent(soul: HumanSoul): GeminiLifeEvent {
        val timeStamp = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

        val eventsPool = listOf(
            GeminiLifeEvent(
                title = "30-Minute Phone Call from Mom",
                description = "She talked about neighborhood gossip, her garden tomatoes, and asked if you're eating well. A bit overwhelming, but comforting.",
                iconEmoji = "📞",
                category = "Social Connection",
                hungerDelta = 0f,
                energyDelta = -5f,
                socialDelta = 25f,
                sanityDelta = 10f,
                timestampFormatted = timeStamp,
                isGeminiGenerated = false
            ),
            GeminiLifeEvent(
                title = "Bodega Cat Encounter",
                description = "While picking up supplies, a calico cat hopped onto the counter and demanded chin scratches. The whole deli paused in collective peace.",
                iconEmoji = "🐈",
                category = "Street Encounter",
                hungerDelta = 0f,
                energyDelta = 5f,
                socialDelta = 15f,
                sanityDelta = 20f,
                timestampFormatted = timeStamp,
                isGeminiGenerated = false
            ),
            GeminiLifeEvent(
                title = "Unexpected Office Free Bagels",
                description = "Someone from management left a box of cinnamon raisin and everything bagels in the breakroom. You grabbed two before the rush.",
                iconEmoji = "🥯",
                category = "Daily Miracle",
                hungerDelta = 25f,
                energyDelta = 10f,
                socialDelta = 5f,
                sanityDelta = 5f,
                timestampFormatted = timeStamp,
                isGeminiGenerated = false
            ),
            GeminiLifeEvent(
                title = "Ghosted by Weekend Plans",
                description = "The group chat went silent three hours before dinner. You are left alone in your room with quiet background music and existential dread.",
                iconEmoji = "📱",
                category = "Social Friction",
                hungerDelta = -5f,
                energyDelta = 0f,
                socialDelta = -20f,
                sanityDelta = -15f,
                timestampFormatted = timeStamp,
                isGeminiGenerated = false
            ),
            GeminiLifeEvent(
                title = "Run-In with an Old College Rival",
                description = "Bumped into them at the crosswalk. Awkward small talk ensued where both sides pretended their careers are soaring without any setbacks.",
                iconEmoji = "👀",
                category = "Social Encounter",
                hungerDelta = 0f,
                energyDelta = -10f,
                socialDelta = 10f,
                sanityDelta = -10f,
                timestampFormatted = timeStamp,
                isGeminiGenerated = false
            ),
            GeminiLifeEvent(
                title = "Late-Night Rain on the Window",
                description = "The storm outside washed over the city. A rare quiet 20 minutes where no one emailed, texted, or demanded anything of your existence.",
                iconEmoji = "🌧️",
                category = "Quiet Solitude",
                hungerDelta = 0f,
                energyDelta = 15f,
                socialDelta = -5f,
                sanityDelta = 25f,
                timestampFormatted = timeStamp,
                isGeminiGenerated = false
            ),
            GeminiLifeEvent(
                title = "A Compliment from a Stranger",
                description = "Someone complimented your jacket in the subway elevator. You will think about this positive remark for the next three weeks.",
                iconEmoji = "✨",
                category = "Heartwarming",
                hungerDelta = 0f,
                energyDelta = 10f,
                socialDelta = 20f,
                sanityDelta = 15f,
                timestampFormatted = timeStamp,
                isGeminiGenerated = false
            )
        )

        return eventsPool.random(Random(System.currentTimeMillis()))
    }
}
