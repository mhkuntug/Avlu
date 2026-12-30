package com.example.ui.farm3d

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin glTF 2.0 / GLB 2.0 parser, hierarchy flattener, material mapper,
 * bounding-box normalizer, and CPU asset preparer tailored for Avlu's OpenGL ES 2.0 engine.
 */
object Farm3DGltfParser {
    private const val TAG = "Farm3DGltfParser"

    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val GLB_VERSION_2 = 2
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942  // "BIN\0"

    private const val COMPONENT_BYTE = 5120
    private const val COMPONENT_UNSIGNED_BYTE = 5121
    private const val COMPONENT_SHORT = 5122
    private const val COMPONENT_UNSIGNED_SHORT = 5123
    private const val COMPONENT_UNSIGNED_INT = 5125
    private const val COMPONENT_FLOAT = 5126

    private const val PRIMITIVE_TRIANGLES = 4

    /**
     * Parses a `.glb` or `.gltf` asset from [assets] using [spec] normalization rules.
     */
    fun parseFromAssets(assets: AssetManager, spec: ExternalModelSpec): PreparedGltfAsset {
        val raw = assets.open(spec.assetPath).use { it.readBytes() }
        val baseDir = spec.assetPath.substringBeforeLast('/', "")
        return parseBytes(
            rawBytes = raw,
            spec = spec,
            externalResolver = { uri ->
                val resolved = resolveSafeRelativePath(baseDir, uri)
                assets.open(resolved).use { it.readBytes() }
            }
        )
    }

    internal fun resolveSafeRelativePath(baseDir: String, rawUri: String): String {
        val trimmed = rawUri.trim()
        require(trimmed.isNotEmpty()) { "Empty relative glTF URI" }
        require(!trimmed.startsWith('/')) { "Absolute glTF URI is not allowed: $trimmed" }
        val segments = ArrayDeque<String>()
        if (baseDir.isNotEmpty()) {
            for (seg in baseDir.split('/')) {
                if (seg.isNotEmpty() && seg != ".") segments.addLast(seg)
            }
        }
        for (seg in trimmed.split('/')) {
            when {
                seg.isEmpty() || seg == "." -> Unit
                seg == ".." -> {
                    require(segments.isNotEmpty()) { "Path traversal outside asset root: $trimmed" }
                    segments.removeLast()
                }
                else -> segments.addLast(seg)
            }
        }
        require(segments.isNotEmpty()) { "Resolved glTF URI is empty: $trimmed" }
        return segments.joinToString("/")
    }

