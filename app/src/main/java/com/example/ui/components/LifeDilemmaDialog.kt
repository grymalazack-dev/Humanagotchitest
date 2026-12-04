package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.sim.DilemmaChoice
import com.example.sim.LifeDilemma
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.PlumbobGreen
import com.example.ui.theme.PlumbobRed
import com.example.ui.theme.PrimaryCyan

/**
 * Interactive prompt dialog rendering a random scenario from [LifeDilemmaManager]
 * and letting the user pick an action that modifies hunger, energy, or happiness.
 */
@Composable
fun LifeDilemmaDialog(
    dilemma: LifeDilemma,
    onChoiceSelected: (DilemmaChoice) -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = onDismiss != null,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, PrimaryCyan.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .testTag("life_dilemma_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = dilemma.iconEmoji, fontSize = 30.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LIFE DILEMMA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            color = PrimaryCyan
                        )
                        Text(
                            text = dilemma.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("dilemma_title")
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = dilemma.scenarioText,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(12.dp)
                            .testTag("dilemma_scenario_text")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Text(
                    text = "CHOOSE AN ACTION",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    dilemma.choices.forEachIndexed { index, choice ->
                        ElevatedButton(
                            onClick = { onChoiceSelected(choice) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("dilemma_choice_$index")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = choice.label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (choice.hungerDelta != 0f) {
                                        StatDeltaBadge("Hunger", choice.hungerDelta)
                                    }
                                    if (choice.energyDelta != 0f) {
                                        StatDeltaBadge("Energy", choice.energyDelta)
                                    }
                                    if (choice.happinessDelta != 0f) {
                                        StatDeltaBadge("Happiness", choice.happinessDelta)
                                    }
                                }
                            }
                        }
                    }
                }

                if (onDismiss != null) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.End)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_dismiss_dilemma")
                    ) {
                        Text("Ignore for Now", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatDeltaBadge(label: String, delta: Float) {
    val isPositive = delta > 0f
    val badgeColor = when {
        isPositive -> PlumbobGreen
        delta <= -15f -> PlumbobRed
        else -> AccentAmber
    }
    val prefix = if (isPositive) "+" else ""
    Surface(
        color = badgeColor.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = "$prefix${delta.toInt()} $label",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
