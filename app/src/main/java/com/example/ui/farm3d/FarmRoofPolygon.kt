package com.example.ui.farm3d

import com.example.data.model.CustomRoofSpec
import com.example.data.model.HouseWallSegment
import com.example.data.model.RoofRect
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * M4 Core: Smart polygon roof contour generation, orthogonal L/U decomposition,
 * concave/veranda edge detection, and manual extension preservation when walls change.
 */
object FarmRoofPolygon {

    enum class EdgeSide { NORTH, SOUTH, WEST, EAST }

    data class RoofContourEdge(
        val side: EdgeSide,
        /** Fixed coordinate perpendicular to the edge (Z for NORTH/SOUTH, X for WEST/EAST). */
        val coord: Float,
        /** Start and end along the edge tangent (X for NORTH/SOUTH, Z for WEST/EAST). */
        val span0: Float,
        val span1: Float,
        /** True when this edge borders a concave recess/courtyard inside the roof's outer bounding box. */
        val isConcave: Boolean,
        val isManualExtension: Boolean
    ) {
        val midX: Float get() = if (side == EdgeSide.NORTH || side == EdgeSide.SOUTH) (span0 + span1) * 0.5f else coord
        val midZ: Float get() = if (side == EdgeSide.WEST || side == EdgeSide.EAST) (span0 + span1) * 0.5f else coord
        val length: Float get() = (span1 - span0).coerceAtLeast(0f)
    }

    /**
     * Deterministically merges contiguous 1m x 1m grid cells into clean, non-overlapping
     * orthogonal `RoofRect` blocks so L, U, T, and courtyard plans never cover open recesses.
     */
    fun decomposeCellsToRects(cells: Set<Pair<Int, Int>>): List<RoofRect> {
        if (cells.isEmpty()) return emptyList()
        val remaining = HashSet(cells)
        val sorted = cells.sortedWith(compareBy({ it.second }, { it.first }))
        val out = ArrayList<RoofRect>()
        for (start in sorted) {
            if (start !in remaining) continue
            val x0 = start.first
            val z0 = start.second
            var maxX = x0
            while (((maxX + 1) to z0) in remaining) maxX++
            var maxZ = z0
            expandZ@ while (true) {
                val nextZ = maxZ + 1
                for (x in x0..maxX) {
                    if ((x to nextZ) !in remaining) break@expandZ
                }
                maxZ = nextZ
            }
            for (z in z0..maxZ) {
                for (x in x0..maxX) {
                    remaining.remove(x to z)
                }
            }
            out.add(RoofRect(x0.toFloat(), (maxX + 1).toFloat(), z0.toFloat(), (maxZ + 1).toFloat()))
        }
        return out
    }