    /**
     * Parses raw `.glb` or `.gltf` bytes in memory. [externalResolver] resolves non-data-URI
     * relative buffers or images when loading `.gltf` files.
     */
    fun parseBytes(
        rawBytes: ByteArray,
        spec: ExternalModelSpec,
        externalResolver: ((String) -> ByteArray)? = null,
        imageDecoder: ((ByteArray, GltfSamplerSpec) -> PreparedGltfTexture?)? = null
    ): PreparedGltfAsset {
        require(rawBytes.isNotEmpty()) { "Empty glTF/GLB payload for ${spec.assetPath}" }

        val jsonText: String
        var glbBinChunk: ByteArray? = null

        if (rawBytes.size >= 12 && readIntLE(rawBytes, 0) == GLB_MAGIC) {
            val version = readIntLE(rawBytes, 4)
            val totalLen = readIntLE(rawBytes, 8)
            require(version == GLB_VERSION_2) { "Unsupported GLB version $version (expected 2)" }
            require(totalLen >= 12 && totalLen <= rawBytes.size) {
                "Corrupt GLB length header: $totalLen vs actual ${rawBytes.size}"
            }
            var offset = 12
            var foundJson: String? = null
            while (offset + 8 <= totalLen) {
                val chunkLen = readIntLE(rawBytes, offset)
                val chunkType = readIntLE(rawBytes, offset + 4)
                offset += 8
                require(chunkLen >= 0 && offset + chunkLen <= totalLen) {
                    "Truncated GLB chunk type=$chunkType len=$chunkLen"
                }
                when (chunkType) {
                    CHUNK_JSON -> if (foundJson == null) {
                        foundJson = String(rawBytes, offset, chunkLen, Charsets.UTF_8).trimEnd('\u0000', ' ')
                    }
                    CHUNK_BIN -> if (glbBinChunk == null) {
                        glbBinChunk = rawBytes.copyOfRange(offset, offset + chunkLen)
                    }
                }
                offset += chunkLen
            }
            jsonText = foundJson ?: throw IllegalArgumentException("GLB missing JSON chunk: ${spec.assetPath}")
        } else {
            jsonText = String(rawBytes, Charsets.UTF_8)
        }

        val root = JSONObject(jsonText)
        val buffers = resolveBuffers(root.optJSONArray("buffers"), glbBinChunk, externalResolver)
        val bufferViews = root.optJSONArray("bufferViews")
        val accessors = root.optJSONArray("accessors")
        val samplers = root.optJSONArray("samplers")
        val texturesJson = root.optJSONArray("textures")
        val imagesJson = root.optJSONArray("images")

        // Decode textures referenced by materials
        val decodedTextures = ArrayList<PreparedGltfTexture>()
        val texIndexMap = HashMap<Int, Int>()
        val decoder = imageDecoder ?: ::defaultBitmapDecoder

        fun ensureTexture(gltfTexIndex: Int): Int {
            if (gltfTexIndex < 0 || texturesJson == null || gltfTexIndex >= texturesJson.length()) return -1
            texIndexMap[gltfTexIndex]?.let { return it }
            val texObj = texturesJson.optJSONObject(gltfTexIndex) ?: return -1
            val srcIdx = texObj.optInt("source", -1)
            if (srcIdx < 0 || imagesJson == null || srcIdx >= imagesJson.length()) return -1
            val imgObj = imagesJson.optJSONObject(srcIdx) ?: return -1

            val imgBytes = loadImageBytes(imgObj, bufferViews, buffers, externalResolver) ?: return -1
            val samplerSpec = parseSampler(samplers, texObj.optInt("sampler", -1))
            val prepared = runCatching { decoder(imgBytes, samplerSpec) }
                .onFailure { Log.w(TAG, "Failed decoding glTF texture #$gltfTexIndex for ${spec.modelId}", it) }
                .getOrNull() ?: return -1

            val outIdx = decodedTextures.size
            decodedTextures.add(prepared)
            texIndexMap[gltfTexIndex] = outIdx
            return outIdx
        }

        val materialsJson = root.optJSONArray("materials")
        val parsedMaterials = ArrayList<GltfPbrMaterial>()
        if (materialsJson != null) {
            for (i in 0 until materialsJson.length()) {
                val mObj = materialsJson.optJSONObject(i) ?: JSONObject()
                parsedMaterials.add(parseMaterial(mObj, ::ensureTexture))
            }
        }
        val defaultMaterial = GltfPbrMaterial(name = "default")

        val meshesJson = root.optJSONArray("meshes")
            ?: throw IllegalArgumentException("glTF contains no meshes: ${spec.assetPath}")

        val rigMetadata = extractRigMetadata(root)

        // Collect flattened primitives in authored root space first
        val rawPrimitives = ArrayList<RawPrimitive>()
        val nodesJson = root.optJSONArray("nodes")
        val scenesJson = root.optJSONArray("scenes")
        val activeScene = root.optInt("scene", 0)

        fun visitNode(nodeIndex: Int, parentMat: FloatArray) {
            if (nodesJson == null || nodeIndex !in 0 until nodesJson.length()) return
            val node = nodesJson.optJSONObject(nodeIndex) ?: return
            val localMat = computeNodeLocalMatrix(node)
            val worldMat = mulMat4(parentMat, localMat)
            val normalMat = computeNormalMat3(worldMat)

            val meshIdx = node.optInt("mesh", -1)
            if (meshIdx in 0 until meshesJson.length()) {
                val meshObj = meshesJson.optJSONObject(meshIdx)
                val primsArr = meshObj?.optJSONArray("primitives")
                if (primsArr != null) {
                    for (pIdx in 0 until primsArr.length()) {
                        val primObj = primsArr.optJSONObject(pIdx) ?: continue
                        val built = buildRawPrimitive(
                            primObj = primObj,
                            worldMat = worldMat,
                            normalMat = normalMat,
                            accessors = accessors,
                            bufferViews = bufferViews,
                            buffers = buffers,
                            materials = parsedMaterials,
                            defaultMaterial = defaultMaterial,
                            rigJointCount = rigMetadata.jointCount
                        )
                        if (built != null) rawPrimitives.add(built)
                    }
                }
            }
            val children = node.optJSONArray("children")
            if (children != null) {
                for (c in 0 until children.length()) {
                    visitNode(children.optInt(c, -1), worldMat)
                }
            }
        }

        val identity = identityMat4()
        val sceneNodes = scenesJson?.optJSONObject(activeScene)?.optJSONArray("nodes")
        if (sceneNodes != null && sceneNodes.length() > 0) {
            for (i in 0 until sceneNodes.length()) {
                visitNode(sceneNodes.optInt(i, -1), identity)
            }
        } else if (nodesJson != null && nodesJson.length() > 0) {
            val childSet = HashSet<Int>()
            for (i in 0 until nodesJson.length()) {
                val ch = nodesJson.optJSONObject(i)?.optJSONArray("children") ?: continue
                for (k in 0 until ch.length()) childSet.add(ch.optInt(k, -1))
            }
            for (i in 0 until nodesJson.length()) {
                if (i !in childSet) visitNode(i, identity)
            }
        } else {
            // Bare mesh list without nodes
            for (m in 0 until meshesJson.length()) {
                val primsArr = meshesJson.optJSONObject(m)?.optJSONArray("primitives") ?: continue
                val nIdentity = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
                for (pIdx in 0 until primsArr.length()) {
                    val primObj = primsArr.optJSONObject(pIdx) ?: continue
                    val built = buildRawPrimitive(
                        primObj = primObj,
                        worldMat = identity,
                        normalMat = nIdentity,
                        accessors = accessors,
                        bufferViews = bufferViews,
                        buffers = buffers,
                        materials = parsedMaterials,
                        defaultMaterial = defaultMaterial,
                        rigJointCount = rigMetadata.jointCount
                    )
                    if (built != null) rawPrimitives.add(built)
                }
            }
        }

        require(rawPrimitives.isNotEmpty()) { "No renderable triangle primitives in ${spec.assetPath}" }

        // Compute raw AABB across all primitives
        var rMinX = Float.POSITIVE_INFINITY
        var rMinY = Float.POSITIVE_INFINITY
        var rMinZ = Float.POSITIVE_INFINITY
        var rMaxX = Float.NEGATIVE_INFINITY
        var rMaxY = Float.NEGATIVE_INFINITY
        var rMaxZ = Float.NEGATIVE_INFINITY
        for (rp in rawPrimitives) {
            val pos = rp.positions
            for (i in pos.indices step 3) {
                val x = pos[i]
                val y = pos[i + 1]
                val z = pos[i + 2]
                if (x < rMinX) rMinX = x; if (x > rMaxX) rMaxX = x
                if (y < rMinY) rMinY = y; if (y > rMaxY) rMaxY = y
                if (z < rMinZ) rMinZ = z; if (z > rMaxZ) rMaxZ = z
            }
        }
        val rawHeight = (rMaxY - rMinY).coerceAtLeast(1e-4f)
        val safeUniformScale = if (spec.uniformScale.isFinite() && spec.uniformScale > 0f) spec.uniformScale else 1f
        val safeTargetH = spec.targetHeightMeters?.takeIf { it.isFinite() && it > 0f }
        val targetScale = (safeTargetH?.let { it / rawHeight } ?: 1f) * safeUniformScale
        require(targetScale.isFinite() && targetScale > 0f) {
            "Computed invalid scale=$targetScale for ${spec.assetPath}"
        }
        val pivotX = when (spec.pivotMode) {
            ModelPivotMode.BOTTOM_CENTER, ModelPivotMode.CENTER -> (rMinX + rMaxX) * 0.5f
            ModelPivotMode.ORIGIN -> 0f
        }
        val pivotY = when (spec.pivotMode) {
            ModelPivotMode.BOTTOM_CENTER -> rMinY
            ModelPivotMode.CENTER -> (rMinY + rMaxY) * 0.5f
            ModelPivotMode.ORIGIN -> 0f
        }
        val pivotZ = when (spec.pivotMode) {
            ModelPivotMode.BOTTOM_CENTER, ModelPivotMode.CENTER -> (rMinZ + rMaxZ) * 0.5f
            ModelPivotMode.ORIGIN -> 0f
        }

        val rotRad = spec.rotationOffsetDeg * (PI.toFloat() / 180f)
        val cosR = cos(rotRad)
        val sinR = sin(rotRad)

        var nMinX = Float.POSITIVE_INFINITY
        var nMinY = Float.POSITIVE_INFINITY
        var nMinZ = Float.POSITIVE_INFINITY
        var nMaxX = Float.NEGATIVE_INFINITY
        var nMaxY = Float.NEGATIVE_INFINITY
        var nMaxZ = Float.NEGATIVE_INFINITY

        val finalPrimitives = ArrayList<PreparedGltfPrimitive>(rawPrimitives.size)
        for (rp in rawPrimitives) {
            val vCount = rp.vertexCount
            val verts = FloatArray(vCount * PreparedGltfPrimitive.FLOATS_PER_VERTEX)
            val picks = FloatArray(vCount * 3)
            val mat = rp.material
            val gloss = mat.derivedGloss
            val matId = mat.derivedMatId(spec.defaultMatId)

            for (vi in 0 until vCount) {
                val pBase = vi * 3
                val sx = (rp.positions[pBase] - pivotX) * targetScale
                val sy = (rp.positions[pBase + 1] - pivotY) * targetScale
                val sz = (rp.positions[pBase + 2] - pivotZ) * targetScale

                val px = sx * cosR + sz * sinR
                val py = sy
                val pz = -sx * sinR + sz * cosR

                if (px < nMinX) nMinX = px; if (px > nMaxX) nMaxX = px
                if (py < nMinY) nMinY = py; if (py > nMaxY) nMaxY = py
                if (pz < nMinZ) nMinZ = pz; if (pz > nMaxZ) nMaxZ = pz

                val rnx0 = rp.normals[pBase]
                val rny0 = rp.normals[pBase + 1]
                val rnz0 = rp.normals[pBase + 2]
                val nx = rnx0 * cosR + rnz0 * sinR
                val ny = rny0
                val nz = -rnx0 * sinR + rnz0 * cosR

                val cBase = vi * 4
                val cr = (rp.colors[cBase] * mat.baseColorR).coerceIn(0f, 1f)
                val cg = (rp.colors[cBase + 1] * mat.baseColorG).coerceIn(0f, 1f)
                val cb = (rp.colors[cBase + 2] * mat.baseColorB).coerceIn(0f, 1f)
                val ca = (rp.colors[cBase + 3] * mat.baseColorA).coerceIn(0f, 1f)

                val uvBase = vi * 2
                val u = rp.uvs[uvBase]
                val v = rp.uvs[uvBase + 1]

                picks[pBase] = px
                picks[pBase + 1] = py
                picks[pBase + 2] = pz

                val dst = vi * PreparedGltfPrimitive.FLOATS_PER_VERTEX
                verts[dst] = px
                verts[dst + 1] = py
                verts[dst + 2] = pz
                verts[dst + 3] = nx
                verts[dst + 4] = ny
                verts[dst + 5] = nz
                verts[dst + 6] = cr
                verts[dst + 7] = cg
                verts[dst + 8] = cb
                verts[dst + 9] = ca
                verts[dst + 10] = spec.snowMask
                verts[dst + 11] = gloss
                verts[dst + 12] = matId
                verts[dst + 13] = u
                verts[dst + 14] = v
            }
            finalPrimitives.add(
                PreparedGltfPrimitive(
                    vertices15 = verts,
                    pickPoints = picks,
                    vertexCount = vCount,
                    material = mat,
                    skinnedData = rp.skinnedData
                )
            )
        }

        val normBounds = GltfBounds(nMinX, nMinY, nMinZ, nMaxX, nMaxY, nMaxZ)
        val parsedRig = if (rigMetadata.hasSkinning) {
            Farm3DGltfRigParser.parseRigFromBytes(rawBytes, externalResolver)
        } else null
        return PreparedGltfAsset(
            modelId = spec.modelId,
            assetPath = spec.assetPath,
            primitives = finalPrimitives,
            textures = decodedTextures,
            normalizedBounds = normBounds,
            appliedScale = targetScale,
            rigMetadata = rigMetadata,
            rig = parsedRig
        )
    }

