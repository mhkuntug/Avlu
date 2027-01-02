package com.example

import com.example.data.model.BuildToolMode
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmSeason
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenDecor
import com.example.data.model.HouseWallSegment
import com.example.data.model.InteriorCc0PackCatalog
import com.example.data.model.WallOpening
import com.example.ui.farm3d.Farm3DMeshBuilder
import com.example.ui.farm3d.Farm3DModelCatalog
import com.example.ui.farm3d.Farm3DPropModels
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.Farm3DWorldModels
import com.example.ui.farm3d.InteractionAnchor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HydrogenCatalogAndFencesTest {

    @Test
    fun restoredProceduralPropsBuildWaterFoamDuckAndFridgeDoorWhileGlbsStayInCatalog() {
        // Default procedural props must bypass external GLB replacements
        assertNull(Farm3DModelCatalog.decorSpecForState("retro_fridge"))
        assertNull(Farm3DModelCatalog.decorSpecForState("bathroom_sink"))
        assertNull(Farm3DModelCatalog.decorSpecForState("bathtub"))

        // Modern GLB variants remain placeable in catalogs
        val placeableIds = FarmLifeCatalog.placeableProps.map { it.id }.toSet()
        val accessoryIds = GardenCatalog.accessories.map { it.id }.toSet()
        val cc0Ids = InteriorCc0PackCatalog.gameRecords.map { it.id }.toSet()
        assertTrue("kitchen_fridge" in placeableIds && "kitchen_fridge" in accessoryIds && "kitchen_fridge" in cc0Ids)
        assertTrue("bathroom_bathtub" in placeableIds && "bathroom_bathtub" in accessoryIds && "bathroom_bathtub" in cc0Ids)

        // Retro fridge static + animated door geometry
        val fridgeDecor = GardenDecor(id = "d_fridge", accessoryId = "retro_fridge", posX = 0.5, posY = 0.5, zone = "house")
        val fridgeBuilder = Farm3DMeshBuilder(4096)
        Farm3DPropModels.buildDecorProp(
            b = fridgeBuilder,
            decor = fridgeDecor,
            season = FarmSeason.SPRING,
            animTime = 1.0f,
            isNight = false,
            isSelected = false,
            isMoveMode = false,
            isSofaOccupiedByTwo = false,
            isBathtubOccupied = false,
            treeStage = 0,
            treeHasFruit = false
        )
        assertTrue("Retro fridge body must produce geometry", fridgeBuilder.vertexCount > 100)
        val fridgeDoorBuilder = Farm3DMeshBuilder(2048)
        Farm3DPropModels.buildDynamicPropFx(fridgeDoorBuilder, fridgeDecor, animTime = 1.0f, fridgeOpenProgress = 0.7f)
        assertTrue("Retro fridge dynamic door must produce geometry", fridgeDoorBuilder.vertexCount > 40)

        // Procedural bathroom sink has ceramic basin + recessed water
        val sinkDecor = GardenDecor(id = "d_sink", accessoryId = "bathroom_sink", posX = 0.5, posY = 0.5, zone = "house")
        val sinkBody = Farm3DMeshBuilder(4096)
        val sinkWater = Farm3DMeshBuilder(512)
        Farm3DPropModels.buildDecorProp(
            b = sinkBody,
            decor = sinkDecor,
            season = FarmSeason.SPRING,
            animTime = 1.0f,
            isNight = false,
            isSelected = false,
            isMoveMode = false,
            isSofaOccupiedByTwo = false,
            isBathtubOccupied = false,
            treeStage = 0,
            treeHasFruit = false,
            waterB = sinkWater
        )
        assertTrue("Bathroom sink basin must produce geometry", sinkBody.vertexCount > 100)
        assertTrue("Bathroom sink must include clear recessed water", sinkWater.vertexCount > 0)

        // Procedural clawfoot bathtub has ceramic tub, water, foam bubbles, and rubber duck
        val tubDecor = GardenDecor(id = "d_tub", accessoryId = "bathtub", posX = 0.5, posY = 0.5, zone = "house")
        val tubEmptyBody = Farm3DMeshBuilder(8192)
        val tubEmptyWater = Farm3DMeshBuilder(1024)
        Farm3DPropModels.buildDecorProp(
            b = tubEmptyBody,
            decor = tubDecor,
            season = FarmSeason.SPRING,
            animTime = 1.0f,
            isNight = false,
            isSelected = false,
            isMoveMode = false,
            isSofaOccupiedByTwo = false,
            isBathtubOccupied = false,
            treeStage = 0,
            treeHasFruit = false,
            waterB = tubEmptyWater
        )
        assertTrue("Bathtub porcelain + foam + duck must produce rich geometry", tubEmptyBody.vertexCount > 300)
        assertTrue("Bathtub must produce translucent water surface", tubEmptyWater.vertexCount > 0)

        val tubOccupiedBody = Farm3DMeshBuilder(8192)
        val tubOccupiedWater = Farm3DMeshBuilder(1024)
        Farm3DPropModels.buildDecorProp(
            b = tubOccupiedBody,
            decor = tubDecor,
            season = FarmSeason.SPRING,
            animTime = 2.0f,
            isNight = false,
            isSelected = false,
            isMoveMode = false,
            isSofaOccupiedByTwo = false,
            isBathtubOccupied = true,
            treeStage = 0,
            treeHasFruit = false,
            waterB = tubOccupiedWater
        )
        assertTrue("Occupied bathtub must also build tub, foam, and duck", tubOccupiedBody.vertexCount > 300)
        assertTrue("Occupied bathtub water must rise slightly", tubOccupiedWater.vertexCount > 0)
    }

    @Test
    fun allSixOutdoorBarrierPresetsEncodeBuildMeshAndRespectSeasons() {
        val expectedModes = listOf(
            BuildToolMode.FENCE_WOOD to "fence_wood",
            BuildToolMode.FENCE_WHITE to "fence_white",
            BuildToolMode.FENCE_IRON to "fence_iron",
            BuildToolMode.FENCE_GATE to "fence_gate",
            BuildToolMode.GARDEN_WALL to "garden_wall",
            BuildToolMode.HEDGE_FENCE to "hedge_fence",
            BuildToolMode.HEDGE_FLOWER to "hedge_flower"
        )
        assertEquals(expectedModes.map { it.second }, HouseWallSegment.OUTDOOR_BARRIER_PRESETS.map { it.first })

        val segments = mutableListOf<HouseWallSegment>()
        expectedModes.forEachIndexed { idx, (mode, styleId) ->
            assertTrue("${mode.name} must be a wall tool", mode.isWallTool)
            assertTrue("${mode.name} must be an outdoor barrier tool", mode.isOutdoorBarrierTool)
            assertEquals(styleId, mode.barrierStyleId)

            val seg = HouseWallSegment(
                id = "b_$idx",
                x0 = -8f + idx * 3f,
                z0 = 6f,
                x1 = -5f + idx * 3f,
                z1 = 6f,
                colorId = "wood",
                floor = 1,
                height = HouseWallSegment.naturalHeightForStyle(styleId),
                style = styleId
            )
            assertTrue(seg.isOutdoorBarrier)
            assertFalse(seg.barrierLabel.isBlank())

            val decoded = HouseWallSegment.decode(seg.encode())
            assertNotNull(decoded)
            assertEquals(styleId, decoded!!.style)
            assertEquals(seg.height, decoded.height, 0.02f)

            val meshBuilder = Farm3DMeshBuilder(4096)
            Farm3DWorldModels.buildCustomWallsAndFloors(
                b = meshBuilder,
                customWalls = listOf(seg),
                floorOverrides = emptyList(),
                roofMode = "closed",
                isNight = false,
                season = FarmSeason.SPRING
            )
            assertTrue("Preset $styleId must emit 3D barrier vertices", meshBuilder.vertexCount > 24)
            segments.add(seg)
        }

        // Verify none of the outdoor barrier styles trigger interior floor generation or block low LOS
        val squareLoop = listOf(
            HouseWallSegment("sq1", -8f, 6f, -4f, 6f, style = "fence_white", height = 0.98f),
            HouseWallSegment("sq2", -4f, 6f, -4f, 10f, style = "fence_iron", height = 1.18f),
            HouseWallSegment("sq3", -4f, 10f, -8f, 10f, style = "hedge_flower", height = 1.25f),
            HouseWallSegment("sq4", -8f, 10f, -8f, 6f, style = "fence_wood", height = 1.05f)
        )
        assertTrue(Farm3DWorld.computeEnclosedConcreteCells(squareLoop).isEmpty())
        assertFalse(
            Farm3DWorld.isLineBlockedByWall(
                -6f, 4f, -6f, 8f,
                floor = 1,
                customWalls = squareLoop,
                baseWallsOverride = emptyList()
            )
        )

        // Verify hedge_flower emits blossoms in Spring and drops blossoms in Winter
        val flowerHedge = listOf(HouseWallSegment("hf1", -6f, 8f, -2f, 8f, style = "hedge_flower", height = 1.25f))
        val springMesh = Farm3DMeshBuilder(4096)
        Farm3DWorldModels.buildCustomWallsAndFloors(
            b = springMesh,
            customWalls = flowerHedge,
            floorOverrides = emptyList(),
            roofMode = "closed",
            isNight = false,
            season = FarmSeason.SPRING
        )
        val winterMesh = Farm3DMeshBuilder(4096)
        Farm3DWorldModels.buildCustomWallsAndFloors(
            b = winterMesh,
            customWalls = flowerHedge,
            floorOverrides = emptyList(),
            roofMode = "closed",
            isNight = false,
            season = FarmSeason.WINTER
        )
        assertTrue(
            "Flowering hedge in spring (${springMesh.vertexCount}) should have more vertices than winter (${winterMesh.vertexCount})",
            springMesh.vertexCount > winterMesh.vertexCount
        )
    }

    @Test
    fun doorwayCrossRoomAnchorResolvesWhileSealedOrWallBlockedSideRejectsBeforeWalking() {
        val roomOpen = listOf(
            HouseWallSegment("hw_n", -4f, -8f, 4f, -8f, style = "wall"),
            HouseWallSegment("hw_e", 4f, -8f, 4f, -2f, style = "wall"),
            HouseWallSegment("hw_w", -4f, -8f, -4f, -2f, style = "wall"),
            HouseWallSegment(
                id = "hw_s",
                x0 = -4f,
                z0 = -2f,
                x1 = 4f,
                z1 = -2f,
                opening = "door",
                openingOffset = 0.5f,
                openings = listOf(WallOpening("door", 0.5f, 0f)),
                style = "wall"
            )
        )
        val roomSealed = listOf(
            HouseWallSegment("hw_n", -4f, -8f, 4f, -8f, style = "wall"),
            HouseWallSegment("hw_e", 4f, -8f, 4f, -2f, style = "wall"),
            HouseWallSegment("hw_w", -4f, -8f, -4f, -2f, style = "wall"),
            HouseWallSegment("hw_s", -4f, -2f, 4f, -2f, style = "wall")
        )

        // 1. Character outside at (0, 6) taps wall-adjacent indoor fridge facing South into the room
        val indoorFridge = GardenDecor(
            id = "d_fridge_in",
            accessoryId = "retro_fridge",
            posX = Farm3DWorld.worldToNormX(0f),
            posY = Farm3DWorld.worldToNormY(-7.45f),
            rotationDeg = 0.0,
            zone = "house"
        )
        val fridgeCand = Farm3DWorld.standingInteractionAnchor(indoorFridge, 0f, 0.46f, 0.44f, yawOffsetDeg = 180f)
        val openResult = Farm3DWorld.resolveReachableTargetAnchor(
            startX = 0f,
            startZ = 6f,
            startFloor = 1,
            targetX = Farm3DWorld.normToWorldX(indoorFridge.posX),
            targetZ = Farm3DWorld.normToWorldZ(indoorFridge.posY),
            targetFloor = 1,
            candidates = listOf(fridgeCand),
            customWalls = roomOpen,
            floor1BaseWallsOverride = emptyList()
        )
        assertNotNull("Outside player must reach indoor fridge through open door", openResult)
        assertTrue("Landing point must stay inside room", openResult!!.landZ < -2f)
        assertFalse(
            "Landing point must be on same side of wall as target",
            Farm3DWorld.isLineBlockedByWall(
                openResult.landX, openResult.landZ,
                Farm3DWorld.normToWorldX(indoorFridge.posX), Farm3DWorld.normToWorldZ(indoorFridge.posY),
                floor = 1, customWalls = roomOpen, baseWallsOverride = emptyList()
            )
        )

        // 2. Sealed room: exterior player cannot interact (must NOT walk to outside behind North wall)
        val sealedResult = Farm3DWorld.resolveReachableTargetAnchor(
            startX = 0f,
            startZ = 6f,
            startFloor = 1,
            targetX = Farm3DWorld.normToWorldX(indoorFridge.posX),
            targetZ = Farm3DWorld.normToWorldZ(indoorFridge.posY),
            targetFloor = 1,
            candidates = listOf(fridgeCand),
            customWalls = roomSealed,
            floor1BaseWallsOverride = emptyList()
        )
        assertNull("Sealed room must reject interaction before walking", sealedResult)

        // 3. Bed tight against West wall (-4f): West anchor clamps exterior (blocked), East anchor succeeds
        val westBed = GardenDecor(
            id = "d_bed_w",
            accessoryId = "double_bed",
            posX = Farm3DWorld.worldToNormX(-3.82f),
            posY = Farm3DWorld.worldToNormY(-5f),
            rotationDeg = 0.0,
            zone = "house"
        )
        val westCand = Farm3DWorld.interactionAnchor(westBed, -0.46f, 0f, yawOffsetDeg = 0f)
        val eastCand = Farm3DWorld.interactionAnchor(westBed, 0.46f, 0f, yawOffsetDeg = 0f)
        val bedResolved = Farm3DWorld.resolveReachableTargetAnchor(
            startX = 0f,
            startZ = 6f,
            startFloor = 1,
            targetX = -3.82f,
            targetZ = -5f,
            targetFloor = 1,
            candidates = listOf(westCand, eastCand),
            customWalls = roomOpen,
            floor1BaseWallsOverride = emptyList()
        )
        assertNotNull("Open East side of bed should be picked when West side is behind wall", bedResolved)
        assertTrue("Selected bedside anchor must be on interior East side", bedResolved!!.anchor.wx > -3.7f)

        // 3b. Fridge turned to face directly INTO the North wall (-7.6f facing 180 deg -> front anchor across z=-8)
        val wallFacingFridge = indoorFridge.copy(
            posY = Farm3DWorld.worldToNormY(-7.65f),
            rotationDeg = 180.0
        )
        val blockedFront = Farm3DWorld.standingInteractionAnchor(wallFacingFridge, 0f, 0.46f, 0.44f, yawOffsetDeg = 180f)
        val wallFacingRes = Farm3DWorld.resolveReachableTargetAnchor(
            startX = 0f,
            startZ = -4f,
            startFloor = 1,
            targetX = Farm3DWorld.normToWorldX(wallFacingFridge.posX),
            targetZ = Farm3DWorld.normToWorldZ(wallFacingFridge.posY),
            targetFloor = 1,
            candidates = listOf(blockedFront),
            customWalls = roomOpen,
            floor1BaseWallsOverride = emptyList()
        )
        assertNull("Single-front furniture facing into a wall must be rejected", wallFacingRes)

        // 4. Radial pet inside open room vs sealed room, plus Floor 2 stair validation
        val petOpen = Farm3DWorld.resolveReachableTargetAnchor(
            startX = 0f,
            startZ = 6f,
            startFloor = 1,
            targetX = 1.5f,
            targetZ = -5f,
            targetFloor = 1,
            candidates = listOf(InteractionAnchor(1.5f, -5.8f, 0f)),
            customWalls = roomOpen,
            floor1BaseWallsOverride = emptyList(),
            radialFallbackRadius = 0.80f
        )
        assertNotNull("Pet inside room with open door should be reachable", petOpen)

        val petSealed = Farm3DWorld.resolveReachableTargetAnchor(
            startX = 0f,
            startZ = 6f,
            startFloor = 1,
            targetX = 1.5f,
            targetZ = -5f,
            targetFloor = 1,
            candidates = listOf(InteractionAnchor(1.5f, -5.8f, 0f)),
            customWalls = roomSealed,
            floor1BaseWallsOverride = emptyList(),
            radialFallbackRadius = 0.80f
        )
        assertNull("Pet inside sealed room must reject", petSealed)

        val f2TableCand = listOf(InteractionAnchor(-1f, -5f, 0f))
        val f2NoStair = Farm3DWorld.resolveReachableTargetAnchor(
            startX = 0f,
            startZ = -4f,
            startFloor = 1,
            targetX = -1f,
            targetZ = -5.8f,
            targetFloor = 2,
            candidates = f2TableCand,
            customWalls = roomOpen,
            decorItems = emptyList(),
            floor1BaseWallsOverride = emptyList()
        )
        assertNull("Floor 2 item without stair must not resolve", f2NoStair)

        val stair = GardenDecor(
            id = "d_stair",
            accessoryId = "straight_stairs",
            posX = Farm3DWorld.worldToNormX(2f),
            posY = Farm3DWorld.worldToNormY(-5f),
            rotationDeg = 0.0,
            zone = "house"
        )
        val f2WithStair = Farm3DWorld.resolveReachableTargetAnchor(
            startX = 0f,
            startZ = -4f,
            startFloor = 1,
            targetX = -1f,
            targetZ = -5.8f,
            targetFloor = 2,
            candidates = f2TableCand,
            customWalls = roomOpen,
            decorItems = listOf(stair),
            floor1BaseWallsOverride = emptyList()
        )
        assertNotNull("Floor 2 item with stair should resolve", f2WithStair)
        assertEquals(2, f2WithStair!!.reachedFloor)
    }
}

