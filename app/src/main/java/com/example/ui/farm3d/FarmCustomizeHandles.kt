package com.example.ui.farm3d

import com.example.data.model.CustomizeAxis
import com.example.data.model.CustomizeSession
import com.example.data.model.HouseWallSegment
import com.example.data.model.ModelCapability
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.ResolvedModelDimensions
import com.example.data.model.WallOpeningGeometry
import com.example.data.model.floorLevel
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure Kotlin 3D gizmo handle descriptors, ray-to-axis projection math, and mesh builder
 * shared by Farm3DRenderer (drawing), Farm3DView (48.dp touch capture & drag), and JVM tests.
 */
enum class CustomizeHandleKind(val axisLabel: String) {
    WIDTH_POS("Genişlik"),
    WIDTH_NEG("Genişlik"),
    DEPTH_POS("Derinlik"),
    DEPTH_NEG("Derinlik"),
    HEIGHT_POS("Yükseklik"),
    HEIGHT_NEG("Alt kenar"),
    CORNER_WH("Genişlik · Yükseklik"),
    CORNER_WD("Genişlik · Derinlik"),
    LEG_HEIGHT("Bacak Boyu"),
    UNIFORM("Orantılı Ölçek")
}

data class EdgeAutoPanStep(val panDx: Float, val panDy: Float) {
    val isActive: Boolean get() = panDx != 0f || panDy != 0f
}

object EdgeAutoPanMath {
    fun computeStep(
        screenX: Float,
        screenY: Float,
        viewportWidth: Int,
        viewportHeight: Int,
        edgeMarginPx: Float,
        maxPanPx: Float
    ): EdgeAutoPanStep {
        if (viewportWidth <= 0 || viewportHeight <= 0 || edgeMarginPx <= 0f || maxPanPx <= 0f) {
            return EdgeAutoPanStep(0f, 0f)
        }
        var panDx = 0f
        var panDy = 0f
        if (screenX < edgeMarginPx) {
            val f = ((edgeMarginPx - screenX) / edgeMarginPx).coerceIn(0f, 1f)
            panDx = maxPanPx * f
        } else if (screenX > viewportWidth - edgeMarginPx) {
            val f = ((screenX - (viewportWidth - edgeMarginPx)) / edgeMarginPx).coerceIn(0f, 1f)
            panDx = -maxPanPx * f
        }
        if (screenY < edgeMarginPx) {
            val f = ((edgeMarginPx - screenY) / edgeMarginPx).coerceIn(0f, 1f)
            panDy = maxPanPx * f
        } else if (screenY > viewportHeight - edgeMarginPx) {
            val f = ((screenY - (viewportHeight - edgeMarginPx)) / edgeMarginPx).coerceIn(0f, 1f)
            panDy = -maxPanPx * f
        }
        return EdgeAutoPanStep(panDx, panDy)
    }
}

data class CustomizeGizmoFrame(
    val centerX: Float,
    val baseY: Float,
    val centerZ: Float,
    val yawRad: Float,
    val flipX: Boolean,
    val dims: ResolvedModelDimensions,
    val cap: ModelCapability,
    val baseScale: Float,
    val maxWidthOverride: Float? = null,
    val maxHeightOverride: Float? = null,
    val windowSill: Float? = null,
    val maxWidthPosOverride: Float? = null,
    val maxWidthNegOverride: Float? = null,
    val wallMountStartOffset: Float? = null,
    val wallMountBottom: Float? = null,
    val wallMountSide: Int? = null,
    val wallId: String? = null,
    val wallX0: Float = 0f,
    val wallZ0: Float = 0f,
    val wallX1: Float = 0f,
    val wallZ1: Float = 0f,
    val wallSpanLeft: Float? = null,
    val wallSpanRight: Float? = null,
    val openingStartOffset: Float? = null,
    val openingKind: String? = null,
    val openingWallReversed: Boolean = false
) {
    fun localToWorld(lx: Float, ly: Float, lz: Float): Vec3 {
        val slx = if (flipX) -lx else lx
        val c = cos(yawRad)
        val s = sin(yawRad)
        return Vec3(
            centerX + slx * c + lz * s,
            baseY + ly,
            centerZ - slx * s + lz * c
        )
    }

    fun localDirToWorld(dx: Float, dy: Float, dz: Float): Vec3 {
        val sdx = if (flipX) -dx else dx
        val c = cos(yawRad)
        val s = sin(yawRad)
        return Vec3(
            sdx * c + dz * s,
            dy,
            -sdx * s + dz * c
        )
    }
}

data class CustomizeHandle(
    val kind: CustomizeHandleKind,
    val anchorWorld: Vec3,
    val tipWorld: Vec3,
    val primaryDirWorld: Vec3,
    val secondaryDirWorld: Vec3? = null,
    val color: Rgba
)

