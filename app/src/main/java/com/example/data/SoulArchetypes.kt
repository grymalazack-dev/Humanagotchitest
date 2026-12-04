package com.example.data

import com.example.model.*
import java.util.UUID

object SoulArchetypes {

    val TEACHER = HumanSoul(
        id = "archetype_teacher",
        name = "Marcus Vance",
        age = 38,
        occupation = "High School English Teacher",
        backstory = "Manages 160 teenagers across 5 periods while fighting a district budget freeze and standardized test mandates.",
        personalityQuote = "If I don't get coffee in 3 minutes, the 10th graders win.",
        traits = listOf("Compassionate", "Chronic Insomniac", "Caffeine Addict"),
        theme = LifeTheme(
            themeId = "classroom_theme",
            wallColor = 0xFF2A3D34, // Chalkboard deep slate green
            floorColor = 0xFF5D4037, // Polished school wood floor
            baseboardColor = 0xFF3E2723,
            accentColor = 0xFFFFD54F, // Warm pencil yellow
            primaryColor = 0xFF4CAF50,
            roomType = RoomType.CLASSROOM,
            wallpaperStyle = WallpaperStyle.CHALKBOARD,
            vibeDescription = "Dusty classroom with essay stacks and lukewarm mugs."
        ),
        hunger = 60f,
        energy = 55f,
        sanity = 60f,
        physicalHealth = 85f,
        uniqueMeters = listOf(
            UniqueMeter(
                id = "caffeine",
                name = "Caffeine Level",
                iconEmoji = "☕",
                value = 70f,
                optimalMin = 40f,
                optimalMax = 95f,
                decayRatePerSec = 0.5f,
                direction = MeterDirection.DECAYS_DOWN,
                criticalConsequence = "Lethargic slump in 3rd period",
                accentColorHex = 0xFF795548
            ),
            UniqueMeter(
                id = "grading_backlog",
                name = "Grading Backlog",
                iconEmoji = "📝",
                value = 45f,
                optimalMin = 0f,
                optimalMax = 70f,
                decayRatePerSec = 0.35f,
                direction = MeterDirection.ACCUMULATES_UP,
                criticalConsequence = "Parent-Teacher crisis meltdown",
                accentColorHex = 0xFFE53935
            )
        ),
        vices = listOf(
            ViceAction(
                id = "triple_espresso",
                title = "Triple Espresso",
                iconEmoji = "☕",
                description = "Chug dark roast from a stained thermos.",
                satisfactionGain = 20f,
                healthImpact = -3f,
                sanityGain = 12f,
                uniqueMeterDelta = 35f,
                energyImpact = 25f
            ),
            ViceAction(
                id = "faculty_lounge_vent",
                title = "Faculty Lounge Vent",
                iconEmoji = "🗣️",
                description = "Gripe with the biology teacher about department politics.",
                satisfactionGain = 25f,
                healthImpact = 0f,
                sanityGain = 20f,
                uniqueMeterDelta = -10f,
                energyImpact = -5f
            ),
            ViceAction(
                id = "sneak_donut",
                title = "Stale Faculty Donut",
                iconEmoji = "🍩",
                description = "Eat a powdered donut left from yesterday's meeting.",
                satisfactionGain = 15f,
                healthImpact = -4f,
                sanityGain = 10f,
                uniqueMeterDelta = 5f,
                energyImpact = 8f
            )
        )
    )

