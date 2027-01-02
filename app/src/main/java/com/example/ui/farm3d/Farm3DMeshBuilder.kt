package com.example.ui.farm3d

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Packed RGB(A) color helper for realistic procedural vertex coloring.
 */
data class Rgba(val r: Float, val g: Float, val b: Float, val a: Float = 1f) {
    fun shade(mul: Float): Rgba = Rgba(
        (r * mul).coerceIn(0f, 1f),
        (g * mul).coerceIn(0f, 1f),
        (b * mul).coerceIn(0f, 1f),
        a
    )

    companion object {
        fun fromHex(hex: Long, alpha: Float = 1f): Rgba = Rgba(
            r = ((hex shr 16) and 0xFF) / 255f,
            g = ((hex shr 8) and 0xFF) / 255f,
            b = (hex and 0xFF) / 255f,
            a = alpha
        )

        fun fromCompose(color: androidx.compose.ui.graphics.Color): Rgba =
            Rgba(color.red, color.green, color.blue, color.alpha)

        fun lerp(a: Rgba, b: Rgba, t: Float): Rgba {
            val c = t.coerceIn(0f, 1f)
            return Rgba(
                a.r + (b.r - a.r) * c,
                a.g + (b.g - a.g) * c,
                a.b + (b.b - a.b) * c,
                a.a + (b.a - a.a) * c
            )
        }
    }
}

/** Scoped per-source-material visual override pushed/popped alongside the matrix stack. */
data class MaterialOverride(
    val color: Rgba,
    val matId: Float,
    val gloss: Float,
    val preserveAlpha: Boolean = true,
    val shadingReference: Float = 0.55f
)

/**
 * High-detail procedural mesh builder with matrix stack, smooth vertex normals,
 * glossy specular hint & procedural material texture IDs (grass, soil, wood, stone,
 * tile, roof shingles, fabric, plaster, foliage, animated water, metal, skin, hair).
 *
 * Vertex layout (13 floats):
 * [px, py, pz, nx, ny, nz, r, g, b, a, snowMask, gloss, matId]
 */
class Farm3DMeshBuilder(initialCapacityVertices: Int = 8192) {
    companion object {
        const val FLOATS_PER_VERTEX = 13
        const val BYTES_PER_VERTEX = FLOATS_PER_VERTEX * 4
    }

    private var data = FloatArray(initialCapacityVertices * FLOATS_PER_VERTEX)
    var vertexCount: Int = 0
        private set

    private var nativeBuffer: FloatBuffer = allocateBuffer(data.size)
    private var isDirty: Boolean = true
    private var vboId: Int = 0
    private var vboCapacityBytes: Int = 0

    private val matrixStack = Array(16) { FloatArray(16) }
    private var stackTop = 0

    // Optional scoped material ID for clean hierarchical coloring without noisy boilerplate
    private var currentMatId: Float = Farm3DMaterial.PLAIN
    private val matStack = FloatArray(16)
    private var matTop = 0

    // Optional scoped finish overrides keyed by source Farm3DMaterial ID
    private var activeOverrides: Map<Float, MaterialOverride> = emptyMap()
    private val overrideStack = Array<Map<Float, MaterialOverride>>(16) { emptyMap() }
    private var overrideTop = 0

    private val tmpV = FloatArray(4)
    private val tmpOut = FloatArray(4)
    private val tmpN = FloatArray(4)
    private val tmpNOut = FloatArray(4)

    init {
        Matrix.setIdentityM(matrixStack[0], 0)
    }

    /** Immutable triangle positions, independent of the GL batch and safe for UI-thread picking. */
    fun pickMesh(fromVertex: Int, toVertex: Int = vertexCount): FarmPickMesh? {
        if (toVertex - fromVertex < 3) return null
        val positions = FloatArray((toVertex - fromVertex) * 3)
        for (i in fromVertex until toVertex) {
            val src = i * FLOATS_PER_VERTEX
            val dst = (i - fromVertex) * 3
            positions[dst] = data[src]; positions[dst + 1] = data[src + 1]; positions[dst + 2] = data[src + 2]
        }
        return FarmPickMesh(positions)
    }

    internal fun copyVertexData(): FloatArray = data.copyOf(vertexCount * FLOATS_PER_VERTEX)

    fun reset() {
        vertexCount = 0
        stackTop = 0
        matTop = 0
        overrideTop = 0
        currentMatId = Farm3DMaterial.PLAIN
        activeOverrides = emptyMap()
        isDirty = true
        Matrix.setIdentityM(matrixStack[0], 0)
    }

    fun push() {
        if (stackTop + 1 >= matrixStack.size) return
        System.arraycopy(matrixStack[stackTop], 0, matrixStack[stackTop + 1], 0, 16)
        stackTop++
        matStack[matTop++] = currentMatId
        overrideStack[overrideTop++] = activeOverrides
    }

    fun pop() {
        if (stackTop > 0) stackTop--
        if (matTop > 0) currentMatId = matStack[--matTop]
        if (overrideTop > 0) activeOverrides = overrideStack[--overrideTop]
    }

    fun setMaterial(matId: Float) {
        currentMatId = matId
    }

    fun setMaterialOverrides(overrides: Map<Float, MaterialOverride>) {
        activeOverrides = overrides
    }

    fun translate(x: Float, y: Float, z: Float) {
        Matrix.translateM(matrixStack[stackTop], 0, x, y, z)
    }

    fun rotateY(deg: Float) {
        if (deg != 0f) Matrix.rotateM(matrixStack[stackTop], 0, deg, 0f, 1f, 0f)
    }

    fun rotateX(deg: Float) {
        if (deg != 0f) Matrix.rotateM(matrixStack[stackTop], 0, deg, 1f, 0f, 0f)
    }

    fun rotateZ(deg: Float) {
        if (deg != 0f) Matrix.rotateM(matrixStack[stackTop], 0, deg, 0f, 0f, 1f)
    }

    fun scale(sx: Float, sy: Float = sx, sz: Float = sx) {
        Matrix.scaleM(matrixStack[stackTop], 0, sx, sy, sz)
    }

    /** Transform a local socket into the current world-space mesh coordinates. */
    fun worldPoint(x: Float, y: Float, z: Float): Vec3 {
        val m = matrixStack[stackTop]
        return Vec3(m[0] * x + m[4] * y + m[8] * z + m[12],
            m[1] * x + m[5] * y + m[9] * z + m[13],
            m[2] * x + m[6] * y + m[10] * z + m[14])
    }

    fun multiplyMatrix(mat4: FloatArray) {
        if (mat4.size < 16) return
        val cur = matrixStack[stackTop].copyOf()
        Matrix.multiplyMM(matrixStack[stackTop], 0, cur, 0, mat4, 0)
    }

    private fun ensureCapacity(extraVertices: Int) {
        val needed = (vertexCount + extraVertices) * FLOATS_PER_VERTEX
        if (needed > data.size) {
            var newSize = data.size * 2
            while (newSize < needed) newSize *= 2
            data = data.copyOf(newSize)
            nativeBuffer = allocateBuffer(newSize)
        }
    }