data class CustomizeDragDelta(
    val nextSpec: ModelCustomSpec,
    val nextScale: Double,
    val centerShiftX: Float = 0f,
    val centerShiftZ: Float = 0f,
    val nextWallMountOffset: Float? = null,
    val nextOpeningOffset: Float? = null
)

object FarmCustomizeHandles {

    private val COL_WIDTH = Rgba.fromHex(0x2ECC71)    // Emerald green
    private val COL_HEIGHT = Rgba.fromHex(0x3DA5F4)   // Sky blue
    private val COL_DEPTH = Rgba.fromHex(0xF06A5B)    // Warm coral
    private val COL_LEG = Rgba.fromHex(0xF2BE42)      // Golden yellow
    private val COL_CORNER = Rgba.fromHex(0xFAF3E0)   // Crisp cream
    private val COL_UNIFORM = Rgba.fromHex(0xE8B954)  // Warm amber
    private val COL_ACTIVE = Rgba.fromHex(0xFFFFFF)   // Pure highlight
    private val COL_FRAME = Rgba.fromHex(0xD8F2E2)

    fun buildFrameForSession(
        session: CustomizeSession,
        walls: List<HouseWallSegment>,
        hox: Float = Farm3DWorld.activeHouseOffsetX,
        hoz: Float = Farm3DWorld.activeHouseOffsetZ
    ): CustomizeGizmoFrame? = when (session) {
        is CustomizeSession.Decor -> {
            val raw = session.original.copy(
                customSpec = session.draftSpecRaw,
                scale = session.draftScale,
                posX = session.draftPosX,
                posY = session.draftPosY,
                wallMount = session.draftWallMount
            )
            val resolved = resolveWallDecor(raw, walls) ?: raw
            val wx = Farm3DWorld.normToWorldX(resolved.posX)
            val wz = Farm3DWorld.normToWorldZ(resolved.posY)
            val cap = ModelCustomizationCatalog.capabilityForDecor(resolved.accessoryId)
            val dims = ModelCustomizationCatalog.resolvedDecorDimensions(resolved)
            val mount = WallMount.decode(resolved.wallMount)
            val fy = mount?.let { m ->
                val mw = walls.firstOrNull { it.id == m.wallId }
                val base = if (mw != null) wallBaseY(mw) else wallBaseY(m.wallId, resolved.floorLevel, wx, wz)
                base + m.bottom
            } ?: Farm3DWorld.decorFloorY(resolved, hox, hoz)
            val yawRad = Math.toRadians(resolved.rotationDeg).toFloat()
            var maxW: Float? = null
            var maxWPos: Float? = null
            var maxWNeg: Float? = null
            var maxH: Float? = null
            var spanLeftVal: Float? = null
            var spanRightVal: Float? = null
            var mWall: HouseWallSegment? = null
            if (mount != null) {
                val wall = walls.firstOrNull { it.id == mount.wallId }
                if (wall != null) {
                    mWall = wall
                    val wallLen = hypot(wall.x1 - wall.x0, wall.z1 - wall.z0).coerceAtLeast(0.01f)
                    val wallTx = (wall.x1 - wall.x0) / wallLen
                    val wallTz = (wall.z1 - wall.z0) / wallLen
                    val isArt = isWallArtDecor(resolved.accessoryId)
                    val sLeft: Float
                    val sRight: Float
                    if (resolved.accessoryId == "curtain") {
                        sLeft = WallOpeningGeometry.EDGE_MARGIN_M.coerceAtMost(wallLen * 0.45f)
                        sRight = (wallLen - WallOpeningGeometry.EDGE_MARGIN_M).coerceAtLeast(sLeft)
                        maxH = (WallOpeningGeometry.MAX_OPENING_TOP_Y - mount.bottom).coerceAtLeast(0.4f)
                    } else {
                        val span = wallMountClearSpan(
                            wall = wall,
                            bottom = mount.bottom,
                            effH = dims.height,
                            centerAlong = mount.offset * wallLen,
                            isWallArt = isArt,
                            ignoreOpenings = false
                        )
                        val vSpan = wallMountVerticalSpan(
                            wall = wall,
                            centerAlong = mount.offset * wallLen,
                            effW = dims.width,
                            isWallArt = isArt
                        )
                        sLeft = span.left
                        sRight = span.right
                        maxH = (vSpan.top - vSpan.bottom).coerceAtLeast(dims.height)
                    }
                    spanLeftVal = sLeft
                    spanRightVal = sRight
                    val centerAlong = mount.offset * wallLen
                    val halfW = dims.width * 0.5f
                    val sdx = if (resolved.flipX) -1f else 1f
                    val dirPlusX = sdx * cos(yawRad)
                    val dirPlusZ = -sdx * sin(yawRad)
                    val dotWall = dirPlusX * wallTx + dirPlusZ * wallTz
                    val specEps = 0.008f
                    if (dotWall >= 0f) {
                        val fixedNeg = (centerAlong - halfW).coerceIn(sLeft, sRight)
                        val fixedPos = (centerAlong + halfW).coerceIn(sLeft, sRight)
                        maxWPos = (sRight - fixedNeg - specEps).coerceAtLeast(dims.width)
                        maxWNeg = (fixedPos - sLeft - specEps).coerceAtLeast(dims.width)
                    } else {
                        val fixedPos = (centerAlong - halfW).coerceIn(sLeft, sRight)
                        val fixedNeg = (centerAlong + halfW).coerceIn(sLeft, sRight)
                        maxWPos = (fixedNeg - sLeft - specEps).coerceAtLeast(dims.width)
                        maxWNeg = (sRight - fixedPos - specEps).coerceAtLeast(dims.width)
                    }
                    maxW = max(maxWPos, maxWNeg)
                }
            }
            CustomizeGizmoFrame(
                centerX = wx,
                baseY = fy,
                centerZ = wz,
                yawRad = yawRad,
                flipX = resolved.flipX,
                dims = dims,
                cap = cap,
                baseScale = resolved.scale.toFloat().coerceIn(0.45f, 2.0f),
                maxWidthOverride = maxW,
                maxHeightOverride = maxH,
                maxWidthPosOverride = maxWPos,
                maxWidthNegOverride = maxWNeg,
                wallMountStartOffset = mount?.offset,
                wallMountBottom = mount?.bottom,
                wallMountSide = mount?.side,
                wallId = mWall?.id,
                wallX0 = mWall?.x0 ?: 0f,
                wallZ0 = mWall?.z0 ?: 0f,
                wallX1 = mWall?.x1 ?: 0f,
                wallZ1 = mWall?.z1 ?: 0f,
                wallSpanLeft = spanLeftVal,
                wallSpanRight = spanRightVal
            )
        }
        is CustomizeSession.Opening -> {
            val wall = walls.firstOrNull { it.id == session.wallId } ?: return null
            val openings = wall.effectiveOpenings
            val exactDraftIdx = openings.indexOfFirst {
                it.kind == session.openingKind && abs(it.offset - session.draftOffset) <= 1e-3f
            }.takeIf { it >= 0 }
            val opIdx = exactDraftIdx
                ?: openings.indices.minByOrNull { abs(openings[it].offset - session.openingOffset) }
                ?: return null
            val op = openings[opIdx].copy(offset = session.draftOffset)
            val updatedOp = ModelCustomizationCatalog.applyOpeningDraft(op, session.draftSpecRaw)
            val wallBase = wallBaseY(wall)
            val placement = ModelCustomizationCatalog.resolvedOpeningPlacement(wall, updatedOp, wallBase)
            val lo = if (placement.isHorizontal) minOf(wall.x0, wall.x1) else minOf(wall.z0, wall.z1)
            val hi = lo + placement.wallLength
            val reversed = if (placement.isHorizontal) wall.x0 > wall.x1 else wall.z0 > wall.z1
            val yawRad = if (placement.isHorizontal) 0f else (Math.PI * 0.5).toFloat()
            val baseY = placement.baseY + if (op.kind == "door") 0f else placement.sillHeight
            val cap = ModelCustomizationCatalog.capabilityForOpening(op.kind, ModelCustomizationCatalog.openingStyleIdFor(updatedOp))
            val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(updatedOp, wallLength = placement.wallLength)
            var freeLeft = lo + WallOpeningGeometry.EDGE_MARGIN_M
            var freeRight = hi - WallOpeningGeometry.EDGE_MARGIN_M
            for ((otherIdx, other) in openings.withIndex()) {
                if (otherIdx == opIdx) continue
                val otherP = ModelCustomizationCatalog.resolvedOpeningPlacement(wall, other, wallBase)
                if (otherP.centerAlong < placement.centerAlong) {
                    freeLeft = max(freeLeft, otherP.centerAlong + otherP.width * 0.5f + WallOpeningGeometry.MIN_GAP_M)
                } else {
                    freeRight = min(freeRight, otherP.centerAlong - otherP.width * 0.5f - WallOpeningGeometry.MIN_GAP_M)
                }
            }
            if (freeRight < freeLeft) {
                val mid = (freeLeft + freeRight) * 0.5f
                freeLeft = mid; freeRight = mid
            }
            val axisX = if (placement.isHorizontal) 1f else 0f
            val axisZ = if (placement.isHorizontal) 0f else 1f
            val dirPlusX = cos(yawRad)
            val dirPlusZ = -sin(yawRad)
            val dotAxis = dirPlusX * axisX + dirPlusZ * axisZ
            val halfW = dims.width * 0.5f
            val specEps = 0.006f
            val minAllowedW = cap.refWidth * cap.minScale
            val maxWPos: Float
            val maxWNeg: Float
            if (dotAxis >= 0f) {
                val fixedNeg = (placement.centerAlong - halfW).coerceIn(freeLeft, freeRight)
                val fixedPos = (placement.centerAlong + halfW).coerceIn(freeLeft, freeRight)
                maxWPos = (freeRight - fixedNeg - specEps).coerceAtLeast(dims.width).coerceAtLeast(minAllowedW)
                maxWNeg = (fixedPos - freeLeft - specEps).coerceAtLeast(dims.width).coerceAtLeast(minAllowedW)
            } else {
                val fixedPos = (placement.centerAlong - halfW).coerceIn(freeLeft, freeRight)
                val fixedNeg = (placement.centerAlong + halfW).coerceIn(freeLeft, freeRight)
                maxWPos = (fixedNeg - freeLeft - specEps).coerceAtLeast(dims.width).coerceAtLeast(minAllowedW)
                maxWNeg = (freeRight - fixedPos - specEps).coerceAtLeast(dims.width).coerceAtLeast(minAllowedW)
            }
            val maxW = max(maxWPos, maxWNeg)
            val maxH = (WallOpeningGeometry.MAX_OPENING_TOP_Y - if (op.kind == "door") 0f else placement.sillHeight)
                .coerceAtLeast(cap.refHeight * cap.minScale)
            CustomizeGizmoFrame(
                centerX = placement.cx,
                baseY = baseY,
                centerZ = placement.cz,
                yawRad = yawRad,
                flipX = false,
                dims = dims,
                cap = cap,
                baseScale = 1f,
                maxWidthOverride = maxW,
                maxHeightOverride = maxH,
                windowSill = placement.sillHeight.takeIf { op.kind == "window" },
                maxWidthPosOverride = maxWPos,
                maxWidthNegOverride = maxWNeg,
                wallId = wall.id,
                wallX0 = wall.x0,
                wallZ0 = wall.z0,
                wallX1 = wall.x1,
                wallZ1 = wall.z1,
                wallSpanLeft = freeLeft - lo,
                wallSpanRight = freeRight - lo,
                openingStartOffset = updatedOp.offset,
                openingKind = op.kind,
                openingWallReversed = reversed
            )
        }
    }

