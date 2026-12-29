package com.example

import com.example.data.model.FarmSeason
import com.example.data.model.GardenDecor
import com.example.ui.farm3d.Farm3DEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Farm3DEnvironmentTest {

    @Test
    fun wetnessTargetsAndAsymmetricTransitionMatchWeather() {
        assertEquals(0.0f, Farm3DEnvironment.targetWetness("sunny", FarmSeason.SPRING), 1e-4f)
        assertEquals(0.0f, Farm3DEnvironment.targetWetness("snow", FarmSeason.WINTER), 1e-4f)
        assertEquals(0.65f, Farm3DEnvironment.targetWetness("rain", FarmSeason.SPRING), 1e-4f)
        assertEquals(0.90f, Farm3DEnvironment.targetWetness("heavy_rain", FarmSeason.AUTUMN), 1e-4f)
        assertEquals(1.0f, Farm3DEnvironment.targetWetness("storm", FarmSeason.SUMMER), 1e-4f)

        val soakedDelta = Farm3DEnvironment.stepWetness(0f, 1f, 0.05f)
        val driedDelta = 1f - Farm3DEnvironment.stepWetness(1f, 0f, 0.05f)
        assertTrue("Rain should soak faster than surfaces dry", soakedDelta > driedDelta)
        assertTrue(soakedDelta in 0f..1f && driedDelta in 0f..1f)
    }

    @Test
    fun windSwayMultiplierScalesWithWindSpeedAndStorms() {
        val calm = Farm3DEnvironment.windSwayMultiplier("sunny", 6f)
        val breezy = Farm3DEnvironment.windSwayMultiplier("windy", 24f)
        val storm = Farm3DEnvironment.windSwayMultiplier("storm", 40f)
        assertTrue("Breezy wind should exceed calm sway", breezy > calm)
        assertTrue("Storm wind should exceed breezy sway", storm > breezy)
        assertTrue("Wind multiplier must stay bounded", storm <= 2.45f && calm >= 0.75f)
    }

    @Test
    fun atmosphereColorsProvideSmoothGoldenHourAndStormFogTightening() {
        val day = Farm3DEnvironment.resolveAtmosphereColors(0.30f, false, "sunny", FarmSeason.SPRING)
        val duskPeak = Farm3DEnvironment.resolveAtmosphereColors(0.555f, false, "sunny", FarmSeason.SUMMER)
        val storm = Farm3DEnvironment.resolveAtmosphereColors(0.30f, false, "storm", FarmSeason.AUTUMN)
        val night = Farm3DEnvironment.resolveAtmosphereColors(0.80f, true, "sunny", FarmSeason.SPRING)

        assertTrue("Sunset peak should be warmer (more red relative to blue) than midday",
            (duskPeak.sun.r - duskPeak.sun.b) > (day.sun.r - day.sun.b))
        assertTrue("Storm fog should pull closer than clear sky", storm.fogEndScale < day.fogEndScale)
        assertTrue("Night sky should remain darker than day sky", night.sky.r < day.sky.r && night.sky.b < day.sky.b)
    }

    @Test
    fun exteriorLampPickerIncludesFairyLightsAndRespectsPriority() {
        assertNull(Farm3DEnvironment.pickExteriorLamp(emptyList()))
        val onlyFairy = listOf(GardenDecor(id = "f1", accessoryId = "fairy_lights"))
        val pickedFairy = Farm3DEnvironment.pickExteriorLamp(onlyFairy)
        assertNotNull(pickedFairy)
        assertEquals("fairy_lights", pickedFairy?.accessoryId)
        assertTrue(Farm3DEnvironment.lampEmitterHeight("fairy_lights") > 1.5f)

        val both = listOf(
            GardenDecor(id = "l1", accessoryId = "lantern"),
            GardenDecor(id = "p1", accessoryId = "lamp_post")
        )
        assertEquals("lamp_post", Farm3DEnvironment.pickExteriorLamp(both)?.accessoryId)
    }

    @Test
    fun hearthFlickerStaysOrganicAndBounded() {
        var minVal = Float.MAX_VALUE
        var maxVal = Float.MIN_VALUE
        for (i in 0..120) {
            val v = Farm3DEnvironment.hearthFlicker(i * 0.07f)
            assertTrue("Hearth flicker must stay in [0.76, 1.18], got $v", v in 0.76f..1.18f)
            if (v < minVal) minVal = v
            if (v > maxVal) maxVal = v
        }
        assertTrue("Hearth flicker should visibly vary over time", (maxVal - minVal) > 0.15f)
    }

    @Test
    fun exteriorLampStrengthRampsSmoothlyThroughDuskAndStorms() {
        val midday = Farm3DEnvironment.exteriorLampStrength(0.30f, false, "sunny", true, 1.0f)
        val dusk = Farm3DEnvironment.exteriorLampStrength(0.58f, false, "sunny", true, 1.0f)
        val storm = Farm3DEnvironment.exteriorLampStrength(0.30f, false, "storm", true, 1.0f)
        val night = Farm3DEnvironment.exteriorLampStrength(0.85f, true, "sunny", true, 1.0f)
        val fairyMin = (0..100).minOf {
            Farm3DEnvironment.exteriorLampStrength(0.85f, true, "sunny", true, it * 0.1f, isFairyLights = true)
        }
        val fairyMax = (0..100).maxOf {
            Farm3DEnvironment.exteriorLampStrength(0.85f, true, "sunny", true, it * 0.1f, isFairyLights = true)
        }

        assertEquals(0.0f, midday, 1e-4f)
        assertTrue("Lamps should smoothly glow at dusk", dusk > 0f && dusk < night)
        assertTrue("Lamps should glow softly during storms", storm > 0f && storm < night)
        assertEquals(2.15f, night, 1e-4f)
        assertTrue("Fairy lights should shimmer subtly at night", fairyMax > fairyMin && fairyMin > 1.7f)
    }

    @Test
    fun foliageBendRadiusOnlyTargetsLowSwayingPlantsWhenEnabled() {
        assertEquals(0f, Farm3DEnvironment.foliageBendRadius(0.6f, 0.06f, enableWindSway = false), 1e-4f)
        assertEquals(0f, Farm3DEnvironment.foliageBendRadius(0.8f, 0.0f, enableWindSway = true), 1e-4f)
        assertEquals(0f, Farm3DEnvironment.foliageBendRadius(5.2f, 0.055f, enableWindSway = true), 1e-4f)
        assertTrue(Farm3DEnvironment.foliageBendRadius(0.55f, 0.085f, enableWindSway = true) > 0.9f)
        assertTrue(Farm3DEnvironment.foliageBendRadius(1.9f, 0.048f, enableWindSway = true) > 0.9f)
    }

    @Test
    fun shadowProjectionTracksSunAndSoftensInStormsAndNight() {
        val midday = Farm3DEnvironment.resolveShadowProjection(0.15f, 0.92f, 0.25f, false, "sunny")
        val sunset = Farm3DEnvironment.resolveShadowProjection(-0.82f, 0.24f, 0.25f, false, "sunny")
        val storm = Farm3DEnvironment.resolveShadowProjection(-0.82f, 0.24f, 0.25f, false, "storm")
        val night = Farm3DEnvironment.resolveShadowProjection(0.4f, 0.5f, 0.4f, true, "sunny")

        assertTrue("Shadow should point opposite sun X at sunset", sunset.dirX > 0.8f)
        assertTrue("Sunset shadows should stretch longer than midday", sunset.stretch > midday.stretch + 0.4f)
        assertTrue("Storm shadows should be softer and shorter than sunny sunset",
            storm.alphaScale < sunset.alphaScale && storm.stretch < sunset.stretch)
        assertTrue("Night shadows should stay subtle", night.alphaScale < 0.5f && night.stretch < 0.25f)
    }
}
