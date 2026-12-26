package com.example

import com.example.data.model.DEFAULT_COOKING_DURATION_SEC
import com.example.data.model.GardenDecor
import com.example.data.model.PAINT_COST_PER_WALL
import com.example.data.model.ReadyMeal
import com.example.data.model.ServedMeal
import com.example.data.model.WALL_FINISH_WOOD_PANEL
import com.example.data.model.availableServeTargets
import com.example.data.model.diffWallFinishes
import com.example.data.model.wallPaintCost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Paket11ModelsTest {
    @Test
    fun cookingDurationIsSixtySeconds() {
        assertEquals(60L, DEFAULT_COOKING_DURATION_SEC)
    }

    @Test
    fun readyAndServedMealsRoundTripSafely() {
        val ready = ReadyMeal(id = "r1", recipeId = "soup", label = "Mercimek|Çorba")
        val decodedReady = ReadyMeal.decode(ready.encode())
        assertNotNull(decodedReady)
        assertEquals("r1", decodedReady?.id)
        assertEquals("soup", decodedReady?.recipeId)
        assertEquals("Mercimek Çorba", decodedReady?.label)

        val served = ServedMeal(id = "s1", recipeId = "soup", label = "Çorba", target = "dining_table", servings = 3)
        val decodedServed = ServedMeal.decode(served.encode())
        assertNotNull(decodedServed)
        assertEquals("dining_table", decodedServed?.target)
        assertEquals(3, decodedServed?.servings)

        assertNull(ServedMeal.decode("s2|soup|Çorba|invalid_target|2"))
    }

    @Test
    fun availableServeTargetsReflectOwnedFurniture() {
        val empty = availableServeTargets(emptyList())
        assertTrue(empty.isEmpty())

        val basic = availableServeTargets(
            listOf(
                GardenDecor(accessoryId = "coffee_table"),
                GardenDecor(accessoryId = "retro_fridge")
            )
        ).map { it.id }
        assertEquals(listOf("coffee_table", "retro_fridge"), basic)

        val full = availableServeTargets(
            listOf(
                GardenDecor(accessoryId = "dining_table"),
                GardenDecor(accessoryId = "kitchen_counter"),
                GardenDecor(accessoryId = "kitchen_bar"),
                GardenDecor(accessoryId = "coffee_table"),
                GardenDecor(accessoryId = "retro_fridge")
            )
        ).map { it.id }
        assertEquals(listOf("dining_table", "kitchen_counter", "kitchen_bar", "coffee_table", "retro_fridge"), full)
    }

    @Test
    fun wallFinishDiffAndCostChargeOncePerChangedWall() {
        val baseColors = mapOf("hw_n" to "cream", "hw_s" to "sage")
        val baseStyles = mapOf("hw_n" to "paint")

        val draftColors = mapOf(
            "hw_n" to "cream",          // unchanged
            "hw_s" to "terracotta",     // color changed
            "hw_e" to "wood_panel"      // new wood panel
        )
        val draftStyles = mapOf(
            "hw_e" to WALL_FINISH_WOOD_PANEL
        )

        val changes = diffWallFinishes(baseColors, draftColors, baseStyles, draftStyles)
        assertEquals(2, changes.size)
        val sChange = changes.first { it.wallId == "hw_s" }
        val eChange = changes.first { it.wallId == "hw_e" }
        assertFalse(sChange.isWoodPanel)
        assertTrue(eChange.isWoodPanel)
        assertEquals(2L * PAINT_COST_PER_WALL, wallPaintCost(changes))
    }
}