    fun buildHandles(frame: CustomizeGizmoFrame): List<CustomizeHandle> {
        val hw = max(frame.dims.width * 0.5f, 0.24f)
        val hh = max(frame.dims.height, 0.12f)
        val hd = max(frame.dims.depth * 0.5f, 0.16f)
        val midY = hh * 0.5f
        val stem = 0.28f
        val axes = frame.cap.allowedAxes
        val handles = ArrayList<CustomizeHandle>(8)

        val isHorizontalRug = frame.cap.isPlanar && frame.cap.id.startsWith("rug_")
        val isVerticalPlanar = frame.cap.isPlanar && !isHorizontalRug

        if (axes == setOf(CustomizeAxis.UNIFORM_ONLY)) {
            val anchor = frame.localToWorld(hw, hh, hd)
            val dirRaw = frame.localDirToWorld(1f, 0.65f, 1f)
            val dirLen = hypot(hypot(dirRaw.x, dirRaw.y), dirRaw.z).coerceAtLeast(1e-4f)
            val dir = Vec3(dirRaw.x / dirLen, dirRaw.y / dirLen, dirRaw.z / dirLen)
            handles += CustomizeHandle(
                kind = CustomizeHandleKind.UNIFORM,
                anchorWorld = anchor,
                tipWorld = Vec3(anchor.x + dir.x * stem, anchor.y + dir.y * stem, anchor.z + dir.z * stem),
                primaryDirWorld = dir,
                color = COL_UNIFORM
            )
            return handles
        }

        if (CustomizeAxis.WIDTH in axes) {
            val yPos = if (isHorizontalRug) 0.10f else midY
            val aPos = frame.localToWorld(hw, yPos, 0f)
            val dPos = frame.localDirToWorld(1f, 0f, 0f)
            handles += CustomizeHandle(
                kind = CustomizeHandleKind.WIDTH_POS,
                anchorWorld = aPos,
                tipWorld = Vec3(aPos.x + dPos.x * stem, aPos.y, aPos.z + dPos.z * stem),
                primaryDirWorld = dPos,
                color = COL_WIDTH
            )
            val aNeg = frame.localToWorld(-hw, yPos, 0f)
            val dNeg = frame.localDirToWorld(-1f, 0f, 0f)
            handles += CustomizeHandle(
                kind = CustomizeHandleKind.WIDTH_NEG,
                anchorWorld = aNeg,
                tipWorld = Vec3(aNeg.x + dNeg.x * stem, aNeg.y, aNeg.z + dNeg.z * stem),
                primaryDirWorld = dNeg,
                color = COL_WIDTH
            )
        }

        if (CustomizeAxis.DEPTH in axes) {
            val yPos = if (isHorizontalRug) 0.10f else midY
            val aPos = frame.localToWorld(0f, yPos, hd)
            val dPos = frame.localDirToWorld(0f, 0f, 1f)
            handles += CustomizeHandle(
                kind = CustomizeHandleKind.DEPTH_POS,
                anchorWorld = aPos,
                tipWorld = Vec3(aPos.x + dPos.x * stem, aPos.y, aPos.z + dPos.z * stem),
                primaryDirWorld = dPos,
                color = COL_DEPTH
            )
            val aNeg = frame.localToWorld(0f, yPos, -hd)
            val dNeg = frame.localDirToWorld(0f, 0f, -1f)
            handles += CustomizeHandle(
                kind = CustomizeHandleKind.DEPTH_NEG,
                anchorWorld = aNeg,
                tipWorld = Vec3(aNeg.x + dNeg.x * stem, aNeg.y, aNeg.z + dNeg.z * stem),
                primaryDirWorld = dNeg,
                color = COL_DEPTH
            )
        }

        if (CustomizeAxis.HEIGHT in axes) {
            val aTop = frame.localToWorld(0f, hh, 0f)
            handles += CustomizeHandle(
                kind = CustomizeHandleKind.HEIGHT_POS,
                anchorWorld = aTop,
                tipWorld = Vec3(aTop.x, aTop.y + stem, aTop.z),
                primaryDirWorld = Vec3(0f, 1f, 0f),
                color = COL_HEIGHT
            )
        }

        if (frame.windowSill != null) {
            val bottom = frame.localToWorld(0f, 0f, 0f)
            handles += CustomizeHandle(CustomizeHandleKind.HEIGHT_NEG, bottom, Vec3(bottom.x, bottom.y - stem, bottom.z), Vec3(0f, -1f, 0f), color = COL_HEIGHT)
        }

        if (isVerticalPlanar && CustomizeAxis.WIDTH in axes && CustomizeAxis.HEIGHT in axes) {
            val aCorner = frame.localToWorld(hw, hh, hd * 0.4f)
            val dW = frame.localDirToWorld(1f, 0f, 0f)
            val dH = Vec3(0f, 1f, 0f)
            handles += CustomizeHandle(
                kind = CustomizeHandleKind.CORNER_WH,
                anchorWorld = aCorner,
                tipWorld = Vec3(aCorner.x + dW.x * 0.22f, aCorner.y + 0.22f, aCorner.z + dW.z * 0.22f),
                primaryDirWorld = dW,
                secondaryDirWorld = dH,
                color = COL_CORNER
            )
        }

        if (isHorizontalRug && CustomizeAxis.WIDTH in axes && CustomizeAxis.DEPTH in axes) {
            val aCorner = frame.localToWorld(hw, 0.10f, hd)
            val dW = frame.localDirToWorld(1f, 0f, 0f)
            val dD = frame.localDirToWorld(0f, 0f, 1f)
            handles += CustomizeHandle(
                kind = CustomizeHandleKind.CORNER_WD,
                anchorWorld = aCorner,
                tipWorld = Vec3(aCorner.x + (dW.x + dD.x) * 0.18f, aCorner.y, aCorner.z + (dW.z + dD.z) * 0.18f),
                primaryDirWorld = dW,
                secondaryDirWorld = dD,
                color = COL_CORNER
            )
        }

        if (CustomizeAxis.LEG_HEIGHT in axes) {
            val legFrac = ModelCustomizationCatalog.legHeightFraction(frame.cap.id).coerceIn(0.18f, 0.85f)
            val legY = (hh * legFrac).coerceIn(0.18f, hh * 0.82f)
            val aLeg = frame.localToWorld(hw * 0.82f, legY, hd * 0.82f)
            handles += CustomizeHandle(
                kind = CustomizeHandleKind.LEG_HEIGHT,
                anchorWorld = aLeg,
                tipWorld = Vec3(aLeg.x, aLeg.y + 0.24f, aLeg.z),
                primaryDirWorld = Vec3(0f, 1f, 0f),
                color = COL_LEG
            )
        }

        return handles
    }

