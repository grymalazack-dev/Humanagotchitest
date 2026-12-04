package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sim.VitalTrendPoint
import com.example.sim.VitalsTrendTracker
import com.example.ui.theme.PlumbobGreen
import com.example.ui.theme.PlumbobYellow
import kotlin.math.roundToInt

private val HungerChartColor = Color(0xFFFF9800)
private val HappinessChartColor = PlumbobGreen
private val EnergyChartColor = PlumbobYellow

/**
 * Real-time 24-hour simulated-time vitals dashboard plotting Hunger, Happiness, and Energy trends
 * with interactive scrubbing tooltips and toggleable series legends.
 */
@Composable
fun RealTimeVitalsDashboard(
    trendPoints: List<VitalTrendPoint>,
    currentSimSeconds: Long,
    modifier: Modifier = Modifier
) {
    var showHunger by remember { mutableStateOf(true) }
    var showHappiness by remember { mutableStateOf(true) }
    var showEnergy by remember { mutableStateOf(true) }
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }

    val latest = trendPoints.lastOrNull()
    val earliest = trendPoints.firstOrNull()
    val inspectedPoint = selectedPointIndex
        ?.takeIf { it in trendPoints.indices }
        ?.let { trendPoints[it] }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vitals_trend_dashboard"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "24H VITALS TELEMETRY",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.1.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Hunger, Happiness & Energy (last 24h simulated)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = PlumbobGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(PlumbobGreen)
                        )
                        Text(
                            text = "LIVE ${VitalsTrendTracker.formatSimulatedClock(currentSimSeconds)}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = PlumbobGreen
                        )
                    }
                }
            }

            // Interactive Series Legend Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeriesLegendPill(
                    label = "Hunger",
                    value = (inspectedPoint ?: latest)?.hunger,
                    delta = if (latest != null && earliest != null) latest.hunger - earliest.hunger else 0f,
                    color = HungerChartColor,
                    enabled = showHunger,
                    onClick = { showHunger = !showHunger },
                    testTag = "legend_hunger",
                    modifier = Modifier.weight(1f)
                )
                SeriesLegendPill(
                    label = "Happiness",
                    value = (inspectedPoint ?: latest)?.happiness,
                    delta = if (latest != null && earliest != null) latest.happiness - earliest.happiness else 0f,
                    color = HappinessChartColor,
                    enabled = showHappiness,
                    onClick = { showHappiness = !showHappiness },
                    testTag = "legend_happiness",
                    modifier = Modifier.weight(1f)
                )
                SeriesLegendPill(
                    label = "Energy",
                    value = (inspectedPoint ?: latest)?.energy,
                    delta = if (latest != null && earliest != null) latest.energy - earliest.energy else 0f,
                    color = EnergyChartColor,
                    enabled = showEnergy,
                    onClick = { showEnergy = !showEnergy },
                    testTag = "legend_energy",
                    modifier = Modifier.weight(1f)
                )
            }

            // Interactive Scrubber Tooltip Banner when user taps/drags across chart
            if (inspectedPoint != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .testTag("vitals_chart_tooltip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "@ ${VitalsTrendTracker.formatSimulatedClock(inspectedPoint.simulatedSeconds)}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "H ${inspectedPoint.hunger.toInt()}% • Happy ${inspectedPoint.happiness.toInt()}% • E ${inspectedPoint.energy.toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Multi-Series Line & Area Chart Canvas
            if (trendPoints.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Collecting simulated vitals telemetry...",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val minSimSec = currentSimSeconds - VitalsTrendTracker.SECONDS_IN_24_HOURS
                val maxSimSec = currentSimSeconds.coerceAtLeast(minSimSec + 1L)
                val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Y-Axis percentage labels
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(end = 6.dp, top = 4.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        listOf("100%", "75%", "50%", "25%", "0%").forEach { tick ->
                            Text(
                                text = tick,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("vitals_trend_chart")
                                .pointerInput(trendPoints, minSimSec, maxSimSec) {
                                    detectTapGestures { offset ->
                                        selectedPointIndex = findClosestPointIndex(
                                            tapX = offset.x,
                                            width = size.width.toFloat(),
                                            points = trendPoints,
                                            minSec = minSimSec,
                                            maxSec = maxSimSec
                                        )
                                    }
                                }
                                .pointerInput(trendPoints, minSimSec, maxSimSec) {
                                    detectHorizontalDragGestures(
                                        onHorizontalDrag = { change, _ ->
                                            selectedPointIndex = findClosestPointIndex(
                                                tapX = change.position.x,
                                                width = size.width.toFloat(),
                                                points = trendPoints,
                                                minSec = minSimSec,
                                                maxSec = maxSimSec
                                            )
                                        }
                                    )
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w <= 0f || h <= 0f) return@Canvas

                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            val spanSec = (maxSimSec - minSimSec).coerceAtLeast(1L).toFloat()

                            // Horizontal Y-axis grid lines (0%, 25%, 50%, 75%, 100%)
                            for (i in 0..4) {
                                val y = h * (i / 4f)
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                            }

                            // Vertical 6-hour grid lines across 24h simulated window
                            for (i in 0..4) {
                                val x = w * (i / 4f)
                                drawLine(
                                    color = gridLineColor.copy(alpha = 0.35f),
                                    start = Offset(x, 0f),
                                    end = Offset(x, h),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                            }

                            fun xFor(simSec: Long): Float {
                                val norm = ((simSec - minSimSec).toFloat() / spanSec).coerceIn(0f, 1f)
                                return norm * w
                            }

                            fun yFor(value: Float): Float {
                                val norm = (value / 100f).coerceIn(0f, 1f)
                                return h - (norm * h)
                            }

                            fun drawSeries(
                                color: Color,
                                selector: (VitalTrendPoint) -> Float
                            ) {
                                val coords = trendPoints.map { pt ->
                                    Offset(xFor(pt.simulatedSeconds), yFor(selector(pt)))
                                }
                                if (coords.isEmpty()) return

                                val linePath = Path().apply {
                                    moveTo(coords.first().x, coords.first().y)
                                    for (idx in 1 until coords.size) {
                                        val prev = coords[idx - 1]
                                        val curr = coords[idx]
                                        val midX = (prev.x + curr.x) / 2f
                                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                    }
                                }

                                val areaPath = Path().apply {
                                    addPath(linePath)
                                    lineTo(coords.last().x, h)
                                    lineTo(coords.first().x, h)
                                    close()
                                }

                                drawPath(
                                    path = areaPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(color.copy(alpha = 0.22f), Color.Transparent),
                                        startY = 0f,
                                        endY = h
                                    )
                                )

                                drawPath(
                                    path = linePath,
                                    color = color,
                                    style = Stroke(
                                        width = 2.4.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )

                                // Latest live endpoint marker
                                val lastCoord = coords.last()
                                drawCircle(
                                    color = color.copy(alpha = 0.30f),
                                    radius = 6.dp.toPx(),
                                    center = lastCoord
                                )
                                drawCircle(
                                    color = color,
                                    radius = 3.2.dp.toPx(),
                                    center = lastCoord
                                )
                            }

                            if (showHunger) drawSeries(HungerChartColor) { it.hunger }
                            if (showEnergy) drawSeries(EnergyChartColor) { it.energy }
                            if (showHappiness) drawSeries(HappinessChartColor) { it.happiness }

                            // Scrubber crosshair & selected point dots
                            selectedPointIndex?.takeIf { it in trendPoints.indices }?.let { idx ->
                                val pt = trendPoints[idx]
                                val cx = xFor(pt.simulatedSeconds)
                                drawLine(
                                    color = Color.White.copy(alpha = 0.6f),
                                    start = Offset(cx, 0f),
                                    end = Offset(cx, h),
                                    strokeWidth = 1.2.dp.toPx()
                                )
                                if (showHunger) {
                                    drawCircle(HungerChartColor, 4.5.dp.toPx(), Offset(cx, yFor(pt.hunger)))
                                }
                                if (showEnergy) {
                                    drawCircle(EnergyChartColor, 4.5.dp.toPx(), Offset(cx, yFor(pt.energy)))
                                }
                                if (showHappiness) {
                                    drawCircle(HappinessChartColor, 4.5.dp.toPx(), Offset(cx, yFor(pt.happiness)))
                                }
                            }
                        }

                        // X-Axis 24-hour simulated timeline labels
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("-24h", "-18h", "-12h", "-6h", "Now").forEach { label ->
                                Text(
                                    text = label,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (label == "Now") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun findClosestPointIndex(
    tapX: Float,
    width: Float,
    points: List<VitalTrendPoint>,
    minSec: Long,
    maxSec: Long
): Int? {
    if (points.isEmpty() || width <= 0f) return null
    val ratio = (tapX / width).coerceIn(0f, 1f)
    val targetSec = minSec + ((maxSec - minSec) * ratio).toLong()
    var bestIdx = 0
    var bestDist = Long.MAX_VALUE
    points.forEachIndexed { idx, pt ->
        val dist = kotlin.math.abs(pt.simulatedSeconds - targetSec)
        if (dist < bestDist) {
            bestDist = dist
            bestIdx = idx
        }
    }
    return bestIdx
}

@Composable
private fun SeriesLegendPill(
    label: String,
    value: Float?,
    delta: Float,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (enabled) color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
        label = "legend_bg"
    )
    val borderColor = if (enabled) color.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
    val deltaRounded = delta.roundToInt()
    val trendArrow = when {
        deltaRounded > 1 -> "↑"
        deltaRounded < -1 -> "↓"
        else -> "→"
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (enabled) color else color.copy(alpha = 0.3f))
                )
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (value != null) "${value.toInt()}%" else "--",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = if (enabled) color else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = trendArrow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) color else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
