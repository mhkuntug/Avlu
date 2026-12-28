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
    val fogStart: Float,
    val fogEnd: Float,
    val enableWindSway: Boolean,
    val maxPointLights: Int
) {
    fun targetFps(isActive: Boolean): Int = if (isActive) targetActiveFps else targetIdleFps

    companion object {
        private const val MIB = 1024 * 1024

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
                    fogStart = 29f,
                    fogEnd = 64f,
                    enableWindSway = true,
                    maxPointLights = 3
                )
            }
        }
    }
}
