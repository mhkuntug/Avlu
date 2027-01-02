package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.BuildToolMode
import com.example.data.model.HouseWallSegment
import com.example.data.model.TesterGardenSeed
import com.example.ui.farm3d.FarmRoofPolygon
import com.example.ui.screens.BuildToolsOverlayBar
import com.example.ui.screens.StructureEditTransformBar
import com.example.viewmodel.GardenViewModel
import com.example.viewmodel.addCustomRoofAt
import com.example.viewmodel.commitCustomWall
import com.example.viewmodel.updateCustomRoofDetailLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HydrogenSection62Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun buildToolsOverlayBar_showsRoofDetailSelectorAndUpdatesHint() {
        var mode by mutableStateOf(BuildToolMode.WALL)
        var detailLevel by mutableIntStateOf(3)

        composeRule.setContent {
            MaterialTheme {
                BuildToolsOverlayBar(
                    activeMode = mode,
                    selectedFloorStyle = "oak",
                    warningText = null,
                    onSelectMode = { mode = it },
                    onSelectFloorStyle = {},
                    selectedRoofDetailLevel = detailLevel,
                    onSelectRoofDetailLevel = { detailLevel = it }
                )
            }
        }

        // Hidden while wall tool is active
        composeRule.onNodeWithTag("build_roof_detail_row").assertDoesNotExist()

        // Switch to Roof tab -> Gable roof
        composeRule.onNodeWithTag("build_tab_roof").performClick()
        composeRule.waitForIdle()
        assertEquals(BuildToolMode.ROOF, mode)

        composeRule.onNodeWithTag("build_roof_detail_row").assertIsDisplayed()
        composeRule.onNodeWithTag("build_roof_detail_1").assertIsDisplayed().assertTextContains("1 · Kaba")
        composeRule.onNodeWithTag("build_roof_detail_2").assertIsDisplayed().assertTextContains("2 · Dengeli")
        composeRule.onNodeWithTag("build_roof_detail_3").assertIsDisplayed().assertTextContains("3 · Detaylı")
        composeRule.onNodeWithText("3·Detaylı", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("build_roof_detail_1").performClick()
        composeRule.waitForIdle()
        assertEquals(1, detailLevel)
        composeRule.onNodeWithText("1·Kaba", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("build_tools_row").performScrollToNode(hasTestTag("build_hip_roof_chip"))
        composeRule.onNodeWithTag("build_hip_roof_chip").performClick()
        composeRule.waitForIdle()
        assertEquals(BuildToolMode.HIP_ROOF, mode)

        composeRule.onNodeWithTag("build_roof_detail_2").performClick()
        composeRule.waitForIdle()
        assertEquals(2, detailLevel)
        composeRule.onNodeWithText("2·Dengeli", substring = true).assertIsDisplayed()
    }

    @Test
    fun structureEditTransformBar_showsRoofDetailPillsWhenAutoContourEnabled() {
        var detailLevel by mutableIntStateOf(3)
        var canAdjust by mutableStateOf(true)
        var lastSelected = -1

        composeRule.setContent {
            MaterialTheme {
                StructureEditTransformBar(
                    title = "Çatı Seçili",
                    subtitle = "Tür/renk/detay seç",
                    canDelete = true,
                    roofStyleId = "hip",
                    roofColorId = "brick",
                    roofDetailLevel = detailLevel,
                    canAdjustRoofDetail = canAdjust,
                    onSelectRoofDetailLevel = {
                        lastSelected = it
                        detailLevel = it
                    },
                    onDone = {}
                )
            }
        }

        composeRule.onNodeWithTag("roof_detail_row").assertIsDisplayed()
        composeRule.onNodeWithTag("roof_detail_1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, lastSelected)
        assertEquals(1, detailLevel)

        composeRule.onNodeWithTag("roof_detail_2").performClick()
        composeRule.waitForIdle()
        assertEquals(2, lastSelected)
        assertEquals(2, detailLevel)

        canAdjust = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("roof_detail_row").assertDoesNotExist()
    }

    @Test
    fun testerViewModel_addCustomRoofWithDetailAndSwitchDetailLevelUpdatesFootprint() {
        val vm = GardenViewModel(
            chatId = TesterGardenSeed.TESTER_CHAT_ID,
            repository = null,
            isTesterMode = true
        )
        // Build an enclosed L-shaped room in open yard coordinates: X[-12..-4], Z[3..11] minus NE wing X[-8..-4], Z[3..7]
        val lWalls = listOf(
            listOf(-12f, 3f, -8f, 3f),
            listOf(-12f, 3f, -12f, 11f),
            listOf(-12f, 11f, -4f, 11f),
            listOf(-4f, 7f, -4f, 11f),
            listOf(-8f, 7f, -4f, 7f),
            listOf(-8f, 3f, -8f, 7f)
        )
        lWalls.forEach { coords ->
            vm.commitCustomWall(
                chat = vm.localChat!!.value!!,
                x0 = coords[0],
                z0 = coords[1],
                x1 = coords[2],
                z1 = coords[3],
                mode = BuildToolMode.WALL,
                decorItems = emptyList(),
                plots = emptyList(),
                actorName = TesterGardenSeed.TESTER_DISPLAY_NAME,
                floor = 1
            )
        }

        // Create roof at Detail Level 1 (coarse single bounding rect)
        val created = vm.addCustomRoofAt(
            chat = vm.localChat!!.value!!,
            worldX = -10f,
            worldZ = 9f,
            style = "hip",
            actorName = TesterGardenSeed.TESTER_DISPLAY_NAME,
            floor = 1,
            detailLevel = 1
        )
        assertNotNull(created)
        assertEquals(1, created!!.detailLevel)
        assertTrue(created.isAutoContour)
        assertEquals("Level 1 roof must produce 1 coarse rectangle", 1, created.effectiveRects.size)
        assertTrue(FarmRoofPolygon.isPointCovered(-6f, 5f, created.effectiveRects))

        // Switch to Level 3 (exact L-contour leaving the [-8..-4, 3..7] courtyard uncovered)
        val detailed = vm.updateCustomRoofDetailLevel(vm.localChat!!.value!!, created.id, 3)
        assertNotNull(detailed)
        assertEquals(3, detailed!!.detailLevel)
        assertEquals(2, detailed.effectiveRects.size)
        assertFalse("Level 3 must keep outer L courtyard open", FarmRoofPolygon.isPointCovered(-6f, 5f, detailed.effectiveRects))
        assertEquals("Çatı detayı: Detaylı (3)", vm.gardenMessage.value)

        // Switch to Level 2 (balanced: keeps major L-wing open, updates detailLevel & message)
        val balanced = vm.updateCustomRoofDetailLevel(vm.localChat!!.value!!, created.id, 2)
        assertNotNull(balanced)
        assertEquals(2, balanced!!.detailLevel)
        assertEquals(2, balanced.effectiveRects.size)
        assertEquals("Çatı detayı: Dengeli (2)", vm.gardenMessage.value)
    }
}
