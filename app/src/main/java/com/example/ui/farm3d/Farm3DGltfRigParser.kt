package com.example.ui.farm3d

import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Fully parsed glTF 2.0 skeletal rig ready for [Farm3DSkeleton] evaluation and [Farm3DSkinning].
 */
class PreparedGltfRig(
    val joints: List<Farm3DSkeleton.SkeletonJoint>,
    val clips: List<Farm3DSkeleton.AnimationClip>,
    val jointNameToIndex: Map<String, Int> = joints.mapIndexed { idx, j -> j.name.lowercase() to idx }.toMap()
) {
    /** Finds a clip by exact case-insensitive name, or null if absent. */
    fun findClip(name: String): Farm3DSkeleton.AnimationClip? =
        clips.firstOrNull { it.name.equals(name, ignoreCase = true) }

    /**
     * Resolves an animation clip for a semantic gameplay role (e.g. "idle", "walk", "run",
     * "sit", "sleep", "work", "wave", "hold") across Mixamo/Quaternius/custom clip naming conventions.
     */
    fun resolveClipByRole(role: String): Farm3DSkeleton.AnimationClip? {
        val key = role.lowercase().trim()
        val aliases = when (key) {
            "idle" -> listOf("idle", "breath", "stand", "bekle")
            "walk" -> listOf("walk", "stroll", "yuru")
            "run" -> listOf("run", "sprint", "jog", "kos")
            "sit" -> listOf("sit", "chair", "otur")
            "sleep" -> listOf("sleep", "lie", "bed", "rest", "uyu")
            "work" -> listOf("work", "chop", "dig", "harvest", "water", "hoe", "calis")
            "wave" -> listOf("wave", "hello", "greet", "el_salla")
            "hold" -> listOf("hold", "carry", "tut", "tasi")
            else -> listOf(key)
        }
        for (alias in aliases) {
            clips.firstOrNull { it.name.equals(alias, ignoreCase = true) }?.let { return it }
        }
        for (alias in aliases) {
            clips.firstOrNull { it.name.lowercase().contains(alias) }?.let { return it }
        }
        return null
    }

    /** Finds a joint index matching any alias fragment (e.g. "RightHand", "Hand_R", "Head"). */
    fun findJointIndex(vararg nameHints: String): Int {
        for (hint in nameHints) {
            val h = hint.lowercase()
            jointNameToIndex[h]?.let { return it }
        }
        for (hint in nameHints) {
            val h = hint.lowercase()
            val match = joints.indexOfFirst { it.name.lowercase().contains(h) }
            if (match >= 0) return match
        }
        return -1
    }
}

/**
 * Self-contained glTF 2.0 / GLB 2.0 rig and animation clip parser for G5 skeletal characters.
 * Keeps static prop/nature parsing in [Farm3DGltfParser] completely isolated and untouched.
 */
object Farm3DGltfRigParser {
    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val GLB_VERSION_2 = 2
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942  // "BIN\0"
    private const val COMPONENT_FLOAT = 5126

