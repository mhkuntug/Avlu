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
}
