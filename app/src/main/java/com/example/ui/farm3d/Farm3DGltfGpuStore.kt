package com.example.ui.farm3d

import android.opengl.GLES20
import android.opengl.Matrix
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * OpenGL ES 2.0 GPU buffer & texture cache for G3 glTF/GLB assets.
 *
 * Strictly owns GPU VBOs and `GL_TEXTURE_2D` handles on the GL thread:
 * - Uploads immutable per-primitive 15-float VBOs (`pos, norm, color, snowMask, gloss, matId, uv`) once.
 * - Uploads embedded `baseColorTexture`s once with sampler wrap/filter settings.
 * - Draws placed instances with `uModel`, `uMVP`, `uNormalMat`, and `uModelTint`.
 * - Tracks exact GPU memory bytes and cleanly frees VBOs/textures on trim, surface disposal, or context loss.
 */
class Farm3DGltfGpuStore {
    companion object {
        private const val TAG = "Farm3DGltfGpuStore"

        internal fun isDarkSwimsuitPixel(r: Int, g: Int, b: Int): Boolean {
            val mx = maxOf(r, maxOf(g, b))
            return r < 145 && (r - b) < 42 && mx < 150
        }

        /**
         * Produces a bathing-only RGBA copy of a base-character skin texture with baked-on dark
         * superhero straps/collar/trunks smoothly filled from surrounding skin pixels while leaving
         * the face/eyes/lips UV box untouched. Strictly used only during bathing alongside PG-13
         * soap foam coverage.
         */
        fun sanitizeBathSkinRgba(rgba: ByteArray, width: Int, height: Int): ByteArray {
            val total = width * height
            if (width <= 0 || height <= 0 || rgba.size < total * 4) return rgba
            val out = rgba.copyOf()
            val faceY = (height * 0.31f).toInt()
            val faceX = (width * 0.35f).toInt()

            // Median warm body-skin fallback color
            val sr = ArrayList<Int>(2048)
            val sg = ArrayList<Int>(2048)
            val sb = ArrayList<Int>(2048)
            val yStart = height / 2
            val yEnd = (height * 4) / 5
            val xStart = (width * 3) / 5
            val xEnd = (width - 16).coerceAtLeast(xStart + 1)
            var y = yStart
            while (y < yEnd) {
                var x = xStart
                while (x < xEnd) {
                    val p = (y * width + x) * 4
                    val r = out[p].toInt() and 0xFF
                    val g = out[p + 1].toInt() and 0xFF
                    val b = out[p + 2].toInt() and 0xFF
                    if (r > 140 && r > g && g > b) {
                        sr.add(r); sg.add(g); sb.add(b)
                    }
                    x += 2
                }
                y += 2
            }
            val medR: Int
            val medG: Int
            val medB: Int
            if (sr.isNotEmpty()) {
                sr.sort(); sg.sort(); sb.sort()
                val mid = sr.size / 2
                medR = sr[mid]; medG = sg[mid]; medB = sb[mid]
            } else {
                medR = 173; medG = 121; medB = 84
            }

            // Mask dark swimsuit pixels + 2px anti-aliased edge dilation (excluding face UV box)
            val mask = BooleanArray(total)
            for (py in 0 until height) {
                val row = py * width
                for (px in 0 until width) {
                    if (py < faceY && px < faceX) continue
                    val p = (row + px) * 4
                    val r = out[p].toInt() and 0xFF
                    val g = out[p + 1].toInt() and 0xFF
                    val b = out[p + 2].toInt() and 0xFF
                    if (isDarkSwimsuitPixel(r, g, b)) {
                        val y0 = (py - 2).coerceAtLeast(0)
                        val y1 = (py + 2).coerceAtMost(height - 1)
                        val x0 = (px - 2).coerceAtLeast(0)
                        val x1 = (px + 2).coerceAtMost(width - 1)
                        for (ny in y0..y1) {
                            val nRow = ny * width
                            for (nx in x0..x1) {
                                if (!(ny < faceY && nx < faceX)) {
                                    mask[nRow + nx] = true
                                }
                            }
                        }
                    }
                }
            }

            val known = BooleanArray(total)
            val workR = IntArray(total)
            val workG = IntArray(total)
            val workB = IntArray(total)
            var maskedCount = 0
            for (i in 0 until total) {
                val p = i * 4
                workR[i] = out[p].toInt() and 0xFF
                workG[i] = out[p + 1].toInt() and 0xFF
                workB[i] = out[p + 2].toInt() and 0xFF
                if (mask[i]) maskedCount++ else known[i] = true
            }
            if (maskedCount == 0) return out

            // Wavefront 4-neighbor propagation from real adjacent skin shading
            val nextKnown = BooleanArray(total)
            for (pass in 0 until 24) {
                System.arraycopy(known, 0, nextKnown, 0, total)
                var filledAny = false
                for (py in 0 until height) {
                    val row = py * width
                    for (px in 0 until width) {
                        val idx = row + px
                        if (!mask[idx] || known[idx]) continue
                        var rr = 0; var gg = 0; var bb = 0; var cnt = 0
                        if (px > 0 && known[idx - 1]) {
                            rr += workR[idx - 1]; gg += workG[idx - 1]; bb += workB[idx - 1]; cnt++
                        }
                        if (px + 1 < width && known[idx + 1]) {
                            rr += workR[idx + 1]; gg += workG[idx + 1]; bb += workB[idx + 1]; cnt++
                        }
                        if (py > 0 && known[idx - width]) {
                            rr += workR[idx - width]; gg += workG[idx - width]; bb += workB[idx - width]; cnt++
                        }
                        if (py + 1 < height && known[idx + width]) {
                            rr += workR[idx + width]; gg += workG[idx + width]; bb += workB[idx + width]; cnt++
                        }
                        if (cnt > 0) {
                            workR[idx] = rr / cnt
                            workG[idx] = gg / cnt
                            workB[idx] = bb / cnt
                            nextKnown[idx] = true
                            filledAny = true
                        }
                    }
                }
                System.arraycopy(nextKnown, 0, known, 0, total)
                if (!filledAny) break
            }

            // Fallback any deep interior masked pixel to median skin tone
            for (i in 0 until total) {
                if (mask[i] && !known[i]) {
                    workR[i] = medR; workG[i] = medG; workB[i] = medB
                }
            }

            // Gentle 3-pass smoothing strictly on masked pixels so filled seams disappear seamlessly
            val smR = IntArray(total)
            val smG = IntArray(total)
            val smB = IntArray(total)
            for (pass in 0 until 3) {
                System.arraycopy(workR, 0, smR, 0, total)
                System.arraycopy(workG, 0, smG, 0, total)
                System.arraycopy(workB, 0, smB, 0, total)
                for (py in 1 until height - 1) {
                    val row = py * width
                    for (px in 1 until width - 1) {
                        val idx = row + px
                        if (!mask[idx]) continue
                        smR[idx] = (workR[idx] * 2 + workR[idx - 1] + workR[idx + 1] + workR[idx - width] + workR[idx + width]) / 6
                        smG[idx] = (workG[idx] * 2 + workG[idx - 1] + workG[idx + 1] + workG[idx - width] + workG[idx + width]) / 6
                        smB[idx] = (workB[idx] * 2 + workB[idx - 1] + workB[idx + 1] + workB[idx - width] + workB[idx + width]) / 6
                    }
                }
                System.arraycopy(smR, 0, workR, 0, total)
                System.arraycopy(smG, 0, workG, 0, total)
                System.arraycopy(smB, 0, workB, 0, total)
            }

            for (i in 0 until total) {
                if (mask[i]) {
                    val p = i * 4
                    out[p] = workR[i].toByte()
                    out[p + 1] = workG[i].toByte()
                    out[p + 2] = workB[i].toByte()
                }
            }
            return out
        }
    }

