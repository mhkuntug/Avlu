package com.example.ui.farm3d

import com.example.data.model.FarmSeason
import com.example.data.model.GardenDecor
import kotlin.math.abs

/**
 * Pure-Kotlin G9/G10 atmosphere, lighting, rain-wetness, and wind calculations
 * shared by [Farm3DRenderer] and JVM unit tests (no Android/EGL dependency).
 */
object Farm3DEnvironment {

    data class LightRgb(val r: Float, val g: Float, val b: Float)

    data class AtmosphereColors(
        val sky: LightRgb,
        val sun: LightRgb,
        val fogStartScale: Float,
        val fogEndScale: Float
    )

    data class ShadowProjection(
        val dirX: Float,
        val dirZ: Float,
        val stretch: Float,
        val shiftFactor: Float,
        val alphaScale: Float,
        val tint: LightRgb
    )

    private val RAIN_WEATHER_IDS = setOf("rain", "heavy_rain", "storm")
    private val EXTERIOR_LAMP_PRIORITY = listOf(
        "lamp_post",
        "fairy_lights",
        "lantern",
        "fence_lamp",
        "gazebo"
    )

    fun isRainWeather(weatherId: String): Boolean = weatherId in RAIN_WEATHER_IDS

    fun targetWetness(weatherId: String, season: FarmSeason): Float = when (weatherId) {
        "storm" -> 1.0f
        "heavy_rain" -> 0.90f
        "rain" -> 0.65f
        "snow" -> 0.0f
        else -> if (season == FarmSeason.AUTUMN && weatherId == "cloudy") 0.14f else 0.0f
    }

    /**
     * Smooth exponential transition: surfaces soak faster during rain than they dry afterward.
     */
    fun stepWetness(current: Float, target: Float, dt: Float): Float {
        val safeDt = dt.coerceIn(0f, 0.25f)
        val rate = if (target > current) 0.14f else 0.045f
        val alpha = (safeDt * rate * 6f).coerceIn(0f, 1f)
        return (current + (target - current) * alpha).coerceIn(0f, 1f)
    }

    /**
     * Scales external GLB vertex wind sway so trees, bushes, grass, and crops
     * sway gently on calm days and visibly rustle during windy or stormy weather.
     */
    fun windSwayMultiplier(weatherId: String, windSpeedKmh: Float): Float {
        val speedFactor = (windSpeedKmh / 14f).coerceIn(0.65f, 2.25f)
        val weatherBoost = when (weatherId) {
            "storm" -> 1.45f
            "heavy_rain" -> 1.25f
            "windy" -> 1.35f
            "rain", "snow" -> 1.12f
            else -> 1.0f
        }
        return (speedFactor * weatherBoost).coerceIn(0.75f, 2.45f)
    }

    /**
     * Computes sky, sun, and fog-distance multipliers with smooth dawn/dusk golden-hour
     * warmth and subtle seasonal tinting while preserving existing day/night phases.
     */
    fun resolveAtmosphereColors(
        progress: Float,
        isNight: Boolean,
        weatherId: String,
        season: FarmSeason
    ): AtmosphereColors {
        val p = progress.coerceIn(0f, 1f)
        val sky = when {
            isNight -> LightRgb(0.09f, 0.13f, 0.24f)
            weatherId == "storm" -> LightRgb(0.29f, 0.35f, 0.44f)
            weatherId == "heavy_rain" -> LightRgb(0.40f, 0.48f, 0.57f)
            weatherId == "rain" -> LightRgb(0.51f, 0.60f, 0.69f)
            weatherId == "windy" -> LightRgb(0.64f, 0.75f, 0.84f)
            weatherId == "snow" -> LightRgb(0.82f, 0.88f, 0.94f)
            weatherId == "cloudy" -> LightRgb(0.72f, 0.79f, 0.85f)
            p in 0.48f..0.63f -> {
                val t = smoothPeak((p - 0.48f) / 0.15f)
                lerpRgb(LightRgb(0.80f, 0.80f, 0.86f), LightRgb(0.96f, 0.70f, 0.50f), t)
            }
            p < 0.14f -> {
                val t = 1f - (p / 0.14f)
                lerpRgb(LightRgb(0.68f, 0.87f, 0.97f), LightRgb(0.93f, 0.75f, 0.63f), t * 0.85f)
            }
            else -> when (season) {
                FarmSeason.AUTUMN -> LightRgb(0.74f, 0.83f, 0.90f)
                FarmSeason.WINTER -> LightRgb(0.75f, 0.86f, 0.95f)
                else -> LightRgb(0.68f, 0.87f, 0.97f)
            }
        }

        val sun = when {
            isNight -> LightRgb(0.48f, 0.58f, 0.82f)
            weatherId in RAIN_WEATHER_IDS -> LightRgb(0.64f, 0.70f, 0.78f)
            p in 0.48f..0.63f -> {
                val t = smoothPeak((p - 0.48f) / 0.15f)
                lerpRgb(LightRgb(1.0f, 0.94f, 0.84f), LightRgb(1.0f, 0.74f, 0.48f), t)
            }
            p < 0.14f -> {
                val t = 1f - (p / 0.14f)
                lerpRgb(LightRgb(1.0f, 0.96f, 0.88f), LightRgb(1.0f, 0.84f, 0.66f), t * 0.75f)
            }
            else -> when (season) {
                FarmSeason.AUTUMN -> LightRgb(1.0f, 0.92f, 0.80f)
                FarmSeason.WINTER -> LightRgb(0.94f, 0.96f, 1.0f)
                else -> LightRgb(1.0f, 0.96f, 0.88f)
            }
        }

        val (fogStartScale, fogEndScale) = when (weatherId) {
            "storm" -> 0.70f to 0.76f
            "heavy_rain" -> 0.78f to 0.82f
            "rain", "snow" -> 0.86f to 0.88f
            "cloudy" -> 0.93f to 0.95f
            else -> 1.0f to 1.0f
        }
        return AtmosphereColors(sky = sky, sun = sun, fogStartScale = fogStartScale, fogEndScale = fogEndScale)
    }

