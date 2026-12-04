package com.example.ui.stats

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ActiveSoulEntity
import com.example.data.repository.SoulRepository
import com.example.model.CharacterAnimState
import com.example.model.LifeStage
import com.example.model.MeterDirection
import com.example.model.UniqueMeter
import com.example.sim.HumanagotchiMilestone
import com.example.sim.MilestoneTracker
import com.example.sim.VitalTrendPoint
import com.example.ui.components.DynamicVitalIcon
import com.example.ui.components.MilestoneBadgesCard
import com.example.ui.components.RealTimeVitalsDashboard
import com.example.ui.components.VitalType
import com.example.ui.components.VitalsActionButtons
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Screen layout displaying the active character's biometric stats (Energy, Hunger, Stress, Health,
 * and Unique Meters) directly observed from the local Room database state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterStatsScreen(
    repository: SoulRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFeed: (() -> Unit)? = null,
    onSleep: (() -> Unit)? = null,
    onRelax: (() -> Unit)? = null,
    trendPoints: List<VitalTrendPoint> = emptyList(),
    currentSimSeconds: Long = 0L,
    milestones: List<HumanagotchiMilestone> = MilestoneTracker.defaultMilestones
) {
    // Intercept back button to return to stage
    BackHandler(onBack = onBackClick)

    val coroutineScope = rememberCoroutineScope()

    // Observe active soul entity directly from Room database
    val activeEntity by repository.activeSoulEntityFlow.collectAsStateWithLifecycle(initialValue = null)

    // Handlers that update Room database directly (or delegate to provided handlers)
    val handleFeed: () -> Unit = onFeed ?: {
        coroutineScope.launch {
            repository.feedCharacter(hungerGain = 35f, stressReduction = 10f)
        }
    }

    val handleSleep: () -> Unit = onSleep ?: {
        coroutineScope.launch {
            repository.sleepCharacter(energyGain = 40f, stressReduction = 15f)
        }
    }

    val handleRelax: () -> Unit = onRelax ?: {
        coroutineScope.launch {
            repository.relaxCharacter(stressReduction = 30f, energyGain = 5f)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("stats_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "BIOMETRIC VITALS & STATS",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF00E676))
                            )
                            Text(
                                text = "Room DB: active_soul",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("btn_back_from_stats")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Return to Stage"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        if (activeEntity == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Loading vitals from Room database...",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val entity = activeEntity!!
            CharacterStatsContent(
                entity = entity,
                onFeed = handleFeed,
                onSleep = handleSleep,
                onRelax = handleRelax,
                trendPoints = trendPoints,
                currentSimSeconds = if (currentSimSeconds > 0L) currentSimSeconds else entity.inGameSeconds,
                milestones = milestones,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
fun CharacterStatsContent(
    entity: ActiveSoulEntity,
    onFeed: () -> Unit,
    onSleep: () -> Unit,
    onRelax: () -> Unit,
    modifier: Modifier = Modifier,
    trendPoints: List<VitalTrendPoint> = emptyList(),
    currentSimSeconds: Long = entity.inGameSeconds,
    milestones: List<HumanagotchiMilestone> = MilestoneTracker.defaultMilestones
) {
    // Stress is calculated as inverse of sanity (100 - Sanity)
    val stressLevel = (100f - entity.sanity).coerceIn(0f, 100f)

    // Calculate overall equilibrium
    val coreAverage = (entity.hunger + entity.energy + entity.sanity + entity.physicalHealth) / 4f
    val uniqueCriticalPenalty = entity.uniqueMeters.count { it.isCritical } * 12f
    val equilibriumScore = (coreAverage - uniqueCriticalPenalty).coerceIn(0f, 100f)

    val effectiveTrends = remember(trendPoints, entity) {
        if (trendPoints.isNotEmpty()) {
            trendPoints
        } else {
            listOf(
                VitalTrendPoint(
                    simulatedSeconds = currentSimSeconds,
                    hunger = entity.hunger,
                    happiness = equilibriumScore,
                    energy = entity.energy
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Identity & Mood Hero Card
        IdentityHeroCard(
            entity = entity,
            equilibriumScore = equilibriumScore,
            stressLevel = stressLevel
        )

        // 2. Action Buttons (Feed, Sleep, Relax) that update Room database
        VitalsActionButtons(
            onFeed = onFeed,
            onSleep = onSleep,
            onRelax = onRelax,
            enabled = entity.isAlive
        )

        // 3. Real-Time 24h Simulated Vitals Dashboard
        RealTimeVitalsDashboard(
            trendPoints = effectiveTrends,
            currentSimSeconds = currentSimSeconds
        )

        // 4. Achievement Badges & Milestones
        MilestoneBadgesCard(milestones = milestones)

        // 3. The Big Three Primary Stat Gauges + Health
        Text(
            text = "CORE EXISTENCE VITALS",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.2.sp
        )

        // Energy Gauge
        DetailedStatCard(
            title = "Energy & Stamina",
            value = entity.energy,
            icon = Icons.Default.Bolt,
            barColor = Color(0xFFFFD600),
            statusLabel = when {
                entity.energy > 80f -> "Energized & Alert"
                entity.energy > 45f -> "Functional"
                entity.energy > 20f -> "Lethargic & Sluggish"
                else -> "Extreme Sleep Deprivation"
            },
            detailNote = if (entity.animState == CharacterAnimState.SLEEPING) "Currently resting in bed (+2.5%/sec)" else "Depleting at ~0.28%/sec during wakefulness",
            testTag = "stat_energy_card"
        )

        // Hunger Gauge
        DetailedStatCard(
            title = "Nutritional Reserves (Hunger)",
            value = entity.hunger,
            icon = Icons.Default.Restaurant,
            barColor = Color(0xFFFF9800),
            statusLabel = when {
                entity.hunger > 75f -> "Satiated & Nourished"
                entity.hunger > 40f -> "Mild Appetite"
                entity.hunger > 18f -> "Stomach Aching"
                else -> "Severe Acute Starvation"
            },
            detailNote = "Metabolism burns ~0.35%/sec. Starvation drains physical health directly.",
            testTag = "stat_hunger_card"
        )

        // Social Needs Gauge
        DetailedStatCard(
            title = "Social Connection & Belonging",
            value = entity.socialNeeds,
            icon = Icons.Default.Forum,
            barColor = Color(0xFF00B0FF),
            statusLabel = when {
                entity.socialNeeds > 75f -> "Deeply Connected & Affirmed"
                entity.socialNeeds > 40f -> "Adequately Socialized"
                entity.socialNeeds > 18f -> "Experiencing Loneliness"
                else -> "Severe Social Isolation"
            },
            detailNote = "Isolation drains sanity. Meaningful social connection stabilizes mental equilibrium.",
            testTag = "stat_social_card"
        )

        // Stress Level Gauge (100 - Sanity)
        StressStatCard(
            stressLevel = stressLevel,
            sanityValue = entity.sanity,
            testTag = "stat_stress_card"
        )

        // Physical Health Durability Gauge
        DetailedStatCard(
            title = "Physical Health & Immunity",
            value = entity.physicalHealth,
            icon = Icons.Default.Favorite,
            barColor = Color(0xFFFF1744),
            statusLabel = when {
                entity.physicalHealth > 75f -> "Robust Constitution"
                entity.physicalHealth > 45f -> "Compromised / Under Strain"
                entity.physicalHealth > 20f -> "Failing / Medical Emergency"
                else -> "Near Total Organ Exhaustion"
            },
            detailNote = "Hit 0% triggers terminal biological collapse.",
            testTag = "stat_health_card"
        )

        // 3. Unique Archetype Conditions (Persisted in Room)
        if (entity.uniqueMeters.isNotEmpty()) {
            Text(
                text = "ARCHETYPE CONDITIONS & VICES",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.2.sp
            )

            entity.uniqueMeters.forEach { meter ->
                UniqueConditionCard(meter = meter)
            }
        }

        // 4. Coping Mechanisms & Vices Roster
        if (entity.vices.isNotEmpty()) {
            Text(
                text = "ACTIVE COPING MECHANISMS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    entity.vices.forEach { vice ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = vice.iconEmoji, fontSize = 18.sp)
                                Column {
                                    Text(
                                        text = vice.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = vice.description,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                color = if (vice.healthImpact < 0) Color(0x33FF1744) else Color(0x334CAF50),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${if (vice.healthImpact >= 0) "+" else ""}${vice.healthImpact.toInt()} HP | +${vice.sanityGain.toInt()} S",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (vice.healthImpact < 0) Color(0xFFFF5252) else Color(0xFF4CAF50),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Room Database Persistence Diagnostics Card
        RoomDatabaseAuditCard(entity = entity)

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun IdentityHeroCard(
    entity: ActiveSoulEntity,
    equilibriumScore: Float,
    stressLevel: Float
) {
    val plumbobColor = when {
        !entity.isAlive -> Color(0xFF212121)
        equilibriumScore > 70f -> Color(0xFF00E676)
        equilibriumScore > 45f -> Color(0xFFFFD600)
        equilibriumScore > 25f -> Color(0xFFFF9100)
        else -> Color(0xFFFF1744)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, plumbobColor.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .testTag("stats_identity_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(plumbobColor)
                        )
                        Text(
                            text = entity.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = "${entity.occupation} • Age ${entity.age} • ${LifeStage.fromAge(entity.age).displayName}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Surface(
                    color = plumbobColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${equilibriumScore.toInt()}%",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = plumbobColor
                        )
                        Text(
                            text = "Equilibrium",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = plumbobColor
                        )
                    }
                }
            }

            // Thought pill
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "💬", fontSize = 14.sp)
                    Text(
                        text = "\"${entity.currentThought}\"",
                        fontSize = 12.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Distinct Character Personality & Vice Badges from Room Character entity
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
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
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                letterSpacing = 0.5.sp
                            )
                        }
                        val personalityLabel = if (entity.traits.isNotEmpty()) {
                            entity.traits.joinToString(" • ")
                        } else {
                            entity.occupation
                        }
                        Text(
                            text = personalityLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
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
                        val primaryVice = entity.vices.firstOrNull()?.let { "${it.iconEmoji} ${it.title}" } ?: "None"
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
                entity.traits.forEach { trait ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = trait,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailedStatCard(
    title: String,
    value: Float,
    icon: ImageVector,
    barColor: Color,
    statusLabel: String,
    detailNote: String,
    testTag: String
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (value / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "stat_anim"
    )

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DynamicVitalIcon(
                        icon = icon,
                        value = value,
                        contentDescription = "$title vital",
                        size = 20.dp,
                        optimalColor = barColor,
                        moderateColor = barColor,
                        testTag = "${testTag}_icon"
                    )
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Text(
                    text = "${value.toInt()}%",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = if (value < 20f) Color(0xFFFF1744) else barColor
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = if (value < 20f) Color(0xFFFF1744) else barColor,
                trackColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (value < 20f) Color(0xFFFF5252) else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = detailNote,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
fun StressStatCard(
    stressLevel: Float,
    sanityValue: Float,
    testTag: String
) {
    val stressColor = when {
        stressLevel < 35f -> Color(0xFF00E676) // Low stress (green)
        stressLevel < 65f -> Color(0xFFFFD600) // Moderate stress (yellow)
        stressLevel < 85f -> Color(0xFFFF9100) // High strain (orange)
        else -> Color(0xFFFF1744) // Severe crisis (red)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (stressLevel / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "stress_anim"
    )

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DynamicVitalIcon(
                        vitalType = VitalType.STRESS,
                        value = stressLevel,
                        size = 20.dp,
                        testTag = "${testTag}_icon"
                    )
                    Text(
                        text = "Psychological Stress Index",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Text(
                    text = "${stressLevel.toInt()}%",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = stressColor
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = stressColor,
                trackColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        stressLevel < 35f -> "Zen & Grounded (Sanity: ${sanityValue.toInt()}%)"
                        stressLevel < 65f -> "Elevated Anxiety (Sanity: ${sanityValue.toInt()}%)"
                        stressLevel < 85f -> "Severe Acute Distress (Sanity: ${sanityValue.toInt()}%)"
                        else -> "PSYCHOSOMATIC COLLAPSE RISK"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = stressColor
                )
                Text(
                    text = if (stressLevel > 80f) "Vent or meditate now!" else "Under control",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun UniqueConditionCard(meter: UniqueMeter) {
    val meterColor = Color(meter.accentColorHex)
    val isCritical = meter.isCritical

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCritical) Color(0x33FF1744) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = meter.iconEmoji, fontSize = 16.sp)
                    Text(
                        text = meter.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (isCritical) Color(0xFFFF5252) else MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${meter.value.toInt()}%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isCritical) Color(0xFFFF1744) else meterColor
                )
            }

            LinearProgressIndicator(
                progress = { (meter.value / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(3.5.dp)),
                color = if (isCritical) Color(0xFFFF1744) else meterColor,
                trackColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (meter.direction == MeterDirection.DECAYS_DOWN) "Replenishment required" else "Accumulation hazard",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Critical if: ${meter.criticalConsequence}",
                    fontSize = 11.sp,
                    color = if (isCritical) Color(0xFFFF5252) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun RoomDatabaseAuditCard(entity: ActiveSoulEntity) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    val formattedTimestamp = remember(entity.lastSavedTimestamp) {
        dateFormat.format(Date(entity.lastSavedTimestamp))
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ROOM DATABASE TELEMETRY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Slot: ${entity.slotId}",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Last Persisted: $formattedTimestamp",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "In-Game Seconds: ${entity.inGameSeconds}s | Survived: ${entity.survivalSeconds}s",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Database State: Live SQLite Table 'active_soul' with reactive DAO Flow",
                fontSize = 10.sp,
                color = Color(0xFF00E676),
                fontWeight = FontWeight.Medium
            )
        }
    }
}
