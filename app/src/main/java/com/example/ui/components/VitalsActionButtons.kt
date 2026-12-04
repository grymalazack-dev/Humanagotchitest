package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * High-visibility action buttons (Feed, Sleep, Relax) that directly update the character's
 * energy, hunger, and stress stats in the Room database.
 */
@Composable
fun VitalsActionButtons(
    onFeed: () -> Unit,
    onSleep: () -> Unit,
    onRelax: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vitals_action_buttons_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "VITAL RECOVERY ACTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Updates Room DB instantly",
                    fontSize = 10.sp,
                    color = Color(0xFF00E676),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Feed Button: Boosts hunger & reduces stress
                VitalsActionButtonItem(
                    label = "Feed",
                    subLabel = "+35% Hunger\n-10% Stress",
                    icon = Icons.Default.Restaurant,
                    tintColor = Color(0xFFFF9800),
                    containerColor = Color(0xFF332300),
                    onClick = onFeed,
                    enabled = enabled,
                    testTag = "action_btn_feed",
                    modifier = Modifier.weight(1f)
                )

                // 2. Sleep Button: Restores energy & reduces stress
                VitalsActionButtonItem(
                    label = "Sleep",
                    subLabel = "+40% Energy\n-15% Stress",
                    icon = Icons.Default.Bedtime,
                    tintColor = Color(0xFF82B1FF),
                    containerColor = Color(0xFF0D1B2A),
                    onClick = onSleep,
                    enabled = enabled,
                    testTag = "action_btn_sleep",
                    modifier = Modifier.weight(1f)
                )

                // 3. Relax Button: Directly lowers stress & restores mild energy
                VitalsActionButtonItem(
                    label = "Relax",
                    subLabel = "-30% Stress\n+5% Energy",
                    icon = Icons.Default.SelfImprovement,
                    tintColor = Color(0xFF00E5FF),
                    containerColor = Color(0xFF002930),
                    onClick = onRelax,
                    enabled = enabled,
                    testTag = "action_btn_relax",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun VitalsActionButtonItem(
    label: String,
    subLabel: String,
    icon: ImageVector,
    tintColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            contentColor = tintColor,
            disabledContainerColor = containerColor.copy(alpha = 0.4f),
            disabledContentColor = tintColor.copy(alpha = 0.4f)
        ),
        border = BorderStroke(1.dp, tintColor.copy(alpha = 0.45f)),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        modifier = modifier
            .height(84.dp)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = tintColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subLabel,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
