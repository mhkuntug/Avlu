package com.example.ui.farm3d

import com.example.data.model.HouseWallSegment
import com.example.data.model.WallOpening
import com.example.data.model.WallOpeningGeometry
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin wall geometry helpers for endpoint snapping, collinear segment merging,
 * connected-wall height inheritance, room loop selection, and standalone upper-floor checks.
 */
object FarmWallGeometry {

    const val DEFAULT_SNAP_RADIUS = 0.45f
    const val COLLINEAR_TOL = 0.08f
    const val MERGE_GAP_TOL = 0.10f
    const val MIN_WALL_LENGTH = 0.50f
    const val MIN_WALL_HEIGHT = 1.20f
    const val MAX_WALL_HEIGHT = 4.60f

    data class SnappedWallResult(
        val x0: Float,
        val z0: Float,
        val x1: Float,
        val z1: Float,
        val snappedStart: Boolean,
        val snappedEnd: Boolean,
        val connectedWallIds: Set<String>
    )

    fun clampWallHeight(h: Float): Float =
        if (!h.isFinite()) WallOpeningGeometry.WALL_HEIGHT else h.coerceIn(MIN_WALL_HEIGHT, MAX_WALL_HEIGHT)

    /** Returns true for full-height structural walls (as opposed to independent half/decorative walls). */
    fun isFullHeightWall(wall: HouseWallSegment): Boolean =
        wall.height.isFinite() && wall.height >= Farm3DWorld.MIN_FULL_STORY_HEIGHT

    data class OpeningHeightFitResult(
        val wall: HouseWallSegment,
        val adjustedCount: Int,
        val blockedReason: String? = null
    )

    /**
     * Validates and gently adjusts openings on `wall` for a target wall height so doors/windows
     * never poke past the ceiling or get silently deleted when a story is shortened.
     */
    fun fitOpeningsToWallHeight(wall: HouseWallSegment, newHeight: Float): OpeningHeightFitResult {
        val safeH = clampWallHeight(newHeight)
        val openings = wall.effectiveOpenings
        if (openings.isEmpty()) {
            return OpeningHeightFitResult(wall.copy(height = safeH), adjustedCount = 0)
        }
        val maxTop = safeH - WallOpeningGeometry.CEILING_CLEARANCE
        var adjusted = 0
        val nextOpenings = ArrayList<WallOpening>(openings.size)
        for (op in openings) {
            if (op.kind == "door") {
                if (safeH < 2.00f) {
                    return OpeningHeightFitResult(
                        wall = wall,
                        adjustedCount = 0,
                        blockedReason = "Kapı bulunan duvar 2.0 m altına indirilemez."
                    )
                }
                nextOpenings.add(op)
            } else {
                val customSpec = com.example.data.model.ModelCustomSpec.decode(op.customSpec)
                val desiredH = (WallOpeningGeometry.DEFAULT_WINDOW_HEIGHT_M * customSpec.heightScale).coerceAtLeast(0.45f)
                if (maxTop < 0.65f) {
                    return OpeningHeightFitResult(
                        wall = wall,
                        adjustedCount = 0,
                        blockedReason = "Pencere bulunan duvar bu yüksekliğe indirilemez."
                    )
                }
                val maxAllowedSill = (maxTop - desiredH).coerceAtLeast(0f)
                val newSill = op.sillHeight.coerceIn(0f, maxAllowedSill)
                if (abs(newSill - op.sillHeight) > 0.01f) adjusted++
                nextOpenings.add(op.copy(sillHeight = newSill))
            }
        }
        val updated = wall.copy(height = safeH).withOpenings(nextOpenings)
        return OpeningHeightFitResult(updated, adjustedCount = adjusted)
    }

    fun isHorizontal(w: HouseWallSegment): Boolean = abs(w.x1 - w.x0) >= abs(w.z1 - w.z0)

