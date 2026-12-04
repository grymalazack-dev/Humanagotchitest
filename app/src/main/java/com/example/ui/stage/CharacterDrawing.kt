package com.example.ui.stage

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.CharacterAnimState
import com.example.model.HumanSoul
import com.example.model.RoomType
import kotlin.math.sin

@Composable
fun CharacterCanvas(
    soul: HumanSoul,
    modifier: Modifier = Modifier
) {
    // Breathing / idle animation
    val infiniteTransition = rememberInfiniteTransition(label = "char_anim")
    val breathOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    // Plumbob rotation / float
    val plumbobFloat by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "plumbob_float"
    )

    // Plumbob rotation angle
    val plumbobRot by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "plumbob_rot"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val centerX = size.width / 2f
        val centerY = size.height * 0.62f + breathOffset

        if (soul.isAlive) {
            // Draw Plumbob above character head
            drawPlumbob(
                centerX = centerX,
                centerY = centerY - 150f + plumbobFloat,
                color = soul.plumbobColor,
                rotationAngle = plumbobRot
            )

            // Draw Character Body
            drawCharacter(
                centerX = centerX,
                centerY = centerY,
                soul = soul,
                animState = soul.animState
            )
        } else {
            // Draw Tombstone / Departed Soul
            drawTombstone(centerX, centerY, soul)
        }
    }
}

private fun DrawScope.drawPlumbob(
    centerX: Float,
    centerY: Float,
    color: Color,
    rotationAngle: Float
) {
    val plumbobWidth = 22f
    val plumbobHeight = 44f

    // Soft glow shadow behind plumbob
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.5f), Color.Transparent),
            center = Offset(centerX, centerY),
            radius = 36f
        ),
        radius = 36f,
        center = Offset(centerX, centerY)
    )

    // Sim-style faceted diamond
    // Upper Pyramid Left
    val upperLeft = Path().apply {
        moveTo(centerX, centerY - plumbobHeight / 2)
        lineTo(centerX - plumbobWidth, centerY)
        lineTo(centerX, centerY)
        close()
    }
    drawPath(upperLeft, color.copy(alpha = 0.95f))

    // Upper Pyramid Right
    val upperRight = Path().apply {
        moveTo(centerX, centerY - plumbobHeight / 2)
        lineTo(centerX + plumbobWidth, centerY)
        lineTo(centerX, centerY)
        close()
    }
    drawPath(upperRight, color.copy(alpha = 0.75f))

    // Lower Pyramid Left
    val lowerLeft = Path().apply {
        moveTo(centerX, centerY)
        lineTo(centerX - plumbobWidth, centerY)
        lineTo(centerX, centerY + plumbobHeight / 2)
        close()
    }
    drawPath(lowerLeft, color.copy(alpha = 0.85f))

    // Lower Pyramid Right
    val lowerRight = Path().apply {
        moveTo(centerX, centerY)
        lineTo(centerX + plumbobWidth, centerY)
        lineTo(centerX, centerY + plumbobHeight / 2)
        close()
    }
    drawPath(lowerRight, color.copy(alpha = 0.65f))

    // Highlight center line
    drawLine(
        color = Color.White.copy(alpha = 0.8f),
        start = Offset(centerX, centerY - plumbobHeight / 2),
        end = Offset(centerX, centerY + plumbobHeight / 2),
        strokeWidth = 2f
    )
}