    /**
     * Parses the primary skin and all valid joint animation clips from raw `.glb` or `.gltf` bytes.
     * Returns null safely if the asset is static (no skin), truncated, or corrupt.
     */
    fun parseRigFromBytes(
        rawBytes: ByteArray,
        externalResolver: ((String) -> ByteArray)? = null
    ): PreparedGltfRig? {
        if (rawBytes.isEmpty()) return null
        val (jsonText, binChunk) = extractJsonAndBin(rawBytes) ?: return null
        val root = try {
            JSONObject(jsonText)
        } catch (_: Exception) {
            return null
        }
        val skins = root.optJSONArray("skins") ?: return null
        if (skins.length() == 0) return null
        val primarySkin = skins.optJSONObject(0) ?: return null
        val jointNodesArr = primarySkin.optJSONArray("joints") ?: return null
        if (jointNodesArr.length() == 0) return null

        val nodes = root.optJSONArray("nodes") ?: return null
        val accessors = root.optJSONArray("accessors")
        val bufferViews = root.optJSONArray("bufferViews")
        val buffers = resolveBuffers(root.optJSONArray("buffers"), binChunk, externalResolver)

        val jointCount = jointNodesArr.length()
        val nodeToJoint = HashMap<Int, Int>(jointCount * 2)
        val jointNodeIndices = IntArray(jointCount)
        for (jIdx in 0 until jointCount) {
            val nIdx = jointNodesArr.optInt(jIdx, -1)
            if (nIdx !in 0 until nodes.length()) return null
            jointNodeIndices[jIdx] = nIdx
            nodeToJoint[nIdx] = jIdx
        }

        // Resolve parent node indices across the entire scene node table.
        val parentNodeOf = IntArray(nodes.length()) { -1 }
        for (nIdx in 0 until nodes.length()) {
            val children = nodes.optJSONObject(nIdx)?.optJSONArray("children") ?: continue
            for (c in 0 until children.length()) {
                val childIdx = children.optInt(c, -1)
                if (childIdx in parentNodeOf.indices) {
                    parentNodeOf[childIdx] = nIdx
                }
            }
        }

        // Read inverse bind matrices (16 column-major floats per joint; safe identity fallback).
        val ibmAccessorIdx = primarySkin.optInt("inverseBindMatrices", -1)
        val ibmFloats = if (ibmAccessorIdx >= 0) {
            readFloatAccessor(ibmAccessorIdx, 16, accessors, bufferViews, buffers)
        } else null

        val joints = ArrayList<Farm3DSkeleton.SkeletonJoint>(jointCount)
        for (jIdx in 0 until jointCount) {
            val nIdx = jointNodeIndices[jIdx]
            val nodeObj = nodes.optJSONObject(nIdx) ?: JSONObject()
            val name = nodeObj.optString("name", "").ifBlank { "joint_$jIdx" }
            val parentNode = parentNodeOf[nIdx]
            val parentJoint = if (parentNode >= 0) nodeToJoint[parentNode] ?: -1 else -1
            val restPose = parseNodeRestPose(nodeObj)
            val ibm = FloatArray(16)
            if (ibmFloats != null && (jIdx + 1) * 16 <= ibmFloats.size && allFinite(ibmFloats, jIdx * 16, 16)) {
                System.arraycopy(ibmFloats, jIdx * 16, ibm, 0, 16)
            } else {
                ibm[0] = 1f; ibm[5] = 1f; ibm[10] = 1f; ibm[15] = 1f
            }
            joints.add(
                Farm3DSkeleton.SkeletonJoint(
                    name = name,
                    parentIndex = parentJoint,
                    restPose = restPose,
                    inverseBindMatrix = ibm
                )
            )
        }

        val clips = parseAnimations(
            animsJson = root.optJSONArray("animations"),
            nodeToJoint = nodeToJoint,
            accessors = accessors,
            bufferViews = bufferViews,
            buffers = buffers
        )
        return PreparedGltfRig(joints = joints, clips = clips)
    }