    /**
     * Snaps a wall's endpoints to nearby existing wall endpoints or perpendicular segments on
     * the same floor, keeping axis alignment when possible.
     */
    fun snapWallEndpoints(
        x0: Float,
        z0: Float,
        x1: Float,
        z1: Float,
        existingWalls: List<HouseWallSegment>,
        floor: Int,
        snapRadius: Float = DEFAULT_SNAP_RADIUS,
        ignoreWallId: String? = null
    ): SnappedWallResult {
        val candidates = existingWalls.filter {
            it.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) == floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) &&
                it.id != ignoreWallId
        }
        val connected = mutableSetOf<String>()

        fun snapPoint(px: Float, pz: Float): Triple<Float, Float, Boolean> {
            var bestX = px
            var bestZ = pz
            var bestDist = snapRadius
            var snapped = false
            var hitId: String? = null

            // 1. Prefer exact endpoint snapping (clean corner joints for future corner trim)
            for (w in candidates) {
                val d0 = hypot(w.x0 - px, w.z0 - pz)
                if (d0 <= bestDist) {
                    bestDist = d0
                    bestX = w.x0
                    bestZ = w.z0
                    snapped = true
                    hitId = w.id
                }
                val d1 = hypot(w.x1 - px, w.z1 - pz)
                if (d1 <= bestDist) {
                    bestDist = d1
                    bestX = w.x1
                    bestZ = w.z1
                    snapped = true
                    hitId = w.id
                }
            }

            // 2. Otherwise snap perpendicularly onto an intersecting wall segment (T-junction)
            if (!snapped) {
                for (w in candidates) {
                    val horiz = isHorizontal(w)
                    if (horiz) {
                        val minX = min(w.x0, w.x1)
                        val maxX = max(w.x0, w.x1)
                        val wz = (w.z0 + w.z1) * 0.5f
                        val clampedX = px.coerceIn(minX, maxX)
                        val d = hypot(clampedX - px, wz - pz)
                        if (d <= bestDist) {
                            bestDist = d
                            bestX = clampedX
                            bestZ = wz
                            snapped = true
                            hitId = w.id
                        }
                    } else {
                        val minZ = min(w.z0, w.z1)
                        val maxZ = max(w.z0, w.z1)
                        val wx = (w.x0 + w.x1) * 0.5f
                        val clampedZ = pz.coerceIn(minZ, maxZ)
                        val d = hypot(wx - px, clampedZ - pz)
                        if (d <= bestDist) {
                            bestDist = d
                            bestX = wx
                            bestZ = clampedZ
                            snapped = true
                            hitId = w.id
                        }
                    }
                }
            }

            if (hitId != null) connected.add(hitId)
            return Triple(bestX, bestZ, snapped)
        }

        val (sx0, sz0, sHit) = snapPoint(x0, z0)
        val (sx1, sz1, eHit) = snapPoint(x1, z1)

        // Keep strictly horizontal or vertical if the original draw was axis-aligned.
        // When both ends snap, prefer the endpoint that sits on a perpendicular wall face or corner
        // rather than averaging both coords (which can pull intersecting walls slightly apart).
        val origHoriz = abs(x1 - x0) >= abs(z1 - z0)
        val finalX0: Float
        val finalZ0: Float
        val finalX1: Float
        val finalZ1: Float
        if (origHoriz) {
            val zAligned = when {
                sHit && !eHit -> sz0
                eHit && !sHit -> sz1
                sHit && eHit -> sz0
                else -> (sz0 + sz1) * 0.5f
            }
            finalX0 = sx0; finalZ0 = zAligned; finalX1 = sx1; finalZ1 = zAligned
        } else {
            val xAligned = when {
                sHit && !eHit -> sx0
                eHit && !sHit -> sx1
                sHit && eHit -> sx0
                else -> (sx0 + sx1) * 0.5f
            }
            finalX0 = xAligned; finalZ0 = sz0; finalX1 = xAligned; finalZ1 = sz1
        }

        // Also record any walls physically intersecting the final segment body & tighten L/T joints
        val minSegX = min(finalX0, finalX1) - 0.12f
        val maxSegX = max(finalX0, finalX1) + 0.12f
        val minSegZ = min(finalZ0, finalZ1) - 0.12f
        val maxSegZ = max(finalZ0, finalZ1) + 0.12f
        for (w in candidates) {
            val wMinX = min(w.x0, w.x1) - 0.12f
            val wMaxX = max(w.x0, w.x1) + 0.12f
            val wMinZ = min(w.z0, w.z1) - 0.12f
            val wMaxZ = max(w.z0, w.z1) + 0.12f
            if (maxSegX >= wMinX && minSegX <= wMaxX && maxSegZ >= wMinZ && minSegZ <= wMaxZ) {
                connected.add(w.id)
            }
        }

        return SnappedWallResult(finalX0, finalZ0, finalX1, finalZ1, sHit, eHit, connected)
    }

    /**
     * Propagates a height adjustment to intersecting/touching walls on the same floor so
     * joined corners and T-junctions stay locked at one consistent height.
     */
    fun propagateConnectedWallHeight(
        walls: List<HouseWallSegment>,
        sourceWallId: String,
        newHeight: Float
    ): List<HouseWallSegment> {
        val target = walls.firstOrNull { it.id == sourceWallId } ?: return walls
        val targetFloor = target.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        val sameFloor = walls.filter { it.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) == targetFloor }
        val connectedIds = Farm3DWorld.findConnectedWallClusterIds(sameFloor, sourceWallId)
        val clamped = clampWallHeight(newHeight)
        return walls.map { w ->
            if (w.id in connectedIds) fitOpeningsToWallHeight(w, clamped).wall else w
        }
    }

    /**
     * When a newly placed wall snaps to or intersects an existing wall with a different height,
     * inherit the connected wall's height so intersecting walls line up seamlessly.
     */
    fun connectedWallHeightForNewWall(
        snapped: SnappedWallResult,
        existingWalls: List<HouseWallSegment>,
        floor: Int,
        defaultHeight: Float = WallOpeningGeometry.WALL_HEIGHT
    ): Float {
        if (snapped.connectedWallIds.isEmpty()) return defaultHeight
        val matched = existingWalls.filter {
            it.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) == floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) &&
                it.id in snapped.connectedWallIds
        }
        if (matched.isEmpty()) return defaultHeight
        // Prefer any custom-height wall the new wall connects to, otherwise the first match's height
        val customH = matched.firstOrNull { abs(it.height - defaultHeight) > 0.02f }
        return clampWallHeight(customH?.height ?: matched.first().height)
    }

    /**
     * Merges collinear overlapping or touching parallel wall segments on the same floor
     * into a single unified wall segment, preserving and remapping all doors/windows.
     * Base house walls (`hw_*`) are preserved in ID so room color mapping remains intact.
     */
    fun mergeCollinearWalls(
        walls: List<HouseWallSegment>,
        targetWallId: String,
        preferExistingId: Boolean = false
    ): List<HouseWallSegment> {
        val target = walls.firstOrNull { it.id == targetWallId } ?: return walls
        if (target.isFenceGate) return walls
        val targetFloor = target.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        val horiz = isHorizontal(target)

        fun axisLineCoord(w: HouseWallSegment): Float =
            if (horiz) (w.z0 + w.z1) * 0.5f else (w.x0 + w.x1) * 0.5f

        fun rangeOf(w: HouseWallSegment): Pair<Float, Float> =
            if (horiz) min(w.x0, w.x1) to max(w.x0, w.x1) else min(w.z0, w.z1) to max(w.z0, w.z1)

        var merged = target
        var mergedIsFresh = preferExistingId
        val consumedIds = mutableSetOf(target.id)
        var changed = true

        while (changed) {
            changed = false
            val mLine = axisLineCoord(merged)
            val (mLo, mHi) = rangeOf(merged)
            for (other in walls) {
                if (other.id in consumedIds) continue
                if (other.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) != targetFloor) continue
                if (other.style != merged.style) continue
                if (other.isFenceGate || merged.isFenceGate) continue
                if (isHorizontal(other) != horiz) continue
                // Never swallow main-house perimeter/door walls into a separate custom wall silently
                if (other.id.startsWith("hw_") != merged.id.startsWith("hw_") && other.id.startsWith("hw_")) continue
                val oLine = axisLineCoord(other)
                if (abs(oLine - mLine) > COLLINEAR_TOL) continue
                val (oLo, oHi) = rangeOf(other)
                if (oHi < mLo - MERGE_GAP_TOL || oLo > mHi + MERGE_GAP_TOL) continue

                val newLo = min(mLo, oLo)
                val newHi = max(mHi, oHi)
                val newSpan = (newHi - newLo).coerceAtLeast(0.01f)
                val mergedOpenings = mutableListOf<WallOpening>()

                fun remapOpeningsFrom(seg: HouseWallSegment, lo: Float, hi: Float) {
                    val span = (hi - lo).coerceAtLeast(0.01f)
                    val reversed = if (horiz) seg.x0 > seg.x1 else seg.z0 > seg.z1
                    for (op in seg.effectiveOpenings) {
                        val norm = if (reversed) 1f - op.offset else op.offset
                        val worldAlong = lo + span * norm
                        val newNorm = ((worldAlong - newLo) / newSpan).coerceIn(0.05f, 0.95f)
                        mergedOpenings.add(op.copy(offset = newNorm))
                    }
                }
                remapOpeningsFrom(merged, mLo, mHi)
                remapOpeningsFrom(other, oLo, oHi)

                val dedupedOpenings = mutableListOf<WallOpening>()
                for (op in mergedOpenings.sortedBy { it.offset }) {
                    val tooClose = dedupedOpenings.any { prev ->
                        abs((prev.offset - op.offset) * newSpan) < 0.35f && prev.kind == op.kind
                    }
                    if (!tooClose) dedupedOpenings.add(op)
                }

                // Prefer the existing/base wall's ID, axis line, color, and custom height so drawing over a partial wall never deletes it
                val keepOther = (other.id.startsWith("hw_") && !merged.id.startsWith("hw_")) ||
                    (mergedIsFresh && !other.id.startsWith("hw_"))
                val keptHeight = when {
                    merged.isOutdoorBarrier -> max(merged.height, other.height)
                    abs(other.height - WallOpeningGeometry.WALL_HEIGHT) > 0.02f &&
                        abs(merged.height - WallOpeningGeometry.WALL_HEIGHT) <= 0.02f -> other.height
                    keepOther -> other.height
                    else -> merged.height
                }
                val keptId = if (keepOther) other.id else merged.id
                val keptLine = if (keepOther) oLine else mLine
                val keptColor = if (keepOther) other.colorId else merged.colorId
                val keptExterior = if (keepOther) other.isExterior else (merged.isExterior || other.isExterior)

                merged = if (horiz) {
                    merged.copy(
                        id = keptId,
                        x0 = newLo, z0 = keptLine, x1 = newHi, z1 = keptLine,
                        colorId = keptColor,
                        height = if (merged.isOutdoorBarrier) keptHeight.coerceIn(0.6f, 2.2f) else clampWallHeight(keptHeight),
                        isExterior = keptExterior
                    ).withOpenings(dedupedOpenings)
                } else {
                    merged.copy(
                        id = keptId,
                        x0 = keptLine, z0 = newLo, x1 = keptLine, z1 = newHi,
                        colorId = keptColor,
                        height = if (merged.isOutdoorBarrier) keptHeight.coerceIn(0.6f, 2.2f) else clampWallHeight(keptHeight),
                        isExterior = keptExterior
                    ).withOpenings(dedupedOpenings)
                }
                if (keepOther) mergedIsFresh = false
                consumedIds.add(other.id)
                changed = true
            }
        }

        if (consumedIds.size == 1 && merged == target) return walls
        return buildList {
            for (w in walls) {
                if (w.id in consumedIds) continue
                add(w)
            }
            add(merged)
        }
    }

    data class BarrierNode(
        val x: Float,
        val z: Float,
        val style: String,
        val height: Float,
        val isSelected: Boolean,
        val degree: Int
    )

    data class BarrierSpan(
        val wall: HouseWallSegment,
        val isHoriz: Boolean,
        val lineCoord: Float,
        val lo: Float,
        val hi: Float,
        val hasStartNode: Boolean,
        val hasEndNode: Boolean,
        val startPostHalf: Float,
        val endPostHalf: Float
    )

    data class BarrierTopology(
        val nodes: List<BarrierNode>,
        val spansByWallId: Map<String, List<BarrierSpan>>
    )

    private fun barrierStylePriority(style: String): Int = when (style) {
        "garden_wall" -> 6
        "fence_iron" -> 5
        "fence_gate" -> 4
        "fence_wood" -> 3
        "fence_white" -> 2
        "hedge_flower" -> 1
        "hedge_fence" -> 1
        else -> 0
    }

    fun barrierPostHalfWidth(style: String): Float = when (style) {
        "garden_wall" -> 0.14f
        "fence_iron" -> 0.12f
        "fence_gate" -> 0.085f
        "fence_wood" -> 0.075f
        "fence_white" -> 0.075f
        "hedge_fence", "hedge_flower" -> 0.24f
        else -> 0.08f
    }

    /**
     * Computes unified corner/T/+ junction nodes and split interior spans for outdoor barriers
     * so intersecting fences share exactly one corner post and never break picket/rail spacing.
     */
    fun computeBarrierTopology(
        barriers: List<HouseWallSegment>,
        selectedWallIds: Set<String> = emptySet(),
        junctionTol: Float = 0.20f
    ): BarrierTopology {
        if (barriers.isEmpty()) return BarrierTopology(emptyList(), emptyMap())

        data class RawNode(var x: Float, var z: Float, var style: String, var height: Float, var selected: Boolean, var count: Int, var hits: Int)

        val rawNodes = ArrayList<RawNode>(barriers.size * 2)
        fun addOrMergeNode(px: Float, pz: Float, style: String, h: Float, sel: Boolean, addDegree: Int) {
            val found = rawNodes.firstOrNull { hypot(it.x - px, it.z - pz) <= junctionTol }
            if (found != null) {
                val n = found.count + 1
                found.x = (found.x * found.count + px) / n
                found.z = (found.z * found.count + pz) / n
                found.count = n
                found.hits += addDegree
                found.selected = found.selected || sel
                if (barrierStylePriority(style) > barrierStylePriority(found.style)) {
                    found.style = style
                    found.height = max(found.height, h)
                } else if (style == found.style) {
                    found.height = max(found.height, h)
                }
            } else {
                rawNodes.add(RawNode(px, pz, style, h, sel, 1, addDegree))
            }
        }

        for (w in barriers) {
            val h = w.height.coerceIn(0.6f, 2.2f)
            val sel = w.id in selectedWallIds
            addOrMergeNode(w.x0, w.z0, w.style, h, sel, 1)
            addOrMergeNode(w.x1, w.z1, w.style, h, sel, 1)
        }

        // Add T / + intersection nodes between perpendicular barriers
        for (i in barriers.indices) {
            val a = barriers[i]
            val aHoriz = isHorizontal(a)
            for (j in i + 1 until barriers.size) {
                val b = barriers[j]
                if (isHorizontal(b) == aHoriz) continue
                val h = if (aHoriz) a else b
                val v = if (aHoriz) b else a
                val hz = (h.z0 + h.z1) * 0.5f
                val vx = (v.x0 + v.x1) * 0.5f
                val hLo = min(h.x0, h.x1) - junctionTol
                val hHi = max(h.x0, h.x1) + junctionTol
                val vLo = min(v.z0, v.z1) - junctionTol
                val vHi = max(v.z0, v.z1) + junctionTol
                if (vx in hLo..hHi && hz in vLo..vHi) {
                    val hInterior = vx > min(h.x0, h.x1) + junctionTol && vx < max(h.x0, h.x1) - junctionTol
                    val vInterior = hz > min(v.z0, v.z1) + junctionTol && hz < max(v.z0, v.z1) - junctionTol
                    val interiorDeg = (if (hInterior) 2 else 0) + (if (vInterior) 2 else 0)
                    val dominantStyle = if (barrierStylePriority(h.style) >= barrierStylePriority(v.style)) h.style else v.style
                    addOrMergeNode(
                        vx, hz, dominantStyle,
                        max(h.height.coerceIn(0.6f, 2.2f), v.height.coerceIn(0.6f, 2.2f)),
                        h.id in selectedWallIds || v.id in selectedWallIds,
                        interiorDeg.coerceAtLeast(1)
                    )
                }
            }
        }

        val finalNodes = rawNodes.map { BarrierNode(it.x, it.z, it.style, it.height, it.selected, it.hits) }
        val spansById = HashMap<String, List<BarrierSpan>>(barriers.size)

        for (w in barriers) {
            val horiz = isHorizontal(w)
            val lineCoord = if (horiz) (w.z0 + w.z1) * 0.5f else (w.x0 + w.x1) * 0.5f
            val lo = if (horiz) min(w.x0, w.x1) else min(w.z0, w.z1)
            val hi = if (horiz) max(w.x0, w.x1) else max(w.z0, w.z1)

            if (w.isFenceGate) {
                val postHalf = barrierPostHalfWidth("fence_gate")
                spansById[w.id] = listOf(BarrierSpan(w, horiz, lineCoord, lo, hi, true, true, postHalf, postHalf))
                continue
            }

            // Collect all junction nodes sitting along this barrier's axis
            val cuts = ArrayList<Pair<Float, BarrierNode>>()
            for (node in finalNodes) {
                val perp = if (horiz) abs(node.z - lineCoord) else abs(node.x - lineCoord)
                val along = if (horiz) node.x else node.z
                if (perp <= junctionTol && along >= lo - junctionTol && along <= hi + junctionTol) {
                    cuts.add(along.coerceIn(lo, hi) to node)
                }
            }
            cuts.sortBy { it.first }
            // Deduplicate cuts closer than 0.25m
            val uniqueCuts = ArrayList<Pair<Float, BarrierNode>>()
            for (c in cuts) {
                if (uniqueCuts.isEmpty() || abs(c.first - uniqueCuts.last().first) > 0.25f) {
                    uniqueCuts.add(c)
                }
            }
            if (uniqueCuts.size < 2) {
                val ph = barrierPostHalfWidth(w.style)
                spansById[w.id] = listOf(BarrierSpan(w, horiz, lineCoord, lo, hi, true, true, ph, ph))
            } else {
                val subSpans = ArrayList<BarrierSpan>(uniqueCuts.size - 1)
                for (k in 0 until uniqueCuts.size - 1) {
                    val (aAlong, aNode) = uniqueCuts[k]
                    val (bAlong, bNode) = uniqueCuts[k + 1]
                    if (bAlong - aAlong < 0.08f) continue
                    subSpans.add(
                        BarrierSpan(
                            wall = w,
                            isHoriz = horiz,
                            lineCoord = lineCoord,
                            lo = aAlong,
                            hi = bAlong,
                            hasStartNode = true,
                            hasEndNode = true,
                            startPostHalf = barrierPostHalfWidth(aNode.style),
                            endPostHalf = barrierPostHalfWidth(bNode.style)
                        )
                    )
                }
                spansById[w.id] = subSpans
            }
        }
        return BarrierTopology(finalNodes, spansById)
    }

    /**
     * Extends or shortens one endpoint (`end = "start"` or `"end"`) horizontally along the wall axis,
     * preserving existing opening world positions and enforcing minimum wall length.
     */
    fun extendWallEndpoint(
        wall: HouseWallSegment,
        end: String,
        deltaAlongAxis: Float,
        existingWalls: List<HouseWallSegment> = emptyList()
    ): HouseWallSegment {
        val horiz = isHorizontal(wall)
        val lo = if (horiz) min(wall.x0, wall.x1) else min(wall.z0, wall.z1)
        val hi = if (horiz) max(wall.x0, wall.x1) else max(wall.z0, wall.z1)
        val line = if (horiz) (wall.z0 + wall.z1) * 0.5f else (wall.x0 + wall.x1) * 0.5f
        val reversed = if (horiz) wall.x0 > wall.x1 else wall.z0 > wall.z1

        var newLo = if (end == "start") (lo + deltaAlongAxis).coerceAtMost(hi - MIN_WALL_LENGTH) else lo
        var newHi = if (end == "end") (hi + deltaAlongAxis).coerceAtLeast(lo + MIN_WALL_LENGTH) else hi

        // Clamp within garden bounds
        newLo = newLo.coerceIn(if (horiz) -13.9f else -12.7f, if (horiz) 13.9f else 12.7f)
        newHi = newHi.coerceIn(if (horiz) -13.9f else -12.7f, if (horiz) 13.9f else 12.7f)
        if (newHi - newLo < MIN_WALL_LENGTH) {
            if (end == "start") newLo = newHi - MIN_WALL_LENGTH else newHi = newLo + MIN_WALL_LENGTH
        }

        // Light snap to nearby wall endpoint along axis
        if (existingWalls.isNotEmpty()) {
            val targetCoord = if (end == "start") newLo else newHi
            var bestCoord = targetCoord
            var bestD = 0.35f
            for (other in existingWalls) {
                if (other.id == wall.id || other.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) != wall.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)) continue
                val pts = listOf(other.x0 to other.z0, other.x1 to other.z1)
                for ((ox, oz) in pts) {
                    val c = if (horiz) ox else oz
                    val perp = if (horiz) abs(oz - line) else abs(ox - line)
                    if (perp <= 0.38f && abs(c - targetCoord) < bestD) {
                        bestD = abs(c - targetCoord)
                        bestCoord = c
                    }
                }
            }
            if (end == "start" && newHi - bestCoord >= MIN_WALL_LENGTH) newLo = bestCoord
            if (end == "end" && bestCoord - newLo >= MIN_WALL_LENGTH) newHi = bestCoord
        }

        val oldSpan = (hi - lo).coerceAtLeast(0.01f)
        val newSpan = (newHi - newLo).coerceAtLeast(0.01f)
        val remapped = wall.effectiveOpenings.map { op ->
            val norm = if (reversed) 1f - op.offset else op.offset
            val worldPos = lo + oldSpan * norm
            val nextOffset = ((worldPos - newLo) / newSpan).coerceIn(0.08f, 0.92f)
            op.copy(offset = nextOffset)
        }
        return if (horiz) {
            wall.copy(x0 = newLo, z0 = line, x1 = newHi, z1 = line).withOpenings(remapped)
        } else {
            wall.copy(x0 = line, z0 = newLo, x1 = line, z1 = newHi).withOpenings(remapped)
        }
    }

    /**
     * Returns true when a Floor 1 wall sits underneath any Floor 2 slab cell or Floor 2 wall
     * (standalone walls with no upper floor above can be vertically stretched via the height arrow).
     */
    fun hasUpperFloorAbove(
        wall: HouseWallSegment,
        houseFloorsData: Map<String, String>,
        allWalls: List<HouseWallSegment>
    ): Boolean {
        val wFloor = wall.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
        if (wFloor >= com.example.data.model.MAX_HOUSE_FLOORS) return false
        val minX = min(wall.x0, wall.x1) - 0.35f
        val maxX = max(wall.x0, wall.x1) + 0.35f
        val minZ = min(wall.z0, wall.z1) - 0.35f
        val maxZ = max(wall.z0, wall.z1) + 0.35f
        for ((key, style) in houseFloorsData) {
            if (style == com.example.data.model.REMOVED_FLOOR_STYLE) continue
            val parsed = com.example.data.model.parseFloorTileKey(key) ?: continue
            if (parsed.floor <= wFloor) continue
            val tx0 = parsed.gx.toFloat()
            val tx1 = tx0 + 1f
            val tz0 = parsed.gz.toFloat()
            val tz1 = tz0 + 1f
            if (tx1 >= minX && tx0 <= maxX && tz1 >= minZ && tz0 <= maxZ) return true
        }
        return allWalls.any { w ->
            w.floor > wFloor &&
                max(w.x0, w.x1) >= minX && min(w.x0, w.x1) <= maxX &&
                max(w.z0, w.z1) >= minZ && min(w.z0, w.z1) <= maxZ
        }
    }

    /**
     * Computes clean corner post coordinates where two perpendicular wall segments meet on a floor.
     * Prepares clean corner joints for future exterior trim / molding.
     */
    fun computeCornerJoints(
        walls: List<HouseWallSegment>,
        floor: Int,
        tolerance: Float = 0.28f
    ): List<Triple<Float, Float, Float>> {
        val active = walls.filter { it.floor.coerceIn(1, 2) == floor.coerceIn(1, 2) }
        val horizWalls = active.filter { isHorizontal(it) }
        val vertWalls = active.filter { !isHorizontal(it) }
        val corners = mutableListOf<Triple<Float, Float, Float>>()
        for (h in horizWalls) {
            val hx0 = min(h.x0, h.x1) - tolerance
            val hx1 = max(h.x0, h.x1) + tolerance
            val hz = (h.z0 + h.z1) * 0.5f
            for (v in vertWalls) {
                val vz0 = min(v.z0, v.z1) - tolerance
                val vz1 = max(v.z0, v.z1) + tolerance
                val vx = (v.x0 + v.x1) * 0.5f
                if (vx in hx0..hx1 && hz in vz0..vz1) {
                    val already = corners.any { hypot(it.first - vx, it.second - hz) < 0.24f }
                    if (!already) {
                        corners.add(Triple(vx, hz, max(h.height, v.height)))
                    }
                }
            }
        }
        return corners
    }

    /**
     * Selects a single room's walls around a seed wall.
     * For main-house walls (`hw_*`), uses the room ID / enclosing rectangle.
     * For custom walls, returns the minimal tight bounding cluster sharing endpoints on the same floor.
     */
    fun findRoomWallIds(
        allWalls: List<HouseWallSegment>,
        seedWallId: String
    ): Set<String> {
        val seed = allWalls.firstOrNull { it.id == seedWallId } ?: return emptySet()
        val floor = seed.floor.coerceIn(1, 2)
        if (seed.id.startsWith("hw_")) {
            val roomId = Farm3DWorld.defaultRoomIdForHouseWall(seed.id)
            if (roomId != null) {
                val inRoom = allWalls.filter {
                    it.floor.coerceIn(1, 2) == floor &&
                        it.id.startsWith("hw_") &&
                        (Farm3DWorld.defaultRoomIdForHouseWall(it.id) == roomId ||
                            isSharedHousePartition(it.id, roomId))
                }.map { it.id }.toSet()
                if (inRoom.isNotEmpty()) return inRoom
            }
        }
        // Fallback: tightly connected same-floor loop containing seedWallId
        val sameFloor = allWalls.filter { it.floor.coerceIn(1, 2) == floor }
        return Farm3DWorld.findConnectedWallClusterIds(sameFloor, seedWallId)
    }

    private fun isSharedHousePartition(wallId: String, roomId: String): Boolean = when (roomId) {
        "living" -> wallId in setOf("hw_mid_h_left", "hw_mid_v_low")
        "bedroom" -> wallId in setOf("hw_mid_h_left", "hw_mid_v_up")
        "kitchen" -> wallId in setOf("hw_mid_h_right", "hw_mid_v_low")
        "bathroom" -> wallId in setOf("hw_mid_h_right", "hw_mid_v_up")
        "hallway" -> wallId.startsWith("hw_mid_v")
        else -> false
    }
}
