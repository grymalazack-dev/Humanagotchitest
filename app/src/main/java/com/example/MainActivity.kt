package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SoulArchetypes
import com.example.data.repository.SoulRepository
import com.example.di.AppModule
import com.example.firebase.configureAppCheck
import com.example.model.HumanSoul
import com.example.sim.LifeSimulationEngine
import com.example.ui.HumanViewModel
import com.example.ui.components.*
import com.example.ui.stage.LifeStageView
import com.example.ui.stats.CharacterStatsScreen
import com.example.ui.theme.HumanagotchiTheme

enum class AppScreen {
    STAGE,
    STATS
}

class MainActivity : ComponentActivity() {

    private lateinit var repository: SoulRepository
    private lateinit var simulationEngine: LifeSimulationEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val container = AppModule.provideContainer(applicationContext)
        repository = container.soulRepository
        simulationEngine = container.simulationEngine

        setContent {
            HumanagotchiTheme {
                val humanViewModel: HumanViewModel = viewModel(factory = HumanViewModel.Factory)
                HumanagotchiApp(
                    engine = simulationEngine,
                    repository = repository,
                    humanViewModel = humanViewModel
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (::simulationEngine.isInitialized) {
            simulationEngine.persistCurrentState()
        }
    }
}

@Composable
fun HumanagotchiApp(
    engine: LifeSimulationEngine,
    repository: SoulRepository,
    humanViewModel: HumanViewModel? = null
) {
    val soul by engine.activeSoul.collectAsStateWithLifecycle()
    val speed by engine.timeSpeed.collectAsStateWithLifecycle()
    val gameClockSecs by engine.inGameSeconds.collectAsStateWithLifecycle()
    val isGeneratingAi by engine.isGeneratingAiSoul.collectAsStateWithLifecycle()
    val feedbackMessage by engine.actionFeedback.collectAsStateWithLifecycle()
    val lifeEvents by engine.lifeEvents.collectAsStateWithLifecycle()
    val isGeneratingEvent by engine.isGeneratingEvent.collectAsStateWithLifecycle()
    val activeDilemma by engine.activeDilemma.collectAsStateWithLifecycle()
    val vitalTrends by engine.vitalTrends.collectAsStateWithLifecycle()
    val milestones by engine.milestones.collectAsStateWithLifecycle()
    val recentMilestone by engine.recentlyUnlockedMilestone.collectAsStateWithLifecycle()
    val memorialRecords by repository.historyFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var currentScreen by remember { mutableStateOf(AppScreen.STAGE) }
    var showAdoptDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }

    // Clear feedback message automatically
    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            kotlinx.coroutines.delay(3000L)
            engine.clearFeedback()
        }
    }

    if (currentScreen == AppScreen.STATS) {
        // Dedicated Character Stats Screen observed directly from Room database
        CharacterStatsScreen(
            repository = repository,
            onBackClick = { currentScreen = AppScreen.STAGE },
            onFeed = { engine.feed() },
            onSleep = { engine.sleep() },
            onRelax = { engine.relax() },
            trendPoints = vitalTrends,
            currentSimSeconds = gameClockSecs,
            milestones = milestones
        )
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopSimulationBar(
                    speed = speed,
                    gameClockSecs = gameClockSecs,
                    onSetSpeed = { engine.setTimeSpeed(it) },
                    onOpenStats = { currentScreen = AppScreen.STATS },
                    onOpenAdopt = { showAdoptDialog = true },
                    onOpenArchive = { showArchiveDialog = true }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Central Humanagotchi Character (2.5D Room, Plumbob, Animated State, Thoughts)
                    LifeStageView(soul = soul)

                    // Achievement Unlock Banner
                    MilestoneUnlockBanner(
                        milestone = recentMilestone,
                        onDismiss = { engine.clearMilestoneBanner() }
                    )

                    // 2. Action feedback indicator (floating toast pill)
                    AnimatedVisibility(
                        visible = feedbackMessage != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        feedbackMessage?.let { msg ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = "✨", fontSize = 16.sp)
                                    Text(
                                        text = msg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // 3. Progress bars for hunger, energy, and social needs with quick fulfillment buttons
                    NeedsProgressBars(
                        soul = soul,
                        onFeed = { engine.feed() },
                        onSleep = { engine.sleep() },
                        onSocialize = { engine.socialize() },
                        onRelax = { engine.relax() }
                    )

                    // Trigger random Life Dilemma scenario on demand
                    OutlinedButton(
                        onClick = { engine.triggerLifeDilemma() },
                        enabled = soul.isAlive,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_trigger_dilemma")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Casino,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Trigger Random Life Dilemma",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 4. Container for text-based life events generated by Gemini
                    GeminiEventsContainer(
                        events = lifeEvents,
                        isGenerating = isGeneratingEvent,
                        onGenerateEvent = { prompt -> engine.generateGeminiLifeEvent(prompt) }
                    )

                    // 5. Extended Care & Vices Dock
                    if (soul.isAlive) {
                        CareControls(soul = soul, engine = engine)
                    } else {
                        // Dead character adoption banner
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "This existence has reached its end.",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Button(
                                    onClick = { showAdoptDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_adopt_after_death")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Adopt Next Human Soul", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 6. Real-Time 24h Simulated Vitals Dashboard (Hunger, Happiness, Energy)
                    RealTimeVitalsDashboard(
                        trendPoints = vitalTrends,
                        currentSimSeconds = gameClockSecs
                    )

                    // 7. Bespoke Life Conditions & Vitals Dock (Tap for full Room DB diagnostics)
                    VitalsDock(
                        soul = soul,
                        onOpenStats = { currentScreen = AppScreen.STATS }
                    )

                    // 8. Humanagotchi Survival & Stability Achievements Showcase
                    MilestoneBadgesCard(milestones = milestones)

                    // 9. Backstory & Traits Info Card
                    BackstoryCard(soul = soul)

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Emergency Crisis Alert Dialog
                soul.activeCrisis?.let { crisis ->
                    CrisisDialog(
                        crisis = crisis,
                        onChoiceSelected = { choice -> engine.resolveCrisis(choice) }
                    )
                }

                // Random Textual Life Dilemma Dialog (when no emergency crisis is blocking)
                if (soul.activeCrisis == null) {
                    activeDilemma?.let { dilemma ->
                        LifeDilemmaDialog(
                            dilemma = dilemma,
                            onChoiceSelected = { choice -> engine.resolveLifeDilemma(choice) },
                            onDismiss = { engine.dismissLifeDilemma() }
                        )
                    }
                }

                // Soul Adoption / New Soul Dialog
                if (showAdoptDialog) {
                    SoulCreationDialog(
                        isGeneratingAi = isGeneratingAi,
                        onSelectArchetype = { archetype ->
                            engine.adoptPresetSoul(archetype)
                            showAdoptDialog = false
                        },
                        onRandomSoul = {
                            engine.adoptPresetSoul(SoulArchetypes.getRandomArchetype())
                            showAdoptDialog = false
                        },
                        onGenerateAiSoul = { prompt ->
                            engine.generateAiSoul(prompt)
                            showAdoptDialog = false
                        },
                        onDismiss = { showAdoptDialog = false }
                    )
                }

                // Soul Memorial / Graveyard Dialog (backed by Room Flow)
                if (showArchiveDialog) {
                    SoulArchiveDialog(
                        records = memorialRecords,
                        onDismiss = { showArchiveDialog = false }
                    )
                }
            }
        }
    }
}

@Composable
fun TopSimulationBar(
    speed: Float,
    gameClockSecs: Long,
    onSetSpeed: (Float) -> Unit,
    onOpenStats: () -> Unit,
    onOpenAdopt: () -> Unit,
    onOpenArchive: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // App Branding & In-Game Clock
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("🥚", fontSize = 16.sp)
                    Text(
                        text = "HUMANAGOTCHI",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = formatGameClock(gameClockSecs),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Speed & Action Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Time speed buttons
                SpeedButton(label = "⏸", isSelected = speed == 0f, onClick = { onSetSpeed(0f) }, testTag = "speed_0")
                SpeedButton(label = "1x", isSelected = speed == 1f, onClick = { onSetSpeed(1f) }, testTag = "speed_1")
                SpeedButton(label = "2x", isSelected = speed == 2f, onClick = { onSetSpeed(2f) }, testTag = "speed_2")
                SpeedButton(label = "5x", isSelected = speed == 5f, onClick = { onSetSpeed(5f) }, testTag = "speed_5")

                Spacer(modifier = Modifier.width(3.dp))

                // Stats Dashboard Button (Direct Room DB observation)
                IconButton(
                    onClick = onOpenStats,
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                        .testTag("btn_top_stats")
                ) {
                    Icon(
                        Icons.Default.BarChart,
                        contentDescription = "View Room DB Stats",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Adopt New Soul Button
                IconButton(
                    onClick = onOpenAdopt,
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        .testTag("btn_top_adopt")
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Adopt Soul",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Memorial Hall Button
                IconButton(
                    onClick = onOpenArchive,
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        .testTag("btn_top_graveyard")
                ) {
                    Text("🪦", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun SpeedButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun BackstoryCard(soul: HumanSoul) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("backstory_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIFESTYLE & TRAITS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = if (expanded) "Hide details ▲" else "Read backstory ▼",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Distinct Personality & Primary Vice from Character entity
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "🧠", fontSize = 11.sp)
                            Text(
                                text = "PERSONALITY",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Text(
                            text = soul.traits.joinToString(" • ").ifEmpty { soul.occupation },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "⚡", fontSize = 11.sp)
                            Text(
                                text = "PRIMARY VICE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                letterSpacing = 0.5.sp
                            )
                        }
                        val primaryVice = soul.vices.firstOrNull()?.let { "${it.iconEmoji} ${it.title}" } ?: "None"
                        Text(
                            text = primaryVice,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Traits badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                soul.traits.forEach { trait ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = trait,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = soul.backstory,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Philosophy: \"${soul.personalityQuote}\"",
                        fontSize = 12.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Vibe: ${soul.theme.vibeDescription}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

private fun formatGameClock(seconds: Long): String {
    val day = (seconds / 86400L) + 1
    val daySecs = seconds % 86400L
    val hour = daySecs / 3600
    val minute = (daySecs % 3600) / 60
    val amPm = if (hour < 12) "AM" else "PM"
    val displayHour = when {
        hour == 0L -> 12
        hour > 12L -> hour - 12
        else -> hour
    }
    return "Day $day, %02d:%02d %s".format(displayHour, minute, amPm)
}