    private class GpuPrimitive(
        val vboId: Int,
        val vertexCount: Int,
        val material: GltfPbrMaterial,
        val vboBytes: Int
    )

    private class GpuAsset(
        val source: PreparedGltfAsset,
        val primitives: List<GpuPrimitive>,
        val textureIds: IntArray,
        val gpuBytes: Int
    )

    private val uploaded = HashMap<String, GpuAsset>()
    private val uploadedTexturesOnly = HashMap<String, Pair<PreparedGltfAsset, IntArray>>()
    private val uploadedTexturesOnlyBytes = HashMap<String, Int>()
    private val uploadedBathSkinTex = HashMap<String, Triple<PreparedGltfAsset, Int, Int>>() // modelId -> (asset, texIdx, glTexId)
    private val uploadedBathSkinBytes = HashMap<String, Int>()
    private var dynamicSkinnedVboId: Int = 0
    private var dynamicSkinnedVboCapacityBytes: Int = 0
    private var dynamicSkinnedFloatBuf: java.nio.FloatBuffer? = null
    private var stagingByteBuf: ByteBuffer? = null
    private val tmpModel = FloatArray(16)
    private val tmpMvp = FloatArray(16)
    private val tmpNormalMat = FloatArray(9)

    private fun acquireStagingByteBuffer(byteCount: Int): ByteBuffer {
        var buf = stagingByteBuf
        if (buf == null || buf.capacity() < byteCount) {
            val alloc = maxOf(byteCount, (buf?.capacity() ?: 0) * 2, 256 * 1024)
            buf = ByteBuffer.allocateDirect(alloc).order(ByteOrder.nativeOrder())
            stagingByteBuf = buf
        }
        buf.clear()
        buf.limit(byteCount)
        return buf
    }

    fun uploadedCount(): Int = uploaded.size
    fun uploadedTextureOnlyCount(): Int = uploadedTexturesOnly.size
    fun totalGpuBytes(): Int =
        uploaded.values.sumOf { it.gpuBytes } +
            uploadedTexturesOnlyBytes.values.sum() +
            uploadedBathSkinBytes.values.sum() +
            dynamicSkinnedVboCapacityBytes
    fun hasUploaded(modelId: String): Boolean = modelId in uploaded

    /**
     * Drops all tracked GL IDs without calling `glDelete*` when the EGL context has already been lost.
     */
    fun onContextLost() {
        uploaded.clear()
        uploadedTexturesOnly.clear()
        uploadedTexturesOnlyBytes.clear()
        uploadedBathSkinTex.clear()
        uploadedBathSkinBytes.clear()
        dynamicSkinnedVboId = 0
        dynamicSkinnedVboCapacityBytes = 0
        dynamicSkinnedFloatBuf = null
        stagingByteBuf = null
    }

