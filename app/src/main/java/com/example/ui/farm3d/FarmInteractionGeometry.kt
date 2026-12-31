package com.example.ui.farm3d

import com.example.data.model.floorLevel
import com.example.data.model.withFloor
import kotlin.math.*

/** Occupancy in the furniture's (possibly mirrored) local coordinate system. */
internal fun coverSeatMask(
    dx: Float,
    dz: Float,
    rotationDeg: Double,
    scale: Double,
    mirrored: Boolean,
    widthScale: Float = 1f,
    depthScale: Float = 1f
): Int {
    val r = Math.toRadians(rotationDeg)
    val s = scale.coerceIn(0.45, 2.0)
    val ws = widthScale.coerceAtLeast(0.4f)
    val ds = depthScale.coerceAtLeast(0.4f)
    val x = (cos(r) * dx - sin(r) * dz) / (s * ws) * if (mirrored) -1 else 1
    val z = (sin(r) * dx + cos(r) * dz) / (s * ds)
    if (abs(x) > 1.25 || abs(z) > 1.30) return 0
    return if (x < 0) 1 else 2
}

internal fun coverBodyLift(x: Float, center: Float, spread: Float, mask: Int): Float {
    fun bump(c: Float) = exp(-((x-c)*(x-c))/spread)
    return ((if (mask and 1 != 0) bump(-center) else 0f) +
        (if (mask and 2 != 0) bump(center) else 0f)).coerceAtMost(1f)
}

internal fun advanceDoorProgress(previous: Float, nearby: Boolean, dt: Float): Float =
    if (nearby) (previous+dt*3.4f).coerceAtMost(1f) else (previous-dt*2.7f).coerceAtLeast(0f)

/** Rotate screen-space cardinal controls into world axes, keeping the build grid aligned. */
internal fun cameraRelativeStep(right: Float, back: Float, yaw: Float): Pair<Float, Float> {
    val r = Math.toRadians(yaw.toDouble())
    return round(right*cos(r)+back*sin(r)).toFloat() to round(-right*sin(r)+back*cos(r)).toFloat()
}

/** Exterior wall visible from the camera's side of a building. */
internal fun sectionFacing(normalX: Float, normalZ: Float, yaw: Float): Boolean {
    val r = Math.toRadians(yaw.toDouble())
    return normalX*sin(r)+normalZ*cos(r) > 0.25
}

/** One trunk-height swing: turn back, strike quickly across the body, recover. */
internal fun treeChopSweep(cycle: Float): Float {
    val c = cycle.coerceIn(0f,1f)
    fun eased(v: Float): Float { val x=v.coerceIn(0f,1f); return x*x*(3f-2f*x) }
    return when {
        c < 0.45f -> -25f + 78f*eased(c/0.45f)
        c < 0.65f -> 53f - 98f*eased((c-0.45f)/0.20f)
        else -> -45f + 20f*eased((c-0.65f)/0.35f)
    }
}

internal fun carriedActionAllowed(cart: Boolean, bucket: Boolean, action: String, zone: String): Boolean {
    if (cart && (zone != "garden" && zone != "barn" || action !in setOf("idle","walk","push_wheelbarrow","load_logs","woodshed_unload"))) return false
    if (bucket && action !in setOf("idle","walk","carry_water","draw_water","pour_water","fill_trough","fill_corner_bowl")) return false
    return true
}

internal data class TreeGrowthVisual(val stage: Int, val growth01: Float)

/** Computes tree stage (0..3) and smooth 18-hour growth curve while keeping starter or timestamp-less trees full size. */
internal fun computeTreeGrowthVisual(isStarter: Boolean, plantedMs: Long?, nowMs: Long): TreeGrowthVisual {
    if (isStarter || plantedMs == null) {
        return TreeGrowthVisual(stage = 3, growth01 = 1f)
    }
    val ageHours = ((nowMs - plantedMs).coerceAtLeast(0L)) / 3_600_000.0
    val stage = when {
        ageHours >= 18.0 -> 3
        ageHours >= 6.0 -> 2
        ageHours >= 1.0 -> 1
        else -> 0
    }
    val growth01 = (ageHours / 18.0).toFloat().coerceIn(0f, 1f)
    return TreeGrowthVisual(stage = stage, growth01 = growth01)
}

internal data class RayCandidate<T>(val value: T, val t: Float)

internal fun <T> pickClosestUnoccludedCandidate(
    structureLimit: Float,
    candidates: Iterable<RayCandidate<T>>
): T? {
    var bestT = structureLimit
    var best: T? = null
    for (candidate in candidates) {
        if (candidate.t < bestT) {
            bestT = candidate.t
            best = candidate.value
        }
    }
    return best
}