    /**
     * Picks the primary exterior light-emitting decor item, now including `fairy_lights`.
     */
    fun pickExteriorLamp(decorItems: List<GardenDecor>): GardenDecor? {
        for (id in EXTERIOR_LAMP_PRIORITY) {
            val match = decorItems.firstOrNull { it.accessoryId == id }
            if (match != null) return match
        }
        return null
    }

    fun lampEmitterHeight(accessoryId: String?): Float = when (accessoryId) {
        "lamp_post" -> 2.35f
        "fairy_lights" -> 1.95f
        "gazebo" -> 2.10f
        "fence_lamp" -> 1.15f
        "lantern" -> 0.72f
        else -> 1.80f
    }

    /**
     * Multi-harmonic warm flicker for the fireplace/hearth (bounded safely in [0.76, 1.18]).
     */
    fun hearthFlicker(timeSec: Float): Float {
        val wave = 0.56f * kotlin.math.sin(timeSec * 8.7f) +
            0.29f * kotlin.math.sin(timeSec * 15.3f + 1.4f) +
            0.15f * kotlin.math.sin(timeSec * 23.1f + 2.8f)
        return (0.97f + 0.17f * wave).coerceIn(0.76f, 1.18f)
    }

    /**
     * Smoothly ramps exterior garden lamps through sunset, twilight, storms, and night
     * instead of snapping abruptly from 0 to full brightness.
     */
    fun exteriorLampStrength(
        progress: Float,
        isNight: Boolean,
        weatherId: String,
        hasCustomLamp: Boolean,
        animTime: Float,
        isFairyLights: Boolean = false
    ): Float {
        val base = if (hasCustomLamp) 2.15f else 1.55f
        val p = progress.coerceIn(0f, 1f)
        val factor = when {
            isNight -> 1.0f
            p in 0.52f..0.64f -> smoothstep01((p - 0.52f) / 0.12f) * 0.92f
            p in 0.0f..0.11f -> (1.0f - smoothstep01(p / 0.11f)) * 0.72f
            weatherId == "storm" -> 0.65f
            weatherId == "heavy_rain" -> 0.40f
            else -> 0.0f
        }
        if (factor <= 0.001f) return 0.0f
        val shimmer = if (isFairyLights) {
            0.91f + 0.09f * kotlin.math.sin(animTime * 2.8f) * kotlin.math.cos(animTime * 1.15f)
        } else {
            1.0f
        }
        return (base * factor * shimmer).coerceAtLeast(0f)
    }

    /**
     * Radius (meters) within which the player gently parts low external GLB foliage
     * (grass tufts, wildflowers, bushes, crops). Tall trees and static props return 0.
     */
    fun foliageBendRadius(
        heightMeters: Float,
        windSwayStrength: Float,
        enableWindSway: Boolean
    ): Float {
        if (!enableWindSway || windSwayStrength <= 0.001f) return 0f
        return if (heightMeters <= 2.35f) 1.15f else 0f
    }

    /**
     * Projects ground contact shadows softly opposite the active sun/moon direction,
     * lengthening them at dawn/dusk and softening them during storms or night.
     */
    fun resolveShadowProjection(
        sunX: Float,
        sunY: Float,
        sunZ: Float,
        isNight: Boolean,
        weatherId: String
    ): ShadowProjection {
        val horizLen = kotlin.math.sqrt(sunX * sunX + sunZ * sunZ)
        val dirX = if (horizLen > 0.001f) -sunX / horizLen else 0.7071f
        val dirZ = if (horizLen > 0.001f) -sunZ / horizLen else 0.7071f
        val clampedY = sunY.coerceIn(0.18f, 1.0f)
        val elevationStretch = ((0.85f - clampedY) / 0.67f).coerceIn(0f, 1f) * 0.95f
        val weatherStretchScale = when (weatherId) {
            "storm", "heavy_rain" -> 0.25f
            "rain", "snow", "cloudy" -> 0.45f
            else -> 1.0f
        }
        val stretch = if (isNight) 0.18f else elevationStretch * weatherStretchScale
        val alphaScale = when {
            isNight -> 0.42f
            weatherId == "storm" -> 0.40f
            weatherId == "heavy_rain" -> 0.50f
            weatherId == "rain" || weatherId == "snow" || weatherId == "cloudy" -> 0.64f
            else -> 1.0f
        }
        val tint = when {
            isNight -> LightRgb(0.05f, 0.07f, 0.14f)
            clampedY < 0.42f -> LightRgb(0.11f, 0.09f, 0.14f)
            else -> LightRgb(0.08f, 0.11f, 0.16f)
        }
        return ShadowProjection(
            dirX = dirX,
            dirZ = dirZ,
            stretch = stretch,
            shiftFactor = 0.42f * stretch.coerceIn(0f, 1.15f),
            alphaScale = alphaScale,
            tint = tint
        )
    }

    private fun smoothstep01(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    private fun smoothPeak(x: Float): Float {
        val t = (1f - abs(x.coerceIn(0f, 1f) * 2f - 1f)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun lerpRgb(a: LightRgb, b: LightRgb, t: Float): LightRgb {
        val c = t.coerceIn(0f, 1f)
        return LightRgb(
            r = a.r + (b.r - a.r) * c,
            g = a.g + (b.g - a.g) * c,
            b = a.b + (b.b - a.b) * c
        )
    }
}
