package com.example.ui.farm3d

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin G4/G10 preparation helpers for deterministic sparse 3D grass/foliage scattering,
 * wind sway, and character-passing grass bend math. Ready to drive `.glb` nature assets once
 * G4 models are registered in [Farm3DModelCatalog].
 */
object Farm3DFoliagePrep {

    data class FoliageInstance(
        val x: Float,
        val z: Float,
        val yawDeg: Float,
        val scale: Float,
        val variantIndex: Int,
        val phaseOffset: Float
    )

    data class GrassDisplacement(
        val offsetX: Float,
        val offsetZ: Float,
        val heightDrop: Float
    )

    /**
     * Generates deterministic jittered sparse nature/grass placements inside `[minX..maxX, minZ..maxZ]`,
     * skipping any point falling inside [exclusions] (plus [exclusionPadding]) and scaling density
     * cleanly by [densityScale] (from [Farm3DQualityProfile.foliageDensityScale]).
     */
    fun scatterSparseFoliage(
        minX: Float,
        maxX: Float,
        minZ: Float,
        maxZ: Float,
        baseSpacingMeters: Float,
        densityScale: Float,
        variantCount: Int,
        exclusions: List<Farm3DWorld.WallBox> = emptyList(),
        exclusionPadding: Float = 0.25f,
        maxCount: Int = 240,
        seed: Int = 42
    ): List<FoliageInstance> {
        if (baseSpacingMeters <= 0.1f || densityScale <= 0f || variantCount <= 0 || maxCount <= 0) {
            return emptyList()
        }
        val clampedDensity = densityScale.coerceIn(0.1f, 1.5f)
        val effStep = baseSpacingMeters / sqrt(clampedDensity)
        val result = ArrayList<FoliageInstance>(minOf(maxCount, 128))
        var row = 0
        var z = minZ + effStep * 0.5f
        while (z < maxZ && result.size < maxCount) {
            var col = 0
            var x = minX + effStep * 0.5f
            while (x < maxX && result.size < maxCount) {
                val h1 = hashUnit(col, row, seed)
                val h2 = hashUnit(col + 37, row + 17, seed + 13)
                val h3 = hashUnit(col + 91, row + 53, seed + 29)
                val px = (x + (h1 - 0.5f) * effStep * 0.68f).coerceIn(minX, maxX)
                val pz = (z + (h2 - 0.5f) * effStep * 0.68f).coerceIn(minZ, maxZ)

                val blocked = exclusions.any { box ->
                    px >= box.minX - exclusionPadding && px <= box.maxX + exclusionPadding &&
                        pz >= box.minZ - exclusionPadding && pz <= box.maxZ + exclusionPadding
                }
                if (!blocked) {
                    val yawDeg = h3 * 360f
                    val scale = 0.78f + hashUnit(col + 13, row + 71, seed + 41) * 0.44f
                    val variant = (h1 * variantCount).toInt().coerceIn(0, variantCount - 1)
                    val phase = h2 * (PI.toFloat() * 2f)
                    result.add(FoliageInstance(px, pz, yawDeg, scale, variant, phase))
                }
                col++
                x += effStep
            }
            row++
            z += effStep
        }
        return result
    }

    /**
     * Computes combined wind sway + soft character push-aside displacement for a grass tuft or
     * small bush tip at ([grassX], [grassZ]).
     */
    fun computeGrassBendAndSway(
        grassX: Float,
        grassZ: Float,
        phaseOffset: Float,
        animTimeSec: Float,
        windStrength: Float,
        windDirX: Float,
        windDirZ: Float,
        actorPositions: List<Farm3DWorld.Point2D> = emptyList(),
        bendRadiusMeters: Float = 0.72f,
        maxBendMeters: Float = 0.24f
    ): GrassDisplacement {
        val dirLen = hypot(windDirX, windDirZ).coerceAtLeast(1e-4f)
        val wx = windDirX / dirLen
        val wz = windDirZ / dirLen
        val swayAmp = windStrength.coerceIn(0f, 1.5f) * 0.08f
        val gust = 0.65f + 0.35f * sin(animTimeSec * 0.75f + grassX * 0.22f + grassZ * 0.19f)
        val wave = sin(animTimeSec * 2.1f + phaseOffset + (grassX * wx + grassZ * wz) * 0.85f) * swayAmp * gust

        var ox = wx * wave
        var oz = wz * wave
        for (actor in actorPositions) {
            val dx = grassX - actor.x
            val dz = grassZ - actor.z
            val d = hypot(dx, dz)
            if (d < bendRadiusMeters) {
                val falloff = 1f - (d / bendRadiusMeters)
                val push = falloff * falloff * maxBendMeters
                val nx: Float
                val nz: Float
                if (d > 1e-4f) {
                    nx = dx / d
                    nz = dz / d
                } else {
                    nx = cos(phaseOffset)
                    nz = sin(phaseOffset)
                }
                ox += nx * push
                oz += nz * push
            }
        }
        val horiz = hypot(ox, oz)
        val clampedScale = if (horiz > maxBendMeters * 1.25f) (maxBendMeters * 1.25f) / horiz else 1f
        val fx = ox * clampedScale
        val fz = oz * clampedScale
        val drop = (hypot(fx, fz) * 0.38f).coerceIn(0f, maxBendMeters * 0.65f)
        return GrassDisplacement(fx, fz, drop)
    }

    private fun hashUnit(x: Int, y: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 2147483647
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return ((h and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()).coerceIn(0f, 0.999999f)
    }
}