    /**
     * Helper to assemble a spec-compliant GLB 2.0 binary byte array (used by tests & tools).
     */
    fun encodeGlb(json: String, binChunk: ByteArray): ByteArray {
        val jsonRaw = json.toByteArray(Charsets.UTF_8)
        val jsonPad = (4 - (jsonRaw.size % 4)) % 4
        val jsonLen = jsonRaw.size + jsonPad
        val binPad = (4 - (binChunk.size % 4)) % 4
        val binLen = binChunk.size + binPad
        val hasBin = binChunk.isNotEmpty()
        val totalLen = 12 + 8 + jsonLen + (if (hasBin) 8 + binLen else 0)

        val buf = ByteBuffer.allocate(totalLen).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(GLB_MAGIC)
        buf.putInt(GLB_VERSION_2)
        buf.putInt(totalLen)

        buf.putInt(jsonLen)
        buf.putInt(CHUNK_JSON)
        buf.put(jsonRaw)
        repeat(jsonPad) { buf.put(' '.code.toByte()) }

        if (hasBin) {
            buf.putInt(binLen)
            buf.putInt(CHUNK_BIN)
            buf.put(binChunk)
            repeat(binPad) { buf.put(0.toByte()) }
        }
        return buf.array()
    }

    private class RawPrimitive(
        val positions: FloatArray,
        val normals: FloatArray,
        val colors: FloatArray,
        val uvs: FloatArray,
        val vertexCount: Int,
        val material: GltfPbrMaterial,
        val skinnedData: Farm3DSkinning.SkinnedVertexData? = null
    )

