package com.example.ui.stage

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CharacterAnimState
import com.example.model.HumanSoul
import com.example.model.RoomType
import com.example.model.WallpaperStyle

@Composable
fun LifeStageView(
    soul: HumanSoul,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(290.dp)
            .clip(RoundedCornerShape(20.dp))
            .shadow(8.dp, RoundedCornerShape(20.dp))
            .testTag("life_stage_box")
    ) {
        // 1. Room Background Canvas (2.5D Perspective Room with dynamic wallpaper & decor)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val horizonY = height * 0.65f

            val wallColor = Color(soul.theme.wallColor)
            val floorColor = Color(soul.theme.floorColor)
            val baseboardColor = Color(soul.theme.baseboardColor)

            // Upper Back Wall
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(wallColor.copy(alpha = 0.85f), wallColor),
                    startY = 0f,
                    endY = horizonY
                ),
                topLeft = Offset.Zero,
                size = Size(width, horizonY)
            )

            // Dynamic Wallpaper & Decor Patterns
            when (soul.theme.roomType) {
                RoomType.CLASSROOM -> {
                    // Chalkboard frame
                    drawRoundRect(
                        color = Color(0xFF1E2822),
                        topLeft = Offset(width * 0.12f, 25f),
                        size = Size(width * 0.76f, horizonY * 0.68f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = Color(0xFF8D6E63),
                        topLeft = Offset(width * 0.12f, 25f),
                        size = Size(width * 0.76f, horizonY * 0.68f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f),
                        style = Stroke(width = 6f)
                    )
                    // Chalk formulas lines
                    drawLine(
                        color = Color.White.copy(alpha = 0.4f),
                        start = Offset(width * 0.18f, 60f),
                        end = Offset(width * 0.45f, 60f),
                        strokeWidth = 2.5f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.35f),
                        start = Offset(width * 0.18f, 75f),
                        end = Offset(width * 0.60f, 75f),
                        strokeWidth = 2.5f
                    )
                    drawLine(
                        color = Color(0xFFFFEB3B).copy(alpha = 0.4f),
                        start = Offset(width * 0.18f, 90f),
                        end = Offset(width * 0.38f, 90f),
                        strokeWidth = 2.5f
                    )
                }
                RoomType.NEON_STUDIO -> {
                    // Glowing Neon Sign Tubes & Sound Waves
                    val neonColor = Color(soul.theme.primaryColor)
                    drawLine(
                        color = neonColor.copy(alpha = 0.8f),
                        start = Offset(width * 0.2f, 40f),
                        end = Offset(width * 0.8f, 40f),
                        strokeWidth = 4f
                    )
                    // Sound wave bars
                    val barWidth = 6f
                    val spacing = 14f
                    var startX = width * 0.28f
                    val heights = listOf(15f, 32f, 45f, 28f, 50f, 35f, 20f, 40f, 25f)
                    heights.forEach { h ->
                        drawRoundRect(
                            color = Color(soul.theme.accentColor).copy(alpha = 0.75f),
                            topLeft = Offset(startX, 80f - h / 2),
                            size = Size(barWidth, h),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f)
                        )
                        startX += spacing
                    }
                }
                RoomType.CORPORATE_CUBICLE -> {
                    // Cubicle divider panel
                    drawRect(
                        color = Color(0xFF37474F),
                        topLeft = Offset(width * 0.08f, 40f),
                        size = Size(width * 0.84f, horizonY - 45f)
                    )
                    // Pinned memo papers
                    drawRect(
                        color = Color(0xFFFFF9C4),
                        topLeft = Offset(width * 0.18f, 55f),
                        size = Size(42f, 48f)
                    )
                    drawRect(
                        color = Color(0xFFE1F5FE),
                        topLeft = Offset(width * 0.68f, 55f),
                        size = Size(42f, 48f)
                    )
                }
                RoomType.HOSPITAL_ROOM -> {
                    // Medical ECG wave
                    val ecgColor = Color(0xFF00E5FF)
                    val ecgY = 65f
                    drawLine(color = ecgColor.copy(alpha = 0.7f), start = Offset(width * 0.1f, ecgY), end = Offset(width * 0.35f, ecgY), strokeWidth = 3f)
                    drawLine(color = ecgColor.copy(alpha = 0.7f), start = Offset(width * 0.35f, ecgY), end = Offset(width * 0.38f, ecgY - 25f), strokeWidth = 3f)
                    drawLine(color = ecgColor.copy(alpha = 0.7f), start = Offset(width * 0.38f, ecgY - 25f), end = Offset(width * 0.42f, ecgY + 30f), strokeWidth = 3f)
                    drawLine(color = ecgColor.copy(alpha = 0.7f), start = Offset(width * 0.42f, ecgY + 30f), end = Offset(width * 0.45f, ecgY), strokeWidth = 3f)
                    drawLine(color = ecgColor.copy(alpha = 0.7f), start = Offset(width * 0.45f, ecgY), end = Offset(width * 0.9f, ecgY), strokeWidth = 3f)
                }
                RoomType.ART_STUDIO -> {
                    // Splatters of paint on the wall
                    drawCircle(Color(0xFFFF5722).copy(alpha = 0.6f), radius = 18f, center = Offset(width * 0.22f, 60f))
                    drawCircle(Color(0xFF4CAF50).copy(alpha = 0.5f), radius = 12f, center = Offset(width * 0.26f, 75f))
                    drawCircle(Color(0xFF2196F3).copy(alpha = 0.6f), radius = 22f, center = Offset(width * 0.75f, 50f))
                    drawCircle(Color(0xFFFFEB3B).copy(alpha = 0.5f), radius = 14f, center = Offset(width * 0.82f, 68f))
                }
                RoomType.SUBURBAN_GARAGE -> {
                    // Pegboard holes
                    for (row in 0..3) {
                        for (col in 0..12) {
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.4f),
                                radius = 2f,
                                center = Offset(width * 0.15f + col * 20f, 40f + row * 18f)
                            )
                        }
                    }
                }
                else -> {
                    // Window frame looking outside
                    drawRoundRect(
                        color = Color(0xFF101924),
                        topLeft = Offset(width * 0.7f, 30f),
                        size = Size(80f, 70f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                    )
                    // Window cross
                    drawLine(Color(0xFF37474F), Offset(width * 0.7f + 40f, 30f), Offset(width * 0.7f + 40f, 100f), strokeWidth = 3f)
                    drawLine(Color(0xFF37474F), Offset(width * 0.7f, 65f), Offset(width * 0.7f + 80f, 65f), strokeWidth = 3f)
                }
            }

            // Baseboard trim
            drawRect(
                color = baseboardColor,
                topLeft = Offset(0f, horizonY - 14f),
                size = Size(width, 14f)
            )

            // Lower Floor (with perspective isometric lines)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(floorColor, floorColor.copy(alpha = 0.9f)),
                    startY = horizonY,
                    endY = height
                ),
                topLeft = Offset(0f, horizonY),
                size = Size(width, height - horizonY)
            )

            // Floor planks / tile perspective lines
            val floorLineColor = Color.Black.copy(alpha = 0.2f)
            for (i in -4..8) {
                val startX = (width * 0.5f) + (i * 45f)
                val endX = (width * 0.5f) + (i * 95f)
                drawLine(
                    color = floorLineColor,
                    start = Offset(startX, horizonY),
                    end = Offset(endX, height),
                    strokeWidth = 2f
                )
            }
        }

        // 2. Interactive Character with Plumbob
        CharacterCanvas(
            soul = soul,
            modifier = Modifier.fillMaxSize()
        )

        // 3. Live Floating Thought Bubble
        if (soul.isAlive) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xE61E1E2E))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .shadow(4.dp)
                    .testTag("thought_bubble")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when (soul.animState) {
                            CharacterAnimState.SLEEPING -> "💤"
                            CharacterAnimState.IN_CRISIS -> "🚨"
                            CharacterAnimState.HUNGRY -> "🍽️"
                            CharacterAnimState.TIRED -> "🥱"
                            CharacterAnimState.INDULGING -> "✨"
                            CharacterAnimState.SOCIALIZING -> "🗣️"
                            else -> "💬"
                        },
                        fontSize = 14.sp
                    )
                    Text(
                        text = soul.currentThought,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }

        // 4. Archetype Badge Overlay (Top Left)
        Surface(
            color = Color(soul.theme.accentColor).copy(alpha = 0.9f),
            shape = RoundedCornerShape(bottomEnd = 12.dp),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = soul.occupation,
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 5. Deceased Notice Overlay (if Dead)
        if (!soul.isAlive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC000000)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "🪦 SOUL HAS DEPARTED",
                        color = Color(0xFFFF5252),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = soul.causeOfDeath ?: "Fatal exhaustion",
                        color = Color(0xFFE0E0E0),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Survived: ${formatSurvivalDuration(soul.survivalSeconds)}",
                        color = Color(0xFFFFC107),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun formatSurvivalDuration(seconds: Long): String {
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return when {
        days > 0 -> "${days}d ${hours}h ${minutes}m"
        hours > 0 -> "${hours}h ${minutes}m ${secs}s"
        else -> "${minutes}m ${secs}s"
    }
}
