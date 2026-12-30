package com.example

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.ui.farm3d.ExternalModelSpec
import com.example.ui.farm3d.Farm3DGltfCache
import com.example.ui.farm3d.Farm3DGltfGpuStore
import com.example.ui.farm3d.Farm3DGltfParser
import com.example.ui.farm3d.Farm3DMaterial
import com.example.ui.farm3d.Farm3DModelCatalog
import com.example.ui.farm3d.GltfLoadStatus
import com.example.ui.farm3d.ModelPivotMode
import com.example.ui.farm3d.PreparedGltfPrimitive
import com.example.ui.farm3d.Ray3D
import com.example.ui.farm3d.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Farm3DGltfLoaderTest {

    @Test
    fun parseFromAssetsLoadsBundledAnadoluAmphoraWithNormalizedBoundsTextureAndCeramicMaterial() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val spec = Farm3DModelCatalog.specFor("anadolu_amphora")
        assertNotNull("anadolu_amphora must be registered in Farm3DModelCatalog", spec)

        val asset = Farm3DGltfParser.parseFromAssets(context.assets, spec!!)
        assertEquals("anadolu_amphora", asset.modelId)
        assertEquals(880, asset.totalTriangles)
        assertEquals(880 * 3, asset.totalVertices)
        assertTrue("Expected at least 1 primitive", asset.primitives.isNotEmpty())

        assertEquals("Expected embedded terracotta texture", 1, asset.textures.size)
        val tex = asset.textures[0]
        assertEquals(64, tex.width)
        assertEquals(64, tex.height)
        assertEquals(64 * 64 * 4, tex.rgbaBytes.size)

        // Normalized to BOTTOM_CENTER with targetHeightMeters = 0.84f
        assertEquals(0f, asset.normalizedBounds.minY, 1e-3f)
        assertEquals(0.84f, asset.normalizedBounds.height, 0.02f)
        assertEquals(0f, asset.normalizedBounds.centerX, 1e-3f)
        assertEquals(0f, asset.normalizedBounds.centerZ, 1e-3f)

        val prim = asset.primitives[0]
        assertEquals(prim.vertexCount * PreparedGltfPrimitive.FLOATS_PER_VERTEX, prim.vertices15.size)
        assertEquals(prim.vertexCount * 3, prim.pickPoints.size)
        assertEquals(Farm3DMaterial.CERAMIC, prim.vertices15[12], 1e-4f)
        assertEquals(spec.snowMask, prim.vertices15[10], 1e-4f)
    }

    @Test
    fun buildWorldPickMeshTransformsPreparedGeometryForAccurateRayPicking() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val spec = Farm3DModelCatalog.specFor("anadolu_amphora")!!
        val asset = Farm3DGltfParser.parseFromAssets(context.assets, spec)

        val gpuStore = Farm3DGltfGpuStore()
        val wx = 4.5f
        val fy = 0.25f
        val wz = -3.0f
        val pickMesh = gpuStore.buildWorldPickMesh(
            prepared = asset,
            wx = wx,
            fy = fy,
            wz = wz,
            rotationDeg = 45f,
            scaleX = 1.2f,
            scaleY = 1.0f,
            scaleZ = 1.2f,
            flipX = false
        )
        assertNotNull("World pick mesh must be built for valid GLB asset", pickMesh)

        // Horizontal ray aimed right through middle belly height (fy + 0.42f)
        val hitRay = Ray3D(Vec3(wx - 3.0f, fy + 0.42f, wz), Vec3(1f, 0f, 0f))
        val hitDist = pickMesh!!.hit(hitRay)
        assertNotNull("Center ray should intersect transformed GLB pick mesh", hitDist)
        assertTrue("Hit distance should be positive and plausible", hitDist!! in 2.4f..3.2f)

        // Miss ray passing high above the amphora
        val missRay = Ray3D(Vec3(wx - 3.0f, fy + 2.0f, wz), Vec3(1f, 0f, 0f))
        assertNull("Ray far above the model should return null", pickMesh.hit(missRay))
    }

    @Test
    fun parseBytesHandlesGltfJsonWithDataUriTrsHierarchyAndAutoFlatNormals() {
        // Right-handed triangle on XY plane inside buffer
        val positions = floatArrayOf(
            -0.5f, 0f, 0f,
            0.5f, 0f, 0f,
            0f, 2f, 0f
        )
        val posBytes = floatsToLittleEndianBytes(positions)
        val dataUri = "data:application/octet-stream;base64," + Base64.encodeToString(posBytes, Base64.NO_WRAP)

        // Parent node translates by (+1, +2, 0), child rotates +90 deg around Y and scales by (1, 1, 1)
        val sin45 = sqrt(0.5f)
        val gltfJson = """
            {
              "asset": { "version": "2.0" },
              "scene": 0,
              "scenes": [{ "nodes": [0] }],
              "nodes": [
                { "translation": [1.0, 2.0, 0.0], "children": [1] },
                { "rotation": [0.0, $sin45, 0.0, $sin45], "scale": [1.0, 1.0, 1.0], "mesh": 0 }
              ],
              "meshes": [{
                "primitives": [{
                  "attributes": { "POSITION": 0 }
                }]
              }],
              "buffers": [{ "uri": "$dataUri", "byteLength": ${posBytes.size} }],
              "bufferViews": [{ "buffer": 0, "byteOffset": 0, "byteLength": ${posBytes.size} }],
              "accessors": [{
                "bufferView": 0,
                "componentType": 5126,
                "count": 3,
                "type": "VEC3"
              }]
            }
        """.trimIndent()

        val spec = ExternalModelSpec(
            modelId = "gltf_trs_test",
            assetPath = "inline.gltf",
            pivotMode = ModelPivotMode.ORIGIN,
            targetHeightMeters = null,
            defaultMatId = Farm3DMaterial.WOOD
        )
        val prepared = Farm3DGltfParser.parseBytes(gltfJson.toByteArray(Charsets.UTF_8), spec)
        assertEquals(1, prepared.totalTriangles)
        assertEquals(3, prepared.totalVertices)

        val verts = prepared.primitives[0].vertices15
        // Vertex 0: (-0.5, 0, 0) rotated +90Y -> (0, 0, +0.5), translated (+1, +2, 0) -> (1, 2, 0.5)
        assertEquals(1f, verts[0], 1e-4f)
        assertEquals(2f, verts[1], 1e-4f)
        assertEquals(0.5f, verts[2], 1e-4f)

        // Vertex 2: (0, 2, 0) rotated +90Y -> (0, 2, 0), translated -> (1, 4, 0)
        val v2Base = 2 * PreparedGltfPrimitive.FLOATS_PER_VERTEX
        assertEquals(1f, verts[v2Base], 1e-4f)
        assertEquals(4f, verts[v2Base + 1], 1e-4f)
        assertEquals(0f, verts[v2Base + 2], 1e-4f)

        // Auto flat normal for triangle rotated +90Y around +Z normal -> (+1, 0, 0)
        assertEquals(1f, verts[3], 1e-4f)
        assertEquals(0f, verts[4], 1e-4f)
        assertEquals(0f, verts[5], 1e-4f)
        assertEquals(Farm3DMaterial.WOOD, verts[12], 1e-4f)
    }

    @Test
    fun parseBytesEncodeGlbRoundTripsIndexedColorPbrMetallicAndRigMetadata() {
        val pos = floatArrayOf(
            -1f, 0f, 0f,
            1f, 0f, 0f,
            0f, 1f, 0f
        )
        // UNSIGNED_BYTE normalized COLOR_0 VEC4: [255, 128, 0, 255] per vertex
        val colBytes = byteArrayOf(
            255.toByte(), 0, 0, 255.toByte(),
            255.toByte(), 0, 0, 255.toByte(),
            255.toByte(), 0, 0, 255.toByte()
        )
        // UNSIGNED_INT indices
        val idxBytes = intsToLittleEndianBytes(intArrayOf(0, 1, 2))
        val posBytes = floatsToLittleEndianBytes(pos)

        val bin = ByteBuffer.allocate(posBytes.size + colBytes.size + idxBytes.size)
            .put(posBytes)
            .put(colBytes)
            .put(idxBytes)
            .array()

        val colOffset = posBytes.size
        val idxOffset = colOffset + colBytes.size

        val json = """
            {
              "asset": { "version": "2.0" },
              "meshes": [{
                "primitives": [{
                  "attributes": { "POSITION": 0, "COLOR_0": 1 },
                  "indices": 2,
                  "material": 0
                }]
              }],
              "materials": [{
                "name": "PolishedBrass",
                "pbrMetallicRoughness": {
                  "baseColorFactor": [1.0, 0.8, 0.5, 1.0],
                  "metallicFactor": 0.9,
                  "roughnessFactor": 0.2
                }
              }],
              "skins": [{ "joints": [0, 1, 2, 3] }],
              "animations": [{ "name": "IdleSway" }],
              "buffers": [{ "byteLength": ${bin.size} }],
              "bufferViews": [
                { "buffer": 0, "byteOffset": 0, "byteLength": ${posBytes.size} },
                { "buffer": 0, "byteOffset": $colOffset, "byteLength": ${colBytes.size} },
                { "buffer": 0, "byteOffset": $idxOffset, "byteLength": ${idxBytes.size} }
              ],
              "accessors": [
                { "bufferView": 0, "componentType": 5126, "count": 3, "type": "VEC3" },
                { "bufferView": 1, "componentType": 5121, "count": 3, "type": "VEC4", "normalized": true },
                { "bufferView": 2, "componentType": 5125, "count": 3, "type": "SCALAR" }
              ]
            }
        """.trimIndent()

        val glb = Farm3DGltfParser.encodeGlb(json, bin)
        val spec = ExternalModelSpec(
            modelId = "brass_tri",
            assetPath = "brass_tri.glb",
            pivotMode = ModelPivotMode.BOTTOM_CENTER,
            targetHeightMeters = 2.0f
        )
        val prepared = Farm3DGltfParser.parseBytes(glb, spec)
        assertEquals(2.0f, prepared.normalizedBounds.height, 1e-4f)
        assertEquals(0f, prepared.normalizedBounds.minY, 1e-4f)

        val prim = prepared.primitives[0]
        // COLOR_0 (1, 0, 0, 1) * baseColorFactor (1.0, 0.8, 0.5, 1.0) -> (1, 0, 0, 1)
        assertEquals(1f, prim.vertices15[6], 1e-3f)
        assertEquals(0f, prim.vertices15[7], 1e-3f)
        assertEquals(0f, prim.vertices15[8], 1e-3f)
        // Metallic=0.9, Roughness=0.2 -> METAL_POLISHED
        assertEquals(Farm3DMaterial.METAL_POLISHED, prim.vertices15[12], 1e-4f)
        assertTrue(prepared.rigMetadata.hasSkinning)
        assertEquals(4, prepared.rigMetadata.jointCount)
        assertEquals(listOf("IdleSway"), prepared.rigMetadata.animationNames)
    }

    @Test
    fun cacheDeduplicatesHitsAndEvictsEldestEntryWhenOverMemoryBudget() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val specA = Farm3DModelCatalog.specFor("anadolu_amphora")!!
        val preparedA = Farm3DGltfParser.parseFromAssets(context.assets, specA)
        val assetBytes = preparedA.cpuMemoryBytes
        // Tight budget that holds exactly one asset, forcing eviction when a second distinct model loads
        val cache = Farm3DGltfCache(
            maxMemoryBytes = assetBytes + 2048,
            externalExecutor = Executors.newSingleThreadExecutor()
        )
        var decodeCalls = 0
        val first = cache.getOrLoadSync(specA) {
            decodeCalls++
            preparedA
        }
        val second = cache.getOrLoadSync(specA) {
            decodeCalls++
            preparedA
        }
        assertSame(first, second)
        assertEquals(1, decodeCalls)
        assertEquals(1, cache.cacheMisses)
        assertEquals(1, cache.cacheHits)
        assertEquals(1, cache.cachedModelCount())

        // loadedDigest must NOT bump cacheHits or mutate LRU order
        val digestWithA = cache.loadedDigest(listOf(specA))
        assertEquals(1, cache.cacheHits)

        val specB = specA.copy(modelId = "anadolu_amphora_copy")
        val preparedB = Farm3DGltfParser.parseFromAssets(context.assets, specB)
        cache.getOrLoadSync(specB) { preparedB }

        assertEquals(1, cache.evictions)
        assertEquals(1, cache.cachedModelCount())
        assertTrue(cache.totalCachedBytes() <= cache.maxMemoryBytes)
        assertNotNull(cache.diagnosticFor(specB.modelId))
        assertTrue(cache.loadedDigest(listOf(specA)) != digestWithA)
        assertTrue(cache.diagnosticsSummary().contains("cached=1"))
        assertTrue(cache.diagnosticsSummary().contains("loaded=2"))
        cache.shutdown()
    }

    @Test
    fun missingOrCorruptAssetIsolatesFailureAndActivatesProceduralFallback() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val missingSpec = ExternalModelSpec(
            modelId = "missing_test_prop",
            assetPath = "avlu_models/does_not_exist.glb",
            allowProceduralFallback = true
        )
        val cache = Farm3DGltfCache(externalExecutor = Executors.newSingleThreadExecutor())
        val resMissing = cache.getOrLoadSync(missingSpec) {
            Farm3DGltfParser.parseFromAssets(context.assets, missingSpec)
        }
        assertNull("Missing asset should return null instead of throwing", resMissing)
        val diagMissing = cache.diagnosticFor("missing_test_prop")
        assertNotNull(diagMissing)
        assertEquals(GltfLoadStatus.FALLBACK_PROCEDURAL, diagMissing!!.status)
        assertTrue(diagMissing.fallbackActive)

        val corruptSpec = ExternalModelSpec(
            modelId = "corrupt_prop",
            assetPath = "corrupt.glb",
            allowProceduralFallback = false
        )
        val resCorrupt = cache.getOrLoadSync(corruptSpec) {
            Farm3DGltfParser.parseBytes("not-a-valid-glb-or-json".toByteArray(), corruptSpec)
        }
        assertNull(resCorrupt)
        val diagCorrupt = cache.diagnosticFor("corrupt_prop")
        assertEquals(GltfLoadStatus.ERROR, diagCorrupt!!.status)
        assertTrue(!diagCorrupt.fallbackActive)
        assertTrue(abs(cache.totalCachedBytes()) == 0)
        cache.shutdown()
    }

    @Test
    fun modelCatalogValidatePassesProductionAndFlagsBrokenSpecs() {
        assertTrue("Production catalog must be clean", Farm3DModelCatalog.validate().isEmpty())
        assertTrue(Farm3DModelCatalog.isSymmetric("anadolu_amphora"))
        assertTrue(!Farm3DModelCatalog.isSymmetric("nonexistent_model"))

        val badSpecs = listOf(
            ExternalModelSpec(modelId = "", assetPath = "../escape.glb", targetHeightMeters = -1f, uniformScale = 0f),
            ExternalModelSpec(modelId = "dup", assetPath = "avlu_models/a.glb"),
            ExternalModelSpec(modelId = "dup", assetPath = "avlu_models/a.glb"),
            ExternalModelSpec(modelId = "other", assetPath = "avlu_models/a.glb")
        )
        val issues = Farm3DModelCatalog.validate(badSpecs)
        assertTrue("Expected empty/traversal/invalid scale/duplicate issues, got $issues", issues.size >= 5)
    }

    @Test
    fun parserNormalizesRelativePathsAndRejectsTraversalOutOfRangeAndNaN() {
        assertEquals("avlu_models/mesh.bin", Farm3DGltfParser.resolveSafeRelativePath("avlu_models", "./mesh.bin"))
        assertEquals("avlu_models/tex/a.png", Farm3DGltfParser.resolveSafeRelativePath("avlu_models", "tex/./a.png"))

        val traversalRejected = runCatching {
            Farm3DGltfParser.resolveSafeRelativePath("avlu_models", "../../secret.bin")
        }.isFailure
        assertTrue("Path traversal outside assets root must fail", traversalRejected)

        // Out-of-range vertex index must throw rather than silently clamp
        val posBytes = floatsToLittleEndianBytes(floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f))
        val badIdxBytes = intsToLittleEndianBytes(intArrayOf(0, 1, 99))
        val binBadIdx = ByteBuffer.allocate(posBytes.size + badIdxBytes.size).put(posBytes).put(badIdxBytes).array()
        val jsonBadIdx = """
            {
              "asset": { "version": "2.0" },
              "meshes": [{ "primitives": [{ "attributes": { "POSITION": 0 }, "indices": 1 }] }],
              "buffers": [{ "byteLength": ${binBadIdx.size} }],
              "bufferViews": [
                { "buffer": 0, "byteOffset": 0, "byteLength": ${posBytes.size} },
                { "buffer": 0, "byteOffset": ${posBytes.size}, "byteLength": ${badIdxBytes.size} }
              ],
              "accessors": [
                { "bufferView": 0, "componentType": 5126, "count": 3, "type": "VEC3" },
                { "bufferView": 1, "componentType": 5125, "count": 3, "type": "SCALAR" }
              ]
            }
        """.trimIndent()
        val badIdxSpec = ExternalModelSpec("bad_idx", "bad_idx.glb")
        assertTrue(runCatching { Farm3DGltfParser.parseBytes(Farm3DGltfParser.encodeGlb(jsonBadIdx, binBadIdx), badIdxSpec) }.isFailure)

        // NaN vertex position must throw to prevent GPU framebuffer poisoning
        val nanBytes = floatsToLittleEndianBytes(floatArrayOf(Float.NaN, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f))
        val jsonNan = """
            {
              "asset": { "version": "2.0" },
              "meshes": [{ "primitives": [{ "attributes": { "POSITION": 0 } }] }],
              "buffers": [{ "byteLength": ${nanBytes.size} }],
              "bufferViews": [{ "buffer": 0, "byteOffset": 0, "byteLength": ${nanBytes.size} }],
              "accessors": [{ "bufferView": 0, "componentType": 5126, "count": 3, "type": "VEC3" }]
            }
        """.trimIndent()
        val nanSpec = ExternalModelSpec("nan_pos", "nan_pos.glb")
        assertTrue(runCatching { Farm3DGltfParser.parseBytes(Farm3DGltfParser.encodeGlb(jsonNan, nanBytes), nanSpec) }.isFailure)
    }

    @Test
    fun parserFixesMirroredNodeWindingAndCapturesMultiSkinAndJointAttributes() {
        val posBytes = floatsToLittleEndianBytes(floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f))
        // Dummy JOINTS_0 & WEIGHTS_0 metadata check
        val bin = ByteBuffer.allocate(posBytes.size).put(posBytes).array()
        val json = """
            {
              "asset": { "version": "2.0" },
              "scene": 0,
              "scenes": [{ "nodes": [0] }],
              "nodes": [{ "scale": [-1.0, 1.0, 1.0], "mesh": 0 }],
              "meshes": [{
                "primitives": [{
                  "attributes": { "POSITION": 0, "JOINTS_0": 0, "WEIGHTS_0": 0 }
                }]
              }],
              "skins": [
                { "joints": [0, 1, 2] },
                { "joints": [3, 4] }
              ],
              "animations": [{ "name": "Walk" }, { "name": "Sit" }],
              "buffers": [{ "byteLength": ${bin.size} }],
              "bufferViews": [{ "buffer": 0, "byteOffset": 0, "byteLength": ${bin.size} }],
              "accessors": [{ "bufferView": 0, "componentType": 5126, "count": 3, "type": "VEC3" }]
            }
        """.trimIndent()

        val spec = ExternalModelSpec("mirror_rig", "mirror_rig.glb", pivotMode = ModelPivotMode.ORIGIN)
        val prepared = Farm3DGltfParser.parseBytes(Farm3DGltfParser.encodeGlb(json, bin), spec)

        // Mirrored XY triangle with negative X scale should still produce +Z flat normal after winding flip
        val verts = prepared.primitives[0].vertices15
        assertEquals(0f, verts[3], 1e-4f)
        assertEquals(0f, verts[4], 1e-4f)
        assertEquals(1f, verts[5], 1e-4f)

        assertTrue(prepared.rigMetadata.hasSkinning)
        assertEquals(2, prepared.rigMetadata.skinCount)
        assertEquals(3, prepared.rigMetadata.jointCount)
        assertEquals(5, prepared.rigMetadata.totalJointCount)
        assertTrue(prepared.rigMetadata.hasJointsAndWeights)
        assertEquals(listOf("Walk", "Sit"), prepared.rigMetadata.animationNames)
    }

    @Test
    fun cacheInvalidationCancelsStaleGenerationAndShutdownIsReusable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val spec = Farm3DModelCatalog.specFor("anadolu_amphora")!!
        val prepared = Farm3DGltfParser.parseFromAssets(context.assets, spec)

        val cache = Farm3DGltfCache()
        cache.getOrLoadSync(spec) { prepared }
        assertEquals(1, cache.cachedModelCount())
        cache.invalidate(spec.modelId)
        assertEquals(0, cache.cachedModelCount())
        assertNull(cache.diagnosticFor(spec.modelId))

        // shutdown followed by fresh synchronous use should keep working without RejectedExecutionException
        cache.shutdown()
        assertNotNull(cache.getOrLoadSync(spec) { prepared })
        assertEquals(1, cache.cachedModelCount())
        cache.shutdown()
    }

    @Test
    fun pinnedModelsSurviveHeavyLruEvictionPressure() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val baseSpec = Farm3DModelCatalog.specFor("anadolu_amphora")!!
        val baseAsset = Farm3DGltfParser.parseFromAssets(context.assets, baseSpec)
        val size = baseAsset.cpuMemoryBytes
        val cache = Farm3DGltfCache(maxMemoryBytes = size * 2)

        val pinnedSpec = baseSpec.copy(modelId = "pinned_rig")
        val unpinnedA = baseSpec.copy(modelId = "temp_a")
        val unpinnedB = baseSpec.copy(modelId = "temp_b")
        val unpinnedC = baseSpec.copy(modelId = "temp_c")

        cache.pin("pinned_rig")
        assertTrue(cache.isPinned("pinned_rig"))
        cache.getOrLoadSync(pinnedSpec) { baseAsset }
        cache.getOrLoadSync(unpinnedA) { baseAsset }
        cache.getOrLoadSync(unpinnedB) { baseAsset }
        cache.getOrLoadSync(unpinnedC) { baseAsset }

        assertNotNull("Pinned model must survive LRU eviction", cache.get("pinned_rig"))
        assertTrue("Expected unpinned entries to be evicted", cache.evictions >= 2)
        assertNull("Oldest unpinned entry should be evicted first", cache.get("temp_a"))
        assertNotNull("Newest entry should remain cached", cache.get("temp_c"))

        cache.unpin("pinned_rig")
        cache.getOrLoadSync(baseSpec.copy(modelId = "temp_d")) { baseAsset }
        assertNull("Once unpinned, eldest entry becomes eligible for eviction", cache.get("pinned_rig"))
        cache.shutdown()
    }

    private fun floatsToLittleEndianBytes(values: FloatArray): ByteArray {
        val bb = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (v in values) bb.putFloat(v)
        return bb.array()
    }

    private fun intsToLittleEndianBytes(values: IntArray): ByteArray {
        val bb = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (v in values) bb.putInt(v)
        return bb.array()
    }
}
