package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HumanSoul

/**
 * Clean, prominent progress bars for Hunger, Energy, and Social Needs
 * with quick-action fulfillment buttons.
 */
@Composable
fun NeedsProgressBars(
    soul: HumanSoul,
    onFeed: () -> Unit,
    onSleep: () -> Unit,
    onSocialize: () -> Unit,
    onRelax: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("needs_progress_bars_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(soul.plumbobColor)
                    )
                    Text(
                        text = "VITAL LIFE NEEDS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Equilibrium: ${soul.overallWellbeing.toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = soul.plumbobColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // 1. Hunger Need Progress Bar
            NeedProgressBarItem(
                label = "Hunger",
                value = soul.hunger,
                icon = Icons.Default.Restaurant,
                healthyColor = Color(0xFFFF9800),
                warningColor = Color(0xFFFFB74D),
                criticalColor = Color(0xFFFF5252),
                statusText = when {
                    soul.hunger > 75f -> "Satiated & Full"
                    soul.hunger > 40f -> "Mild Appetite"
                    soul.hunger > 20f -> "Stomach Grumbling"
                    else -> "Acute Starvation"
                },
                testTag = "progress_bar_hunger"
            )

            // 2. Energy Need Progress Bar
            NeedProgressBarItem(
                label = "Energy",
                value = soul.energy,
                icon = Icons.Default.Bolt,
                healthyColor = Color(0xFFFFD600),
                warningColor = Color(0xFFFFEE58),
                criticalColor = Color(0xFFFF5252),
                statusText = when {
                    soul.energy > 75f -> "Alert & Energized"
                    soul.energy > 40f -> "Functional"
                    soul.energy > 20f -> "Drowsy & Sluggish"
                    else -> "Severe Sleep Deprivation"
                },
                testTag = "progress_bar_energy"
            )

            // 3. Social Needs Progress Bar
            NeedProgressBarItem(
                label = "Social Needs",
                value = soul.socialNeeds,
                icon = Icons.Default.Forum,
                healthyColor = Color(0xFF00B0FF),
                warningColor = Color(0xFF40C4FF),
                criticalColor = Color(0xFFFF5252),
                statusText = when {
                    soul.socialNeeds > 75f -> "Connected & Loved"
                    soul.socialNeeds > 40f -> "Socially Content"
                    soul.socialNeeds > 20f -> "Feeling Lonely"
                    else -> "Isolated & Despairing"
                },
                testTag = "progress_bar_social"
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp
            )

            // Quick fulfillment action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Feed
                FilledTonalButton(
                    onClick = onFeed,
                    enabled = soul.isAlive,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFFFF9800).copy(alpha = 0.18f),
                        contentColor = Color(0xFFFF9800)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_quick_feed"),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Feed", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Sleep
                FilledTonalButton(
                    onClick = onSleep,
                    enabled = soul.isAlive,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFFFFD600).copy(alpha = 0.18f),
                        contentColor = Color(0xFFFFC107)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_quick_sleep"),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Bed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Sleep", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Socialize
                FilledTonalButton(
                    onClick = onSocialize,
                    enabled = soul.isAlive,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFF00B0FF).copy(alpha = 0.18f),
                        contentColor = Color(0xFF0091EA)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_quick_socialize"),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Socialize", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Relax
                FilledTonalButton(
                    onClick = onRelax,
                    enabled = soul.isAlive,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFF4CAF50).copy(alpha = 0.18f),
                        contentColor = Color(0xFF388E3C)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_quick_relax"),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Relax", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NeedProgressBarItem(
    label: String,
    value: Float,
    icon: ImageVector,
    healthyColor: Color,
    warningColor: Color,
    criticalColor: Color,
    statusText: String,
    testTag: String
) {
    val targetProgress = (value / 100f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        label = "${label}_progress"
    )

    val activeColor by animateColorAsState(
        targetValue = when {
            value <= 20f -> criticalColor
            value <= 50f -> warningColor
            else -> healthyColor
        },
        label = "${label}_color"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                    contentDescription = "$label vital",
                    size = 16.dp,
                    optimalColor = healthyColor,
                    moderateColor = warningColor,
                    criticalColor = criticalColor,
                    testTag = "${testTag}_icon"
                )
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• $statusText",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${value.toInt()}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = activeColor
            )
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = activeColor,
            trackColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
        )
    }
}
