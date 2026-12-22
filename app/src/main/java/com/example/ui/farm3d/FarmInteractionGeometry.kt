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
