package com.example

import com.example.ui.farm3d.Farm3DMaterial
import com.example.ui.farm3d.Farm3DShaders
import com.example.ui.farm3d.Farm3DTextureAtlasLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class Farm3DTextureAtlasLayoutTest {

    @Test
    fun compactGridSizesAreMinimalPowerOfTwo() {
        val l = Farm3DTextureAtlasLayout
        assertEquals(2048, l.WIDTH)
        assertEquals(1024, l.HEIGHT)
        assertEquals(248, l.INNER)

        val g1 = l.compactGridFor(1)
        assertEquals(1 to 1, g1.columns to g1.rows)
        assertEquals(256 to 256, g1.widthPx to g1.heightPx)

        val g2 = l.compactGridFor(2)
        assertEquals(2 to 1, g2.columns to g2.rows)
        assertEquals(512 to 256, g2.widthPx to g2.heightPx)

        val g4 = l.compactGridFor(3)
        assertEquals(2 to 2, g4.columns to g4.rows)
        assertEquals(512 to 512, g4.widthPx to g4.heightPx)

        val g8 = l.compactGridFor(8)
        assertEquals(4 to 2, g8.columns to g8.rows)
        assertEquals(1024 to 512, g8.widthPx to g8.heightPx)

        val g16 = l.compactGridFor(12)
        assertEquals(4 to 4, g16.columns to g16.rows)
        assertEquals(1024 to 1024, g16.widthPx to g16.heightPx)

        val g25 = l.compactGridFor(25)
        assertEquals(8 to 4, g25.columns to g25.rows)
        assertEquals(2048 to 1024, g25.widthPx to g25.heightPx)

        assertThrows(IllegalArgumentException::class.java) { l.compactGridFor(0) }
        assertThrows(IllegalArgumentException::class.java) { l.compactGridFor(33) }
    }

    @Test
    fun atlasTilesMatchShaderLayout() {
        val l = Farm3DTextureAtlasLayout
        assertEquals(768, l.tileX(3, columns = 8))
        assertEquals(0, l.tileY(3, columns = 8))
        assertEquals(0, l.tileX(8, columns = 8))
        assertEquals(256, l.tileY(8, columns = 8))
        assertEquals(256, l.tileX(5, columns = 4))
        assertEquals(256, l.tileY(5, columns = 4))
        assertEquals(1792, l.tileX(31, columns = 8))
        assertEquals(768, l.tileY(31, columns = 8))
        assertThrows(IllegalArgumentException::class.java) { l.tileX(32) }
        assertThrows(IllegalArgumentException::class.java) { l.tileY(-1) }
    }

    @Test
    fun oppositeEdgesAndCornersFillGuttersAndPackRgbaBytes() {
        val l = Farm3DTextureAtlasLayout
        val src = IntArray(l.INNER * l.INNER) { idx ->
            val r = (idx * 3 + 11) and 0xFF
            val g = (idx * 5 + 23) and 0xFF
            val b = (idx * 7 + 41) and 0xFF
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        val tile = l.wrapTile(src)
        fun pixel(x: Int, y: Int) = tile[y * l.TILE + x]
        assertEquals(src.first(), pixel(l.GUTTER, l.GUTTER))
        assertEquals(src[l.INNER - 1], pixel(l.GUTTER - 1, l.GUTTER))
        assertEquals(src.first(), pixel(l.GUTTER + l.INNER, l.GUTTER))
        assertEquals(src[(l.INNER - 1) * l.INNER], pixel(l.GUTTER, l.GUTTER - 1))
        assertEquals(src.last(), pixel(l.GUTTER - 1, l.GUTTER - 1))
        assertEquals(src.first(), pixel(l.GUTTER + l.INNER, l.GUTTER + l.INNER))

        val rgba = l.wrapTileRgba(src)
        assertEquals(l.TILE * l.TILE * 4, rgba.size)
        for (i in tile.indices) {
            val argb = tile[i]
            val base = i * 4
            assertEquals(((argb ushr 16) and 0xFF).toByte(), rgba[base])
            assertEquals(((argb ushr 8) and 0xFF).toByte(), rgba[base + 1])
            assertEquals((argb and 0xFF).toByte(), rgba[base + 2])
            assertEquals(((argb ushr 24) and 0xFF).toByte(), rgba[base + 3])
        }
    }

    @Test
    fun lutEncodesCompactCellAndActiveMask() {
        val l = Farm3DTextureAtlasLayout
        val lut = l.buildLutRgba(
            materialToSlot = mapOf(
                Farm3DMaterial.WOOD.toInt() to 0,
                Farm3DMaterial.BRICK.toInt() to 5,
                Farm3DMaterial.MAPLE_BARK.toInt() to 15
            ),
            columns = 4
        )
        assertEquals(l.LUT_WIDTH * 4, lut.size)

        // Material 0 (PLAIN) -> inactive (alpha = 0)
        assertEquals(0.toByte(), lut[3])

        // Material 3 (WOOD) -> slot 0 in 4 cols = (0, 0), active
        val woodBase = Farm3DMaterial.WOOD.toInt() * 4
        assertEquals(0.toByte(), lut[woodBase])
        assertEquals(0.toByte(), lut[woodBase + 1])
        assertEquals(0xFF.toByte(), lut[woodBase + 2])
        assertEquals(0xFF.toByte(), lut[woodBase + 3])

        // Material 14 (BRICK) -> slot 5 in 4 cols = (1, 1), active
        val brickBase = Farm3DMaterial.BRICK.toInt() * 4
        assertEquals(1.toByte(), lut[brickBase])
        assertEquals(1.toByte(), lut[brickBase + 1])
        assertEquals(0xFF.toByte(), lut[brickBase + 2])
        assertEquals(0xFF.toByte(), lut[brickBase + 3])

        // Material 36 (MAPLE_BARK) -> slot 15 in 4 cols = (3, 3), active
        val mapleBase = Farm3DMaterial.MAPLE_BARK.toInt() * 4
        assertEquals(3.toByte(), lut[mapleBase])
        assertEquals(3.toByte(), lut[mapleBase + 1])
        assertEquals(0xFF.toByte(), lut[mapleBase + 2])
        assertEquals(0xFF.toByte(), lut[mapleBase + 3])
    }

    @Test
    fun fragmentShaderChecksAtlasLutBeforeProceduralNoiseAndUsesHighpUv() {
        val src = Farm3DShaders.LIT_FRAGMENT_SHADER
        assertTrue(src.contains("#define AVLU_HIGHP highp"))
        assertTrue(src.contains("uniform sampler2D uMaterialLut;"))
        assertTrue(src.contains("uniform vec2 uAtlasGrid;"))
        assertTrue(src.contains("if (!atlasApplied && uFastShader < 0.5)"))
        val atlasCheckIdx = src.indexOf("texture2D(uMaterialLut")
        val proceduralIdx = src.indexOf("if (!atlasApplied && uFastShader < 0.5)")
        assertTrue("Atlas LUT lookup must execute before procedural fbm branch", atlasCheckIdx in 0 until proceduralIdx)
    }
}
