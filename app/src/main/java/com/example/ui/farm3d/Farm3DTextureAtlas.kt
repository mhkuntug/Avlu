package com.example.ui.farm3d

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.util.Log
import java.nio.ByteBuffer

/**
 * Optional albedo textures, addressed by existing Farm3DMaterial IDs.
 * Asset decoding runs off the GL thread via [prepare], while [upload] packs only loaded
 * tiles into a minimal power-of-two GLES2 texture + 64x1 lookup table on the GL thread.
 */
internal object Farm3DTextureAtlas {
    private const val TAG = "Farm3DTextureAtlas"
    private const val DIRECTORY = "avlu_textures"

    // Ordered roughly from highest-frequency core materials downward so if a legacy GPU
    // has a small GL_MAX_TEXTURE_SIZE cap, the most common surfaces are kept first.
    // No PLAIN, WATER, GLASS, FROSTED_GLASS, SKIN, HAIR or FOLIAGE here.
    private val names = listOf(
        Farm3DMaterial.WOOD to "wood",
        Farm3DMaterial.GRASS to "grass",
        Farm3DMaterial.SOIL to "soil",
        Farm3DMaterial.STONE to "stone",
        Farm3DMaterial.PLASTER to "plaster",
        Farm3DMaterial.ROOF to "roof",
        Farm3DMaterial.BRICK to "brick",
        Farm3DMaterial.TILE to "tile",
        Farm3DMaterial.FABRIC to "fabric",
        Farm3DMaterial.METAL to "metal",
        Farm3DMaterial.PAINTED_WOOD to "painted_wood",
        Farm3DMaterial.CERAMIC to "ceramic",
        Farm3DMaterial.FLAGSTONE to "flagstone",
        Farm3DMaterial.WICKER_STRAW to "wicker_straw",
        Farm3DMaterial.CONCRETE to "concrete",
        Farm3DMaterial.WOOD_CATHEDRAL to "wood_cathedral",
        Farm3DMaterial.WOOD_PINE to "wood_pine",
        Farm3DMaterial.WALLPAPER to "wallpaper",
        Farm3DMaterial.LEATHER to "leather",
        Farm3DMaterial.PLASTIC to "plastic",
        Farm3DMaterial.VELVET to "velvet",
        Farm3DMaterial.MARBLE to "marble",
        Farm3DMaterial.BARK to "bark",
        Farm3DMaterial.ROCK to "rock",
        Farm3DMaterial.BIRCH_BARK to "birch_bark",
        Farm3DMaterial.PINE_BARK to "pine_bark",
        Farm3DMaterial.PALM_BARK to "palm_bark",
        Farm3DMaterial.MAPLE_BARK to "maple_bark",
        Farm3DMaterial.METAL_MATTE to "metal_matte",
        Farm3DMaterial.METAL_POLISHED to "metal_polished"
    )

    class DecodedTile(
        val materialId: Int,
        val rgbaBytes: ByteArray
    )

    class PreparedAtlas(
        val tiles: List<DecodedTile>
    )

    data class UploadedAtlas(
        val atlasTextureId: Int,
        val lutTextureId: Int,
        val columns: Int,
        val rows: Int,
        val loadedCount: Int
    )

    /** Pure CPU/Asset decoding safe to invoke on a background thread. Returns null if no valid tiles exist. */
    fun prepare(assets: AssetManager): PreparedAtlas? {
        val files = try {
            assets.list(DIRECTORY).orEmpty().toSet()
        } catch (e: Exception) {
            Log.w(TAG, "Cannot list optional texture assets", e)
            return null
        }
        if (files.isEmpty()) return null

        val candidates = names.mapNotNull { (material, name) ->
            val file = listOf("$name.webp", "$name.png").firstOrNull { it in files }
            file?.let { material.toInt() to "$DIRECTORY/$it" }
        }
        if (candidates.isEmpty()) return null

        val decoded = ArrayList<DecodedTile>(candidates.size)
        for ((id, path) in candidates) {
            val rgba = try {
                decodeTileRgba(assets, path)
            } catch (e: Exception) {
                Log.w(TAG, "Skipping invalid texture $path", e)
                null
            } catch (e: OutOfMemoryError) {
                Log.w(TAG, "OOM decoding texture $path; stopping atlas pre-decode", e)
                break
            } ?: continue
            decoded.add(DecodedTile(materialId = id, rgbaBytes = rgba))
        }
        return if (decoded.isEmpty()) null else PreparedAtlas(decoded)
    }

    /** Convenience synchronous helper (prefer [prepare] off-thread + [upload] on GL thread). */
    fun load(assets: AssetManager): UploadedAtlas? =
        prepare(assets)?.let { upload(it) }

    /** Uploads [prepared] into compact power-of-two GPU textures. Must run on the GL thread. */
    fun upload(prepared: PreparedAtlas): UploadedAtlas? {
        if (prepared.tiles.isEmpty()) return null

        val maxSizeArr = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxSizeArr, 0)
        val maxSize = maxSizeArr[0]
        val maxCols = (maxSize / Farm3DTextureAtlasLayout.TILE).coerceAtLeast(0)
        val maxCapacity = maxCols * maxCols
        if (maxCapacity < 1) {
            Log.w(TAG, "Texture atlas unsupported by this GPU (GL_MAX_TEXTURE_SIZE=$maxSize); using procedural materials")
            return null
        }

