package com.example.ui.farm3d

/** Fixed GLES2 atlas layout, shared by the loader and shader. One tile per material ID. */
internal object Farm3DTextureAtlasLayout {
    const val COLUMNS = 8
    const val ROWS = 4
    const val TILE = 256
    const val GUTTER = 4
    const val INNER = TILE - GUTTER * 2
    const val WIDTH = COLUMNS * TILE
    const val HEIGHT = ROWS * TILE

    fun tileX(materialId: Int): Int {
        require(materialId in 0 until COLUMNS * ROWS)
        return materialId % COLUMNS * TILE
    }

    fun tileY(materialId: Int): Int {
        require(materialId in 0 until COLUMNS * ROWS)
        return materialId / COLUMNS * TILE
    }

    /** Copy opposite edges into the gutters to make periodic bilinear samples seamless. */
    fun wrapTile(innerPixels: IntArray): IntArray {
        require(innerPixels.size == INNER * INNER)
        return IntArray(TILE * TILE) { i ->
            val x = (i % TILE - GUTTER + INNER) % INNER
            val y = (i / TILE - GUTTER + INNER) % INNER
            innerPixels[y * INNER + x]
        }
    }
}
