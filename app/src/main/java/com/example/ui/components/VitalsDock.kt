package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HumanSoul
import com.example.model.MeterDirection
import com.example.model.UniqueMeter

@Composable
fun VitalsDock(
    soul: HumanSoul,
    onOpenStats: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onOpenStats != null) {
                    Modifier.clickable(onClick = onOpenStats)
                } else Modifier
            )
            .testTag("vitals_dock_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Wellbeing & Name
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
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(soul.plumbobColor)
                    )
                    Text(
                        text = soul.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "(${soul.age})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = soul.plumbobColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${soul.overallWellbeing.toInt()}%",
                            color = soul.plumbobColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (onOpenStats != null) {
                            Text(
                                text = "• Stats ↗",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = "Equilibrium",
                                color = soul.plumbobColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Universal 4 Baseline Vitals (2x2 Grid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VitalBar(
                    label = "Hunger",
                    icon = "🍲",
                    value = soul.hunger,
                    barColor = Color(0xFFFF9800),
                    vitalType = VitalType.HUNGER,
                    modifier = Modifier.weight(1f)
                )
                VitalBar(
                    label = "Energy",
                    icon = "⚡",
                    value = soul.energy,
                    barColor = Color(0xFFFFEB3B),
                    vitalType = VitalType.ENERGY,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VitalBar(
                    label = "Sanity",
                    icon = "🧠",
                    value = soul.sanity,
                    barColor = Color(0xFF00E5FF),
                    vitalType = VitalType.HAPPINESS,
                    modifier = Modifier.weight(1f)
                )
                VitalBar(
                    label = "Health",
                    icon = "❤️",
                    value = soul.physicalHealth,
                    barColor = Color(0xFFFF1744),
                    vitalType = VitalType.HEALTH,
                    modifier = Modifier.weight(1f)
                )
            }

            // Bespoke Unique Archetype Meters
            if (soul.uniqueMeters.isNotEmpty()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(vertical = 2.dp)
                )

                Text(
                    text = "EXISTENCE QUIRKS & CONDITIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                soul.uniqueMeters.forEach { meter ->
                    UniqueMeterRow(meter = meter)
                }
            }
        }
    }
}

@Composable
fun VitalBar(
    label: String,
    icon: String,
    value: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
    vitalType: VitalType? = null
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (value / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "vital_progress"
    )

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (vitalType != null) {
                    DynamicVitalIcon(
                        vitalType = vitalType,
                        value = value,
                        size = 14.dp,
                        showStatusAura = true
                    )
                } else {
                    Text(text = icon, fontSize = 12.sp)
                }
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${value.toInt()}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (value < 20f) Color(0xFFFF1744) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (value < 20f) Color(0xFFFF1744) else barColor,
            trackColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
        )
    }
}

@Composable
fun UniqueMeterRow(meter: UniqueMeter) {
    val isDanger = meter.isCritical
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "danger_pulse"
    )

    val meterColor = Color(meter.accentColorHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isDanger) Color(0x33FF1744) else Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 4.dp)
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
                Text(text = meter.iconEmoji, fontSize = 14.sp)
                Text(
                    text = meter.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDanger) Color(0xFFFF5252) else MaterialTheme.colorScheme.onSurface
                )
                if (isDanger) {
                    Text(
                        text = "CRITICAL!",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFF1744).copy(alpha = pulseAlpha)
                    )
                }
            }
            Text(
                text = "${meter.value.toInt()}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDanger) Color(0xFFFF1744) else meterColor
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { (meter.value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (isDanger) Color(0xFFFF1744) else meterColor,
            trackColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
        )
    }
}