private fun DrawScope.drawCharacter(
    centerX: Float,
    centerY: Float,
    soul: HumanSoul,
    animState: CharacterAnimState
) {
    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(centerX - 60f, centerY + 80f),
        size = Size(120f, 24f)
    )

    // Shirt & clothing colors based on archetype
    val shirtColor = when (soul.theme.roomType) {
        RoomType.CLASSROOM -> Color(0xFF6D4C41) // Cardigan brown
        RoomType.NEON_STUDIO -> Color(0xFF212121) // Black band tee
        RoomType.CORPORATE_CUBICLE -> Color(0xFF1976D2) // Oxford button-down
        RoomType.HOSPITAL_ROOM -> Color(0xFF00ACC1) // Medical scrubs
        RoomType.ART_STUDIO -> Color(0xFFE64A19) // Splattered work shirt
        RoomType.SUBURBAN_GARAGE -> Color(0xFF455A64) // Work polo
        else -> Color(0xFF5E35B1)
    }

    // Legs / Pants
    val pantsColor = Color(0xFF263238)
    drawRoundRect(
        color = pantsColor,
        topLeft = Offset(centerX - 24f, centerY + 30f),
        size = Size(20f, 55f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = pantsColor,
        topLeft = Offset(centerX + 4f, centerY + 30f),
        size = Size(20f, 55f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
    )

    // Shoes
    drawOval(
        color = Color(0xFF1A1A1A),
        topLeft = Offset(centerX - 26f, centerY + 80f),
        size = Size(24f, 14f)
    )
    drawOval(
        color = Color(0xFF1A1A1A),
        topLeft = Offset(centerX + 2f, centerY + 80f),
        size = Size(24f, 14f)
    )

    // Torso / Shirt
    drawRoundRect(
        color = shirtColor,
        topLeft = Offset(centerX - 35f, centerY - 30f),
        size = Size(70f, 65f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
    )

    // Arms
    when (animState) {
        CharacterAnimState.IN_CRISIS -> {
            // Hands on head in panic
            drawLine(
                color = shirtColor,
                start = Offset(centerX - 35f, centerY - 15f),
                end = Offset(centerX - 42f, centerY - 65f),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = shirtColor,
                start = Offset(centerX + 35f, centerY - 15f),
                end = Offset(centerX + 42f, centerY - 65f),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )
        }
        CharacterAnimState.INDULGING, CharacterAnimState.HAPPY -> {
            // One hand up holding mug / waving
            drawLine(
                color = shirtColor,
                start = Offset(centerX - 35f, centerY - 15f),
                end = Offset(centerX - 45f, centerY + 15f),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = shirtColor,
                start = Offset(centerX + 35f, centerY - 15f),
                end = Offset(centerX + 48f, centerY - 35f),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )
        }
        else -> {
            // Relaxed arms
            drawLine(
                color = shirtColor,
                start = Offset(centerX - 35f, centerY - 15f),
                end = Offset(centerX - 42f, centerY + 20f),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = shirtColor,
                start = Offset(centerX + 35f, centerY - 15f),
                end = Offset(centerX + 42f, centerY + 20f),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )
        }
    }

    // Neck
    val skinColor = Color(0xFFFFCC80)
    drawRect(
        color = skinColor,
        topLeft = Offset(centerX - 10f, centerY - 45f),
        size = Size(20f, 20f)
    )

    // Head
    drawCircle(
        color = skinColor,
        radius = 36f,
        center = Offset(centerX, centerY - 70f)
    )

    // Hair
    val hairColor = when (soul.theme.roomType) {
        RoomType.CLASSROOM -> Color(0xFF4E342E) // Dark brown
        RoomType.NEON_STUDIO -> Color(0xFFD500F9) // Punk dyed magenta
        RoomType.CORPORATE_CUBICLE -> Color(0xFF212121) // Neat black
        RoomType.ART_STUDIO -> Color(0xFFFFAB00) // Messy blonde
        RoomType.HOSPITAL_ROOM -> Color(0xFF37474F) // Tied back bun
        else -> Color(0xFF5D4037)
    }

    // Hair top arc
    drawArc(
        color = hairColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(centerX - 38f, centerY - 108f),
        size = Size(76f, 55f)
    )

    // Eyes & Expression
    val eyeColor = Color(0xFF1E1E1E)
    when (animState) {
        CharacterAnimState.SLEEPING -> {
            // Sleeping closed eyes (arcs)
            drawArc(
                color = eyeColor,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(centerX - 22f, centerY - 76f),
                size = Size(14f, 10f),
                style = Stroke(width = 3f)
            )
            drawArc(
                color = eyeColor,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(centerX + 8f, centerY - 76f),
                size = Size(14f, 10f),
                style = Stroke(width = 3f)
            )
        }
        CharacterAnimState.IN_CRISIS, CharacterAnimState.STRESSED -> {
            // Wide panicked eyes
            drawCircle(Color.White, radius = 7f, center = Offset(centerX - 14f, centerY - 72f))
            drawCircle(eyeColor, radius = 4f, center = Offset(centerX - 14f, centerY - 72f))
            drawCircle(Color.White, radius = 7f, center = Offset(centerX + 14f, centerY - 72f))
            drawCircle(eyeColor, radius = 4f, center = Offset(centerX + 14f, centerY - 72f))

            // Worried mouth
            drawArc(
                color = eyeColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(centerX - 12f, centerY - 55f),
                size = Size(24f, 12f),
                style = Stroke(width = 3f)
            )
        }
        CharacterAnimState.HAPPY, CharacterAnimState.INDULGING -> {
            // Cheerful smile eyes
            drawArc(
                color = eyeColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(centerX - 20f, centerY - 78f),
                size = Size(12f, 10f),
                style = Stroke(width = 3f)
            )
            drawArc(
                color = eyeColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(centerX + 8f, centerY - 78f),
                size = Size(12f, 10f),
                style = Stroke(width = 3f)
            )
            // Big open smile
            drawArc(
                color = eyeColor,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(centerX - 12f, centerY - 60f),
                size = Size(24f, 14f)
            )
        }
        else -> {
            // Regular eyes
            drawCircle(eyeColor, radius = 4.5f, center = Offset(centerX - 14f, centerY - 72f))
            drawCircle(eyeColor, radius = 4.5f, center = Offset(centerX + 14f, centerY - 72f))
            // Neutral/gentle mouth
            drawLine(
                color = eyeColor,
                start = Offset(centerX - 8f, centerY - 55f),
                end = Offset(centerX + 8f, centerY - 55f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawTombstone(centerX: Float, centerY: Float, soul: HumanSoul) {
    // Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.5f),
        topLeft = Offset(centerX - 70f, centerY + 60f),
        size = Size(140f, 30f)
    )

    // Tombstone Stone
    val stonePath = Path().apply {
        moveTo(centerX - 50f, centerY + 60f)
        lineTo(centerX - 50f, centerY - 40f)
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(centerX - 50f, centerY - 90f, centerX + 50f, centerY + 10f),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )
        lineTo(centerX + 50f, centerY + 60f)
        close()
    }
    drawPath(stonePath, Color(0xFF616161))

    // Cross engraving
    drawLine(
        color = Color(0xFF212121),
        start = Offset(centerX, centerY - 50f),
        end = Offset(centerX, centerY),
        strokeWidth = 6f,
        cap = StrokeCap.Square
    )
    drawLine(
        color = Color(0xFF212121),
        start = Offset(centerX - 16f, centerY - 35f),
        end = Offset(centerX + 16f, centerY - 35f),
        strokeWidth = 6f,
        cap = StrokeCap.Square
    )

    // Fallen Plumbob (dark gray shattered)
    drawPlumbob(centerX, centerY - 110f, Color(0xFF424242), 0f)
}
