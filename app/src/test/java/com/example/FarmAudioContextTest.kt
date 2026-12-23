package com.example

import com.example.ui.farm3d.*
import org.junit.Assert.*
import org.junit.Test

class FarmAudioContextTest {
    @Test fun indoorSurfacesTakePriorityOverRainAndSnow() {
        assertEquals(FarmSoundSurface.CARPET,soundSurface("oak",true,false,1f,true))
        assertEquals(FarmSoundSurface.WOOD,soundSurface("walnut_floor",false,false,1f,true))
        assertEquals(FarmSoundSurface.STONE,soundSurface("bath_tile",false,false,1f,true))
        assertEquals(FarmSoundSurface.STONE,soundSurface("concrete",false,false,0f,true))
    }
    @Test fun outdoorTerrainFollowsWeatherAndStonePaths() {
        assertEquals(FarmSoundSurface.WET,soundSurface(null,false,false,0f,true))
        assertEquals(FarmSoundSurface.DIRT,soundSurface(null,false,false,0f,false))
        assertEquals(FarmSoundSurface.STONE,soundSurface(null,false,true,0f,true))
        assertEquals(FarmSoundSurface.SNOW,soundSurface(null,false,false,.6f,false))
        assertEquals(FarmSoundSurface.SNOW,soundSurface(null,false,true,.9f,false))
    }
    @Test fun shelterAndWeatherChangeAmbience() {
        assertEquals("amb_indoor_rain",ambientClip("rain",false,true,false,5f,false))
        assertEquals("amb_rain",ambientClip("rain",false,false,true,5f,false))
        assertEquals("amb_indoor_storm",ambientClip("storm",true,true,false,40f,false))
        assertEquals("amb_night",ambientClip("sunny",true,false,false,5f,false))
        assertEquals("amb_breeze",ambientClip("snow",true,false,false,5f,true))
    }

    @Test fun barnRoofRainAndIndoorBedsUseFullShelteredVolume() {
        assertEquals(0.32f, ambientClipVolume("amb_roof_rain", sheltered = true), 0.001f)
        assertEquals(0.32f, ambientClipVolume("amb_indoor_rain", sheltered = true), 0.001f)
        assertEquals(0.32f, ambientClipVolume("amb_indoor_storm", sheltered = true), 0.001f)
        assertEquals(0.10f, ambientClipVolume("amb_day", sheltered = true), 0.001f)
        assertEquals(0.34f, ambientClipVolume("amb_rain", sheltered = false), 0.001f)
    }

    @Test fun thunderSelectionAndStoveBoilArbitrationStayAccurate() {
        assertEquals(listOf("thunder_near", "thunder"), thunderClipCandidates("storm"))
        assertEquals(listOf("thunder_far"), thunderClipCandidates("rain"))
        assertTrue(thunderClipCandidates("sunny").isEmpty())

        assertTrue(shouldPlayActivityBoil("cook", stoveAudible = false))
        assertTrue(shouldPlayActivityBoil("prep_pot", stoveAudible = false))
        assertFalse(shouldPlayActivityBoil("cook", stoveAudible = true))
        assertFalse(shouldPlayActivityBoil("prep_pot", stoveAudible = true))
        assertFalse(shouldPlayActivityBoil("prep_chop", stoveAudible = false))

        assertTrue(shouldPlayDistantDogs("sunny", sheltered = false, forest = false, wind = 10f))
        assertFalse(shouldPlayDistantDogs("rain", sheltered = false, forest = false, wind = 10f))
        assertFalse(shouldPlayDistantDogs("sunny", sheltered = true, forest = false, wind = 10f))
        assertFalse(shouldPlayDistantDogs("sunny", sheltered = false, forest = true, wind = 10f))
        assertFalse(shouldPlayDistantDogs("sunny", sheltered = false, forest = false, wind = 40f))
    }
}

