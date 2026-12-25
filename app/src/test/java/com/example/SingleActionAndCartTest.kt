package com.example

import com.example.data.model.AnchoredBubbleTarget
import com.example.data.model.ForestTreeDef
import com.example.data.model.GardenDecor
import com.example.data.model.GardenPet
import com.example.data.model.ServedMeal
import com.example.data.model.YardPileDef
import com.example.data.model.resolveSingleBubbleActionKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SingleActionAndCartTest {

    private fun decor(accessoryId: String) = GardenDecor(id = "d_$accessoryId", accessoryId = accessoryId)

    @Test
    fun forestTree_liveAutoRunsChop_stumpShowsInfo() {
        val tree = ForestTreeDef(id = "ft_1", wx = -14f, wz = -4f, scale = 1f)
        assertEquals(
            "forest_chop",
            resolveSingleBubbleActionKey(
                AnchoredBubbleTarget.ForestTree(tree, isStump = false, regrowthMinLeft = 0, worldX = -14f, worldY = 2f, worldZ = -4f)
            )
        )
        assertNull(
            resolveSingleBubbleActionKey(
                AnchoredBubbleTarget.ForestTree(tree, isStump = true, regrowthMinLeft = 8, worldX = -14f, worldY = 2f, worldZ = -4f)
            )
        )
    }

    @Test
    fun logPileAndYardPile_autoRunSingleAction() {
        val tree = ForestTreeDef(id = "ft_1", wx = -14f, wz = -4f, scale = 1f)
        assertEquals(
            "logs_load",
            resolveSingleBubbleActionKey(
                AnchoredBubbleTarget.ForestLogPile(tree, logCount = 3, worldX = -14f, worldY = 0.7f, worldZ = -4f)
            )
        )
        val pile = YardPileDef(id = "yp_1", wx = 0f, wz = 3f, kind = "leaf")
        assertEquals(
            "pile_clear",
            resolveSingleBubbleActionKey(
                AnchoredBubbleTarget.YardPile(pile, worldX = 0f, worldY = 0.8f, worldZ = 3f)
            )
        )
    }

    @Test
    fun retroFridge_emptyTogglesDirectly_stockedShowsMenu() {
        val target = AnchoredBubbleTarget.Decor(decor("retro_fridge"), 0f, 1.5f, 0f)
        assertEquals("fridge_toggle", resolveSingleBubbleActionKey(target, servedMealsByTarget = emptyMap()))

        val withMeal = mapOf(
            "retro_fridge" to listOf(ServedMeal("s1", "soup", "Çorba", "retro_fridge", servings = 2))
        )
        assertNull(resolveSingleBubbleActionKey(target, servedMealsByTarget = withMeal))
    }

    @Test
    fun woodshed_noCarriedLogsRunsLoad_withCarriedLogsShowsMenu() {
        val target = AnchoredBubbleTarget.Decor(decor("woodshed"), 0f, 1.5f, 0f)
        assertEquals("fire_load", resolveSingleBubbleActionKey(target, carriedLogsCount = 0))
        assertNull(resolveSingleBubbleActionKey(target, carriedLogsCount = 3))
    }

    @Test
    fun kitchenCounter_idleOpensSheet_cookingOrReadyShowsMenu() {
        val target = AnchoredBubbleTarget.Decor(decor("kitchen_counter"), 0f, 1.5f, 0f)
        assertEquals("kitchen_open", resolveSingleBubbleActionKey(target))
        assertNull(resolveSingleBubbleActionKey(target, activeCookingCount = 1))
        assertNull(resolveSingleBubbleActionKey(target, readyMealsCount = 1, serveTargetsCount = 2))
    }

    @Test
    fun gardenBarrel_distinguishesZeroOneAndTwoOptions() {
        val target = AnchoredBubbleTarget.Decor(decor("garden_water_barrel"), 0f, 1.5f, 0f)
        assertNull(resolveSingleBubbleActionKey(target, waterBucketCharges = 0L, gardenBarrelWater = 0L, gardenWaterCharges = 10L))
        assertEquals(
            "barrel_pour_garden",
            resolveSingleBubbleActionKey(target, waterBucketCharges = 4L, gardenBarrelWater = 0L, gardenWaterCharges = 10L)
        )
        assertEquals(
            "barrel_fill_can",
            resolveSingleBubbleActionKey(target, waterBucketCharges = 0L, gardenBarrelWater = 5L, gardenWaterCharges = 3L)
        )
        assertNull(
            resolveSingleBubbleActionKey(target, waterBucketCharges = 4L, gardenBarrelWater = 5L, gardenWaterCharges = 3L)
        )
    }

    @Test
    fun coffeeTable_zeroOneAndTwoOptions() {
        val target = AnchoredBubbleTarget.Decor(decor("coffee_table"), 0f, 1.5f, 0f)
        assertNull(resolveSingleBubbleActionKey(target, coffeeTableTea = 0, coffeeTablePopcorn = 0))
        assertEquals("sofa_tea", resolveSingleBubbleActionKey(target, coffeeTableTea = 2, coffeeTablePopcorn = 0))
        assertEquals("sofa_popcorn", resolveSingleBubbleActionKey(target, coffeeTableTea = 0, coffeeTablePopcorn = 1))
        assertNull(resolveSingleBubbleActionKey(target, coffeeTableTea = 2, coffeeTablePopcorn = 1))
    }

    @Test
    fun singlePurposeObjects_autoRunDirectly() {
        assertEquals("well_take_bucket", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("wishing_well"), 0f, 1f, 0f)))
        assertEquals("wardrobe_open", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("wardrobe"), 0f, 1f, 0f)))
        assertEquals("bowl_feed", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("corner_feed_bowl"), 0f, 1f, 0f)))
        assertEquals("tub_bath", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("bathtub"), 0f, 1f, 0f)))
        assertEquals("hay_restock", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("hay_bale"), 0f, 1f, 0f)))
        assertEquals("chair_sit", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("kitchen_chair"), 0f, 1f, 0f)))
        assertEquals("light_toggle", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("light_switch"), 0f, 1f, 0f)))
        assertEquals("wb_take", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("wheelbarrow"), 0f, 1f, 0f), isPushingWheelbarrow = false))
        assertEquals("wb_drop", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("wheelbarrow"), 0f, 1f, 0f), isPushingWheelbarrow = true))
        assertEquals("tv_watch", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("tv_stand"), 0f, 1f, 0f), tvOn = false))
        assertEquals("tv_off", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("tv_stand"), 0f, 1f, 0f), tvOn = true))
        assertEquals("bed_sleep", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("double_bed"), 0f, 1f, 0f), selfAction = "idle"))
        assertEquals("bed_quilt_cover", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("double_bed"), 0f, 1f, 0f), selfAction = "sleep", bedQuiltCovered = false))
        assertEquals("bed_quilt_uncover", resolveSingleBubbleActionKey(AnchoredBubbleTarget.Decor(decor("double_bed"), 0f, 1f, 0f), selfAction = "sleep", bedQuiltCovered = true))
    }

    @Test
    fun petTarget_alwaysKeepsStatusCard() {
        val pet = GardenPet(id = "p1", name = "Pamuk", species = "cat")
        assertNull(resolveSingleBubbleActionKey(AnchoredBubbleTarget.Pet(pet, 0f, 1f, 0f)))
    }

    @Test
    fun cycleHouseFloor_singleStoryShowsRoofOnSecondAndWarnsOnThird() {
        val toSecond = com.example.data.model.cycleHouseFloor(currentFloor = 1, builtFloors = 1)
        assertEquals(2, toSecond.nextFloor)
        assertEquals(true, toSecond.showRoof)
        assertNull(toSecond.warning)

        val pastSecond = com.example.data.model.cycleHouseFloor(currentFloor = 2, builtFloors = 1)
        assertEquals(1, pastSecond.nextFloor)
        assertEquals(false, pastSecond.showRoof)
        assertEquals("3. kat yok.", pastSecond.warning)
    }

    @Test
    fun cycleHouseFloor_futureMultiStorySupportsAdditionalFloorsAndWarnsBeyondMax() {
        val toSecond = com.example.data.model.cycleHouseFloor(currentFloor = 1, builtFloors = 3)
        assertEquals(2, toSecond.nextFloor)
        assertEquals(false, toSecond.showRoof)
        assertNull(toSecond.warning)

        val toThird = com.example.data.model.cycleHouseFloor(currentFloor = 2, builtFloors = 3)
        assertEquals(3, toThird.nextFloor)
        assertEquals(false, toThird.showRoof)
        assertNull(toThird.warning)

        val pastThird = com.example.data.model.cycleHouseFloor(currentFloor = 3, builtFloors = 3)
        assertEquals(1, pastThird.nextFloor)
        assertEquals("4. kat yok.", pastThird.warning)
    }
}
