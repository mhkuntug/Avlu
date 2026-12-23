package com.example.ui.farm3d

import kotlin.math.*

/** Occupancy in the furniture's (possibly mirrored) local coordinate system. */
internal fun coverSeatMask(dx: Float, dz: Float, rotationDeg: Double, scale: Double, mirrored: Boolean): Int {
    val r = Math.toRadians(rotationDeg)
    val s = scale.coerceIn(0.45, 2.0)
    val x = (cos(r)*dx - sin(r)*dz)/s * if (mirrored) -1 else 1
    val z = (sin(r)*dx + cos(r)*dz)/s
    if (abs(x) > 1.15 || abs(z) > 1.25) return 0
    return if (x < 0) 1 else 2
}

internal fun coverBodyLift(x: Float, center: Float, spread: Float, mask: Int): Float {
    fun bump(c: Float) = exp(-((x-c)*(x-c))/spread)
    return ((if (mask and 1 != 0) bump(-center) else 0f) +
        (if (mask and 2 != 0) bump(center) else 0f)).coerceAtMost(1f)
}

internal fun advanceDoorProgress(previous: Float, nearby: Boolean, dt: Float): Float =
    if (nearby) (previous+dt*3.4f).coerceAtMost(1f) else (previous-dt*2.7f).coerceAtLeast(0f)

/** Rotate screen-space cardinal controls into world axes, keeping the build grid aligned. */
internal fun cameraRelativeStep(right: Float, back: Float, yaw: Float): Pair<Float, Float> {
    val r = Math.toRadians(yaw.toDouble())
    return round(right*cos(r)+back*sin(r)).toFloat() to round(-right*sin(r)+back*cos(r)).toFloat()
}

/** Exterior wall visible from the camera's side of a building. */
internal fun sectionFacing(normalX: Float, normalZ: Float, yaw: Float): Boolean {
    val r = Math.toRadians(yaw.toDouble())
    return normalX*sin(r)+normalZ*cos(r) > 0.25
}

/** One trunk-height swing: turn back, strike quickly across the body, recover. */
internal fun treeChopSweep(cycle: Float): Float {
    val c = cycle.coerceIn(0f,1f)
    fun eased(v: Float): Float { val x=v.coerceIn(0f,1f); return x*x*(3f-2f*x) }
    return when {
        c < 0.45f -> -25f + 78f*eased(c/0.45f)
        c < 0.65f -> 53f - 98f*eased((c-0.45f)/0.20f)
        else -> -45f + 20f*eased((c-0.65f)/0.35f)
    }
}

internal fun carriedActionAllowed(cart: Boolean, bucket: Boolean, action: String, zone: String): Boolean {
    if (cart && (zone != "garden" && zone != "barn" || action !in setOf("idle","walk","push_wheelbarrow","load_logs"))) return false
    if (bucket && action !in setOf("idle","walk","carry_water","draw_water","pour_water","fill_trough","fill_corner_bowl")) return false
    return true
}
