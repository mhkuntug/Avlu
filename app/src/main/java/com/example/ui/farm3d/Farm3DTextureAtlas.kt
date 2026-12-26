package com.example.ui.farm3d

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.util.Log

/**
 * Optional albedo textures, addressed by existing Farm3DMaterial IDs.
 * Runs once per EGL context on its GL thread. Missing or invalid opaque
 * tiles stay transparent in the atlas, which tells the shader to keep
 * the existing procedural surface. No custom-spec or mesh format changes.
 */
internal object Farm3DTextureAtlas {
    private const val TAG = "Farm3DTextureAtlas"
    private const val DIRECTORY = "avlu_textures"

    // No PLAIN, WATER, GLASS, FROSTED_GLASS, SKIN or HAIR. Foliage/opacity
    // needs its own treatment later. The alpha channel here means tile availability.
    private val names = mapOf(
        Farm3DMaterial.GRASS to "grass",
        Farm3DMaterial.SOIL to "soil",
        Farm3DMaterial.WOOD to "wood",
        Farm3DMaterial.STONE to "stone",
        Farm3DMaterial.TILE to "tile",
        Farm3DMaterial.ROOF to "roof",
        Farm3DMaterial.FABRIC to "fabric",
        Farm3DMaterial.PLASTER to "plaster",
        Farm3DMaterial.METAL to "metal",
        Farm3DMaterial.BRICK to "brick",
        Farm3DMaterial.WALLPAPER to "wallpaper",
        Farm3DMaterial.FLAGSTONE to "flagstone",
        Farm3DMaterial.LEATHER to "leather",
        Farm3DMaterial.CERAMIC to "ceramic",
        Farm3DMaterial.PAINTED_WOOD to "painted_wood",
        Farm3DMaterial.WICKER_STRAW to "wicker_straw",
        Farm3DMaterial.BARK to "bark",
        Farm3DMaterial.CONCRETE to "concrete",
        Farm3DMaterial.WOOD_CATHEDRAL to "wood_cathedral",
        Farm3DMaterial.WOOD_PINE to "wood_pine",
        Farm3DMaterial.PLASTIC to "plastic",
        Farm3DMaterial.VELVET to "velvet",
        Farm3DMaterial.MARBLE to "marble",
        Farm3DMaterial.METAL_MATTE to "metal_matte",
        Farm3DMaterial.METAL_POLISHED to "metal_polished"
    )

    fun load(assets: AssetManager): Int {
        val files = try {
            assets.list(DIRECTORY).orEmpty().toSet()
        } catch (e: Exception) {
            Log.w(TAG, "Cannot list optional texture assets", e)
            return 0
        }
        val candidates = names.mapNotNull { (material, name) ->
            val file = listOf("$name.webp", "$name.png").firstOrNull { it in files }
            file?.let { material.toInt() to "$DIRECTORY/$it" }
        }
        if (candidates.isEmpty()) return 0

        val maxSize = IntArray(1)
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxSize, 0)
        if (maxSize[0] < Farm3DTextureAtlasLayout.WIDTH || maxSize[0] < Farm3DTextureAtlasLayout.HEIGHT) {
            Log.w(TAG, "Texture atlas unsupported by this GPU; using procedural materials")
            return 0
        }

        var texture = 0
        var atlas: Bitmap? = null
        try {
            val target = Bitmap.createBitmap(
                Farm3DTextureAtlasLayout.WIDTH,
                Farm3DTextureAtlasLayout.HEIGHT,
                Bitmap.Config.ARGB_8888
            )
            atlas = target
            target.eraseColor(0)
            var loaded = 0
            for ((id, path) in candidates) {
                val pixels = try {
                    decodeTile(assets, path)
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping invalid texture $path", e)
                    null
                } ?: continue
                target.setPixels(
                    Farm3DTextureAtlasLayout.wrapTile(pixels), 0, Farm3DTextureAtlasLayout.TILE,
                    Farm3DTextureAtlasLayout.tileX(id), Farm3DTextureAtlasLayout.tileY(id),
                    Farm3DTextureAtlasLayout.TILE, Farm3DTextureAtlasLayout.TILE
                )
                loaded++
            }
            if (loaded == 0) return 0

            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            texture = ids[0]
            if (texture == 0) return 0
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            // Avoid atlas bleed between materials at deep mip levels. G2 can
            // evaluate a mip-safe layout and real-device distant texture quality.
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, target, 0)
            if (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
                Log.w(TAG, "Atlas upload failed; using procedural materials")
                return 0
            }
            Log.i(TAG, "Loaded $loaded optional material textures")
            val result = texture
            texture = 0 // ownership transfers to the renderer
            return result
        } catch (e: Exception) {
            Log.w(TAG, "Texture atlas unavailable; using procedural materials", e)
            return 0
        } catch (e: OutOfMemoryError) {
            Log.w(TAG, "Texture atlas exceeded memory budget; using procedural materials", e)
            return 0
        } finally {
            if (texture != 0) GLES20.glDeleteTextures(1, intArrayOf(texture), 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            atlas?.recycle()
        }
    }

    private fun decodeTile(assets: AssetManager, path: String): IntArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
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
        val original = assets.open(path).use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val inner = Farm3DTextureAtlasLayout.INNER
        var scaled: Bitmap? = null
        return try {
            val image = Bitmap.createScaledBitmap(original, inner, inner, true)
            scaled = image
            val pixels = IntArray(inner * inner)
            image.getPixels(pixels, 0, inner, 0, 0, inner, inner)
            // A transparent albedo requires a different rendering path. Never
            // interpret its opacity as permission to replace a procedural texel.
            if (pixels.any { it ushr 24 != 255 }) {
                Log.w(TAG, "Ignoring non-opaque texture $path")
                null
            } else pixels
        } finally {
            if (scaled !== original) scaled?.recycle()
            original.recycle()
        }
    }
}