    private fun buildRawPrimitive(
        primObj: JSONObject,
        worldMat: FloatArray,
        normalMat: FloatArray,
        accessors: JSONArray?,
        bufferViews: JSONArray?,
        buffers: List<ByteArray>,
        materials: List<GltfPbrMaterial>,
        defaultMaterial: GltfPbrMaterial,
        rigJointCount: Int = 0
    ): RawPrimitive? {
        val mode = primObj.optInt("mode", PRIMITIVE_TRIANGLES)
        if (mode != PRIMITIVE_TRIANGLES) return null
        val attrs = primObj.optJSONObject("attributes") ?: return null
        val posAccessorIdx = attrs.optInt("POSITION", -1)
        if (posAccessorIdx < 0) return null

        val rawPositions = readFloatAccessor(posAccessorIdx, 3, accessors, bufferViews, buffers) ?: return null
        val posCount = rawPositions.size / 3
        if (posCount < 3) return null

        val indicesIdx = primObj.optInt("indices", -1)
        val triangleIndices: IntArray = if (indicesIdx >= 0) {
            readIndicesAccessor(indicesIdx, accessors, bufferViews, buffers) ?: return null
        } else {
            IntArray(posCount) { it }
        }
        val usableCount = (triangleIndices.size / 3) * 3
        if (usableCount < 3) return null

        val rawNormals = attrs.optInt("NORMAL", -1).takeIf { it >= 0 }
            ?.let { readFloatAccessor(it, 3, accessors, bufferViews, buffers) }
        val rawUvs = attrs.optInt("TEXCOORD_0", -1).takeIf { it >= 0 }
            ?.let { readNormalizedOrFloatAccessor(it, 2, accessors, bufferViews, buffers) }
        val colorAccessorIdx = attrs.optInt("COLOR_0", -1)
        val colorComponents = if (colorAccessorIdx >= 0 && accessors != null && colorAccessorIdx < accessors.length()) {
            if (accessors.optJSONObject(colorAccessorIdx)?.optString("type") == "VEC4") 4 else 3
        } else 0
        val rawColors = if (colorAccessorIdx >= 0) {
            readNormalizedOrFloatAccessor(colorAccessorIdx, colorComponents, accessors, bufferViews, buffers)
        } else null

        val jointsAccessorIdx = attrs.optInt("JOINTS_0", -1)
        val weightsAccessorIdx = attrs.optInt("WEIGHTS_0", -1)
        val rawJoints = if (jointsAccessorIdx >= 0) {
            readIntVec4Accessor(jointsAccessorIdx, accessors, bufferViews, buffers)
        } else null
        val rawWeights = if (weightsAccessorIdx >= 0) {
            readNormalizedOrFloatAccessor(weightsAccessorIdx, 4, accessors, bufferViews, buffers)
        } else null
        val hasSkinning = rawJoints != null && rawWeights != null
        val outJoints = if (hasSkinning) IntArray(usableCount * 4) else null
        val outWeights = if (hasSkinning) FloatArray(usableCount * 4) else null

        val morphPosAccessorIdx = primObj.optJSONArray("targets")
            ?.optJSONObject(0)
            ?.optInt("POSITION", -1)
            ?.takeIf { it >= 0 }
        val rawMorphPos = morphPosAccessorIdx?.let {
            readFloatAccessor(it, 3, accessors, bufferViews, buffers)
        }
        val outMorphSize = if (hasSkinning && rawMorphPos != null && rawMorphPos.size >= posCount * 3) {
            FloatArray(usableCount * 3)
        } else null

        val outPos = FloatArray(usableCount * 3)
        val outNorm = FloatArray(usableCount * 3)
        val outCol = FloatArray(usableCount * 4)
        val outUv = FloatArray(usableCount * 2)

        val hasNegativeDet = upperDet3x3(worldMat) < 0f
        for (i in 0 until usableCount) {
            val rawIdx = triangleIndices[i]
            require(rawIdx in 0 until posCount) {
                "Out-of-range vertex index $rawIdx (vertexCount=$posCount)"
            }
            val vIdx = rawIdx
            val srcP = vIdx * 3
            val lx = rawPositions[srcP]
            val ly = rawPositions[srcP + 1]
            val lz = rawPositions[srcP + 2]
            require(lx.isFinite() && ly.isFinite() && lz.isFinite()) {
                "Non-finite vertex position at index $vIdx"
            }
            val wx = worldMat[0] * lx + worldMat[4] * ly + worldMat[8] * lz + worldMat[12]
            val wy = worldMat[1] * lx + worldMat[5] * ly + worldMat[9] * lz + worldMat[13]
            val wz = worldMat[2] * lx + worldMat[6] * ly + worldMat[10] * lz + worldMat[14]
            val dstP = i * 3
            outPos[dstP] = wx
            outPos[dstP + 1] = wy
            outPos[dstP + 2] = wz

            if (rawNormals != null && srcP + 2 < rawNormals.size) {
                val lnx = rawNormals[srcP]
                val lny = rawNormals[srcP + 1]
                val lnz = rawNormals[srcP + 2]
                val tnx = normalMat[0] * lnx + normalMat[3] * lny + normalMat[6] * lnz
                val tny = normalMat[1] * lnx + normalMat[4] * lny + normalMat[7] * lnz
                val tnz = normalMat[2] * lnx + normalMat[5] * lny + normalMat[8] * lnz
                val nLen = sqrt(tnx * tnx + tny * tny + tnz * tnz)
                if (nLen.isFinite() && nLen > 1e-6f) {
                    outNorm[dstP] = tnx / nLen
                    outNorm[dstP + 1] = tny / nLen
                    outNorm[dstP + 2] = tnz / nLen
                } else {
                    outNorm[dstP] = 0f; outNorm[dstP + 1] = 1f; outNorm[dstP + 2] = 0f
                }
            }

            val dstC = i * 4
            if (rawColors != null && colorComponents > 0 && vIdx * colorComponents + (colorComponents - 1) < rawColors.size) {
                val cSrc = vIdx * colorComponents
                outCol[dstC] = rawColors[cSrc]
                outCol[dstC + 1] = rawColors[cSrc + 1]
                outCol[dstC + 2] = rawColors[cSrc + 2]
                outCol[dstC + 3] = if (colorComponents == 4) rawColors[cSrc + 3] else 1f
            } else {
                outCol[dstC] = 1f; outCol[dstC + 1] = 1f; outCol[dstC + 2] = 1f; outCol[dstC + 3] = 1f
            }

            val dstU = i * 2
            if (rawUvs != null && vIdx * 2 + 1 < rawUvs.size) {
                outUv[dstU] = rawUvs[vIdx * 2]
                outUv[dstU + 1] = rawUvs[vIdx * 2 + 1]
            } else {
                outUv[dstU] = 0f; outUv[dstU + 1] = 0f
            }

            if (hasSkinning && outJoints != null && outWeights != null) {
                val jSrc = vIdx * 4
                val dstJ = i * 4
                if (jSrc + 3 < rawJoints!!.size && jSrc + 3 < rawWeights!!.size) {
                    outJoints[dstJ] = rawJoints[jSrc]
                    outJoints[dstJ + 1] = rawJoints[jSrc + 1]
                    outJoints[dstJ + 2] = rawJoints[jSrc + 2]
                    outJoints[dstJ + 3] = rawJoints[jSrc + 3]
                    outWeights[dstJ] = rawWeights[jSrc]
                    outWeights[dstJ + 1] = rawWeights[jSrc + 1]
                    outWeights[dstJ + 2] = rawWeights[jSrc + 2]
                    outWeights[dstJ + 3] = rawWeights[jSrc + 3]
                }
            }
            if (outMorphSize != null && rawMorphPos != null) {
                val dx = rawMorphPos[srcP]
                val dy = rawMorphPos[srcP + 1]
                val dz = rawMorphPos[srcP + 2]
                if (dx.isFinite() && dy.isFinite() && dz.isFinite()) {
                    outMorphSize[dstP] = worldMat[0] * dx + worldMat[4] * dy + worldMat[8] * dz
                    outMorphSize[dstP + 1] = worldMat[1] * dx + worldMat[5] * dy + worldMat[9] * dz
                    outMorphSize[dstP + 2] = worldMat[2] * dx + worldMat[6] * dy + worldMat[10] * dz
                }
            }
        }

        // Preserve outward triangle winding on mirrored nodes (negative 3x3 determinant)
        if (hasNegativeDet) {
            for (t in 0 until usableCount step 3) {
                val i1 = t + 1
                val i2 = t + 2
                swapFloats(outPos, i1 * 3, i2 * 3, 3)
                if (rawNormals != null) swapFloats(outNorm, i1 * 3, i2 * 3, 3)
                if (outMorphSize != null) swapFloats(outMorphSize, i1 * 3, i2 * 3, 3)
                swapFloats(outCol, i1 * 4, i2 * 4, 4)
                swapFloats(outUv, i1 * 2, i2 * 2, 2)
                if (outJoints != null) swapInts(outJoints, i1 * 4, i2 * 4, 4)
                if (outWeights != null) swapFloats(outWeights, i1 * 4, i2 * 4, 4)
            }
        }

        // Compute clean flat triangle normals if model omits NORMAL attribute
        if (rawNormals == null) {
            for (t in 0 until usableCount step 3) {
                val i0 = t * 3
                val i1 = (t + 1) * 3
                val i2 = (t + 2) * 3
                val ux = outPos[i1] - outPos[i0]
                val uy = outPos[i1 + 1] - outPos[i0 + 1]
                val uz = outPos[i1 + 2] - outPos[i0 + 2]
                val vx = outPos[i2] - outPos[i0]
                val vy = outPos[i2 + 1] - outPos[i0 + 1]
                val vz = outPos[i2 + 2] - outPos[i0 + 2]
                var nx = uy * vz - uz * vy
                var ny = uz * vx - ux * vz
                var nz = ux * vy - uy * vx
                val nLen = sqrt(nx * nx + ny * ny + nz * nz)
                if (nLen.isFinite() && nLen > 1e-6f) { nx /= nLen; ny /= nLen; nz /= nLen } else { nx = 0f; ny = 1f; nz = 0f }
                for (k in intArrayOf(i0, i1, i2)) {
                    outNorm[k] = nx; outNorm[k + 1] = ny; outNorm[k + 2] = nz
                }
            }
        }

        val matIdx = primObj.optInt("material", -1)
        val mat = if (matIdx in materials.indices) materials[matIdx] else defaultMaterial
        val skinnedData = if (hasSkinning && outJoints != null && outWeights != null) {
            Farm3DSkinning.SkinnedVertexData.create(
                restPositions = outPos,
                restNormals = outNorm,
                joints4 = outJoints,
                weights4 = outWeights,
                jointCount = maxOf(1, rigJointCount),
                morphSizeDeltas = outMorphSize
            )
        } else null
        return RawPrimitive(outPos, outNorm, outCol, outUv, usableCount, mat, skinnedData)
    }

