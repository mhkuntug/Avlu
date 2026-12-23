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
}
