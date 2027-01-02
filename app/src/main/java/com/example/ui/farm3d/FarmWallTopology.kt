package com.example.ui.farm3d

import com.example.data.model.HouseWallSegment
import com.example.data.model.WallOpeningGeometry
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * M3 Core: Per-floor closed-space topology and interior/exterior wall classification.
 *
 * Uses a 0.5 m grid edge-crossing flood fill independently per floor so L/U shapes,
 * concave corners, courtyards, extra buildings, and Floor 2 boundaries differing from
 * Floor 1 are classified strictly from closed room topology instead of bounding boxes
 * or hardcoded `hw_*` wall IDs.
 */
object FarmWallTopology {

    enum class WallSideRole {
        /** Both sides are enclosed interior space (divider wall between rooms). */
        INTERIOR,
        /** Enclosed on one side, open outdoor air on the other. */
        EXTERIOR,
        /** Both sides are open air (standalone wall / unclosed preview). */
        OPEN_AIR
    }

    data class ClassifiedSpan(
        /** Normalized position along segment from (x0,z0) -> (x1,z1), in [0f, 1f]. */
        val t0: Float,
        val t1: Float,
        val role: WallSideRole,
        /** Outward unit normal pointing from interior toward open air (0,0 when not EXTERIOR). */
        val outwardX: Float,
        val outwardZ: Float
    ) {
        val isExterior: Boolean get() = role == WallSideRole.EXTERIOR
    }

    data class WallClassification(
        val wallId: String,
        val floor: Int,
        val role: WallSideRole,
        val outwardX: Float,
        val outwardZ: Float,
        val spans: List<ClassifiedSpan>
    ) {
        val isExterior: Boolean get() = role == WallSideRole.EXTERIOR
        val isInterior: Boolean get() = role == WallSideRole.INTERIOR
        val isMixed: Boolean get() = spans.map { it.role }.distinct().size > 1

        /** Returns the span covering normalized offset `t` along `(x0,z0) -> (x1,z1)`. */
        fun spanAtOffset(t: Float): ClassifiedSpan? {
            if (spans.isEmpty()) return null
            val clamped = t.coerceIn(0f, 1f)
            return spans.firstOrNull { clamped in it.t0..it.t1 }
                ?: spans.minByOrNull { min(abs(clamped - it.t0), abs(clamped - it.t1)) }
        }

        fun isExteriorAtOffset(t: Float): Boolean =
            spanAtOffset(t)?.isExterior ?: isExterior

        /**
         * Returns window `outwardSign` matching `Farm3DModularWindowRenderer` conventions:
         * - Horizontal wall (along X): `+1f` = +Z (south), `-1f` = -Z (north)
         * - Vertical wall (along Z): `+1f` = +X (east), `-1f` = -X (west)
         */
        fun outwardSignAtOffset(t: Float, isHorizontal: Boolean, fallbackSign: Float): Float {
            val sp = spanAtOffset(t)
            val nx = if (sp != null && sp.isExterior) sp.outwardX else outwardX
            val nz = if (sp != null && sp.isExterior) sp.outwardZ else outwardZ
            if (abs(nx) < 0.1f && abs(nz) < 0.1f) return fallbackSign
            return if (isHorizontal) {
                if (nz >= 0f) 1f else -1f
            } else {
                if (nx >= 0f) 1f else -1f
            }
        }

        /** True if any exterior span on this wall has its outward normal facing `cameraYaw`. */
        fun facesCameraCutaway(yaw: Float): Boolean {
            if (!isExterior) return false
            return spans.any { sp ->
                sp.isExterior && sectionFacing(sp.outwardX, sp.outwardZ, yaw)
            }
        }
    }

