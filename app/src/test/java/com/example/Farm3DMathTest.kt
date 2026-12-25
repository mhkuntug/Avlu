package com.example

import com.example.data.model.CustomRoofSpec
import com.example.data.model.GardenDecor
import com.example.data.model.HouseWallSegment
import com.example.ui.farm3d.Farm3DWorld
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.floor
import kotlin.math.hypot

class Farm3DMathTest {

    @Test
    fun forestContainsTwentyFourIrregularTreesInsideWestForestBounds() {
        assertEquals(24, Farm3DWorld.FOREST_TREES.size)
        for (tree in Farm3DWorld.FOREST_TREES) {
            assertTrue(
                "Tree ${tree.id} X out of bounds: ${tree.wx}",
                tree.wx in Farm3DWorld.FOREST_MIN_X..Farm3DWorld.FOREST_MAX_X
            )
            assertTrue(
                "Tree ${tree.id} Z out of bounds: ${tree.wz}",
                tree.wz in Farm3DWorld.FOREST_MIN_Z..Farm3DWorld.FOREST_MAX_Z
            )
        }
    }

    @Test
    fun decorCollisionBoxesRespectRotationAndSkipFairyLights() {
        val lights = GardenDecor(id = "l1", accessoryId = "fairy_lights", posX = 0.5, posY = 0.5)
        assertNull(Farm3DWorld.decorCollisionBox(lights))

        val sofa0 = GardenDecor(id = "s0", accessoryId = "cozy_sofa", posX = 0.5, posY = 0.5, rotationDeg = 0.0, scale = 1.0)
        val sofa90 = sofa0.copy(id = "s90", rotationDeg = 90.0)
        val b0 = Farm3DWorld.decorCollisionBox(sofa0)
        val b90 = Farm3DWorld.decorCollisionBox(sofa90)
        assertNotNull(b0)
        assertNotNull(b90)
        val w0 = b0!!.maxX - b0.minX
        val d0 = b0.maxZ - b0.minZ
        val w90 = b90!!.maxX - b90.minX
        val d90 = b90.maxZ - b90.minZ
        assertTrue("Expected sofa width > depth at 0 deg", w0 > d0)
        assertEquals(d0, w90, 0.02f)
        assertEquals(w0, d90, 0.02f)
    }

    @Test
    fun forestTreeCollisionBoxesExcludeCutStumps() {
        val allLiving = Farm3DWorld.forestTreeCollisionBoxes(emptyMap(), nowMs = 1_000L)
        assertEquals(24, allLiving.size)

        val cutOne = Farm3DWorld.forestTreeCollisionBoxes(
            forestCutData = mapOf("ft_1" to 5_000L, "ft_2" to 500L),
            nowMs = 1_000L
        )
        assertEquals(23, cutOne.size)
    }

    @Test
    fun pathfinderRoutesAroundSolidObstacleAndFallsBackToNearestEdge() {
        val sofa = GardenDecor(
            id = "s_mid",
            accessoryId = "cozy_sofa",
            posX = Farm3DWorld.worldToNormX(0f),
            posY = Farm3DWorld.worldToNormY(6f),
            rotationDeg = 0.0,
            scale = 1.2
        )
        val box = Farm3DWorld.decorCollisionBox(sofa)!!
        val path = Farm3DWorld.findPathAroundWalls(
            startX = 0f,
            startZ = 4.0f,
            endX = 0f,
            endZ = 8.0f,
            extraWalls = listOf(box)
        )
        assertTrue("Expected non-empty path around sofa", path.isNotEmpty())
        val entersCenter = path.any { pt ->
            pt.x in (box.minX + 0.05f)..(box.maxX - 0.05f) &&
                pt.z in (box.minZ + 0.05f)..(box.maxZ - 0.05f)
        }
        assertFalse("Path must not walk straight through the sofa center", entersCenter)

        // When target is trapped directly inside the sofa, fallback stops near the edge outside the box
        val edgePath = Farm3DWorld.findPathAroundWalls(
            startX = 0f,
            startZ = 3.5f,
            endX = 0f,
            endZ = 6.0f,
            extraWalls = listOf(box)
        )
        assertTrue(edgePath.isNotEmpty())
        val endPt = edgePath.last()
        val insideCenter = endPt.x in (box.minX + 0.05f)..(box.maxX - 0.05f) &&
            endPt.z in (box.minZ + 0.05f)..(box.maxZ - 0.05f)
        assertFalse("Fallback endpoint must stay outside solid obstacle", insideCenter)
        assertTrue("Fallback should stop reasonably close to target edge", hypot(endPt.x - 0f, endPt.z - 6.0f) < 2.2f)
    }

