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
     * Merges touching/overlapping collinear rectangles and removes completely subsumed rectangles
     * until a fixed point is reached, preventing fragmented multi-piece roofs.
     */
    fun mergeAdjacentRects(rects: List<RoofRect>, eps: Float = 0.03f): List<RoofRect> {
        if (rects.size <= 1) return rects.map { it.normalized() }.filter { it.width >= eps && it.depth >= eps }
        val list = rects.map { it.normalized() }.filter { it.width >= eps && it.depth >= eps }.toMutableList()
        var changed = true
        while (changed && list.size > 1) {
            changed = false
            // Pass 1: drop rectangles completely subsumed by another rectangle.
            var i = 0
            while (i < list.size) {
                val a = list[i]
                var subsumed = false
                for (j in list.indices) {
                    if (i == j) continue
                    val b = list[j]
                    if (b.minX <= a.minX + eps && b.maxX >= a.maxX - eps &&
                        b.minZ <= a.minZ + eps && b.maxZ >= a.maxZ - eps
                    ) {
                        subsumed = true
                        break
                    }
                }
                if (subsumed) {
                    list.removeAt(i)
                    changed = true
                } else {
                    i++
                }
            }
            if (changed) continue
            // Pass 2: merge collinear rectangles sharing an exact opposing span and touching/overlapping.
            outer@ for (p in 0 until list.size) {
                val a = list[p]
                for (q in p + 1 until list.size) {
                    val b = list[q]
                    val sameX = abs(a.minX - b.minX) <= eps && abs(a.maxX - b.maxX) <= eps
                    val touchZ = a.maxZ >= b.minZ - eps && b.maxZ >= a.minZ - eps
                    val sameZ = abs(a.minZ - b.minZ) <= eps && abs(a.maxZ - b.maxZ) <= eps
                    val touchX = a.maxX >= b.minX - eps && b.maxX >= a.minX - eps
                    if ((sameX && touchZ) || (sameZ && touchX)) {
                        list[p] = RoofRect(
                            minX = min(a.minX, b.minX),
                            maxX = max(a.maxX, b.maxX),
                            minZ = min(a.minZ, b.minZ),
                            maxZ = max(a.maxZ, b.maxZ)
                        )
                        list.removeAt(q)
                        changed = true
                        break@outer
                    }
                }
            }
        }
        return list
    }

    private fun decomposeGreedy(cells: Set<Pair<Int, Int>>, xFirst: Boolean): List<RoofRect> {
        val remaining = HashSet(cells)
        val sorted = if (xFirst) {
            cells.sortedWith(compareBy({ it.second }, { it.first }))
        } else {
            cells.sortedWith(compareBy({ it.first }, { it.second }))
        }
        val out = ArrayList<RoofRect>()
        for (start in sorted) {
            if (start !in remaining) continue
            val x0 = start.first
            val z0 = start.second
            var maxX = x0
            var maxZ = z0
            if (xFirst) {
                while (((maxX + 1) to z0) in remaining) maxX++
                expandZ@ while (true) {
                    val nextZ = maxZ + 1
                    for (x in x0..maxX) {
                        if ((x to nextZ) !in remaining) break@expandZ
                    }
                    maxZ = nextZ
                }
            } else {
                while ((x0 to (maxZ + 1)) in remaining) maxZ++
                expandX@ while (true) {
                    val nextX = maxX + 1
                    for (z in z0..maxZ) {
                        if ((nextX to z) !in remaining) break@expandX
                    }
                    maxX = nextX
                }
            }
            for (z in z0..maxZ) {
                for (x in x0..maxX) {
                    remaining.remove(x to z)
                }
            }
            out.add(RoofRect(x0.toFloat(), (maxX + 1).toFloat(), z0.toFloat(), (maxZ + 1).toFloat()))
        }
        return mergeAdjacentRects(out)
    }

    /**
     * Deterministically merges contiguous 1m x 1m grid cells into clean, non-overlapping
     * orthogonal `RoofRect` blocks so L, U, T, and courtyard plans never cover open recesses.
     * Runs both X-first and Z-first greedy decompositions and returns the minimal set.
     */
    fun decomposeCellsToRects(cells: Set<Pair<Int, Int>>): List<RoofRect> {
        if (cells.isEmpty()) return emptyList()
        val a = decomposeGreedy(cells, xFirst = true)
        val b = decomposeGreedy(cells, xFirst = false)
        return when {
            a.size < b.size -> a
            b.size < a.size -> b
            else -> {
                val maxAreaA = a.maxOfOrNull { it.width * it.depth } ?: 0f
                val maxAreaB = b.maxOfOrNull { it.width * it.depth } ?: 0f
                if (maxAreaA >= maxAreaB) a else b
            }
        }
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
     * Simplifies an enclosed cell set according to the user's roof detail level:
     * - Level 1 (Coarse): single outer bounding rectangle across the furthest corners.
     * - Level 2 (Balanced): smooths narrow 1–2m recesses/notches while preserving major L/U wings.
     * - Level 3 (Detailed): exact wall-following contour.
     */
    fun simplifyCellsForDetailLevel(cells: Set<Pair<Int, Int>>, detailLevel: Int): List<RoofRect> {
        if (cells.isEmpty()) return emptyList()
        val level = detailLevel.coerceIn(1, 3)
        if (level == 1) {
            val minX = cells.minOf { it.first }
            val maxX = cells.maxOf { it.first }
            val minZ = cells.minOf { it.second }
            val maxZ = cells.maxOf { it.second }
            return listOf(RoofRect(minX.toFloat(), (maxX + 1).toFloat(), minZ.toFloat(), (maxZ + 1).toFloat()))
        }
        if (level == 2) {
            val smoothed = HashSet(cells)
            val minX = cells.minOf { it.first }
            val maxX = cells.maxOf { it.first }
            val minZ = cells.minOf { it.second }
            val maxZ = cells.maxOf { it.second }
            repeat(2) {
                val toAdd = ArrayList<Pair<Int, Int>>()
                for (z in minZ..maxZ) {
                    for (x in minX..maxX) {
                        val p = x to z
                        if (p in smoothed) continue
                        val n = (x to (z - 1)) in smoothed
                        val s = (x to (z + 1)) in smoothed
                        val w = ((x - 1) to z) in smoothed
                        val e = ((x + 1) to z) in smoothed
                        val count = (if (n) 1 else 0) + (if (s) 1 else 0) + (if (w) 1 else 0) + (if (e) 1 else 0)
                        if (count >= 3 || (n && s) || (w && e)) {
                            toAdd.add(p)
                        }
                    }
                }
                if (toAdd.isEmpty()) return@repeat
                smoothed.addAll(toAdd)
            }
            // Also close shallow 2x1 and 1x2 recesses enclosed on all three remaining sides.
            val shallowAdd = ArrayList<Pair<Int, Int>>()
            for (z in minZ..maxZ) {
                for (x in minX until maxX) {
                    val p0 = x to z
                    val p1 = (x + 1) to z
                    if (p0 in smoothed || p1 in smoothed) continue
                    val wClosed = ((x - 1) to z) in smoothed
                    val eClosed = ((x + 2) to z) in smoothed
                    val nClosed = (x to (z - 1)) in smoothed && ((x + 1) to (z - 1)) in smoothed
                    val sClosed = (x to (z + 1)) in smoothed && ((x + 1) to (z + 1)) in smoothed
                    if (wClosed && eClosed && (nClosed || sClosed)) {
                        shallowAdd.add(p0); shallowAdd.add(p1)
                    }
                }
            }
            for (z in minZ until maxZ) {
                for (x in minX..maxX) {
                    val p0 = x to z
                    val p1 = x to (z + 1)
                    if (p0 in smoothed || p1 in smoothed) continue
                    val nClosed = (x to (z - 1)) in smoothed
                    val sClosed = (x to (z + 2)) in smoothed
                    val wClosed = ((x - 1) to z) in smoothed && ((x - 1) to (z + 1)) in smoothed
                    val eClosed = ((x + 1) to z) in smoothed && ((x + 1) to (z + 1)) in smoothed
                    if (nClosed && sClosed && (wClosed || eClosed)) {
                        shallowAdd.add(p0); shallowAdd.add(p1)
                    }
                }
            }
            smoothed.addAll(shallowAdd)
            return decomposeCellsToRects(smoothed)
        }
        return decomposeCellsToRects(cells)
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
        hoz: Float = Farm3DWorld.activeHouseOffsetZ,
        detailLevel: Int = 3
    ): List<RoofRect> {
        val cells = enclosedComponentCellsAt(walls, floor, seedX, seedZ, includeBaseHouseSeed, hox, hoz)
        return simplifyCellsForDetailLevel(cells, detailLevel)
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
            hoz = hoz,
            detailLevel = roof.detailLevel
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
        val rects = mergeAdjacentRects(roof.effectiveRects)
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
        // Coalesce collinear adjacent exposed edges so each continuous wall face gets a single arrow.
        val grouped = edges.groupBy { Triple(it.side, (it.coord * 20f).toInt(), it.isConcave) }
        val merged = ArrayList<RoofContourEdge>(edges.size)
        for ((_, group) in grouped) {
            val sorted = group.sortedBy { it.span0 }
            var cur = sorted.first()
            for (i in 1 until sorted.size) {
                val nxt = sorted[i]
                if (nxt.span0 <= cur.span1 + 0.06f) {
                    cur = cur.copy(
                        span1 = max(cur.span1, nxt.span1),
                        isManualExtension = cur.isManualExtension || nxt.isManualExtension
                    )
                } else {
                    merged.add(cur)
                    cur = nxt
                }
            }
            merged.add(cur)
        }
        return merged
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
        // Coalesce touching collinear strips so repeated extends grow one rect instead of stacking pieces.
        val updatedExtensions = mergeAdjacentRects(roof.manualExtensionRects + clamped).take(16)
        return withSyncedBounds(
            roof.copy(
                footprintRects = baseFootprint,
                manualExtensionRects = updatedExtensions
            )
        )
    }

    data class RoofEdgeDragResult(
        val updatedRoof: CustomRoofSpec,
        val appliedDeltaM: Float,
        val snappedToCoord: Float? = null
    )

    /**
     * Evaluates a roof edge drag with optional magnetic snapping to collinear edges on the same
     * roof (plus optional [externalSnapCoords]) so aligned pieces merge cleanly into one block.
     */
    fun computeAdjustedRoofEdge(
        roof: CustomRoofSpec,
        edge: RoofContourEdge,
        rawDeltaM: Float,
        snapToleranceM: Float = 0.45f,
        externalSnapCoords: List<Float> = emptyList()
    ): RoofEdgeDragResult {
        if (abs(rawDeltaM) <= 0.04f) return RoofEdgeDragResult(roof, 0f, null)
        val isNS = edge.side == EdgeSide.NORTH || edge.side == EdgeSide.SOUTH
        val moveSign = when (edge.side) {
            EdgeSide.NORTH, EdgeSide.WEST -> -1f
            EdgeSide.SOUTH, EdgeSide.EAST -> 1f
        }
        val rawCoord = edge.coord + rawDeltaM * moveSign
        var snappedCoord: Float? = null
        var bestDist = snapToleranceM
        if (snapToleranceM > 0f) {
            val rects = mergeAdjacentRects(roof.effectiveRects)
            val candidates = ArrayList<Float>(rects.size * 2 + externalSnapCoords.size)
            for (r in rects) {
                if (isNS) {
                    candidates.add(r.minZ); candidates.add(r.maxZ)
                } else {
                    candidates.add(r.minX); candidates.add(r.maxX)
                }
            }
            candidates.addAll(externalSnapCoords)
            for (c in candidates) {
                if (abs(c - edge.coord) <= 0.04f) continue
                val d = abs(rawCoord - c)
                if (d <= bestDist) {
                    bestDist = d
                    snappedCoord = c
                }
            }
        }
        val appliedDeltaM = if (snappedCoord != null) {
            (snappedCoord - edge.coord) * moveSign
        } else {
            rawDeltaM
        }
        val updated = adjustRoofEdgeRaw(roof, edge, appliedDeltaM)
        return RoofEdgeDragResult(updated, appliedDeltaM, snappedCoord)
    }

    /**
     * Adjusts a single roof contour edge outward (`deltaM > 0`) or inward (`deltaM < 0`) with
     * automatic magnetic edge snapping to matching edges on the same roof.
     */
    fun adjustRoofEdge(roof: CustomRoofSpec, edge: RoofContourEdge, deltaM: Float): CustomRoofSpec =
        computeAdjustedRoofEdge(roof, edge, deltaM).updatedRoof

    private fun adjustRoofEdgeRaw(roof: CustomRoofSpec, edge: RoofContourEdge, deltaM: Float): CustomRoofSpec {
        if (abs(deltaM) <= 0.04f) return roof
        if (deltaM > 0f) return extendRoofEdge(roof, edge, deltaM)
        val shrink = -deltaM
        val eps = 0.08f
        val newExtensions = ArrayList<RoofRect>()
        var extModified = false
        for (r in roof.manualExtensionRects) {
            val matches = when (edge.side) {
                EdgeSide.NORTH -> abs(r.minZ - edge.coord) <= eps && r.maxX > edge.span0 + eps && r.minX < edge.span1 - eps
                EdgeSide.SOUTH -> abs(r.maxZ - edge.coord) <= eps && r.maxX > edge.span0 + eps && r.minX < edge.span1 - eps
                EdgeSide.WEST -> abs(r.minX - edge.coord) <= eps && r.maxZ > edge.span0 + eps && r.minZ < edge.span1 - eps
                EdgeSide.EAST -> abs(r.maxX - edge.coord) <= eps && r.maxZ > edge.span0 + eps && r.minZ < edge.span1 - eps
            }
            if (!matches) {
                newExtensions.add(r)
                continue
            }
            extModified = true
            val trimmed = when (edge.side) {
                EdgeSide.NORTH -> r.copy(minZ = r.minZ + shrink)
                EdgeSide.SOUTH -> r.copy(maxZ = r.maxZ - shrink)
                EdgeSide.WEST -> r.copy(minX = r.minX + shrink)
                EdgeSide.EAST -> r.copy(maxX = r.maxX - shrink)
            }
            if (trimmed.width >= 0.25f && trimmed.depth >= 0.25f) {
                newExtensions.add(trimmed)
            }
        }
        val base = if (roof.footprintRects.isNotEmpty()) roof.footprintRects
        else listOf(RoofRect(roof.minX, roof.maxX, roof.minZ, roof.maxZ))
        var footModified = false
        val newFootprint = base.map { r ->
            val matches = when (edge.side) {
                EdgeSide.NORTH -> abs(r.minZ - edge.coord) <= eps && r.maxX > edge.span0 + eps && r.minX < edge.span1 - eps
                EdgeSide.SOUTH -> abs(r.maxZ - edge.coord) <= eps && r.maxX > edge.span0 + eps && r.minX < edge.span1 - eps
                EdgeSide.WEST -> abs(r.minX - edge.coord) <= eps && r.maxZ > edge.span0 + eps && r.minZ < edge.span1 - eps
                EdgeSide.EAST -> abs(r.maxX - edge.coord) <= eps && r.maxZ > edge.span0 + eps && r.minZ < edge.span1 - eps
            }
            if (!matches) r else {
                val minSpan = 0.8f
                when (edge.side) {
                    EdgeSide.NORTH -> r.copy(minZ = (r.minZ + shrink).coerceAtMost(r.maxZ - minSpan))
                    EdgeSide.SOUTH -> r.copy(maxZ = (r.maxZ - shrink).coerceAtLeast(r.minZ + minSpan))
                    EdgeSide.WEST -> r.copy(minX = (r.minX + shrink).coerceAtMost(r.maxX - minSpan))
                    EdgeSide.EAST -> r.copy(maxX = (r.maxX - shrink).coerceAtLeast(r.minX + minSpan))
                }.also { footModified = true }
            }
        }
        if (!extModified && !footModified) return roof
        return withSyncedBounds(
            roof.copy(
                footprintRects = if (footModified) newFootprint else base,
                manualExtensionRects = if (extModified) mergeAdjacentRects(newExtensions) else roof.manualExtensionRects
            )
        )
    }

    data class RoofEdgeArrowHandle(
        val edgeIndex: Int,
        val edge: RoofContourEdge,
        val anchorWorld: Vec3,
        val tipWorld: Vec3,
        val dirWorld: Vec3
    )

    fun buildRoofEdgeArrowHandles(
        roof: CustomRoofSpec,
        roofBaseY: Float
    ): List<RoofEdgeArrowHandle> {
        val edges = computeContourEdges(roof)
        if (edges.isEmpty()) return emptyList()
        val y = roofBaseY + 0.18f
        val stem = 0.62f
        return edges.mapIndexed { idx, edge ->
            val dir = when (edge.side) {
                EdgeSide.NORTH -> Vec3(0f, 0f, -1f)
                EdgeSide.SOUTH -> Vec3(0f, 0f, 1f)
                EdgeSide.WEST -> Vec3(-1f, 0f, 0f)
                EdgeSide.EAST -> Vec3(1f, 0f, 0f)
            }
            val anchor = Vec3(edge.midX + dir.x * 0.14f, y, edge.midZ + dir.z * 0.14f)
            val tip = Vec3(anchor.x + dir.x * stem, y, anchor.z + dir.z * stem)
            RoofEdgeArrowHandle(idx, edge, anchor, tip, dir)
        }
    }

    fun buildRoofEdgeArrowsMesh(
        b: Farm3DMeshBuilder,
        handles: List<RoofEdgeArrowHandle>,
        activeEdgeIndex: Int?
    ) {
        if (handles.isEmpty()) return
        b.setMaterial(Farm3DMaterial.PLAIN)
        val baseCol = Rgba.fromHex(0xF5B942)
        val concaveCol = Rgba.fromHex(0x3DA5F4)
        val activeCol = Rgba.fromHex(0xFFFFFF)
        for (h in handles) {
            val isActive = h.edgeIndex == activeEdgeIndex
            val col = when {
                isActive -> activeCol
                h.edge.isConcave -> concaveCol
                else -> baseCol
            }
            val shaftW = if (isActive) 0.12f else 0.085f
            val mx = (h.anchorWorld.x + h.tipWorld.x) * 0.5f
            val mz = (h.anchorWorld.z + h.tipWorld.z) * 0.5f
            val sx = if (abs(h.dirWorld.x) > 0.5f) abs(h.tipWorld.x - h.anchorWorld.x) else shaftW
            val sz = if (abs(h.dirWorld.z) > 0.5f) abs(h.tipWorld.z - h.anchorWorld.z) else shaftW
            b.addBoxFromBase(mx, h.anchorWorld.y - 0.04f, mz, sx, 0.08f, sz, col, snowMask = 0f, gloss = 0.65f)
            // Arrowhead diamond / wide wedge at tip
            val headX = h.tipWorld.x + h.dirWorld.x * 0.14f
            val headZ = h.tipWorld.z + h.dirWorld.z * 0.14f
            val perpW = if (isActive) 0.30f else 0.24f
            val hx = if (abs(h.dirWorld.x) > 0.5f) 0.26f else perpW
            val hz = if (abs(h.dirWorld.z) > 0.5f) 0.26f else perpW
            b.addBoxFromBase(headX, h.tipWorld.y - 0.06f, headZ, hx, 0.12f, hz, col, snowMask = 0f, gloss = 0.8f)
            b.addEllipsoid(
                headX + h.dirWorld.x * 0.08f,
                h.tipWorld.y,
                headZ + h.dirWorld.z * 0.08f,
                if (isActive) 0.13f else 0.10f,
                0.08f,
                if (isActive) 0.13f else 0.10f,
                col, stacks = 5, slices = 8, snowMask = 0f, gloss = 0.85f
            )
        }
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

    /** Exact axis-aligned outer boundary segment of a unified orthogonal roof polygon. */
    data class BoundarySegment(
        val isHorizontal: Boolean,
        /** Fixed coordinate: Z for horizontal segments, X for vertical segments. */
        val coord: Float,
        val span0: Float,
        val span1: Float
    )

    /**
     * Exact L-infinity straight-skeleton surface for any union of orthogonal rectangles (L, T, U, +,
     * staggered wings, or courtyards with holes).
     *
     * Because interior seams between joined rectangles are stripped from [boundarySegments], low eave
     * slopes can never remain trapped between two wings and ridges naturally follow the full footprint.
     */
    class CompoundHipSurface(
        val expandedRects: List<RoofRect>,
        val boundarySegments: List<BoundarySegment>,
        val maxDistance: Float,
        val slope: Float
    ) {
        fun isInside(x: Float, z: Float, eps: Float = 1e-4f): Boolean =
            expandedRects.any { r ->
                x >= r.minX - eps && x <= r.maxX + eps && z >= r.minZ - eps && z <= r.maxZ + eps
            }

        fun distanceToBoundary(x: Float, z: Float): Float {
            var best = Float.POSITIVE_INFINITY
            for (seg in boundarySegments) {
                val d = if (seg.isHorizontal) {
                    val dx = max(0f, max(seg.span0 - x, x - seg.span1))
                    max(dx, abs(z - seg.coord))
                } else {
                    val dz = max(0f, max(seg.span0 - z, z - seg.span1))
                    max(abs(x - seg.coord), dz)
                }
                if (d < best) best = d
            }
            return if (best.isFinite()) best else 0f
        }

        fun heightAt(x: Float, z: Float): Float = distanceToBoundary(x, z) * slope

        val maxHeight: Float get() = maxDistance * slope
    }

    private fun dedupeSortedCoords(raw: List<Float>, eps: Float = 1e-3f): FloatArray {
        if (raw.isEmpty()) return FloatArray(0)
        val sorted = raw.sorted()
        val out = ArrayList<Float>(sorted.size)
        out.add(sorted[0])
        for (i in 1 until sorted.size) {
            if (sorted[i] - out.last() > eps) out.add(sorted[i])
        }
        return out.toFloatArray()
    }

    /**
     * Builds the exact Minkowski-expanded union boundary and L-infinity straight-skeleton heightfield
     * for a compound hip roof over `rects`.
     */
    fun buildCompoundHipSurface(
        rects: List<RoofRect>,
        halfOverhang: Float,
        maxRidgeCap: Float = 2.85f
    ): CompoundHipSurface? {
        val merged = mergeAdjacentRects(rects)
        if (merged.isEmpty()) return null
        val h = halfOverhang.coerceAtLeast(0f)
        // Minkowski sum of union(R_i) with [-h, h]^2 equals union(expand(R_i, h)), exact for L/T/U/courtyards!
        val expanded = merged.map { r ->
            RoofRect(r.minX - h, r.maxX + h, r.minZ - h, r.maxZ + h)
        }
        val xs = dedupeSortedCoords(expanded.flatMap { listOf(it.minX, it.maxX) })
        val zs = dedupeSortedCoords(expanded.flatMap { listOf(it.minZ, it.maxZ) })
        if (xs.size < 2 || zs.size < 2) return null

        val nx = xs.size - 1
        val nz = zs.size - 1
        val inside = Array(nx) { ix ->
            val mx = (xs[ix] + xs[ix + 1]) * 0.5f
            BooleanArray(nz) { iz ->
                val mz = (zs[iz] + zs[iz + 1]) * 0.5f
                expanded.any { r -> mx >= r.minX && mx <= r.maxX && mz >= r.minZ && mz <= r.maxZ }
            }
        }

        val rawHoriz = ArrayList<BoundarySegment>()
        val rawVert = ArrayList<BoundarySegment>()
        for (iz in 0..nz) {
            val zCoord = zs[iz]
            for (ix in 0 until nx) {
                val above = iz > 0 && inside[ix][iz - 1]
                val below = iz < nz && inside[ix][iz]
                if (above != below) {
                    rawHoriz.add(BoundarySegment(true, zCoord, xs[ix], xs[ix + 1]))
                }
            }
        }
        for (ix in 0..nx) {
            val xCoord = xs[ix]
            for (iz in 0 until nz) {
                val left = ix > 0 && inside[ix - 1][iz]
                val right = ix < nx && inside[ix][iz]
                if (left != right) {
                    rawVert.add(BoundarySegment(false, xCoord, zs[iz], zs[iz + 1]))
                }
            }
        }

        fun coalesce(segs: List<BoundarySegment>, isHoriz: Boolean): List<BoundarySegment> {
            val groups = segs.groupBy { kotlin.math.round(it.coord * 500f).toInt() }
            val result = ArrayList<BoundarySegment>(segs.size)
            for ((_, g) in groups) {
                val sorted = g.sortedBy { it.span0 }
                var cur = sorted[0]
                for (i in 1 until sorted.size) {
                    val s = sorted[i]
                    if (s.span0 <= cur.span1 + 1e-3f) {
                        cur = BoundarySegment(isHoriz, cur.coord, cur.span0, max(cur.span1, s.span1))
                    } else {
                        result.add(cur)
                        cur = s
                    }
                }
                result.add(cur)
            }
            return result
        }

        val boundary = coalesce(rawHoriz, true) + coalesce(rawVert, false)
        if (boundary.isEmpty()) return null

        // Estimate exact max distance across boundary midlines and cell centers.
        val probeXs = ArrayList<Float>(xs.size * 2)
        val probeZs = ArrayList<Float>(zs.size * 2)
        for (i in 0 until nx) probeXs.add((xs[i] + xs[i + 1]) * 0.5f)
        for (i in xs.indices) for (j in i + 1 until xs.size) probeXs.add((xs[i] + xs[j]) * 0.5f)
        for (i in 0 until nz) probeZs.add((zs[i] + zs[i + 1]) * 0.5f)
        for (i in zs.indices) for (j in i + 1 until zs.size) probeZs.add((zs[i] + zs[j]) * 0.5f)

        val tempSurface = CompoundHipSurface(expanded, boundary, 1f, 1f)
        var maxDist = 0f
        for (px in probeXs) {
            for (pz in probeZs) {
                if (!tempSurface.isInside(px, pz, eps = -1e-4f)) continue
                val d = tempSurface.distanceToBoundary(px, pz)
                if (d > maxDist) maxDist = d
            }
        }
        val safeMaxDist = maxDist.coerceAtLeast(0.6f)
        // Natural crisp hip slope capped cleanly so tall wings stay proportional.
        val slope = min(0.56f, maxRidgeCap / safeMaxDist).coerceIn(0.36f, 0.62f)
        return CompoundHipSurface(expanded, boundary, safeMaxDist, slope)
    }
}
