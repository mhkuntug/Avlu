package com.example

import com.example.ui.farm3d.Farm3DTextureAtlasLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Farm3DTextureAtlasLayoutTest {
    @Test fun atlasTilesMatchShaderLayout() {
        val l = Farm3DTextureAtlasLayout
        assertEquals(2048, l.WIDTH)
        assertEquals(1024, l.HEIGHT)
        assertEquals(248, l.INNER)
        assertEquals(768, l.tileX(3))
        assertEquals(0, l.tileY(3))
        assertEquals(0, l.tileX(8))
        assertEquals(256, l.tileY(8))
        assertEquals(1792, l.tileX(31))
        assertEquals(768, l.tileY(31))
        assertThrows(IllegalArgumentException::class.java) { l.tileX(32) }
        assertThrows(IllegalArgumentException::class.java) { l.tileY(-1) }
    }

    @Test fun oppositeEdgesAndCornersFillGutters() {
        val l = Farm3DTextureAtlasLayout
        val src = IntArray(l.INNER * l.INNER) { it }
        val tile = l.wrapTile(src)
        fun pixel(x: Int, y: Int) = tile[y * l.TILE + x]
        assertEquals(src.first(), pixel(l.GUTTER, l.GUTTER))
        assertEquals(src[l.INNER - 1], pixel(l.GUTTER - 1, l.GUTTER))
        assertEquals(src.first(), pixel(l.GUTTER + l.INNER, l.GUTTER))
        assertEquals(src[(l.INNER - 1) * l.INNER], pixel(l.GUTTER, l.GUTTER - 1))
        assertEquals(src.last(), pixel(l.GUTTER - 1, l.GUTTER - 1))
        assertEquals(src.first(), pixel(l.GUTTER + l.INNER, l.GUTTER + l.INNER))
    }
}