    @Test
    fun enclosedConcreteFloorCellsAndRoomBoundsMatchWallBox() {
        val walls = listOf(
            HouseWallSegment("w1", -8f, 4f, -5f, 4f),
            HouseWallSegment("w2", -5f, 4f, -5f, 7f),
            HouseWallSegment("w3", -5f, 7f, -8f, 7f),
            HouseWallSegment("w4", -8f, 7f, -8f, 4f)
        )
        val cells = Farm3DWorld.computeEnclosedConcreteCells(walls)
        assertTrue("Expected enclosed concrete cells for 3x3 yard box", cells.isNotEmpty())
        for ((cx, cz) in cells) {
            assertEquals(floor(cx) + 0.5f, cx, 0.01f)
            assertEquals(floor(cz) + 0.5f, cz, 0.01f)
        }
        val bounds = Farm3DWorld.findEnclosedRoomBoundsAt(-6.5f, 5.5f, walls)
        assertNotNull("Expected enclosed room bounds", bounds)
        assertEquals(-8f, bounds!!.minX, 0.01f)
        assertEquals(-5f, bounds.maxX, 0.01f)
        assertEquals(4f, bounds.minZ, 0.01f)
        assertEquals(7f, bounds.maxZ, 0.01f)
    }

    @Test
    fun defaultHouseWallsContainFrontDoorAndWestForestHasNoPerimeterFence() {
        val baseWalls = Farm3DWorld.DEFAULT_HOUSE_WALLS
        assertTrue("Expected default house wall segments", baseWalls.isNotEmpty())
        assertTrue(
            "Expected hw_south_door in DEFAULT_HOUSE_WALLS",
            baseWalls.any { it.id == "hw_south_door" && it.opening == "door" }
        )
        // Verify no static non-house wall lies inside the west forest interior (no forest perimeter fence)
        val nonHouseWalls = Farm3DWorld.staticNonHouseWalls
        val blocksForestInterior = nonHouseWalls.any { wall ->
            wall.minX < Farm3DWorld.FOREST_MAX_X &&
                wall.maxX >= Farm3DWorld.FOREST_MIN_X &&
                wall.minZ <= Farm3DWorld.FOREST_MAX_Z &&
                wall.maxZ >= Farm3DWorld.FOREST_MIN_Z
        }
        assertFalse("West forest interior must have no perimeter fence", blocksForestInterior)
        val blocksGate = nonHouseWalls.any { wall ->
            -14.25f in wall.minX..wall.maxX && 0f in wall.minZ..wall.maxZ
        }
        assertFalse("Gate passage from yard into west forest must stay open", blocksGate)
    }

    @Test
    fun recipePrepStylesAndForestLogPilePositionsMatchContract() {
        assertEquals("pot_only", com.example.data.model.FarmLifeCatalog.recipePrepStyle("popcorn"))
        assertEquals("kettle_prep", com.example.data.model.FarmLifeCatalog.recipePrepStyle("lavender_tea"))
        assertEquals("kettle_prep", com.example.data.model.FarmLifeCatalog.recipePrepStyle("lemonade"))
        assertEquals("chop_and_pot", com.example.data.model.FarmLifeCatalog.recipePrepStyle("apple_pie"))

        val tree = Farm3DWorld.FOREST_TREES.first()
        val pile = Farm3DWorld.forestLogPileWorldPos(tree)
        val dist = hypot(pile.x - tree.wx, pile.z - tree.wz)
        assertTrue("Log pile should spawn beside felled tree stump (dist=$dist)", dist in 0.4f..2.2f)
    }