internal fun selectedOpeningIndex(openings: List<com.example.data.model.WallOpening>, selected: Float): Int? =
    openings.indices.minByOrNull { abs(openings[it].offset - selected) }
        ?.takeIf { abs(openings[it].offset - selected) <= 0.08f }

internal fun validOpeningOffset(
    wallLength: Float,
    requested: Float,
    others: List<com.example.data.model.WallOpening>,
    moving: com.example.data.model.WallOpening? = null
): Float? {
    val geo = com.example.data.model.WallOpeningGeometry
    if (wallLength < geo.MIN_WALL_LENGTH_M) return null
    val width = moving?.let {
        com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(it, wallLength = wallLength).width
    } ?: geo.DEFAULT_OPENING_WIDTH_M
    val margin = (width * 0.5f + geo.EDGE_MARGIN_M) / wallLength
    if (!margin.isFinite() || margin > 0.5f) return null
    val offset = requested.coerceIn(margin, 1f - margin)
    return offset.takeUnless { candidate ->
        others.any { other ->
            val otherWidth = com.example.data.model.ModelCustomizationCatalog
                .resolvedOpeningDimensions(other, wallLength = wallLength).width
            val separation = ((width + otherWidth) * 0.5f + geo.MIN_GAP_M) / wallLength
            abs(other.offset - candidate) < separation
        }
    }
}

private val WALL_MOUNTED_DECOR_IDS = setOf(
    "wall_art_botanical",
    "wall_art_landscape",
    "bathroom_mirror",
    "shower_head",
    "towel_shelf",
    "upper_cabinet",
    "range_hood",
    "light_switch",
    "curtain"
)

internal fun isWallMountedDecor(accessoryId: String): Boolean = accessoryId in WALL_MOUNTED_DECOR_IDS

internal fun pointToSegmentDistance(
    px: Float,
    pz: Float,
    x0: Float,
    z0: Float,
    x1: Float,
    z1: Float
): Float {
    val dx = x1 - x0
    val dz = z1 - z0
    val lenSq = dx * dx + dz * dz
    if (lenSq < 1e-6f) return hypot(px - x0, pz - z0)
    val t = (((px - x0) * dx + (pz - z0) * dz) / lenSq).coerceIn(0f, 1f)
    val cx = x0 + t * dx
    val cz = z0 + t * dz
    return hypot(px - cx, pz - cz)
}

internal fun isDoorVisibleInRoofMode(roofMode: String): Boolean = roofMode != "full_cutaway"

/**
 * Keeps wall-mounted decor (paintings, mirrors, cabinets, range hood, shower head, towel shelf)
 * visible in closed, cutaway, and open modes; hides them only in full_cutaway mode.
 */
internal fun isWallMountedDecorVisible(
    accessoryId: String,
    wx: Float,
    wz: Float,
    wallsWithHeight: List<Pair<com.example.data.model.HouseWallSegment, Float>>,
    roofMode: String,
    wallMountRaw: String = ""
): Boolean {
    if (!isWallMountedDecor(accessoryId)) return true
    if (roofMode == "full_cutaway") return false
    val mount = WallMount.decode(wallMountRaw)
    if (mount != null) {
        val h = wallsWithHeight.firstOrNull { it.first.id == mount.wallId }?.second
        if (h != null && h < 1.5f) return false
    }
    return true
}

internal fun normalizeCameraYaw(deg: Float): Float {
    val m = deg % 360f
    return if (m < 0f) m + 360f else m
}

internal fun shortestAngleDeltaDeg(fromDeg: Float, toDeg: Float): Float {
    var delta = (toDeg - fromDeg) % 360f
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return delta
}

internal const val WHEELBARROW_LOAD_RANGE = 5.0f

internal fun isParkedWheelbarrowNearLogPile(
    cartWx: Float,
    cartWz: Float,
    pileWx: Float,
    pileWz: Float,
    maxRange: Float = WHEELBARROW_LOAD_RANGE
): Boolean = hypot(pileWx - cartWx, pileWz - cartWz) <= maxRange

internal fun twoFingerAngleDeg(x0: Float, y0: Float, x1: Float, y1: Float): Float =
    Math.toDegrees(atan2((y1 - y0).toDouble(), (x1 - x0).toDouble())).toFloat()

