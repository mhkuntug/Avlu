package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.farm3d.Farm3DMaterial
import com.example.ui.farm3d.Farm3DTextureAtlas
import com.example.ui.farm3d.Farm3DTextureAtlasLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Farm3DTextureAtlasTest {

    @Test
    fun prepareLoadsDebugWoodTileIntoCompactSingleSlotAtlas() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prepared = Farm3DTextureAtlas.prepare(context.assets)
        assertNotNull("Debug wood sample should be decoded cleanly from assets", prepared)
        val tiles = prepared!!.tiles
        assertTrue("Expected at least wood tile", tiles.any { it.materialId == Farm3DMaterial.WOOD.toInt() })
        val woodTile = tiles.first { it.materialId == Farm3DMaterial.WOOD.toInt() }
        assertEquals(Farm3DTextureAtlasLayout.TILE * Farm3DTextureAtlasLayout.TILE * 4, woodTile.rgbaBytes.size)
        // All pixels in debug wood tile must remain opaque (alpha = 0xFF)
        for (i in 3 until woodTile.rgbaBytes.size step 4) {
            assertEquals(0xFF.toByte(), woodTile.rgbaBytes[i])
        }
        // 1 tile should compact to 256x256 (256 KiB VRAM instead of 8 MiB)
        val grid = Farm3DTextureAtlasLayout.compactGridFor(tiles.size)
        assertEquals(256, grid.widthPx)
        assertEquals(256, grid.heightPx)
    }
}