    /**
     * Closest parameter t along axis line (lineOrigin + t * lineDir) to camera ray (ray.origin + s * ray.dir).
     * Returns null when ray and axis are nearly parallel.
     */
    fun closestAxisParam(ray: Ray3D, lineOrigin: Vec3, lineDir: Vec3): Float? {
        val d1x = lineDir.x; val d1y = lineDir.y; val d1z = lineDir.z
        val d2x = ray.dir.x; val d2y = ray.dir.y; val d2z = ray.dir.z
        val rx = lineOrigin.x - ray.origin.x
        val ry = lineOrigin.y - ray.origin.y
        val rz = lineOrigin.z - ray.origin.z

        val a = d1x * d1x + d1y * d1y + d1z * d1z
        val e = d2x * d2x + d2y * d2y + d2z * d2z
        val f = d2x * rx + d2y * ry + d2z * rz
        val b = d1x * d2x + d1y * d2y + d1z * d2z
        val c = d1x * rx + d1y * ry + d1z * rz
        val denom = a * e - b * b
        if (abs(denom) < 1e-4f) return null
        return (b * f - c * e) / denom
    }

    fun applyDragDelta(
        handle: CustomizeHandle,
        startParam: Float,
        currentParam: Float,
        startSecondaryParam: Float?,
        currentSecondaryParam: Float?,
        startSpec: ModelCustomSpec,
        startScale: Double,
        frame: CustomizeGizmoFrame
    ): CustomizeDragDelta {
        val cap = frame.cap
        val lo = cap.minScale
        val hi = cap.maxScale
        val rawDelta = currentParam - startParam
        val baseW = cap.refWidth * frame.baseScale
        val baseD = cap.refDepth * frame.baseScale
        val baseH = cap.refHeight * frame.baseScale

        fun maxWidthScaleFor(overrideW: Float?): Float {
            val lim = overrideW ?: frame.maxWidthOverride
            return lim?.let { (it / baseW).coerceAtLeast(lo) } ?: hi
        }
        val wHi = min(hi, maxWidthScaleFor(frame.maxWidthOverride))
        val wPosHi = min(hi, maxWidthScaleFor(frame.maxWidthPosOverride))
        val wNegHi = min(hi, maxWidthScaleFor(frame.maxWidthNegOverride))
        val maxHScale = frame.maxHeightOverride?.let { (it / baseH).coerceAtLeast(lo) } ?: hi
        val hHi = min(hi, maxHScale)

        fun buildWithShift(nextSpecRaw: ModelCustomSpec, nextScale: Double, localShiftX: Float, localShiftZ: Float): CustomizeDragDelta {
            val cleanSpec = nextSpecRaw.clampedTo(cap)
            val worldShift = if (localShiftX != 0f || localShiftZ != 0f) {
                frame.localDirToWorld(localShiftX, 0f, localShiftZ)
            } else {
                Vec3(0f, 0f, 0f)
            }
            var nextWallOff: Float? = null
            val mountStart = frame.wallMountStartOffset
            if (mountStart != null) {
                val dx = frame.wallX1 - frame.wallX0
                val dz = frame.wallZ1 - frame.wallZ0
                val wallLen = hypot(dx, dz).coerceAtLeast(0.01f)
                val wallTx = dx / wallLen
                val wallTz = dz / wallLen
                val shiftAlong = worldShift.x * wallTx + worldShift.z * wallTz
                val newW = baseW * cleanSpec.widthScale
                val sLeft = frame.wallSpanLeft ?: 0f
                val sRight = frame.wallSpanRight ?: wallLen
                val minC = minOf(sLeft + newW * 0.5f, sRight - newW * 0.5f)
                val maxC = maxOf(sLeft + newW * 0.5f, sRight - newW * 0.5f)
                val nextAlong = (mountStart * wallLen + shiftAlong).coerceIn(minC, maxC)
                nextWallOff = (nextAlong / wallLen).coerceIn(0.01f, 0.99f)
            }
            var nextOpenOff: Float? = null
            val openStart = frame.openingStartOffset
            if (openStart != null) {
                val dx = frame.wallX1 - frame.wallX0
                val dz = frame.wallZ1 - frame.wallZ0
                val isHoriz = abs(dx) >= abs(dz)
                val wallLen = hypot(dx, dz).coerceAtLeast(0.01f)
                val shiftAlong = if (isHoriz) worldShift.x else worldShift.z
                val startAlong01 = if (frame.openingWallReversed) 1f - openStart else openStart
                val startAlong = startAlong01 * wallLen
                val newW = cap.refWidth * cleanSpec.widthScale
                val sLeft = frame.wallSpanLeft ?: WallOpeningGeometry.EDGE_MARGIN_M
                val sRight = frame.wallSpanRight ?: (wallLen - WallOpeningGeometry.EDGE_MARGIN_M)
                val minC = minOf(sLeft + newW * 0.5f, sRight - newW * 0.5f)
                val maxC = maxOf(sLeft + newW * 0.5f, sRight - newW * 0.5f)
                val nextAlong = (startAlong + shiftAlong).coerceIn(minC, maxC)
                val nextAlong01 = (nextAlong / wallLen).coerceIn(0.01f, 0.99f)
                nextOpenOff = if (frame.openingWallReversed) 1f - nextAlong01 else nextAlong01
            }
            return CustomizeDragDelta(
                nextSpec = cleanSpec,
                nextScale = nextScale,
                centerShiftX = worldShift.x,
                centerShiftZ = worldShift.z,
                nextWallMountOffset = nextWallOff,
                nextOpeningOffset = nextOpenOff
            )
        }

        return when (handle.kind) {
            CustomizeHandleKind.WIDTH_POS -> {
                val nextW = (startSpec.widthScale + rawDelta / baseW).coerceIn(lo, wPosHi)
                val clamped = startSpec.copy(widthScale = nextW).clampedTo(cap)
                val dW = baseW * (clamped.widthScale - startSpec.widthScale)
                buildWithShift(clamped, startScale, dW * 0.5f, 0f)
            }
            CustomizeHandleKind.WIDTH_NEG -> {
                val nextW = (startSpec.widthScale + rawDelta / baseW).coerceIn(lo, wNegHi)
                val clamped = startSpec.copy(widthScale = nextW).clampedTo(cap)
                val dW = baseW * (clamped.widthScale - startSpec.widthScale)
                buildWithShift(clamped, startScale, -dW * 0.5f, 0f)
            }
            CustomizeHandleKind.DEPTH_POS -> {
                val nextD = (startSpec.depthScale + rawDelta / baseD).coerceIn(lo, hi)
                val clamped = startSpec.copy(depthScale = nextD).clampedTo(cap)
                val dD = baseD * (clamped.depthScale - startSpec.depthScale)
                buildWithShift(clamped, startScale, 0f, dD * 0.5f)
            }
            CustomizeHandleKind.DEPTH_NEG -> {
                val nextD = (startSpec.depthScale + rawDelta / baseD).coerceIn(lo, hi)
                val clamped = startSpec.copy(depthScale = nextD).clampedTo(cap)
                val dD = baseD * (clamped.depthScale - startSpec.depthScale)
                buildWithShift(clamped, startScale, 0f, -dD * 0.5f)
            }
            CustomizeHandleKind.HEIGHT_POS -> {
                val nextH = (startSpec.heightScale + rawDelta / baseH).coerceIn(lo, hHi)
                CustomizeDragDelta(startSpec.copy(heightScale = nextH).clampedTo(cap), startScale)
            }
            CustomizeHandleKind.HEIGHT_NEG -> {
                val initialSill = frame.windowSill ?: 0f
                val top = initialSill + frame.dims.height
                val minH = cap.refHeight * lo
                val bottom = (initialSill - rawDelta).coerceIn(0f, (top - minH).coerceAtLeast(0f))
                val nextHScale = ((top - bottom) / cap.refHeight).coerceIn(lo, hi)
                CustomizeDragDelta(startSpec.copy(heightScale = nextHScale, windowSill = bottom).clampedTo(cap), startScale)
            }
            CustomizeHandleKind.CORNER_WH -> {
                val secDelta = if (startSecondaryParam != null && currentSecondaryParam != null) currentSecondaryParam - startSecondaryParam else 0f
                val nextW = (startSpec.widthScale + rawDelta / baseW).coerceIn(lo, wPosHi)
                val nextH = (startSpec.heightScale + secDelta / baseH).coerceIn(lo, hHi)
                val clamped = startSpec.copy(widthScale = nextW, heightScale = nextH).clampedTo(cap)
                val dW = baseW * (clamped.widthScale - startSpec.widthScale)
                buildWithShift(clamped, startScale, dW * 0.5f, 0f)
            }
            CustomizeHandleKind.CORNER_WD -> {
                val secDelta = if (startSecondaryParam != null && currentSecondaryParam != null) currentSecondaryParam - startSecondaryParam else 0f
                val nextW = (startSpec.widthScale + rawDelta / baseW).coerceIn(lo, wHi)
                val nextD = (startSpec.depthScale + secDelta / baseD).coerceIn(lo, hi)
                val clamped = startSpec.copy(widthScale = nextW, depthScale = nextD).clampedTo(cap)
                val dW = baseW * (clamped.widthScale - startSpec.widthScale)
                val dD = baseD * (clamped.depthScale - startSpec.depthScale)
                buildWithShift(clamped, startScale, dW * 0.5f, dD * 0.5f)
            }
            CustomizeHandleKind.LEG_HEIGHT -> {
                val legFrac = ModelCustomizationCatalog.legHeightFraction(cap.id).coerceAtLeast(0.18f)
                val baseLeg = baseH * legFrac
                val nextL = (startSpec.legHeightScale + rawDelta / baseLeg).coerceIn(lo, hi)
                CustomizeDragDelta(startSpec.copy(legHeightScale = nextL).clampedTo(cap), startScale)
            }
            CustomizeHandleKind.UNIFORM -> {
                val baseSpan = max(max(cap.refWidth, cap.refHeight), cap.refDepth).coerceAtLeast(0.5f)
                val nextScale = (startScale + (rawDelta / baseSpan)).coerceIn(0.45, 2.0)
                CustomizeDragDelta(ModelCustomSpec.DEFAULT, nextScale)
            }
        }
    }