    data class FloorTopologyResult(
        val floor: Int,
        val cellSize: Float,
        val minX: Float,
        val minZ: Float,
        val cols: Int,
        val rows: Int,
        /** True for every sub-cell enclosed by walls on this floor. */
        val enclosedMask: BooleanArray,
        val classifications: Map<String, WallClassification>,
        /** True for sub-cells reachable from outside air via flood-fill. */
        val exteriorMask: BooleanArray = BooleanArray(0)
    ) {
        fun isPointEnclosed(wx: Float, wz: Float): Boolean {
            val c = floor((wx - minX) / cellSize).toInt()
            val r = floor((wz - minZ) / cellSize).toInt()
            if (c !in 0 until cols || r !in 0 until rows) return false
            return enclosedMask[r * cols + c]
        }

        private fun isPointNonExterior(wx: Float, wz: Float): Boolean {
            val c = floor((wx - minX) / cellSize).toInt()
            val r = floor((wz - minZ) / cellSize).toInt()
            if (c !in 0 until cols || r !in 0 until rows) return false
            val idx = r * cols + c
            return if (exteriorMask.size == enclosedMask.size) !exteriorMask[idx] else enclosedMask[idx]
        }

        /** Returns integer 1m x 1m world grid cells that are enclosed, recovering offset wall corners. */
        fun enclosedUnitCells(): Set<Pair<Int, Int>> {
            val out = LinkedHashSet<Pair<Int, Int>>()
            val xStart = floor(minX).toInt()
            val xEnd = floor(minX + cols * cellSize - 0.01f).toInt()
            val zStart = floor(minZ).toInt()
            val zEnd = floor(minZ + rows * cellSize - 0.01f).toInt()
            for (gz in zStart..zEnd) {
                for (gx in xStart..xEnd) {
                    var insideCount = 0
                    var nonExteriorCount = 0
                    for (sz in 0..1) {
                        for (sx in 0..1) {
                            val px = gx + 0.25f + sx * 0.5f
                            val pz = gz + 0.25f + sz * 0.5f
                            if (isPointEnclosed(px, pz)) insideCount++
                            if (isPointNonExterior(px, pz)) nonExteriorCount++
                        }
                    }
                    // Recover real corners where slightly offset walls swallow 2-3 of the 4 sub-cells.
                    if (insideCount >= 2 || (insideCount >= 1 && nonExteriorCount >= 3)) {
                        out.add(gx to gz)
                    }
                }
            }
            return out
        }

        fun classificationFor(wallId: String): WallClassification? = classifications[wallId]
    }

    private const val CELL_SIZE = 0.5f
    private const val HALF_WALL_PAD = 0.14f