/** Attachment is stored relative to the wall, not to the camera or the ground. */
internal data class WallMount(val wallId: String, val offset: Float, val side: Int, val bottom: Float) {
    fun encode() = "$wallId|$offset|$side|$bottom"
    companion object {
        fun decode(raw: String): WallMount? {
            val p = raw.split('|')
            if (p.size != 4 || p[0].isBlank()) return null
            val t = p[1].toFloatOrNull()?.takeIf { it.isFinite() && it in 0f..1f } ?: return null
            val side = p[2].toIntOrNull()?.takeIf { it == 1 || it == -1 } ?: return null
            val y = p[3].toFloatOrNull()?.takeIf { it.isFinite() && it in 0f..3.25f } ?: return null
            return WallMount(p[0], t, side, y)
        }
    }
}

internal data class MountBounds(val width: Float, val low: Float, val high: Float, val back: Float)
internal fun mountBounds(id: String): MountBounds? = when (id) {
    "wall_art_botanical" -> MountBounds(.92f, 1.62f, 2.34f, .035f)
    "wall_art_landscape" -> MountBounds(1.08f, 1.62f, 2.44f, .035f)
    "bathroom_mirror" -> MountBounds(.98f, 1.46f, 2.50f, .04f)
    "shower_head" -> MountBounds(.32f, .72f, 2.36f, .036f)
    "towel_shelf" -> MountBounds(.95f, 1.38f, 1.72f, .17f)
    "upper_cabinet" -> MountBounds(1.32f, 1.78f, 2.56f, .21f)
    "range_hood" -> MountBounds(.78f, 1.88f, 2.81f, .28f)
    "light_switch" -> MountBounds(.32f, 1.18f, 1.62f, 0f)
    "curtain" -> MountBounds(1.62f, 0.96f, 2.52f, 0.08f)
    else -> null
}

internal fun wallBaseY(
    wallId: String,
    floor: Int = 1,
    wx: Float? = null,
    wz: Float? = null
): Float {
    val onHouseWing = when {
        wallId.startsWith("hw_") -> true
        wallId.startsWith("bw_") -> false
        floor >= 2 && wx != null && wz != null ->
            Farm3DWorld.isPointOnHouseFloor2(wx, wz) ||
                Farm3DWorld.isPointOnHouseFloor2(wx - 0.22f, wz) ||
                Farm3DWorld.isPointOnHouseFloor2(wx + 0.22f, wz) ||
                Farm3DWorld.isPointOnHouseFloor2(wx, wz - 0.22f) ||
                Farm3DWorld.isPointOnHouseFloor2(wx, wz + 0.22f)
        else -> false
    }
    return Farm3DWorld.floorBaseY(floor, onHouseWing, wx, wz) + if (!onHouseWing && wallId.startsWith("bw_") && floor <= 1) Farm3DWorld.BARN_FLOOR_Y else 0f
}

internal fun wallBaseY(wall: com.example.data.model.HouseWallSegment): Float =
    wallBaseY(wall.id, wall.floor, (wall.x0 + wall.x1) * 0.5f, (wall.z0 + wall.z1) * 0.5f)

internal fun isWallArtDecor(accessoryId: String): Boolean =
    accessoryId == "wall_art_botanical" || accessoryId == "wall_art_landscape"

internal data class WallClearSpan(val left: Float, val right: Float, val containsCenter: Boolean)
internal data class WallVerticalClearSpan(val bottom: Float, val top: Float)

