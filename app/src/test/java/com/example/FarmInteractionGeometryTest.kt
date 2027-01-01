package com.example

import com.example.ui.farm3d.*
import com.example.data.model.*
import org.junit.Assert.*
import org.junit.Test

class FarmInteractionGeometryTest {
    @Test fun windowSillRoundTripAndLegacyDefaults() {
        val legacy = HouseWallSegment("legacy",0f,0f,5f,0f,opening="window")
        assertEquals(1.15f,HouseWallSegment.decode(legacy.encode())!!.effectiveOpenings.single().sillHeight,.001f)
        val raised = legacy.withOpenings(listOf(WallOpening("window",.4f,1.7f)))
        assertEquals(1.7f,HouseWallSegment.decode(raised.encode())!!.effectiveOpenings.single().sillHeight,.001f)
        val mixed = legacy.withOpenings(listOf(WallOpening("door",.2f,1.6f),WallOpening("window",.7f,.65f)))
        val decoded = HouseWallSegment.decode(mixed.encode())!!.effectiveOpenings
        assertEquals(0f,decoded[0].sillHeight,0f)
        assertEquals(.65f,decoded[1].sillHeight,.001f)
    }

    @Test fun wallAttachmentFollowsTranslationAndClampsFullModel() {
        val wall = HouseWallSegment("custom",0f,0f,5f,0f)
        val item = GardenDecor(accessoryId="bathroom_mirror")
        val attached = attachDecor(item,wall,0f,1,9f)!!
        val mount = WallMount.decode(attached.wallMount)!!
        assertTrue(mount.offset > .09f)
        assertTrue(mount.bottom <= Farm3DWorld.WALL_HEIGHT-1.04f)
        assertTrue(Farm3DWorld.normToWorldZ(attached.posY) > 0f)
        val moved = resolveWallDecor(attached,listOf(wall.copy(x0=2f,x1=7f,z0=1f,z1=1f)))!!
        assertEquals(2f,Farm3DWorld.normToWorldX(moved.posX)-Farm3DWorld.normToWorldX(attached.posX),.001f)
        assertEquals(1f,Farm3DWorld.normToWorldZ(moved.posY)-Farm3DWorld.normToWorldZ(attached.posY),.001f)
        assertNull(resolveWallDecor(attached,emptyList()))
        assertNull(attachDecor(item,wall.copy(x1=.5f),.5f,1,1f))
        assertNull(attachDecor(item,wall.withOpenings(listOf(WallOpening("window",.5f))),.5f,1,1.5f))
    }

    @Test fun dragRayUsesActualWallPlaneAndHeight() {
        val wall = HouseWallSegment("custom",0f,0f,4f,0f)
        val hit = wallPlanePoint(Ray3D(Vec3(2f,1.7f,4f),Vec3(0f,0f,-1f)),wall)!!
        assertEquals(.5f,hit.offset,.0001f)
        assertEquals(1.7f,hit.height,.0001f)
        assertEquals(1,hit.side)
    }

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
        assertEquals((0.62f + WallOpeningGeometry.EDGE_MARGIN_M) / 6f, validOpeningOffset(6f, 0f, others)!!, 0.001f)
        assertNull(validOpeningOffset(1f, 0.5f, emptyList()))

