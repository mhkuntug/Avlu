package com.example.ui.farm3d

/**
 * Pivot normalization policy applied after computing the full glTF scene-node bounding box.
 */
enum class ModelPivotMode {
    /** Shifts XZ center to 0 and places lowest vertex at Y = 0 (ideal for floor-standing props/trees/furniture). */
    BOTTOM_CENTER,
    /** Shifts full XYZ bounding-box center to (0, 0, 0). */
    CENTER,
    /** Preserves the authored glTF root coordinates unchanged. */
    ORIGIN
}

enum class GltfLoadStatus {
    PENDING,
    LOADED,
    FALLBACK_PROCEDURAL,
    ERROR
}

enum class GltfAlphaMode {
    OPAQUE,
    MASK,
    BLEND
}

enum class ModelCategory {
    PROP,
    TREE,
    FOLIAGE,
    ROCK,
    FURNITURE,
    CHARACTER,
    ANIMAL
}

/**
 * Registry specification for an external glTF 2.0 / GLB 2.0 asset in Avlu.
 */
data class ExternalModelSpec(
    val modelId: String,
    val assetPath: String,
    val category: ModelCategory = ModelCategory.PROP,
    val pivotMode: ModelPivotMode = ModelPivotMode.BOTTOM_CENTER,
    val targetHeightMeters: Float? = null,
    val uniformScale: Float = 1.0f,
    val rotationOffsetDeg: Float = 0f,
    val snowMask: Float = 0.45f,
    val defaultMatId: Float = Farm3DMaterial.PLAIN,
    val footprintWidth: Float = 0.60f,
    val footprintDepth: Float = 0.60f,
    val symmetricFootprint: Boolean = false,
    val windSwayStrength: Float = 0f,
    val cullDistanceMeters: Float = 44f,
    val allowMaterialTint: Boolean = true,
    val allowProceduralFallback: Boolean = true
)

data class GltfBounds(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float
) {
    val width: Float get() = (maxX - minX).coerceAtLeast(0f)
    val height: Float get() = (maxY - minY).coerceAtLeast(0f)
    val depth: Float get() = (maxZ - minZ).coerceAtLeast(0f)
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f

    companion object {
        val EMPTY = GltfBounds(0f, 0f, 0f, 0f, 0f, 0f)
    }
}

data class GltfSamplerSpec(
    val wrapS: Int = 10497, // GL_REPEAT
    val wrapT: Int = 10497, // GL_REPEAT
    val magFilter: Int = 9729, // GL_LINEAR
    val minFilter: Int = 9729 // GL_LINEAR
)

/**
 * Decoded baseColor texture ready on CPU for fast GLES2 upload.
 */
class PreparedGltfTexture(
    val width: Int,
    val height: Int,
    val rgbaBytes: ByteArray,
    val sampler: GltfSamplerSpec
) {
    val byteSize: Int get() = rgbaBytes.size
}

data class GltfPbrMaterial(
    val name: String,
    val baseColorR: Float = 1f,
    val baseColorG: Float = 1f,
    val baseColorB: Float = 1f,
    val baseColorA: Float = 1f,
    val metallicFactor: Float = 0f,
    val roughnessFactor: Float = 0.7f,
    val textureIndex: Int = -1,
    val alphaMode: GltfAlphaMode = GltfAlphaMode.OPAQUE,
    val alphaCutoff: Float = 0.5f,
    val doubleSided: Boolean = false
) {
    val derivedGloss: Float
        get() = ((1f - roughnessFactor).coerceIn(0f, 1f) * 0.72f + metallicFactor.coerceIn(0f, 1f) * 0.25f)
            .coerceIn(0.05f, 0.92f)

    fun derivedMatId(fallbackMatId: Float): Float = when {
        alphaMode == GltfAlphaMode.BLEND && baseColorA < 0.85f -> Farm3DMaterial.GLASS
        metallicFactor >= 0.65f && roughnessFactor <= 0.35f -> Farm3DMaterial.METAL_POLISHED
        metallicFactor >= 0.65f -> Farm3DMaterial.METAL_MATTE
        metallicFactor >= 0.35f -> Farm3DMaterial.METAL
        else -> fallbackMatId
    }
}

/**
 * Unindexed triangle primitive in normalized local model space.
 * Vertex stride = 15 floats:
 * [px, py, pz, nx, ny, nz, r, g, b, a, snowMask, gloss, matId, u, v]
 */
class PreparedGltfPrimitive(
    val vertices15: FloatArray,
    val pickPoints: FloatArray,
    val vertexCount: Int,
    val material: GltfPbrMaterial,
    val skinnedData: Farm3DSkinning.SkinnedVertexData? = null
) {
    companion object {
        const val FLOATS_PER_VERTEX = 15
        const val BYTES_PER_VERTEX = FLOATS_PER_VERTEX * 4
    }

    val triangleCount: Int get() = vertexCount / 3
    val byteSize: Int get() = vertices15.size * 4 + pickPoints.size * 4
}

/** Metadata summary preserved from glTF skins/animations for G5 skeletal compatibility. */
data class GltfRigMetadata(
    val hasSkinning: Boolean = false,
    val jointCount: Int = 0,
    val skinCount: Int = 0,
    val totalJointCount: Int = jointCount,
    val hasJointsAndWeights: Boolean = false,
    val animationNames: List<String> = emptyList()
)

class PreparedGltfAsset(
    val modelId: String,
    val assetPath: String,
    val primitives: List<PreparedGltfPrimitive>,
    val textures: List<PreparedGltfTexture>,
    val normalizedBounds: GltfBounds,
    val appliedScale: Float,
    val rigMetadata: GltfRigMetadata = GltfRigMetadata(),
    val rig: PreparedGltfRig? = null
) {
    val totalVertices: Int = primitives.sumOf { it.vertexCount }
    val totalTriangles: Int = primitives.sumOf { it.triangleCount }
    val cpuMemoryBytes: Int = primitives.sumOf { it.byteSize } + textures.sumOf { it.byteSize }
}

data class GltfLoadDiagnostic(
    val modelId: String,
    val assetPath: String,
    val status: GltfLoadStatus,
    val message: String = "",
    val vertexCount: Int = 0,
    val triangleCount: Int = 0,
    val textureCount: Int = 0,
    val cpuBytes: Int = 0,
    val loadTimeMs: Long = 0L,
    val fallbackActive: Boolean = false
)
