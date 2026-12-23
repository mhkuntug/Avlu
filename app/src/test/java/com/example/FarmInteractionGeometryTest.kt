package com.example

import com.example.ui.farm3d.*
import com.example.data.model.*
import org.junit.Assert.*
import org.junit.Test

class FarmInteractionGeometryTest {
    @Test fun singleOccupantDoesNotLiftEmptyHalf() {
        assertEquals(1, coverSeatMask(-0.46f,0f,0.0,1.0,false))
        assertEquals(2, coverSeatMask(0f,-0.46f,90.0,1.0,false))
        assertEquals(2, coverSeatMask(-0.46f,0f,0.0,1.0,true))
        assertEquals(0, coverSeatMask(3f,3f,0.0,1.0,false))
        assertEquals(1f,coverBodyLift(-0.46f,0.46f,0.095f,1),0.001f)
        assertTrue(coverBodyLift(0.46f,0.46f,0.095f,1)<0.001f)
        assertEquals(1f,coverBodyLift(0.46f,0.46f,0.095f,3),0.001f)
    }
    @Test fun doorOpensAndClosesGradually() {
        val mid = advanceDoorProgress(0f,true,0.1f)
        assertTrue(mid in 0.1f..0.9f)
        assertEquals(1f,advanceDoorProgress(mid,true,1f),0f)
        assertEquals(0f,advanceDoorProgress(mid,false,1f),0f)
    }
    @Test fun cartParkingRetainsSignedPositionAndCargo() {
        val cart = GardenDecor(accessoryId="wheelbarrow",posX=-0.243125,posY=0.412345,rotationDeg=-120.25)
        val data = wheelbarrowParkingData(cart,6)
        val restored = GardenDecor(accessoryId="wheelbarrow").withWheelbarrowParking(data)
        assertEquals(cart.posX,restored.posX,0.000001)
        assertEquals(cart.posY,restored.posY,0.000001)
        assertEquals(cart.rotationDeg,restored.rotationDeg,0.001)
        assertEquals(6L,data[WHEELBARROW_LOGS_KEY] ?: -1L)
    }
    @Test fun treeGrowthStartsSmallAndMaturesIn18Hours() {
        val now = 2_000_000_000L
        val starter = computeTreeGrowthVisual(isStarter = true, plantedMs = now, nowMs = now)
        assertEquals(3, starter.stage)
        assertEquals(1f, starter.growth01, 0.0001f)

        val noTimestamp = computeTreeGrowthVisual(isStarter = false, plantedMs = null, nowMs = now)
        assertEquals(3, noTimestamp.stage)
        assertEquals(1f, noTimestamp.growth01, 0.0001f)

        val fresh = computeTreeGrowthVisual(isStarter = false, plantedMs = now, nowMs = now)
        assertEquals(0, fresh.stage)
        assertEquals(0f, fresh.growth01, 0.0001f)

        val oneHour = computeTreeGrowthVisual(isStarter = false, plantedMs = now - 3_600_000L, nowMs = now)
        assertEquals(1, oneHour.stage)
        assertEquals(1f / 18f, oneHour.growth01, 0.001f)

        val sixHours = computeTreeGrowthVisual(isStarter = false, plantedMs = now - 6L * 3_600_000L, nowMs = now)
        assertEquals(2, sixHours.stage)
        assertEquals(6f / 18f, sixHours.growth01, 0.001f)

        val mature = computeTreeGrowthVisual(isStarter = false, plantedMs = now - 18L * 3_600_000L, nowMs = now)
        assertEquals(3, mature.stage)
        assertEquals(1f, mature.growth01, 0.0001f)
    }
    @Test fun frontMostUnoccludedCandidateWins() {
        val frontMost = pickClosestUnoccludedCandidate(
            structureLimit = 10f,
            candidates = listOf(
                RayCandidate("rug", 8.5f),
                RayCandidate("bed", 5.2f),
                RayCandidate("wall_art_behind", 11.4f)
            )
        )
        assertEquals("bed", frontMost)

        val occludedByWall = pickClosestUnoccludedCandidate(
            structureLimit = 4.0f,
            candidates = listOf(
                RayCandidate("forest_tree", 6.5f),
                RayCandidate("yard_pile", 5.0f)
            )
        )
        assertNull(occludedByWall)
    }
    @Test fun openingSelectionUsesSpecificOffsetNotLastOpening() {
        val openings = listOf(WallOpening("window", 0.2f), WallOpening("door", 0.5f),
            WallOpening("window", 0.8f))
        assertEquals(0, selectedOpeningIndex(openings, 0.21f))
        assertEquals(1, selectedOpeningIndex(openings, 0.50f))
        assertEquals(2, selectedOpeningIndex(openings, 0.79f))
        assertNull(selectedOpeningIndex(openings, 0.35f))
        assertNull(selectedOpeningIndex(emptyList(), 0.5f))
    }