    private fun swapFloats(arr: FloatArray, aBase: Int, bBase: Int, count: Int) {
        for (c in 0 until count) {
            val tmp = arr[aBase + c]
            arr[aBase + c] = arr[bBase + c]
            arr[bBase + c] = tmp
        }
    }

    private fun swapInts(arr: IntArray, aBase: Int, bBase: Int, count: Int) {
        for (c in 0 until count) {
            val tmp = arr[aBase + c]
            arr[aBase + c] = arr[bBase + c]
            arr[bBase + c] = tmp
        }
    }

    private fun readIntVec4Accessor(
        accessorIdx: Int,
        accessors: JSONArray?,
        bufferViews: JSONArray?,
        buffers: List<ByteArray>
    ): IntArray? {
        if (accessors == null || bufferViews == null || accessorIdx !in 0 until accessors.length()) return null
        val acc = accessors.optJSONObject(accessorIdx) ?: return null
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx !in 0 until bufferViews.length()) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val buf = buffers.getOrNull(bv.optInt("buffer", 0)) ?: return null
        val count = acc.optInt("count", 0)
        if (count <= 0) return null
        val compType = acc.optInt("componentType", COMPONENT_UNSIGNED_BYTE)
        val cSize = componentSize(compType)
        if (cSize <= 0) return null
        val stride = max(4 * cSize, bv.optInt("byteStride", 0))
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        if (baseOffset < 0 || baseOffset + (count - 1) * stride + 4 * cSize > buf.size) return null