    /**
     * Computes exact closed-room topology and interior/exterior wall spans for a single floor.
     */
    fun classifyFloor(
        walls: List<HouseWallSegment>,
        floor: Int,
        includeBaseHouseSeed: Boolean = false,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ
    ): FloorTopologyResult {
        val safeFloor = floor.coerceIn(1, 2)
        val floorWalls = walls.filter { !it.isOutdoorBarrier && it.floor.coerceIn(1, 2) == safeFloor }
        val barriers = ArrayList<Farm3DWorld.WallBox>(floorWalls.size + 12)
        if (safeFloor == 1 && includeBaseHouseSeed && floorWalls.none { it.id.startsWith("hw_") }) {
            barriers.addAll(Farm3DWorld.houseWallsWithOffset(hox, hoz))
        }
        for (w in floorWalls) {
            val minX = min(w.x0, w.x1) - HALF_WALL_PAD
            val maxX = max(w.x0, w.x1) + HALF_WALL_PAD
            val minZ = min(w.z0, w.z1) - HALF_WALL_PAD
            val maxZ = max(w.z0, w.z1) + HALF_WALL_PAD
            barriers.add(Farm3DWorld.WallBox(minX, maxX, minZ, maxZ))
        }

        // Dynamic world bounds tightly wrapping the floor's walls + 2m exterior air margin.
        val seedMinX = if (barriers.isEmpty()) -4f else barriers.minOf { it.minX }
        val seedMaxX = if (barriers.isEmpty()) 4f else barriers.maxOf { it.maxX }
        val seedMinZ = if (barriers.isEmpty()) -4f else barriers.minOf { it.minZ }
        val seedMaxZ = if (barriers.isEmpty()) 4f else barriers.maxOf { it.maxZ }
        val minX = (floor(seedMinX) - 2f).coerceAtLeast(-20f)
        val maxX = (floor(seedMaxX) + 3f).coerceAtMost(20f)
        val minZ = (floor(seedMinZ) - 2f).coerceAtLeast(-20f)
        val maxZ = (floor(seedMaxZ) + 3f).coerceAtMost(20f)
        val cols = max(4, ((maxX - minX) / CELL_SIZE).toInt())
        val rows = max(4, ((maxZ - minZ) / CELL_SIZE).toInt())
        val total = cols * rows

        // Precompute exact cell-to-cell blocked edges against thin barriers.
        fun isEdgeBlocked(x0: Float, z0: Float, x1: Float, z1: Float): Boolean {
            val loX = min(x0, x1)
            val hiX = max(x0, x1)
            val loZ = min(z0, z1)
            val hiZ = max(z0, z1)
            for (b in barriers) {
                if (hiX >= b.minX && loX <= b.maxX && hiZ >= b.minZ && loZ <= b.maxZ) {
                    return true
                }
            }
            return false
        }

        fun cellCenterX(c: Int): Float = minX + (c + 0.5f) * CELL_SIZE
        fun cellCenterZ(r: Int): Float = minZ + (r + 0.5f) * CELL_SIZE

        val exterior = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0
        fun enqueue(c: Int, r: Int) {
            if (c !in 0 until cols || r !in 0 until rows) return
            val idx = r * cols + c
            if (exterior[idx]) return
            exterior[idx] = true
            queue[tail++] = idx
        }
        for (c in 0 until cols) { enqueue(c, 0); enqueue(c, rows - 1) }
        for (r in 0 until rows) { enqueue(0, r); enqueue(cols - 1, r) }

        val dxs = intArrayOf(1, -1, 0, 0)
        val dzs = intArrayOf(0, 0, 1, -1)
        while (head < tail) {
            val cur = queue[head++]
            val cc = cur % cols
            val cr = cur / cols
            val cx = cellCenterX(cc)
            val cz = cellCenterZ(cr)
            for (i in 0 until 4) {
                val nc = cc + dxs[i]
                val nr = cr + dzs[i]
                if (nc !in 0 until cols || nr !in 0 until rows) continue
                val nIdx = nr * cols + nc
                if (exterior[nIdx]) continue
                val nx = cellCenterX(nc)
                val nz = cellCenterZ(nr)
                if (isEdgeBlocked(cx, cz, nx, nz)) continue
                exterior[nIdx] = true
                queue[tail++] = nIdx
            }
        }

        val enclosed = BooleanArray(total) { idx ->
            if (exterior[idx]) return@BooleanArray false
            val c = idx % cols
            val r = idx / cols
            val wx = cellCenterX(c)
            val wz = cellCenterZ(r)
            // Ignore cells buried inside the wall segment itself.
            barriers.none { wx in it.minX..it.maxX && wz in it.minZ..it.maxZ }
        }

        fun sampleEnclosed(wx: Float, wz: Float): Boolean {
            val c = floor((wx - minX) / CELL_SIZE).toInt()
            val r = floor((wz - minZ) / CELL_SIZE).toInt()
            if (c !in 0 until cols || r !in 0 until rows) return false
            if (enclosed[r * cols + c]) return true
            // Fall back to exterior test so wall-overlap centers never flicker to false exterior.
            return !exterior[r * cols + c]
        }

        val sampleDist = 0.55f
        val classifications = LinkedHashMap<String, WallClassification>(floorWalls.size)
        for (w in floorWalls) {
            val dx = w.x1 - w.x0
            val dz = w.z1 - w.z0
            val len = hypot(dx, dz)
            if (len < 0.25f) {
                classifications[w.id] = WallClassification(
                    w.id, safeFloor, WallSideRole.OPEN_AIR, 0f, 0f,
                    listOf(ClassifiedSpan(0f, 1f, WallSideRole.OPEN_AIR, 0f, 0f))
                )
                continue
            }
            val tx = dx / len
            val tz = dz / len
            // Orthogonal left/right normals (axis-aligned for standard walls)
            val nxPos = -tz
            val nzPos = tx
            val sampleCount = max(2, (len / 0.50f).toInt())
            val rawSpans = ArrayList<ClassifiedSpan>(sampleCount)
            for (i in 0 until sampleCount) {
                val t0 = i.toFloat() / sampleCount
                val t1 = (i + 1).toFloat() / sampleCount
                val tm = (t0 + t1) * 0.5f
                val px = w.x0 + dx * tm
                val pz = w.z0 + dz * tm
                val encPos = sampleEnclosed(px + nxPos * sampleDist, pz + nzPos * sampleDist)
                val encNeg = sampleEnclosed(px - nxPos * sampleDist, pz - nzPos * sampleDist)
                val sp = when {
                    encPos && encNeg -> ClassifiedSpan(t0, t1, WallSideRole.INTERIOR, 0f, 0f)
                    encNeg && !encPos -> ClassifiedSpan(t0, t1, WallSideRole.EXTERIOR, nxPos, nzPos)
                    encPos && !encNeg -> ClassifiedSpan(t0, t1, WallSideRole.EXTERIOR, -nxPos, -nzPos)
                    else -> ClassifiedSpan(t0, t1, WallSideRole.OPEN_AIR, 0f, 0f)
                }
                rawSpans.add(sp)
            }
            // Merge adjacent spans with identical role and outward normal.
            val merged = ArrayList<ClassifiedSpan>()
            for (sp in rawSpans) {
                val prev = merged.lastOrNull()
                if (prev != null && prev.role == sp.role &&
                    abs(prev.outwardX - sp.outwardX) < 0.05f &&
                    abs(prev.outwardZ - sp.outwardZ) < 0.05f
                ) {
                    merged[merged.lastIndex] = prev.copy(t1 = sp.t1)
                } else {
                    merged.add(sp)
                }
            }
            val exteriorSpans = merged.filter { it.isExterior }
            val hasInterior = merged.any { it.role == WallSideRole.INTERIOR }
            val role = when {
                exteriorSpans.isNotEmpty() -> WallSideRole.EXTERIOR
                hasInterior -> WallSideRole.INTERIOR
                else -> WallSideRole.OPEN_AIR
            }
            val dominantExt = exteriorSpans.maxByOrNull { it.t1 - it.t0 }
            classifications[w.id] = WallClassification(
                wallId = w.id,
                floor = safeFloor,
                role = role,
                outwardX = dominantExt?.outwardX ?: 0f,
                outwardZ = dominantExt?.outwardZ ?: 0f,
                spans = merged
            )
        }

        return FloorTopologyResult(
            floor = safeFloor,
            cellSize = CELL_SIZE,
            minX = minX,
            minZ = minZ,
            cols = cols,
            rows = rows,
            enclosedMask = enclosed,
            classifications = classifications,
            exteriorMask = exterior
        )
    }

