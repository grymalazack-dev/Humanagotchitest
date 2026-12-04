package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PlumbobGreen
import com.example.ui.theme.PlumbobOrange
import com.example.ui.theme.PlumbobRed
import com.example.ui.theme.PlumbobYellow
import com.example.ui.theme.PrimaryCyan

/**
 * Qualitative vital status tier derived from a stat's current 0..100 value.
 * Controls icon tinting and heartbeat/pulse cadence.
 */
enum class VitalStatusLevel(
    val pulseDurationMillis: Int,
    val minScale: Float,
    val maxScale: Float,
    val badgeLabel: String
) {
    CRITICAL(
        pulseDurationMillis = 340,
        minScale = 0.90f,
        maxScale = 1.22f,
        badgeLabel = "Critical"
    ),
    MODERATE(
        pulseDurationMillis = 1200,
        minScale = 0.97f,
        maxScale = 1.05f,
        badgeLabel = "Moderate"
    ),
    OPTIMAL(
        pulseDurationMillis = 2200,
        minScale = 1.00f,
        maxScale = 1.08f,
        badgeLabel = "Optimal"
    )
}

/**
 * Standard vital categories with preconfigured Material icons and semantic colors.
 */
enum class VitalType(
    val label: String,
    val icon: ImageVector,
    val optimalColor: Color,
    val moderateColor: Color,
    val invertScale: Boolean = false
) {
    HUNGER(
        label = "Hunger",
        icon = Icons.Default.Restaurant,
        optimalColor = Color(0xFFFF9800),
        moderateColor = Color(0xFFFFB74D)
    ),
    ENERGY(
        label = "Energy",
        icon = Icons.Default.Bolt,
        optimalColor = PlumbobYellow,
        moderateColor = Color(0xFFFFEE58)
    ),
    SOCIAL(
        label = "Social",
        icon = Icons.Default.Forum,
        optimalColor = Color(0xFF00B0FF),
        moderateColor = PrimaryCyan
    ),
    HAPPINESS(
        label = "Happiness",
        icon = Icons.Default.SentimentSatisfiedAlt,
        optimalColor = PlumbobGreen,
        moderateColor = PlumbobYellow
    ),
    HEALTH(
        label = "Health",
        icon = Icons.Default.Favorite,
        optimalColor = PlumbobGreen,
        moderateColor = PlumbobOrange
    ),
    STRESS(
        label = "Stress",
        icon = Icons.Default.Psychology,
        optimalColor = PlumbobGreen,
        moderateColor = PlumbobYellow,
        invertScale = true
    )
}

/**
 * Resolves a vital stat percentage (0..100) into [VitalStatusLevel].
 * When [invertScale] is true (e.g., psychological stress), high values are critical and low values are optimal.
 */
fun resolveVitalStatus(
    value: Float,
    invertScale: Boolean = false,
    criticalThreshold: Float = 25f,
    optimalThreshold: Float = 70f
): VitalStatusLevel {
    val normalized = value.coerceIn(0f, 100f)
    return if (invertScale) {
        when {
            normalized >= (100f - criticalThreshold) -> VitalStatusLevel.CRITICAL
            normalized <= (100f - optimalThreshold) -> VitalStatusLevel.OPTIMAL
            else -> VitalStatusLevel.MODERATE
        }
    } else {
        when {
            normalized <= criticalThreshold -> VitalStatusLevel.CRITICAL
            normalized >= optimalThreshold -> VitalStatusLevel.OPTIMAL
            else -> VitalStatusLevel.MODERATE
        }
    }
}

/**
 * Helper composable that renders a dynamic vital icon whose tint color, aura ring,
 * and pulse animation speed respond to whether the stat is critical (low) or optimal (high).
 */