    private fun emitVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        color: Rgba,
        snowMask: Float,
        gloss: Float = 0f,
        matId: Float = currentMatId
    ) {
        val m = matrixStack[stackTop]
        tmpV[0] = x; tmpV[1] = y; tmpV[2] = z; tmpV[3] = 1f
        Matrix.multiplyMV(tmpOut, 0, m, 0, tmpV, 0)

        tmpN[0] = nx; tmpN[1] = ny; tmpN[2] = nz; tmpN[3] = 0f
        Matrix.multiplyMV(tmpNOut, 0, m, 0, tmpN, 0)
        val nl = sqrt(tmpNOut[0] * tmpNOut[0] + tmpNOut[1] * tmpNOut[1] + tmpNOut[2] * tmpNOut[2])
        val onx = if (nl > 1e-5f) tmpNOut[0] / nl else 0f
        val ony = if (nl > 1e-5f) tmpNOut[1] / nl else 1f
        val onz = if (nl > 1e-5f) tmpNOut[2] / nl else 0f

        val ov = if (activeOverrides.isEmpty()) null else activeOverrides[matId]
        val outR: Float
        val outG: Float
        val outB: Float
        val outA: Float
        val outGloss: Float
        val outMatId: Float
        if (ov != null) {
            // Preserve subtle per-face and accent tonal shading from original vertex luminance
            val lum = 0.299f * color.r + 0.587f * color.g + 0.114f * color.b
            val ratio = (lum / ov.shadingReference.coerceAtLeast(0.15f)).coerceIn(0.68f, 1.24f)
            // Blend ratio gently so very light/dark finishes remain true to their swatch color
            val shadeMul = 0.72f + 0.28f * ratio
            outR = (ov.color.r * shadeMul).coerceIn(0f, 1f)
            outG = (ov.color.g * shadeMul).coerceIn(0f, 1f)
            outB = (ov.color.b * shadeMul).coerceIn(0f, 1f)
            outA = if (ov.preserveAlpha) color.a else ov.color.a
            outGloss = ov.gloss
            outMatId = ov.matId
        } else {
            outR = color.r
            outG = color.g
            outB = color.b
            outA = color.a
            outGloss = gloss
            outMatId = matId
        }

        val base = vertexCount * FLOATS_PER_VERTEX
        data[base] = tmpOut[0]
        data[base + 1] = tmpOut[1]
        data[base + 2] = tmpOut[2]
        data[base + 3] = onx
        data[base + 4] = ony
        data[base + 5] = onz
        data[base + 6] = outR
        data[base + 7] = outG
        data[base + 8] = outB
        data[base + 9] = outA
        data[base + 10] = snowMask
        data[base + 11] = outGloss
        data[base + 12] = outMatId
        vertexCount++
    }

    private fun emitSmoothTri(
        ax: Float, ay: Float, az: Float, anx: Float, any: Float, anz: Float,
        bx: Float, by: Float, bz: Float, bnx: Float, bny: Float, bnz: Float,
        cx: Float, cy: Float, cz: Float, cnx: Float, cny: Float, cnz: Float,
        color: Rgba,
        snowMask: Float = 0f,
        gloss: Float = 0f,
        matId: Float = currentMatId
    ) {
        ensureCapacity(3)
        emitVertex(ax, ay, az, anx, any, anz, color, snowMask, gloss, matId)
        emitVertex(bx, by, bz, bnx, bny, bnz, color, snowMask, gloss, matId)
        emitVertex(cx, cy, cz, cnx, cny, cnz, color, snowMask, gloss, matId)
    }

    /**
     * Emits transformed vertices from a CPU-skinned mesh directly into the mesh builder batch.
     * Rotates by yawDeg around Y, scales by scale, and translates to (worldX, worldY, worldZ).
     */
    fun addSkinnedMesh(
        positions: FloatArray,
        normals: FloatArray,
        vertexCount: Int,
        worldX: Float,
        worldY: Float,
        worldZ: Float,
        yawDeg: Float,
        scale: Float = 1.0f,
        color: Rgba,
        snowMask: Float = 0f,
        gloss: Float = 0.2f,
        matId: Float = currentMatId
    ) {
        val usable = (vertexCount / 3) * 3
        if (usable <= 0) return
        ensureCapacity(usable)
        val rad = yawDeg * (kotlin.math.PI.toFloat() / 180f)
        val cosR = kotlin.math.cos(rad)
        val sinR = kotlin.math.sin(rad)
        for (i in 0 until usable) {
            val p = i * 3
            val lx = positions[p] * scale
            val ly = positions[p + 1] * scale
            val lz = positions[p + 2] * scale
            val wx = worldX + (lx * cosR + lz * sinR)
            val wy = worldY + ly
            val wz = worldZ + (-lx * sinR + lz * cosR)

            val lnx = normals[p]
            val lny = normals[p + 1]
            val lnz = normals[p + 2]
            val wnx = lnx * cosR + lnz * sinR
            val wny = lny
            val wnz = -lnx * sinR + lnz * cosR

            emitVertex(wx, wy, wz, wnx, wny, wnz, color, snowMask, gloss, matId)
        }
    }

    fun addTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        color: Rgba,
        snowMask: Float = 0f,
        gloss: Float = 0f,
        matId: Float = currentMatId
    ) {
        ensureCapacity(3)
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len > 1e-6f) { nx /= len; ny /= len; nz /= len } else { nx = 0f; ny = 1f; nz = 0f }
        emitVertex(ax, ay, az, nx, ny, nz, color, snowMask, gloss, matId)
        emitVertex(bx, by, bz, nx, ny, nz, color, snowMask, gloss, matId)
        emitVertex(cx, cy, cz, nx, ny, nz, color, snowMask, gloss, matId)
    }

    fun addQuad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        color: Rgba,
        snowMask: Float = 0f,
        gloss: Float = 0f,
        matId: Float = currentMatId
    ) {
        addTri(ax, ay, az, bx, by, bz, cx, cy, cz, color, snowMask, gloss, matId)
        addTri(ax, ay, az, cx, cy, cz, dx, dy, dz, color, snowMask, gloss, matId)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        color: Rgba,
        snowMask: Float = 0f,
        shadeSides: Boolean = true,
        gloss: Float = 0f,
        matId: Float = currentMatId
    ) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        val topC = if (shadeSides) color.shade(1.04f) else color
        val frontC = if (shadeSides) color.shade(0.98f) else color
        val sideC = if (shadeSides) color.shade(0.91f) else color
        val backC = if (shadeSides) color.shade(0.88f) else color

        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, topC, snowMask, gloss, matId)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, sideC.shade(0.82f), 0f, gloss, matId)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, frontC, snowMask * 0.15f, gloss, matId)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, backC, snowMask * 0.15f, gloss, matId)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, sideC, snowMask * 0.15f, gloss, matId)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, sideC, snowMask * 0.15f, gloss, matId)
    }

    fun addRoundedBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        color: Rgba,
        bevel: Float = 0.06f,
        snowMask: Float = 0f,
        gloss: Float = 0.08f,
        matId: Float = currentMatId
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val r = min(bevel, min(hx, min(hy, hz)) * 0.48f)
        if (r < 0.008f) {
            addBox(cx, cy, cz, sx, sy, sz, color, snowMask, true, gloss, matId)
            return
        }
        val ix = max(0.001f, hx - r)
        val iy = max(0.001f, hy - r)
        val iz = max(0.001f, hz - r)

        val topC = color.shade(1.03f)
        val sideC = color.shade(0.95f)
        val botC = color.shade(0.84f)
        addQuad(cx - ix, cy + hy, cz + iz, cx + ix, cy + hy, cz + iz, cx + ix, cy + hy, cz - iz, cx - ix, cy + hy, cz - iz, topC, snowMask, gloss, matId)
        addQuad(cx - ix, cy - hy, cz - iz, cx + ix, cy - hy, cz - iz, cx + ix, cy - hy, cz + iz, cx - ix, cy - hy, cz + iz, botC, 0f, gloss, matId)
        addQuad(cx - ix, cy - iy, cz + hz, cx + ix, cy - iy, cz + hz, cx + ix, cy + iy, cz + hz, cx - ix, cy + iy, cz + hz, sideC, snowMask * 0.1f, gloss, matId)
        addQuad(cx + ix, cy - iy, cz - hz, cx - ix, cy - iy, cz - hz, cx - ix, cy + iy, cz - hz, cx + ix, cy + iy, cz - hz, sideC.shade(0.93f), snowMask * 0.1f, gloss, matId)
        addQuad(cx + hx, cy - iy, cz + iz, cx + hx, cy - iy, cz - iz, cx + hx, cy + iy, cz - iz, cx + hx, cy + iy, cz + iz, sideC.shade(0.96f), snowMask * 0.1f, gloss, matId)
        addQuad(cx - hx, cy - iy, cz - iz, cx - hx, cy - iy, cz + iz, cx - hx, cy + iy, cz + iz, cx - hx, cy + iy, cz - iz, sideC.shade(0.96f), snowMask * 0.1f, gloss, matId)

        fun emitBevelQuad(
            ax: Float, ay: Float, az: Float, anx: Float, any: Float, anz: Float,
            bx: Float, by: Float, bz: Float, bnx: Float, bny: Float, bnz: Float,
            cxx: Float, cyy: Float, czz: Float, cnx: Float, cny: Float, cnz: Float,
            dx: Float, dy: Float, dz: Float, dnx: Float, dny: Float, dnz: Float,
            c: Rgba, sm: Float
        ) {
            emitSmoothTri(ax, ay, az, anx, any, anz, bx, by, bz, bnx, bny, bnz, cxx, cyy, czz, cnx, cny, cnz, c, sm, gloss, matId)
            emitSmoothTri(ax, ay, az, anx, any, anz, cxx, cyy, czz, cnx, cny, cnz, dx, dy, dz, dnx, dny, dnz, c, sm, gloss, matId)
        }
        emitBevelQuad(cx - ix, cy + iy, cz + hz, 0f, 0f, 1f, cx + ix, cy + iy, cz + hz, 0f, 0f, 1f, cx + ix, cy + hy, cz + iz, 0f, 1f, 0f, cx - ix, cy + hy, cz + iz, 0f, 1f, 0f, topC, snowMask * 0.7f)
        emitBevelQuad(cx + ix, cy + iy, cz - hz, 0f, 0f, -1f, cx - ix, cy + iy, cz - hz, 0f, 0f, -1f, cx - ix, cy + hy, cz - iz, 0f, 1f, 0f, cx + ix, cy + hy, cz - iz, 0f, 1f, 0f, topC, snowMask * 0.7f)
        emitBevelQuad(cx + hx, cy + iy, cz + iz, 1f, 0f, 0f, cx + hx, cy + iy, cz - iz, 1f, 0f, 0f, cx + ix, cy + hy, cz - iz, 0f, 1f, 0f, cx + ix, cy + hy, cz + iz, 0f, 1f, 0f, topC, snowMask * 0.7f)
        emitBevelQuad(cx - hx, cy + iy, cz - iz, -1f, 0f, 0f, cx - hx, cy + iy, cz + iz, -1f, 0f, 0f, cx - ix, cy + hy, cz + iz, 0f, 1f, 0f, cx - ix, cy + hy, cz - iz, 0f, 1f, 0f, topC, snowMask * 0.7f)
        emitBevelQuad(cx - ix, cy - hy, cz + iz, 0f, -1f, 0f, cx + ix, cy - hy, cz + iz, 0f, -1f, 0f, cx + ix, cy - iy, cz + hz, 0f, 0f, 1f, cx - ix, cy - iy, cz + hz, 0f, 0f, 1f, sideC, 0f)
        emitBevelQuad(cx + ix, cy - hy, cz - iz, 0f, -1f, 0f, cx - ix, cy - hy, cz - iz, 0f, -1f, 0f, cx - ix, cy - iy, cz - hz, 0f, 0f, -1f, cx + ix, cy - iy, cz - hz, 0f, 0f, -1f, sideC, 0f)
        emitBevelQuad(cx + ix, cy - hy, cz + iz, 0f, -1f, 0f, cx + ix, cy - hy, cz - iz, 0f, -1f, 0f, cx + hx, cy - iy, cz - iz, 1f, 0f, 0f, cx + hx, cy - iy, cz + iz, 1f, 0f, 0f, sideC, 0f)
        emitBevelQuad(cx - ix, cy - hy, cz - iz, 0f, -1f, 0f, cx - ix, cy - hy, cz + iz, 0f, -1f, 0f, cx - hx, cy - iy, cz + iz, -1f, 0f, 0f, cx - hx, cy - iy, cz - iz, -1f, 0f, 0f, sideC, 0f)
        emitBevelQuad(cx + ix, cy - iy, cz + hz, 0f, 0f, 1f, cx + hx, cy - iy, cz + iz, 1f, 0f, 0f, cx + hx, cy + iy, cz + iz, 1f, 0f, 0f, cx + ix, cy + iy, cz + hz, 0f, 0f, 1f, sideC, snowMask * 0.2f)
        emitBevelQuad(cx + hx, cy - iy, cz - iz, 1f, 0f, 0f, cx + ix, cy - iy, cz - hz, 0f, 0f, -1f, cx + ix, cy + iy, cz - hz, 0f, 0f, -1f, cx + hx, cy + iy, cz - iz, 1f, 0f, 0f, sideC, snowMask * 0.2f)
        emitBevelQuad(cx - ix, cy - iy, cz - hz, 0f, 0f, -1f, cx - hx, cy - iy, cz - iz, -1f, 0f, 0f, cx - hx, cy + iy, cz - iz, -1f, 0f, 0f, cx - ix, cy + iy, cz - hz, 0f, 0f, -1f, sideC, snowMask * 0.2f)
        emitBevelQuad(cx - hx, cy - iy, cz + iz, -1f, 0f, 0f, cx - ix, cy - iy, cz + hz, 0f, 0f, 1f, cx - ix, cy + iy, cz + hz, 0f, 0f, 1f, cx - hx, cy + iy, cz + iz, -1f, 0f, 0f, sideC, snowMask * 0.2f)
        for (sxSign in listOf(-1f, 1f)) {
            for (sySign in listOf(-1f, 1f)) {
                for (szSign in listOf(-1f, 1f)) {
                    val px = cx + sxSign * hx; val py = cy + sySign * iy; val pz = cz + szSign * iz
                    val qx = cx + sxSign * ix; val qy = cy + sySign * hy; val qz = cz + szSign * iz
                    val rx = cx + sxSign * ix; val ry = cy + sySign * iy; val rz = cz + szSign * hz
                    val c = if (sySign > 0) topC else sideC
                    if (sxSign * sySign * szSign > 0) {
                        emitSmoothTri(px, py, pz, sxSign, 0f, 0f, qx, qy, qz, 0f, sySign, 0f, rx, ry, rz, 0f, 0f, szSign, c, if (sySign > 0) snowMask * 0.6f else 0f, gloss, matId)
                    } else {
                        emitSmoothTri(px, py, pz, sxSign, 0f, 0f, rx, ry, rz, 0f, 0f, szSign, qx, qy, qz, 0f, sySign, 0f, c, if (sySign > 0) snowMask * 0.6f else 0f, gloss, matId)
                    }
                }
            }
        }
    }

    fun addRoundedBoxFromBase(
        cx: Float, bottomY: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        color: Rgba,
        bevel: Float = 0.055f,
        snowMask: Float = 0f,
        gloss: Float = 0.08f,
        matId: Float = currentMatId
    ) = addRoundedBox(cx, bottomY + sy * 0.5f, cz, sx, sy, sz, color, bevel, snowMask, gloss, matId)

    fun addBoxFromBase(
        cx: Float, bottomY: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        color: Rgba,
        snowMask: Float = 0f,
        gloss: Float = 0f,
        matId: Float = currentMatId
    ) = addBox(cx, bottomY + sy * 0.5f, cz, sx, sy, sz, color, snowMask, true, gloss, matId)

    fun addCylinder(
        cx: Float, baseY: Float, cz: Float,
        bottomRadius: Float, topRadius: Float, height: Float,
        color: Rgba,
        segments: Int = 10,
        snowMask: Float = 0f,
        gloss: Float = 0.04f,
        matId: Float = currentMatId
    ) {
        val seg = segments.coerceAtLeast(6)
        val y0 = baseY
        val y1 = baseY + height
        val step = (2.0 * PI / seg).toFloat()
        val slopeY = (bottomRadius - topRadius) / max(height, 0.001f)
        val nLen = sqrt(1f + slopeY * slopeY)
        val nySide = slopeY / nLen
        val rScale = 1f / nLen

        for (i in 0 until seg) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0b = cx + c0 * bottomRadius; val z0b = cz + s0 * bottomRadius
            val x1b = cx + c1 * bottomRadius; val z1b = cz + s1 * bottomRadius
            val x0t = cx + c0 * topRadius; val z0t = cz + s0 * topRadius
            val x1t = cx + c1 * topRadius; val z1t = cz + s1 * topRadius

            val n0x = c0 * rScale; val n0z = s0 * rScale
            val n1x = c1 * rScale; val n1z = s1 * rScale

            emitSmoothTri(
                x0b, y0, z0b, n0x, nySide, n0z,
                x1b, y0, z1b, n1x, nySide, n1z,
                x1t, y1, z1t, n1x, nySide, n1z,
                color, snowMask * 0.15f, gloss, matId
            )
            emitSmoothTri(
                x0b, y0, z0b, n0x, nySide, n0z,
                x1t, y1, z1t, n1x, nySide, n1z,
                x0t, y1, z0t, n0x, nySide, n0z,
                color, snowMask * 0.15f, gloss, matId
            )
            if (topRadius > 0.005f) {
                emitSmoothTri(
                    cx, y1, cz, 0f, 1f, 0f,
                    x0t, y1, z0t, 0f, 1f, 0f,
                    x1t, y1, z1t, 0f, 1f, 0f,
                    color.shade(1.03f), snowMask, gloss, matId
                )
            }
            if (bottomRadius > 0.005f) {
                emitSmoothTri(
                    cx, y0, cz, 0f, -1f, 0f,
                    x1b, y0, z1b, 0f, -1f, 0f,
                    x0b, y0, z0b, 0f, -1f, 0f,
                    color.shade(0.84f), 0f, gloss, matId
                )
            }
        }
    }

    fun addCone(
        cx: Float, baseY: Float, cz: Float,
        radius: Float, height: Float,
        color: Rgba,
        segments: Int = 10,
        snowMask: Float = 0f,
        gloss: Float = 0.04f,
        matId: Float = currentMatId
    ) = addCylinder(cx, baseY, cz, radius, 0.001f, height, color, segments, snowMask, gloss, matId)

    /**
     * Smooth tapered capsule limb segment pointing DOWN (-Y) from shoulder/hip/elbow/knee (0,0,0) to (0,-length,0).
     */
    fun addCapsuleLimb(
        topRadius: Float,
        bottomRadius: Float,
        length: Float,
        color: Rgba,
        segments: Int = 10,
        gloss: Float = 0.06f,
        matId: Float = currentMatId
    ) {
        addEllipsoid(0f, 0f, 0f, topRadius, topRadius, topRadius, color, 4, segments, 0f, gloss, matId)
        addCylinder(0f, -length, 0f, bottomRadius, topRadius, length, color, segments, 0f, gloss, matId)
        addEllipsoid(0f, -length, 0f, bottomRadius, bottomRadius, bottomRadius, color, 4, segments, 0f, gloss, matId)
    }

    fun addEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        color: Rgba,
        stacks: Int = 7,
        slices: Int = 12,
        snowMask: Float = 0f,
        gloss: Float = 0.06f,
        matId: Float = currentMatId
    ) {
        val stCount = stacks.coerceAtLeast(5)
        val slCount = slices.coerceAtLeast(8)
        val invRx = 1f / max(rx, 1e-4f)
        val invRy = 1f / max(ry, 1e-4f)
        val invRz = 1f / max(rz, 1e-4f)

        fun calcNormal(ux: Float, uy: Float, uz: Float): Triple<Float, Float, Float> {
            val nx = ux * invRx
            val ny = uy * invRy
            val nz = uz * invRz
            val l = sqrt(nx * nx + ny * ny + nz * nz)
            return if (l > 1e-5f) Triple(nx / l, ny / l, nz / l) else Triple(0f, 1f, 0f)
        }

        for (st in 0 until stCount) {
            val phi0 = (-PI * 0.5 + PI * st / stCount).toFloat()
            val phi1 = (-PI * 0.5 + PI * (st + 1) / stCount).toFloat()
            val y0 = sin(phi0); val r0 = cos(phi0)
            val y1 = sin(phi1); val r1 = cos(phi1)
            for (sl in 0 until slCount) {
                val th0 = (2.0 * PI * sl / slCount).toFloat()
                val th1 = (2.0 * PI * (sl + 1) / slCount).toFloat()
                val uax = r0 * cos(th0); val uay = y0; val uaz = r0 * sin(th0)
                val ubx = r0 * cos(th1); val uby = y0; val ubz = r0 * sin(th1)
                val udx = r1 * cos(th0); val udy = y1; val udz = r1 * sin(th0)
                val uex = r1 * cos(th1); val uey = y1; val uez = r1 * sin(th1)

                val ax = cx + rx * uax; val ay = cy + ry * uay; val az = cz + rz * uaz
                val bx = cx + rx * ubx; val by = cy + ry * uby; val bz = cz + rz * ubz
                val dx = cx + rx * udx; val dy = cy + ry * udy; val dz = cz + rz * udz
                val ex = cx + rx * uex; val ey = cy + ry * uey; val ez = cz + rz * uez

                val (anx, any, anz) = calcNormal(uax, uay, uaz)
                val (bnx, bny, bnz) = calcNormal(ubx, uby, ubz)
                val (dnx, dny, dnz) = calcNormal(udx, udy, udz)
                val (enx, eny, enz) = calcNormal(uex, uey, uez)

                val vGrad = 0.94f + 0.08f * ((st + 1f) / stCount)
                val c = color.shade(vGrad)

                if (st > 0) {
                    emitSmoothTri(
                        ax, ay, az, anx, any, anz,
                        dx, dy, dz, dnx, dny, dnz,
                        bx, by, bz, bnx, bny, bnz,
                        c, snowMask, gloss, matId
                    )
                }
                if (st < stCount - 1) {
                    emitSmoothTri(
                        bx, by, bz, bnx, bny, bnz,
                        dx, dy, dz, dnx, dny, dnz,
                        ex, ey, ez, enx, eny, enz,
                        c, snowMask, gloss, matId
                    )
                }
            }
        }
    }

    fun addGabledRoof(
        cx: Float, baseY: Float, cz: Float,
        widthX: Float, depthZ: Float, ridgeH: Float,
        roofColor: Rgba,
        gableColor: Rgba,
        snowMask: Float = 1.0f,
        gableMinX: Float? = null,
        gableMaxX: Float? = null,
        gableMinZ: Float? = null,
        gableMaxZ: Float? = null,
        showWestGable: Boolean = true,
        showEastGable: Boolean = true
    ) {
        val hx = widthX * 0.5f
        val hz = depthZ * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val z0 = cz - hz; val z1 = cz + hz
        val yTop = baseY + ridgeH

        // Roof slopes extend to the full overhang perimeter.
        addQuad(x0, baseY, z1, x1, baseY, z1, x1, yTop, cz, x0, yTop, cz, roofColor.shade(1.04f), snowMask, 0.06f, Farm3DMaterial.ROOF)
        addQuad(x1, baseY, z0, x0, baseY, z0, x0, yTop, cz, x1, yTop, cz, roofColor.shade(0.92f), snowMask, 0.06f, Farm3DMaterial.ROOF)

        // Plaster gable walls stay strictly flush with the underlying house walls (never protruding onto eaves).
        val gx0 = (gableMinX ?: x0).coerceIn(x0, cx - 0.05f)
        val gx1 = (gableMaxX ?: x1).coerceIn(cx + 0.05f, x1)
        val gz0 = (gableMinZ ?: z0).coerceIn(z0, cz - 0.05f)
        val gz1 = (gableMaxZ ?: z1).coerceIn(cz + 0.05f, z1)
        val yG0 = if (hz > 1e-4f) baseY + ridgeH * (1f - (kotlin.math.abs(gz0 - cz) / hz)).coerceIn(0f, 1f) else baseY
        val yG1 = if (hz > 1e-4f) baseY + ridgeH * (1f - (kotlin.math.abs(gz1 - cz) / hz)).coerceIn(0f, 1f) else baseY
        val trimmedZ = gz0 > z0 + 0.01f || gz1 < z1 - 0.01f

        if (showWestGable) {
            if (!trimmedZ) {
                addTri(gx0, baseY, z0, gx0, baseY, z1, gx0, yTop, cz, gableColor, 0f, 0f, Farm3DMaterial.PLASTER)
            } else {
                addQuad(gx0, baseY, gz0, gx0, baseY, gz1, gx0, yG1, gz1, gx0, yG0, gz0, gableColor, 0f, 0f, Farm3DMaterial.PLASTER)
                addTri(gx0, yG0, gz0, gx0, yG1, gz1, gx0, yTop, cz, gableColor, 0f, 0f, Farm3DMaterial.PLASTER)
            }
        }
        if (showEastGable) {
            val eastCol = gableColor.shade(0.94f)
            if (!trimmedZ) {
                addTri(gx1, baseY, z1, gx1, baseY, z0, gx1, yTop, cz, eastCol, 0f, 0f, Farm3DMaterial.PLASTER)
            } else {
                addQuad(gx1, baseY, gz1, gx1, baseY, gz0, gx1, yG0, gz0, gx1, yG1, gz1, eastCol, 0f, 0f, Farm3DMaterial.PLASTER)
                addTri(gx1, yG1, gz1, gx1, yG0, gz0, gx1, yTop, cz, eastCol, 0f, 0f, Farm3DMaterial.PLASTER)
            }
        }
        addRoundedBoxFromBase(cx, yTop - 0.08f, cz, widthX + 0.14f, 0.18f, 0.24f, roofColor.shade(0.78f), bevel = 0.05f, snowMask = snowMask, matId = Farm3DMaterial.ROOF)
    }

    /**
     * Sloped hip/pyramid roof whose apex or ridge automatically adapts to `widthX` vs `depthZ`:
     * - Square footprint -> 4-sided centered pyramid meeting at `(cx, baseY + ridgeH, cz)`.
     * - Rectangular footprint -> ridge runs parallel to the longer axis with centered hip triangles.
     */
    fun addHipRoof(
        cx: Float, baseY: Float, cz: Float,
        widthX: Float, depthZ: Float, ridgeH: Float,
        roofColor: Rgba,
        snowMask: Float = 1.0f
    ) {
        val hx = widthX * 0.5f
        val hz = depthZ * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val z0 = cz - hz; val z1 = cz + hz
        val yTop = baseY + ridgeH
        val diff = kotlin.math.abs(widthX - depthZ)
        if (diff <= 0.18f) {
            // Centered pyramid roof
            addTri(x0, baseY, z1, x1, baseY, z1, cx, yTop, cz, roofColor.shade(1.04f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addTri(x1, baseY, z0, x0, baseY, z0, cx, yTop, cz, roofColor.shade(0.90f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addTri(x0, baseY, z0, x0, baseY, z1, cx, yTop, cz, roofColor.shade(0.97f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addTri(x1, baseY, z1, x1, baseY, z0, cx, yTop, cz, roofColor.shade(0.94f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addRoundedBoxFromBase(cx, yTop - 0.06f, cz, 0.24f, 0.16f, 0.24f, roofColor.shade(0.76f), bevel = 0.05f, snowMask = snowMask, matId = Farm3DMaterial.ROOF)
        } else if (widthX > depthZ) {
            val rHalf = (widthX - depthZ) * 0.5f
            val rx0 = cx - rHalf
            val rx1 = cx + rHalf
            addQuad(x0, baseY, z1, x1, baseY, z1, rx1, yTop, cz, rx0, yTop, cz, roofColor.shade(1.04f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addQuad(x1, baseY, z0, x0, baseY, z0, rx0, yTop, cz, rx1, yTop, cz, roofColor.shade(0.90f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addTri(x0, baseY, z0, x0, baseY, z1, rx0, yTop, cz, roofColor.shade(0.97f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addTri(x1, baseY, z1, x1, baseY, z0, rx1, yTop, cz, roofColor.shade(0.94f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addRoundedBoxFromBase(cx, yTop - 0.08f, cz, rHalf * 2f + 0.18f, 0.17f, 0.22f, roofColor.shade(0.76f), bevel = 0.05f, snowMask = snowMask, matId = Farm3DMaterial.ROOF)
        } else {
            val rHalf = (depthZ - widthX) * 0.5f
            val rz0 = cz - rHalf
            val rz1 = cz + rHalf
            addQuad(x0, baseY, z0, x0, baseY, z1, cx, yTop, rz1, cx, yTop, rz0, roofColor.shade(0.97f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addQuad(x1, baseY, z1, x1, baseY, z0, cx, yTop, rz0, cx, yTop, rz1, roofColor.shade(0.94f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addTri(x0, baseY, z1, x1, baseY, z1, cx, yTop, rz1, roofColor.shade(1.04f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addTri(x1, baseY, z0, x0, baseY, z0, cx, yTop, rz0, roofColor.shade(0.90f), snowMask, 0.06f, Farm3DMaterial.ROOF)
            addRoundedBoxFromBase(cx, yTop - 0.08f, cz, 0.22f, 0.17f, rHalf * 2f + 0.18f, roofColor.shade(0.76f), bevel = 0.05f, snowMask = snowMask, matId = Farm3DMaterial.ROOF)
        }
    }

    /**
     * Unified compound hip roof for multi-part orthogonal buildings (L, T, U, +, courtyards).
     * Evaluates an exact L-infinity straight-skeleton surface so zero low eaves remain trapped
     * between wings and ridges continuously follow the building geometry.
     */
    fun addCompoundHipRoof(
        rects: List<com.example.data.model.RoofRect>,
        baseY: Float,
        halfOverhang: Float,
        maxRidgeCap: Float,
        roofColor: Rgba,
        snowMask: Float = 1.0f
    ) {
        val surface = FarmRoofPolygon.buildCompoundHipSurface(
            rects = rects,
            halfOverhang = halfOverhang,
            maxRidgeCap = maxRidgeCap
        ) ?: return

        val rawX = ArrayList<Float>()
        val rawZ = ArrayList<Float>()
        for (seg in surface.boundarySegments) {
            if (seg.isHorizontal) {
                rawZ.add(seg.coord); rawX.add(seg.span0); rawX.add(seg.span1)
            } else {
                rawX.add(seg.coord); rawZ.add(seg.span0); rawZ.add(seg.span1)
            }
        }
        fun buildAxisCoords(base: List<Float>, maxStep: Float = 0.45f, maxCount: Int = 44): FloatArray {
            val s = base.sorted()
            val unique = ArrayList<Float>(s.size)
            for (v in s) if (unique.isEmpty() || v - unique.last() > 1e-3f) unique.add(v)
            if (unique.size < 2) return unique.toFloatArray()
            val withMids = ArrayList<Float>(unique)
            // Add exact ridge midlines between pairs of boundary coordinates (capped to avoid explosion).
            if (unique.size <= 10) {
                for (i in unique.indices) {
                    for (j in i + 1 until unique.size) {
                        withMids.add((unique[i] + unique[j]) * 0.5f)
                    }
                }
            }
            val sorted = withMids.sorted()
            val dedup = ArrayList<Float>(sorted.size)
            for (v in sorted) if (dedup.isEmpty() || v - dedup.last() > 0.02f) dedup.add(v)
            val totalSpan = (dedup.last() - dedup.first()).coerceAtLeast(1e-3f)
            val adaptiveStep = kotlin.math.max(maxStep, totalSpan / maxCount)
            val out = ArrayList<Float>(dedup.size * 2)
            out.add(dedup[0])
            for (i in 0 until dedup.size - 1) {
                val a = dedup[i]
                val b = dedup[i + 1]
                val d = b - a
                if (d > adaptiveStep * 1.15f) {
                    val segs = kotlin.math.ceil(d / adaptiveStep).toInt().coerceIn(2, 8)
                    for (k in 1 until segs) out.add(a + d * (k.toFloat() / segs))
                }
                out.add(b)
            }
            return out.toFloatArray()
        }

        val gx = buildAxisCoords(rawX)
        val gz = buildAxisCoords(rawZ)
        if (gx.size < 2 || gz.size < 2) return

        val hGrid = Array(gx.size) { ix ->
            FloatArray(gz.size) { iz -> surface.heightAt(gx[ix], gz[iz]) }
        }

        fun emitUpTri(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float
        ) {
            var p1x = bx; var p1y = by; var p1z = bz
            var p2x = cx; var p2y = cy; var p2z = cz
            val ux = p1x - ax; val uy = p1y - ay; val uz = p1z - az
            val vx = p2x - ax; val vy = p2y - ay; val vz = p2z - az
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len < 1e-6f) return
            if (ny < 0f) {
                p1x = cx; p1y = cy; p1z = cz
                p2x = bx; p2y = by; p2z = bz
                nx = -nx; ny = -ny; nz = -nz
            }
            nx /= len; ny /= len; nz /= len
            val wx = nx * nx
            val wz = nz * nz
            val ws = (wx + wz).coerceAtLeast(1e-4f)
            val sx = if (nx >= 0f) 0.94f else 0.97f
            val sz = if (nz >= 0f) 1.04f else 0.90f
            val shade = ((wx * sx + wz * sz) / ws).coerceIn(0.88f, 1.06f)
            addTri(ax, ay, az, p1x, p1y, p1z, p2x, p2y, p2z, roofColor.shade(shade), snowMask, 0.06f, Farm3DMaterial.ROOF)
        }

        for (ix in 0 until gx.size - 1) {
            val x0 = gx[ix]; val x1 = gx[ix + 1]; val xm = (x0 + x1) * 0.5f
            for (iz in 0 until gz.size - 1) {
                val z0 = gz[iz]; val z1 = gz[iz + 1]; val zm = (z0 + z1) * 0.5f
                if (!surface.isInside(xm, zm, eps = -1e-4f)) continue
                val h00 = hGrid[ix][iz]
                val h10 = hGrid[ix + 1][iz]
                val h01 = hGrid[ix][iz + 1]
                val h11 = hGrid[ix + 1][iz + 1]
                val hm = surface.heightAt(xm, zm)
                val hN = surface.heightAt(xm, z0)
                val hS = surface.heightAt(xm, z1)
                val hW = surface.heightAt(x0, zm)
                val hE = surface.heightAt(x1, zm)

                val edgeCrease = kotlin.math.abs(hN - 0.5f * (h00 + h10)) > 0.006f ||
                    kotlin.math.abs(hS - 0.5f * (h01 + h11)) > 0.006f ||
                    kotlin.math.abs(hW - 0.5f * (h00 + h01)) > 0.006f ||
                    kotlin.math.abs(hE - 0.5f * (h10 + h11)) > 0.006f
                val centerCrease = kotlin.math.abs((h00 + h11) - (h10 + h01)) > 0.01f ||
                    kotlin.math.abs(hm - 0.25f * (h00 + h10 + h01 + h11)) > 0.006f

                val y00 = baseY + h00; val y10 = baseY + h10
                val y01 = baseY + h01; val y11 = baseY + h11
                val ym = baseY + hm
                if (!edgeCrease && !centerCrease) {
                    emitUpTri(x0, y00, z0, x0, y01, z1, x1, y11, z1)
                    emitUpTri(x0, y00, z0, x1, y11, z1, x1, y10, z0)
                } else {
                    val yN = baseY + hN; val yS = baseY + hS
                    val yW = baseY + hW; val yE = baseY + hE
                    emitUpTri(xm, ym, zm, x0, y00, z0, xm, yN, z0)
                    emitUpTri(xm, ym, zm, xm, yN, z0, x1, y10, z0)
                    emitUpTri(xm, ym, zm, x1, y10, z0, x1, yE, zm)
                    emitUpTri(xm, ym, zm, x1, yE, zm, x1, y11, z1)
                    emitUpTri(xm, ym, zm, x1, y11, z1, xm, yS, z1)
                    emitUpTri(xm, ym, zm, xm, yS, z1, x0, y01, z1)
                    emitUpTri(xm, ym, zm, x0, y01, z1, x0, yW, zm)
                    emitUpTri(xm, ym, zm, x0, yW, zm, x0, y00, z0)
                }
            }
        }

        // Ridge caps along continuous local apex lines following the exact geometry.
        val ridgeCol = roofColor.shade(0.76f)
        val probeD = 0.08f
        for (iz in 1 until gz.size - 1) {
            val z = gz[iz]
            var runStart: Float? = null
            var runY = 0f
            for (ix in 0 until gx.size - 1) {
                val mx = (gx[ix] + gx[ix + 1]) * 0.5f
                val hm = surface.heightAt(mx, z)
                val isRidge = surface.isInside(mx, z, eps = -0.02f) && hm >= 0.22f &&
                    surface.heightAt(mx, z - probeD) < hm - 0.015f &&
                    surface.heightAt(mx, z + probeD) < hm - 0.015f &&
                    kotlin.math.abs(hGrid[ix][iz] - hGrid[ix + 1][iz]) < 0.02f
                if (isRidge) {
                    if (runStart == null) { runStart = gx[ix]; runY = baseY + hm }
                } else if (runStart != null) {
                    val sx = gx[ix] - runStart
                    if (sx >= 0.16f) {
                        addRoundedBoxFromBase((runStart + gx[ix]) * 0.5f, runY - 0.06f, z, sx + 0.12f, 0.14f, 0.20f, ridgeCol, bevel = 0.04f, snowMask = snowMask, matId = Farm3DMaterial.ROOF)
                    }
                    runStart = null
                }
            }
            if (runStart != null) {
                val endX = gx.last()
                val sx = endX - runStart
                if (sx >= 0.16f) {
                    addRoundedBoxFromBase((runStart + endX) * 0.5f, runY - 0.06f, z, sx + 0.12f, 0.14f, 0.20f, ridgeCol, bevel = 0.04f, snowMask = snowMask, matId = Farm3DMaterial.ROOF)
                }
            }
        }
        for (ix in 1 until gx.size - 1) {
            val x = gx[ix]
            var runStart: Float? = null
            var runY = 0f
            for (iz in 0 until gz.size - 1) {
                val mz = (gz[iz] + gz[iz + 1]) * 0.5f
                val hm = surface.heightAt(x, mz)
                val isRidge = surface.isInside(x, mz, eps = -0.02f) && hm >= 0.22f &&
                    surface.heightAt(x - probeD, mz) < hm - 0.015f &&
                    surface.heightAt(x + probeD, mz) < hm - 0.015f &&
                    kotlin.math.abs(hGrid[ix][iz] - hGrid[ix][iz + 1]) < 0.02f
                if (isRidge) {
                    if (runStart == null) { runStart = gz[iz]; runY = baseY + hm }
                } else if (runStart != null) {
                    val sz = gz[iz] - runStart
                    if (sz >= 0.16f) {
                        addRoundedBoxFromBase(x, runY - 0.06f, (runStart + gz[iz]) * 0.5f, 0.20f, 0.14f, sz + 0.12f, ridgeCol, bevel = 0.04f, snowMask = snowMask, matId = Farm3DMaterial.ROOF)
                    }
                    runStart = null
                }
            }
            if (runStart != null) {
                val endZ = gz.last()
                val sz = endZ - runStart
                if (sz >= 0.16f) {
                    addRoundedBoxFromBase(x, runY - 0.06f, (runStart + endZ) * 0.5f, 0.20f, 0.14f, sz + 0.12f, ridgeCol, bevel = 0.04f, snowMask = snowMask, matId = Farm3DMaterial.ROOF)
                }
            }
        }

        // Subtle fascia trim strictly along exposed outer eaves so edges look crisp and solid.
        val eaveCol = roofColor.shade(0.72f)
        for (seg in surface.boundarySegments) {
            val len = seg.span1 - seg.span0
            if (len < 0.1f) continue
            val mid = (seg.span0 + seg.span1) * 0.5f
            if (seg.isHorizontal) {
                addBoxFromBase(mid, baseY - 0.07f, seg.coord, len + 0.06f, 0.09f, 0.07f, eaveCol, snowMask = 0f, matId = Farm3DMaterial.ROOF)
            } else {
                addBoxFromBase(seg.coord, baseY - 0.07f, mid, 0.07f, 0.09f, len + 0.06f, eaveCol, snowMask = 0f, matId = Farm3DMaterial.ROOF)
            }
        }
    }

    /**
     * Lightweight double-sided 3D grass tuft made of 4 fanned tapered blades.
     * Uses upward-biased normals so blades catch soft meadow sunlight cleanly without harsh dark backs.
     */
    fun addGrassTuft(
        cx: Float,
        baseY: Float,
        cz: Float,
        height: Float,
        width: Float,
        baseColor: Rgba,
        tipColor: Rgba,
        yawDeg: Float = 0f,
        snowMask: Float = 0.35f,
        matId: Float = Farm3DMaterial.GRASS
    ) {
        push()
        translate(cx, baseY, cz)
        rotateY(yawDeg)
        val angles = floatArrayOf(0f, 52f, 118f, 168f)
        val leans = floatArrayOf(0.08f, 0.11f, 0.09f, 0.12f)
        val hMuls = floatArrayOf(1.0f, 0.84f, 0.92f, 0.76f)
        for (i in angles.indices) {
            val rad = (angles[i] * PI / 180.0).toFloat()
            val dx = cos(rad) * width * 0.5f
            val dz = sin(rad) * width * 0.5f
            val lx = -sin(rad) * leans[i] * height
            val lz = cos(rad) * leans[i] * height
            val h = height * hMuls[i]
            val c = Rgba.lerp(baseColor, tipColor, 0.35f + (i % 2) * 0.25f)
            // Front & back faces so blades are always visible regardless of GL_CULL_FACE
            ensureCapacity(6)
            val n1x = -sin(rad) * 0.35f; val n1y = 0.88f; val n1z = cos(rad) * 0.35f
            emitVertex(-dx, 0f, -dz, n1x, n1y, n1z, baseColor, snowMask * 0.3f, 0f, matId)
            emitVertex(dx, 0f, dz, n1x, n1y, n1z, baseColor, snowMask * 0.3f, 0f, matId)
            emitVertex(lx, h, lz, n1x, n1y, n1z, c, snowMask, 0.02f, matId)
            emitVertex(dx, 0f, dz, -n1x, n1y, -n1z, baseColor, snowMask * 0.3f, 0f, matId)
            emitVertex(-dx, 0f, -dz, -n1x, n1y, -n1z, baseColor, snowMask * 0.3f, 0f, matId)
            emitVertex(lx, h, lz, -n1x, n1y, -n1z, c, snowMask, 0.02f, matId)
        }
        pop()
    }

    /**
     * Tapered double-sided diamond leaf blade pointing along +Z with gentle arch.
     */
    fun addLeafBlade(
        length: Float,
        halfWidth: Float,
        archY: Float,
        color: Rgba,
        snowMask: Float = 0.25f,
        matId: Float = Farm3DMaterial.FOLIAGE
    ) {
        val midZ = length * 0.48f
        val midY = archY
        val tipY = archY * 0.35f
        val cTip = color.shade(1.08f)
        // Top surface (2 tris)
        addTri(0f, 0f, 0f, -halfWidth, midY, midZ, halfWidth, midY, midZ, color, snowMask, 0.05f, matId)
        addTri(-halfWidth, midY, midZ, 0f, tipY, length, halfWidth, midY, midZ, cTip, snowMask, 0.05f, matId)
        // Bottom surface (2 tris)
        addTri(0f, 0f, 0f, halfWidth, midY, midZ, -halfWidth, midY, midZ, color.shade(0.84f), 0f, 0.02f, matId)
        addTri(halfWidth, midY, midZ, 0f, tipY, length, -halfWidth, midY, midZ, cTip.shade(0.86f), 0f, 0.02f, matId)
    }

    /**
     * Crisp low-poly stylized trimmed foliage cluster (8-sided 2-ring faceted puff with
     * clear shadow-base -> mid -> sunlit-cap value separation). Uses ~65% fewer triangles
     * than high-slice ellipsoids while reading sharply at any mobile camera distance!
     */
    fun addStylizedCluster(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        baseColor: Rgba,
        segments: Int = 7,
        snowMask: Float = 0.85f,
        matId: Float = Farm3DMaterial.FOLIAGE
    ) {
        val seg = segments.coerceIn(6, 10)
        val step = (2.0 * PI / seg).toFloat()
        val yBot = cy - ry * 0.72f
        val yMid = cy + ry * 0.08f
        val yTop = cy + ry * 0.96f
        val cShadow = baseColor.shade(0.76f)
        val cMid = baseColor.shade(0.98f)
        val cSun = baseColor.shade(1.16f)

        for (i in 0 until seg) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            // Subtle crisp scalloped radius variation so trimmed tufts feel leafy, not robotic
            val rVar0 = if (i % 2 == 0) 1.04f else 0.93f
            val rVar1 = if ((i + 1) % 2 == 0) 1.04f else 0.93f
            val bx0 = cx + c0 * rx * 0.76f * rVar0; val bz0 = cz + s0 * rz * 0.76f * rVar0
            val bx1 = cx + c1 * rx * 0.76f * rVar1; val bz1 = cz + s1 * rz * 0.76f * rVar1
            val mx0 = cx + c0 * rx * rVar0; val mz0 = cz + s0 * rz * rVar0
            val mx1 = cx + c1 * rx * rVar1; val mz1 = cz + s1 * rz * rVar1
            // Underside bevel cone
            addTri(cx, yBot, cz, bx1, cy - ry * 0.34f, bz1, bx0, cy - ry * 0.34f, bz0, cShadow, 0f, 0.02f, matId)
            // Crisp faceted mid band
            addQuad(bx0, cy - ry * 0.34f, bz0, bx1, cy - ry * 0.34f, bz1, mx1, yMid, mz1, mx0, yMid, mz0, cMid, snowMask * 0.25f, 0.04f, matId)
            // Sunlit trimmed crown cap
            addTri(mx0, yMid, mz0, mx1, yMid, mz1, cx, yTop, cz, cSun, snowMask, 0.06f, matId)
        }
    }

    /**
     * True hollow open-topped cylinder (outer wall, dark recessed inner shaft wall, top annular rim & bottom ring)
     * so wells, buckets, and planters look genuinely hollow instead of solid flat cylinders!
     */
    fun addHollowCylinder(
        cx: Float,
        baseY: Float,
        cz: Float,
        outerRBot: Float,
        outerRTop: Float,
        innerR: Float,
        height: Float,
        color: Rgba,
        segments: Int = 14,
        snowMask: Float = 0f,
        gloss: Float = 0f,
        matId: Float = currentMatId,
        innerColor: Rgba = color.shade(0.42f)
    ) {
        val seg = segments.coerceIn(6, 28)
        val step = (2.0 * PI / seg).toFloat()
        val y0 = baseY
        val y1 = baseY + height
        val rimC = color.shade(1.06f)

        for (i in 0 until seg) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            // Outer wall (CCW outward normal)
            val ox0b = cx + c0 * outerRBot; val oz0b = cz + s0 * outerRBot
            val ox1b = cx + c1 * outerRBot; val oz1b = cz + s1 * outerRBot
            val ox0t = cx + c0 * outerRTop; val oz0t = cz + s0 * outerRTop
            val ox1t = cx + c1 * outerRTop; val oz1t = cz + s1 * outerRTop
            addQuad(ox1b, y0, oz1b, ox0b, y0, oz0b, ox0t, y1, oz0t, ox1t, y1, oz1t, color, snowMask * 0.25f, gloss, matId)

            // Inner shaft wall (CCW inward normal toward center)
            val ix0 = cx + c0 * innerR; val iz0 = cz + s0 * innerR
            val ix1 = cx + c1 * innerR; val iz1 = cz + s1 * innerR
            addQuad(ix0, y0, iz0, ix1, y0, iz1, ix1, y1, iz1, ix0, y1, iz0, innerColor, 0f, 0f, matId)

            // Top flat annular stone rim (CCW upward +Y normal)
            addQuad(ox1t, y1, oz1t, ox0t, y1, oz0t, ix0, y1, iz0, ix1, y1, iz1, rimC, snowMask, gloss, matId)
        }
    }

    /**
     * Recessed solid horizontal disc (e.g. inner bottom floor of a circular birdbath, barrel, or well).
     */
    fun addInnerDisk(
        cx: Float,
        y: Float,
        cz: Float,
        radius: Float,
        color: Rgba,
        segments: Int = 14,
        snowMask: Float = 0f,
        gloss: Float = 0f,
        matId: Float = currentMatId
    ) {
        val seg = segments.coerceIn(6, 28)
        val step = (2.0 * PI / seg).toFloat()
        for (i in 0 until seg) {
            val a0 = i * step
            val a1 = (i + 1) * step
            addTri(
                cx, y, cz,
                cx + cos(a1) * radius, y, cz + sin(a1) * radius,
                cx + cos(a0) * radius, y, cz + sin(a0) * radius,
                color, snowMask, gloss, matId
            )
        }
    }

    fun addDisc(
        cx: Float,
        y: Float,
        cz: Float,
        radius: Float,
        color: Rgba,
        segments: Int = 14,
        snowMask: Float = 0f,
        gloss: Float = 0f,
        matId: Float = currentMatId
    ) = addInnerDisk(cx, y, cz, radius, color, segments, snowMask, gloss, matId)

    /**
     * True hollow open-top rectangular basin (bottom floor slab, inner recessed floor, 4 side walls & top rim)
     * so water can sit deep inside below the rim instead of appearing as a flat carpet on a closed block.
     */
    fun addHollowRectBasin(
        cx: Float,
        bottomY: Float,
        cz: Float,
        outerX: Float,
        height: Float,
        outerZ: Float,
        wallThickness: Float,
        floorThickness: Float,
        outerColor: Rgba,
        rimColor: Rgba = outerColor.shade(1.04f),
        innerColor: Rgba = outerColor.shade(0.84f),
        bevel: Float = 0.03f,
        snowMask: Float = 0f,
        gloss: Float = 0.14f,
        matId: Float = currentMatId
    ) {
        val wt = min(wallThickness, min(outerX, outerZ) * 0.34f)
        val ft = min(floorThickness, height * 0.45f)
        val wallH = max(0.02f, height - ft)
        val innerFloorY = bottomY + ft
        val innerW = max(0.02f, outerX - wt * 2f)
        val innerD = max(0.02f, outerZ - wt * 2f)

        // Outer floor slab + darker interior basin bottom face
        addRoundedBoxFromBase(cx, bottomY, cz, outerX, ft, outerZ, outerColor.shade(0.92f), bevel = min(bevel, ft * 0.4f), snowMask = 0f, gloss = gloss, matId = matId)
        addQuad(
            cx - innerW * 0.5f, innerFloorY + 0.002f, cz + innerD * 0.5f,
            cx + innerW * 0.5f, innerFloorY + 0.002f, cz + innerD * 0.5f,
            cx + innerW * 0.5f, innerFloorY + 0.002f, cz - innerD * 0.5f,
            cx - innerW * 0.5f, innerFloorY + 0.002f, cz - innerD * 0.5f,
            innerColor, snowMask * 0.2f, gloss, matId
        )

        // 4 enclosing basin walls rising from innerFloorY to bottomY + height
        addRoundedBoxFromBase(cx, innerFloorY, cz + outerZ * 0.5f - wt * 0.5f, outerX, wallH, wt, rimColor, bevel = bevel, snowMask = snowMask, gloss = gloss, matId = matId)
        addRoundedBoxFromBase(cx, innerFloorY, cz - outerZ * 0.5f + wt * 0.5f, outerX, wallH, wt, rimColor, bevel = bevel, snowMask = snowMask, gloss = gloss, matId = matId)
        addRoundedBoxFromBase(cx - outerX * 0.5f + wt * 0.5f, innerFloorY, cz, wt, wallH, innerD, rimColor.shade(0.98f), bevel = bevel, snowMask = snowMask, gloss = gloss, matId = matId)
        addRoundedBoxFromBase(cx + outerX * 0.5f - wt * 0.5f, innerFloorY, cz, wt, wallH, innerD, rimColor.shade(0.98f), bevel = bevel, snowMask = snowMask, gloss = gloss, matId = matId)
    }

    /**
     * Translucent rectangular water surface with center-to-edge depth gradient (darker center, soft clear rim).
     */
    fun addWaterRect(
        cx: Float,
        y: Float,
        cz: Float,
        sx: Float,
        sz: Float,
        centerColor: Rgba,
        edgeColor: Rgba,
        gloss: Float = 0.78f
    ) {
        val hx = sx * 0.5f
        val hz = sz * 0.5f
        ensureCapacity(12)
        // 4 triangles meeting at center so depth radiates cleanly from middle to walls
        emitVertex(cx, y, cz, 0f, 1f, 0f, centerColor, 0f, gloss, Farm3DMaterial.WATER)
        emitVertex(cx - hx, y, cz + hz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)
        emitVertex(cx + hx, y, cz + hz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)

        emitVertex(cx, y, cz, 0f, 1f, 0f, centerColor, 0f, gloss, Farm3DMaterial.WATER)
        emitVertex(cx + hx, y, cz + hz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)
        emitVertex(cx + hx, y, cz - hz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)

        emitVertex(cx, y, cz, 0f, 1f, 0f, centerColor, 0f, gloss, Farm3DMaterial.WATER)
        emitVertex(cx + hx, y, cz - hz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)
        emitVertex(cx - hx, y, cz - hz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)

        emitVertex(cx, y, cz, 0f, 1f, 0f, centerColor, 0f, gloss, Farm3DMaterial.WATER)
        emitVertex(cx - hx, y, cz - hz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)
        emitVertex(cx - hx, y, cz + hz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)
    }

    /**
     * Translucent elliptical/circular water surface with center depth shadow & soft rim translucency.
     */
    fun addWaterDisc(
        cx: Float,
        y: Float,
        cz: Float,
        rx: Float,
        rz: Float = rx,
        centerColor: Rgba,
        edgeColor: Rgba,
        segments: Int = 14,
        gloss: Float = 0.78f
    ) {
        val seg = segments.coerceIn(6, 24)
        val step = (2.0 * PI / seg).toFloat()
        ensureCapacity(seg * 3)
        for (i in 0 until seg) {
            val a0 = i * step
            val a1 = (i + 1) * step
            emitVertex(cx, y, cz, 0f, 1f, 0f, centerColor, 0f, gloss, Farm3DMaterial.WATER)
            emitVertex(cx + cos(a1) * rx, y, cz + sin(a1) * rz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)
            emitVertex(cx + cos(a0) * rx, y, cz + sin(a0) * rz, 0f, 1f, 0f, edgeColor, 0f, gloss, Farm3DMaterial.WATER)
        }
    }

    /**
     * Lightweight flat soft contact shadow disc rendered directly on ground/floor height.
     */
    fun addBlobShadow(
        cx: Float,
        groundY: Float,
        cz: Float,
        rx: Float,
        rz: Float,
        alpha: Float = 0.26f,
        segments: Int = 10,
        tintR: Float = 0.08f,
        tintG: Float = 0.11f,
        tintB: Float = 0.16f
    ) {
        val seg = segments.coerceIn(6, 14)
        val step = (2.0 * PI / seg).toFloat()
        val y = groundY + 0.026f
        val cCenter = Rgba(tintR, tintG, tintB, (alpha * 1.18f).coerceIn(0f, 0.42f))
        val cRim = Rgba(tintR, tintG, tintB, 0f)
        ensureCapacity(seg * 3)
        for (i in 0 until seg) {
            val a0 = i * step
            val a1 = (i + 1) * step
            emitVertex(cx, y, cz, 0f, 1f, 0f, cCenter, 0f, 0f, Farm3DMaterial.PLAIN)
            emitVertex(cx + cos(a0) * rx, y, cz + sin(a0) * rz, 0f, 1f, 0f, cRim, 0f, 0f, Farm3DMaterial.PLAIN)
            emitVertex(cx + cos(a1) * rx, y, cz + sin(a1) * rz, 0f, 1f, 0f, cRim, 0f, 0f, Farm3DMaterial.PLAIN)
        }
    }

    /**
     * Soft radial shadow shifted and elongated opposite the sun direction.
     * Passing [heightScale] = 0 keeps indoor furniture grounded right underneath itself.
     */
    fun addProjectedShadow(
        cx: Float,
        groundY: Float,
        cz: Float,
        rx: Float,
        rz: Float,
        alpha: Float,
        proj: Farm3DEnvironment.ShadowProjection,
        heightScale: Float = 1f,
        segments: Int = 10
    ) {
        val effAlpha = (alpha * proj.alphaScale).coerceIn(0f, 0.36f)
        if (effAlpha <= 0.01f) return
        val h = heightScale.coerceIn(0f, 1.5f)
        val stretch = proj.stretch * h
        if (stretch <= 0.02f) {
            addBlobShadow(
                cx = cx,
                groundY = groundY,
                cz = cz,
                rx = rx,
                rz = rz,
                alpha = effAlpha,
                segments = segments,
                tintR = proj.tint.r,
                tintG = proj.tint.g,
                tintB = proj.tint.b
            )
            return
        }
        val baseR = ((rx + rz) * 0.5f).coerceAtLeast(0.18f)
        val shift = baseR * proj.shiftFactor * h
        val scx = cx + proj.dirX * shift
        val scz = cz + proj.dirZ * shift
        val majorR = maxOf(rx, rz) * (1f + stretch * 0.65f)
        val minorR = minOf(rx, rz) * (1f + stretch * 0.08f)
        val ux = proj.dirX
        val uz = proj.dirZ
        val vx = -uz
        val vz = ux
        val seg = segments.coerceIn(6, 14)
        val step = (2.0 * PI / seg).toFloat()
        val y = groundY + 0.026f
        val cCenter = Rgba(proj.tint.r, proj.tint.g, proj.tint.b, (effAlpha * 1.18f).coerceIn(0f, 0.42f))
        val cRim = Rgba(proj.tint.r, proj.tint.g, proj.tint.b, 0f)
        ensureCapacity(seg * 3)
        for (i in 0 until seg) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            emitVertex(scx, y, scz, 0f, 1f, 0f, cCenter, 0f, 0f, Farm3DMaterial.PLAIN)
            emitVertex(
                scx + ux * (c0 * majorR) + vx * (s0 * minorR), y,
                scz + uz * (c0 * majorR) + vz * (s0 * minorR),
                0f, 1f, 0f, cRim, 0f, 0f, Farm3DMaterial.PLAIN
            )
            emitVertex(
                scx + ux * (c1 * majorR) + vx * (s1 * minorR), y,
                scz + uz * (c1 * majorR) + vz * (s1 * minorR),
                0f, 1f, 0f, cRim, 0f, 0f, Farm3DMaterial.PLAIN
            )
        }
    }

    fun invalidateVbo() {
        vboId = 0
        vboCapacityBytes = 0
        isDirty = true
    }

    fun uploadAndDraw(
        aPos: Int,
        aNormal: Int,
        aColor: Int,
        aSnowMask: Int,
        aGloss: Int,
        aMatId: Int,
        useVbo: Boolean = true
    ) {
        if (vertexCount == 0) return
        val floatCount = vertexCount * FLOATS_PER_VERTEX
        val byteCount = floatCount * 4
        if (useVbo) {
            if (vboId == 0) {
                val ids = IntArray(1)
                GLES20.glGenBuffers(1, ids, 0)
                vboId = ids[0]
                isDirty = true
            }
            if (vboId != 0) {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
                if (isDirty) {
                    nativeBuffer.position(0)
                    nativeBuffer.put(data, 0, floatCount)
                    nativeBuffer.position(0)
                    if (byteCount > vboCapacityBytes) {
                        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, byteCount, nativeBuffer, GLES20.GL_STATIC_DRAW)
                        vboCapacityBytes = byteCount
                    } else {
                        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, byteCount, nativeBuffer)
                    }
                    isDirty = false
                }
                GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, 0)
                GLES20.glEnableVertexAttribArray(aPos)
                GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, 12)
                GLES20.glEnableVertexAttribArray(aNormal)
                GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, 24)
                GLES20.glEnableVertexAttribArray(aColor)
                GLES20.glVertexAttribPointer(aSnowMask, 1, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, 40)
                GLES20.glEnableVertexAttribArray(aSnowMask)
                if (aGloss >= 0) {
                    GLES20.glVertexAttribPointer(aGloss, 1, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, 44)
                    GLES20.glEnableVertexAttribArray(aGloss)
                }
                if (aMatId >= 0) {
                    GLES20.glVertexAttribPointer(aMatId, 1, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, 48)
                    GLES20.glEnableVertexAttribArray(aMatId)
                }
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
                return
            }
        }
        if (isDirty) {
            nativeBuffer.position(0)
            nativeBuffer.put(data, 0, floatCount)
            isDirty = false
        }
        nativeBuffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, nativeBuffer)
        GLES20.glEnableVertexAttribArray(aPos)

        nativeBuffer.position(3)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, nativeBuffer)
        GLES20.glEnableVertexAttribArray(aNormal)

        nativeBuffer.position(6)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, nativeBuffer)
        GLES20.glEnableVertexAttribArray(aColor)

        nativeBuffer.position(10)
        GLES20.glVertexAttribPointer(aSnowMask, 1, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, nativeBuffer)
        GLES20.glEnableVertexAttribArray(aSnowMask)

        if (aGloss >= 0) {
            nativeBuffer.position(11)
            GLES20.glVertexAttribPointer(aGloss, 1, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, nativeBuffer)
            GLES20.glEnableVertexAttribArray(aGloss)
        }
        if (aMatId >= 0) {
            nativeBuffer.position(12)
            GLES20.glVertexAttribPointer(aMatId, 1, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, nativeBuffer)
            GLES20.glEnableVertexAttribArray(aMatId)
        }

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    private fun allocateBuffer(floatCapacity: Int): FloatBuffer =
        ByteBuffer.allocateDirect(floatCapacity * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
}