    @Test
    fun shiftedHouseWallsAndConnectedWallClustersWorkAccurately() {
        val shifted = Farm3DWorld.shiftedDefaultHouseWalls(hox = 2.0f, hoz = -1.0f)
        val origDoor = Farm3DWorld.DEFAULT_HOUSE_WALLS.first { it.id == "hw_south_door" }
        val movedDoor = shifted.first { it.id == "hw_south_door" }
        assertEquals(origDoor.x0 + 2.0f, movedDoor.x0, 0.001f)
        assertEquals(origDoor.z0 - 1.0f, movedDoor.z0, 0.001f)

        val clusterWalls = listOf(
            HouseWallSegment("c1_a", -8f, 4f, -5f, 4f),
            HouseWallSegment("c1_b", -5f, 4f, -5f, 7f),
            HouseWallSegment("c2_a", 2f, 5f, 5f, 5f)
        )
        val clusterIds = Farm3DWorld.findConnectedWallClusterIds(clusterWalls, "c1_a")
        assertEquals(setOf("c1_a", "c1_b"), clusterIds)
        val bounds = Farm3DWorld.connectedComponentBounds(clusterWalls, clusterIds)
        assertNotNull(bounds)
        assertEquals(-8f, bounds!!.minX, 0.01f)
        assertEquals(-5f, bounds.maxX, 0.01f)
        assertEquals(4f, bounds.minZ, 0.01f)
        assertEquals(7f, bounds.maxZ, 0.01f)
    }

    @Test
    fun wallOpeningOffsetAndCustomRoofRoundTripSerialization() {
        val wall = HouseWallSegment(
            id = "cw_test",
            x0 = 1.0f,
            z0 = 2.0f,
            x1 = 5.0f,
            z1 = 2.0f,
            opening = "window",
            colorId = "sage",
            isExterior = true,
            openingOffset = 0.72f
        )
        val decodedWall = HouseWallSegment.decode(wall.encode())
        assertNotNull(decodedWall)
        assertEquals(0.72f, decodedWall!!.openingOffset, 0.001f)
        assertEquals("window", decodedWall.opening)

        val roof = CustomRoofSpec("rf_1", -8f, -5f, 4f, 7f, style = "gable_z", colorId = "brick")
        val decodedRoof = CustomRoofSpec.decode(roof.encode())
        assertNotNull(decodedRoof)
        assertEquals("gable_z", decodedRoof!!.style)
        assertEquals(-8f, decodedRoof.minX, 0.01f)
        assertEquals(7f, decodedRoof.maxZ, 0.01f)
    }