    /** Draws high-contrast shaded bounding frame + 3D handle stems & grab spheres. */
    fun buildGizmoMesh(
        b: Farm3DMeshBuilder,
        frame: CustomizeGizmoFrame,
        handles: List<CustomizeHandle>,
        activeKind: CustomizeHandleKind?
    ) {
        b.setMaterial(Farm3DMaterial.PLAIN)
        val hw = max(frame.dims.width * 0.5f, 0.24f)
        val hh = max(frame.dims.height, 0.12f)
        val hd = max(frame.dims.depth * 0.5f, 0.16f)
        val thick = 0.022f

        val p000 = frame.localToWorld(-hw, 0.02f, -hd)
        val p100 = frame.localToWorld(hw, 0.02f, -hd)
        val p101 = frame.localToWorld(hw, 0.02f, hd)
        val p001 = frame.localToWorld(-hw, 0.02f, hd)
        val p010 = frame.localToWorld(-hw, hh, -hd)
        val p110 = frame.localToWorld(hw, hh, -hd)
        val p111 = frame.localToWorld(hw, hh, hd)
        val p011 = frame.localToWorld(-hw, hh, hd)

        val edges = listOf(
            p000 to p100, p100 to p101, p101 to p001, p001 to p000,
            p010 to p110, p110 to p111, p111 to p011, p011 to p010,
            p000 to p010, p100 to p110, p101 to p111, p001 to p011
        )
        for ((a, c) in edges) {
            addSegmentBar(b, a, c, thick, COL_FRAME)
        }

        for (h in handles) {
            val isActive = h.kind == activeKind
            val col = if (isActive) COL_ACTIVE else h.color
            val stemRadius = if (isActive) 0.036f else 0.024f
            val knobRadius = if (isActive) 0.14f else 0.105f
            addSegmentBar(b, h.anchorWorld, h.tipWorld, stemRadius * 2f, col)
            b.addEllipsoid(
                h.tipWorld.x, h.tipWorld.y, h.tipWorld.z,
                knobRadius, knobRadius, knobRadius,
                col, stacks = 6, slices = 10, snowMask = 0f, gloss = 0.72f
            )
            // Soft outer halo ring on active handle for unmistakable drag feedback
            if (isActive) {
                b.addEllipsoid(
                    h.tipWorld.x, h.tipWorld.y, h.tipWorld.z,
                    knobRadius * 1.28f, knobRadius * 1.28f, knobRadius * 1.28f,
                    h.color.copy(a = 0.52f), stacks = 5, slices = 10, snowMask = 0f, gloss = 0.4f
                )
            }
        }
    }

