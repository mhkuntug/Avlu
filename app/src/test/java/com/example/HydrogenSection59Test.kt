package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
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
import com.example.data.model.GardenPlot
import com.example.data.model.HouseWallSegment
import com.example.data.model.TesterGardenSeed
import com.example.ui.screens.BuildToolsOverlayBar
import com.example.ui.screens.PlotInspectorDialog
import com.example.ui.screens.StructureEditTransformBar
import com.example.viewmodel.GardenViewModel
import com.example.viewmodel.toggleFenceGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HydrogenSection59Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun buildToolsOverlayBar_showsFenceGateChipAndTailoredPlacementHint() {
        var mode by mutableStateOf(BuildToolMode.WALL)
        var addEnabled by mutableStateOf(false)

        composeRule.setContent {
            MaterialTheme {
                BuildToolsOverlayBar(
                    activeMode = mode,
                    selectedFloorStyle = "oak",
                    warningText = null,
                    onSelectMode = { mode = it },
                    onSelectFloorStyle = {},
                    isWallAddEnabled = addEnabled,
                    onToggleWallAdd = { addEnabled = it }
                )
            }
        }

        composeRule.onNodeWithTag("build_tools_row").performScrollToNode(hasTestTag("build_fence_gate_chip"))
        composeRule.onNodeWithTag("build_fence_gate_chip").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(BuildToolMode.FENCE_GATE, mode)
        composeRule.onNodeWithText("Çit Kapısı seçili", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("build_tools_row").performScrollToNode(hasTestTag("build_wall_add_toggle"))
        composeRule.onNodeWithTag("build_wall_add_toggle").performClick()
        composeRule.waitForIdle()
        assertTrue(addEnabled)
        composeRule.onNodeWithText("Sürükleyerek Çit Kapısı yerleştir", substring = true).assertIsDisplayed()
    }

    @Test
    fun structureEditTransformBar_showsFenceGateStatusAndToggleChip() {
        var gateOpen by mutableStateOf(false)
        var selectedBarrier by mutableStateOf("fence_gate")

        composeRule.setContent {
            MaterialTheme {
                StructureEditTransformBar(
                    title = "Çit Kapısı · ${if (gateOpen) "Açık" else "Kapalı"}",
                    subtitle = if (gateOpen) "Kapı açık" else "Kapı kapalı",
                    canDelete = true,
                    canExtendWall = true,
                    barrierStyleId = selectedBarrier,
                    onSelectBarrierStyle = { selectedBarrier = it },
                    isFenceGate = true,
                    isFenceGateOpen = gateOpen,
                    onToggleFenceGate = { gateOpen = !gateOpen },
                    onDone = {}
                )
            }
        }

        composeRule.onNodeWithText("Çit Kapısı · Kapalı").assertIsDisplayed()
        composeRule.onNodeWithTag("barrier_style_fence_gate").assertIsDisplayed()
        composeRule.onNodeWithTag("fence_gate_toggle_btn").assertTextContains("Kapalı · Aç")
        composeRule.onNodeWithTag("fence_gate_toggle_btn").performClick()
        composeRule.waitForIdle()

        assertTrue(gateOpen)
        composeRule.onNodeWithText("Çit Kapısı · Açık").assertIsDisplayed()
        composeRule.onNodeWithTag("fence_gate_toggle_btn").assertTextContains("Açık · Kapat")
    }

    @Test
    fun plotInspectorDialog_displaysBittenPumpkinTitleAndClearAction() {
        var cleared = false
        val bittenPumpkin = GardenPlot(
            id = "slot_155",
            slotIndex = 155L,
            soilState = "fertile",
            species = "pumpkin",
            stage = 3L,
            hydration = 80L,
            waterCount = 3L,
            bitten = true
        )

        composeRule.setContent {
            MaterialTheme {
                PlotInspectorDialog(
                    plot = bittenPumpkin,
                    nowMs = 10_000L,
                    onWater = {},
                    onHarvest = {},
                    onClearBitten = { cleared = true },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("plot_inspector_title").assertTextContains("Yenmiş 🎃 Bal Kabağı")
        composeRule.onNodeWithText("Hayvan tarafından ısırıldı", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("plot_clear_bitten_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("plot_clear_bitten_btn").performClick()
        composeRule.waitForIdle()

        assertTrue("Expected Kazmayla Temizle callback to fire", cleared)
    }

    @Test
    fun testerViewModel_toggleFenceGateAndClearBittenCropUpdatesStateAndMessages() {
        val vm = GardenViewModel(
            chatId = TesterGardenSeed.TESTER_CHAT_ID,
            repository = null,
            isTesterMode = true
        )
        val initialChat = vm.localChat?.value ?: error("Expected seeded tester chat")
        assertFalse("pen_sheep_gate" in initialChat.openGateIds)

        val nowOpen = vm.toggleFenceGate(initialChat, "pen_sheep_gate", TesterGardenSeed.TESTER_DISPLAY_NAME)
        assertTrue(nowOpen)
        assertTrue("pen_sheep_gate" in vm.localChat.value!!.openGateIds)
        assertEquals("Çit kapısı açıldı.", vm.gardenMessage.value)

        val afterOpen = vm.localChat.value!!
        val nowClosed = vm.toggleFenceGate(afterOpen, "pen_sheep_gate", TesterGardenSeed.TESTER_DISPLAY_NAME)
        assertFalse(nowClosed)
        assertFalse("pen_sheep_gate" in vm.localChat.value!!.openGateIds)
        assertEquals("Çit kapısı kapatıldı.", vm.gardenMessage.value)

        val bittenPlot = GardenPlot(
            id = "slot_155",
            slotIndex = 155L,
            soilState = "fertile",
            species = "pumpkin",
            stage = 3L,
            hydration = 90L,
            bitten = true
        )
        vm.till(vm.localChat.value!!, 155, bittenPlot, TesterGardenSeed.TESTER_DISPLAY_NAME, clearedWithered = true)
        assertEquals("Yenmiş ekin kazmayla temizlendi.", vm.gardenMessage.value)

        // Ensure fence_gate label resolves in barrier presets
        assertTrue(HouseWallSegment.OUTDOOR_BARRIER_PRESETS.any { it.first == "fence_gate" && it.second == "Çit Kapısı" })
    }
}