    val SUBSTANCE_SURVIVOR = HumanSoul(
        id = "archetype_addict",
        name = "Jax Rivera",
        age = 27,
        occupation = "Underground Sound Tech & Hustler",
        backstory = "Struggling with intense chemical dependency while trying to produce music and navigate turbulent city streets.",
        personalityQuote = "The bass keeps the trembling away, but the cravings never sleep.",
        traits = listOf("Hyper-Creative", "Chemical Dependency", "Street Smart"),
        theme = LifeTheme(
            themeId = "neon_dive_theme",
            wallColor = 0xFF140D24, // Deep neon noir purple
            floorColor = 0xFF211A2E,
            baseboardColor = 0xFF3F1D5A,
            accentColor = 0xFF00E5FF, // Cyber cyan
            primaryColor = 0xFFFF007F, // Hot neon pink
            roomType = RoomType.NEON_STUDIO,
            wallpaperStyle = WallpaperStyle.BRICK_NEON,
            vibeDescription = "Dim neon basement filled with synthesizer cables and ash."
        ),
        hunger = 45f,
        energy = 65f,
        sanity = 40f,
        physicalHealth = 58f,
        uniqueMeters = listOf(
            UniqueMeter(
                id = "craving_saturation",
                name = "Craving Saturation",
                iconEmoji = "🧪",
                value = 65f,
                optimalMin = 35f,
                optimalMax = 85f,
                decayRatePerSec = 0.6f,
                direction = MeterDirection.DECAYS_DOWN,
                criticalConsequence = "Severe withdrawal panic and tremors",
                accentColorHex = 0xFFFF4081
            ),
            UniqueMeter(
                id = "toxicity_risk",
                name = "System Toxicity",
                iconEmoji = "⚠️",
                value = 35f,
                optimalMin = 0f,
                optimalMax = 65f,
                decayRatePerSec = -0.2f, // Clears slowly over time
                direction = MeterDirection.ACCUMULATES_UP,
                criticalConsequence = "Medical emergency / Toxicity crash",
                accentColorHex = 0xFFFF1744
            )
        ),
        vices = listOf(
            ViceAction(
                id = "dose_maintenance",
                title = "Maintain Chemical Balance",
                iconEmoji = "💊",
                description = "Take maintenance dose to stave off violent withdrawal shakes.",
                satisfactionGain = 35f,
                healthImpact = -12f,
                sanityGain = 25f,
                uniqueMeterDelta = 40f, // boosts craving saturation
                energyImpact = 10f
            ),
            ViceAction(
                id = "vape_puff",
                title = "Heavy Nicotine Hit",
                iconEmoji = "💨",
                description = "Deep inhalation to numb the spiraling thoughts.",
                satisfactionGain = 15f,
                healthImpact = -4f,
                sanityGain = 10f,
                uniqueMeterDelta = 12f,
                energyImpact = 5f
            ),
            ViceAction(
                id = "cold_turkey_breath",
                title = "Grounding Exercises",
                iconEmoji = "🧘",
                description = "Sweat through the tremors with deep box breathing.",
                satisfactionGain = -5f,
                healthImpact = 10f,
                sanityGain = 15f,
                uniqueMeterDelta = -15f,
                energyImpact = -10f
            )
        )
    )

