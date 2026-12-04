package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CharacterAnimState
import com.example.model.HumanSoul
import com.example.model.ViceAction
import com.example.sim.LifeSimulationEngine

enum class CareCategory {
    VICES,
    NOURISH,
    REST,
    DUTY,
    EMERGENCY
}

@Composable
fun CareControls(
    soul: HumanSoul,
    engine: LifeSimulationEngine,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(CareCategory.VICES) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("care_controls_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Category Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedCategory.ordinal,
                edgePadding = 0.dp,
                containerColor = Color.Transparent,
                divider = {},
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedCategory == CareCategory.VICES,
                    onClick = { selectedCategory = CareCategory.VICES },
                    text = { Text("⚡ Vices", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    modifier = Modifier.testTag("tab_vices")
                )
                Tab(
                    selected = selectedCategory == CareCategory.NOURISH,
                    onClick = { selectedCategory = CareCategory.NOURISH },
                    text = { Text("🍲 Eat", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    modifier = Modifier.testTag("tab_nourish")
                )
                Tab(
                    selected = selectedCategory == CareCategory.REST,
                    onClick = { selectedCategory = CareCategory.REST },
                    text = { Text("🛌 Rest", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    modifier = Modifier.testTag("tab_rest")
                )
                Tab(
                    selected = selectedCategory == CareCategory.DUTY,
                    onClick = { selectedCategory = CareCategory.DUTY },
                    text = { Text("💼 Duty", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    modifier = Modifier.testTag("tab_duty")
                )
                Tab(
                    selected = selectedCategory == CareCategory.EMERGENCY,
                    onClick = { selectedCategory = CareCategory.EMERGENCY },
                    text = { Text("🚨 Triage", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    modifier = Modifier.testTag("tab_emergency")
                )
            }

            // Action Buttons Sub-panel
            when (selectedCategory) {
                CareCategory.VICES -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PERSONAL VICES & COPING MECHANISMS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        soul.vices.forEach { vice ->
                            ViceActionButton(vice = vice, onIndulge = { engine.indulgeVice(vice) })
                        }
                    }
                }
                CareCategory.NOURISH -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionChoiceButton(
                            title = "Snack",
                            icon = "🍎",
                            subtitle = "+20 Hunger",
                            onClick = { engine.nourish("QUICK_SNACK") },
                            modifier = Modifier.weight(1f)
                        )
                        ActionChoiceButton(
                            title = "Warm Meal",
                            icon = "🍲",
                            subtitle = "+45 H, +15 S",
                            onClick = { engine.nourish("WARM_MEAL") },
                            modifier = Modifier.weight(1f)
                        )
                        ActionChoiceButton(
                            title = "Takeout",
                            icon = "🍱",
                            subtitle = "+65 H, +25 S",
                            onClick = { engine.nourish("GOURMET") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                CareCategory.REST -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isSleeping = soul.animState == CharacterAnimState.SLEEPING
                        Button(
                            onClick = { engine.rest("SLEEP") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSleeping) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (isSleeping) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("btn_sleep_toggle")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (isSleeping) "☀️ Wake Up" else "🌙 Sleep", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(if (isSleeping) "Restoring..." else "Fast Regen", fontSize = 10.sp)
                            }
                        }
                        ActionChoiceButton(
                            title = "Power Nap",
                            icon = "☕",
                            subtitle = "+25 Energy",
                            onClick = { engine.rest("POWER_NAP") },
                            modifier = Modifier.weight(1f)
                        )
                        ActionChoiceButton(
                            title = "Meditate",
                            icon = "🧘",
                            subtitle = "+20 Sanity",
                            onClick = { engine.rest("MEDITATE") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                CareCategory.DUTY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "FULFILL EXISTENTIAL OBLIGATIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = { engine.workDuty() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_work_duty")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("💼", fontSize = 16.sp)
                                Text("Work Shift & Reduce Life Backlog", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                CareCategory.EMERGENCY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "EMERGENCY HARM REDUCTION & FIRST AID",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFF1744),
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { engine.emergencyAid("NALOXONE") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("btn_aid_naloxone")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("💉 Harm Intervene", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("Toxicity Detox", fontSize = 9.sp)
                                }
                            }
                            Button(
                                onClick = { engine.emergencyAid("CALL_HELP") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2185B)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("btn_aid_call")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🚑 Call Medics", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("+40 Health", fontSize = 9.sp)
                                }
                            }
                            Button(
                                onClick = { engine.emergencyAid("PANIC_BREATH") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("btn_aid_panic")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🫁 Ground Breath", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("+35 Sanity", fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ViceActionButton(
    vice: ViceAction,
    onIndulge: () -> Unit
) {
    FilledTonalButton(
        onClick = onIndulge,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vice_${vice.id}")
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
                Text(text = vice.iconEmoji, fontSize = 18.sp)
                Column {
                    Text(
                        text = vice.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = vice.description,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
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

@Composable
fun ActionChoiceButton(
    title: String,
    icon: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(6.dp),
        modifier = modifier.height(56.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "$icon $title", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
