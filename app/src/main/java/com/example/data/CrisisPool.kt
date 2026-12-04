package com.example.data

import com.example.model.CrisisChoice
import com.example.model.HumanSoul
import com.example.model.LifeCrisis
import java.util.UUID

object CrisisPool {

    fun generateCrisisForSoul(soul: HumanSoul): LifeCrisis {
        val candidates = mutableListOf<LifeCrisis>()

        // 1. Universal human dilemmas
        candidates.add(
            LifeCrisis(
                id = UUID.randomUUID().toString(),
                title = "3 AM Existential Panic Attack!",
                iconEmoji = "😱",
                description = "Heart is racing at 140 bpm. The ceiling fan is spinning and every life choice feels like a catastrophic mistake.",
                timeLimitSeconds = 25,
                choices = listOf(
                    CrisisChoice(
                        label = "Box Breathing & Cold Splash",
                        outcomeDescription = "Splashed ice water on face and regained physical control.",
                        sanityDelta = 18f,
                        energyDelta = -8f,
                        healthDelta = 5f
                    ),
                    CrisisChoice(
                        label = "Call 24/7 Helpline",
                        outcomeDescription = "A calm voice helped ground reality. Sanity stabilized.",
                        sanityDelta = 30f,
                        energyDelta = -5f,
                        healthDelta = 0f
                    ),
                    CrisisChoice(
                        label = "Binge Junk Food & Doomscroll",
                        outcomeDescription = "Distracted the mind, but body feels toxic and sluggish.",
                        sanityDelta = 5f,
                        hungerDelta = 30f,
                        energyDelta = -18f,
                        healthDelta = -8f
                    )
                )
            )
        )

        candidates.add(
            LifeCrisis(
                id = UUID.randomUUID().toString(),
                title = "Sudden Flu & High Fever!",
                iconEmoji = "🤒",
                description = "Temperature spiked to 102°F. Sweating through clothes while obligations pile up.",
                timeLimitSeconds = 25,
                choices = listOf(
                    CrisisChoice(
                        label = "Cancel Everything & Sleep",
                        outcomeDescription = "Took fever reducer and slept for 14 hours. Vitals restored.",
                        healthDelta = 25f,
                        energyDelta = 25f,
                        sanityDelta = 10f,
                        hungerDelta = -20f
                    ),
                    CrisisChoice(
                        label = "Power Through on Adrenaline",
                        outcomeDescription = "Refused to stop. Physical health plummeted dangerously.",
                        healthDelta = -25f,
                        energyDelta = -15f,
                        sanityDelta = -10f
                    )
                )
            )
        )

        // 2. Archetype specific dilemmas
        when (soul.occupation) {
            "High School English Teacher" -> {
                candidates.add(
                    LifeCrisis(
                        id = UUID.randomUUID().toString(),
                        title = "Unannounced Superintendent Walkthrough!",
                        iconEmoji = "🏫",
                        description = "Superintendent and Principal just stepped into Room 204 while students are making paper airplanes.",
                        timeLimitSeconds = 20,
                        choices = listOf(
                            CrisisChoice(
                                label = "Pivot to 'Experimental Inquiry'",
                                outcomeDescription = "Claimed paper airplanes were a metaphor for aerodynamic rhetoric. Superintendent nodded solemnly.",
                                sanityDelta = 20f,
                                energyDelta = -15f,
                                uniqueMeterDelta = -15f
                            ),
                            CrisisChoice(
                                label = "Emergency Pop Quiz",
                                outcomeDescription = "Class silenced immediately in terror. Backlog increased by 30 essays.",
                                sanityDelta = -10f,
                                energyDelta = -5f,
                                uniqueMeterDelta = 25f // more grading!
                            ),
                            CrisisChoice(
                                label = "Fake a Choking Fit",
                                outcomeDescription = "Superintendent fled awkwardly to find the nurse.",
                                sanityDelta = -5f,
                                healthDelta = -5f,
                                uniqueMeterDelta = 0f
                            )
                        )
                    )
                )
            }
            "Underground Sound Tech & Hustler" -> {
                candidates.add(
                    LifeCrisis(
                        id = UUID.randomUUID().toString(),
                        title = "Severe Withdrawal Tremors!",
                        iconEmoji = "⚠️",
                        description = "Hands won't stop shaking. Heart pounding, cold sweat soaking the jacket. Urge to consume is overwhelming.",
                        timeLimitSeconds = 20,
                        choices = listOf(
                            CrisisChoice(
                                label = "Administer Clean Harm Reduction",
                                outcomeDescription = "Stabilized nervous system safely without lethal dose.",
                                healthDelta = 10f,
                                sanityDelta = 20f,
                                uniqueMeterDelta = 25f
                            ),
                            CrisisChoice(
                                label = "White-Knuckle & Drink Hot Tea",
                                outcomeDescription = "Brutal physical agony, but gained fierce self-respect and reduced toxicity.",
                                healthDelta = -15f,
                                sanityDelta = 35f,
                                uniqueMeterDelta = -25f,
                                energyDelta = -20f
                            ),
                            CrisisChoice(
                                label = "Call Trusted Sponsor",
                                outcomeDescription = "Talked down from the edge of relapse. Sanity preserved.",
                                sanityDelta = 30f,
                                healthDelta = 5f,
                                uniqueMeterDelta = 10f
                            )
                        )
                    )
                )
            }
            "Y-Combinator Startup Founder" -> {
                candidates.add(
                    LifeCrisis(
                        id = UUID.randomUUID().toString(),
                        title = "Database Dropped at 3:15 AM!",
                        iconEmoji = "💻",
                        description = "Lead engineer deleted prod PostgreSQL table. Slack is on fire and Demo Day is in 36 hours.",
                        timeLimitSeconds = 20,
                        choices = listOf(
                            CrisisChoice(
                                label = "Red-Bull All-Nighter Restore",
                                outcomeDescription = "Restored from yesterday's backup! But body is vibrating with exhaustion.",
                                energyDelta = -40f,
                                healthDelta = -15f,
                                sanityDelta = 20f,
                                uniqueMeterDelta = -20f
                            ),
                            CrisisChoice(
                                label = "Tweet It As 'Scheduled Upgrade'",
                                outcomeDescription = "Spun the disaster as maintenance. Users believed it, blood pressure skyrocketed.",
                                sanityDelta = -20f,
                                energyDelta = -10f,
                                uniqueMeterDelta = 15f
                            )
                        )
                    )
                )
            }
            "ER Trauma Charge Nurse" -> {
                candidates.add(
                    LifeCrisis(
                        id = UUID.randomUUID().toString(),
                        title = "5-Ambulance Mass Casualty Triage!",
                        iconEmoji = "🚑",
                        description = "Highway pileup just arrived. Trauma bays 1 through 4 are completely maxed out.",
                        timeLimitSeconds = 20,
                        choices = listOf(
                            CrisisChoice(
                                label = "Take Charge & Direct Triage",
                                outcomeDescription = "Clinical mastery saved multiple lives. Exhausted but heroic.",
                                energyDelta = -35f,
                                sanityDelta = 25f,
                                healthDelta = -5f,
                                uniqueMeterDelta = -25f
                            ),
                            CrisisChoice(
                                label = "Call Off-Duty Nurses In",
                                outcomeDescription = "Reinforcements arrived just in time. Triage chaos neutralized.",
                                energyDelta = -15f,
                                sanityDelta = 15f,
                                uniqueMeterDelta = -35f
                            )
                        )
                    )
                )
            }
            "Suburban Dad & Sales Manager" -> {
                candidates.add(
                    LifeCrisis(
                        id = UUID.randomUUID().toString(),
                        title = "Neighbor Greg Mowed Past Property Line!",
                        iconEmoji = "🚜",
                        description = "Greg's zero-turn mower cut 4 inches into Dave's pristine fescue grass and left clippings.",
                        timeLimitSeconds = 20,
                        choices = listOf(
                            CrisisChoice(
                                label = "Walk Over with Two Beers",
                                outcomeDescription = "Diplomatically negotiated boundary over cold lagers. Lawn prestige defended.",
                                sanityDelta = 25f,
                                uniqueMeterDelta = 30f,
                                healthDelta = 0f
                            ),
                            CrisisChoice(
                                label = "Precision Edging Retaliation",
                                outcomeDescription = "Edged the property line like a surgeon with laser precision.",
                                energyDelta = -20f,
                                sanityDelta = 15f,
                                uniqueMeterDelta = 25f
                            )
                        )
                    )
                )
            }
        }

        return candidates.random()
    }
}