/** Computes unobstructed horizontal wall spans at the given mount height band. */
internal fun wallMountClearSpan(
    wall: com.example.data.model.HouseWallSegment,
    bottom: Float,
    effH: Float,
    centerAlong: Float,
    isWallArt: Boolean,
    ignoreOpenings: Boolean = false
): WallClearSpan {
    val len = hypot(wall.x1 - wall.x0, wall.z1 - wall.z0).coerceAtLeast(0.01f)
    val edgeMargin = if (isWallArt) 0.03f else 0.04f
    val wallLeft = edgeMargin.coerceAtMost(len * 0.45f)
    val wallRight = (len - edgeMargin).coerceAtLeast(wallLeft)
    if (ignoreOpenings || wall.effectiveOpenings.isEmpty()) {
        return WallClearSpan(
            left = wallLeft,
            right = wallRight,
            containsCenter = centerAlong in (wallLeft - 0.05f)..(wallRight + 0.05f)
        )
    }
    val blocked = ArrayList<Pair<Float, Float>>()
    val geo = com.example.data.model.WallOpeningGeometry
    for (op in wall.effectiveOpenings) {
        val opDims = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = len)
        val low = if (op.kind == "door") 0f else if (isWallArt) (op.sillHeight - 0.06f).coerceAtLeast(0f) else op.sillHeight - 0.26f
        val high = if (op.kind == "door") {
            opDims.height + if (isWallArt) 0.06f else geo.CEILING_CLEARANCE
        } else {
            op.sillHeight + opDims.height + if (isWallArt) 0.06f else 0.12f
        }
        if (bottom < high && bottom + effH > low) {
            val opHalf = opDims.width * 0.5f + if (isWallArt) 0.04f else 0.16f
            val opCenter = geo.clampedCenterAlong(0f, len, op.offset, opDims.width * 0.5f)
            blocked.add((opCenter - opHalf).coerceIn(wallLeft, wallRight) to (opCenter + opHalf).coerceIn(wallLeft, wallRight))
        }
    }
    if (blocked.isEmpty()) {
        return WallClearSpan(wallLeft, wallRight, centerAlong in (wallLeft - 0.05f)..(wallRight + 0.05f))
    }
    blocked.sortBy { it.first }
    val spans = ArrayList<Pair<Float, Float>>()
    var cursor = wallLeft
    for ((bLeft, bRight) in blocked) {
        if (bLeft > cursor + 0.02f) {
            spans.add(cursor to bLeft)
        }
        cursor = max(cursor, bRight)
    }
    if (wallRight > cursor + 0.02f) {
        spans.add(cursor to wallRight)
    }
    if (spans.isEmpty()) {
        return WallClearSpan(wallLeft, wallLeft, containsCenter = false)
    }
    val containing = spans.firstOrNull { (l, r) -> centerAlong in l..r }
    if (containing != null) {
        return WallClearSpan(containing.first, containing.second, containsCenter = true)
    }
    // Check tiny boundary tolerance (within 5cm of a clear span edge, e.g. from prior framing)
    val nearSpan = spans.firstOrNull { (l, r) -> centerAlong in (l - 0.05f)..(r + 0.05f) }
    if (nearSpan != null) {
        return WallClearSpan(nearSpan.first, nearSpan.second, containsCenter = true)
    }
    val closest = spans.minBy { (l, r) ->
        when {
            centerAlong < l -> l - centerAlong
            centerAlong > r -> centerAlong - r
            else -> 0f
        }
    }
    return WallClearSpan(closest.first, closest.second, containsCenter = false)
}

/** Computes unobstructed vertical height band `[bottom, top]` for wall art without crossing openings. */
internal fun wallMountVerticalSpan(
    wall: com.example.data.model.HouseWallSegment,
    centerAlong: Float,
    effW: Float,
    isWallArt: Boolean
): WallVerticalClearSpan {
    val len = hypot(wall.x1 - wall.x0, wall.z1 - wall.z0).coerceAtLeast(0.01f)
    val geo = com.example.data.model.WallOpeningGeometry
    val minBottom = if (isWallArt) 0.16f else 0.08f
    var loY = minBottom
    var hiY = geo.MAX_OPENING_TOP_Y
    for (op in wall.effectiveOpenings) {
        val opDims = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = len)
        val opHalf = opDims.width * 0.5f + if (isWallArt) 0.04f else 0.16f
        val opCenter = geo.clampedCenterAlong(0f, len, op.offset, opDims.width * 0.5f)
        if (abs(opCenter - centerAlong) < effW * 0.5f + opHalf) {
            val opLow = if (op.kind == "door") 0f else (op.sillHeight - if (isWallArt) 0.06f else 0.26f).coerceAtLeast(0f)
            val opHigh = if (op.kind == "door") opDims.height + geo.CEILING_CLEARANCE else op.sillHeight + opDims.height + if (isWallArt) 0.06f else 0.12f
            if (opLow > loY) {
                hiY = min(hiY, opLow)
            } else {
                loY = max(loY, opHigh)
            }
        }
    }
    if (hiY < loY) hiY = loY
    return WallVerticalClearSpan(loY, hiY)
}

