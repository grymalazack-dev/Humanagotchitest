package com.example.sim

import android.util.Log
import com.example.data.SoulArchetypes
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

object GeminiSoulFabricator {
    private const val TAG = "GeminiSoulFabricator"
    private const val AI_TIMEOUT_MS = 45_000L

    private val generativeModel by lazy {
        try {
            val config = generationConfig {
                responseMimeType = "application/json"
            }
            Firebase.ai.generativeModel("gemini-3.8-flash", generationConfig = config)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase AI model: ${e.message}", e)
            null
        }
    }

    /**
     * Generates a completely novel, wildly unique human being with their own vices and room theme.
     */
    suspend fun fabricateSoul(customPrompt: String? = null): HumanSoul = withContext(Dispatchers.IO) {
        val model = generativeModel
        if (model != null) {
            try {
                val promptText = """
                    Generate a unique, highly specific, darkly comic or deeply human person for a Tamagotchi-style life maintenance simulator.
                    Could be anyone: an undercover circus acrobat, a burned-out politician, a late-night radio host, a subway busker, a Michelin-star pastry chef, etc.
                    ${if (!customPrompt.isNullOrBlank()) "Special user request: $customPrompt" else ""}
                    
                    Return pure JSON matching this exact structure:
                    {
                      "name": "Full Name",
                      "age": 32,
                      "occupation": "Job / Life Role",
                      "backstory": "1-2 sentences about their specific life struggle.",
                      "personalityQuote": "A funny or poignant quote they say when stressed.",
                      "traits": ["Trait 1", "Trait 2", "Trait 3"],
                      "roomType": "CLASSROOM|NEON_STUDIO|CORPORATE_CUBICLE|HOSPITAL_ROOM|ART_STUDIO|SUBURBAN_GARAGE|SCIENCE_LAB|DIVE_APARTMENT",
                      "wallColorHex": "#1F2937",
                      "floorColorHex": "#374151",
                      "accentColorHex": "#F59E0B",
                      "uniqueMeter1": {
                        "name": "Meter 1 Name",
                        "iconEmoji": "⚡",
                        "direction": "DECAYS_DOWN",
                        "consequence": "What happens if this depletes or overflows"
                      },
                      "uniqueMeter2": {
                        "name": "Meter 2 Name",
                        "iconEmoji": "📦",
                        "direction": "ACCUMULATES_UP",
                        "consequence": "What happens if this overflows"
                      },
                      "vices": [
                        {
                          "title": "Vice Name",
                          "iconEmoji": "☕",
                          "description": "What they do to cope.",
                          "satisfactionGain": 25,
                          "healthImpact": -5,
                          "sanityGain": 20
                        },
                        {
                          "title": "Second Vice",
                          "iconEmoji": "🎮",
                          "description": "Secondary coping mechanism.",
                          "satisfactionGain": 20,
                          "healthImpact": -2,
                          "sanityGain": 15
                        }
                      ]
                    }
                """.trimIndent()

                val response = withTimeout(AI_TIMEOUT_MS) {
                    model.generateContent(promptText)
                }

                val jsonText = response.text
                if (!jsonText.isNullOrBlank()) {
                    val parsed = parseSoulJson(jsonText)
                    if (parsed != null) {
                        return@withContext parsed
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini soul fabrication timed out after ${AI_TIMEOUT_MS}ms", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini fabrication failed, falling back to procedural generation: ${e.message}", e)
            }
        }

        // Seamless fallback to procedural creation
        createProceduralSoul(customPrompt)
    }

    private fun parseSoulJson(rawJson: String): HumanSoul? {
        return try {
            val json = JSONObject(rawJson)
            val name = json.optString("name", "Alex Sterling")
            val age = json.optInt("age", 30)
            val occupation = json.optString("occupation", "Freelance Night Archivist")
            val backstory = json.optString("backstory", "Digitizing 19th century microfiche while living off canned soup.")
            val quote = json.optString("personalityQuote", "If I blink, the scan will blur.")
            val traitsArray = json.optJSONArray("traits")
            val traits = mutableListOf<String>()
            if (traitsArray != null) {
                for (i in 0 until traitsArray.length()) {
                    traits.add(traitsArray.getString(i))
                }
            } else {
                traits.addAll(listOf("Persistent", "Caffeine-fueled"))
            }

            val roomTypeStr = json.optString("roomType", "DIVE_APARTMENT")
            val roomType = try {
                RoomType.valueOf(roomTypeStr)
            } catch (e: Exception) {
                RoomType.DIVE_APARTMENT
            }

            val wallHex = parseColorHex(json.optString("wallColorHex", "#1A202C"), 0xFF1A202CL)
            val floorHex = parseColorHex(json.optString("floorColorHex", "#2D3748"), 0xFF2D3748L)
            val accentHex = parseColorHex(json.optString("accentColorHex", "#38B2AC"), 0xFF38B2ACL)

            val m1Obj = json.optJSONObject("uniqueMeter1")
            val m2Obj = json.optJSONObject("uniqueMeter2")

            val meter1 = UniqueMeter(
                id = "ai_meter_1",
                name = m1Obj?.optString("name", "Focus") ?: "Daily Drive",
                iconEmoji = m1Obj?.optString("iconEmoji", "🎯") ?: "🎯",
                value = 70f,
                direction = if (m1Obj?.optString("direction") == "ACCUMULATES_UP") MeterDirection.ACCUMULATES_UP else MeterDirection.DECAYS_DOWN,
                criticalConsequence = m1Obj?.optString("consequence", "Burnout") ?: "Burnout",
                accentColorHex = accentHex
            )

            val meter2 = UniqueMeter(
                id = "ai_meter_2",
                name = m2Obj?.optString("name", "Stress Backlog") ?: "Life Entropy",
                iconEmoji = m2Obj?.optString("iconEmoji", "⏳") ?: "⏳",
                value = 40f,
                direction = if (m2Obj?.optString("direction") == "DECAYS_DOWN") MeterDirection.DECAYS_DOWN else MeterDirection.ACCUMULATES_UP,
                criticalConsequence = m2Obj?.optString("consequence", "Panic") ?: "Panic",
                accentColorHex = 0xFFFF5722
            )

            val vices = mutableListOf<ViceAction>()
            val vicesArr = json.optJSONArray("vices")
            if (vicesArr != null) {
                for (i in 0 until vicesArr.length()) {
                    val vObj = vicesArr.getJSONObject(i)
                    vices.add(
                        ViceAction(
                            id = "ai_vice_$i",
                            title = vObj.optString("title", "Vent Session"),
                            iconEmoji = vObj.optString("iconEmoji", "☕"),
                            description = vObj.optString("description", "Take a breather."),
                            satisfactionGain = vObj.optDouble("satisfactionGain", 25.0).toFloat(),
                            healthImpact = vObj.optDouble("healthImpact", -4.0).toFloat(),
                            sanityGain = vObj.optDouble("sanityGain", 18.0).toFloat()
                        )
                    )
                }
            }

            if (vices.isEmpty()) {
                vices.add(
                    ViceAction(
                        id = "ai_vice_default",
                        title = "Take a Deep Breath",
                        iconEmoji = "🫁",
                        description = "Close eyes and hope for the best.",
                        satisfactionGain = 20f,
                        healthImpact = 0f,
                        sanityGain = 20f
                    )
                )
            }

            HumanSoul(
                id = UUID.randomUUID().toString(),
                name = name,
                age = age,
                occupation = occupation,
                backstory = backstory,
                personalityQuote = quote,
                traits = traits,
                theme = LifeTheme(
                    themeId = "ai_theme_${UUID.randomUUID().toString().take(6)}",
                    wallColor = wallHex,
                    floorColor = floorHex,
                    baseboardColor = (floorHex and 0xFF000000L) or ((floorHex and 0x00FFFFFFL) / 2),
                    accentColor = accentHex,
                    primaryColor = accentHex,
                    roomType = roomType,
                    wallpaperStyle = WallpaperStyle.SOLID,
                    vibeDescription = "Custom generated living space."
                ),
                hunger = 65f,
                energy = 60f,
                sanity = 58f,
                physicalHealth = 75f,
                uniqueMeters = listOf(meter1, meter2),
                vices = vices
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing AI soul JSON: ${e.message}")
            null
        }
    }

    private fun parseColorHex(hex: String, fallback: Long): Long {
        return try {
            val clean = hex.removePrefix("#")
            val colorInt = clean.toLong(16)
            if (clean.length == 6) {
                0xFF000000L or colorInt
            } else {
                colorInt
            }
        } catch (e: Exception) {
            fallback
        }
    }

    private fun createProceduralSoul(hint: String?): HumanSoul {
        val proceduralNames = listOf(
            "Samir Al-Mansoor", "Kassandra Wu", "Gareth Brody", "Zoe Callahan",
            "Mateo Hernandez", "Freja Lindqvist", "Tariq Washington", "Anya Petrenko"
        )
        val occupations = listOf(
            "Michelin-Star Pastry Sous Chef" to ("Sugar Rush Dependency" to "Order Ticket Avalanche"),
            "Undercover Airport TSA Inspector" to ("Baggage Vigilance" to "Shift Boredom"),
            "Late Night AM Radio Host" to ("Caller Patience" to "Cigarette Ash Accumulation"),
            "Vintage Arcade Repair Tech" to ("Solder Fume Inhalation" to "Coin Jam Backlog"),
            "Freelance Courtroom Sketch Artist" to ("Hand Cramp Severity" to "Drama High Stakes"),
            "Long-Haul Rig Driver" to ("Highway Hypnosis" to "Logbook Audit Threat")
        )

        val selectedOcc = occupations.random()
        val name = proceduralNames.random()
        val roomTypes = RoomType.values().toList()
        val randomRoom = roomTypes.random()

        return HumanSoul(
            id = UUID.randomUUID().toString(),
            name = name,
            age = (23..58).random(),
            occupation = selectedOcc.first,
            backstory = "Navigating intense daily pressure while desperately keeping the wheels turning.",
            personalityQuote = "Just give me 10 uninterrupted minutes and nobody gets hurt.",
            traits = listOf("Dedicated", "Sleep-Deprived", "Resourceful"),
            theme = LifeTheme(
                themeId = "procedural_${UUID.randomUUID().toString().take(6)}",
                wallColor = 0xFF212529,
                floorColor = 0xFF343A40,
                baseboardColor = 0xFF1B1E21,
                accentColor = 0xFFFFC107,
                primaryColor = 0xFF17A2B8,
                roomType = randomRoom,
                wallpaperStyle = WallpaperStyle.WOOD_PANEL,
                vibeDescription = "A lived-in workspace full of history and tension."
            ),
            hunger = 60f,
            energy = 65f,
            sanity = 55f,
            physicalHealth = 80f,
            uniqueMeters = listOf(
                UniqueMeter(
                    id = "proc_meter_1",
                    name = selectedOcc.second.first,
                    iconEmoji = "🔋",
                    value = 70f,
                    direction = MeterDirection.DECAYS_DOWN,
                    criticalConsequence = "Total stamina collapse",
                    accentColorHex = 0xFF4CAF50
                ),
                UniqueMeter(
                    id = "proc_meter_2",
                    name = selectedOcc.second.second,
                    iconEmoji = "⚠️",
                    value = 35f,
                    direction = MeterDirection.ACCUMULATES_UP,
                    criticalConsequence = "System disaster & panic",
                    accentColorHex = 0xFFF44336
                )
            ),
            vices = listOf(
                ViceAction(
                    id = "proc_vice_1",
                    title = "Double Shot Energy Brew",
                    iconEmoji = "🥫",
                    description = "Gulp down cold caffeine to stay on feet.",
                    satisfactionGain = 25f,
                    healthImpact = -4f,
                    sanityGain = 15f,
                    energyImpact = 20f
                ),
                ViceAction(
                    id = "proc_vice_2",
                    title = "Take 5 in the Alley",
                    iconEmoji = "💨",
                    description = "Step into the cold night air to reset breathing.",
                    satisfactionGain = 20f,
                    healthImpact = 0f,
                    sanityGain = 22f,
                    energyImpact = -5f
                )
            )
        )
    }
}
