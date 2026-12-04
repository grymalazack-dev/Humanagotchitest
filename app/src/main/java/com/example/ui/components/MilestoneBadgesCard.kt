package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sim.HumanagotchiMilestone
import com.example.ui.theme.PlumbobYellow

/**
 * Celebratory floating banner shown whenever a new [HumanagotchiMilestone] is unlocked.
 */
@Composable
fun MilestoneUnlockBanner(
    milestone: HumanagotchiMilestone?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = milestone != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        milestone?.let { badge ->
            val accent = Color(badge.tier.accentColorHex)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, accent, RoundedCornerShape(16.dp))
                    .testTag("milestone_unlock_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f))
                            .border(1.5.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = badge.badgeEmoji, fontSize = 20.sp)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${badge.tier.displayName.uppercase()} BADGE UNLOCKED!",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = accent
                        )
                        Text(
                            text = badge.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = badge.description,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss achievement banner",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive achievement showcase displaying unlocked and locked Humanagotchi badges.
 */
@Composable
fun MilestoneBadgesCard(
    milestones: List<HumanagotchiMilestone>,
    modifier: Modifier = Modifier
) {
    var inspectedMilestone by remember { mutableStateOf<HumanagotchiMilestone?>(null) }
    val unlockedCount = milestones.count { it.isUnlocked }
    val totalCount = milestones.size.coerceAtLeast(1)
    val completionFraction = unlockedCount.toFloat() / totalCount.toFloat()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("milestone_badges_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = PlumbobYellow,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "HUMANAGOTCHI ACHIEVEMENTS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    color = PlumbobYellow.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "$unlockedCount / ${milestones.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = PlumbobYellow,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("milestone_progress_count")
                    )
                }
            }

            LinearProgressIndicator(
                progress = { completionFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = PlumbobYellow,
                trackColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(milestones, key = { it.id }) { milestone ->
                    MilestoneBadgeTile(
                        milestone = milestone,
                        isSelected = inspectedMilestone?.id == milestone.id,
                        onClick = {
                            inspectedMilestone = if (inspectedMilestone?.id == milestone.id) null else milestone
                        }
                    )
                }
            }

            // Tap-to-inspect badge requirement & status detail
            inspectedMilestone?.let { badge ->
                val accent = Color(badge.tier.accentColorHex)
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .testTag("milestone_detail_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${badge.badgeEmoji} ${badge.title}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (badge.isUnlocked) "UNLOCKED • ${badge.tier.displayName}" else "LOCKED • ${badge.tier.displayName}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = if (badge.isUnlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = badge.description,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Goal: ${badge.conditionSummary}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneBadgeTile(
    milestone: HumanagotchiMilestone,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tierColor = Color(milestone.tier.accentColorHex)
    val borderBrush = if (milestone.isUnlocked) {
        Brush.linearGradient(listOf(tierColor, tierColor.copy(alpha = 0.45f)))
    } else {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.colorScheme.outlineVariant
            )
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp)
                else MaterialTheme.colorScheme.surface.copy(alpha = if (milestone.isUnlocked) 0.72f else 0.35f)
            )
            .border(
                width = if (milestone.isUnlocked || isSelected) 1.5.dp else 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .alpha(if (milestone.isUnlocked) 1f else 0.58f)
            .testTag("milestone_badge_${milestone.id}")
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (milestone.isUnlocked) tierColor.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = milestone.badgeEmoji, fontSize = 22.sp)
            if (!milestone.isUnlocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        Text(
            text = milestone.title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (milestone.isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            lineHeight = 13.sp,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = if (milestone.isUnlocked) milestone.tier.displayName else "Locked",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (milestone.isUnlocked) tierColor else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
