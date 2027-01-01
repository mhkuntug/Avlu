package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CustomRoofSpec
import com.example.data.model.FarmSeason
import com.example.data.model.GardenDecor
import com.example.data.model.HouseWallSegment
import com.example.data.model.WallOpening
import com.example.ui.farm3d.Farm3DActorCatalog
import com.example.ui.farm3d.Farm3DActorModels
import com.example.ui.farm3d.Farm3DGltfCache
import com.example.ui.farm3d.Farm3DGltfParser
import com.example.ui.farm3d.Farm3DMeshBuilder
import com.example.ui.farm3d.Farm3DSkinnedActorRenderer
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.NatureVarietyCatalog
import com.example.ui.farm3d.Ray3D
import com.example.ui.farm3d.ResolvedActorSockets
import com.example.ui.farm3d.Vec3
import com.example.ui.farm3d.WHEELBARROW_LOAD_RANGE
import com.example.ui.farm3d.resolveHeldPropName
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
class HeliumCoreMechanicsTest {

    @Test
    fun malePeasantKeepsForearmsAndHandsVisibleWhileRangerOccludesArms() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bodyAsset = Farm3DGltfParser.parseFromAssets(context.assets, Farm3DActorCatalog.specFor("body_male")!!)
        val peasantAsset = Farm3DGltfParser.parseFromAssets(context.assets, Farm3DActorCatalog.specFor("male_peasant")!!)
        val rangerAsset = Farm3DGltfParser.parseFromAssets(context.assets, Farm3DActorCatalog.specFor("male_ranger")!!)

        val rig = bodyAsset.rig!!
        val renderer = Farm3DSkinnedActorRenderer(Farm3DGltfCache())

        val peasantMask = renderer.buildOccludedJointMask(rig, listOf(peasantAsset))!!
        val rangerMask = renderer.buildOccludedJointMask(rig, listOf(rangerAsset))!!

        val upperL = rig.findJointIndex("upperarm_l")
        val lowerL = rig.findJointIndex("lowerarm_l")
        val lowerR = rig.findJointIndex("lowerarm_r")
        val handL = rig.findJointIndex("hand_l")
        val handR = rig.findJointIndex("hand_r")
        assertTrue(upperL >= 0 && lowerL >= 0 && lowerR >= 0 && handL >= 0 && handR >= 0)

        assertTrue("male_peasant occludes upper arm sleeve", peasantMask[upperL])
        assertFalse("male_peasant must keep left forearm visible", peasantMask[lowerL])
        assertFalse("male_peasant must keep right forearm visible", peasantMask[lowerR])
        assertFalse("male_peasant must keep left hand visible", peasantMask[handL])
        assertFalse("male_peasant must keep right hand visible", peasantMask[handR])

        assertTrue("male_ranger occludes forearm", rangerMask[lowerL])
        assertTrue("male_ranger occludes hand", rangerMask[handL])