    private fun addSegmentBar(b: Farm3DMeshBuilder, a: Vec3, c: Vec3, thickness: Float, color: Rgba) {
        val mx = (a.x + c.x) * 0.5f
        val my = (a.y + c.y) * 0.5f
        val mz = (a.z + c.z) * 0.5f
        val dx = c.x - a.x
        val dy = c.y - a.y
        val dz = c.z - a.z
        val len = hypot(hypot(dx, dy), dz)
        if (len < 1e-4f) return
        val nx = max(thickness, abs(dx))
        val ny = max(thickness, abs(dy))
        val nz = max(thickness, abs(dz))
        // Diagonal segments use tiny oriented beads so corners never look boxy
        if (abs(dx) > 0.04f && abs(dz) > 0.04f || abs(dx) > 0.04f && abs(dy) > 0.04f || abs(dy) > 0.04f && abs(dz) > 0.04f) {
            val steps = (len / 0.09f).toInt().coerceIn(2, 12)
            val r = thickness * 0.55f
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                b.addEllipsoid(
                    a.x + dx * t, a.y + dy * t, a.z + dz * t,
                    r, r, r, color, stacks = 5, slices = 8, snowMask = 0f, gloss = 0.45f
                )
            }
        } else {
            b.addBoxFromBase(mx, my - ny * 0.5f, mz, nx, ny, nz, color, snowMask = 0f, gloss = 0.45f)
        }
    }
}
