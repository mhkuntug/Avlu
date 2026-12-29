package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.model.AnchoredBubbleTarget
import com.example.data.model.BarStoolMutationResult
import com.example.data.model.BarStoolSpec
import com.example.data.model.BarStoolStyle
import com.example.data.model.CustomRoofSpec
import com.example.data.model.FLOOR_2_KEY_PREFIX
import com.example.data.model.GardenDecor
import com.example.data.model.HouseWallSegment
import com.example.data.model.KitchenApplianceKind
import com.example.data.model.KitchenCustomSpec
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModularKitchenRules
import com.example.data.model.RoofRect
import com.example.data.model.ServedMeal
import com.example.data.model.WallOpening
import com.example.data.model.resolveSingleBubbleActionKey
import com.example.ui.farm3d.Farm3DKitchenGeometry
import com.example.ui.farm3d.Farm3DWorld
import com.example.ui.farm3d.FarmRoofPolygon
import com.example.ui.screens.ModularKitchenCustomizeControls
import com.example.ui.screens.StructureEditTransformBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HydrogenM3M4M5AndStairsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun counterCustomizeControls_addStackMoveRemoveAndWarnOnFullWidth() {
        var draftRaw by mutableStateOf(ModelCustomSpec(widthScale = 1.0f).encode())
        composeRule.setContent {
            MaterialTheme {
                ModularKitchenCustomizeControls(
                    isCounter = true,
                    draftSpecRaw = draftRaw,
                    decorLevel = 1,
                    sessionKey = "test_counter",
                    onUpdateDraftSpec = { draftRaw = it }
                )
            }
        }

        // Adding oven snaps cleanly under legacy stove (no warning shown)
        composeRule.onNodeWithTag("kitchen_add_oven").performClick()
        composeRule.waitForIdle()
        var decoded = ModelCustomSpec.decode(draftRaw)
        assertEquals(3, decoded.kitchenSpec.appliances.size)
        assertTrue(decoded.kitchenSpec.appliances.any { it.kind == KitchenApplianceKind.OVEN })
        assertEquals(0, composeRule.onAllNodesWithTag("kitchen_customize_warning").fetchSemanticsNodes().size)

        // Move legacy stove right and verify offset updates; remove an appliance and verify deletion
        composeRule.onNodeWithTag("kitchen_slot_legacy_stove").performClick()
        composeRule.waitForIdle()
        val beforeX = ModelCustomSpec.decode(draftRaw).kitchenSpec.appliances
            .first { it.id == "legacy_stove" }.offsetX
        composeRule.onNodeWithTag("kitchen_slot_move_right").performClick()
        composeRule.waitForIdle()
        val afterX = ModelCustomSpec.decode(draftRaw).kitchenSpec.appliances
            .first { it.id == "legacy_stove" }.offsetX
        assertTrue("Expected stove slot to shift right ($beforeX -> $afterX)", afterX > beforeX)

        composeRule.onNodeWithTag("kitchen_slot_remove").performClick()
        composeRule.waitForIdle()
        decoded = ModelCustomSpec.decode(draftRaw)
        assertEquals(2, decoded.kitchenSpec.appliances.size)
        assertTrue(decoded.kitchenSpec.appliances.none { it.id == "legacy_stove" })

        // Narrow counter rejects too many appliances with visible inline warning
        draftRaw = ModelCustomSpec(widthScale = 0.55f).encode()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kitchen_add_dishwasher").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kitchen_customize_warning").assertIsDisplayed()
    }

    @Test
    fun barCustomizeControls_enforcesMinTwoOccupiedAndIndividualStyle() {
        val wideSpec = ModelCustomSpec(
            widthScale = 1.6f,
            kitchenSpec = KitchenCustomSpec(
                stools = listOf(
                    BarStoolSpec("st_1", BarStoolStyle.WOOD_ROUND, -0.7f),
                    BarStoolSpec("st_2", BarStoolStyle.PADDED_BACK, 0.7f)
                )
            )
        ).encode()
        var draftRaw by mutableStateOf(wideSpec)
        var occupied by mutableStateOf(setOf("st_1"))

        composeRule.setContent {
            MaterialTheme {
                ModularKitchenCustomizeControls(
                    isCounter = false,
                    draftSpecRaw = draftRaw,
                    occupiedStoolIds = occupied,
                    sessionKey = "test_bar",
                    onUpdateDraftSpec = { draftRaw = it }
                )
            }
        }

        // Min-2 stool rule blocks removal and shows warning
        composeRule.onNodeWithTag("bar_stool_remove").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kitchen_customize_warning").assertExists()

        // Add stool succeeds -> 3 stools
        composeRule.onNodeWithTag("bar_add_stool_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(3, ModelCustomSpec.decode(draftRaw).kitchenSpec.stools.size)

        // Update style of st_1 to SAGE_CUSHION
        composeRule.onNodeWithTag("bar_stool_st_1").performClick()
        composeRule.onNodeWithTag("bar_stool_style_sage_cushion").performClick()
        composeRule.waitForIdle()
        val st1 = ModelCustomSpec.decode(draftRaw).kitchenSpec.stools.first { it.id == "st_1" }
        assertEquals(BarStoolStyle.SAGE_CUSHION, st1.style)

        // Occupied stool blocks removal with warning even when total > 2
        composeRule.onNodeWithTag("bar_stool_remove").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kitchen_customize_warning").assertExists()
        assertEquals(3, ModelCustomSpec.decode(draftRaw).kitchenSpec.stools.size)

        // Unoccupied stool removes cleanly back to 2
        occupied = emptySet()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bar_stool_st_2").performClick()
        composeRule.onNodeWithTag("bar_stool_remove").performClick()
        composeRule.waitForIdle()
        assertEquals(2, ModelCustomSpec.decode(draftRaw).kitchenSpec.stools.size)
    }

    @Test
    fun structureEditTransformBar_triggersHipStyleAndVerandaExtend() {
        val lRoof = CustomRoofSpec(
            id = "rf_l_ui",
            minX = 0f,
            maxX = 8f,
            minZ = 0f,
            maxZ = 8f,
            style = "gable_x",
            colorId = "brick",
            floor = 1,
            isAutoContour = true,
            footprintRects = listOf(
                RoofRect(0f, 4f, 0f, 4f),
                RoofRect(0f, 8f, 4f, 8f)
            )
        )
        val edges = FarmRoofPolygon.computeContourEdges(lRoof)
        var pickedStyle = ""
        var extendedEdge: FarmRoofPolygon.RoofContourEdge? = null

        composeRule.setContent {
            MaterialTheme {
                StructureEditTransformBar(
                    title = "Çatı Seçili",
                    subtitle = "Kırma çatı veya veranda uzatma",
                    canNudge = true,
                    canDelete = true,
                    roofStyleId = lRoof.style,
                    roofColorId = lRoof.colorId,
                    roofContourEdges = edges,
                    onSelectRoofStyle = { pickedStyle = it },
                    onExtendRoofEdge = { extendedEdge = it },
                    onNudge = { _, _ -> },
                    onDelete = {},
                    onDone = {}
                )
            }
        }

        composeRule.onNodeWithTag("roof_style_hip").performClick()
        assertEquals("hip", pickedStyle)

        val firstSorted = edges.sortedWith(
            compareByDescending<FarmRoofPolygon.RoofContourEdge> { it.isConcave }
                .thenByDescending { it.isManualExtension }
                .thenByDescending { it.length }
        ).first()
        composeRule.onNodeWithTag("roof_extend_${firstSorted.side.name.lowercase()}_0").performClick()
        assertNotNull(extendedEdge)
        assertTrue(extendedEdge!!.isConcave)
    }

    @Test
    fun customRoofSpecTranslatedMovesAutoAndManualVerandaRects() {
        val roof = CustomRoofSpec(
            id = "rf_tr",
            minX = 0f,
            maxX = 8f,
            minZ = 0f,
            maxZ = 8f,
            style = "hip",
            colorId = "brick",
            floor = 1,
            isAutoContour = true,
            footprintRects = listOf(RoofRect(0f, 4f, 0f, 4f)),
            manualExtensionRects = listOf(RoofRect(4f, 6f, 2f, 4f))
        )
        val moved = roof.translated(2.5f, -1.0f)
        assertEquals(2.5f, moved.minX, 0.001f)
        assertEquals(10.5f, moved.maxX, 0.001f)
        assertEquals(-1.0f, moved.minZ, 0.001f)
        assertEquals(2.5f, moved.footprintRects.single().minX, 0.001f)
        assertEquals(6.5f, moved.manualExtensionRects.single().minX, 0.001f)
        assertEquals(8.5f, moved.manualExtensionRects.single().maxX, 0.001f)
    }

    @Test
    fun customWallsToBoxes_respectsExteriorTopologyAndWalkableOpenings() {
        val openWalkable = ModelCustomSpec(widthScale = 1.6f, heightScale = 1.65f).encode()
        val frenchBalconySpec = ModelCustomSpec(
            widthScale = 1.6f,
            heightScale = 1.65f,
            windowSpec = com.example.data.model.WindowSpec(hasFrenchBalcony = true)
        ).encode()
        val extWalkableWall = HouseWallSegment(
            id = "w_ext_walk", x0 = 0f, z0 = 0f, x1 = 4f, z1 = 0f, floor = 1,
            openings = listOf(WallOpening(kind = "window", offset = 0.5f, sillHeight = 0.05f, customSpec = openWalkable))
        )
        val extBalconyWall = HouseWallSegment(
            id = "w_ext_fb", x0 = 0f, z0 = 8f, x1 = 4f, z1 = 8f, floor = 1,
            openings = listOf(WallOpening(kind = "window", offset = 0.5f, sillHeight = 0.05f, customSpec = frenchBalconySpec))
        )
        val intDividerWithFbToken = HouseWallSegment(
            id = "w_int", x0 = 0f, z0 = 4f, x1 = 4f, z1 = 4f, floor = 1,
            openings = listOf(WallOpening(kind = "window", offset = 0.5f, sillHeight = 0.05f, customSpec = frenchBalconySpec))
        )
        val perimeterAndDivider = listOf(
            extWalkableWall,
            extBalconyWall,
            intDividerWithFbToken,
            HouseWallSegment("w_west", 0f, 0f, 0f, 8f, floor = 1),
            HouseWallSegment("w_east", 4f, 0f, 4f, 8f, floor = 1)
        )
        val boxes = Farm3DWorld.customWallsToBoxes(
            customWalls = perimeterAndDivider,
            openWindowKeys = setOf("w_ext_walk:w:0", "w_ext_fb:w:0", "w_int:w:0")
        )
        // Walkable exterior window splits cleanly; exterior window with French balcony railing stays solid;
        // interior divider ignores exterior-only French balcony flag and remains passable when opened.
        assertFalse(boxes.any { 2f in it.minX..it.maxX && 0f in it.minZ..it.maxZ })
        assertTrue(boxes.any { 2f in it.minX..it.maxX && 8f in it.minZ..it.maxZ })
        assertFalse(boxes.any { 2f in it.minX..it.maxX && 4f in it.minZ..it.maxZ })
    }

    @Test
    fun kitchenBarBubbleActionAndFacingYawAndCollisionScaleWorkTogether() {
        val bar = GardenDecor(
            id = "bar_x",
            accessoryId = "kitchen_bar",
            rotationDeg = 90.0,
            customSpec = ModelCustomSpec(widthScale = 1.8f).encode()
        )
        val target = AnchoredBubbleTarget.Decor(bar, 0f, 1.5f, 0f)
        assertEquals("bar_sit", resolveSingleBubbleActionKey(target, servedMealsByTarget = emptyMap()))
        val stocked = mapOf("kitchen_bar" to listOf(ServedMeal("m1", "tea", "Çay", "kitchen_bar", servings = 1)))
        assertNull(resolveSingleBubbleActionKey(target, servedMealsByTarget = stocked))

        val barYaw = Farm3DWorld.facingYawForDecorAction(bar, "sit_bench")
        assertEquals(-90f, barYaw, 0.5f)

        val defaultBarBox = Farm3DWorld.decorCollisionBox(GardenDecor(id = "b0", accessoryId = "kitchen_bar"))!!
        val wideBarBox = Farm3DWorld.decorCollisionBox(bar)!!
        val defaultSpanZ = defaultBarBox.maxZ - defaultBarBox.minZ
        val wideSpanZ = wideBarBox.maxZ - wideBarBox.minZ
        assertTrue("Scaled bar collision span ($wideSpanZ) must exceed default ($defaultSpanZ)", wideSpanZ > defaultSpanZ * 1.5f)

        // Expand width via syncBarStoolsForWidth or add stools across wide 2.6x bar up to MAX_BAR_STOOLS = 6
        val wideBarW = ModularKitchenRules.barWidthFor(2.6f)
        var spec = KitchenCustomSpec(
            stools = listOf(
                BarStoolSpec("st_1", BarStoolStyle.WOOD_ROUND, -2.4f),
                BarStoolSpec("st_2", BarStoolStyle.WOOD_ROUND, 2.4f)
            )
        )
        while (spec.stools.size < ModularKitchenRules.MAX_BAR_STOOLS) {
            val res = ModularKitchenRules.addBarStool(spec, wideBarW)
            assertTrue("Expected Ok adding stool #${spec.stools.size + 1}, got $res", res is BarStoolMutationResult.Ok)
            spec = spec.copy(stools = (res as BarStoolMutationResult.Ok).stools)
        }
        assertEquals(ModularKitchenRules.MAX_BAR_STOOLS, spec.stools.size)
        val overflow = ModularKitchenRules.addBarStool(spec, wideBarW)
        assertTrue(overflow is BarStoolMutationResult.Rejected)

        val fullBar = bar.copy(customSpec = ModelCustomSpec(widthScale = 2.6f, kitchenSpec = spec).encode())
        assertEquals(ModularKitchenRules.MAX_BAR_STOOLS, Farm3DKitchenGeometry.barStoolSeatAnchors(fullBar).size)
    }

    @Test
    fun builtFloorCount_supportsUpperFloorsIndependentOfDialog() {
        val oneFloor = Farm3DWorld.builtFloorCount(
            houseFloorsData = mapOf("0,0" to "oak"),
            houseWallsData = emptyList(),
            decorItems = emptyList()
        )
        assertEquals(1, oneFloor)
        val twoFloors = Farm3DWorld.builtFloorCount(
            houseFloorsData = mapOf("0,0" to "oak", "${FLOOR_2_KEY_PREFIX}0,0" to "oak"),
            houseWallsData = emptyList(),
            decorItems = emptyList()
        )
        assertEquals(2, twoFloors)
    }
}