        val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
        val out = IntArray(count * 4)
        var dst = 0
        for (i in 0 until count) {
            val row = baseOffset + i * stride
            for (c in 0 until 4) {
                val p = row + c * cSize
                out[dst++] = when (compType) {
                    COMPONENT_UNSIGNED_BYTE -> buf[p].toInt() and 0xFF
                    COMPONENT_UNSIGNED_SHORT -> bb.getShort(p).toInt() and 0xFFFF
                    COMPONENT_UNSIGNED_INT -> bb.getInt(p)
                    else -> 0
                }
            }
        }
        return out
    }

    private fun upperDet3x3(m: FloatArray): Float {
        val a00 = m[0]; val a01 = m[4]; val a02 = m[8]
        val a10 = m[1]; val a11 = m[5]; val a12 = m[9]
        val a20 = m[2]; val a21 = m[6]; val a22 = m[10]
        return a00 * (a11 * a22 - a12 * a21) -
            a01 * (a10 * a22 - a12 * a20) +
            a02 * (a10 * a21 - a11 * a20)
    }

    private fun parseMaterial(obj: JSONObject, resolveTexture: (Int) -> Int): GltfPbrMaterial {
        val pbr = obj.optJSONObject("pbrMetallicRoughness")
        val factor = pbr?.optJSONArray("baseColorFactor")
        val r = factor?.optDouble(0, 1.0)?.toFloat() ?: 1f
        val g = factor?.optDouble(1, 1.0)?.toFloat() ?: 1f
        val b = factor?.optDouble(2, 1.0)?.toFloat() ?: 1f
        val a = factor?.optDouble(3, 1.0)?.toFloat() ?: 1f
        val metallic = pbr?.optDouble("metallicFactor", 0.0)?.toFloat() ?: 0f
        val roughness = pbr?.optDouble("roughnessFactor", 0.7)?.toFloat() ?: 0.7f
        val texIdx = pbr?.optJSONObject("baseColorTexture")?.optInt("index", -1) ?: -1
        val resolvedTex = if (texIdx >= 0) resolveTexture(texIdx) else -1
        val alphaMode = when (obj.optString("alphaMode", "OPAQUE")) {
            "MASK" -> GltfAlphaMode.MASK
            "BLEND" -> GltfAlphaMode.BLEND
            else -> GltfAlphaMode.OPAQUE
        }
        return GltfPbrMaterial(
            name = obj.optString("name", "mat"),
            baseColorR = r.coerceIn(0f, 1f),
            baseColorG = g.coerceIn(0f, 1f),
            baseColorB = b.coerceIn(0f, 1f),
            baseColorA = a.coerceIn(0f, 1f),
            metallicFactor = metallic.coerceIn(0f, 1f),
            roughnessFactor = roughness.coerceIn(0f, 1f),
            textureIndex = resolvedTex,
            alphaMode = alphaMode,
            alphaCutoff = obj.optDouble("alphaCutoff", 0.5).toFloat().coerceIn(0f, 1f),
            doubleSided = obj.optBoolean("doubleSided", false)
        )
    }

    private fun extractRigMetadata(root: JSONObject): GltfRigMetadata {
        val skins = root.optJSONArray("skins")
        val skinCount = skins?.length() ?: 0
        val hasSkinning = skinCount > 0
        var primaryJointCount = 0
        var totalJointCount = 0
        if (skins != null) {
            for (i in 0 until skinCount) {
                val jc = skins.optJSONObject(i)?.optJSONArray("joints")?.length() ?: 0
                if (i == 0) primaryJointCount = jc
                totalJointCount += jc
            }
        }
        var hasJointsAndWeights = false
        val meshes = root.optJSONArray("meshes")
        if (meshes != null) {
            outer@ for (m in 0 until meshes.length()) {
                val prims = meshes.optJSONObject(m)?.optJSONArray("primitives") ?: continue
                for (p in 0 until prims.length()) {
                    val attrs = prims.optJSONObject(p)?.optJSONObject("attributes") ?: continue
                    if (attrs.has("JOINTS_0") && attrs.has("WEIGHTS_0")) {
                        hasJointsAndWeights = true
                        break@outer
                    }
                }
            }
        }
        val anims = root.optJSONArray("animations")
        val animNames = if (anims != null) {
            (0 until anims.length()).map { i -> anims.optJSONObject(i)?.optString("name").orEmpty().ifBlank { "anim_$i" } }
        } else emptyList()
        return GltfRigMetadata(
            hasSkinning = hasSkinning,
            jointCount = primaryJointCount,
            skinCount = skinCount,
            totalJointCount = totalJointCount,
            hasJointsAndWeights = hasJointsAndWeights,
            animationNames = animNames
        )
    }

    private fun resolveBuffers(
        buffersJson: JSONArray?,
        glbBin: ByteArray?,
        externalResolver: ((String) -> ByteArray)?
    ): List<ByteArray> {
        if (buffersJson == null) return if (glbBin != null) listOf(glbBin) else emptyList()
        val out = ArrayList<ByteArray>(buffersJson.length())
        for (i in 0 until buffersJson.length()) {
            val bObj = buffersJson.optJSONObject(i)
            val uri = bObj?.optString("uri", "").orEmpty()
            val bytes = when {
                uri.isEmpty() && i == 0 && glbBin != null -> glbBin
                uri.startsWith("data:") -> decodeDataUri(uri)
                uri.isNotEmpty() && externalResolver != null -> externalResolver(uri)
                else -> ByteArray(0)
            }
            out.add(bytes)
        }
        return out
    }

    private fun loadImageBytes(
        imgObj: JSONObject,
        bufferViews: JSONArray?,
        buffers: List<ByteArray>,
        externalResolver: ((String) -> ByteArray)?
    ): ByteArray? {
        val bvIdx = imgObj.optInt("bufferView", -1)
        if (bvIdx >= 0 && bufferViews != null && bvIdx < bufferViews.length()) {
            val bv = bufferViews.optJSONObject(bvIdx) ?: return null
            val bIdx = bv.optInt("buffer", 0)
            val buf = buffers.getOrNull(bIdx) ?: return null
            val off = bv.optInt("byteOffset", 0)
            val len = bv.optInt("byteLength", 0)
            if (off >= 0 && len > 0 && off + len <= buf.size) {
                return buf.copyOfRange(off, off + len)
            }
        }
        val uri = imgObj.optString("uri", "")
        return when {
            uri.startsWith("data:") -> decodeDataUri(uri)
            uri.isNotEmpty() && externalResolver != null -> runCatching { externalResolver(uri) }.getOrNull()
            else -> null
        }
    }

    private fun parseSampler(samplers: JSONArray?, idx: Int): GltfSamplerSpec {
        if (samplers == null || idx !in 0 until samplers.length()) return GltfSamplerSpec()
        val s = samplers.optJSONObject(idx) ?: return GltfSamplerSpec()
        return GltfSamplerSpec(
            wrapS = s.optInt("wrapS", 10497),
            wrapT = s.optInt("wrapT", 10497),
            magFilter = s.optInt("magFilter", 9729),
            minFilter = s.optInt("minFilter", 9729)
        )
    }

    private fun defaultBitmapDecoder(encoded: ByteArray, sampler: GltfSamplerSpec): PreparedGltfTexture? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(encoded, 0, encoded.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > 512) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        val bmp = BitmapFactory.decodeByteArray(encoded, 0, encoded.size, opts) ?: return null
        return try {
            val w = bmp.width
            val h = bmp.height
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            val rgba = ByteArray(w * h * 4)
            var out = 0
            for (argb in pixels) {
                rgba[out++] = ((argb shr 16) and 0xFF).toByte()
                rgba[out++] = ((argb shr 8) and 0xFF).toByte()
                rgba[out++] = (argb and 0xFF).toByte()
                rgba[out++] = ((argb ushr 24) and 0xFF).toByte()
            }
            PreparedGltfTexture(w, h, rgba, sampler)
        } finally {
            bmp.recycle()
        }
    }

    private fun decodeDataUri(uri: String): ByteArray {
        val comma = uri.indexOf(',')
        if (comma < 0) return ByteArray(0)
        val payload = uri.substring(comma + 1)
        return try {
            Base64.decode(payload, Base64.DEFAULT)
        } catch (_: Throwable) {
            java.util.Base64.getMimeDecoder().decode(payload)
        }
    }

    private fun readIndicesAccessor(
        accessorIdx: Int,
        accessors: JSONArray?,
        bufferViews: JSONArray?,
        buffers: List<ByteArray>
    ): IntArray? {
        if (accessors == null || bufferViews == null || accessorIdx !in 0 until accessors.length()) return null
        val acc = accessors.optJSONObject(accessorIdx) ?: return null
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx !in 0 until bufferViews.length()) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val buf = buffers.getOrNull(bv.optInt("buffer", 0)) ?: return null
        val count = acc.optInt("count", 0)
        if (count <= 0) return null
        val compType = acc.optInt("componentType", COMPONENT_UNSIGNED_SHORT)
        val elemBytes = componentSize(compType)
        val stride = max(elemBytes, bv.optInt("byteStride", 0))
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        if (baseOffset < 0 || baseOffset + (count - 1) * stride + elemBytes > buf.size) return null

        val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
        val out = IntArray(count)
        for (i in 0 until count) {
            val pos = baseOffset + i * stride
            out[i] = when (compType) {
                COMPONENT_UNSIGNED_BYTE -> buf[pos].toInt() and 0xFF
                COMPONENT_UNSIGNED_SHORT -> bb.getShort(pos).toInt() and 0xFFFF
                COMPONENT_UNSIGNED_INT -> bb.getInt(pos)
                else -> return null
            }
        }
        return out
    }

    private fun readFloatAccessor(
        accessorIdx: Int,
        components: Int,
        accessors: JSONArray?,
        bufferViews: JSONArray?,
        buffers: List<ByteArray>
    ): FloatArray? {
        if (accessors == null || bufferViews == null || accessorIdx !in 0 until accessors.length()) return null
        val acc = accessors.optJSONObject(accessorIdx) ?: return null
        if (acc.optInt("componentType", COMPONENT_FLOAT) != COMPONENT_FLOAT) return null
        return readNormalizedOrFloatAccessor(accessorIdx, components, accessors, bufferViews, buffers)
    }

    private fun readNormalizedOrFloatAccessor(
        accessorIdx: Int,
        components: Int,
        accessors: JSONArray?,
        bufferViews: JSONArray?,
        buffers: List<ByteArray>
    ): FloatArray? {
        if (accessors == null || bufferViews == null || accessorIdx !in 0 until accessors.length()) return null
        val acc = accessors.optJSONObject(accessorIdx) ?: return null
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx !in 0 until bufferViews.length()) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val buf = buffers.getOrNull(bv.optInt("buffer", 0)) ?: return null
        val count = acc.optInt("count", 0)
        if (count <= 0) return null
        val compType = acc.optInt("componentType", COMPONENT_FLOAT)
        val cSize = componentSize(compType)
        if (cSize <= 0) return null
        val stride = max(components * cSize, bv.optInt("byteStride", 0))
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        if (baseOffset < 0 || baseOffset + (count - 1) * stride + components * cSize > buf.size) return null

        val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
        val out = FloatArray(count * components)
        var dst = 0
        for (i in 0 until count) {
            val row = baseOffset + i * stride
            for (c in 0 until components) {
                val p = row + c * cSize
                out[dst++] = when (compType) {
                    COMPONENT_FLOAT -> bb.getFloat(p)
                    COMPONENT_UNSIGNED_BYTE -> (buf[p].toInt() and 0xFF) / 255f
                    COMPONENT_UNSIGNED_SHORT -> (bb.getShort(p).toInt() and 0xFFFF) / 65535f
                    COMPONENT_BYTE -> max(-1f, buf[p].toInt() / 127f)
                    COMPONENT_SHORT -> max(-1f, bb.getShort(p).toInt() / 32767f)
                    else -> 0f
                }
            }
        }
        return out
    }

    private fun componentSize(compType: Int): Int = when (compType) {
        COMPONENT_BYTE, COMPONENT_UNSIGNED_BYTE -> 1
        COMPONENT_SHORT, COMPONENT_UNSIGNED_SHORT -> 2
        COMPONENT_UNSIGNED_INT, COMPONENT_FLOAT -> 4
        else -> 0
    }

    private fun readIntLE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)

    // --- Pure Kotlin 4x4 column-major matrix helpers (JVM test safe, zero Android native stubs) ---

    private fun identityMat4(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f
    )

    private fun computeNodeLocalMatrix(node: JSONObject): FloatArray {
        val matArr = node.optJSONArray("matrix")
        if (matArr != null && matArr.length() == 16) {
            return FloatArray(16) { i -> matArr.optDouble(i, if (i % 5 == 0) 1.0 else 0.0).toFloat() }
        }
        val tArr = node.optJSONArray("translation")
        val rArr = node.optJSONArray("rotation")
        val sArr = node.optJSONArray("scale")

        val tx = tArr?.optDouble(0, 0.0)?.toFloat() ?: 0f
        val ty = tArr?.optDouble(1, 0.0)?.toFloat() ?: 0f
        val tz = tArr?.optDouble(2, 0.0)?.toFloat() ?: 0f

        val qx = rArr?.optDouble(0, 0.0)?.toFloat() ?: 0f
        val qy = rArr?.optDouble(1, 0.0)?.toFloat() ?: 0f
        val qz = rArr?.optDouble(2, 0.0)?.toFloat() ?: 0f
        val qw = rArr?.optDouble(3, 1.0)?.toFloat() ?: 1f

        val sx = sArr?.optDouble(0, 1.0)?.toFloat() ?: 1f
        val sy = sArr?.optDouble(1, 1.0)?.toFloat() ?: 1f
        val sz = sArr?.optDouble(2, 1.0)?.toFloat() ?: 1f

        val x2 = qx + qx; val y2 = qy + qy; val z2 = qz + qz
        val xx = qx * x2; val xy = qx * y2; val xz = qx * z2
        val yy = qy * y2; val yz = qy * z2; val zz = qz * z2
        val wx = qw * x2; val wy = qw * y2; val wz = qw * z2

        return floatArrayOf(
            (1f - (yy + zz)) * sx, (xy + wz) * sx, (xz - wy) * sx, 0f,
            (xy - wz) * sy, (1f - (xx + zz)) * sy, (yz + wx) * sy, 0f,
            (xz + wy) * sz, (yz - wx) * sz, (1f - (xx + yy)) * sz, 0f,
            tx, ty, tz, 1f
        )
    }

    private fun mulMat4(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(16)
        for (col in 0..3) {
            val c = col * 4
            val b0 = b[c]; val b1 = b[c + 1]; val b2 = b[c + 2]; val b3 = b[c + 3]
            for (row in 0..3) {
                out[c + row] = a[row] * b0 + a[4 + row] * b1 + a[8 + row] * b2 + a[12 + row] * b3
            }
        }
        return out
    }

    private fun computeNormalMat3(m: FloatArray): FloatArray {
        // Inverse transpose of upper 3x3 column-major matrix
        val a00 = m[0]; val a01 = m[4]; val a02 = m[8]
        val a10 = m[1]; val a11 = m[5]; val a12 = m[9]
        val a20 = m[2]; val a21 = m[6]; val a22 = m[10]

        val c00 = a11 * a22 - a12 * a21
        val c01 = a12 * a20 - a10 * a22
        val c02 = a10 * a21 - a11 * a20
        val det = a00 * c00 + a01 * c01 + a02 * c02
        if (kotlin.math.abs(det) < 1e-8f) {
            return floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        }
        val invDet = 1f / det
        val c10 = a02 * a21 - a01 * a22
        val c11 = a00 * a22 - a02 * a20
        val c12 = a01 * a20 - a00 * a21
        val c20 = a01 * a12 - a02 * a11
        val c21 = a02 * a10 - a00 * a12
        val c22 = a00 * a11 - a01 * a10
        // Columns of inverse-transpose are cofactors scaled by invDet
        return floatArrayOf(
            c00 * invDet, c01 * invDet, c02 * invDet,
            c10 * invDet, c11 * invDet, c12 * invDet,
            c20 * invDet, c21 * invDet, c22 * invDet
        )
    }
}
