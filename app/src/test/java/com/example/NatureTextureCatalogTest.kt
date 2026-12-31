package com.example

import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmSeason
import com.example.data.model.REMOVED_FLOOR_STYLE
import com.example.ui.farm3d.Farm3DMaterial
import com.example.ui.farm3d.Farm3DWorldModels
import com.example.ui.farm3d.FarmSoundSurface
import com.example.ui.farm3d.soundSurface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NatureTextureCatalogTest {

    @Test
    fun natureTextureStylesExposeAllTenUniqueEntriesAndResolveInLookup() {
        val styles = FarmLifeCatalog.natureTextureStyles
        assertEquals(10, styles.size)
        assertEquals(styles.size, styles.map { it.id }.toSet().size)

        for (style in styles) {
            assertEquals(style.id, FarmLifeCatalog.floorStyleById(style.id).id)
            assertTrue(
                "${style.id} must be recognized as a nature texture style",
                FarmLifeCatalog.isNatureTextureStyle(style.id)
            )
        }
        assertFalse(FarmLifeCatalog.isNatureTextureStyle("oak"))
        assertFalse(FarmLifeCatalog.isNatureTextureStyle("bath_tile"))
        assertFalse(FarmLifeCatalog.isNatureTextureStyle(REMOVED_FLOOR_STYLE))
    }

    @Test
    fun natureTextureStylesMapToExpectedShaderMaterials() {
        assertEquals(Farm3DMaterial.ROCK, Farm3DWorldModels.floorMaterialForStyle("rock_ground"))
        assertEquals(Farm3DMaterial.FLAGSTONE, Farm3DWorldModels.floorMaterialForStyle("flagstone_path"))
        assertEquals(Farm3DMaterial.GRASS, Farm3DWorldModels.floorMaterialForStyle("meadow_grass"))
        assertEquals(Farm3DMaterial.SOIL, Farm3DWorldModels.floorMaterialForStyle("garden_soil"))
        assertEquals(Farm3DMaterial.BIRCH_BARK, Farm3DWorldModels.floorMaterialForStyle("birch_bark_mulch"))
        assertEquals(Farm3DMaterial.PINE_BARK, Farm3DWorldModels.floorMaterialForStyle("pine_bark_mulch"))
        assertEquals(Farm3DMaterial.MAPLE_BARK, Farm3DWorldModels.floorMaterialForStyle("maple_bark_mulch"))
        assertEquals(Farm3DMaterial.PALM_BARK, Farm3DWorldModels.floorMaterialForStyle("palm_trunk_fiber"))
        assertEquals(Farm3DMaterial.WICKER_STRAW, Farm3DWorldModels.floorMaterialForStyle("straw_mulch"))
        assertEquals(Farm3DMaterial.STONE, Farm3DWorldModels.floorMaterialForStyle("stone"))
    }

    @Test
    fun soundSurfaceMatchesOutdoorNatureTextures() {
        assertEquals(FarmSoundSurface.STONE, soundSurface("rock_ground", false, false, 0f, false))
        assertEquals(FarmSoundSurface.STONE, soundSurface("flagstone_path", false, false, 0f, false))
        assertEquals(FarmSoundSurface.GRASS, soundSurface("meadow_grass", false, false, 0f, false, season = FarmSeason.SUMMER))
        assertEquals(FarmSoundSurface.DIRT, soundSurface("garden_soil", false, false, 0f, false))
        assertEquals(FarmSoundSurface.WET, soundSurface("garden_soil", false, false, 0f, true))
        assertEquals(FarmSoundSurface.LEAVES, soundSurface("birch_bark_mulch", false, false, 0f, false))
        assertEquals(FarmSoundSurface.LEAVES, soundSurface("pine_bark_mulch", false, false, 0f, false))
        assertEquals(FarmSoundSurface.LEAVES, soundSurface("maple_bark_mulch", false, false, 0f, false))
        assertEquals(FarmSoundSurface.LEAVES, soundSurface("straw_mulch", false, false, 0f, false))
    }

    @Test
    fun editModeCategoriesCoverEveryPropCleanlyWithNoOrphansOrDuplicates() {
        val cats = FarmLifeCatalog.decorCategories(includeNatureTextures = true, includeOutfits = true)
        assertEquals(listOf("nature", "nature_textures", "garden", "house", "barn", "outfit"), cats.map { it.id })

        val propCats = listOf("nature", "garden", "house", "barn")
        val collectedIds = propCats.flatMap { catId ->
            FarmLifeCatalog.propsForDecorCategory(catId, "all").map { it.id }
        }
        val decorEligibleProps = FarmLifeCatalog.placeableProps.filterNot { com.example.data.model.isStairProp(it.id) }
        assertEquals(
            "All non-stair placeableProps must appear in organized Dekor categories without duplicates",
            decorEligibleProps.map { it.id }.toSet(),
            collectedIds.toSet()
        )
        assertEquals(decorEligibleProps.size, collectedIds.size)

        // Sub-categories within nature, garden, house must partition their parent category cleanly
        for (cat in cats.filter { it.subCategories.isNotEmpty() }) {
            val allInCat = FarmLifeCatalog.propsForDecorCategory(cat.id, "all").map { it.id }
            val subIds = cat.subCategories.filter { it.id != "all" }.flatMap { sub ->
                FarmLifeCatalog.propsForDecorCategory(cat.id, sub.id).map { it.id }
            }
            assertEquals("Sub-categories of ${cat.id} must have no overlaps", subIds.size, subIds.toSet().size)
            assertEquals("Sub-categories of ${cat.id} must cover entire category", allInCat.toSet(), subIds.toSet())
        }

        // All 30 trees (plantable + G4 3D ornamental + MegaKit + pine/nature variants + pending packs)
        // live together under nature -> trees
        val treeIds = FarmLifeCatalog.propsForDecorCategory("nature", "trees").map { it.id }.toSet()
        assertEquals(
            setOf(
                "tree_apple", "tree_cherry", "tree_lemon", "tree_peach", "tree_orange",
                "oak_tree", "cypress_tree", "maple_tree", "birch_tree", "dead_tree", "dead_tree_1",
                "common_tree_3", "common_tree_5", "pine_tree_1", "pine_tree_5", "twisted_tree_3",
                "pine_tree_silver", "pine_tree_emerald", "pine_tree_alpine", "pine_tree_dwarf",
                "oak_tree_ancient", "maple_tree_golden", "birch_tree_silver",
                // Pending-license prepared packs (license confirmation still pending)
                "bamboo", "bonsai", "od_tree", "sk_tree", "tree_fall", "tree_fall_large", "tree_large"
            ),
            treeIds
        )

        val plantIds = FarmLifeCatalog.propsForDecorCategory("nature", "plants").map { it.id }.toSet()
        assertEquals(
            setOf(
                "blossom_bush", "flowering_bush", "leafy_bush", "wildflower_clump", "grass_tuft",
                "bush_common", "bush_common_flowers", "bush_rose", "bush_lavender", "bush_boxwood",
                "flower_3_group", "flower_4_group",
                "clover_1", "fern_1", "grass_wispy_tall", "grass_common_tall", "plant_1",
                "mushroom_common", "mushroom_laetiporus",
                // Pending-license prepared packs (license confirmation still pending)
                "flowers", "japanese_sedge", "grass", "grass_2"
            ),
            plantIds
        )

        val rockIds = FarmLifeCatalog.propsForDecorCategory("nature", "rocks").map { it.id }.toSet()
        assertEquals(
            setOf(
                "rock_medium_1", "rock_medium_2", "rock_medium_3",
                "pebble_round_1", "pebble_round_4", "pebble_square_1",
                "rock_path_round_small_1", "rock_path_square_small_2", "rock_path_square_wide",
                // Pending-license prepared packs (license confirmation still pending)
                "od_rock", "od_rock_2", "od_rock_3", "rock_4", "rock_5", "resource_stone",
                "rock_flat", "rock_flat_grass", "sk_rock", "sk_rock_2", "sk_rock_3"
            ),
            rockIds
        )

        val wallDecor = FarmLifeCatalog.propsForDecorCategory("house", "structure").map { it.id }.toSet()
        assertTrue("curtain" in wallDecor)
        val allDecorHouse = FarmLifeCatalog.propsForDecorCategory("house", "all").map { it.id }.toSet()
        assertTrue(setOf("straight_stairs", "u_turn_stairs", "climb_ladder").none { it in allDecorHouse })
        assertTrue(
            setOf("straight_stairs", "u_turn_stairs", "climb_ladder").all { id ->
                FarmLifeCatalog.propById(id).sheet == "structure"
            }
        )

        val bareCats = FarmLifeCatalog.decorCategories(includeNatureTextures = false, includeOutfits = false).map { it.id }
        assertEquals(listOf("nature", "garden", "house", "barn"), bareCats)
    }
}