    /**
     * Releases all VBOs and textures on the active GL thread.
     */
    fun releaseAll() {
        for (asset in uploaded.values) {
            deleteAssetResources(asset)
        }
        uploaded.clear()
        for ((_, texIds) in uploadedTexturesOnly.values) {
            val nonZero = texIds.filter { it != 0 }.toIntArray()
            if (nonZero.isNotEmpty()) GLES20.glDeleteTextures(nonZero.size, nonZero, 0)
        }
        uploadedTexturesOnly.clear()
        uploadedTexturesOnlyBytes.clear()
        val bathIds = uploadedBathSkinTex.values.mapNotNull { it.third.takeIf { id -> id != 0 } }.toIntArray()
        if (bathIds.isNotEmpty()) GLES20.glDeleteTextures(bathIds.size, bathIds, 0)
        uploadedBathSkinTex.clear()
        uploadedBathSkinBytes.clear()
        if (dynamicSkinnedVboId != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(dynamicSkinnedVboId), 0)
            dynamicSkinnedVboId = 0
            dynamicSkinnedVboCapacityBytes = 0
        }
        dynamicSkinnedFloatBuf = null
        stagingByteBuf = null
    }

    /**
     * Trims GPU entries for models no longer present in [activeModelIds] when over soft GPU budget.
     */
    fun trimUnused(activeModelIds: Set<String>, maxGpuBytes: Int = 24 * 1024 * 1024) {
        if (totalGpuBytes() <= maxGpuBytes) return
        val it = uploaded.entries.iterator()
        while (it.hasNext() && totalGpuBytes() > maxGpuBytes) {
            val entry = it.next()
            if (entry.key !in activeModelIds) {
                deleteAssetResources(entry.value)
                it.remove()
            }
        }
        if (totalGpuBytes() <= maxGpuBytes) return
        val texIt = uploadedTexturesOnly.entries.iterator()
        while (texIt.hasNext() && totalGpuBytes() > maxGpuBytes) {
            val entry = texIt.next()
            if (entry.key !in activeModelIds) {
                val nonZero = entry.value.second.filter { it != 0 }.toIntArray()
                if (nonZero.isNotEmpty()) GLES20.glDeleteTextures(nonZero.size, nonZero, 0)
                uploadedTexturesOnlyBytes.remove(entry.key)
                uploadedBathSkinTex.remove(entry.key)?.let { (_, _, bathId) ->
                    if (bathId != 0) GLES20.glDeleteTextures(1, intArrayOf(bathId), 0)
                }
                uploadedBathSkinBytes.remove(entry.key)
                texIt.remove()
            }
        }
    }

    /**
     * Uploads [prepared] on the GL thread if not already uploaded (or updates if source changed).
     */
    fun ensureUploaded(prepared: PreparedGltfAsset): Boolean {
        val existing = uploaded[prepared.modelId]
        if (existing != null && existing.source === prepared) return true
        if (existing != null) {
            deleteAssetResources(existing)
            uploaded.remove(prepared.modelId)
        }

        val texIds = IntArray(prepared.textures.size)
        var texBytes = 0
        if (prepared.textures.isNotEmpty()) {
            GLES20.glGenTextures(prepared.textures.size, texIds, 0)
            for ((idx, tex) in prepared.textures.withIndex()) {
                val id = texIds[idx]
                if (id == 0) continue
                val buf = acquireStagingByteBuffer(tex.rgbaBytes.size)
                buf.put(tex.rgbaBytes)
                buf.position(0)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
                GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, validWrap(tex.sampler.wrapS))
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, validWrap(tex.sampler.wrapT))
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, validMagFilter(tex.sampler.magFilter))
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, validMinFilter(tex.sampler.minFilter))
                GLES20.glTexImage2D(
                    GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
                    tex.width, tex.height, 0,
                    GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf
                )
                texBytes += tex.rgbaBytes.size
            }
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        }

        val gpuPrimitives = ArrayList<GpuPrimitive>(prepared.primitives.size)
        val vboIds = IntArray(prepared.primitives.size)
        var vboBytesTotal = 0
        if (prepared.primitives.isNotEmpty()) {
            GLES20.glGenBuffers(prepared.primitives.size, vboIds, 0)
            for ((idx, prim) in prepared.primitives.withIndex()) {
                val vboId = vboIds[idx]
                if (vboId == 0 || prim.vertexCount <= 0) continue
                val byteCount = prim.vertices15.size * 4
                val fBuf = acquireStagingByteBuffer(byteCount).asFloatBuffer()
                fBuf.put(prim.vertices15)
                fBuf.position(0)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, byteCount, fBuf, GLES20.GL_STATIC_DRAW)
                vboBytesTotal += byteCount
                gpuPrimitives.add(GpuPrimitive(vboId, prim.vertexCount, prim.material, byteCount))
            }
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        }

        if (gpuPrimitives.isEmpty()) {
            if (texIds.isNotEmpty()) GLES20.glDeleteTextures(texIds.size, texIds, 0)
            if (vboIds.isNotEmpty()) GLES20.glDeleteBuffers(vboIds.size, vboIds, 0)
            Log.w(TAG, "Failed uploading GPU buffers for glTF '${prepared.modelId}'")
            return false
        }

        uploaded[prepared.modelId] = GpuAsset(
            source = prepared,
            primitives = gpuPrimitives,
            textureIds = texIds,
            gpuBytes = texBytes + vboBytesTotal
        )
        return true
    }

    /**
     * Uploads only the embedded baseColor textures for a CPU-skinned [prepared] asset
     * (avoiding duplicate static VBO allocations for animated meshes).
     */
    fun ensureTexturesUploaded(prepared: PreparedGltfAsset): IntArray {
        val existing = uploadedTexturesOnly[prepared.modelId]
        if (existing != null && existing.first === prepared) return existing.second
        if (existing != null) {
            val nonZero = existing.second.filter { it != 0 }.toIntArray()
            if (nonZero.isNotEmpty()) GLES20.glDeleteTextures(nonZero.size, nonZero, 0)
            uploadedTexturesOnly.remove(prepared.modelId)
            uploadedTexturesOnlyBytes.remove(prepared.modelId)
        }
        val texIds = IntArray(prepared.textures.size)
        var texBytes = 0
        if (prepared.textures.isNotEmpty()) {
            GLES20.glGenTextures(prepared.textures.size, texIds, 0)
            for ((idx, tex) in prepared.textures.withIndex()) {
                val id = texIds[idx]
                if (id == 0) continue
                val buf = acquireStagingByteBuffer(tex.rgbaBytes.size)
                buf.put(tex.rgbaBytes)
                buf.position(0)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
                GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, validWrap(tex.sampler.wrapS))
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, validWrap(tex.sampler.wrapT))
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, validMagFilter(tex.sampler.magFilter))
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, validMinFilter(tex.sampler.minFilter))
                GLES20.glTexImage2D(
                    GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
                    tex.width, tex.height, 0,
                    GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf
                )
                texBytes += tex.width * tex.height * 4
            }
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        }
        uploadedTexturesOnly[prepared.modelId] = prepared to texIds
        uploadedTexturesOnlyBytes[prepared.modelId] = texBytes
        return texIds
    }

    /**
     * Returns a shallow copy of [baseTexIds] with the bathing body material's embedded texture
     * replaced by a lazily uploaded runtime copy free of baked-on dark superhero swimsuit marks.
     */
    fun ensureBathSkinTextureUploaded(
        prepared: PreparedGltfAsset,
        material: GltfPbrMaterial,
        baseTexIds: IntArray
    ): IntArray {
        val texIdx = material.textureIndex
        if (texIdx !in prepared.textures.indices || texIdx !in baseTexIds.indices) return baseTexIds
        val existing = uploadedBathSkinTex[prepared.modelId]
        val bathTexId = if (existing != null && existing.first === prepared && existing.second == texIdx && existing.third != 0) {
            existing.third
        } else {
            if (existing != null && existing.third != 0) {
                GLES20.glDeleteTextures(1, intArrayOf(existing.third), 0)
                uploadedBathSkinTex.remove(prepared.modelId)
                uploadedBathSkinBytes.remove(prepared.modelId)
            }
            val tex = prepared.textures[texIdx]
            val cleanRgba = sanitizeBathSkinRgba(tex.rgbaBytes, tex.width, tex.height)
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val id = ids[0]
            if (id == 0) return baseTexIds
            val buf = acquireStagingByteBuffer(cleanRgba.size)
            buf.put(cleanRgba)
            buf.position(0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, validWrap(tex.sampler.wrapS))
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, validWrap(tex.sampler.wrapT))
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, validMagFilter(tex.sampler.magFilter))
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, validMinFilter(tex.sampler.minFilter))
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA,
                tex.width, tex.height, 0,
                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf
            )
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            uploadedBathSkinTex[prepared.modelId] = Triple(prepared, texIdx, id)
            uploadedBathSkinBytes[prepared.modelId] = tex.width * tex.height * 4
            id
        }
        val copy = baseTexIds.copyOf()
        copy[texIdx] = bathTexId
        return copy
    }

    /**
     * Streams a CPU-skinned 15-float interleaved primitive through a reusable `GL_DYNAMIC_DRAW`
     * VBO using the `#define AVLU_MODEL_UV_TEX` shader so embedded JPEG baseColor textures,
     * UV mapping, PBR lighting, and tinting work identically to static GLBs.
     */
    fun drawDynamicSkinnedPrimitive(
        vertices15: FloatArray,
        vertexCount: Int,
        material: GltfPbrMaterial,
        textureIds: IntArray,
        vpMatrix: FloatArray,
        wx: Float,
        wy: Float,
        wz: Float,
        yawDeg: Float,
        scale: Float,
        tint: Rgba,
        aPos: Int,
        aNormal: Int,
        aColor: Int,
        aSnowMask: Int,
        aGloss: Int,
        aMatId: Int,
        aTexCoord: Int,
        uMVP: Int,
        uModel: Int,
        uNormalMat: Int,
        uModelTex: Int,
        uHasModelTex: Int,
        uModelTint: Int,
        uAlphaCutoff: Int = -1,
        uWindSway: Int = -1,
        uPlayerBend: Int = -1
    ): Boolean {
        val floatCount = vertexCount * PreparedGltfPrimitive.FLOATS_PER_VERTEX
        if (vertexCount <= 0 || floatCount > vertices15.size) return false
        val byteCount = floatCount * 4

        if (dynamicSkinnedVboId == 0) {
            val ids = IntArray(1)
            GLES20.glGenBuffers(1, ids, 0)
            dynamicSkinnedVboId = ids[0]
            if (dynamicSkinnedVboId == 0) return false
        }
        var fBuf = dynamicSkinnedFloatBuf
        if (fBuf == null || fBuf.capacity() < floatCount) {
            val allocFloats = maxOf(floatCount, (fBuf?.capacity() ?: 0) * 2, 16_384 * PreparedGltfPrimitive.FLOATS_PER_VERTEX)
            fBuf = ByteBuffer.allocateDirect(allocFloats * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            dynamicSkinnedFloatBuf = fBuf
        }
        fBuf.clear()
        fBuf.put(vertices15, 0, floatCount)
        fBuf.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, dynamicSkinnedVboId)
        if (byteCount > dynamicSkinnedVboCapacityBytes) {
            val capBytes = maxOf(byteCount, fBuf.capacity() * 4)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, capBytes, null, GLES20.GL_DYNAMIC_DRAW)
            dynamicSkinnedVboCapacityBytes = capBytes
        }
        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, byteCount, fBuf)

        Matrix.setIdentityM(tmpModel, 0)
        Matrix.translateM(tmpModel, 0, wx, wy, wz)
        if (yawDeg != 0f) Matrix.rotateM(tmpModel, 0, yawDeg, 0f, 1f, 0f)
        if (scale != 1f) Matrix.scaleM(tmpModel, 0, scale, scale, scale)
        if (uMVP >= 0) {
            Matrix.multiplyMM(tmpMvp, 0, vpMatrix, 0, tmpModel, 0)
            GLES20.glUniformMatrix4fv(uMVP, 1, false, tmpMvp, 0)
        }
        computeUpperInverseTranspose3x3(tmpModel, tmpNormalMat)
        GLES20.glUniformMatrix4fv(uModel, 1, false, tmpModel, 0)
        if (uNormalMat >= 0) GLES20.glUniformMatrix3fv(uNormalMat, 1, false, tmpNormalMat, 0)
        if (uModelTint >= 0) GLES20.glUniform4f(uModelTint, tint.r, tint.g, tint.b, tint.a)
        if (uWindSway >= 0) GLES20.glUniform1f(uWindSway, 0f)
        if (uPlayerBend >= 0) GLES20.glUniform4f(uPlayerBend, 0f, 0f, 0f, 0f)

        val stride = PreparedGltfPrimitive.BYTES_PER_VERTEX
        try {
            val texId = if (material.textureIndex in textureIds.indices) textureIds[material.textureIndex] else 0
            if (texId != 0 && uModelTex >= 0 && uHasModelTex >= 0) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                GLES20.glUniform1i(uModelTex, 2)
                GLES20.glUniform1f(uHasModelTex, 1f)
            } else if (uHasModelTex >= 0) {
                GLES20.glUniform1f(uHasModelTex, 0f)
            }
            if (uAlphaCutoff >= 0) {
                val cutoff = when (material.alphaMode) {
                    GltfAlphaMode.OPAQUE -> -1f
                    GltfAlphaMode.MASK -> material.alphaCutoff
                    GltfAlphaMode.BLEND -> 0.01f
                }
                GLES20.glUniform1f(uAlphaCutoff, cutoff)
            }

            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, 12)
            GLES20.glEnableVertexAttribArray(aNormal)
            GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, 24)
            GLES20.glEnableVertexAttribArray(aColor)
            GLES20.glVertexAttribPointer(aSnowMask, 1, GLES20.GL_FLOAT, false, stride, 40)
            GLES20.glEnableVertexAttribArray(aSnowMask)
            if (aGloss >= 0) {
                GLES20.glVertexAttribPointer(aGloss, 1, GLES20.GL_FLOAT, false, stride, 44)
                GLES20.glEnableVertexAttribArray(aGloss)
            }
            if (aMatId >= 0) {
                GLES20.glVertexAttribPointer(aMatId, 1, GLES20.GL_FLOAT, false, stride, 48)
                GLES20.glEnableVertexAttribArray(aMatId)
            }
            if (aTexCoord >= 0) {
                GLES20.glVertexAttribPointer(aTexCoord, 2, GLES20.GL_FLOAT, false, stride, 52)
                GLES20.glEnableVertexAttribArray(aTexCoord)
            }

            val blend = material.alphaMode == GltfAlphaMode.BLEND
            if (blend) {
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                GLES20.glDepthMask(false)
            }
            try {
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
            } finally {
                if (blend) {
                    GLES20.glDepthMask(true)
                    GLES20.glDisable(GLES20.GL_BLEND)
                }
            }
        } finally {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        }
        return true
    }

    /**
     * Builds a world-space [FarmPickMesh] for an instance placed at ([wx], [fy], [wz]) so tapping,
     * long-press moving, and customizing external `.glb` models match procedural props pixel-for-pixel.
     */
    fun buildWorldPickMesh(
        prepared: PreparedGltfAsset,
        wx: Float,
        fy: Float,
        wz: Float,
        rotationDeg: Float,
        scaleX: Float,
        scaleY: Float,
        scaleZ: Float,
        flipX: Boolean,
        leanXDeg: Float = 0f,
        leanZDeg: Float = 0f
    ): FarmPickMesh? {
        val totalPts = prepared.primitives.sumOf { it.pickPoints.size }
        if (totalPts < 9) return null
        val rad = rotationDeg * (PI.toFloat() / 180f)
        val c = cos(rad)
        val s = sin(rad)
        val hasLean = leanXDeg != 0f || leanZDeg != 0f
        val radX = leanXDeg * (PI.toFloat() / 180f)
        val cX = if (hasLean) cos(radX) else 1f
        val sX = if (hasLean) sin(radX) else 0f
        val radZ = leanZDeg * (PI.toFloat() / 180f)
        val cZ = if (hasLean) cos(radZ) else 1f
        val sZ = if (hasLean) sin(radZ) else 0f
        val sx = if (flipX) -scaleX else scaleX

        val worldPts = FloatArray(totalPts)
        var dst = 0
        for (prim in prepared.primitives) {
            val pts = prim.pickPoints
            var i = 0
            while (i + 2 < pts.size) {
                val lx = pts[i] * sx
                val ly = pts[i + 1] * scaleY
                val lz = pts[i + 2] * scaleZ
                var rx = lx * c + lz * s
                var ry = ly
                var rz = -lx * s + lz * c
                if (hasLean) {
                    val ryX = ry * cX - rz * sX
                    val rzX = ry * sX + rz * cX
                    val rxZ = rx * cZ - ryX * sZ
                    val ryZ = rx * sZ + ryX * cZ
                    rx = rxZ
                    ry = ryZ
                    rz = rzX
                }
                worldPts[dst++] = wx + rx
                worldPts[dst++] = fy + ry
                worldPts[dst++] = wz + rz
                i += 3
            }
        }
        return FarmPickMesh(worldPts)
    }

    /**
     * Draws all primitives of [modelId] using the `#define AVLU_MODEL_UV_TEX` shader handles.
     */
    fun drawInstance(
        modelId: String,
        vpMatrix: FloatArray,
        wx: Float,
        fy: Float,
        wz: Float,
        rotationDeg: Float,
        scaleX: Float,
        scaleY: Float,
        scaleZ: Float,
        flipX: Boolean,
        tint: Rgba,
        aPos: Int,
        aNormal: Int,
        aColor: Int,
        aSnowMask: Int,
        aGloss: Int,
        aMatId: Int,
        aTexCoord: Int,
        uMVP: Int,
        uModel: Int,
        uNormalMat: Int,
        uModelTex: Int,
        uHasModelTex: Int,
        uModelTint: Int,
        uAlphaCutoff: Int = -1,
        uWindSway: Int = -1,
        windSwayStrength: Float = 0f,
        uPlayerBend: Int = -1,
        playerX: Float = 0f,
        playerY: Float = 0f,
        playerZ: Float = 0f,
        playerBendRadius: Float = 0f,
        leanXDeg: Float = 0f,
        leanZDeg: Float = 0f,
        foliageTint: Rgba? = null,
        accentTint: Rgba? = null,
        foliageDensity: Float = 1f
    ): Boolean {
        val gpu = uploaded[modelId] ?: return false
        Matrix.setIdentityM(tmpModel, 0)
        Matrix.translateM(tmpModel, 0, wx, fy, wz)
        if (leanZDeg != 0f) Matrix.rotateM(tmpModel, 0, leanZDeg, 0f, 0f, 1f)
        if (leanXDeg != 0f) Matrix.rotateM(tmpModel, 0, leanXDeg, 1f, 0f, 0f)
        if (rotationDeg != 0f) Matrix.rotateM(tmpModel, 0, rotationDeg, 0f, 1f, 0f)
        val effSx = if (flipX) -scaleX else scaleX
        Matrix.scaleM(tmpModel, 0, effSx, scaleY, scaleZ)
        if (uMVP >= 0) {
            Matrix.multiplyMM(tmpMvp, 0, vpMatrix, 0, tmpModel, 0)
            GLES20.glUniformMatrix4fv(uMVP, 1, false, tmpMvp, 0)
        }

        computeUpperInverseTranspose3x3(tmpModel, tmpNormalMat)

        GLES20.glUniformMatrix4fv(uModel, 1, false, tmpModel, 0)
        if (uNormalMat >= 0) GLES20.glUniformMatrix3fv(uNormalMat, 1, false, tmpNormalMat, 0)
        if (uModelTint >= 0) GLES20.glUniform4f(uModelTint, tint.r, tint.g, tint.b, tint.a)
        if (uWindSway >= 0) GLES20.glUniform1f(uWindSway, windSwayStrength)
        if (uPlayerBend >= 0) GLES20.glUniform4f(uPlayerBend, playerX, playerY, playerZ, playerBendRadius)

        val stride = PreparedGltfPrimitive.BYTES_PER_VERTEX
        val density = foliageDensity.coerceIn(0f, 1f)
        try {
            for (prim in gpu.primitives) {
                val matName = prim.material.name
                val isAccent = matName.contains("flower", ignoreCase = true) ||
                    matName.contains("apple", ignoreCase = true) ||
                    matName.contains("orange", ignoreCase = true) ||
                    matName.contains("darkred", ignoreCase = true) ||
                    matName.contains("blossom", ignoreCase = true)
                val isFoliage = !isAccent && (
                    prim.material.alphaMode == GltfAlphaMode.MASK ||
                        matName.contains("leaf", ignoreCase = true) ||
                        matName.contains("leaves", ignoreCase = true) ||
                        matName.contains("foliage", ignoreCase = true) ||
                        matName.contains("needle", ignoreCase = true) ||
                        matName.contains("green_tree", ignoreCase = true) ||
                        matName.contains("bush", ignoreCase = true)
                    )
                if ((isFoliage || isAccent) && density <= 0.01f) continue
                if (uModelTint >= 0 && (foliageTint != null || accentTint != null)) {
                    val pt = when {
                        isAccent && accentTint != null -> accentTint
                        isFoliage && foliageTint != null -> foliageTint
                        else -> tint
                    }
                    GLES20.glUniform4f(uModelTint, pt.r, pt.g, pt.b, pt.a)
                }
                val texId = if (prim.material.textureIndex in gpu.textureIds.indices) {
                    gpu.textureIds[prim.material.textureIndex]
                } else 0
                if (texId != 0 && uModelTex >= 0 && uHasModelTex >= 0) {
                    GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                    GLES20.glUniform1i(uModelTex, 2)
                    GLES20.glUniform1f(uHasModelTex, 1f)
                } else if (uHasModelTex >= 0) {
                    GLES20.glUniform1f(uHasModelTex, 0f)
                }
                if (uAlphaCutoff >= 0) {
                    val baseCutoff = when (prim.material.alphaMode) {
                        GltfAlphaMode.OPAQUE -> -1f
                        GltfAlphaMode.MASK -> prim.material.alphaCutoff
                        GltfAlphaMode.BLEND -> 0.01f
                    }
                    val cutoff = if (isFoliage && prim.material.alphaMode == GltfAlphaMode.MASK && density < 0.99f) {
                        (baseCutoff + (1f - density) * 0.42f).coerceIn(baseCutoff, 0.86f)
                    } else {
                        baseCutoff
                    }
                    GLES20.glUniform1f(uAlphaCutoff, cutoff)
                }

                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, prim.vboId)
                GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
                GLES20.glEnableVertexAttribArray(aPos)
                GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, 12)
                GLES20.glEnableVertexAttribArray(aNormal)
                GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, 24)
                GLES20.glEnableVertexAttribArray(aColor)
                GLES20.glVertexAttribPointer(aSnowMask, 1, GLES20.GL_FLOAT, false, stride, 40)
                GLES20.glEnableVertexAttribArray(aSnowMask)
                if (aGloss >= 0) {
                    GLES20.glVertexAttribPointer(aGloss, 1, GLES20.GL_FLOAT, false, stride, 44)
                    GLES20.glEnableVertexAttribArray(aGloss)
                }
                if (aMatId >= 0) {
                    GLES20.glVertexAttribPointer(aMatId, 1, GLES20.GL_FLOAT, false, stride, 48)
                    GLES20.glEnableVertexAttribArray(aMatId)
                }
                if (aTexCoord >= 0) {
                    GLES20.glVertexAttribPointer(aTexCoord, 2, GLES20.GL_FLOAT, false, stride, 52)
                    GLES20.glEnableVertexAttribArray(aTexCoord)
                }

                val blend = prim.material.alphaMode == GltfAlphaMode.BLEND
                if (blend) {
                    GLES20.glEnable(GLES20.GL_BLEND)
                    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                    GLES20.glDepthMask(false)
                }
                try {
                    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, prim.vertexCount)
                } finally {
                    if (blend) {
                        GLES20.glDepthMask(true)
                        GLES20.glDisable(GLES20.GL_BLEND)
                    }
                }
            }
        } finally {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        }
        return true
    }

    /**
     * Draws all primitives of [modelId] using an arbitrary world [modelMatrix] (used for handheld
     * GLB tools attached directly to character hand socket matrices).
     */
    fun drawInstanceWithMatrix(
        modelId: String,
        vpMatrix: FloatArray,
        modelMatrix: FloatArray,
        tint: Rgba,
        aPos: Int,
        aNormal: Int,
        aColor: Int,
        aSnowMask: Int,
        aGloss: Int,
        aMatId: Int,
        aTexCoord: Int,
        uMVP: Int,
        uModel: Int,
        uNormalMat: Int,
        uModelTex: Int,
        uHasModelTex: Int,
        uModelTint: Int,
        uAlphaCutoff: Int = -1,
        uWindSway: Int = -1,
        uPlayerBend: Int = -1,
        primitiveIndices: IntArray? = null
    ): Boolean {
        val gpu = uploaded[modelId] ?: return false
        System.arraycopy(modelMatrix, 0, tmpModel, 0, 16)
        if (uMVP >= 0) {
            Matrix.multiplyMM(tmpMvp, 0, vpMatrix, 0, tmpModel, 0)
            GLES20.glUniformMatrix4fv(uMVP, 1, false, tmpMvp, 0)
        }
        computeUpperInverseTranspose3x3(tmpModel, tmpNormalMat)
        GLES20.glUniformMatrix4fv(uModel, 1, false, tmpModel, 0)
        if (uNormalMat >= 0) GLES20.glUniformMatrix3fv(uNormalMat, 1, false, tmpNormalMat, 0)
        if (uModelTint >= 0) GLES20.glUniform4f(uModelTint, tint.r, tint.g, tint.b, tint.a)
        if (uWindSway >= 0) GLES20.glUniform1f(uWindSway, 0f)
        if (uPlayerBend >= 0) GLES20.glUniform4f(uPlayerBend, 0f, 0f, 0f, 0f)

        val stride = PreparedGltfPrimitive.BYTES_PER_VERTEX
        try {
            for ((primIdx, prim) in gpu.primitives.withIndex()) {
                if (primitiveIndices != null) {
                    var allowed = false
                    for (allowedIdx in primitiveIndices) {
                        if (allowedIdx == primIdx) { allowed = true; break }
                    }
                    if (!allowed) continue
                }
                val texId = if (prim.material.textureIndex in gpu.textureIds.indices) {
                    gpu.textureIds[prim.material.textureIndex]
                } else 0
                if (texId != 0 && uModelTex >= 0 && uHasModelTex >= 0) {
                    GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                    GLES20.glUniform1i(uModelTex, 2)
                    GLES20.glUniform1f(uHasModelTex, 1f)
                } else if (uHasModelTex >= 0) {
                    GLES20.glUniform1f(uHasModelTex, 0f)
                }
                if (uAlphaCutoff >= 0) {
                    val cutoff = when (prim.material.alphaMode) {
                        GltfAlphaMode.OPAQUE -> -1f
                        GltfAlphaMode.MASK -> prim.material.alphaCutoff
                        GltfAlphaMode.BLEND -> 0.01f
                    }
                    GLES20.glUniform1f(uAlphaCutoff, cutoff)
                }
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, prim.vboId)
                GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
                GLES20.glEnableVertexAttribArray(aPos)
                GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, 12)
                GLES20.glEnableVertexAttribArray(aNormal)
                GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, 24)
                GLES20.glEnableVertexAttribArray(aColor)
                GLES20.glVertexAttribPointer(aSnowMask, 1, GLES20.GL_FLOAT, false, stride, 40)
                GLES20.glEnableVertexAttribArray(aSnowMask)
                if (aGloss >= 0) {
                    GLES20.glVertexAttribPointer(aGloss, 1, GLES20.GL_FLOAT, false, stride, 44)
                    GLES20.glEnableVertexAttribArray(aGloss)
                }
                if (aMatId >= 0) {
                    GLES20.glVertexAttribPointer(aMatId, 1, GLES20.GL_FLOAT, false, stride, 48)
                    GLES20.glEnableVertexAttribArray(aMatId)
                }
                if (aTexCoord >= 0) {
                    GLES20.glVertexAttribPointer(aTexCoord, 2, GLES20.GL_FLOAT, false, stride, 52)
                    GLES20.glEnableVertexAttribArray(aTexCoord)
                }
                val blend = prim.material.alphaMode == GltfAlphaMode.BLEND
                if (blend) {
                    GLES20.glEnable(GLES20.GL_BLEND)
                    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                    GLES20.glDepthMask(false)
                }
                try {
                    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, prim.vertexCount)
                } finally {
                    if (blend) {
                        GLES20.glDepthMask(true)
                        GLES20.glDisable(GLES20.GL_BLEND)
                    }
                }
            }
        } finally {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        }
        return true
    }

    private fun deleteAssetResources(asset: GpuAsset) {
        val vboIds = asset.primitives.mapNotNull { it.vboId.takeIf { id -> id != 0 } }.toIntArray()
        if (vboIds.isNotEmpty()) GLES20.glDeleteBuffers(vboIds.size, vboIds, 0)
        val texIds = asset.textureIds.filter { it != 0 }.toIntArray()
        if (texIds.isNotEmpty()) GLES20.glDeleteTextures(texIds.size, texIds, 0)
    }

    private fun computeUpperInverseTranspose3x3(m: FloatArray, out: FloatArray) {
        val a00 = m[0]; val a01 = m[4]; val a02 = m[8]
        val a10 = m[1]; val a11 = m[5]; val a12 = m[9]
        val a20 = m[2]; val a21 = m[6]; val a22 = m[10]
        val c00 = a11 * a22 - a12 * a21
        val c01 = a12 * a20 - a10 * a22
        val c02 = a10 * a21 - a11 * a20
        val det = a00 * c00 + a01 * c01 + a02 * c02
        if (abs(det) < 1e-8f) {
            out[0] = 1f; out[1] = 0f; out[2] = 0f
            out[3] = 0f; out[4] = 1f; out[5] = 0f
            out[6] = 0f; out[7] = 0f; out[8] = 1f
            return
        }
        val inv = 1f / det
        out[0] = c00 * inv
        out[1] = c01 * inv
        out[2] = c02 * inv
        out[3] = (a02 * a21 - a01 * a22) * inv
        out[4] = (a00 * a22 - a02 * a20) * inv
        out[5] = (a01 * a20 - a00 * a21) * inv
        out[6] = (a01 * a12 - a02 * a11) * inv
        out[7] = (a02 * a10 - a00 * a12) * inv
        out[8] = (a00 * a11 - a01 * a10) * inv
    }

    private fun validWrap(w: Int): Int = when (w) {
        GLES20.GL_CLAMP_TO_EDGE, GLES20.GL_MIRRORED_REPEAT, GLES20.GL_REPEAT -> w
        else -> GLES20.GL_REPEAT
    }

    private fun validMagFilter(f: Int): Int = when (f) {
        GLES20.GL_NEAREST, GLES20.GL_LINEAR -> f
        else -> GLES20.GL_LINEAR
    }

    private fun validMinFilter(f: Int): Int = when (f) {
        GLES20.GL_NEAREST, GLES20.GL_LINEAR -> f
        // Without mipmap generation, downsample mipmap filters safely to GL_LINEAR / GL_NEAREST
        GLES20.GL_NEAREST_MIPMAP_NEAREST, GLES20.GL_NEAREST_MIPMAP_LINEAR -> GLES20.GL_NEAREST
        else -> GLES20.GL_LINEAR
    }
}