/** Clamp the entire model to the supporting wall, shifting into free wall span when expanding. */
internal fun clampMount(wall: com.example.data.model.HouseWallSegment, bounds: MountBounds, scale: Float,
                        offset: Float, side: Int, bottom: Float, checkOpenings: Boolean = true,
                        widthScale: Float = 1f, heightScale: Float = 1f,
                        isWallArt: Boolean = false): WallMount? {
    val len = hypot(wall.x1 - wall.x0, wall.z1 - wall.z0)
    if (!len.isFinite() || len < 0.1f) return null
    val effW = bounds.width * scale * widthScale
    val effH = (bounds.high - bounds.low) * scale * heightScale
    val edgeMargin = if (isWallArt) 0.03f else 0.04f
    val margin = (effW / 2f + edgeMargin) / len
    val maxBottom = com.example.data.model.WallOpeningGeometry.MAX_OPENING_TOP_Y - effH
    if (!margin.isFinite() || margin > .5f || maxBottom < .08f) return null

    var y = bottom.coerceIn(.08f, maxBottom)
    val span = wallMountClearSpan(
        wall = wall,
        bottom = y,
        effH = effH,
        centerAlong = offset * len,
        isWallArt = isWallArt,
        ignoreOpenings = !checkOpenings && !isWallArt
    )

    if (checkOpenings) {
        if (!span.containsCenter) return null
        val spanWidth = span.right - span.left
        if (effW > spanWidth + 1e-3f) return null
        if (!isWallArt) {
            val fixedT = offset.coerceIn(margin, 1f - margin)
            val fixedCenter = fixedT * len
            if (fixedCenter - effW * 0.5f < span.left - 1e-3f || fixedCenter + effW * 0.5f > span.right + 1e-3f) {
                return null
            }
            return WallMount(wall.id, fixedT, side, y)
        }
        val minT = ((span.left + effW * 0.5f) / len).coerceIn(margin, 1f - margin)
        val maxT = ((span.right - effW * 0.5f) / len).coerceIn(minT, 1f - margin)
        val t = offset.coerceIn(minT, maxT)
        val vSpan = wallMountVerticalSpan(wall, t * len, effW, isWallArt = true)
        if (effH > vSpan.top - vSpan.bottom + 1e-3f) return null
        y = y.coerceIn(vSpan.bottom.coerceAtMost(maxBottom), (vSpan.top - effH).coerceAtLeast(vSpan.bottom))
        return WallMount(wall.id, t, side, y)
    }

    // Rendering / fallback path: shift wall art cleanly into fitting clear span without hiding if squeezed.
    val spanWidth = span.right - span.left
    val t = if (isWallArt && span.containsCenter && effW <= spanWidth + 1e-3f) {
        val minT = ((span.left + effW * 0.5f) / len).coerceIn(margin, 1f - margin)
        val maxT = ((span.right - effW * 0.5f) / len).coerceIn(minT, 1f - margin)
        offset.coerceIn(minT, maxT)
    } else {
        offset.coerceIn(margin, 1f - margin)
    }
    return WallMount(wall.id, t, side, y)
}

internal fun attachDecor(decor: com.example.data.model.GardenDecor, wall: com.example.data.model.HouseWallSegment,
                         offset: Float, side: Int, bottom: Float, checkOpenings: Boolean = true): com.example.data.model.GardenDecor? {
    val bounds = mountBounds(decor.accessoryId) ?: return null
    val enforceOpenings = checkOpenings && decor.accessoryId != "curtain"
    val isArt = isWallArtDecor(decor.accessoryId)
    val scale = decor.scale.toFloat().coerceIn(.45f, 2f)
    val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
    val spec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
    val mount = clampMount(
        wall, bounds, scale, offset, side, bottom, enforceOpenings,
        widthScale = spec.widthScale,
        heightScale = spec.heightScale,
        isWallArt = isArt
    ) ?: return null
    val dx = wall.x1 - wall.x0; val dz = wall.z1 - wall.z0
    val len = hypot(dx, dz)
    val nx = -dz / len * side; val nz = dx / len * side
    val halfWallThickness = when {
        wall.id.startsWith("hw_mid_") -> 0.11f
        wall.id.startsWith("bw_") -> Farm3DWorld.BARN_WALL_HALF_THICKNESS
        else -> Farm3DWorld.WALL_THICKNESS / 2f
    }
    val depth = halfWallThickness + bounds.back * scale * spec.depthScale + .006f
    val x = wall.x0 + dx * mount.offset + nx * depth
    val z = wall.z0 + dz * mount.offset + nz * depth
    val yaw = Math.toDegrees(atan2(nx, nz).toDouble())
    return decor.copy(posX = Farm3DWorld.worldToNormX(x), posY = Farm3DWorld.worldToNormY(z),
        rotationDeg = yaw, wallMount = mount.encode(), zone = Farm3DWorld.zoneAtFloor(x, z, wall.floor))
        .withFloor(wall.floor)
}

internal fun findCurtainWindowOpening(
    wall: com.example.data.model.HouseWallSegment,
    offsetNorm: Float
): com.example.data.model.WallOpening? {
    val windows = wall.effectiveOpenings.filter { it.kind == "window" }
    if (windows.isEmpty()) return null
    val len = kotlin.math.hypot(wall.x1 - wall.x0, wall.z1 - wall.z0).coerceAtLeast(0.01f)
    return windows.minByOrNull { kotlin.math.abs(it.offset - offsetNorm) * len }?.takeIf { win ->
        val dims = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(win, wallLength = len)
        kotlin.math.abs(win.offset - offsetNorm) * len <= (dims.width * 0.5f + 0.55f)
    }
}