    @Test
    fun modularSofaAndBenchRepeatCushionsWithoutStretchingArmrests() {
        val narrowSofa = Farm3DWorld.cozySofaLayout(lvl = 1, widthScale = 0.75f)
        val normalSofa = Farm3DWorld.cozySofaLayout(lvl = 1, widthScale = 1.0f)
        val wideSofa = Farm3DWorld.cozySofaLayout(lvl = 1, widthScale = 2.2f)
        assertTrue(wideSofa.cushionCount > normalSofa.cushionCount)
        assertEquals(normalSofa.armWidth, wideSofa.armWidth, 1e-4f)
        assertTrue(wideSofa.cushionWidth <= 0.90f)
        assertEquals(wideSofa.cushionCount, wideSofa.cushionCentersX.size)
        assertTrue(narrowSofa.armWidth == normalSofa.armWidth)

        val wideDecor = GardenDecor(id = "s_wide", accessoryId = "cozy_sofa", customSpec = "v1;w=2.20")
        val normalDecor = GardenDecor(id = "s_norm", accessoryId = "cozy_sofa")
        val (nl, nr) = Farm3DWorld.cozySofaSeatLocalCenters(normalDecor)
        val (wl, wr) = Farm3DWorld.cozySofaSeatLocalCenters(wideDecor)
        assertTrue(wl < nl)
        assertTrue(wr > nr)

        val narrowPatio = Farm3DWorld.patioSofaLayout(1.0f)
        val widePatio = Farm3DWorld.patioSofaLayout(2.2f)
        assertTrue(widePatio.cushionCount > narrowPatio.cushionCount)
        assertEquals(narrowPatio.armWidth, widePatio.armWidth, 1e-4f)

        assertTrue(Farm3DWorld.benchSupportPositionsX(3.8f).size > Farm3DWorld.benchSupportPositionsX(1.7f).size)
        assertTrue(Farm3DWorld.benchPicketPositionsX(3.8f).size > Farm3DWorld.benchPicketPositionsX(1.7f).size)
    }

    @Test
    fun frontDoorSitsNearDividerHingesRightAndMigratesDefaultLayoutsOnly() {
        val southDoor = Farm3DWorld.DEFAULT_HOUSE_WALLS.first { it.id == "hw_south_door" }
        val divider = Farm3DWorld.DEFAULT_HOUSE_WALLS.first { it.id == "hw_mid_v_hall_kitchen" }
        assertEquals(-4.85f, southDoor.x0, 0.01f)
        assertEquals(-3.35f, southDoor.x1, 0.01f)
        assertTrue(kotlin.math.abs(southDoor.x1 - divider.x0) < 0.25f)

        // Default sofa footprint around X = -6.70 .. -4.70 must stay clear of doorway X = -4.62 .. -3.58
        val doorPlacement = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningPlacement(
            southDoor, southDoor.effectiveOpenings.single()
        )
        assertEquals(-4.10f, doorPlacement.cx, 0.02f)

        // Right-hinged door tip swings inward (-Z into house) and rightward toward divider (+X)
        val (tipDx, tipDz) = Farm3DWorld.doorLeafTipWorldOffset(
            width = doorPlacement.width,
            progress = 0.9f,
            rightHinged = true,
            horizontal = true
        )
        assertTrue("Expected right-hinged door tip to swing inward (dz=$tipDz < 0)", tipDz < -0.5f)
        assertTrue("Expected right-hinged door tip to sit on right jamb side (dx=$tipDx > 0)", tipDx > 0.2f)

        // Both v1 and v2 untouched front door layouts migrate to the new right-corner position
        val v2Default = Farm3DWorld.DEFAULT_HOUSE_WALLS.map { w ->
            when (w.id) {
                "hw_south_left" -> w.copy(x1 = -6.75f)
                "hw_south_door" -> w.copy(x0 = -6.75f, x1 = -4.85f)
                "hw_south_right" -> w.copy(x0 = -4.85f)
                else -> w
            }
        }
        val migratedV2 = Farm3DWorld.relocateLegacyFrontDoor(v2Default)
        val migratedDoor = migratedV2.first { it.id == "hw_south_door" }
        assertEquals(-4.85f, migratedDoor.x0, 0.01f)
        assertEquals(-3.35f, migratedDoor.x1, 0.01f)

        // Player-customized front door stays untouched
        val customUserWalls = Farm3DWorld.DEFAULT_HOUSE_WALLS.map { w ->
            when (w.id) {
                "hw_south_left" -> w.copy(x1 = -8.20f)
                "hw_south_door" -> w.copy(x0 = -8.20f, x1 = -6.50f)
                "hw_south_right" -> w.copy(x0 = -6.50f)
                else -> w
            }
        }
        val preserved = Farm3DWorld.relocateLegacyFrontDoor(customUserWalls)
        assertEquals(-8.20f, preserved.first { it.id == "hw_south_door" }.x0, 0.01f)
    }