        renderer.clear()
    }

    @Test
    fun wateringCanTakesPriorityOverBucketAndMovementDuringWateringActions() {
        for (action in listOf("water_crop", "water", "fill_corner_bowl")) {
            assertEquals(
                "watering_can must show for $action even with bucket charge and moving",
                "watering_can",
                resolveHeldPropName(
                    isRiding = false,
                    isPushingWheelbarrow = false,
                    hasWaterBucket = true,
                    hasRemote = false,
                    isMoving = true,
                    action = action,
                    rawAction = action
                )
            )
        }
        assertEquals(
            "water_bucket shows when idle with bucket charge outside watering actions",
            "water_bucket",
            resolveHeldPropName(
                isRiding = false,
                isPushingWheelbarrow = false,
                hasWaterBucket = true,
                hasRemote = false,
                isMoving = false,
                action = "idle"
            )
        )
        assertNull(
            resolveHeldPropName(
                isRiding = true,
                isPushingWheelbarrow = false,
                hasWaterBucket = true,
                hasRemote = false,
                isMoving = true,
                action = "water_crop"
            )
        )
    }

    @Test
    fun skinnedBathFoamStaysFrontOnlyWithoutBackWrap() {
        val sockets = ResolvedActorSockets(
            pelvis = Vec3(0f, 0.90f, 0f),
            chest = Vec3(0f, 1.13f, 0f),
            upperChest = Vec3(0f, 1.28f, 0f)
        )
        val b = Farm3DMeshBuilder(2048)
        Farm3DActorModels.buildSkinnedBathTowelAndSuds(
            b = b,
            sockets = sockets,
            yawDeg = 0f,
            isFemale = true,
            isInWater = false,
            animTime = 0f
        )
        val pick = b.pickMesh(0)
        assertNotNull("Expected foam geometry for bathing female", pick)

        // Shooting forward along +Z from behind should only strike the front patch (z > 0.01f), never a back wrap (z < -0.02f)
        val pelvisHit = pick!!.hit(Ray3D(Vec3(0f, 0.90f, -1f), Vec3(0f, 0f, 1f)))
        assertNotNull("Expected front pelvis foam coverage", pelvisHit)
        val pelvisHitZ = -1f + pelvisHit!!
        assertTrue("Pelvis foam must sit on front only (hitZ=$pelvisHitZ)", pelvisHitZ > 0.01f)

        val chestHit = pick.hit(Ray3D(Vec3(0f, 1.23f, -1f), Vec3(0f, 0f, 1f)))
        assertNotNull("Expected front chest foam coverage for female", chestHit)
        val chestHitZ = -1f + chestHit!!
        assertTrue("Chest foam must sit on front only (hitZ=$chestHitZ)", chestHitZ > 0.01f)

        // Rear lower torso/midriff check — no rear waist band wrapping behind character
        val maleBuilder = Farm3DMeshBuilder(1024)
        Farm3DActorModels.buildSkinnedBathTowelAndSuds(
            b = maleBuilder,
            sockets = sockets,
            yawDeg = 0f,
            isFemale = false,
            isInWater = false,
            animTime = 0f
        )
        val malePick = maleBuilder.pickMesh(0)!!
        assertNull("Male should have bare upper chest", malePick.hit(Ray3D(Vec3(0f, 1.23f, -1f), Vec3(0f, 0f, 1f))))
        val malePelvisHit = malePick.hit(Ray3D(Vec3(0f, 0.90f, -1f), Vec3(0f, 0f, 1f)))
        assertNotNull(malePelvisHit)
        assertTrue("Male pelvis foam must be front-only", (-1f + malePelvisHit!!) > 0.01f)
    }

    @Test
    fun seasonalLeafDensityAndMapleTintRespectDeciduousAndEvergreenCycles() {
        assertTrue(NatureVarietyCatalog.isEvergreenAccessory("pine_tree_1"))
        assertTrue(NatureVarietyCatalog.isEvergreenAccessory("cypress_tree"))
        assertTrue(NatureVarietyCatalog.isEvergreenAccessory("bush_boxwood"))
        assertFalse(NatureVarietyCatalog.isEvergreenAccessory("oak_tree"))
        assertFalse(NatureVarietyCatalog.isEvergreenAccessory("bush_rose"))

        // Evergreens stay full density year-round
        for (season in FarmSeason.entries) {
            assertEquals(1.0f, NatureVarietyCatalog.seasonalLeafDensity("pine_tree_1", season), 0.001f)
            assertEquals(1.0f, NatureVarietyCatalog.seasonalLeafDensity("bush_boxwood", season), 0.001f)
        }

        // Deciduous trees & bushes thin in autumn, go bare in winter, regrow in spring, full in summer
        assertEquals(0.0f, NatureVarietyCatalog.seasonalLeafDensity("oak_tree", FarmSeason.WINTER), 0.001f)
        assertEquals(0.0f, NatureVarietyCatalog.seasonalLeafDensity("bush_rose", FarmSeason.WINTER), 0.001f)
        assertTrue(NatureVarietyCatalog.seasonalLeafDensity("oak_tree", FarmSeason.AUTUMN) in 0.3f..0.65f)
        assertTrue(NatureVarietyCatalog.seasonalLeafDensity("oak_tree", FarmSeason.SPRING) in 0.55f..0.85f)
        assertEquals(1.0f, NatureVarietyCatalog.seasonalLeafDensity("oak_tree", FarmSeason.SUMMER), 0.001f)

        // Golden maple stays green in spring/summer and turns golden-warm only in autumn
        val summerTint = NatureVarietyCatalog.placedFoliageTint("m1", "maple_tree_golden", FarmSeason.SUMMER)!!
        val springTint = NatureVarietyCatalog.placedFoliageTint("m1", "maple_tree_golden", FarmSeason.SPRING)!!
        val autumnTint = NatureVarietyCatalog.placedFoliageTint("m1", "maple_tree_golden", FarmSeason.AUTUMN)!!
        assertTrue("Summer golden maple should be greener than red", summerTint.g > summerTint.r)
        assertTrue("Spring golden maple should be greener than red", springTint.g > springTint.r)
        assertTrue("Autumn golden maple should turn warm red/gold", autumnTint.r > autumnTint.g)
    }

    @Test
    fun outdoorBarriersEncodeDecodeAndStayExcludedFromConcreteFloodFill() {
        val fence = HouseWallSegment(
            id = "f1",
            x0 = -6f,
            z0 = 4f,
            x1 = -2f,
            z1 = 4f,
            colorId = "wood",
            floor = 1,
            height = HouseWallSegment.naturalHeightForStyle("fence_wood"),
            style = "fence_wood"
        )
        assertTrue(fence.isOutdoorBarrier)
        val decoded = HouseWallSegment.decode(fence.encode())
        assertNotNull(decoded)
        assertEquals("fence_wood", decoded!!.style)
        assertEquals(1.05f, decoded.height, 0.02f)
        assertTrue(decoded.isOutdoorBarrier)

        // Closed square made exclusively of garden walls must NOT generate indoor concrete flooring
        val yardLoop = listOf(
            HouseWallSegment("gw1", -10f, 6f, -6f, 6f, style = "garden_wall", height = 1.15f),
            HouseWallSegment("gw2", -6f, 6f, -6f, 10f, style = "garden_wall", height = 1.15f),
            HouseWallSegment("gw3", -6f, 10f, -10f, 10f, style = "garden_wall", height = 1.15f),
            HouseWallSegment("gw4", -10f, 10f, -10f, 6f, style = "hedge_fence", height = 1.25f)
        )
        assertTrue(
            "Outdoor fences/garden walls must not trigger concrete indoor flooring",
            Farm3DWorld.computeEnclosedConcreteCells(yardLoop).isEmpty()
        )
    }

    @Test
    fun lineOfSightBlockedBySolidWallButClearThroughDoorAndLowFence() {
        val solidWall = listOf(HouseWallSegment("w1", -4f, 6f, 4f, 6f, style = "wall"))
        assertTrue(
            "Solid wall must block interaction behind it",
            Farm3DWorld.isLineBlockedByWall(0f, 4f, 0f, 8f, floor = 1, customWalls = solidWall, baseWallsOverride = emptyList())
        )

        val doorWall = listOf(
            HouseWallSegment(
                id = "w2",
                x0 = -4f,
                z0 = 6f,
                x1 = 4f,
                z1 = 6f,
                opening = "door",
                openingOffset = 0.5f,
                openings = listOf(WallOpening("door", 0.5f, 0f)),
                style = "wall"
            )
        )
        assertFalse(
            "Open door span should allow line of sight",
            Farm3DWorld.isLineBlockedByWall(0f, 4f, 0f, 8f, floor = 1, customWalls = doorWall, baseWallsOverride = emptyList())
        )

        val fenceWall = listOf(HouseWallSegment("f2", -4f, 6f, 4f, 6f, style = "fence_wood", height = 1.05f))
        assertFalse(
            "Low outdoor fence must not block interaction",
            Farm3DWorld.isLineBlockedByWall(0f, 4f, 0f, 8f, floor = 1, customWalls = fenceWall, baseWallsOverride = emptyList())
        )
    }

    @Test
    fun forestFellingHelpersAndWoodshedSideParkingBehaveCorrectly() {
        assertEquals(8.0f, WHEELBARROW_LOAD_RANGE, 0.001f)
        assertTrue(Farm3DWorld.isForestTreeFallen(-1_000L))
        assertFalse(Farm3DWorld.isForestTreeFallen(0L))
        assertFalse(Farm3DWorld.isForestTreeFallen(5_000L))
        assertTrue(Farm3DWorld.isForestTreeStump(5_000L, 1_000L))

        val smallDur = Farm3DWorld.forestChopDurationMs(1.00f)
        val bigDur = Farm3DWorld.forestChopDurationMs(1.74f)
        assertTrue("Larger forest trees must take longer to chop ($bigDur > $smallDur)", bigDur > smallDur)
        assertTrue(Farm3DWorld.forestLogYield(1.74f) > Farm3DWorld.forestLogYield(1.00f))

        val woodshed = GardenDecor(id = "ws_1", accessoryId = "woodshed", posX = 0.25, posY = 0.72, zone = "garden")
        val shedBox = Farm3DWorld.decorCollisionBox(woodshed)!!
        val spot = Farm3DWorld.findWoodshedUnloadSpot(woodshed, otherWalls = listOf(shedBox), baseWallsOverride = emptyList())
        val insideShed = spot.x > shedBox.minX && spot.x < shedBox.maxX && spot.z > shedBox.minZ && spot.z < shedBox.maxZ
        assertFalse("Unload parking spot must never lie inside woodshed", insideShed)
        assertFalse("Unload parking spot must not collide with woodshed", Farm3DWorld.isBlockedByWall(spot.x, spot.z, 0.45f, listOf(shedBox), emptyList()))
    }

    @Test
    fun horseEntryBlockedInRoofedHouseButAllowedOutsideAndInUnroofedCourtyard() {
        // Outside house footprint
        assertTrue(Farm3DWorld.canHorseEnterDestination(-10f, 8f, emptyList(), emptyList(), hox = 0f, hoz = 0f))

        // Inside house without courtyard walls
        assertFalse(Farm3DWorld.canHorseEnterDestination(0f, -5.5f, emptyList(), emptyList(), hox = 0f, hoz = 0f))

        // Inside house WITH interior courtyard walls and NO roof over `(0f, -5.5f)`
        val interiorWall = listOf(HouseWallSegment("cw1", -1.5f, -7f, -1.5f, -4f, style = "wall", floor = 1))
        assertTrue(Farm3DWorld.canHorseEnterDestination(0f, -5.5f, interiorWall, emptyList(), hox = 0f, hoz = 0f))

        // Same interior point WITH a roof covering it must remain blocked
        val roof = listOf(
            CustomRoofSpec(id = "r1", minX = -6f, maxX = 6f, minZ = -10f, maxZ = -1f, floor = 1, style = "gable")
        )
        assertFalse(Farm3DWorld.canHorseEnterDestination(0f, -5.5f, interiorWall, roof, hox = 0f, hoz = 0f))
    }
}