    private fun parseAnimations(
        animsJson: JSONArray?,
        nodeToJoint: Map<Int, Int>,
        accessors: JSONArray?,
        bufferViews: JSONArray?,
        buffers: List<ByteArray>
    ): List<Farm3DSkeleton.AnimationClip> {
        if (animsJson == null || animsJson.length() == 0) return emptyList()
        val result = ArrayList<Farm3DSkeleton.AnimationClip>(animsJson.length())

        for (aIdx in 0 until animsJson.length()) {
            val animObj = animsJson.optJSONObject(aIdx) ?: continue
            val samplers = animObj.optJSONArray("samplers") ?: continue
            val channels = animObj.optJSONArray("channels") ?: continue
            val name = animObj.optString("name", "").ifBlank { "anim_$aIdx" }

            val parsedChannels = ArrayList<Farm3DSkeleton.BoneKeyframes>(channels.length())
            var maxDuration = 0f

            for (cIdx in 0 until channels.length()) {
                val chObj = channels.optJSONObject(cIdx) ?: continue
                val samplerIdx = chObj.optInt("sampler", -1)
                if (samplerIdx !in 0 until samplers.length()) continue
                val target = chObj.optJSONObject("target") ?: continue
                val nodeIdx = target.optInt("node", -1)
                val jointIdx = nodeToJoint[nodeIdx] ?: continue
                val path = target.optString("path", "").lowercase()
                if (path != "translation" && path != "rotation" && path != "scale") continue

                val samplerObj = samplers.optJSONObject(samplerIdx) ?: continue
                val times = readFloatAccessor(samplerObj.optInt("input", -1), 1, accessors, bufferViews, buffers)
                    ?: continue
                if (times.isEmpty() || !allFinite(times, 0, times.size)) continue
                val lastTime = times[times.lastIndex]
                if (lastTime > maxDuration) maxDuration = lastTime

                val outIdx = samplerObj.optInt("output", -1)
                when (path) {
                    "translation" -> {
                        val vals = readFloatAccessor(outIdx, 3, accessors, bufferViews, buffers) ?: continue
                        if (vals.size < times.size * 3 || !allFinite(vals, 0, times.size * 3)) continue
                        val arr = Array(times.size) { i ->
                            Vec3(vals[i * 3], vals[i * 3 + 1], vals[i * 3 + 2])
                        }
                        parsedChannels.add(
                            Farm3DSkeleton.BoneKeyframes(jointIdx, times, translations = arr)
                        )
                    }
                    "rotation" -> {
                        val vals = readFloatAccessor(outIdx, 4, accessors, bufferViews, buffers) ?: continue
                        if (vals.size < times.size * 4 || !allFinite(vals, 0, times.size * 4)) continue
                        val arr = Array(times.size) { i ->
                            Farm3DSkeleton.Quat(
                                vals[i * 4], vals[i * 4 + 1], vals[i * 4 + 2], vals[i * 4 + 3]
                            ).normalized()
                        }
                        parsedChannels.add(
                            Farm3DSkeleton.BoneKeyframes(jointIdx, times, rotations = arr)
                        )
                    }
                    "scale" -> {
                        val vals = readFloatAccessor(outIdx, 3, accessors, bufferViews, buffers) ?: continue
                        if (vals.size < times.size * 3 || !allFinite(vals, 0, times.size * 3)) continue
                        val arr = Array(times.size) { i ->
                            Vec3(vals[i * 3], vals[i * 3 + 1], vals[i * 3 + 2])
                        }
                        parsedChannels.add(
                            Farm3DSkeleton.BoneKeyframes(jointIdx, times, scales = arr)
                        )
                    }
                }
            }

            if (parsedChannels.isNotEmpty()) {
                result.add(
                    Farm3DSkeleton.AnimationClip(
                        name = name,
                        durationSec = maxDuration.coerceAtLeast(1e-3f),
                        channels = parsedChannels
                    )
                )
            }
        }
        return result
    }

    private fun parseNodeRestPose(nodeObj: JSONObject): Farm3DSkeleton.LocalBonePose {
        val tArr = nodeObj.optJSONArray("translation")
        val rArr = nodeObj.optJSONArray("rotation")
        val sArr = nodeObj.optJSONArray("scale")
        if (tArr != null || rArr != null || sArr != null) {
            val t = if (tArr != null && tArr.length() >= 3) {
                Vec3(safeFloat(tArr, 0), safeFloat(tArr, 1), safeFloat(tArr, 2))
            } else Vec3(0f, 0f, 0f)
            val r = if (rArr != null && rArr.length() >= 4) {
                Farm3DSkeleton.Quat(
                    safeFloat(rArr, 0), safeFloat(rArr, 1), safeFloat(rArr, 2), safeFloat(rArr, 3, 1f)
                ).normalized()
            } else Farm3DSkeleton.Quat.IDENTITY
            val s = if (sArr != null && sArr.length() >= 3) {
                Vec3(safeFloat(sArr, 0, 1f), safeFloat(sArr, 1, 1f), safeFloat(sArr, 2, 1f))
            } else Vec3(1f, 1f, 1f)
            return Farm3DSkeleton.LocalBonePose(t, r, s)
        }
        val mArr = nodeObj.optJSONArray("matrix")
        if (mArr != null && mArr.length() >= 16) {
            val tx = safeFloat(mArr, 12)
            val ty = safeFloat(mArr, 13)
            val tz = safeFloat(mArr, 14)
            val sx = vecLen(safeFloat(mArr, 0, 1f), safeFloat(mArr, 1), safeFloat(mArr, 2))
            val sy = vecLen(safeFloat(mArr, 4), safeFloat(mArr, 5, 1f), safeFloat(mArr, 6))
            val sz = vecLen(safeFloat(mArr, 8), safeFloat(mArr, 9), safeFloat(mArr, 10, 1f))
            return Farm3DSkeleton.LocalBonePose(
                translation = Vec3(tx, ty, tz),
                rotation = Farm3DSkeleton.Quat.IDENTITY,
                scale = Vec3(
                    if (sx > 1e-5f) sx else 1f,
                    if (sy > 1e-5f) sy else 1f,
                    if (sz > 1e-5f) sz else 1f
                )
            )
        }
        return Farm3DSkeleton.LocalBonePose()
    }