    /** Convenience helper classifying both floors independently at once. */
    fun classifyAllFloors(
        walls: List<HouseWallSegment>,
        includeBaseHouseSeed: Boolean = false,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ
    ): Map<String, WallClassification> {
        val out = LinkedHashMap<String, WallClassification>(walls.size)
        if (walls.any { it.floor <= 1 }) {
            out.putAll(classifyFloor(walls, 1, includeBaseHouseSeed, hox, hoz).classifications)
        }
        if (walls.any { it.floor >= 2 }) {
            out.putAll(classifyFloor(walls, 2, false, hox, hoz).classifications)
        }
        return out
    }

    /**
     * Computes cutaway wall heights from real per-floor closed topology.
     * - Exterior walls whose outward normal faces the camera drop to 0.18 m (hiding attached windows too).
     * - Interior divider walls keep low divider height on Floor 1 (0.65 m) or half height on Floor 2 (<= 1.85 m),
     *   preserving interior doors/windows cleanly in closed mode and never vanishing from both sides.
     * - Open-air standalone walls stay visible from both sides so previews/dividers never vanish when orbiting.
     */
    fun cutawayHeightsForFloor(
        walls: List<HouseWallSegment>,
        floor: Int,
        yaw: Float,
        includeBaseHouseSeed: Boolean = false,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ
    ): Map<String, Float> {
        val topo = classifyFloor(walls, floor, includeBaseHouseSeed, hox, hoz)
        val out = LinkedHashMap<String, Float>()
        for (w in walls) {
            if (w.floor.coerceIn(1, 2) != floor.coerceIn(1, 2)) continue
            val fullH = w.height.coerceIn(FarmWallGeometry.MIN_WALL_HEIGHT, FarmWallGeometry.MAX_WALL_HEIGHT)
            val cls = topo.classificationFor(w.id)
            if (cls == null) {
                out[w.id] = fullH
                continue
            }
            out[w.id] = when (cls.role) {
                WallSideRole.EXTERIOR -> {
                    val front = cls.facesCameraCutaway(yaw)
                    // Mixed wall (part interior + part exterior): keep visible if majority is interior and exterior doesn't dominate
                    val extLen = cls.spans.filter { it.isExterior }.sumOf { (it.t1 - it.t0).toDouble() }.toFloat()
                    if (front && extLen >= 0.35f) 0.18f else fullH
                }
                WallSideRole.INTERIOR -> {
                    if (floor >= 2) fullH.coerceAtMost(1.85f) else 0.65f
                }
                WallSideRole.OPEN_AIR -> {
                    // Check if a Floor 2 single-line wall sits right along the main house perimeter
                    val horiz = abs(w.x1 - w.x0) >= abs(w.z1 - w.z0)
                    val midCoord = if (horiz) (w.z0 + w.z1) * 0.5f else (w.x0 + w.x1) * 0.5f
                    val hMinX = Farm3DWorld.HOUSE_MIN_X + hox
                    val hMaxX = Farm3DWorld.HOUSE_MAX_X + hox
                    val hMinZ = Farm3DWorld.HOUSE_MIN_Z + hoz
                    val hMaxZ = Farm3DWorld.HOUSE_MAX_Z + hoz
                    val onHouseOuter = floor >= 2 && (
                        (horiz && (abs(midCoord - hMaxZ) <= 0.45f || abs(midCoord - hMinZ) <= 0.45f)) ||
                            (!horiz && (abs(midCoord - hMaxX) <= 0.45f || abs(midCoord - hMinX) <= 0.45f))
                        )
                    if (onHouseOuter) {
                        val outwardSign = if (horiz) {
                            if (abs(midCoord - hMaxZ) <= 0.45f) 1f else -1f
                        } else {
                            if (abs(midCoord - hMaxX) <= 0.45f) 1f else -1f
                        }
                        val front = sectionFacing(
                            if (horiz) 0f else outwardSign,
                            if (horiz) outwardSign else 0f,
                            yaw
                        )
                        if (front) 0.18f else fullH
                    } else {
                        fullH
                    }
                }
            }
        }
        return out
    }

    /**
     * Resolves whether an opening on `wall` at normalized `offset` belongs to an exterior wall
     * using topology first, falling back to `wall.isExterior` only for unclosed standalone walls.
     */
    fun isOpeningExterior(
        wall: HouseWallSegment,
        openingOffset: Float,
        classification: WallClassification?
    ): Boolean {
        if (classification == null || classification.role == WallSideRole.OPEN_AIR) {
            return wall.isExterior
        }
        return classification.isExteriorAtOffset(WallOpeningGeometry.clampRawOffset(openingOffset))
    }
}