internal fun attachCurtainToWindow(
    decor: com.example.data.model.GardenDecor,
    wall: com.example.data.model.HouseWallSegment,
    window: com.example.data.model.WallOpening,
    side: Int
): com.example.data.model.GardenDecor? {
    val len = kotlin.math.hypot(wall.x1 - wall.x0, wall.z1 - wall.z0).coerceAtLeast(0.01f)
    val dims = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(window, wallLength = len)
    val curSpec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec)
    val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor("curtain")
    val nextWScale = ((dims.width + 0.24f) / cap.refWidth.coerceAtLeast(0.2f)).coerceIn(cap.minScale, cap.maxScale)
    val nextHScale = ((dims.height + 0.22f) / cap.refHeight.coerceAtLeast(0.2f)).coerceIn(cap.minScale, cap.maxScale)
    val synced = decor.copy(
        customSpec = curSpec.copy(widthScale = nextWScale, heightScale = nextHScale, floor = wall.floor).encode()
    )
    return attachDecor(synced, wall, window.offset, side, window.sillHeight, checkOpenings = false)
}

internal fun partitionOrphanCurtains(
    decorItems: List<com.example.data.model.GardenDecor>,
    walls: List<com.example.data.model.HouseWallSegment>
): Pair<List<com.example.data.model.GardenDecor>, List<com.example.data.model.GardenDecor>> {
    val kept = ArrayList<com.example.data.model.GardenDecor>(decorItems.size)
    val removed = ArrayList<com.example.data.model.GardenDecor>()
    for (d in decorItems) {
        if (d.accessoryId != "curtain") {
            kept.add(d)
            continue
        }
        val mount = WallMount.decode(d.wallMount)
        val wall = mount?.let { m -> walls.firstOrNull { it.id == m.wallId } }
        val win = if (wall != null && mount != null) findCurtainWindowOpening(wall, mount.offset) else null
        val attached = if (wall != null && mount != null && win != null) attachCurtainToWindow(d, wall, win, mount.side) else null
        if (attached != null) {
            kept.add(attached)
        } else {
            removed.add(d)
        }
    }
    return kept to removed
}

internal fun inferWallMount(decor: com.example.data.model.GardenDecor, walls: List<com.example.data.model.HouseWallSegment>): com.example.data.model.GardenDecor? {
    val bounds = mountBounds(decor.accessoryId) ?: return null
    val targetFloor = decor.floorLevel.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
    val sameFloorWalls = walls.filter { it.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) == targetFloor }
    val x=Farm3DWorld.normToWorldX(decor.posX); val z=Farm3DWorld.normToWorldZ(decor.posY)
    return sameFloorWalls.sortedBy { pointToSegmentDistance(x,z,it.x0,it.z0,it.x1,it.z1) }.firstNotNullOfOrNull { wall ->
        val dx=wall.x1-wall.x0; val dz=wall.z1-wall.z0; val lenSq=dx*dx+dz*dz
        if (lenSq < .01f || pointToSegmentDistance(x,z,wall.x0,wall.z0,wall.x1,wall.z1) > 1.5f) null
        else {
            val offset = ((x-wall.x0)*dx+(z-wall.z0)*dz)/lenSq
            val side = if ((x-wall.x0)*(-dz)+(z-wall.z0)*dx >= 0f) 1 else -1
            if (decor.accessoryId == "curtain") {
                val win = findCurtainWindowOpening(wall, offset) ?: return@firstNotNullOfOrNull null
                attachCurtainToWindow(decor, wall, win, side)
            } else {
                attachDecor(decor, wall, offset, side, bounds.low*decor.scale.toFloat())
            }
        }
    }
}

internal fun resolveWallDecor(decor: com.example.data.model.GardenDecor, walls: List<com.example.data.model.HouseWallSegment>): com.example.data.model.GardenDecor? {
    if (!isWallMountedDecor(decor.accessoryId)) return decor
    val mount = WallMount.decode(decor.wallMount) ?: return inferWallMount(decor,walls) ?: if (decor.accessoryId == "curtain") null else decor
    val wall = walls.firstOrNull { it.id == mount.wallId } ?: return null
    if (decor.accessoryId == "curtain") {
        val win = findCurtainWindowOpening(wall, mount.offset) ?: return null
        return attachCurtainToWindow(decor, wall, win, mount.side)
    }
    return attachDecor(decor,wall,mount.offset,mount.side,mount.bottom,checkOpenings=false)
}

