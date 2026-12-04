package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SoulArchetypes
import com.example.data.local.ActiveSoulEntity
import com.example.data.local.Character
import com.example.data.local.Human
import com.example.data.local.HumanagotchiDatabase
import com.example.data.local.toActiveSoulEntity
import com.example.data.local.toCharacter
import com.example.data.local.toHistoryEntity
import com.example.data.local.toHuman
import com.example.data.repository.SoulRepository
import com.example.model.CharacterAnimState
import com.example.model.LifeStage
import com.example.model.MemorialRecord
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.components.DynamicVitalIcon
import com.example.ui.components.VitalStatusLevel
import com.example.ui.components.VitalType
import com.example.ui.components.resolveVitalStatus
import com.example.ui.theme.HumanagotchiTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: HumanagotchiDatabase
    private lateinit var repository: SoulRepository

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HumanagotchiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SoulRepository(db.activeSoulDao(), db.soulHistoryDao(), db.characterDao(), db.humanDao())
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun readStringFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Humanagotchi", appName)
    }

    @Test
    fun testSoulArchetypesInitialized() {
        val archetypes = SoulArchetypes.ALL_ARCHETYPES
        assertTrue("Archetypes list must not be empty", archetypes.isNotEmpty())
        archetypes.forEach { soul ->
            assertTrue("Soul name must not be blank", soul.name.isNotBlank())
            assertTrue("Soul must have at least one vice", soul.vices.isNotEmpty())
            assertTrue("Soul must have unique meters", soul.uniqueMeters.isNotEmpty())
            assertTrue("Overall wellbeing should be valid", soul.overallWellbeing in 0f..100f)
        }
    }

    @Test
    fun testActiveSoulPersistenceInRoom() = runBlocking {
        val soul = SoulArchetypes.TEACHER
        val inGameClock = 36000L

        // Save active soul to repository / Room
        repository.saveActiveSoul(soul, inGameClock)

        // Query back directly and verify all fields preserved
        val loaded = repository.getActiveSoulEntity()
        assertNotNull(loaded)
        assertEquals(soul.id, loaded!!.soulId)
        assertEquals(soul.name, loaded.name)
        assertEquals(soul.occupation, loaded.occupation)
        assertEquals(soul.hunger, loaded.hunger, 0.01f)
        assertEquals(soul.energy, loaded.energy, 0.01f)
        assertEquals(soul.sanity, loaded.sanity, 0.01f)
        assertEquals(soul.physicalHealth, loaded.physicalHealth, 0.01f)
        assertEquals(inGameClock, loaded.inGameSeconds)
        assertEquals(soul.uniqueMeters.size, loaded.uniqueMeters.size)
        assertEquals(soul.vices.size, loaded.vices.size)
        assertEquals(soul.theme.themeId, loaded.theme.themeId)

        // Convert back to domain HumanSoul
        val domainSoul = loaded.toHumanSoul()
        assertEquals(soul.name, domainSoul.name)
        assertEquals(soul.theme.roomType, domainSoul.theme.roomType)

        // Test updating vitals and re-saving
        val updatedSoul = domainSoul.copy(
            hunger = 95f,
            animState = CharacterAnimState.HAPPY,
            currentThought = "Coffee has revived me!"
        )
        repository.saveActiveSoul(updatedSoul, inGameClock + 120L)

        val reloaded = repository.getActiveSoulEntity()
        assertNotNull(reloaded)
        assertEquals(95f, reloaded!!.hunger, 0.01f)
        assertEquals(CharacterAnimState.HAPPY, reloaded.animState)
        assertEquals("Coffee has revived me!", reloaded.currentThought)
    }

    @Test
    fun testSoulHistoryMemorialPersistenceInRoom() = runBlocking {
        val memorial = MemorialRecord(
            soulId = "test_soul_123",
            name = "Jax Rivera",
            occupation = "Sound Tech",
            age = 27,
            survivedSeconds = 1800L,
            outcomeStatus = "Overcame Withdrawal and Found Peace",
            finalQuote = "The music plays on."
        )

        repository.saveMemorial(memorial)

        val historyList = repository.getAllHistory()
        assertEquals(1, historyList.size)
        val first = historyList[0]
        assertEquals("test_soul_123", first.soulId)
        assertEquals("Jax Rivera", first.name)
        assertEquals(1800L, first.survivedSeconds)
        assertEquals("The music plays on.", first.finalQuote)

        // Test Flow emission
        val flowValue = repository.historyFlow.first()
        assertEquals(1, flowValue.size)
        assertEquals("Jax Rivera", flowValue[0].name)
    }

    @Test
    fun testCharacterStatsScreenDataFromRoom() = runBlocking {
        // Save soul to Room
        val teacher = SoulArchetypes.TEACHER.copy(
            energy = 62f,
            hunger = 44f,
            sanity = 35f // Stress = 100 - 35 = 65%
        )
        repository.saveActiveSoul(teacher, 7200L)

        // Read through activeSoulEntityFlow (the exact flow powering CharacterStatsScreen)
        val entity = repository.activeSoulEntityFlow.first()
        assertNotNull(entity)
        assertEquals(62f, entity!!.energy, 0.01f)
        assertEquals(44f, entity.hunger, 0.01f)
        assertEquals(35f, entity.sanity, 0.01f)

        // Verify stress calculation matches the screen's logic (100 - sanity)
        val calculatedStress = (100f - entity.sanity).coerceIn(0f, 100f)
        assertEquals(65f, calculatedStress, 0.01f)
    }

    @Test
    fun testFeedSleepRelaxActionButtonsUpdateRoomDatabase() = runBlocking {
        // Initial state: tired (30%), hungry (25%), stressed (sanity 40% -> stress 60%)
        val initialSoul = SoulArchetypes.TEACHER.copy(
            energy = 30f,
            hunger = 25f,
            sanity = 40f
        )
        repository.saveActiveSoul(initialSoul, 1000L)

        // 1. Test Feed Action: +35 hunger, -10 stress (+10 sanity)
        val fedEntity = repository.feedCharacter(hungerGain = 35f, stressReduction = 10f)
        assertNotNull(fedEntity)
        assertEquals(60f, fedEntity!!.hunger, 0.01f) // 25 + 35 = 60
        assertEquals(50f, fedEntity.sanity, 0.01f) // 40 + 10 = 50 (stress dropped to 50)
        assertEquals(30f, fedEntity.energy, 0.01f) // energy unchanged

        // 2. Test Sleep Action: +40 energy, -15 stress (+15 sanity)
        val sleptEntity = repository.sleepCharacter(energyGain = 40f, stressReduction = 15f)
        assertNotNull(sleptEntity)
        assertEquals(70f, sleptEntity!!.energy, 0.01f) // 30 + 40 = 70
        assertEquals(65f, sleptEntity.sanity, 0.01f) // 50 + 15 = 65 (stress dropped to 35)
        assertEquals(CharacterAnimState.SLEEPING, sleptEntity.animState)

        // 3. Test Relax Action: -30 stress (+30 sanity), +5 energy
        val relaxedEntity = repository.relaxCharacter(stressReduction = 30f, energyGain = 5f)
        assertNotNull(relaxedEntity)
        assertEquals(95f, relaxedEntity!!.sanity, 0.01f) // 65 + 30 = 95 (stress dropped to 5)
        assertEquals(75f, relaxedEntity.energy, 0.01f) // 70 + 5 = 75
        assertEquals(60f, relaxedEntity.hunger, 0.01f) // hunger unchanged

        // Verify persistent entity read directly from Room matches
        val persisted = repository.getActiveSoulEntity()
        assertNotNull(persisted)
        assertEquals(60f, persisted!!.hunger, 0.01f)
        assertEquals(75f, persisted.energy, 0.01f)
        assertEquals(95f, persisted.sanity, 0.01f)
        val finalStress = (100f - persisted.sanity).coerceIn(0f, 100f)
        assertEquals(5f, finalStress, 0.01f)
    }

    @Test
    fun testCharacterEntityAndDao() = runBlocking {
        val characterDao = db.characterDao()

        // 1. Define a Character entity in Room with unique personality and vice
        val customCharacter = Character(
            id = "char_cynical_001",
            name = "Aria Blake",
            age = 31,
            occupation = "Investigative Journalist",
            personality = "Cynical Idealist",
            vice = "Midnight Cold Brew & Cheap Cigarettes",
            backstory = "Chasing corruption scandals on 4 hours of sleep and cold press coffee.",
            personalityQuote = "The truth is ugly, but denial is fatal.",
            traits = listOf("Relentless", "Insomniac", "Hyper-Focused"),
            energy = 45f,
            hunger = 60f,
            stress = 70f,
            physicalHealth = 82f,
            uniqueConditionName = "Whistleblower Paranoia",
            uniqueConditionValue = 75f,
            roomType = "DIVE_APARTMENT",
            isCurrentlyActive = false
        )

        // 2. Insert into Room database
        characterDao.insertCharacter(customCharacter)

        // 3. Query back by ID
        val fetched = characterDao.getCharacterById("char_cynical_001")
        assertNotNull("Character entity must be retrieved from Room", fetched)
        assertEquals("Aria Blake", fetched!!.name)
        assertEquals("Cynical Idealist", fetched.personality)
        assertEquals("Midnight Cold Brew & Cheap Cigarettes", fetched.vice)
        assertEquals("Relentless", fetched.traits[0])
        assertEquals(70f, fetched.stress, 0.01f)
        assertEquals("DIVE_APARTMENT", fetched.roomType)

        // 4. Test setting as active character
        characterDao.setActiveCharacter("char_cynical_001")
        val activeChar = characterDao.getActiveCharacter()
        assertNotNull(activeChar)
        assertEquals("char_cynical_001", activeChar!!.id)
        assertTrue(activeChar.isCurrentlyActive)

        // 5. Test ActiveCharacterFlow emission
        val activeFlowChar = characterDao.getActiveCharacterFlow().first()
        assertNotNull(activeFlowChar)
        assertEquals("Cynical Idealist", activeFlowChar!!.personality)
        assertEquals("Midnight Cold Brew & Cheap Cigarettes", activeFlowChar.vice)

        // 6. Test repository level queries
        val repoChar = repository.getCharacterById("char_cynical_001")
        assertNotNull(repoChar)
        assertEquals("Cynical Idealist", repoChar!!.personality)
        assertEquals("Midnight Cold Brew & Cheap Cigarettes", repoChar.vice)

        // 7. Test toCharacter() mapping preserves personality and vice from HumanSoul
        val teacherSoul = SoulArchetypes.TEACHER
        val teacherCharacter = teacherSoul.toCharacter(isCurrentlyActive = true)
        assertEquals(teacherSoul.id, teacherCharacter.id)
        assertEquals(teacherSoul.name, teacherCharacter.name)
        assertTrue("Personality attribute must not be blank", teacherCharacter.personality.isNotBlank())
        assertTrue("Vice attribute must not be blank", teacherCharacter.vice.isNotBlank())
    }

    @Test
    fun testSocializeActionAndLifeEvents() = runBlocking {
        // Initial state: low social needs (25%)
        val initialSoul = SoulArchetypes.TEACHER.copy(
            hunger = 70f,
            energy = 60f,
            socialNeeds = 25f,
            sanity = 50f
        )
        repository.saveActiveSoul(initialSoul, 1000L)

        // Test Socialize Action: +35 social, -15 stress (+15 sanity), -5 energy
        val socialized = repository.socializeCharacter(socialGain = 35f, stressReduction = 15f)
        assertNotNull(socialized)
        assertEquals(60f, socialized!!.socialNeeds, 0.01f) // 25 + 35 = 60
        assertEquals(65f, socialized.sanity, 0.01f) // 50 + 15 = 65
        assertEquals(55f, socialized.energy, 0.01f) // 60 - 5 = 55
        assertEquals(CharacterAnimState.SOCIALIZING, socialized.animState)

        // Test GeminiLifeEvent model creation
        val event = com.example.model.GeminiLifeEvent(
            title = "Midnight Call from Friend",
            description = "Talked about old memories until the tea went cold.",
            iconEmoji = "📱",
            category = "Social Connection",
            socialDelta = 20f,
            sanityDelta = 10f
        )
        assertEquals("Midnight Call from Friend", event.title)
        assertEquals(20f, event.socialDelta, 0.01f)
        assertTrue(event.isGeminiGenerated)
    }

    @Test
    fun testHumanEntityAndDao() = runBlocking {
        val humanDao = db.humanDao()

        // 1. Create a Human entity with name, age, hunger, energy, happiness, and unique vices
        val customVices = listOf(
            com.example.model.ViceAction(
                id = "vice_espresso",
                title = "Midnight Double Espresso",
                iconEmoji = "☕",
                description = "Late-night caffeine rush to finish architectural blueprints",
                satisfactionGain = 25f,
                healthImpact = -4f,
                sanityGain = 15f
            ),
            com.example.model.ViceAction(
                id = "vice_doomscroll",
                title = "3 AM Doomscroll",
                iconEmoji = "📱",
                description = "Reading weird architecture forums until dawn",
                satisfactionGain = 15f,
                healthImpact = -2f,
                sanityGain = 10f
            )
        )
        val human = Human(
            id = "human_001",
            name = "Elena Vance",
            age = 24,
            hunger = 68f,
            energy = 74f,
            happiness = 84f,
            vices = customVices,
            health = 92f,
            currentLifeStage = LifeStage.YOUNG_ADULT,
            occupation = "Junior Architect",
            isActive = false
        )

        humanDao.insertHuman(human)

        // 2. Verify retrieval by ID
        val loaded = humanDao.getHumanById("human_001")
        assertNotNull(loaded)
        assertEquals("Elena Vance", loaded!!.name)
        assertEquals(24, loaded.age)
        assertEquals(68f, loaded.hunger, 0.01f)
        assertEquals(74f, loaded.energy, 0.01f)
        assertEquals(92f, loaded.health, 0.01f)
        assertEquals(84f, loaded.happiness, 0.01f)
        assertEquals(LifeStage.YOUNG_ADULT, loaded.currentLifeStage)
        assertEquals(2, loaded.vices.size)
        assertEquals("Midnight Double Espresso", loaded.vices[0].title)

        // 3. Test active flag switching & Flow emission
        humanDao.setActiveHuman("human_001")
        val activeHuman = humanDao.getActiveHumanFlow().first()
        assertNotNull(activeHuman)
        assertEquals("human_001", activeHuman!!.id)
        assertTrue(activeHuman.isActive)

        // 4. Test status update query (health, happiness, lifeStage)
        humanDao.updateHumanStatus(
            id = "human_001",
            health = 78f,
            happiness = 65f,
            lifeStage = LifeStage.ADULT
        )
        val updated = repository.getHumanById("human_001")
        assertNotNull(updated)
        assertEquals(78f, updated!!.health, 0.01f)
        assertEquals(65f, updated.happiness, 0.01f)
        assertEquals(LifeStage.ADULT, updated.currentLifeStage)

        // 5. Verify HumanSoul.toHuman() sync via saveActiveSoul
        val teacher = SoulArchetypes.TEACHER
        repository.saveActiveSoul(teacher, 4000L)
        val syncedHuman = repository.getActiveHuman()
        assertNotNull(syncedHuman)
        assertEquals(teacher.name, syncedHuman!!.name)
        assertEquals(teacher.age, syncedHuman.age)
        assertEquals(teacher.physicalHealth, syncedHuman.health, 0.01f)
        assertEquals(teacher.happiness, syncedHuman.happiness, 0.01f)
        assertEquals(LifeStage.ADULT, syncedHuman.currentLifeStage)
        assertEquals(teacher.vices.size, syncedHuman.vices.size)

        // 6. Verify fetching & updating current human stats projection
        val currentStats = repository.getCurrentHumanStats()
        assertNotNull(currentStats)
        assertEquals(teacher.id, currentStats!!.id)
        assertEquals(teacher.physicalHealth, currentStats.health, 0.01f)
        assertEquals(teacher.vices.size, currentStats.vices.size)

        repository.updateHumanStats(
            id = teacher.id,
            health = 91f,
            happiness = 88f,
            hunger = 80f,
            energy = 85f,
            socialNeeds = 75f
        )
        val flowStats = repository.currentHumanStatsFlow.first()
        assertNotNull(flowStats)
        assertEquals(91f, flowStats!!.health, 0.01f)
        assertEquals(88f, flowStats.happiness, 0.01f)
        assertEquals(80f, flowStats.hunger, 0.01f)

        // 7. Verify full entity update & delete CRUD
        repository.updateHuman(updated.copy(name = "Elena Vance-Sterling"))
        assertEquals("Elena Vance-Sterling", repository.getHumanById("human_001")?.name)
        assertTrue(repository.getAllHumans().size >= 2)

        repository.deleteHumanById("human_001")
        assertNull(repository.getHumanById("human_001"))
    }

    @Test
    fun testAppModuleSingletonDatabaseAndViewModelInjection() {
        val app = ApplicationProvider.getApplicationContext<HumanagotchiApplication>()

        // 1. Verify AppModule provides the exact same singleton AppDatabase instance
        val db1 = com.example.di.AppModule.provideDatabase(app)
        val db2 = com.example.di.AppModule.provideDatabase(app)
        assertSame("AppDatabase must be a singleton instance", db1, db2)

        // 2. Verify AppContainer provides the same singleton AppDatabase
        val container1 = com.example.di.AppModule.provideContainer(app)
        val container2 = com.example.di.AppModule.provideContainer(app)
        assertSame("AppContainer must be a singleton", container1, container2)
        assertSame("Container AppDatabase must match AppModule singleton", db1, container1.appDatabase)

        // 3. Verify HumanViewModel can be instantiated via ViewModelProvider using HumanViewModel.Factory
        val extras = androidx.lifecycle.viewmodel.MutableCreationExtras().apply {
            set(androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY, app)
        }
        val store = androidx.lifecycle.ViewModelStore()
        val provider = androidx.lifecycle.ViewModelProvider(store, com.example.ui.HumanViewModel.Factory, extras)
        val viewModel = provider[com.example.ui.HumanViewModel::class.java]
        assertNotNull(viewModel)

        // 4. Verify test/manual factory injects our in-memory AppDatabase cleanly into HumanViewModel
        val inMemoryProvider = androidx.lifecycle.ViewModelProvider(
            androidx.lifecycle.ViewModelStore(),
            com.example.ui.HumanViewModel.provideFactory(db, repository)
        )
        val testVm = inMemoryProvider[com.example.ui.HumanViewModel::class.java]
        val sampleHuman = Human(
            id = "di_human_01",
            name = "Jordan Mercer",
            health = 95f,
            happiness = 90f,
            currentLifeStage = LifeStage.YOUNG_ADULT,
            isActive = true
        )
        runBlocking {
            repository.saveHuman(sampleHuman)
            assertEquals("Jordan Mercer", testVm.loadSavedHuman()?.name)
        }

        // Observe ViewModel StateFlow inside Compose while pumping the Robolectric Main Looper
        var observedName: String? = null
        composeTestRule.setContent {
            val activeHuman by testVm.activeHuman.collectAsStateWithLifecycle()
            observedName = activeHuman?.name
        }
        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline && observedName != "Jordan Mercer") {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            Thread.sleep(25)
        }
        assertEquals("Jordan Mercer", observedName)
    }

    @Test
    fun testGameEngineTimeProgressionRules() {
        val app = ApplicationProvider.getApplicationContext<HumanagotchiApplication>()
        val engine = com.example.di.AppModule.provideContainer(app).gameEngine

        // 1. Hunger steadily decays over time and clamps at 0..100
        val nextHunger = engine.calculateNextHunger(currentHunger = 50f, elapsedSeconds = 10f)
        assertEquals(50f - (engine.rules.hungerDecayPerSec * 10f), nextHunger, 0.01f)
        assertEquals(0f, engine.calculateNextHunger(1f, 100f), 0.01f)

        // 2. Energy drains while awake and recovers while sleeping
        val awakeEnergy = engine.calculateNextEnergy(currentEnergy = 50f, isSleeping = false, elapsedSeconds = 10f)
        assertTrue("Energy should decrease while awake", awakeEnergy < 50f)
        val sleepEnergy = engine.calculateNextEnergy(currentEnergy = 50f, isSleeping = true, elapsedSeconds = 10f)
        assertTrue("Energy should recover while sleeping", sleepEnergy > 50f)
        assertEquals(100f, engine.calculateNextEnergy(95f, isSleeping = true, elapsedSeconds = 20f), 0.01f)

        // 3. Happiness drops under critical hunger/energy and recovers when thriving (>= 70%)
        val distressedHappiness = engine.calculateNextHappiness(
            currentHappiness = 60f,
            hunger = 10f, // below lowHungerThreshold (20)
            energy = 10f, // below lowEnergyThreshold (15)
            socialNeeds = 10f, // below lowSocialThreshold (20)
            elapsedSeconds = 10f
        )
        assertTrue("Happiness must drop sharply when vitals are critical", distressedHappiness < 50f)

        val thrivingHappiness = engine.calculateNextHappiness(
            currentHappiness = 60f,
            hunger = 85f,
            energy = 85f,
            socialNeeds = 85f,
            criticalUniqueMetersCount = 0,
            elapsedSeconds = 10f
        )
        assertTrue("Happiness must recover when all needs are thriving", thrivingHappiness > 60f)

        // 4. advanceHuman updates hunger, energy, socialNeeds, happiness, and health consistently
        val baseHuman = Human(
            id = "sim_human_1",
            name = "Leo Carter",
            age = 29,
            hunger = 80f,
            energy = 80f,
            happiness = 75f,
            socialNeeds = 80f,
            health = 90f,
            currentLifeStage = LifeStage.ADULT
        )
        val advancedAwake = engine.advanceHuman(baseHuman, isSleeping = false, elapsedSeconds = 5f)
        assertTrue(advancedAwake.hunger < baseHuman.hunger)
        assertTrue(advancedAwake.energy < baseHuman.energy)
        assertTrue(advancedAwake.happiness > baseHuman.happiness) // still >= 70 threshold during short tick

        val starvingHuman = baseHuman.copy(hunger = 0f, energy = 0f, happiness = 0f)
        val degraded = engine.advanceHuman(starvingHuman, isSleeping = false, elapsedSeconds = 5f)
        assertTrue("Health must degrade when hunger, energy, or happiness hit 0", degraded.health < starvingHuman.health)

        // 5. applyVice boosts happiness while trading physical health/energy impacts
        val vice = com.example.model.ViceAction(
            id = "vice_espresso",
            title = "Double Shot Espresso",
            iconEmoji = "☕",
            description = "Quick caffeine surge",
            satisfactionGain = 20f,
            healthImpact = -5f,
            energyImpact = 10f
        )
        val postVice = engine.applyVice(baseHuman, vice)
        assertEquals(95f, postVice.happiness, 0.01f)
        assertEquals(85f, postVice.health, 0.01f)
        assertEquals(90f, postVice.energy, 0.01f)

        // 6. advanceSoulVitals updates HumanSoul core vitals and UniqueMeters
        val soul = SoulArchetypes.TEACHER.copy(
            hunger = 60f,
            energy = 60f,
            socialNeeds = 60f,
            sanity = 70f,
            animState = CharacterAnimState.IDLE
        )
        val tickResult = engine.advanceSoulVitals(soul, speedMultiplier = 2f)
        assertTrue(tickResult.hunger < soul.hunger)
        assertTrue(tickResult.energy < soul.energy)
        assertTrue(tickResult.socialNeeds < soul.socialNeeds)
        assertEquals(soul.uniqueMeters.size, tickResult.uniqueMeters.size)
    }

    @Test
    fun testGameRepositoryPersistsHumanAcrossRestarts() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("test_restart_humanagotchi.db")
        if (dbFile.exists()) dbFile.delete()

        val initialVices = listOf(
            com.example.model.ViceAction(
                id = "vice_late_tea",
                title = "3 AM Matcha",
                iconEmoji = "🍵",
                description = "Late-night quiet focus ritual",
                satisfactionGain = 18f,
                healthImpact = -1f,
                energyImpact = 8f
            )
        )
        val savedHuman = Human(
            id = "human_persist_01",
            name = "Mina Solis",
            age = 33,
            hunger = 61f,
            energy = 58f,
            happiness = 79f,
            vices = initialVices,
            health = 91f,
            currentLifeStage = LifeStage.ADULT,
            occupation = "Archivist",
            socialNeeds = 67f,
            isActive = true
        )

        // Session 1: Create AppDatabase and GameRepository, save Human, then close DB (simulate app shutdown)
        val session1Db = Room.databaseBuilder(
            context,
            HumanagotchiDatabase::class.java,
            "test_restart_humanagotchi.db"
        ).allowMainThreadQueries().build()
        val session1Repo: com.example.data.repository.GameRepository =
            com.example.data.repository.GameRepositoryImpl(session1Db)
        session1Repo.saveHuman(savedHuman)
        session1Db.close()

        // Session 2: Re-open AppDatabase from disk and create fresh GameRepository (simulate app restart)
        val session2Db = Room.databaseBuilder(
            context,
            HumanagotchiDatabase::class.java,
            "test_restart_humanagotchi.db"
        ).allowMainThreadQueries().build()
        val session2Repo: com.example.data.repository.GameRepository =
            com.example.data.repository.GameRepositoryImpl(session2Db)

        val reloadedHuman = session2Repo.loadActiveHuman()
        assertNotNull("Human must persist across database restarts", reloadedHuman)
        assertEquals("human_persist_01", reloadedHuman!!.id)
        assertEquals("Mina Solis", reloadedHuman.name)
        assertEquals(33, reloadedHuman.age)
        assertEquals(61f, reloadedHuman.hunger, 0.01f)
        assertEquals(58f, reloadedHuman.energy, 0.01f)
        assertEquals(79f, reloadedHuman.happiness, 0.01f)
        assertEquals(91f, reloadedHuman.health, 0.01f)
        assertEquals(LifeStage.ADULT, reloadedHuman.currentLifeStage)
        assertEquals(1, reloadedHuman.vices.size)
        assertEquals("3 AM Matcha", reloadedHuman.vices[0].title)
        assertTrue(reloadedHuman.isActive)

        // Verify AppModule also resolves GameRepository backed by singleton AppDatabase
        val container = com.example.di.AppModule.provideContainer(context)
        assertNotNull(container.gameRepository)

        session2Db.close()
        if (dbFile.exists()) dbFile.delete()
    }

    @Test
    fun testDynamicVitalIconCriticalVsOptimalRendering() {
        // 1. Verify status tier & animation cadence math (critical pulses much faster than optimal)
        val critical = resolveVitalStatus(value = 12f)
        val moderate = resolveVitalStatus(value = 50f)
        val optimal = resolveVitalStatus(value = 88f)
        assertEquals(VitalStatusLevel.CRITICAL, critical)
        assertEquals(VitalStatusLevel.MODERATE, moderate)
        assertEquals(VitalStatusLevel.OPTIMAL, optimal)
        assertTrue(
            "Critical pulse duration must be faster than optimal",
            critical.pulseDurationMillis < moderate.pulseDurationMillis &&
                moderate.pulseDurationMillis < optimal.pulseDurationMillis
        )

        // 2. Verify inverted scale for stress (high stress = critical, low stress = optimal)
        assertEquals(VitalStatusLevel.CRITICAL, resolveVitalStatus(value = 85f, invertScale = true))
        assertEquals(VitalStatusLevel.OPTIMAL, resolveVitalStatus(value = 15f, invertScale = true))

        // 3. Render DynamicVitalIcon in Compose for critical, optimal, and stress states
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            HumanagotchiTheme {
                androidx.compose.foundation.layout.Row {
                    DynamicVitalIcon(
                        vitalType = VitalType.HUNGER,
                        value = 10f,
                        testTag = "vital_icon_critical"
                    )
                    DynamicVitalIcon(
                        vitalType = VitalType.ENERGY,
                        value = 92f,
                        testTag = "vital_icon_optimal"
                    )
                    DynamicVitalIcon(
                        vitalType = VitalType.STRESS,
                        value = 88f,
                        testTag = "vital_icon_stress_critical"
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(160L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("vital_icon_critical")
            .assertExists()
            .assertContentDescriptionContains("Critical", substring = true)
        composeTestRule.onNodeWithTag("vital_icon_optimal")
            .assertExists()
            .assertContentDescriptionContains("Optimal", substring = true)
        composeTestRule.onNodeWithTag("vital_icon_stress_critical")
            .assertExists()
            .assertContentDescriptionContains("Critical", substring = true)
    }

    @Test
    fun testLifeDilemmaManagerScenariosAndStatChoices() {
        val manager = com.example.sim.LifeDilemmaManager()

        // 1. Default pool includes the mysterious job offer scenario with choices
        val jobOffer = manager.scenarios.firstOrNull { it.id == "mysterious_job_offer" }
        assertNotNull(jobOffer)
        assertTrue(jobOffer!!.scenarioText.contains("mysterious job offer", ignoreCase = true))
        assertTrue(jobOffer.choices.isNotEmpty())

        // 2. Triggering random scenario sets activeDilemma and avoids immediate repeat
        val firstTriggered = manager.triggerRandomScenario()
        assertEquals(firstTriggered, manager.activeDilemma.value)
        val secondTriggered = manager.triggerRandomScenario()
        assertNotEquals(firstTriggered.id, secondTriggered.id)

        // 3. Applying a choice updates hunger, energy, and happiness on Human and clears activeDilemma
        val baseHuman = Human(
            id = "dilemma_human_01",
            name = "Maya Lin",
            age = 26,
            hunger = 50f,
            energy = 50f,
            happiness = 50f,
            health = 85f
        )
        val customChoice = com.example.sim.DilemmaChoice(
            id = "test_choice",
            label = "Midnight Feast & Stargazing",
            outcomeDescription = "Ate warm noodles on the roof.",
            hungerDelta = 25f,
            energyDelta = -12f,
            happinessDelta = 18f
        )
        val updatedHuman = manager.applyChoice(baseHuman, customChoice)
        assertEquals(75f, updatedHuman.hunger, 0.01f)
        assertEquals(38f, updatedHuman.energy, 0.01f)
        assertEquals(68f, updatedHuman.happiness, 0.01f)
        assertNull("activeDilemma must clear after applying choice", manager.activeDilemma.value)
        assertEquals("Ate warm noodles on the roof.", manager.lastOutcomeMessage.value)

        // 4. Applying choice to HumanSoul updates hunger, energy, sanity
        val baseSoul = SoulArchetypes.TEACHER.copy(hunger = 40f, energy = 60f, sanity = 55f)
        val updatedSoul = manager.applyChoiceToSoul(baseSoul, customChoice)
        assertEquals(65f, updatedSoul.hunger, 0.01f)
        assertEquals(48f, updatedSoul.energy, 0.01f)
        assertEquals(73f, updatedSoul.sanity, 0.01f)

        // 5. Render LifeDilemmaDialog and verify clicking choice resolves the dilemma
        var selectedChoice: com.example.sim.DilemmaChoice? = null
        composeTestRule.setContent {
            HumanagotchiTheme {
                com.example.ui.components.LifeDilemmaDialog(
                    dilemma = jobOffer,
                    onChoiceSelected = { selectedChoice = it },
                    onDismiss = { manager.dismissDilemma() }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("life_dilemma_dialog").assertExists()
        composeTestRule.onNodeWithTag("dilemma_title").assertExists()
        composeTestRule.onNodeWithTag("dilemma_scenario_text").assertExists()
        composeTestRule.onNodeWithTag("dilemma_choice_0")
            .assertExists()
            .performClick()
        assertEquals(jobOffer.choices[0], selectedChoice)
    }

    @Test
    fun testVitalsTrendTrackerAndRealTimeDashboard() {
        val tracker = com.example.sim.VitalsTrendTracker()

        // 1. Seed 24h baseline ending at simulated second 100_000L
        tracker.resetAndSeed(
            currentSimSeconds = 100_000L,
            hunger = 72f,
            happiness = 80f,
            energy = 68f,
            seedKey = "test_soul"
        )
        val seeded = tracker.points.value
        assertEquals(25, seeded.size)
        assertEquals(100_000L - 86_400L, seeded.first().simulatedSeconds)
        assertEquals(100_000L, seeded.last().simulatedSeconds)
        assertEquals(72f, seeded.last().hunger, 0.01f)
        assertEquals(80f, seeded.last().happiness, 0.01f)
        assertEquals(68f, seeded.last().energy, 0.01f)

        // 2. Recording a new live point at +10,000s prunes points older than 24h window
        tracker.recordPoint(
            simulatedSeconds = 110_000L,
            hunger = 85f,
            happiness = 84f,
            energy = 55f
        )
        val updated = tracker.points.value
        assertTrue(updated.all { it.simulatedSeconds >= 110_000L - 86_400L })
        assertEquals(85f, updated.last().hunger, 0.01f)
        assertEquals(84f, updated.last().happiness, 0.01f)
        assertEquals(55f, updated.last().energy, 0.01f)

        // 3. Render RealTimeVitalsDashboard in Compose and verify chart, legends, and toggle interaction
        composeTestRule.setContent {
            HumanagotchiTheme {
                com.example.ui.components.RealTimeVitalsDashboard(
                    trendPoints = updated,
                    currentSimSeconds = 110_000L
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vitals_trend_dashboard").assertExists()
        composeTestRule.onNodeWithTag("vitals_trend_chart").assertExists()
        composeTestRule.onNodeWithTag("legend_hunger").assertExists().performClick()
        composeTestRule.onNodeWithTag("legend_happiness").assertExists()
        composeTestRule.onNodeWithTag("legend_energy").assertExists()
    }

    @Test
    fun testMilestoneTrackerAchievementsAndBadgesUI() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tracker = com.example.sim.MilestoneTracker(context)
        tracker.resetAll()

        // 1. High stability threshold unlocks Zen Equilibrium & Peak Vitality
        val thrivingSoul = SoulArchetypes.TEACHER.copy(
            hunger = 94f,
            energy = 95f,
            socialNeeds = 92f,
            sanity = 94f,
            physicalHealth = 96f,
            uniqueMeters = emptyList(),
            isAlive = true
        )
        val stabilityUnlocks = tracker.evaluateProgress(
            soul = thrivingSoul,
            elapsedSimulatedSeconds = 1200L,
            resolvedCrisisOrDilemma = false
        )
        assertTrue(stabilityUnlocks.any { it.id == com.example.sim.MilestoneTracker.ID_ZEN_STABILITY })
        assertTrue(stabilityUnlocks.any { it.id == com.example.sim.MilestoneTracker.ID_PEAK_VITALITY })

        // 2. Reaching 7 days of survival (7 * 86,400s) unlocks 7-Day Survivor & Master Caretaker
        val sevenDayUnlocks = tracker.evaluateProgress(
            soul = thrivingSoul,
            elapsedSimulatedSeconds = 7L * 86_400L,
            resolvedCrisisOrDilemma = true
        )
        assertTrue(sevenDayUnlocks.any { it.id == com.example.sim.MilestoneTracker.ID_FIRST_DAY_SURVIVOR })
        assertTrue(sevenDayUnlocks.any { it.id == com.example.sim.MilestoneTracker.ID_SEVEN_DAY_SURVIVOR })
        assertTrue(sevenDayUnlocks.any { it.id == com.example.sim.MilestoneTracker.ID_CRISIS_SURVIVOR })
        assertTrue(sevenDayUnlocks.any { it.id == com.example.sim.MilestoneTracker.ID_MASTER_CARETAKER })
        assertEquals(6, tracker.unlockedCount)

        // 3. Verify achievement unlocks persist across MilestoneTracker instances (app restart)
        val reloadedTracker = com.example.sim.MilestoneTracker(context)
        assertEquals(6, reloadedTracker.unlockedCount)
        assertTrue(reloadedTracker.milestones.value.all { it.isUnlocked })

        // 4. Render MilestoneBadgesCard & MilestoneUnlockBanner in Compose
        val recentBadge = tracker.recentlyUnlocked.value
        composeTestRule.setContent {
            HumanagotchiTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.MilestoneUnlockBanner(
                        milestone = recentBadge,
                        onDismiss = { tracker.clearRecentlyUnlocked() }
                    )
                    com.example.ui.components.MilestoneBadgesCard(
                        milestones = reloadedTracker.milestones.value
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("milestone_unlock_banner").assertExists()
        composeTestRule.onNodeWithTag("milestone_badges_card").assertExists()
        composeTestRule.onNodeWithTag("milestone_progress_count").assertExists()
        composeTestRule.onNodeWithTag("milestone_badge_${com.example.sim.MilestoneTracker.ID_SEVEN_DAY_SURVIVOR}")
            .assertExists()
            .performClick()
        composeTestRule.onNodeWithTag("milestone_detail_banner").assertExists()

        tracker.resetAll()
    }
}
