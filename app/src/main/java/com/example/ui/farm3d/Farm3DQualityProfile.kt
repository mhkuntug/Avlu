package com.example.ui.farm3d

import com.example.data.model.GraphicsQuality

/**
 * Centralized G13 graphics quality preset driving frame pacing, shader complexity,
 * glTF memory budgets, distance culling, and upcoming G4/G9/G10 foliage/lighting toggles.
 */
data class Farm3DQualityProfile(
    val quality: GraphicsQuality,
    val targetActiveFps: Int,
    val targetIdleFps: Int,
    val useFastShader: Boolean,
    val gltfCpuBudgetBytes: Int,
    val gltfGpuBudgetBytes: Int,
    val foliageDensityScale: Float,
    val maxDrawDistanceMeters: Float,
    val actorCullDistanceMeters: Float,
    val fogStart: Float,
    val fogEnd: Float,
    val enableWindSway: Boolean,
    val maxPointLights: Int
) {
    fun targetFps(isActive: Boolean): Int = if (isActive) targetActiveFps else targetIdleFps

    /**
     * Applies an optional user-selected FPS cap (`30` or `60`; `0` keeps the profile default).
     */
    fun effectiveTargetFps(isActive: Boolean, userFpsCap: Int = 0): Int {
        val base = targetFps(isActive)
        return when (userFpsCap) {
            30 -> minOf(base, 30)
            60 -> if (isActive) 60 else minOf(base, 60)
            else -> base
        }
    }

    companion object {
        private const val MIB = 1024 * 1024
        val SUPPORTED_FPS_CAPS = listOf(0, 30, 60)

        fun normalizeFpsCap(raw: Int): Int = if (raw == 30 || raw == 60) raw else 0

        fun shouldCullActor(
            actorX: Float,
            actorZ: Float,
            cameraX: Float,
            cameraZ: Float,
            maxDistanceMeters: Float
        ): Boolean {
            if (maxDistanceMeters <= 0f) return false
            val dx = actorX - cameraX
            val dz = actorZ - cameraZ
            return dx * dx + dz * dz > maxDistanceMeters * maxDistanceMeters
        }

        fun forQuality(
            quality: GraphicsQuality,
            isSoftwareGl: Boolean = false
        ): Farm3DQualityProfile = when (quality) {
            GraphicsQuality.LOW -> Farm3DQualityProfile(
                quality = quality,
                targetActiveFps = 30,
                targetIdleFps = 20,
                useFastShader = true,
                gltfCpuBudgetBytes = 16 * MIB,
                gltfGpuBudgetBytes = 20 * MIB,
                foliageDensityScale = 0.35f,
                maxDrawDistanceMeters = 32f,
                actorCullDistanceMeters = 20f,
                fogStart = 24f,
                fogEnd = 54f,
                enableWindSway = false,
                maxPointLights = 2
            )
            GraphicsQuality.BALANCED -> Farm3DQualityProfile(
                quality = quality,
                targetActiveFps = 60,
                targetIdleFps = 30,
                useFastShader = isSoftwareGl,
                gltfCpuBudgetBytes = 32 * MIB,
                gltfGpuBudgetBytes = 36 * MIB,
                foliageDensityScale = 0.70f,
                maxDrawDistanceMeters = 42f,
                actorCullDistanceMeters = 30f,
                fogStart = 29f,
                fogEnd = 64f,
                enableWindSway = !isSoftwareGl,
                maxPointLights = 3
            )
            GraphicsQuality.HIGH -> Farm3DQualityProfile(
                quality = quality,
                targetActiveFps = 60,
                targetIdleFps = 60,
                useFastShader = false,
                gltfCpuBudgetBytes = 48 * MIB,
                gltfGpuBudgetBytes = 56 * MIB,
                foliageDensityScale = 1.0f,
                maxDrawDistanceMeters = 56f,
                actorCullDistanceMeters = 48f,
                fogStart = 32f,
                fogEnd = 70f,
                enableWindSway = true,
                maxPointLights = 3
            )
            GraphicsQuality.AUTO -> if (isSoftwareGl) {
                forQuality(GraphicsQuality.LOW, isSoftwareGl = true).copy(quality = GraphicsQuality.AUTO)
            } else {
                Farm3DQualityProfile(
                    quality = quality,
                    targetActiveFps = 60,
                    targetIdleFps = 30,
                    useFastShader = false,
                    gltfCpuBudgetBytes = 32 * MIB,
                    gltfGpuBudgetBytes = 36 * MIB,
                    foliageDensityScale = 0.80f,
                    maxDrawDistanceMeters = 44f,
                    actorCullDistanceMeters = 32f,
                    fogStart = 29f,
                    fogEnd = 64f,
                    enableWindSway = true,
                    maxPointLights = 3
                )
            }
        }
    }
}

/**
 * Snapshot of real renderer/cache metrics for G13 diagnostics inside GraphicsQualityDialog.
 */
data class Farm3DRenderStats(
    val measuredFps: Int = 0,
    val targetFps: Int = 0,
    val isSoftwareGl: Boolean = false,
    val cachedModelCount: Int = 0,
    val cachedCpuBytes: Int = 0,
    val gpuUploadedCount: Int = 0,
    val gpuBytes: Int = 0,
    val activeSkinnedActors: Int = 0,
    val culledActors: Int = 0
)

