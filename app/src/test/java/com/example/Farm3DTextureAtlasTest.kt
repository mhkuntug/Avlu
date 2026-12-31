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
import org.robolectric.annotation.GraphicsMode
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
// Robolectric's legacy bitmap shadow returns blank 100x100 bitmaps for WebP (Windows defaults
// to LEGACY), so force the real native graphics decoder to exercise the actual asset pipeline.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Farm3DTextureAtlasTest {

    // Active production pack = all 30 G2 texture slots (including the 8 newly filled slots from
    // texture_sources/processed_g2 — unverified until source licensing is confirmed), fitting cleanly
    // in an 8x4 grid (2048x1024 = 8 MiB VRAM).
    private val expectedMaterialIds = listOf(
        Farm3DMaterial.GRASS,
        Farm3DMaterial.SOIL,
        Farm3DMaterial.STONE,
        Farm3DMaterial.WOOD,
        Farm3DMaterial.PLASTER,
        Farm3DMaterial.ROOF,
        Farm3DMaterial.BRICK,
        Farm3DMaterial.TILE,
        Farm3DMaterial.FABRIC,
        Farm3DMaterial.FLAGSTONE,
        Farm3DMaterial.PAINTED_WOOD,
        Farm3DMaterial.METAL,
        Farm3DMaterial.CERAMIC,
        Farm3DMaterial.WALLPAPER,
        Farm3DMaterial.WICKER_STRAW,
        Farm3DMaterial.CONCRETE,
        Farm3DMaterial.LEATHER,
        Farm3DMaterial.VELVET,
        Farm3DMaterial.MARBLE,
        Farm3DMaterial.BARK,
        Farm3DMaterial.ROCK,
        Farm3DMaterial.BIRCH_BARK,
        Farm3DMaterial.PINE_BARK,
        Farm3DMaterial.PALM_BARK,
        Farm3DMaterial.MAPLE_BARK,
        Farm3DMaterial.METAL_MATTE,
        Farm3DMaterial.METAL_POLISHED,
        Farm3DMaterial.WOOD_CATHEDRAL,
        Farm3DMaterial.WOOD_PINE,
        Farm3DMaterial.PLASTIC
    ).map { it.toInt() }.toSet()

    @Test
    fun prepareLoadsProductionG2PackIntoCompactNeutralAtlas() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prepared = Farm3DTextureAtlas.prepare(context.assets)
        assertNotNull("G2 production textures should decode from assets", prepared)
        val tiles = prepared!!.tiles

        assertEquals("Unexpected number of production texture tiles", expectedMaterialIds.size, tiles.size)
        assertEquals(
            "Loaded material IDs must match the G2 pack",
            expectedMaterialIds,
            tiles.map { it.materialId }.toSet()
        )

        val tile = Farm3DTextureAtlasLayout.TILE
        val gutter = Farm3DTextureAtlasLayout.GUTTER
        val inner = Farm3DTextureAtlasLayout.INNER
        for (decoded in tiles) {
            val rgba = decoded.rgbaBytes
            assertEquals(
                "Tile ${decoded.materialId} must be a full wrapped ${tile}px tile",
                tile * tile * 4,
                rgba.size
            )

            var sum = 0.0
            var sumSq = 0.0
            var count = 0
            // Measure only the inner 248px region; the 4px gutter repeats opposite edges.
            for (y in gutter until gutter + inner) {
                for (x in gutter until gutter + inner) {
                    val i = (y * tile + x) * 4
                    val r = rgba[i].toInt() and 0xFF
                    val g = rgba[i + 1].toInt() and 0xFF
                    val b = rgba[i + 2].toInt() and 0xFF
                    val a = rgba[i + 3].toInt() and 0xFF
                    assertEquals("Tile ${decoded.materialId} must stay fully opaque", 0xFF, a)
                    // Neutral gray detail maps keep the vColor tint hue intact.
                    assertTrue("Tile ${decoded.materialId} must be neutral gray", r == g && g == b)
                    sum += r
                    sumSq += r.toDouble() * r
                    count++
                }
            }
            val mean = sum / count
            val variance = (sumSq / count - mean * mean).coerceAtLeast(0.0)
            val mean01 = mean / 255.0
            val sd01 = sqrt(variance) / 255.0
            assertTrue(
                "Tile ${decoded.materialId} mean luminance $mean01 should stay bright neutral (0.82..0.95)",
                mean01 in 0.82..0.95
            )
            assertTrue(
                "Tile ${decoded.materialId} detail contrast $sd01 should stay subtle (0.02..0.08)",
                sd01 in 0.02..0.08
            )
        }

        // 22 active tiles compact into an 8x4 grid of 256px slots -> 2048x1024 (8 MiB VRAM).
        val grid = Farm3DTextureAtlasLayout.compactGridFor(tiles.size)
        assertEquals(8, grid.columns)
        assertEquals(4, grid.rows)
        assertEquals(2048, grid.widthPx)
        assertEquals(1024, grid.heightPx)
    }
}