    val TECH_FOUNDER = HumanSoul(
        id = "archetype_founder",
        name = "Chloe Chen",
        age = 29,
        occupation = "Y-Combinator Startup Founder",
        backstory = "Burning through $800k in seed funding trying to launch an AI platform before runway expires in 4 months.",
        personalityQuote = "Sleep is just a feature request for version 2.0.",
        traits = listOf("Obsessive", "Visionary", "Burnout Candidate"),
        theme = LifeTheme(
            themeId = "modern_startup_theme",
            wallColor = 0xFF1E242B,
            floorColor = 0xFF2D3748,
            baseboardColor = 0xFF4A5568,
            accentColor = 0xFF68D391, // Growth green
            primaryColor = 0xFF4299E1, // SaaS blue
            roomType = RoomType.CORPORATE_CUBICLE,
            wallpaperStyle = WallpaperStyle.STRIPES,
            vibeDescription = "Standing desk with 3 monitors and a dying succulent."
        ),
        hunger = 50f,
        energy = 60f,
        sanity = 52f,
        physicalHealth = 70f,
        uniqueMeters = listOf(
            UniqueMeter(
                id = "runway_cash",
                name = "Runway Stress",
                iconEmoji = "📉",
                value = 55f,
                optimalMin = 0f,
                optimalMax = 75f,
                decayRatePerSec = 0.4f,
                direction = MeterDirection.ACCUMULATES_UP,
                criticalConsequence = "Investor panic & payroll default",
                accentColorHex = 0xFFFF5722
            ),
            UniqueMeter(
                id = "pitch_readiness",
                name = "Investor Hype",
                iconEmoji = "🚀",
                value = 60f,
                optimalMin = 30f,
                optimalMax = 95f,
                decayRatePerSec = 0.45f,
                direction = MeterDirection.DECAYS_DOWN,
                criticalConsequence = "VC ghosting and missed round",
                accentColorHex = 0xFF4CAF50
            )
        ),
        vices = listOf(
            ViceAction(
                id = "cold_brew_chug",
                title = "Nitro Cold Brew",
                iconEmoji = "🧊",
                description = "Chug $7 nitro cold brew straight from the can.",
                satisfactionGain = 20f,
                healthImpact = -4f,
                sanityGain = 10f,
                uniqueMeterDelta = 25f,
                energyImpact = 30f
            ),
            ViceAction(
                id = "doomscroll_hn",
                title = "Doomscroll Tech News",
                iconEmoji = "📱",
                description = "Check what competitors raised to spike adrenaline.",
                satisfactionGain = 10f,
                healthImpact = 0f,
                sanityGain = -12f,
                uniqueMeterDelta = 15f,
                energyImpact = 15f
            ),
            ViceAction(
                id = "pivot_pitch",
                title = "Impromptu Pivot Deck",
                iconEmoji = "📊",
                description = "Redo 12 slides at midnight with buzzwords.",
                satisfactionGain = 18f,
                healthImpact = -3f,
                sanityGain = 8f,
                uniqueMeterDelta = 20f,
                energyImpact = -15f
            )
        )
    )

    val ER_NURSE = HumanSoul(
        id = "archetype_nurse",
        name = "Elena Rostova",
        age = 34,
        occupation = "ER Trauma Charge Nurse",
        backstory = "Holds the emergency department together through 14-hour night shifts with endless triage sirens.",
        personalityQuote = "I've seen everything and my feet stopped hurting 6 hours ago.",
        traits = listOf("Steel Nerves", "Empathy Fatigue", "Caffeine Survivor"),
        theme = LifeTheme(
            themeId = "hospital_theme",
            wallColor = 0xFF1C2A30, // Hospital seafoam slate
            floorColor = 0xFF37474F,
            baseboardColor = 0xFF263238,
            accentColor = 0xFF4DD0E1, // Cyan scrubs
            primaryColor = 0xFF00ACC1,
            roomType = RoomType.HOSPITAL_ROOM,
            wallpaperStyle = WallpaperStyle.CLINICAL_TILES,
            vibeDescription = "Sterile break room with blinking monitor sounds."
        ),
        hunger = 40f,
        energy = 48f,
        sanity = 62f,
        physicalHealth = 78f,
        uniqueMeters = listOf(
            UniqueMeter(
                id = "empathy_battery",
                name = "Compassion Reserve",
                iconEmoji = "❤️‍🩹",
                value = 55f,
                optimalMin = 25f,
                optimalMax = 90f,
                decayRatePerSec = 0.45f,
                direction = MeterDirection.DECAYS_DOWN,
                criticalConsequence = "Cynical emotional burnout",
                accentColorHex = 0xFFE91E63
            ),
            UniqueMeter(
                id = "triage_chaos",
                name = "Waiting Room Chaos",
                iconEmoji = "🚨",
                value = 40f,
                optimalMin = 0f,
                optimalMax = 75f,
                decayRatePerSec = 0.4f,
                direction = MeterDirection.ACCUMULATES_UP,
                criticalConsequence = "Department bed bottleneck crisis",
                accentColorHex = 0xFFFF1744
            )
        ),
        vices = listOf(
            ViceAction(
                id = "vending_machine_snack",
                title = "3 AM Vending Machine",
                iconEmoji = "🍫",
                description = "Stale peanut butter cups and sour gummies.",
                satisfactionGain = 22f,
                healthImpact = -5f,
                sanityGain = 18f,
                uniqueMeterDelta = 15f,
                energyImpact = 15f
            ),
            ViceAction(
                id = "dark_humor_chat",
                title = "Dark Humor Vent",
                iconEmoji = "💀",
                description = "Laugh about absurd ER cases with the paramedic.",
                satisfactionGain = 25f,
                healthImpact = 0f,
                sanityGain = 22f,
                uniqueMeterDelta = 20f,
                energyImpact = 0f
            ),
            ViceAction(
                id = "compression_break",
                title = "Kick Off Clogs",
                iconEmoji = "🧦",
                description = "Elevate feet on a supply crate for 4 precious minutes.",
                satisfactionGain = 18f,
                healthImpact = 6f,
                sanityGain = 12f,
                uniqueMeterDelta = 5f,
                energyImpact = 12f
            )
        )
    )

