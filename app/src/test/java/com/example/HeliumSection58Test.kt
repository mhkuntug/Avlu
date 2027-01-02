package com.example

import com.example.data.model.BuildToolMode
import com.example.data.model.FOREST_TREE_GEN_KEY
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenPlot
import com.example.data.model.HouseWallSegment
import com.example.data.model.TesterGardenSeed
import com.example.data.model.withIncrementedForestTreeGen
import com.example.data.model.FarmSeason
import com.example.ui.farm3d.Farm3DMeshBuilder
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.Farm3DWorldModels
import com.example.ui.farm3d.FarmWallGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HeliumSection58Test {

    @Test
    fun overlappingWallMerge_preservesExistingIdAndColor_andSkipsParallelWalls() {
        val existing = HouseWallSegment(
            id = "w_existing_1",
            x0 = 0f, z0 = 0f, x1 = 4f, z1 = 0f,
            colorId = "sage",
            isExterior = false
        )
        val overlap = HouseWallSegment(
            id = "w_new_2",
            x0 = 2f, z0 = 0f, x1 = 6f, z1 = 0f,
            colorId = "cream",
            isExterior = true
        )
        val merged = FarmWallGeometry.mergeCollinearWalls(
            walls = listOf(existing, overlap),
            targetWallId = overlap.id,
            preferExistingId = true
        )
        assertEquals(1, merged.size)
        assertEquals("w_existing_1", merged[0].id)
        assertEquals("sage", merged[0].colorId)
        assertFalse(merged[0].isExterior)
        assertEquals(0f, merged[0].x0, 0.01f)
        assertEquals(6f, merged[0].x1, 0.01f)

        // Base house wall (`hw_*`) must never be silently swallowed by an overlapping custom wall
        val baseHouse = existing.copy(id = "hw_base_1")
        val keptBase = FarmWallGeometry.mergeCollinearWalls(
            walls = listOf(baseHouse, overlap),
            targetWallId = overlap.id,
            preferExistingId = true
        )
        assertEquals(2, keptBase.size)
        assertTrue(keptBase.any { it.id == "hw_base_1" && it.colorId == "sage" })

        // Nearby parallel wall > COLLINEAR_TOL (0.08f) must NOT be deleted/swallowed
        val parallel = HouseWallSegment(
            id = "w_parallel",
            x0 = 0f, z0 = 0.14f, x1 = 4f, z1 = 0.14f,
            colorId = "cream"
        )
        val keptBoth = FarmWallGeometry.mergeCollinearWalls(
            walls = listOf(existing, parallel),
            targetWallId = parallel.id,
            preferExistingId = true
        )
        assertEquals(2, keptBoth.size)
    }

    @Test
    fun fenceGateNeverMerges_andOpensCollisionWhenInOpenGateIds() {
        val westNorth = HouseWallSegment(id = "f_wn", x0 = 8.2f, z0 = 6.0f, x1 = 8.2f, z1 = 8.1f, style = "fence_wood", height = 1.05f)
        val gate = HouseWallSegment(id = "f_gate", x0 = 8.2f, z0 = 8.1f, x1 = 8.2f, z1 = 9.7f, style = "fence_gate", height = 1.05f)
        val westSouth = HouseWallSegment(id = "f_ws", x0 = 8.2f, z0 = 9.7f, x1 = 8.2f, z1 = 11.8f, style = "fence_wood", height = 1.05f)
        val walls = listOf(westNorth, gate, westSouth)

        val merged = FarmWallGeometry.mergeCollinearWalls(walls, gate.id, preferExistingId = true)
        assertEquals(3, merged.size)
        assertTrue(merged.any { it.id == "f_gate" && it.isFenceGate })

        val closedBoxes = Farm3DWorld.customWallsToBoxes(walls, openGateIds = emptySet())
        val openBoxes = Farm3DWorld.customWallsToBoxes(walls, openGateIds = setOf("f_gate"))
        assertEquals(closedBoxes.size - 1, openBoxes.size)
        assertFalse(openBoxes.any { it.minZ <= 8.9f && it.maxZ >= 8.9f && it.minX <= 8.2f && it.maxX >= 8.2f })
        assertTrue(closedBoxes.any { it.minZ <= 8.9f && it.maxZ >= 8.9f && it.minX <= 8.2f && it.maxX >= 8.2f })
        assertEquals("fence_gate", BuildToolMode.FENCE_GATE.barrierStyleId)
        assertTrue(BuildToolMode.FENCE_GATE.isOutdoorBarrierTool)
    }

    @Test
    fun barrierTopology_createsSingleJunctionNodeForTAndCrossIntersections() {
        val horiz = HouseWallSegment(id = "h1", x0 = 0f, z0 = 2f, x1 = 6f, z1 = 2f, style = "fence_white", height = 1.0f)
        val vert = HouseWallSegment(id = "v1", x0 = 3f, z0 = 0f, x1 = 3f, z1 = 4f, style = "fence_wood", height = 1.05f)
        val topo = FarmWallGeometry.computeBarrierTopology(listOf(horiz, vert), emptySet())

        // Cross center (3, 2) must appear exactly once as a shared node with dominant style fence_wood
        val centerNodes = topo.nodes.filter {
            kotlin.math.abs(it.x - 3f) < 0.05f && kotlin.math.abs(it.z - 2f) < 0.05f
        }
        assertEquals(1, centerNodes.size)
        assertEquals("fence_wood", centerNodes[0].style)
        assertEquals(4, centerNodes[0].degree)
        // Both intersecting runs split into 2 clean interior spans around (3, 2)
        assertEquals(2, topo.spansByWallId["h1"]?.size)
        assertEquals(2, topo.spansByWallId["v1"]?.size)
    }

    @Test
    fun testerSeedSheepPasture_enclosesTwoSheepAndIsDetectedByEnclosureFinder() {
        val chat = TesterGardenSeed.createChat()
        val walls = chat.houseWallsData.mapNotNull { HouseWallSegment.decode(it) }
        val gate = walls.firstOrNull { it.id == "pen_sheep_gate" }
        assertTrue("Expected pen_sheep_gate in TesterGardenSeed", gate != null && gate.isFenceGate)

        val enclosures = Farm3DWorld.findGatedEnclosures(walls)
        assertTrue("Expected gated sheep pasture enclosure", enclosures.isNotEmpty())
        val sheepPen = enclosures.first { it.gate.id == "pen_sheep_gate" }
        // Outward normal from west-facing gate points west (outX < gateMidX)
        assertTrue(sheepPen.outX < sheepPen.gateMidX)

        val sheep = TesterGardenSeed.createPets().filter { it.species == "sheep" }
        assertTrue("Expected at least 2 seeded sheep", sheep.size >= 2)
        for (s in sheep) {
            val wx = Farm3DWorld.normToWorldX(s.posX)
            val wz = Farm3DWorld.normToWorldZ(s.posY)
            assertTrue("Sheep ${s.name} should start inside pen ($wx, $wz)", wx in sheepPen.minX..sheepPen.maxX && wz in sheepPen.minZ..sheepPen.maxZ)
        }
    }

    @Test
    fun bittenCropNamesAndGeometry_workForPumpkinAndOtherCrops() {
        assertEquals("Yenmiş Bal Kabağı", GardenCatalog.plotDisplayName("pumpkin", bitten = true))
        assertEquals("Bal Kabağı", GardenCatalog.plotDisplayName("pumpkin", bitten = false))
        assertTrue(GardenCatalog.plotDisplayTitleWithEmoji("pumpkin", bitten = true).contains("Yenmiş"))

        val normalPlot = GardenPlot(id = "slot_1", slotIndex = 1L, soilState = "tilled", species = "pumpkin", stage = 3L, hydration = 90L, bitten = false)
        val bittenPlot = normalPlot.copy(bitten = true)
        val bNormal = Farm3DMeshBuilder()
        val bBitten = Farm3DMeshBuilder()
        Farm3DWorldModels.buildFarmFieldAndCrops(bNormal, listOf(normalPlot), nowMs = 1000L, animTime = 0f)
        Farm3DWorldModels.buildFarmFieldAndCrops(bBitten, listOf(bittenPlot), nowMs = 1000L, animTime = 0f)
        assertTrue("Bitten crop should render additional bite/crumb geometry", bBitten.vertexCount > bNormal.vertexCount)
    }

    @Test
    fun forestTreeStump_staysAtCutSpotWhenFallenAndAfterChop_andBarkMatchesSpecies() {
        val tree = Farm3DWorld.FOREST_TREES.first()
        val initCut = emptyMap<String, Long>()
        val spot0 = Farm3DWorld.forestTreeLivePos(tree, initCut)

        // Step 1: fellForestTree sets raw = -nowMs (without incrementing gen)
        val fallenCut = mapOf(tree.id to -5_000L)
        val fallenStump = Farm3DWorld.forestTreeStumpPos(tree, fallenCut)
        assertEquals("Fallen tree stump must stay at cut livePos (spot 0)", spot0.x, fallenStump.x, 0.001f)
        assertEquals("Fallen tree stump must stay at cut livePos (spot 0)", spot0.z, fallenStump.z, 0.001f)

        // Step 2: chopForestTree increments gen and sets raw = nowMs + regrowth
        val nextPacked = withIncrementedForestTreeGen(fallenCut, tree.id)
        val choppedCut = mapOf(tree.id to 999_999_999L, FOREST_TREE_GEN_KEY to nextPacked)
        val postChopStump = Farm3DWorld.forestTreeStumpPos(tree, choppedCut)
        val nextLiveSpot = Farm3DWorld.forestTreeLivePos(tree, choppedCut)
        assertEquals("After chopping, stump must remain anchored at original cut spot", spot0.x, postChopStump.x, 0.001f)
        assertEquals("After chopping, stump must remain anchored at original cut spot", spot0.z, postChopStump.z, 0.001f)
        assertNotEquals("Regrowing sapling shifts beside stump", postChopStump, nextLiveSpot)

        // Bark check across pine & deciduous trees
        val pineTree = Farm3DWorld.FOREST_TREES.firstOrNull { it.species == "pine" } ?: tree
        val pineBark = Farm3DWorldModels.forestTreeBarkAndHeartwood(pineTree, FarmSeason.SPRING)
        assertFalse(pineBark.third)
        val bStump = Farm3DMeshBuilder()
        Farm3DWorldModels.buildForestGrove(bStump, FarmSeason.SUMMER, choppedCut, nowMs = 1_000L)
        assertTrue(bStump.vertexCount > 0)
    }
}