    private fun extractJsonAndBin(rawBytes: ByteArray): Pair<String, ByteArray?>? {
        if (rawBytes.size >= 12 && readIntLE(rawBytes, 0) == GLB_MAGIC) {
            val version = readIntLE(rawBytes, 4)
            val totalLen = readIntLE(rawBytes, 8)
            if (version != GLB_VERSION_2 || totalLen < 12 || totalLen > rawBytes.size) return null
            var offset = 12
            var jsonText: String? = null
            var binChunk: ByteArray? = null
            while (offset + 8 <= totalLen) {
                val chunkLen = readIntLE(rawBytes, offset)
                val chunkType = readIntLE(rawBytes, offset + 4)
                offset += 8
                if (chunkLen < 0 || offset + chunkLen > totalLen) return null
                when (chunkType) {
                    CHUNK_JSON -> if (jsonText == null) {
                        jsonText = String(rawBytes, offset, chunkLen, Charsets.UTF_8).trimEnd('\u0000', ' ')
                    }
                    CHUNK_BIN -> if (binChunk == null) {
                        binChunk = rawBytes.copyOfRange(offset, offset + chunkLen)
                    }
                }
                offset += chunkLen
            }
            return jsonText?.let { it to binChunk }
        }
        return String(rawBytes, Charsets.UTF_8) to null
    }

    private fun resolveBuffers(
        buffersJson: JSONArray?,
        glbBin: ByteArray?,
        externalResolver: ((String) -> ByteArray)?
    ): List<ByteArray> {
        if (buffersJson == null) return if (glbBin != null) listOf(glbBin) else emptyList()
        val out = ArrayList<ByteArray>(buffersJson.length())
        for (i in 0 until buffersJson.length()) {
            val uri = buffersJson.optJSONObject(i)?.optString("uri", "").orEmpty()
            val bytes = when {
                uri.isEmpty() && i == 0 && glbBin != null -> glbBin
                uri.startsWith("data:") -> decodeDataUri(uri)
                uri.isNotEmpty() && externalResolver != null -> runCatching { externalResolver(uri) }.getOrDefault(ByteArray(0))
                else -> ByteArray(0)
            }
            out.add(bytes)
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
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx !in 0 until bufferViews.length()) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val buf = buffers.getOrNull(bv.optInt("buffer", 0)) ?: return null
        val count = acc.optInt("count", 0)
        if (count <= 0) return null
        val stride = max(components * 4, bv.optInt("byteStride", 0))
        val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        if (baseOffset < 0 || baseOffset + (count - 1).toLong() * stride + components * 4L > buf.size.toLong()) {
            return null
        }
        val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
        val out = FloatArray(count * components)
        var dst = 0
        for (i in 0 until count) {
            val pos = baseOffset + i * stride
            for (c in 0 until components) {
                out[dst++] = bb.getFloat(pos + c * 4)
            }
        }
        return out
    }

    private fun decodeDataUri(uri: String): ByteArray {
        val comma = uri.indexOf(',')
        if (comma < 0) return ByteArray(0)
        val payload = uri.substring(comma + 1)
        return runCatching { java.util.Base64.getMimeDecoder().decode(payload) }.getOrDefault(ByteArray(0))
    }

    private fun readIntLE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)

    private fun safeFloat(arr: JSONArray, index: Int, default: Float = 0f): Float {
        val v = arr.optDouble(index, default.toDouble()).toFloat()
        return if (v.isFinite()) v else default
    }

    private fun vecLen(x: Float, y: Float, z: Float): Float = sqrt(x * x + y * y + z * z)

    private fun allFinite(arr: FloatArray, start: Int, count: Int): Boolean {
        val end = (start + count).coerceAtMost(arr.size)
        for (i in start until end) if (!arr[i].isFinite()) return false
        return true
    }
}
