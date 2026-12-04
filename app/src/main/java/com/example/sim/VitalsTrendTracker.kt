package com.example.sim

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sin

/**
 * Single telemetry snapshot of a human's core vitals at a specific simulated timestamp.
 */
data class VitalTrendPoint(
    val simulatedSeconds: Long,
    val hunger: Float,
    val happiness: Float,
    val energy: Float
)

/**
 * Maintains a rolling 24-hour simulated-time window (86,400 simulated seconds)
 * of [VitalTrendPoint] snapshots for real-time trend plotting.
 */
class VitalsTrendTracker(
    val windowSeconds: Long = SECONDS_IN_24_HOURS,
    private val maxPoints: Int = 180
) {
    private val _points = MutableStateFlow<List<VitalTrendPoint>>(emptyList())
    val points: StateFlow<List<VitalTrendPoint>> = _points.asStateFlow()

    /**
     * Seeds a deterministic 24-hour historical baseline leading cleanly up to the
     * soul's live starting vitals so the 24h chart is immediately meaningful on launch.
     */
    fun resetAndSeed(
        currentSimSeconds: Long,
        hunger: Float,
        happiness: Float,
        energy: Float,
        seedKey: String = ""
    ) {
        val phaseOffset = (abs(seedKey.hashCode()) % 360) * 0.01745f
        val steps = 24
        val stepInterval = windowSeconds / steps
        val seeded = (0..steps).map { idx ->
            if (idx == steps) {
                VitalTrendPoint(
                    simulatedSeconds = currentSimSeconds,
                    hunger = hunger.coerceIn(0f, 100f),
                    happiness = happiness.coerceIn(0f, 100f),
                    energy = energy.coerceIn(0f, 100f)
                )
            } else {
                val simSec = currentSimSeconds - ((steps - idx) * stepInterval)
                val progress = idx.toFloat() / steps.toFloat()
                // Smooth circadian ripple converging cleanly to current live value at progress == 1f
                val decayWeight = 1f - progress
                val hungerWave = sin((idx * 0.85f) + phaseOffset) * 14f * decayWeight
                val energyWave = sin((idx * 0.55f) + phaseOffset + 1.1f) * 16f * decayWeight
                val happinessWave = sin((idx * 0.45f) + phaseOffset + 2.2f) * 10f * decayWeight

                VitalTrendPoint(
                    simulatedSeconds = simSec,
                    hunger = (hunger + hungerWave).coerceIn(10f, 98f),
                    happiness = (happiness + happinessWave).coerceIn(15f, 98f),
                    energy = (energy + energyWave).coerceIn(12f, 98f)
                )
            }
        }
        _points.value = seeded
    }

    /**
     * Records a live vitals snapshot and prunes entries older than the 24-hour simulated window.
     */
    fun recordPoint(
        simulatedSeconds: Long,
        hunger: Float,
        happiness: Float,
        energy: Float
    ) {
        val clamped = VitalTrendPoint(
            simulatedSeconds = simulatedSeconds,
            hunger = hunger.coerceIn(0f, 100f),
            happiness = happiness.coerceIn(0f, 100f),
            energy = energy.coerceIn(0f, 100f)
        )

        val minAllowedSec = simulatedSeconds - windowSeconds
        val currentList = _points.value
            .filter { it.simulatedSeconds >= minAllowedSec }
            .toMutableList()

        val last = currentList.lastOrNull()
        if (last != null && last.simulatedSeconds == simulatedSeconds) {
            currentList[currentList.lastIndex] = clamped
        } else {
            currentList.add(clamped)
        }

        // Keep rendering crisp by thinning older history if exceeding maxPoints while preserving recent tail
        if (currentList.size > maxPoints) {
            val tailPreserve = 40.coerceAtMost(currentList.size)
            val headCount = currentList.size - tailPreserve
            val thinnedHead = currentList.take(headCount).filterIndexed { index, _ -> index % 2 == 0 }
            _points.value = thinnedHead + currentList.takeLast(tailPreserve)
        } else {
            _points.value = currentList
        }
    }

    companion object {
        const val SECONDS_IN_24_HOURS = 86_400L

        fun formatSimulatedClock(simulatedSeconds: Long): String {
            val daySecs = ((simulatedSeconds % SECONDS_IN_24_HOURS) + SECONDS_IN_24_HOURS) % SECONDS_IN_24_HOURS
            val hour = daySecs / 3600L
            val minute = (daySecs % 3600L) / 60L
            val amPm = if (hour < 12L) "AM" else "PM"
            val displayHour = when {
                hour == 0L -> 12L
                hour > 12L -> hour - 12L
                else -> hour
            }
            return "%02d:%02d %s".format(displayHour, minute, amPm)
        }
    }
}