        val activeTiles = if (prepared.tiles.size > maxCapacity) {
            Log.w(TAG, "Capping atlas to $maxCapacity tiles due to GL_MAX_TEXTURE_SIZE=$maxSize")
            prepared.tiles.take(maxCapacity)
        } else {
            prepared.tiles
        }

        var grid = Farm3DTextureAtlasLayout.compactGridFor(activeTiles.size)
        if (grid.widthPx > maxSize || grid.heightPx > maxSize) {
            Log.w(TAG, "Compact atlas ${grid.widthPx}x${grid.heightPx} exceeds GL_MAX_TEXTURE_SIZE=$maxSize")
            return null
        }

        var atlasTex = 0
        var lutTex = 0
        try {
            while (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
                // Drain any unrelated prior GL error before checking our own texture uploads.
            }

            val ids = IntArray(2)
            GLES20.glGenTextures(2, ids, 0)
            atlasTex = ids[0]
            lutTex = ids[1]
            if (atlasTex == 0 || lutTex == 0) return null

            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4)

            // 1. Upload packed atlas texture using a single reusable 256 KiB tile staging buffer
            // (zero 8 MiB Java Bitmap allocation).
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTex)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
                grid.widthPx, grid.heightPx, 0,
                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null
            )

            var stagingBuf: ByteBuffer? = null
            val materialToSlot = HashMap<Int, Int>(activeTiles.size)
            for ((slot, tile) in activeTiles.withIndex()) {
                stagingBuf = Farm3DTextureAtlasLayout.copyIntoDirectBuffer(tile.rgbaBytes, stagingBuf)
                GLES20.glTexSubImage2D(
                    GLES20.GL_TEXTURE_2D, 0,
                    Farm3DTextureAtlasLayout.tileX(slot, grid.columns),
                    Farm3DTextureAtlasLayout.tileY(slot, grid.columns),
                    Farm3DTextureAtlasLayout.TILE,
                    Farm3DTextureAtlasLayout.TILE,
                    GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, stagingBuf
                )
                materialToSlot[tile.materialId] = slot
            }

            // 2. Upload 64x1 RGBA8888 material LUT (256 bytes total).
            val lutBytes = Farm3DTextureAtlasLayout.buildLutRgba(materialToSlot, grid.columns)
            val lutBuffer = Farm3DTextureAtlasLayout.copyIntoDirectBuffer(lutBytes)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTex)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
                Farm3DTextureAtlasLayout.LUT_WIDTH, 1, 0,
                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, lutBuffer
            )

            val glErr = GLES20.glGetError()
            if (glErr != GLES20.GL_NO_ERROR) {
                Log.w(TAG, "Atlas upload failed (glError=$glErr); using procedural materials")
                return null
            }

            val vramKb = (grid.widthPx.toLong() * grid.heightPx * 4L) / 1024L
            Log.i(TAG, "Loaded ${activeTiles.size} material textures into ${grid.widthPx}x${grid.heightPx} compact atlas (~${vramKb} KiB VRAM)")

            val result = UploadedAtlas(
                atlasTextureId = atlasTex,
                lutTextureId = lutTex,
                columns = grid.columns,
                rows = grid.rows,
                loadedCount = activeTiles.size
            )
            atlasTex = 0 // ownership transfers to renderer
            lutTex = 0
            return result
        } catch (e: Exception) {
            Log.w(TAG, "Texture atlas unavailable; using procedural materials", e)
            return null
        } catch (e: OutOfMemoryError) {
            Log.w(TAG, "Texture atlas exceeded memory budget; using procedural materials", e)
            return null
        } finally {
            if (atlasTex != 0) GLES20.glDeleteTextures(1, intArrayOf(atlasTex), 0)
            if (lutTex != 0) GLES20.glDeleteTextures(1, intArrayOf(lutTex), 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        }
    }

    private fun decodeTileRgba(assets: AssetManager, path: String): ByteArray? {
        // Read compressed asset once rather than opening the AssetInputStream twice.
        val rawBytes = assets.open(path).use { it.readBytes() }
        if (rawBytes.isEmpty()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        if (bounds.outWidth != bounds.outHeight) {
            Log.w(TAG, "Expected square seamless tile: $path")
            return null
        }

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 512) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, options) ?: return null
        val inner = Farm3DTextureAtlasLayout.INNER
        var scaled: Bitmap? = null
        return try {
            val image = if (original.width == inner && original.height == inner) {
                original
            } else {
                Bitmap.createScaledBitmap(original, inner, inner, true).also { scaled = it }
            }
            val pixels = IntArray(inner * inner)
            image.getPixels(pixels, 0, inner, 0, 0, inner, inner)
            // A transparent albedo requires a different rendering path. Never
            // interpret its opacity as permission to replace a procedural texel.
            if (image.hasAlpha() && pixels.any { (it ushr 24) != 255 }) {
                Log.w(TAG, "Ignoring non-opaque texture $path")
                null
            } else {
                Farm3DTextureAtlasLayout.wrapTileRgba(pixels)
            }
        } finally {
            if (scaled !== original) scaled?.recycle()
            original.recycle()
        }
    }
}
