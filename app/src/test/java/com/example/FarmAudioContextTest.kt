package com.example

import com.example.data.model.isFertilized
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
        assertEquals("amb_light_rain",ambientClip("rain",false,false,false,5f,false))
        assertEquals("amb_indoor_rain",ambientClip("rain",false,true,false,5f,false))
        assertEquals("amb_rain",ambientClip("rain",false,false,true,5f,false))
        assertEquals("amb_rain",ambientClip("heavy_rain",false,false,false,5f,false))
        assertEquals("amb_indoor_rain",ambientClip("heavy_rain",false,true,false,5f,false))
        assertEquals("amb_wind",ambientClip("windy",false,false,false,32f,false))
        assertEquals("amb_indoor_wind",ambientClip("windy",false,true,false,32f,false))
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

    @Test fun windLayersOverPrecipitationAndFootstepsAreSoftened() {
        val (noneKey, noneVol) = windOverlayBed("heavy_rain", sheltered = false, windSpeedKmh = 18f)
        assertEquals("", noneKey)
        assertEquals(0f, noneVol, 0.001f)

        val (outKey, outVol) = windOverlayBed("heavy_rain", sheltered = false, windSpeedKmh = 36f)
        assertEquals("amb_wind", outKey)
        assertTrue(outVol > 0f)

        val (inKey, inVol) = windOverlayBed("storm", sheltered = true, windSpeedKmh = 42f)
        assertEquals("amb_indoor_wind", inKey)
        assertTrue(inVol > 0f && inVol < outVol + 0.05f)

        val (dryKey, _) = windOverlayBed("windy", sheltered = false, windSpeedKmh = 38f)
        assertEquals("", dryKey)

        assertEquals(0.43f, footstepVolume(wheelbarrow = false), 0.001f)
        assertEquals(0.36f, footstepVolume(wheelbarrow = true), 0.001f)
    }

    @Test fun thunderSelectionAndStoveBoilArbitrationStayAccurate() {
        assertEquals(listOf("thunder_near", "thunder", "thunder_far"), thunderClipCandidates("storm"))
        assertTrue(thunderClipCandidates("heavy_rain").isEmpty())
        assertTrue(thunderClipCandidates("rain").isEmpty())
        assertTrue(thunderClipCandidates("windy").isEmpty())
        assertTrue(thunderClipCandidates("sunny").isEmpty())

        assertTrue(shouldPlayActivityBoil("cook", stoveAudible = false))
        assertTrue(shouldPlayActivityBoil("prep_pot", stoveAudible = false))
        assertFalse(shouldPlayActivityBoil("cook", stoveAudible = true))
        assertFalse(shouldPlayActivityBoil("prep_pot", stoveAudible = true))
        assertFalse(shouldPlayActivityBoil("prep_chop", stoveAudible = false))

        assertTrue(shouldPlayDistantDogs("sunny", sheltered = false, forest = false, wind = 10f))
        assertFalse(shouldPlayDistantDogs("rain", sheltered = false, forest = false, wind = 10f))
        assertFalse(shouldPlayDistantDogs("heavy_rain", sheltered = false, forest = false, wind = 10f))
        assertFalse(shouldPlayDistantDogs("windy", sheltered = false, forest = false, wind = 32f))
        assertFalse(shouldPlayDistantDogs("sunny", sheltered = true, forest = false, wind = 10f))
        assertFalse(shouldPlayDistantDogs("sunny", sheltered = false, forest = true, wind = 10f))
        assertFalse(shouldPlayDistantDogs("sunny", sheltered = false, forest = false, wind = 30f))
    }

    @Test fun grassAndAutumnLeafFootstepsRespectLawnAndSeason() {
        assertEquals(
            FarmSoundSurface.GRASS,
            soundSurface(null, false, false, 0f, false, isLawn = true, season = com.example.data.model.FarmSeason.SPRING)
        )
        assertEquals(
            FarmSoundSurface.LEAVES,
            soundSurface(null, false, false, 0f, false, isLawn = true, season = com.example.data.model.FarmSeason.AUTUMN)
        )
        assertEquals(
            FarmSoundSurface.DIRT,
            soundSurface(null, false, false, 0f, false, isLawn = false, season = com.example.data.model.FarmSeason.AUTUMN)
        )
    }

    @Test fun petMappingsAndProximityLoopTargetsWorkAsExpected() {
        assertEquals("pet_cat", petVoiceClip("cat"))
        assertEquals("pet_dog", petVoiceClip("dog"))
        assertEquals("pet_horse", petVoiceClip("horse"))
        assertEquals("pet_sheep", petVoiceClip("sheep"))
        assertEquals("pet_chicken", petVoiceClip("chicken"))
        assertEquals("pet_cat_purr", petSoftLoopClip("cat"))
        assertEquals("pet_dog_pant", petSoftLoopClip("dog"))
        assertEquals("pet_horse_breath", petSoftLoopClip("horse"))
        assertEquals("", petSoftLoopClip("sheep"))

        assertTrue(proximityGain(1f, 8f, 0.28f) > proximityGain(5f, 8f, 0.28f))
        assertEquals(0f, proximityGain(9f, 8f, 0.28f), 0.0001f)

        val fpDecor = com.example.data.model.GardenDecor(id = "fp", accessoryId = "fireplace", posX = 0.5, posY = 0.5)
        val tvDecor = com.example.data.model.GardenDecor(id = "tv", accessoryId = "tv_stand", posX = 0.5, posY = 0.5)
        val spDecor = com.example.data.model.GardenDecor(id = "sp", accessoryId = "sprinkler", posX = 0.5, posY = 0.5)
        val tubDecor = com.example.data.model.GardenDecor(id = "tub", accessoryId = "bathtub", posX = 0.5, posY = 0.5)
        val px = Farm3DWorld.normToWorldX(0.5)
        val pz = Farm3DWorld.normToWorldZ(0.5)

        val baseState = Farm3DSceneState(
            selfUid = "me",
            decorItems = listOf(fpDecor, tvDecor, spDecor, tubDecor),
            fireplaceWoodLevel = 2,
            tvOn = true,
            selfAction = "cozy_tv",
            isPushingWheelbarrow = true,
            carriedLogsCount = 0,
            hasWaterBucket = true,
            ridingHorsePetId = "h1"
        )
        val loopsEmpty = computeLoopTargets(baseState, px, pz, moving = true, inHouse = true)
        assertTrue(loopsEmpty.containsKey("loop_fireplace"))
        assertTrue(loopsEmpty.containsKey("loop_tv"))
        assertTrue(loopsEmpty.containsKey("loop_sprinkler"))
        assertTrue(loopsEmpty.containsKey("loop_cart_empty"))
        assertFalse(loopsEmpty.containsKey("loop_cart_heavy"))
        assertTrue(loopsEmpty.containsKey("loop_water_slosh"))
        assertTrue(loopsEmpty.containsKey("loop_horse_walk"))
        assertFalse(loopsEmpty.containsKey("loop_bath_water"))

        val loopsHeavyBath = computeLoopTargets(
            baseState.copy(carriedLogsCount = 3, selfAction = "bath", fireplaceWoodLevel = 0, tvOn = false, sprinklerOffIds = setOf("sp")),
            px, pz, moving = true, inHouse = true
        )
        assertFalse(loopsHeavyBath.containsKey("loop_fireplace"))
        assertFalse(loopsHeavyBath.containsKey("loop_tv"))
        assertFalse(loopsHeavyBath.containsKey("loop_sprinkler"))
        assertTrue(loopsHeavyBath.containsKey("loop_bath_water"))
        assertTrue(loopsHeavyBath.containsKey("loop_cart_heavy"))
        assertFalse(loopsHeavyBath.containsKey("loop_cart_empty"))
    }

    @Test fun beeBuzzAndFertilizerMechanicsWorkAsExpected() {
        assertTrue(
            shouldPlayBeeBuzz(
                com.example.data.model.FarmSeason.SPRING,
                "sunny", sheltered = false, isNight = false, wind = 8f
            )
        )
        assertTrue(
            shouldPlayBeeBuzz(
                com.example.data.model.FarmSeason.SUMMER,
                "cloudy", sheltered = false, isNight = false, wind = 14f
            )
        )
        assertFalse(
            shouldPlayBeeBuzz(
                com.example.data.model.FarmSeason.AUTUMN,
                "sunny", sheltered = false, isNight = false, wind = 8f
            )
        )
        assertFalse(
            shouldPlayBeeBuzz(
                com.example.data.model.FarmSeason.WINTER,
                "sunny", sheltered = false, isNight = false, wind = 8f
            )
        )
        assertFalse(
            shouldPlayBeeBuzz(
                com.example.data.model.FarmSeason.SUMMER,
                "sunny", sheltered = true, isNight = false, wind = 8f
            )
        )
        assertFalse(
            shouldPlayBeeBuzz(
                com.example.data.model.FarmSeason.SUMMER,
                "sunny", sheltered = false, isNight = true, wind = 8f
            )
        )
        assertFalse(
            shouldPlayBeeBuzz(
                com.example.data.model.FarmSeason.SPRING,
                "rain", sheltered = false, isNight = false, wind = 8f
            )
        )
        assertFalse(
            shouldPlayBeeBuzz(
                com.example.data.model.FarmSeason.SUMMER,
                "windy", sheltered = false, isNight = false, wind = 32f
            )
        )

        val nowMs = 1_750_000_000_000L
        val thirtyHoursAgo = com.google.firebase.Timestamp(java.util.Date(nowMs - 30L * 60L * 60L * 1000L))
        val plainPlot = com.example.data.model.GardenPlot(
            slotIndex = 0L, soilState = "tilled", species = "tomato", stage = 1L,
            hydration = 80L, lastWateredAt = thirtyHoursAgo
        )
        val fertilizedPlot = plainPlot.copy(
            soilState = "fertile",
            fertilizedAt = com.google.firebase.Timestamp(java.util.Date(nowMs - 2L * 60L * 60L * 1000L))
        )
        assertTrue(fertilizedPlot.isFertilized(nowMs))
        assertFalse(plainPlot.isFertilized(nowMs))
        assertEquals(
            com.example.data.model.CropHealthState.PAUSED,
            com.example.data.model.GardenClockEngine.evaluatePlotHealth(plainPlot, nowMs).state
        )
        assertEquals(
            com.example.data.model.CropHealthState.FRESH,
            com.example.data.model.GardenClockEngine.evaluatePlotHealth(fertilizedPlot, nowMs).state
        )
    }

    @Test fun televisionOnlyPlaysWhenWatchedOrRemoteHeldDuringTreats() {
        assertTrue(hasActiveTvAudio("cozy_tv", "me", ""))
        assertTrue(hasActiveTvAudio("watch_tv", "me", ""))
        assertFalse(hasActiveTvAudio("sip_tea", "me", ""))
        assertFalse(hasActiveTvAudio("eat_popcorn", "me", "other"))
        assertTrue(hasActiveTvAudio("sip_eat_combo", "me", "me"))
        assertTrue(hasActiveTvAudio("pull_blanket", "me", "me"))
        assertFalse(hasActiveTvAudio("idle", "me", "me"))
        assertFalse(hasActiveTvAudio("sip_tea", "", ""))
    }

    @Test fun animalAndBeeIntervalsRespectDawnAndFlowers() {
        assertTrue(roosterIntervalMs(true).last < roosterIntervalMs(false).first)
        assertTrue(beeIntervalMs(true).last < beeIntervalMs(false).first)
        assertTrue(beeIntervalMs(false).first > 0L)
        val state = Farm3DSceneState()
        assertFalse(hasNearbyFlowers(state, 0f, 0f))
        val flower = com.example.data.model.GardenDecor(accessoryId = "blossom_bush", posX = 0.5, posY = 0.5)
        val px = Farm3DWorld.normToWorldX(0.5)
        val pz = Farm3DWorld.normToWorldZ(0.5)
        assertTrue(hasNearbyFlowers(state.copy(decorItems = listOf(flower)), px, pz))
        assertFalse(hasNearbyFlowers(state.copy(decorItems = listOf(flower)), px + 9f, pz))
    }

    @Test fun animalFeedingFoleyRequiresArrivalAndNoPlayerInteraction() {
        assertEquals("wander", audiblePetRoutine("drink", atTarget = false, interacting = false))
        assertEquals("drink", audiblePetRoutine("drink", atTarget = true, interacting = false))
        assertEquals("wander", audiblePetRoutine("eat", atTarget = true, interacting = true))
        assertEquals("eat", audiblePetRoutine("eat", atTarget = true, interacting = false))
    }

    @Test fun proximityLoopFadesToBothTargetsAndSilence() {
        var volume = 0f
        val first = loopVolumeStep(volume, 0.34f)
        assertTrue(first > 0f && first < 0.34f)
        repeat(40) { volume = loopVolumeStep(volume, 0.34f) }
        assertEquals(0.34f, volume, 0f)
        val fade = loopVolumeStep(volume, 0f)
        assertTrue(fade > 0f && fade < volume)
        repeat(40) { volume = loopVolumeStep(volume, 0f) }
        assertEquals(0f, volume, 0f)
    }

    @Test fun testerGardenIncludesAllAnimalSpecies() {
        val species = com.example.data.model.TesterGardenSeed.createPets().map { it.species }.toSet()
        assertEquals(setOf("cat", "dog", "horse", "chicken", "sheep"), species)
    }
}

