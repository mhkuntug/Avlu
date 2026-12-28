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
}