    @Test fun movingOpeningRespectsWallEdgesAndOtherOpenings() {
        val others = listOf(WallOpening("door", 0.5f))
        assertNull(validOpeningOffset(6f, 0.55f, others))
        assertEquals(0.8f, validOpeningOffset(6f, 0.8f, others)!!, 0.001f)
        assertEquals(0.62f / 6f, validOpeningOffset(6f, 0f, others)!!, 0.001f)
        assertNull(validOpeningOffset(1f, 0.5f, emptyList()))
    }

    @Test fun wallMountedDecorHidesWhenSupportingWallIsLowered() {
        val loweredSouthWall = HouseWallSegment(id = "south", x0 = -4f, z0 = 2f, x1 = 4f, z1 = 2f, isExterior = true) to 0.18f
        val fullNorthWall = HouseWallSegment(id = "north", x0 = -4f, z0 = -2f, x1 = 4f, z1 = -2f, isExterior = true) to Farm3DWorld.WALL_HEIGHT
        val walls = listOf(loweredSouthWall, fullNorthWall)

        // Non-wall-mounted decor always stays visible even on lowered walls / open mode
        assertTrue(isWallMountedDecorVisible("sofa", 0f, 1.8f, walls, "cutaway"))
        assertTrue(isWallMountedDecorVisible("rug_cream", 0f, 1.8f, walls, "open"))

        // Closed roof shows wall-mounted decor everywhere
        assertTrue(isWallMountedDecorVisible("wall_art_botanical", 0f, 1.8f, walls, "closed"))

        // Open mode hides wall-mounted decor
        assertFalse(isWallMountedDecorVisible("wall_art_botanical", 0f, -1.8f, walls, "open"))
        assertFalse(isWallMountedDecorVisible("bathroom_mirror", 0f, 1.8f, walls, "open"))

        // Cutaway hides decor mounted on a lowered wall (< 1.4f), keeps decor on full wall and detached (> 0.95f)
        assertFalse(isWallMountedDecorVisible("wall_art_botanical", 0f, 1.6f, walls, "cutaway"))
        assertFalse(isWallMountedDecorVisible("range_hood", 1.5f, 1.5f, walls, "cutaway"))
        assertTrue(isWallMountedDecorVisible("wall_art_landscape", 0f, -1.6f, walls, "cutaway"))
        assertTrue(isWallMountedDecorVisible("upper_cabinet", 0f, 0.5f, walls, "cutaway"))
    }

    @Test fun twoFingerRotationAnglesWrapSmoothly() {
        assertEquals(330f, normalizeCameraYaw(-30f), 0.001f)
        assertEquals(30f, normalizeCameraYaw(390f), 0.001f)
        assertEquals(0f, normalizeCameraYaw(360f), 0.001f)

        assertEquals(10f, shortestAngleDeltaDeg(175f, -175f), 0.001f)
        assertEquals(-10f, shortestAngleDeltaDeg(-175f, 175f), 0.001f)
        assertEquals(20f, shortestAngleDeltaDeg(350f, 10f), 0.001f)
        assertEquals(-20f, shortestAngleDeltaDeg(10f, 350f), 0.001f)

        assertEquals(0f, twoFingerAngleDeg(0f, 0f, 10f, 0f), 0.001f)
        assertEquals(90f, twoFingerAngleDeg(0f, 0f, 0f, 10f), 0.001f)
        assertEquals(-90f, twoFingerAngleDeg(0f, 0f, 0f, -10f), 0.001f)
    }
}