    /**
     * Computes contiguous enclosed unit cells around `(seedX, seedZ)` on the given floor,
     * keeping separate buildings strictly isolated from one another.
     */
    fun enclosedComponentCellsAt(
        walls: List<HouseWallSegment>,
        floor: Int,
        seedX: Float,
        seedZ: Float,
        includeBaseHouseSeed: Boolean = false,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ,
        maxSeedDistM: Float = 3.5f
    ): Set<Pair<Int, Int>> {
        val topo = FarmWallTopology.classifyFloor(
            walls = walls,
            floor = floor,
            includeBaseHouseSeed = includeBaseHouseSeed,
            hox = hox,
            hoz = hoz
        )
        val allCells = topo.enclosedUnitCells()
        if (allCells.isEmpty()) return emptySet()
        val startGx = floor(seedX).toInt()
        val startGz = floor(seedZ).toInt()
        val seed = if ((startGx to startGz) in allCells) {
            startGx to startGz
        } else {
            allCells.minByOrNull { (gx, gz) ->
                val dx = gx + 0.5f - seedX
                val dz = gz + 0.5f - seedZ
                dx * dx + dz * dz
            } ?: return emptySet()
        }
        val dx = seed.first + 0.5f - seedX
        val dz = seed.second + 0.5f - seedZ
        if (dx * dx + dz * dz > maxSeedDistM * maxSeedDistM) return emptySet()

        val component = LinkedHashSet<Pair<Int, Int>>()
        val q = ArrayDeque<Pair<Int, Int>>()
        component.add(seed)
        q.add(seed)
        val dirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            for ((ox, oz) in dirs) {
                val nxt = (cur.first + ox) to (cur.second + oz)
                if (nxt in allCells && nxt !in component) {
                    component.add(nxt)
                    q.add(nxt)
                }
            }
        }
        return component
    }

    /**
     * Computes exact non-overlapping orthogonal `RoofRect` blocks matching the closed building
     * contour at `(seedX, seedZ)` on `floor` without filling concave L/U courtyards.
     */
    fun computeAutoRoofRectsAt(
        walls: List<HouseWallSegment>,
        floor: Int,
        seedX: Float,
        seedZ: Float,
        includeBaseHouseSeed: Boolean = false,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ
    ): List<RoofRect> {
        val cells = enclosedComponentCellsAt(walls, floor, seedX, seedZ, includeBaseHouseSeed, hox, hoz)
        return decomposeCellsToRects(cells)
    }

    /** Computes the tight outer bounding box across a non-empty list of rectangles. */
    fun boundingRectOf(rects: List<RoofRect>): RoofRect? {
        if (rects.isEmpty()) return null
        return RoofRect(
            minX = rects.minOf { it.minX },
            maxX = rects.maxOf { it.maxX },
            minZ = rects.minOf { it.minZ },
            maxZ = rects.maxOf { it.maxZ }
        )
    }

    /** Builds a `CustomRoofSpec` whose `minX..maxZ` syncs to `footprintRects + manualExtensionRects`. */
    fun withSyncedBounds(roof: CustomRoofSpec): CustomRoofSpec {
        val b = boundingRectOf(roof.effectiveRects) ?: return roof
        return roof.copy(minX = b.minX, maxX = b.maxX, minZ = b.minZ, maxZ = b.maxZ)
    }

    /**
     * Updates an auto-contour roof when walls on its floor change:
     * - Recomputes `footprintRects` from the current closed topology (so L/U changes stay exact).
     * - **Preserves** all user-created `manualExtensionRects` (veranda/terrace covers).
     * - If walls are temporarily open/invalid, keeps previous `footprintRects` safely (never deletes silently).
     */
    fun reconcileRoofWithWalls(
        roof: CustomRoofSpec,
        walls: List<HouseWallSegment>,
        includeBaseHouseSeed: Boolean = false,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ
    ): CustomRoofSpec {
        if (!roof.isAutoContour) return roof
        val seedRect = roof.footprintRects.firstOrNull() ?: RoofRect(roof.minX, roof.maxX, roof.minZ, roof.maxZ)
        val newFootprint = computeAutoRoofRectsAt(
            walls = walls,
            floor = roof.floor,
            seedX = seedRect.centerX,
            seedZ = seedRect.centerZ,
            includeBaseHouseSeed = includeBaseHouseSeed,
            hox = hox,
            hoz = hoz
        )
        if (newFootprint.isEmpty()) return roof
        return withSyncedBounds(roof.copy(footprintRects = newFootprint))
    }

    /** True if `(x, z)` lies inside any rectangle in `rects` (with optional edge inset). */
    fun isPointCovered(x: Float, z: Float, rects: List<RoofRect>, eps: Float = 0.01f): Boolean =
        rects.any { it.containsPoint(x, z, eps) }

    /**
     * Detects exposed boundary edges of a roof's active rectangles and marks which edges border
     * concave recesses (veranda/courtyard candidates) vs outer perimeter edges.
     */
    fun computeContourEdges(roof: CustomRoofSpec): List<RoofContourEdge> {
        val rects = roof.effectiveRects
        if (rects.isEmpty()) return emptyList()
        val outer = boundingRectOf(rects) ?: return emptyList()
        val extRects = roof.manualExtensionRects
        val edges = ArrayList<RoofContourEdge>()
        val probe = 0.25f

        fun addSplitEdge(side: EdgeSide, coord: Float, span0: Float, span1: Float, isManual: Boolean) {
            if (span1 - span0 < 0.35f) return
            val step = 0.5f
            val samples = max(1, ((span1 - span0) / step).toInt())
            var curStart = span0
            var curExposed = false
            var curConcave = false
            var hasCur = false

            fun flush(endCoord: Float) {
                if (hasCur && curExposed && endCoord - curStart >= 0.35f) {
                    edges.add(RoofContourEdge(side, coord, curStart, endCoord, curConcave, isManual))
                }
            }

            for (i in 0 until samples) {
                val a = span0 + (span1 - span0) * (i.toFloat() / samples)
                val b = span0 + (span1 - span0) * ((i + 1).toFloat() / samples)
                val m = (a + b) * 0.5f
                val px = when (side) {
                    EdgeSide.WEST -> coord - probe
                    EdgeSide.EAST -> coord + probe
                    else -> m
                }
                val pz = when (side) {
                    EdgeSide.NORTH -> coord - probe
                    EdgeSide.SOUTH -> coord + probe
                    else -> m
                }
                val exposed = !isPointCovered(px, pz, rects, eps = 0.01f)
                val concave = exposed && px in (outer.minX + 0.05f)..(outer.maxX - 0.05f) &&
                    pz in (outer.minZ + 0.05f)..(outer.maxZ - 0.05f)
                if (!hasCur) {
                    curStart = a; curExposed = exposed; curConcave = concave; hasCur = true
                } else if (exposed != curExposed || concave != curConcave) {
                    flush(a)
                    curStart = a; curExposed = exposed; curConcave = concave
                }
            }
            flush(span1)
        }

        for (r in rects) {
            val isManual = extRects.any { it.overlaps(r) }
            addSplitEdge(EdgeSide.NORTH, r.minZ, r.minX, r.maxX, isManual)
            addSplitEdge(EdgeSide.SOUTH, r.maxZ, r.minX, r.maxX, isManual)
            addSplitEdge(EdgeSide.WEST, r.minX, r.minZ, r.maxZ, isManual)
            addSplitEdge(EdgeSide.EAST, r.maxX, r.minZ, r.maxZ, isManual)
        }
        return edges
    }

    /**
     * Extends a single roof edge outward (positive `deltaM`) into open veranda/terrace space
     * without disturbing the opposite edge. Newly created open coverage is recorded explicitly
     * in `manualExtensionRects` so subsequent wall changes preserve the veranda cover!
     */
    fun extendRoofEdge(roof: CustomRoofSpec, edge: RoofContourEdge, deltaM: Float): CustomRoofSpec {
        if (deltaM <= 0.05f) return roof
        val ext = when (edge.side) {
            EdgeSide.NORTH -> RoofRect(edge.span0, edge.span1, edge.coord - deltaM, edge.coord)
            EdgeSide.SOUTH -> RoofRect(edge.span0, edge.span1, edge.coord, edge.coord + deltaM)
            EdgeSide.WEST -> RoofRect(edge.coord - deltaM, edge.coord, edge.span0, edge.span1)
            EdgeSide.EAST -> RoofRect(edge.coord, edge.coord + deltaM, edge.span0, edge.span1)
        }.normalized()
        // Clamp to safe world yard bounds
        val clamped = RoofRect(
            minX = ext.minX.coerceAtLeast(-14.2f),
            maxX = ext.maxX.coerceAtMost(14.2f),
            minZ = ext.minZ.coerceAtLeast(-13.2f),
            maxZ = ext.maxZ.coerceAtMost(13.2f)
        )
        if (clamped.width < 0.25f || clamped.depth < 0.25f) return roof

        val baseFootprint = if (roof.footprintRects.isNotEmpty()) roof.footprintRects
        else listOf(RoofRect(roof.minX, roof.maxX, roof.minZ, roof.maxZ))
        val updatedExtensions = (roof.manualExtensionRects + clamped).take(16)
        return withSyncedBounds(
            roof.copy(
                footprintRects = baseFootprint,
                manualExtensionRects = updatedExtensions
            )
        )
    }

    /**
     * Returns whether an edge segment of rectangle `rect` sits on the roof's outer contour
     * (so interior seams between L/U wings do not sprout awkward overhanging eaves).
     */
    fun edgeIsExposed(rect: RoofRect, side: EdgeSide, allRects: List<RoofRect>): Boolean {
        val sampleCount = 3
        for (i in 0 until sampleCount) {
            val t = (i + 0.5f) / sampleCount
            val px = when (side) {
                EdgeSide.WEST -> rect.minX - 0.15f
                EdgeSide.EAST -> rect.maxX + 0.15f
                else -> rect.minX + rect.width * t
            }
            val pz = when (side) {
                EdgeSide.NORTH -> rect.minZ - 0.15f
                EdgeSide.SOUTH -> rect.maxZ + 0.15f
                else -> rect.minZ + rect.depth * t
            }
            if (allRects.none { it !== rect && it.containsPoint(px, pz, eps = 0.02f) }) {
                return true
            }
        }
        return false
    }

    /** Adaptive ridge height proportional to the narrower span of a roof rectangle. */
    fun adaptiveRidgeHeight(rect: RoofRect, isBaseHouse: Boolean): Float {
        val minSpan = min(rect.width, rect.depth).coerceAtLeast(1.2f)
        val computed = (minSpan * 0.28f).coerceIn(1.05f, if (isBaseHouse) 2.85f else 2.25f)
        return if (isBaseHouse) max(computed, 2.15f) else computed
    }
}
