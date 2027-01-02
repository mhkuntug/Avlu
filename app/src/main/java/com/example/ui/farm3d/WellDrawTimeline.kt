package com.example.ui.farm3d

import kotlin.math.hypot

/** One local interaction; all times are monotonic elapsed real time, not the global animation clock. */
data class WellDrawRun(val wellId: String, val originX: Float, val originZ: Float, val startedAtMs: Long) {
    fun frameAt(nowMs: Long): WellDrawFrame = WellDrawTimeline.frameAt(nowMs - startedAtMs)
}

enum class WellDrawPhase { IDLE, LOWERING, FILLING, RAISING, REACHING, HANDOFF }

data class WellDrawFrame(
    val phase: WellDrawPhase = WellDrawPhase.IDLE,
    val lowered01: Float = 0f,
    val filled: Boolean = false,
    val handoff01: Float = 0f,
    val reach01: Float = 0f
) {
    val isHandoff: Boolean get() = phase == WellDrawPhase.HANDOFF
    val isReaching: Boolean get() = phase == WellDrawPhase.REACHING || isHandoff
    val handleY: Float get() = 1.22f - lowered01 * 0.70f
    val crankDegrees: Float get() = lowered01 * 340f
}

object WellDrawTimeline {
    const val LOWER_MS = 1100L
    const val FILL_MS = 450L
    const val RAISE_MS = 1100L
    const val REACH_MS = 400L
    const val GRASP_MS = 300L
    const val HANDOFF_MS = 850L
    const val REACH_START_MS = LOWER_MS + FILL_MS + RAISE_MS
    const val HANDOFF_START_MS = REACH_START_MS + REACH_MS
    const val TOTAL_MS = HANDOFF_START_MS + HANDOFF_MS
    const val RESET_DISTANCE = 2.6f

    private fun eased(elapsed: Long, duration: Long): Float {
        val t = (elapsed.toFloat() / duration).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun frameAt(elapsedMs: Long): WellDrawFrame {
        val t = elapsedMs.coerceAtLeast(0L)
        return when {
            t < LOWER_MS -> WellDrawFrame(WellDrawPhase.LOWERING, eased(t, LOWER_MS))
            t < LOWER_MS + FILL_MS -> WellDrawFrame(WellDrawPhase.FILLING, 1f, filled = true)
            t < REACH_START_MS -> WellDrawFrame(WellDrawPhase.RAISING, 1f - eased(t - LOWER_MS - FILL_MS, RAISE_MS), filled = true)
            t < HANDOFF_START_MS -> WellDrawFrame(WellDrawPhase.REACHING, filled = true, reach01 = eased(t - REACH_START_MS, REACH_MS))
            else -> WellDrawFrame(WellDrawPhase.HANDOFF, filled = true, handoff01 = eased(t - HANDOFF_START_MS, GRASP_MS), reach01 = 1f - eased(t - HANDOFF_START_MS - GRASP_MS, HANDOFF_MS - GRASP_MS))
        }
    }

    fun canRenew(actualX: Float, actualZ: Float, originX: Float, originZ: Float): Boolean =
        hypot(actualX - originX, actualZ - originZ) >= RESET_DISTANCE
}