    val INDIE_ARTIST = HumanSoul(
        id = "archetype_artist",
        name = "Julian Frost",
        age = 24,
        occupation = "Painter & Part-Time Barista",
        backstory = "Lives in a drafty loft with 4 roommates, spending food money on oil paints and canvas primer.",
        personalityQuote = "The landlord doesn't understand that my blue period requires suffering.",
        traits = listOf("Poetic", "Financially Ruined", "Passionate"),
        theme = LifeTheme(
            themeId = "artist_loft_theme",
            wallColor = 0xFF3D2C24, // Terracotta brick
            floorColor = 0xFF5D4037, // Splattered studio wood
            baseboardColor = 0xFF2B1D16,
            accentColor = 0xFFFF7043, // Vivid acrylic orange
            primaryColor = 0xFFAB47BC,
            roomType = RoomType.ART_STUDIO,
            wallpaperStyle = WallpaperStyle.BRICK_NEON,
            vibeDescription = "Sunlit paint-splattered studio with turpentine aroma."
        ),
        hunger = 35f,
        energy = 65f,
        sanity = 50f,
        physicalHealth = 65f,
        uniqueMeters = listOf(
            UniqueMeter(
                id = "inspiration",
                name = "Creative Muse",
                iconEmoji = "🎨",
                value = 75f,
                optimalMin = 30f,
                optimalMax = 100f,
                decayRatePerSec = 0.5f,
                direction = MeterDirection.DECAYS_DOWN,
                criticalConsequence = "Existential creative paralysis",
                accentColorHex = 0xFFFF9800
            ),
            UniqueMeter(
                id = "rent_overdue",
                name = "Rent Deficit",
                iconEmoji = "💸",
                value = 50f,
                optimalMin = 0f,
                optimalMax = 80f,
                decayRatePerSec = 0.35f,
                direction = MeterDirection.ACCUMULATES_UP,
                criticalConsequence = "Eviction notice tacked to front door",
                accentColorHex = 0xFFD32F2F
            )
        ),
        vices = listOf(
            ViceAction(
                id = "roll_cigarette",
                title = "Roll-Your-Own Smoke",
                iconEmoji = "🚬",
                description = "Stand on the fire escape in the rain pondering mortality.",
                satisfactionGain = 25f,
                healthImpact = -8f,
                sanityGain = 20f,
                uniqueMeterDelta = 25f,
                energyImpact = 5f
            ),
            ViceAction(
                id = "thrift_store_dig",
                title = "Dig for Vinyl",
                iconEmoji = "📻",
                description = "Spend last $6 on an obscure Romanian folk album.",
                satisfactionGain = 30f,
                healthImpact = 0f,
                sanityGain = 25f,
                uniqueMeterDelta = 30f,
                energyImpact = -5f
            )
        )
    )