internal data class WallPlanePoint(val offset: Float, val height: Float, val side: Int)
internal fun wallPlanePoint(ray: Ray3D, wall: com.example.data.model.HouseWallSegment): WallPlanePoint? {
    val dx=wall.x1-wall.x0; val dz=wall.z1-wall.z0; val lenSq=dx*dx+dz*dz
    if (lenSq < .01f) return null
    val n = Vec3(-dz,0f,dx)
    val denom = ray.dir.x*n.x+ray.dir.z*n.z
    if (abs(denom) < 1e-5f) return null
    val t = ((wall.x0-ray.origin.x)*n.x+(wall.z0-ray.origin.z)*n.z)/denom
    if (t < 0f) return null
    val p=ray.origin+ray.dir*t
    return WallPlanePoint(((p.x-wall.x0)*dx+(p.z-wall.z0)*dz)/lenSq,p.y-wallBaseY(wall),
        if (denom < 0f) 1 else -1)
}

internal data class LocalBox3D(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float
)

internal fun curtainDrapeLocalBoxes(
    openProgress: Float,
    widthScale: Float = 1f,
    heightScale: Float = 1f
): List<LocalBox3D> {
    val open = openProgress.coerceIn(0f, 1f)
    val totalSpan = 1.60f * widthScale
    val drapeH = 1.44f * heightScale
    val panelW = (totalSpan * 0.50f) * (1f - open * 0.62f)
    val leftX = -totalSpan * 0.5f + panelW * 0.5f
    val rightX = totalSpan * 0.5f - panelW * 0.5f
    val padX = 0.03f
    val minY = 0.96f
    val maxY = 0.98f + drapeH + 0.04f
    val minZ = 0.02f
    val maxZ = 0.14f
    return listOf(
        LocalBox3D(leftX - panelW * 0.5f - padX, minY, minZ, leftX + panelW * 0.5f + padX, maxY, maxZ),
        LocalBox3D(rightX - panelW * 0.5f - padX, minY, minZ, rightX + panelW * 0.5f + padX, maxY, maxZ)
    )
}

internal fun rotateVecY(v: Vec3, deg: Float): Vec3 {
    if (deg == 0f) return v
    val r = Math.toRadians(deg.toDouble())
    val c = cos(r).toFloat()
    val s = sin(r).toFloat()
    return Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c)
}

internal fun worldRayToLocalDecor(
    ray: Ray3D,
    wx: Float,
    fy: Float,
    wz: Float,
    rotationDeg: Float,
    scale: Float,
    flipX: Boolean
): Ray3D {
    val s = scale.coerceIn(0.45f, 2.0f)
    val translatedOrigin = Vec3(ray.origin.x - wx, ray.origin.y - fy, ray.origin.z - wz)
    val rotOrigin = rotateVecY(translatedOrigin, -rotationDeg)
    val rotDir = rotateVecY(ray.dir, -rotationDeg)
    val invX = 1f / (if (flipX) -s else s)
    val invYZ = 1f / s
    return Ray3D(
        origin = Vec3(rotOrigin.x * invX, rotOrigin.y * invYZ, rotOrigin.z * invYZ),
        dir = Vec3(rotDir.x * invX, rotDir.y * invYZ, rotDir.z * invYZ)
    )
}

internal fun worldRayToWindowLocal(
    ray: Ray3D,
    cx: Float,
    innerBaseY: Float,
    cz: Float,
    isHorizontal: Boolean
): Ray3D {
    val ox = ray.origin.x - cx
    val oy = ray.origin.y - innerBaseY
    val oz = ray.origin.z - cz
    return if (isHorizontal) {
        Ray3D(
            origin = Vec3(ox, oy, oz),
            dir = ray.dir
        )
    } else {
        // Inverse of rotateY(-90f) in Farm3DModularWindowRenderer:
        // world = (-locZ, locY, locX) => loc = (+worldZ, worldY, -worldX)
        Ray3D(
            origin = Vec3(oz, oy, -ox),
            dir = Vec3(ray.dir.z, ray.dir.y, -ray.dir.x)
        )
    }
}

internal fun shouldPreferWindowTap(
    windowHitT: Float?,
    tapResult: Farm3DHitResult?,
    tapHitT: Float?
): Boolean {
    if (windowHitT == null) return false
    if (tapResult == null || tapHitT == null) return true
    if (tapResult is Farm3DHitResult.GroundHit || tapResult is Farm3DHitResult.PlotHit) return true
    return windowHitT <= tapHitT + 0.03f
}

/**
 * Returns true while an actor is physically standing/stepping inside the doorway opening zone
 * so the door never clips them mid-pass, without triggering side doors from the hallway center.
 */