    @Test
    fun hallConnectsEntranceAndAllRoomsWithoutCrossingStarterFurniture() {
        val walls = Farm3DWorld.shiftedDefaultHouseWalls(0f, 0f)
        val boxes = Farm3DWorld.customWallsToBoxes(walls)
        val hallWalls = walls.filter { it.id.startsWith("hw_mid_v_hall_") }
        assertEquals(4, hallWalls.size)
        assertTrue(hallWalls.all { it.effectiveOpenings.single().kind == "door" })
        assertEquals("hallway", Farm3DWorld.roomAt(-4.1f, -6.2f, 0f, 0f, true))
        assertEquals("living", Farm3DWorld.roomAt(-4.1f, -3.9f, 0f, 0f, false))
        assertEquals("oak", Farm3DWorld.defaultFloorStyle(-5, -5, 0f, 0f, emptyMap(), true))
        assertEquals("hallway", Farm3DWorld.roomAt(-3.1f, -5.2f, 1f, 1f, true))

        val furniture = com.example.data.model.TesterGardenSeed.createDecor(1_700_000_000_000L)
            .filter { it.zone == "house" }
        val furnitureBoxes = furniture.mapNotNull { Farm3DWorld.decorCollisionBox(it) }
        assertTrue("Solid furniture must stay out of hall",
            furnitureBoxes.none { it.minX < Farm3DWorld.HALL_MAX_X && it.maxX > Farm3DWorld.HALL_MIN_X })
        val obstacles = boxes + furnitureBoxes
        val goals = listOf(-6.1f to -3.9f, -6.1f to -8.4f, -2.0f to -3.9f, -2.0f to -8.4f)
        for ((x, z) in goals) {
            val path = Farm3DWorld.findPathAroundWalls(-4.1f, -0.55f, x, z, extraWalls = obstacles,
                baseWallsOverride = emptyList())
            assertTrue("Room goal must be reachable through its hallway door: $x,$z", path.isNotEmpty())
            assertEquals(x, path.last().x, 0.05f)
            assertEquals(z, path.last().z, 0.05f)
        }
    }

    @Test
    fun hallLayoutKeepsSavedLegacyWallsAndStarterPlacementIsOffsetAware() {
        val marker = com.example.data.model.BASE_WALLS_INIT_MARKER
        assertTrue(Farm3DWorld.houseUsesHallLayout(emptyList()))
        assertTrue(Farm3DWorld.houseUsesHallLayout(listOf(marker) +
            Farm3DWorld.DEFAULT_HOUSE_WALLS.map { it.encode() }))
        assertFalse(Farm3DWorld.houseUsesHallLayout(listOf(marker, "hw_mid_v3|legacy")))

        val std = com.example.data.model.GardenDecor(id = "std_sofa", accessoryId = "cozy_sofa", zone = "house")
        val tester = std.copy(id = "test_sofa")
        val a = com.example.data.model.HouseStarterLayout.applyToSeed(std, 1f, 2f)
        val b = com.example.data.model.HouseStarterLayout.applyToSeed(tester)
        assertEquals(Farm3DWorld.normToWorldX(b.posX) + 1f, Farm3DWorld.normToWorldX(a.posX), 0.01f)
        assertEquals(Farm3DWorld.normToWorldZ(b.posY) + 2f, Farm3DWorld.normToWorldZ(a.posY), 0.01f)
        assertEquals(a.scale, b.scale, 0.001)
        assertEquals(a.rotationDeg, b.rotationDeg, 0.001)
        val garden = std.copy(id = "std_well", zone = "garden")
        assertEquals(garden, com.example.data.model.HouseStarterLayout.applyToSeed(garden, 1f, 2f))
    }
}