    val SUBURBAN_DAD = HumanSoul(
        id = "archetype_dad",
        name = "Dave Miller",
        age = 43,
        occupation = "Suburban Dad & Sales Manager",
        backstory = "Protects the thermostat with his life while managing Little League schedules and keeping the lawn immaculate.",
        personalityQuote = "I'm not sleeping, I'm just resting my eyes during this movie.",
        traits = listOf("Fixer", "Lawn Perfectionist", "Dad Humor"),
        theme = LifeTheme(
            themeId = "garage_theme",
            wallColor = 0xFF263238, // Pegboard slate
            floorColor = 0xFF37474F, // Concrete floor
            baseboardColor = 0xFF455A64,
            accentColor = 0xFF8BC34A, // Kentucky bluegrass green
            primaryColor = 0xFFFFC107,
            roomType = RoomType.SUBURBAN_GARAGE,
            wallpaperStyle = WallpaperStyle.WOOD_PANEL,
            vibeDescription = "Organized garage smelling of motor oil and cut grass."
        ),
        hunger = 70f,
        energy = 55f,
        sanity = 75f,
        physicalHealth = 80f,
        uniqueMeters = listOf(
            UniqueMeter(
                id = "lawn_prestige",
                name = "Lawn Quality",
                iconEmoji = "🌱",
                value = 85f,
                optimalMin = 40f,
                optimalMax = 100f,
                decayRatePerSec = 0.4f,
                direction = MeterDirection.DECAYS_DOWN,
                criticalConsequence = "Crabgrass shame in HOA neighborhood",
                accentColorHex = 0xFF4CAF50
            ),
            UniqueMeter(
                id = "kid_chaos",
                name = "Household Chaos",
                iconEmoji = "🧸",
                value = 35f,
                optimalMin = 0f,
                optimalMax = 70f,
                decayRatePerSec = 0.45f,
                direction = MeterDirection.ACCUMULATES_UP,
                criticalConsequence = "Living room transformed into warzone",
                accentColorHex = 0xFFFF9800
            )
        ),
        vices = listOf(
            ViceAction(
                id = "thermostat_guard",
                title = "Check Thermostat",
                iconEmoji = "🌡️",
                description = "Firmly adjust dial back to exactly 68 degrees.",
                satisfactionGain = 20f,
                healthImpact = 0f,
                sanityGain = 18f,
                uniqueMeterDelta = 10f,
                energyImpact = 2f
            ),
            ViceAction(
                id = "craft_ipa",
                title = "Hoppy Craft IPA",
                iconEmoji = "🍺",
                description = "Crack an over-hopped double IPA while staring at lawn.",
                satisfactionGain = 25f,
                healthImpact = -5f,
                sanityGain = 22f,
                uniqueMeterDelta = 15f,
                energyImpact = -8f
            ),
            ViceAction(
                id = "hardware_store_wander",
                title = "Walk Home Depot Aisles",
                iconEmoji = "🔨",
                description = "Touch sandpaper and admire cordless drills for 45 min.",
                satisfactionGain = 28f,
                healthImpact = 2f,
                sanityGain = 26f,
                uniqueMeterDelta = 25f,
                energyImpact = -5f
            )
        )
    )

    val ALL_ARCHETYPES = listOf(
        TEACHER,
        SUBSTANCE_SURVIVOR,
        TECH_FOUNDER,
        ER_NURSE,
        INDIE_ARTIST,
        SUBURBAN_DAD
    )

    fun getRandomArchetype(): HumanSoul {
        val base = ALL_ARCHETYPES.random()
        return base.copy(
            id = UUID.randomUUID().toString(),
            survivalSeconds = 0L,
            isAlive = true,
            causeOfDeath = null
        )
    }
}