        // Long wall (20m) uses physical meters, not an 8% (1.6m) floor.
        val longWallMin = (0.62f + WallOpeningGeometry.EDGE_MARGIN_M) / 20f
        assertTrue(longWallMin < 0.08f)
        assertEquals(longWallMin, validOpeningOffset(20f, 0f, emptyList())!!, 0.001f)
        val nearEnd = validOpeningOffset(20f, 0.04f, emptyList())!!
        assertEquals(0.04f, nearEnd, 0.001f)
        val wall20 = HouseWallSegment("cw_long", 0f, 0f, 20f, 0f).withOpenings(listOf(WallOpening("window", nearEnd)))
        val decoded = HouseWallSegment.decode(wall20.encode())!!
        assertEquals(0.04f, decoded.effectiveOpenings.single().offset, 0.001f)
        val placement = ModelCustomizationCatalog.resolvedOpeningPlacement(decoded, decoded.effectiveOpenings.single())
        assertEquals(0.80f, placement.cx, 0.01f)
    }

    @Test fun wallMountedDecorAndDoorsStayVisibleExceptFullCutaway() {
        val loweredSouthWall = HouseWallSegment(id = "south", x0 = -4f, z0 = 2f, x1 = 4f, z1 = 2f, isExterior = true) to 0.18f
        val fullNorthWall = HouseWallSegment(id = "north", x0 = -4f, z0 = -2f, x1 = 4f, z1 = -2f, isExterior = true) to Farm3DWorld.WALL_HEIGHT
        val walls = listOf(loweredSouthWall, fullNorthWall)

        // Doors visible in closed, cutaway, and open; hidden only in full_cutaway
        assertTrue(isDoorVisibleInRoofMode("closed"))
        assertTrue(isDoorVisibleInRoofMode("cutaway"))
        assertTrue(isDoorVisibleInRoofMode("open"))
        assertFalse(isDoorVisibleInRoofMode("full_cutaway"))

        // Non-wall-mounted decor always stays visible
        assertTrue(isWallMountedDecorVisible("sofa", 0f, 1.8f, walls, "full_cutaway"))
        assertTrue(isWallMountedDecorVisible("rug_cream", 0f, 1.8f, walls, "full_cutaway"))

        // Wall-mounted decor stays visible in closed, cutaway, and open; hides only in full_cutaway
        assertTrue(isWallMountedDecorVisible("wall_art_botanical", 0f, 1.8f, walls, "closed"))
        assertTrue(isWallMountedDecorVisible("wall_art_botanical", 0f, 1.6f, walls, "cutaway"))
        assertTrue(isWallMountedDecorVisible("range_hood", 1.5f, 1.5f, walls, "cutaway"))
        assertTrue(isWallMountedDecorVisible("wall_art_botanical", 0f, -1.8f, walls, "open"))
        assertTrue(isWallMountedDecorVisible("bathroom_mirror", 0f, 1.8f, walls, "open"))

        assertFalse(isWallMountedDecorVisible("wall_art_botanical", 0f, -1.8f, walls, "full_cutaway"))
        assertFalse(isWallMountedDecorVisible("bathroom_mirror", 0f, 1.8f, walls, "full_cutaway"))
        assertFalse(isWallMountedDecorVisible("upper_cabinet", 0f, 0.5f, walls, "full_cutaway"))
    }

    @Test fun parkedWheelbarrowProximityAllowsLogLoadingWithinEightUnits() {
        assertTrue(isParkedWheelbarrowNearLogPile(0f, 0f, 3f, 4f)) // 5.0
        assertTrue(isParkedWheelbarrowNearLogPile(0f, 0f, 8.0f, 0f)) // exact 8.0
        assertTrue(isParkedWheelbarrowNearLogPile(2f, 2f, 6f, 5f)) // 5.0
        assertFalse(isParkedWheelbarrowNearLogPile(0f, 0f, 8.1f, 0f))
    }

    @Test fun shiftedDefaultHouseWallsInheritsPaintedRoomColors() {
        val painted = mapOf(
            "living" to "terracotta",
            "bedroom" to "cream",
            "kitchen" to "sage",
            "bathroom" to "dusty_blue"
        )
        val walls = Farm3DWorld.shiftedDefaultHouseWalls(0f, 0f, painted)
        assertEquals("terracotta", walls.first { it.id == "hw_west_living" }.colorId)
        assertEquals("cream", walls.first { it.id == "hw_north_bed" }.colorId)
        assertEquals("sage", walls.first { it.id == "hw_east_kitchen" }.colorId)
        assertEquals("dusty_blue", walls.first { it.id == "hw_north_bath" }.colorId)

        val defaultWalls = Farm3DWorld.shiftedDefaultHouseWalls(0f, 0f, emptyMap())
        assertEquals(FarmLifeCatalog.defaultRoomWalls["kitchen"], defaultWalls.first { it.id == "hw_east_kitchen" }.colorId)
        assertEquals(FarmLifeCatalog.defaultRoomWalls["bathroom"], defaultWalls.first { it.id == "hw_north_bath" }.colorId)
    }

    @Test fun weatherResolutionSeparatesHeavyRainStormAndWind() {
        assertEquals(FarmWeather.RAIN, com.example.data.repository.WeatherService.resolveWeatherFromWmo(61, 10.0))
        assertEquals(FarmWeather.HEAVY_RAIN, com.example.data.repository.WeatherService.resolveWeatherFromWmo(65, 10.0))
        assertEquals(FarmWeather.HEAVY_RAIN, com.example.data.repository.WeatherService.resolveWeatherFromWmo(65, 38.0))
        assertEquals(FarmWeather.STORM, com.example.data.repository.WeatherService.resolveWeatherFromWmo(95, 18.0))
        assertEquals(FarmWeather.WINDY, com.example.data.repository.WeatherService.resolveWeatherFromWmo(0, 32.0))
        assertEquals(FarmWeather.WINDY, com.example.data.repository.WeatherService.resolveWeatherFromWmo(3, 35.0))
        assertEquals(FarmWeather.SNOW, com.example.data.repository.WeatherService.resolveWeatherFromWmo(73, 40.0))

        assertEquals("Sağanak · Rüzgârlı", FarmWeather.displayLabel(FarmWeather.HEAVY_RAIN, 32.0))
        assertEquals("Fırtına · Rüzgârlı", FarmWeather.displayLabel(FarmWeather.STORM, 40.0))
        assertEquals("Rüzgârlı", FarmWeather.displayLabel(FarmWeather.WINDY, 36.0))
        assertEquals("Sağanak", FarmWeather.displayLabel(FarmWeather.HEAVY_RAIN, 18.0))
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

    @Test fun windowTapPriorityAndCurtainDrapeBounds() {
        val tree = ForestTreeDef("t1", 0f, 0f)
        val treeHit = Farm3DHitResult.ForestTreeHit(tree)
        val curtain = GardenDecor(id = "c1", accessoryId = "curtain")
        val curtainHit = Farm3DHitResult.DecorHit(curtain)
        val groundHit = Farm3DHitResult.GroundHit(0f, 0f, "garden")

        // Background tree/decor seen behind transparent window never steals the window tap
        assertTrue(shouldPreferWindowTap(windowHitT = 6.0f, tapResult = treeHit, tapHitT = 12.0f))
        assertTrue(shouldPreferWindowTap(windowHitT = 6.0f, tapResult = groundHit, tapHitT = 5.5f))
        assertTrue(shouldPreferWindowTap(windowHitT = 6.0f, tapResult = null, tapHitT = null))

        // Foreground curtain or furniture strictly in front of window keeps priority
        assertFalse(shouldPreferWindowTap(windowHitT = 6.0f, tapResult = curtainHit, tapHitT = 5.75f))
        assertFalse(shouldPreferWindowTap(windowHitT = null, tapResult = curtainHit, tapHitT = 5.75f))

        // Closed curtain covers center X=0; open curtain pulls drapes aside leaving center X=0 exposed
        val centerRay = worldRayToLocalDecor(
            ray = Ray3D(Vec3(0f, 1.6f, 2f), Vec3(0f, 0f, -1f)),
            wx = 0f, fy = 0f, wz = 0f, rotationDeg = 0f, scale = 1f, flipX = false
        )
        val closedHitsCenter = curtainDrapeLocalBoxes(0f).any { box ->
            Farm3DWorld.intersectRayAABB(centerRay, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ) != null
        }
        val openHitsCenter = curtainDrapeLocalBoxes(1f).any { box ->
            Farm3DWorld.intersectRayAABB(centerRay, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ) != null
        }
        assertTrue(closedHitsCenter)
        assertFalse(openHitsCenter)

        val sideRay = worldRayToLocalDecor(
            ray = Ray3D(Vec3(0.68f, 1.6f, 2f), Vec3(0f, 0f, -1f)),
            wx = 0f, fy = 0f, wz = 0f, rotationDeg = 0f, scale = 1f, flipX = false
        )
        val openHitsSideDrape = curtainDrapeLocalBoxes(1f).any { box ->
            Farm3DWorld.intersectRayAABB(sideRay, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ) != null
        }
        assertTrue(openHitsSideDrape)
    }

    @Test fun onlyDestinationRoomDoorOpensAlongHallwayPath() {
        // Hallway spans x = [-5.2, -3.2], interior doors sit on x = -5.2 (bed/living) and x = -3.2 (bath/kitchen)
        val livingDoorCx = -5.2f; val livingDoorCz = -3.8f
        val kitchenDoorCx = -3.2f; val kitchenDoorCz = -3.8f
        val bathDoorCx = -3.2f; val bathDoorCz = -8.2f
        val bedDoorCx = -5.2f; val bedDoorCz = -8.2f
        val frontDoorCx = -4.1f; val frontDoorCz = -1.6f

        // Walking straight north down the center of the hallway (x = -4.2) toward bedroom door
        val hallToBedPath = listOf(
            Farm3DWorld.Point2D(-4.2f, -8.2f),
            Farm3DWorld.Point2D(-6.8f, -8.2f)
        )
        assertFalse(shouldDoorOpenForPath(-4.2f, -3.8f, hallToBedPath, livingDoorCx, livingDoorCz, 1.1f, isHorizontal = false))
        assertFalse(shouldDoorOpenForPath(-4.2f, -3.8f, hallToBedPath, kitchenDoorCx, kitchenDoorCz, 1.1f, isHorizontal = false))
        assertFalse(shouldDoorOpenForPath(-4.2f, -3.8f, hallToBedPath, bathDoorCx, bathDoorCz, 1.1f, isHorizontal = false))
        assertFalse(shouldDoorOpenForPath(-4.2f, -3.8f, hallToBedPath, frontDoorCx, frontDoorCz, 1.2f, isHorizontal = true))
        // Bedroom door stays closed while far away, then opens once actor approaches it
        assertFalse(shouldDoorOpenForPath(-4.2f, -3.8f, hallToBedPath, bedDoorCx, bedDoorCz, 1.1f, isHorizontal = false))
        assertTrue(shouldDoorOpenForPath(-4.2f, -7.2f, hallToBedPath, bedDoorCx, bedDoorCz, 1.1f, isHorizontal = false))
        // Bathroom door directly across from bedroom door stays closed!
        assertFalse(shouldDoorOpenForPath(-4.2f, -7.2f, hallToBedPath, bathDoorCx, bathDoorCz, 1.1f, isHorizontal = false))

        // Stepping directly through the threshold keeps that door open (and not the opposite wall door)
        assertTrue(isActorInDoorThreshold(-5.0f, -3.8f, livingDoorCx, livingDoorCz, 1.1f, isHorizontal = false))
        assertFalse(isActorInDoorThreshold(-5.0f, -3.8f, kitchenDoorCx, kitchenDoorCz, 1.1f, isHorizontal = false))
        // Center of hallway does not trigger threshold on either side door
        assertFalse(isActorInDoorThreshold(-4.2f, -3.8f, livingDoorCx, livingDoorCz, 1.1f, isHorizontal = false))
        assertFalse(isActorInDoorThreshold(-4.2f, -3.8f, kitchenDoorCx, kitchenDoorCz, 1.1f, isHorizontal = false))

        // Walking from living room to kitchen opens living door on exit, then kitchen door when crossing hall
        val livingToKitchen = listOf(Farm3DWorld.Point2D(1.0f, -3.8f))
        assertTrue(shouldDoorOpenForPath(-6.5f, -3.8f, livingToKitchen, livingDoorCx, livingDoorCz, 1.1f, isHorizontal = false))
        assertFalse(shouldDoorOpenForPath(-6.5f, -3.8f, livingToKitchen, kitchenDoorCx, kitchenDoorCz, 1.1f, isHorizontal = false))
        assertTrue(shouldDoorOpenForPath(-4.5f, -3.8f, livingToKitchen, kitchenDoorCx, kitchenDoorCz, 1.1f, isHorizontal = false))
        assertFalse(shouldDoorOpenForPath(-4.5f, -3.8f, livingToKitchen, frontDoorCx, frontDoorCz, 1.2f, isHorizontal = true))
    }

    @Test fun openRetroFridgeDoorIsPickableFromStarterLayout() {
        val wx = 3.27f
        val wz = -2.48f
        val fy = Farm3DWorld.HOUSE_FLOOR_Y
        // Ray aiming from kitchen floor toward the swung-open door of starter fridge (rot -90deg)
        val openDoorRay = worldRayToLocalDecor(
            ray = Ray3D(Vec3(2.45f, fy + 1.1f, -1.2f), Vec3(0f, 0f, -1f)),
            wx = wx, fy = fy, wz = wz, rotationDeg = -90f, scale = 1f, flipX = false
        )
        assertNull(intersectOpenFridgeDoorLocal(openDoorRay, openProgress = 0f))
        assertNotNull(intersectOpenFridgeDoorLocal(openDoorRay, openProgress = 1f))

        // Ray far away from the open door misses
        val missRay = worldRayToLocalDecor(
            ray = Ray3D(Vec3(0.5f, fy + 1.1f, -1.2f), Vec3(0f, 0f, -1f)),
            wx = wx, fy = fy, wz = wz, rotationDeg = -90f, scale = 1f, flipX = false
        )
        assertNull(intersectOpenFridgeDoorLocal(missRay, openProgress = 1f))
    }

    @Test fun cutForestTreesRegrowAtDistinctNearbySpotsInSinglePackedKey() {
        val data = mutableMapOf<String, Long>()
        // Cycle all 24 trees independently without adding per-tree generation keys
        for (tree in Farm3DWorld.FOREST_TREES) {
            assertEquals(0, forestTreeGeneration(data, tree.id))
            val before = Farm3DWorld.forestTreeLivePos(tree, data)

            data[FOREST_TREE_GEN_KEY] = withIncrementedForestTreeGen(data, tree.id)
            assertEquals(1, forestTreeGeneration(data, tree.id))
            val after1 = Farm3DWorld.forestTreeLivePos(tree, data)
            val stump1 = Farm3DWorld.forestTreeStumpPos(tree, data)
            assertEquals(before.x, stump1.x, 0.001f)
            assertEquals(before.z, stump1.z, 0.001f)
            assertTrue(
                "Regrowing tree ${tree.id} must be distinct from its stump",
                kotlin.math.hypot(after1.x - stump1.x, after1.z - stump1.z) > 0.7f
            )
        }
        assertEquals(1, data.size)

        // Second cut shifts ft_1 again away from both previous spots
        val ft1 = Farm3DWorld.FOREST_TREES.first()
        val spot1 = Farm3DWorld.forestTreeLivePos(ft1, data)
        data[FOREST_TREE_GEN_KEY] = withIncrementedForestTreeGen(data, ft1.id)
        val spot2 = Farm3DWorld.forestTreeLivePos(ft1, data)
        val stump2 = Farm3DWorld.forestTreeStumpPos(ft1, data)
        assertEquals(2, forestTreeGeneration(data, ft1.id))
        assertEquals(spot1.x, stump2.x, 0.001f)
        assertEquals(spot1.z, stump2.z, 0.001f)
        assertTrue(kotlin.math.hypot(spot2.x - spot1.x, spot2.z - spot1.z) > 0.7f)
        // Other trees unaffected
        assertEquals(1, forestTreeGeneration(data, "ft_24"))
    }

    @Test fun paket13CollisionBoxesAndStandingAnchorsMatchResizedGeometry() {
        val counterLvl1 = GardenDecor(accessoryId = "kitchen_counter", level = 1, posX = 0.5, posY = 0.5)
        val counterLvl3 = GardenDecor(accessoryId = "kitchen_counter", level = 3, posX = 0.5, posY = 0.5, customSpec = "w=1.5;d=0.6")
        val box1 = Farm3DWorld.decorCollisionBox(counterLvl1)!!
        val box3 = Farm3DWorld.decorCollisionBox(counterLvl3)!!
        assertEquals(2.48f, box1.maxX - box1.minX, 0.01f)
        assertEquals((2.48f + 0.48f) * 1.5f, box3.maxX - box3.minX, 0.02f)

        // Stove burner stays on left half of the counter and shifts with level/width
        val stove1 = Farm3DWorld.kitchenCounterStoveOffsetX(1, 1f)
        val stove3 = Farm3DWorld.kitchenCounterStoveOffsetX(3, 1.5f)
        assertTrue(stove1 < -0.4f)
        assertTrue(stove3 < stove1)

        // Standing anchor keeps human clearance constant outside narrowed & deepened counters
        val narrow = GardenDecor(accessoryId = "kitchen_counter", posX = 0.5, posY = 0.5, customSpec = "d=0.5")
        val deep = GardenDecor(accessoryId = "kitchen_counter", posX = 0.5, posY = 0.5, customSpec = "d=1.6")
        val narrowBox = Farm3DWorld.decorCollisionBox(narrow)!!
        val deepBox = Farm3DWorld.decorCollisionBox(deep)!!
        val aNarrow = Farm3DWorld.standingInteractionAnchor(narrow, stove1, halfDepth = 0.43f, clearance = 0.45f)
        val aDeep = Farm3DWorld.standingInteractionAnchor(deep, stove1, halfDepth = 0.43f, clearance = 0.45f)
        assertEquals(0.45f, aNarrow.wz - narrowBox.maxZ, 0.02f)
        assertEquals(0.45f, aDeep.wz - deepBox.maxZ, 0.02f)

        // Wide bed keeps its clear entry side instead of rejecting it at 2.6m
        val wideBed = GardenDecor(accessoryId = "double_bed", posX = 0.5, posY = 0.5, customSpec = "w=2.0")
        val wideBox = Farm3DWorld.decorCollisionBox(wideBed)!!
        val entryX = wideBox.maxX + 0.55f
        val exit = Farm3DWorld.findSafeExitAnchor(wideBed, entryX, 0f, otherWalls = emptyList(), baseWallsOverride = emptyList())
        assertEquals(entryX, exit.x, 0.05f)
        assertEquals(0f, exit.z, 0.05f)
    }

    @Test fun fixedBarnWallsAnchorShiftAndCutawayVisibility() {
        val baseBarn = Farm3DWorld.shiftedDefaultBarnWalls(0f, 0f)
        assertEquals(listOf("bw_north", "bw_west", "bw_east"), baseBarn.map { it.id })
        assertEquals(Farm3DWorld.BARN_FLOOR_Y, wallBaseY("bw_north"), 0.001f)

        val art = GardenDecor(id = "d_barn_art", accessoryId = "wall_art_botanical")
        val west = baseBarn.first { it.id == "bw_west" }
        val attached = attachDecor(art, west, offset = 0.5f, side = -1, bottom = 1.4f)!!
        assertEquals("bw_west", WallMount.decode(attached.wallMount)?.wallId)
        val expectedInnerX = Farm3DWorld.BARN_MIN_X + Farm3DWorld.BARN_WALL_HALF_THICKNESS +
            mountBounds("wall_art_botanical")!!.back + 0.006f
        assertEquals(expectedInnerX, Farm3DWorld.normToWorldX(attached.posX), 0.005f)
        assertEquals(90.0, attached.rotationDeg, 0.5)

        // Shifting the barn moves wall-mounted decor by the exact same delta when resolved
        val shiftedBarn = Farm3DWorld.shiftedDefaultBarnWalls(box = 2.0f, boz = -1.5f)
        val resolved = resolveWallDecor(attached, shiftedBarn)!!
        assertEquals(expectedInnerX + 2.0f, Farm3DWorld.normToWorldX(resolved.posX), 0.005f)
        assertEquals(Farm3DWorld.normToWorldZ(attached.posY) - 1.5f, Farm3DWorld.normToWorldZ(resolved.posY), 0.005f)

        // Cutaway hides decor on lowered barn wall, keeps visible when wall is upright or focused
        val northLoweredYaw = 180f // looking toward north wall from north -> normal (0, -1) faces camera
        val hCut = Farm3DWorld.barnFixedWallHeight("bw_north", "cutaway", northLoweredYaw)
        assertTrue(hCut < 0.5f)
        val northArt = attachDecor(art, baseBarn.first { it.id == "bw_north" }, 0.5f, 1, 1.4f)!!
        val loweredPairs = baseBarn.map { it to Farm3DWorld.barnFixedWallHeight(it.id, "cutaway", northLoweredYaw) }
        assertFalse(isWallMountedDecorVisible("wall_art_botanical", 0f, 0f, loweredPairs, "cutaway", northArt.wallMount))
        assertTrue(isWallMountedDecorVisible("wall_art_botanical", 0f, 0f, loweredPairs, "cutaway", attached.wallMount))
        assertEquals(3.15f, Farm3DWorld.barnFixedWallHeight("bw_north", "cutaway", northLoweredYaw, focusWallId = "bw_north"), 0.001f)
        assertEquals(0.18f, Farm3DWorld.barnFixedWallHeight("bw_west", "cutaway", northLoweredYaw, focusWallId = "bw_north"), 0.001f)
        val openPairs = baseBarn.map { it to Farm3DWorld.barnFixedWallHeight(it.id, "open", 0f) }
        assertFalse(isWallMountedDecorVisible("wall_art_botanical", 0f, 0f, openPairs, "open", northArt.wallMount))

        // Newly built custom room walls (w_*) and house walls (hw_*) follow the exact same anchor & cutaway rules
        val customRoom = listOf(
            HouseWallSegment("w_north", -2f, 2f, 2f, 2f, colorId = "cream", isExterior = true),
            HouseWallSegment("w_south", -2f, 6f, 2f, 6f, colorId = "cream", isExterior = true),
            HouseWallSegment("w_west", -2f, 2f, -2f, 6f, colorId = "cream", isExterior = true),
            HouseWallSegment("w_east", 2f, 2f, 2f, 6f, colorId = "cream", isExterior = true)
        )
        val customSouth = customRoom.first { it.id == "w_south" }
        val customArt = attachDecor(art, customSouth, offset = 0.5f, side = 1, bottom = 1.3f)!!
        assertEquals("w_south", WallMount.decode(customArt.wallMount)?.wallId)
        assertEquals(0f, wallBaseY("w_south"), 0.001f)
        val movedCustomRoom = customRoom.map { it.copy(x0 = it.x0 + 3f, x1 = it.x1 + 3f) }
        val movedCustomArt = resolveWallDecor(customArt, movedCustomRoom)!!
        assertEquals(
            Farm3DWorld.normToWorldX(customArt.posX) + 3f,
            Farm3DWorld.normToWorldX(movedCustomArt.posX),
            0.005f
        )
        // Looking from south (yaw = 0) lowers w_south, keeps w_north upright
        val customCut = Farm3DWorld.customCutawayHeights(customRoom, "cutaway", 0f)
        val customCutPairs = customRoom.map { it to (customCut[it.id] ?: Farm3DWorld.WALL_HEIGHT) }
        val customNorthArt = attachDecor(art, customRoom.first { it.id == "w_north" }, 0.5f, 1, 1.3f)!!
        assertFalse(isWallMountedDecorVisible("wall_art_botanical", 0f, 0f, customCutPairs, "cutaway", customArt.wallMount))
        assertTrue(isWallMountedDecorVisible("wall_art_botanical", 0f, 0f, customCutPairs, "cutaway", customNorthArt.wallMount))

        val houseSouth = Farm3DWorld.shiftedDefaultHouseWalls(0f, 0f).first { it.id == "hw_south_left" }
        val houseArt = attachDecor(art, houseSouth, offset = 0.18f, side = -1, bottom = 1.2f)!!
        val housePairs = listOf(houseSouth to Farm3DWorld.cutawayWallHeight(houseSouth.id, "cutaway", 0f))
        assertFalse(isWallMountedDecorVisible("wall_art_botanical", 0f, 0f, housePairs, "cutaway", houseArt.wallMount))
    }
}