@Composable
fun DynamicVitalIcon(
    icon: ImageVector,
    value: Float,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    invertScale: Boolean = false,
    criticalThreshold: Float = 25f,
    optimalThreshold: Float = 70f,
    optimalColor: Color = PlumbobGreen,
    moderateColor: Color = PlumbobYellow,
    criticalColor: Color = PlumbobRed,
    showStatusAura: Boolean = true,
    testTag: String? = null
) {
    val status = resolveVitalStatus(
        value = value,
        invertScale = invertScale,
        criticalThreshold = criticalThreshold,
        optimalThreshold = optimalThreshold
    )

    val targetColor = when (status) {
        VitalStatusLevel.CRITICAL -> criticalColor
        VitalStatusLevel.MODERATE -> moderateColor
        VitalStatusLevel.OPTIMAL -> optimalColor
    }

    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 320),
        label = "vital_icon_color"
    )

    // Keying the infinite transition on status ensures animation cadence switches immediately
    // between rapid critical urgency (340ms), moderate breathing (1200ms), and calm optimal glow (2200ms).
    val (pulseScale, pulseAlpha, alertTilt) = key(status) {
        val infiniteTransition = rememberInfiniteTransition(label = "vital_icon_${status.name}")
        val scale by infiniteTransition.animateFloat(
            initialValue = status.minScale,
            targetValue = status.maxScale,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = status.pulseDurationMillis,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vital_pulse_scale"
        )
        val alpha by infiniteTransition.animateFloat(
            initialValue = if (status == VitalStatusLevel.CRITICAL) 0.25f else 0.14f,
            targetValue = if (status == VitalStatusLevel.CRITICAL) 0.52f else 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = status.pulseDurationMillis,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vital_aura_alpha"
        )
        val tilt by infiniteTransition.animateFloat(
            initialValue = if (status == VitalStatusLevel.CRITICAL) -6f else 0f,
            targetValue = if (status == VitalStatusLevel.CRITICAL) 6f else 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (status.pulseDurationMillis / 2).coerceAtLeast(150),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vital_alert_tilt"
        )
        Triple(scale, alpha, tilt)
    }

    val containerSize = if (showStatusAura) size + 10.dp else size
    val semanticModifier = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = "$contentDescription (${status.badgeLabel}, ${value.toInt()}%)"
        }
    } else {
        Modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(containerSize)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(semanticModifier)
    ) {
        if (showStatusAura) {
            Box(
                modifier = Modifier
                    .size(containerSize)
                    .scale(if (status == VitalStatusLevel.CRITICAL) pulseScale else 1f)
                    .clip(CircleShape)
                    .background(animatedColor.copy(alpha = pulseAlpha))
                    .then(
                        if (status == VitalStatusLevel.CRITICAL) {
                            Modifier.border(
                                width = 1.dp,
                                color = animatedColor.copy(alpha = (pulseAlpha + 0.25f).coerceAtMost(1f)),
                                shape = CircleShape
                            )
                        } else {
                            Modifier
                        }
                    )
            )
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = animatedColor,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                    rotationZ = alertTilt
                }
        )
    }
}

/**
 * Convenience overload accepting a predefined [VitalType] (Hunger, Energy, Social, Happiness, Health, Stress).
 */
@Composable
fun DynamicVitalIcon(
    vitalType: VitalType,
    value: Float,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    criticalThreshold: Float = 25f,
    optimalThreshold: Float = 70f,
    showStatusAura: Boolean = true,
    contentDescription: String? = "${vitalType.label} vital",
    testTag: String? = null
) {
    DynamicVitalIcon(
        icon = vitalType.icon,
        value = value,
        contentDescription = contentDescription,
        modifier = modifier,
        size = size,
        invertScale = vitalType.invertScale,
        criticalThreshold = criticalThreshold,
        optimalThreshold = optimalThreshold,
        optimalColor = vitalType.optimalColor,
        moderateColor = vitalType.moderateColor,
        criticalColor = PlumbobRed,
        showStatusAura = showStatusAura,
        testTag = testTag
    )
}