internal fun isActorInDoorThreshold(
    actorX: Float,
    actorZ: Float,
    doorCx: Float,
    doorCz: Float,
    doorWidth: Float,
    isHorizontal: Boolean,
    thresholdDepth: Float = 0.58f,
    halfWidthMargin: Float = 0.12f
): Boolean {
    val along = if (isHorizontal) abs(actorX - doorCx) else abs(actorZ - doorCz)
    val perp = if (isHorizontal) abs(actorZ - doorCz) else abs(actorX - doorCx)
    val doorHalf = (doorWidth * 0.5f).coerceAtLeast(0.25f)
    return perp < thresholdDepth && along < doorHalf + halfWidthMargin
}

/**
 * Opens a door ONLY when the actor is physically stepping through its threshold OR when their
 * active navigation path crosses through that doorway within approach range.
 * Passing down the hallway parallel to side doors leaves those doors closed.
 */
internal fun shouldDoorOpenForPath(
    actorX: Float,
    actorZ: Float,
    path: List<Farm3DWorld.Point2D>,
    doorCx: Float,
    doorCz: Float,
    doorWidth: Float,
    isHorizontal: Boolean,
    approachDist: Float = 1.9f,
    widthMargin: Float = 0.25f,
    thresholdDepth: Float = 0.58f
): Boolean {
    if (isActorInDoorThreshold(actorX, actorZ, doorCx, doorCz, doorWidth, isHorizontal, thresholdDepth)) {
        return true
    }
    if (path.isEmpty()) return false
    val doorHalf = (doorWidth * 0.5f).coerceAtLeast(0.25f)
    val maxAlong = doorHalf + widthMargin
    val doorPlane = if (isHorizontal) doorCz else doorCx
    val doorCenterAlong = if (isHorizontal) doorCx else doorCz

    var prevX = actorX
    var prevZ = actorZ
    var traveled = 0f
    val maxTravel = approachDist + 0.35f

    for (wp in path) {
        val segDx = wp.x - prevX
        val segDz = wp.z - prevZ
        val segLen = hypot(segDx, segDz)
        if (segLen > 1e-4f) {
            val p0 = if (isHorizontal) prevZ else prevX
            val p1 = if (isHorizontal) wp.z else wp.x
            val a0 = if (isHorizontal) prevX else prevZ
            val a1 = if (isHorizontal) wp.x else wp.z
            val d0 = p0 - doorPlane
            val d1 = p1 - doorPlane
            val denom = d0 - d1
            if ((d0 <= 0f && d1 >= 0f || d0 >= 0f && d1 <= 0f) && abs(denom) > 1e-5f) {
                val u = (d0 / denom).coerceIn(0f, 1f)
                val crossAlong = a0 + (a1 - a0) * u
                val crossX = prevX + segDx * u
                val crossZ = prevZ + segDz * u
                val distAlongPath = traveled + segLen * u
                val directDist = hypot(crossX - actorX, crossZ - actorZ)
                if (abs(crossAlong - doorCenterAlong) <= maxAlong &&
                    distAlongPath <= maxTravel &&
                    directDist <= approachDist
                ) {
                    return true
                }
            } else if (abs(d1) < thresholdDepth && abs(a1 - doorCenterAlong) <= maxAlong) {
                val distAlongPath = traveled + segLen
                val directDist = hypot(wp.x - actorX, wp.z - actorZ)
                if (distAlongPath <= maxTravel && directDist <= approachDist) {
                    return true
                }
            }
        }
        traveled += segLen
        if (traveled > maxTravel) break
        prevX = wp.x
        prevZ = wp.z
    }
    return false
}

/**
 * Ray-AABB intersection against the swinging retro fridge door in the fridge's local space.
 * Includes slight padding around the handle/edge so tapping the open door reliably closes it.
 */
internal fun intersectOpenFridgeDoorLocal(
    localRay: Ray3D,
    openProgress: Float,
    widthScale: Float = 1f,
    heightScale: Float = 1f,
    depthScale: Float = 1f
): Float? {
    if (openProgress <= 0.04f) return null
    val w = 0.86f * widthScale
    val h = 1.98f * heightScale
    val doorZ = -0.10f * depthScale + 0.68f * depthScale * 0.5f + 0.15f
    val doorW = (w - 0.02f).coerceAtLeast(0.42f)
    val doorH = (h - 0.08f).coerceAtLeast(0.85f)
    val openDeg = openProgress.coerceIn(0f, 1f) * 98f
    val hingeOrigin = rotateVecY(
        Vec3(localRay.origin.x + doorW * 0.5f, localRay.origin.y, localRay.origin.z - doorZ),
        openDeg
    )
    val hingeDir = rotateVecY(localRay.dir, openDeg)
    return Farm3DWorld.intersectRayAABB(
        Ray3D(hingeOrigin, hingeDir),
        -0.03f, 0.02f, -0.04f,
        doorW + 0.03f, 0.06f + doorH, 0.19f
    )
}

