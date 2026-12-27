package com.example.ui.farm3d

import java.nio.ByteBuffer

/**
 * Compact power-of-two GLES2 atlas layout and 32x1 material lookup encoding shared by
 * the asset loader and fragment shader.
 */
internal object Farm3DTextureAtlasLayout {
    const val COLUMNS = 8
    const val ROWS = 4
    const val MAX_SLOTS = COLUMNS * ROWS
    const val TILE = 256
    const val GUTTER = 4
    const val INNER = TILE - GUTTER * 2
    const val WIDTH = COLUMNS * TILE
    const val HEIGHT = ROWS * TILE
    const val LUT_WIDTH = 32

    data class GridSpec(
        val columns: Int,
        val rows: Int,
        val widthPx: Int = columns * TILE,
        val heightPx: Int = rows * TILE
    ) {
        val capacity: Int get() = columns * rows
    }

    /**
     * Picks the smallest power-of-two grid that fits [tileCount] slots (1..32).
     * Avoids allocating a 2048x1024 (8 MiB) texture when only a handful of materials exist.
     */
    fun compactGridFor(tileCount: Int): GridSpec {
        require(tileCount in 1..MAX_SLOTS) { "Tile count must be in 1..$MAX_SLOTS, got $tileCount" }
        val candidates = listOf(
            1 to 1,
            2 to 1,
            2 to 2,
            4 to 2,
            4 to 4,
            8 to 4
        )
        val (cols, rows) = candidates.first { (c, r) -> c * r >= tileCount }
        return GridSpec(columns = cols, rows = rows)
    }

    fun tileX(slotIndex: Int, columns: Int = COLUMNS): Int {
        require(columns in 1..COLUMNS)
        require(slotIndex in 0 until MAX_SLOTS)
        return (slotIndex % columns) * TILE
    }

    fun tileY(slotIndex: Int, columns: Int = COLUMNS): Int {
        require(columns in 1..COLUMNS)
        require(slotIndex in 0 until MAX_SLOTS)
        return (slotIndex / columns) * TILE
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

    /**
     * Wraps [innerPixels] (ARGB ints) with opposite-edge gutters directly into a packed
     * RGBA8888 byte array suitable for [android.opengl.GLES20.glTexSubImage2D].
     */
    fun wrapTileRgba(innerPixels: IntArray): ByteArray {
        require(innerPixels.size == INNER * INNER)
        val out = ByteArray(TILE * TILE * 4)
        var dst = 0
        for (ty in 0 until TILE) {
            val sy = (ty - GUTTER + INNER) % INNER
            val rowBase = sy * INNER
            for (tx in 0 until TILE) {
                val sx = (tx - GUTTER + INNER) % INNER
                val argb = innerPixels[rowBase + sx]
                out[dst++] = ((argb ushr 16) and 0xFF).toByte()
                out[dst++] = ((argb ushr 8) and 0xFF).toByte()
                out[dst++] = (argb and 0xFF).toByte()
                out[dst++] = ((argb ushr 24) and 0xFF).toByte()
            }
        }
        return out
    }

    /**
     * Encodes a 32x1 RGBA8888 lookup table mapping `materialId -> (col, row, 255, 255)`.
     * Missing materials stay `(0, 0, 0, 0)` so the shader skips atlas sampling for them.
     */
    fun buildLutRgba(materialToSlot: Map<Int, Int>, columns: Int): ByteArray {
        require(columns in 1..COLUMNS)
        val out = ByteArray(LUT_WIDTH * 4)
        for ((matId, slot) in materialToSlot) {
            require(matId in 0 until LUT_WIDTH) { "Material ID out of range: $matId" }
            require(slot in 0 until MAX_SLOTS) { "Slot out of range: $slot" }
            val base = matId * 4
            out[base] = (slot % columns).toByte()
            out[base + 1] = (slot / columns).toByte()
            out[base + 2] = 0xFF.toByte()
            out[base + 3] = 0xFF.toByte()
        }
        return out
    }

    fun copyIntoDirectBuffer(bytes: ByteArray, reuse: ByteBuffer? = null): ByteBuffer {
        val buf = if (reuse != null && reuse.capacity() >= bytes.size) {
            reuse.apply { clear() }
        } else {
            ByteBuffer.allocateDirect(bytes.size)
        }
        buf.put(bytes)
        buf.flip()
        return buf
    }
}
