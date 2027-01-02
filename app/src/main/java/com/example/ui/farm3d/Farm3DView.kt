package com.example.ui.farm3d

import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.BuildToolMode
import com.example.data.model.CameraPoseSnapshot
import com.example.data.model.CustomizeFraming
import com.example.data.model.GardenDecor
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import kotlin.math.round

/**
 * Jetpack Compose wrapper around our native OpenGL ES 2.0 3D world surface.
 * Features:
 * - Safe EGLConfigChooser with fallback for broad Android GPU compatibility
 * - Smart 30/60 FPS pacing (60 FPS on interaction/walk/camera glide, 30 FPS idle)
 * - Drag-to-build wall/door/window preview with red-warning obstacle validation
 * - Drag-and-drop decor move mode, pinch zoom, smooth parallel pan
 * - Live 3D->screen anchor projection for floating contextual bubbles
 */
@Composable
fun Farm3DWorldView(
    sceneState: Farm3DSceneState,
    cameraFocus: Triple<Float, Float, Float>?,
    cameraFocusTick: Int,
    onSingleTap: (Farm3DHitResult) -> Unit,
    onLongPress: (Farm3DHitResult) -> Unit,
    onAvatarWalked: (wx: Float, wz: Float, facingLeft: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEditMode: Boolean = false,
    isBuildMode: Boolean = false,
    selectedOpeningWallId: String? = null,
    buildToolMode: BuildToolMode = BuildToolMode.NONE,
    onDragDecorStart: (GardenDecor) -> Unit = {},
    onDragDecorMove: (wx: Float, wz: Float, zone: String) -> Unit = { _, _, _ -> },
    onDragDecorEnd: () -> Unit = {},
    onDragDecorCancel: () -> Unit = {},
    onDragMountedDecor: (String, Float, Int, Float) -> Unit = { _, _, _, _ -> },
    onDragOpeningCommit: (String, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    onDragOpeningPreview: (String?, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    isWallDecorPlacement: Boolean = false,
    onWallDecorTap: (String, Float, Int, Float) -> Unit = { _, _, _, _ -> },
    onWallDragUpdate: (x0: Float, z0: Float, x1: Float, z1: Float, active: Boolean) -> Unit = { _, _, _, _, _ -> },
    onWallDragCommit: (x0: Float, z0: Float, x1: Float, z1: Float) -> Unit = { _, _, _, _ -> },
    onFloorPaintTap: (cellX: Float, cellZ: Float) -> Unit = { _, _ -> },
    onSecondFloorTap: (wx: Float, wz: Float) -> Unit = { _, _ -> },
    onRoofTap: (wx: Float, wz: Float) -> Unit = { _, _ -> },
    onDemolishWallTap: (wallId: String) -> Unit = {},
    onDemolishFloorOrRoofTap: (floorCell: Pair<Int, Int>?, roofId: String?) -> Unit = { _, _ -> },
    onEditWallOpeningTap: (wallId: String) -> Unit = {},
    onAddWallOpeningAtTap: (wallId: String, tNorm: Float, kind: String) -> Unit = { _, _, _ -> },
    onPaintWallTap: (wallId: String) -> Unit = {},
    onWindowOpeningTap: (wallId: String, windowIndex: Int, groupIndex: Int) -> Unit = { _, _, _ -> },
    onBuildingStructureTap: (buildingKey: String) -> Unit = {},
    onLongPressStructure: (
        buildingKey: String?,
        wallHit: Farm3DRenderer.WallHitInfo?,
        roof: com.example.data.model.CustomRoofSpec?,
        floorCell: Pair<Int, Int>?
    ) -> Unit = { _, _, _, _ -> },
    onTransferOpeningToWallTap: (sourceWallId: String, targetWallId: String, targetOffset: Float) -> Unit = { _, _, _ -> },
    onAnchorProjected: (xNorm: Float, yNorm: Float, visible: Boolean) -> Unit = { _, _, _ -> },
    onStoveReadyProjected: (xNorm: Float, yNorm: Float, visible: Boolean) -> Unit = { _, _, _ -> },
    onWheelbarrowPose: (Float, Float, Float) -> Unit = { _, _, _ -> },
    cameraYaw: Float = 0f,
    onAudioFrame: (FarmAudioFrame) -> Unit = {},
    onAudioCue: (String, Float) -> Unit = { _, _ -> },
    onThunderStrike: (String) -> Unit = {},
    onPetAteCrop: (petId: String, petName: String, slotIndex: Int) -> Unit = { _, _, _ -> },
    onCameraYawChanged: (Float) -> Unit = {},
    isCustomizeMode: Boolean = false,
    customizeFraming: CustomizeFraming? = null,
    customizeTick: Int = 0,
    customizeRestorePose: CameraPoseSnapshot? = null,
    customizeRestoreTick: Int = 0,
    customizeDraftSpecRaw: String = "",
    customizeDraftScale: Double = 1.0,
    onCustomizeDraftChanged: (
        specRaw: String,
        scale: Double,
        nextPosX: Double?,
        nextPosY: Double?,
        nextWallMountOffset: Float?,
        nextOpeningOffset: Float?
    ) -> Unit = { _, _, _, _, _, _ -> },
    onCustomizeActiveAxisChanged: (String?) -> Unit = {},
    onCapturePoseReady: ((() -> CameraPoseSnapshot) -> Unit)? = null,
    onRenderStatsReady: ((() -> Farm3DRenderStats) -> Unit)? = null,
    onSelfFloorChanged: (Int) -> Unit = {},
    isWallAddEnabled: Boolean = true,
    onWallHandleExtend: (wallId: String, end: String, deltaAlongAxis: Float) -> Unit = { _, _, _ -> },
    onWallHandleHeight: (wallId: String, deltaY: Float) -> Unit = { _, _ -> },
    onRoofEdgeDragCommit: (edge: FarmRoofPolygon.RoofContourEdge, deltaM: Float) -> Unit = { _, _ -> },
    onSelectRoomTap: (wallId: String) -> Unit = {},
    isNatureTexturePaint: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentOnSingleTap by rememberUpdatedState(onSingleTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnAvatarWalked by rememberUpdatedState(onAvatarWalked)
    val currentIsEditMode by rememberUpdatedState(isEditMode)
    val currentIsBuildMode by rememberUpdatedState(isBuildMode)
    val currentSelectedOpeningWallId by rememberUpdatedState(selectedOpeningWallId)
    val currentBuildToolMode by rememberUpdatedState(buildToolMode)
    val currentOnDragStart by rememberUpdatedState(onDragDecorStart)
    val currentOnDragMove by rememberUpdatedState(onDragDecorMove)
    val currentOnDragEnd by rememberUpdatedState(onDragDecorEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragDecorCancel)
    val currentOnDragMounted by rememberUpdatedState(onDragMountedDecor)
    val currentOnOpeningCommit by rememberUpdatedState(onDragOpeningCommit)
    val currentOnOpeningPreview by rememberUpdatedState(onDragOpeningPreview)
    val currentWallDecorPlacement by rememberUpdatedState(isWallDecorPlacement)
    val currentOnWallDecorTap by rememberUpdatedState(onWallDecorTap)
    val currentOnWallDragUpdate by rememberUpdatedState(onWallDragUpdate)
    val currentOnWallDragCommit by rememberUpdatedState(onWallDragCommit)
    val currentOnFloorPaintTap by rememberUpdatedState(onFloorPaintTap)
    val currentOnRoofTap by rememberUpdatedState(onRoofTap)
    val currentOnDemolishWallTap by rememberUpdatedState(onDemolishWallTap)
    val currentOnDemolishFloorOrRoofTap by rememberUpdatedState(onDemolishFloorOrRoofTap)
    val currentOnEditWallOpeningTap by rememberUpdatedState(onEditWallOpeningTap)
    val currentOnAddWallOpeningAtTap by rememberUpdatedState(onAddWallOpeningAtTap)
    val currentOnPaintWallTap by rememberUpdatedState(onPaintWallTap)
    val currentOnWindowOpeningTap by rememberUpdatedState(onWindowOpeningTap)
    val currentOnBuildingStructureTap by rememberUpdatedState(onBuildingStructureTap)
    val currentOnLongPressStructure by rememberUpdatedState(onLongPressStructure)
    val currentOnTransferOpeningToWallTap by rememberUpdatedState(onTransferOpeningToWallTap)
    val currentOnAnchorProjected by rememberUpdatedState(onAnchorProjected)
    val currentOnStoveReadyProjected by rememberUpdatedState(onStoveReadyProjected)
    val currentOnWheelbarrowPose by rememberUpdatedState(onWheelbarrowPose)
    val currentOnAudioFrame by rememberUpdatedState(onAudioFrame)
    val currentOnAudioCue by rememberUpdatedState(onAudioCue)
    val currentOnThunderStrike by rememberUpdatedState(onThunderStrike)
    val currentOnPetAteCrop by rememberUpdatedState(onPetAteCrop)
    val currentOnCameraYawChanged by rememberUpdatedState(onCameraYawChanged)
    val currentIsCustomizeMode by rememberUpdatedState(isCustomizeMode)
    val currentCustomizeDraftSpecRaw by rememberUpdatedState(customizeDraftSpecRaw)
    val currentCustomizeDraftScale by rememberUpdatedState(customizeDraftScale)
    val currentOnCustomizeDraftChanged by rememberUpdatedState(onCustomizeDraftChanged)
    val currentOnCustomizeAxisChanged by rememberUpdatedState(onCustomizeActiveAxisChanged)
    val currentOnSecondFloorTap by rememberUpdatedState(onSecondFloorTap)
    val currentOnSelfFloorChanged by rememberUpdatedState(onSelfFloorChanged)
    val currentIsWallAddEnabled by rememberUpdatedState(isWallAddEnabled)
    val currentOnWallHandleExtend by rememberUpdatedState(onWallHandleExtend)
    val currentOnWallHandleHeight by rememberUpdatedState(onWallHandleHeight)
    val currentOnRoofEdgeDragCommit by rememberUpdatedState(onRoofEdgeDragCommit)
    val currentOnSelectRoomTap by rememberUpdatedState(onSelectRoomTap)
    val currentIsNatureTexturePaint by rememberUpdatedState(isNatureTexturePaint)
    val gestureRotating = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val renderer = remember {
        Farm3DRenderer(
            onWorldPositionChanged = { wx, wz, left -> currentOnAvatarWalked(wx, wz, left) },
            onAnchorProjected = { xn, yn, vis ->
                mainHandler.post { currentOnAnchorProjected(xn, yn, vis) }
            },
            onStoveReadyProjected = { xn, yn, vis ->
                mainHandler.post { currentOnStoveReadyProjected(xn, yn, vis) }
            },
            onWheelbarrowPose = { x, z, yaw -> currentOnWheelbarrowPose(x, z, yaw) },
            onAudioFrame = { currentOnAudioFrame(it) },
            onAudioCue = { key, volume -> currentOnAudioCue(key,volume) },
            onThunderStrike = { weatherId -> currentOnThunderStrike(weatherId) },
            onPetAteCrop = { petId, petName, slot ->
                mainHandler.post { currentOnPetAteCrop(petId, petName, slot) }
            },
            textureAssets = context.applicationContext.assets
        ).also { r ->
            r.onSelfFloorChanged = { fl -> mainHandler.post { currentOnSelfFloorChanged(fl) } }
        }
    }

    LaunchedEffect(sceneState) {
        renderer.state = sceneState
        renderer.boostFps(1.8f)
    }

    LaunchedEffect(cameraYaw) {
        if (!gestureRotating.get() && kotlin.math.abs(shortestAngleDeltaDeg(renderer.getCameraYaw(), cameraYaw)) > 0.5f) {
            renderer.setCameraYaw(cameraYaw)
        }
    }

    LaunchedEffect(renderer) {
        onCapturePoseReady?.invoke { renderer.captureCameraState() }
        onRenderStatsReady?.invoke { renderer.renderStats() }
    }

    LaunchedEffect(cameraFocusTick) {
        if (cameraFocus != null && !currentIsCustomizeMode) {
            renderer.focusCamera(cameraFocus.first, cameraFocus.second, cameraFocus.third)
            renderer.boostFps(1.6f)
        }
    }

    LaunchedEffect(customizeTick) {
        if (customizeTick > 0 && customizeFraming != null) {
            renderer.enterCustomizeCamera(customizeFraming)
            renderer.boostFps(2.2f)
        }
    }

    LaunchedEffect(customizeFraming, currentIsCustomizeMode) {
        if (currentIsCustomizeMode && customizeFraming != null) {
            renderer.updateCustomizeFraming(customizeFraming)
        }
    }

    LaunchedEffect(customizeRestoreTick) {
        if (customizeRestoreTick > 0 && customizeRestorePose != null) {
            renderer.restoreCameraState(customizeRestorePose)
            renderer.boostFps(2.2f)
        }
    }

    fun snapGrid(v: Float): Float = round(v * 2f) * 0.5f

    val glView = remember {
        object : GLSurfaceView(context) {
            private var isScaling = false
            private var isTwoFingerRotating = false
            private var rotatePointerId0 = MotionEvent.INVALID_POINTER_ID
            private var rotatePointerId1 = MotionEvent.INVALID_POINTER_ID
            private var lastTwoFingerAngleDeg = Float.NaN
            private var lastYawEmitMs = 0L
            private var customizeOrbitEligible = false
            private var isCustomizeOrbiting = false
            private var orbitStartX = 0f
            private var orbitLastX = 0f
            private val orbitSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

            private fun emitCameraYaw(yaw: Float, force: Boolean = false) {
                val nowMs = System.currentTimeMillis()
                if (force || nowMs - lastYawEmitMs >= 60L) {
                    lastYawEmitMs = nowMs
                    currentOnCameraYawChanged(yaw)
                }
            }

            private fun finishCustomizeOrbit() {
                customizeOrbitEligible = false
                if (isCustomizeOrbiting) {
                    isCustomizeOrbiting = false
                    emitCameraYaw(renderer.getCameraYaw(), force = true)
                    gestureRotating.set(false)
                }
            }
            private var isDraggingDecor = false
            private var mountedDrag: WallMount? = null
            private var mountedStart: WallPlanePoint? = null
            private var openingDrag: Farm3DRenderer.WallHitInfo? = null
            private var openingStart: WallPlanePoint? = null
            private var activeHandle: CustomizeHandle? = null
            private var handleStartFrame: CustomizeGizmoFrame? = null
            private var handleStartSpec: com.example.data.model.ModelCustomSpec = com.example.data.model.ModelCustomSpec.DEFAULT
            private var handleStartScale: Double = 1.0
            private var handleStartParam: Float = 0f
            private var handleStartSecondaryParam: Float? = null
            private var activeWallHandle: Farm3DRenderer.WallEditHandle? = null
            private var wallHandleStartParam: Float = 0f
            private var wallHandleLastParam: Float = 0f
            private var activeRoofHandle: FarmRoofPolygon.RoofEdgeArrowHandle? = null
            private var roofHandleStartParam: Float = 0f
            private var roofHandleLastParam: Float = 0f
            private val handleCaptureRadiusPx = 48f * resources.displayMetrics.density

            private fun startOpeningDrag(hit: Farm3DRenderer.WallHitInfo, x: Float, y: Float) {
                openingStart = renderer.dragWallPoint(hit.wall.id,x,y)
                openingDrag = hit.takeIf { openingStart != null }
            }

            private fun dragDecorAt(x: Float, y: Float) {
                val mount = mountedDrag
                if (mount != null) {
                    val start = mountedStart ?: return
                    val point = renderer.dragWallPoint(mount.wallId,x,y) ?: return
                    currentOnDragMounted(mount.wallId,mount.offset+point.offset-start.offset,mount.side,mount.bottom+point.height-start.height)
                } else {
                    renderer.rayCastGroundOnly(x,y)?.let { currentOnDragMove(it.worldX,it.worldZ,it.zone) }
                }
            }
            private fun updateWallDragAt(x: Float, y: Float) {
                val gHit = renderer.rayCastGroundOnly(x, y) ?: return
                val rawX = snapGrid(gHit.worldX)
                val rawZ = snapGrid(gHit.worldZ)
                if (kotlin.math.abs(rawX - wallStartX) >= kotlin.math.abs(rawZ - wallStartZ)) {
                    wallEndX = rawX
                    wallEndZ = wallStartZ
                } else {
                    wallEndX = wallStartX
                    wallEndZ = rawZ
                }
                post { currentOnWallDragUpdate(wallStartX, wallStartZ, wallEndX, wallEndZ, true) }
            }

            private fun updateWallHandleAt(x: Float, y: Float) {
                val wh = activeWallHandle ?: return
                val ray = renderer.screenRay(x, y) ?: return
                val tCur = FarmCustomizeHandles.closestAxisParam(ray, wh.anchorWorld, wh.dirWorld) ?: return
                wallHandleLastParam = tCur
                renderer.setActiveWallEditHandle(wh.kind, tCur - wallHandleStartParam)
            }

            private fun updateRoofHandleAt(x: Float, y: Float) {
                val rh = activeRoofHandle ?: return
                val ray = renderer.screenRay(x, y) ?: return
                val tCur = FarmCustomizeHandles.closestAxisParam(ray, rh.anchorWorld, rh.dirWorld) ?: return
                roofHandleLastParam = tCur
                renderer.setActiveRoofEdgeHandle(rh.edgeIndex, tCur - roofHandleStartParam)
                renderer.boostFps(1.4f)
            }

            private var downOnSelectedDecor = false
            private var isDraggingWall = false
            private var wallStartX = 0f
            private var wallStartZ = 0f
            private var wallEndX = 0f
            private var wallEndZ = 0f
            private var lastDragScreenX = 0f
            private var lastDragScreenY = 0f
            private var edgeAutoPanRunning = false
            private val edgeMarginPx = 62f * resources.displayMetrics.density
            private val maxEdgePanPx = 14f * resources.displayMetrics.density / 2.2f

            private fun supportsEdgeAutoPan(): Boolean {
                val wh = activeWallHandle
                val wallHandlePan = wh != null && wh.kind != Farm3DRenderer.WallEditHandleKind.HEIGHT
                return isDraggingDecor || isDraggingWall || wallHandlePan
            }

            private val edgeAutoPanRunnable: Runnable = object : Runnable {
                override fun run() {
                    if (!supportsEdgeAutoPan() || isScaling || isTwoFingerRotating || width <= 0 || height <= 0) {
                        edgeAutoPanRunning = false
                        return
                    }
                    val step = EdgeAutoPanMath.computeStep(
                        screenX = lastDragScreenX,
                        screenY = lastDragScreenY,
                        viewportWidth = width,
                        viewportHeight = height,
                        edgeMarginPx = edgeMarginPx,
                        maxPanPx = maxEdgePanPx
                    )
                    if (step.isActive) {
                        renderer.panByScreenPixels(step.panDx, step.panDy)
                        renderer.boostFps(1.0f)
                        when {
                            isDraggingDecor -> dragDecorAt(lastDragScreenX, lastDragScreenY)
                            isDraggingWall -> updateWallDragAt(lastDragScreenX, lastDragScreenY)
                            activeWallHandle != null -> updateWallHandleAt(lastDragScreenX, lastDragScreenY)
                        }
                    }
                    postDelayed(this, 16L)
                }
            }

            private fun startEdgeAutoPan() {
                if (!edgeAutoPanRunning && supportsEdgeAutoPan()) {
                    edgeAutoPanRunning = true
                    postDelayed(edgeAutoPanRunnable, 16L)
                }
            }

            private fun stopEdgeAutoPan() {
                edgeAutoPanRunning = false
                removeCallbacks(edgeAutoPanRunnable)
            }

            private val scaleDetector = ScaleGestureDetector(
                context,
                object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                        isScaling = true
                        renderer.boostFps(1.5f)
                        return true
                    }

                    override fun onScale(detector: ScaleGestureDetector): Boolean {
                        if (!isDraggingDecor && !isDraggingWall) {
                            renderer.zoomByFactor(detector.scaleFactor)
                        }
                        return true
                    }

                    override fun onScaleEnd(detector: ScaleGestureDetector) {
                        isScaling = false
                    }
                }
            )

            private val gestureDetector = GestureDetector(
                context,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onDown(e: MotionEvent): Boolean {
                        renderer.boostFps(1.8f)
                        downOnSelectedDecor = false
                        isDraggingWall = false
                        if (currentIsCustomizeMode) return true
                        val tool = currentBuildToolMode
                        if (tool.isWallTool && currentIsWallAddEnabled && activeWallHandle == null) {
                            val gHit = renderer.rayCastGroundOnly(e.x, e.y)
                            if (gHit != null) {
                                wallStartX = snapGrid(gHit.worldX)
                                wallStartZ = snapGrid(gHit.worldZ)
                                wallEndX = wallStartX
                                wallEndZ = wallStartZ
                                isDraggingWall = true
                                lastDragScreenX = e.x
                                lastDragScreenY = e.y
                                startEdgeAutoPan()
                                post { currentOnWallDragUpdate(wallStartX, wallStartZ, wallEndX, wallEndZ, true) }
                            }
                            return true
                        }
                        // Decor dragging is strictly press-and-hold inside Edit Mode (never on casual tap/down).
                        return true
                    }

                    override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                        if (currentIsCustomizeMode) return true
                        renderer.boostFps(2.2f)
                        val tool = currentBuildToolMode
                        if (tool == BuildToolMode.FLOOR || currentIsNatureTexturePaint) {
                            val gHit = renderer.rayCastGroundOnly(e.x, e.y)
                            if (gHit != null) {
                                post { currentOnFloorPaintTap(gHit.worldX, gHit.worldZ) }
                            }
                            return true
                        }
                        if (tool == BuildToolMode.SECOND_FLOOR) {
                            val gHit = renderer.rayCastGroundOnly(e.x, e.y)
                            if (gHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnSecondFloorTap(gHit.worldX, gHit.worldZ) }
                            }
                            return true
                        }
                        if (tool == BuildToolMode.ROOF || tool == BuildToolMode.HIP_ROOF || tool == BuildToolMode.FLAT_ROOF) {
                            val roof = renderer.rayCastCustomRoof(e.x, e.y, includeHidden = true)
                            val gHit = renderer.rayCastGroundOnly(e.x, e.y)
                            if (roof != null) {
                                post { currentOnRoofTap((roof.minX+roof.maxX)/2f, (roof.minZ+roof.maxZ)/2f) }
                            } else if (gHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnRoofTap(gHit.worldX, gHit.worldZ) }
                            }
                            return true
                        }
                        if (tool == BuildToolMode.REMOVE_ROOF) {
                            renderer.rayCastCustomRoof(e.x, e.y, includeHidden = true)?.let { roof ->
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnLongPressStructure(null, null, roof, null) }
                            }
                            return true
                        }
                        if (tool == BuildToolMode.REMOVE_FLOOR) {
                            renderer.rayCastFloorCell(e.x, e.y)?.let { cell ->
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnLongPressStructure(null, null, null, cell) }
                            }
                            return true
                        }
                        if (tool == BuildToolMode.DEMOLISH) {
                            val opening = renderer.rayCastOpeningHit(e.x, e.y, includeCutaway = true)
                            if (opening != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnLongPressStructure(null, opening, null, null) }
                                return true
                            }
                            val roofHit = renderer.rayCastCustomRoof(e.x, e.y)
                            if (roofHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnLongPressStructure(null, null, roofHit, null) }
                                return true
                            }
                            val wall = renderer.rayCastWallHit(e.x, e.y)
                            if (wall != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnLongPressStructure(null, wall, null, null) }
                                return true
                            }
                            val floorCell = renderer.rayCastFloorCell(e.x, e.y)
                            if (floorCell != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnLongPressStructure(null, null, null, floorCell) }
                            }
                            return true
                        }
                        if (tool == BuildToolMode.EDIT_OPENING) {
                            val opHit = renderer.rayCastOpeningHit(e.x, e.y, includeCutaway = true)
                            if (opHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnLongPressStructure(null, opHit, null, null) }
                            }
                            return true
                        }
                        if (tool == BuildToolMode.ADD_DOOR || tool == BuildToolMode.ADD_WINDOW) {
                            val wallHit = renderer.rayCastWallHit(e.x, e.y)
                            if (wallHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                val kind = if (tool == BuildToolMode.ADD_DOOR) "door" else "window"
                                post { currentOnAddWallOpeningAtTap(wallHit.wall.id, wallHit.hitTNorm, kind) }
                            }
                            return true
                        }
                        if (tool == BuildToolMode.PAINT_WALL) {
                            val wallHit = renderer.rayCastWallHit(e.x, e.y)
                            if (wallHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnPaintWallTap(wallHit.wall.id) }
                            }
                            return true
                        }
                        if (tool == BuildToolMode.SELECT_ROOM) {
                            val wallHit = renderer.rayCastWallHit(e.x, e.y)
                            if (wallHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnSelectRoomTap(wallHit.wall.id) }
                                return true
                            }
                            return true
                        }
                        if (tool == BuildToolMode.MOVE_BUILDING || tool == BuildToolMode.SELECT_BUILDING) {
                            val bKey = renderer.rayCastBuildingStructure(e.x, e.y)
                            if (bKey != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnBuildingStructureTap(bKey) }
                                return true
                            }
                        }
                        val selOpeningId = currentSelectedOpeningWallId
                        if (currentIsEditMode && selOpeningId != null && tool == BuildToolMode.NONE) {
                            val wallHit = renderer.rayCastWallHit(e.x, e.y)
                            if (wallHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                post { currentOnTransferOpeningToWallTap(selOpeningId, wallHit.wall.id, wallHit.hitTNorm) }
                                return true
                            }
                        }
                        if (currentWallDecorPlacement) {
                            val wall = renderer.rayCastWallHit(e.x, e.y, includeBarnWalls = true)
                            val point = wall?.let { renderer.dragWallPoint(it.wall.id,e.x,e.y) }
                            if (wall != null && point != null) {
                                post { currentOnWallDecorTap(wall.wall.id,point.offset,point.side,point.height) }
                            } else {
                                renderer.rayCastGroundOnly(e.x,e.y)?.let { hit -> post { currentOnSingleTap(hit) } }
                            }
                            return true
                        }
                        val tapResult = renderer.rayCastTapWithDistance(e.x, e.y)
                        val hit = tapResult?.first
                        if (!currentIsEditMode && !currentIsBuildMode && tool == BuildToolMode.NONE) {
                            val winHit = renderer.rayCastWindowTapHit(e.x, e.y)
                            if (winHit != null && shouldPreferWindowTap(winHit.hitT, hit, tapResult?.second)) {
                                if (winHit.groupIndex >= 0) {
                                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    post { currentOnWindowOpeningTap(winHit.wall.id, winHit.windowIndex, winHit.groupIndex) }
                                }
                                return true
                            }
                        }
                        if (hit != null) {
                            post { currentOnSingleTap(hit) }
                        }
                        return true
                    }

                    override fun onLongPress(e: MotionEvent) {
                        if (currentIsCustomizeMode) return
                        val tool = currentBuildToolMode
                        if (tool.isWallTool) {
                            if (!currentIsWallAddEnabled) {
                                val wallHit = renderer.rayCastWallHit(e.x, e.y)
                                if (wallHit != null) {
                                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    post { currentOnLongPressStructure(null, wallHit, null, null) }
                                }
                            }
                            return
                        }
                        renderer.boostFps(2.0f)
                        if (currentIsBuildMode) {
                            if (tool == BuildToolMode.EDIT_OPENING) {
                                val opHit = renderer.rayCastOpeningHit(e.x, e.y, includeCutaway = true)
                                if (opHit != null) {
                                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    startOpeningDrag(opHit,e.x,e.y)
                                    post { currentOnLongPressStructure(null, opHit, null, null) }
                                }
                                return
                            }
                            val roof = if (tool in listOf(BuildToolMode.ROOF, BuildToolMode.HIP_ROOF, BuildToolMode.FLAT_ROOF, BuildToolMode.REMOVE_ROOF, BuildToolMode.DEMOLISH)) renderer.rayCastCustomRoof(e.x, e.y, includeHidden = tool != BuildToolMode.DEMOLISH) else null
                            val wallHit = if (tool == BuildToolMode.DEMOLISH) {
                                renderer.rayCastOpeningHit(e.x, e.y, includeCutaway = true) ?: renderer.rayCastWallHit(e.x, e.y)
                            } else null
                            val bKey = if (tool == BuildToolMode.MOVE_BUILDING || tool == BuildToolMode.SELECT_BUILDING) renderer.rayCastBuildingStructure(e.x, e.y) else null
                            val floorCell = if (tool in listOf(BuildToolMode.FLOOR, BuildToolMode.REMOVE_FLOOR, BuildToolMode.DEMOLISH)) renderer.rayCastFloorCell(e.x, e.y) else null
                            if (roof != null || wallHit != null || bKey != null || floorCell != null) {
                                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                post {
                                    if (tool == BuildToolMode.DEMOLISH && wallHit?.isOpening == true)
                                        currentOnLongPressStructure(null, wallHit, null, null)
                                    else currentOnLongPressStructure(bKey, wallHit, roof, floorCell)
                                }
                            }
                            return
                        }
                        if (currentIsEditMode) {
                            val decorHit = renderer.rayCastDecorOnly(e.x, e.y)
                            if (decorHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                mountedDrag = renderer.resolvedWallMount(decorHit.decor)
                                mountedStart = mountedDrag?.let { renderer.dragWallPoint(it.wallId,e.x,e.y) }
                                isDraggingDecor = true
                                lastDragScreenX = e.x
                                lastDragScreenY = e.y
                                startEdgeAutoPan()
                                post {
                                    currentOnLongPress(decorHit)
                                    currentOnDragStart(decorHit.decor)
                                }
                                return
                            }
                            val opHit = renderer.rayCastOpeningHit(e.x, e.y, includeCutaway = true)
                            if (opHit != null) {
                                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                startOpeningDrag(opHit,e.x,e.y)
                                    post { currentOnLongPressStructure(null, opHit, null, null) }
                                return
                            }
                        }
                        // Outside Edit Mode and Build Mode, never start decor dragging on long-press!
                        if (tool != BuildToolMode.NONE) return
                        val hit = renderer.rayCastTap(e.x, e.y)
                        if (hit != null && hit !is Farm3DHitResult.DecorHit) {
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            post { currentOnLongPress(hit) }
                        }
                    }

                    override fun onScroll(
                        e1: MotionEvent?,
                        e2: MotionEvent,
                        distanceX: Float,
                        distanceY: Float
                    ): Boolean {
                        if (currentIsCustomizeMode || activeWallHandle != null || activeRoofHandle != null || openingDrag != null || isDraggingDecor || isScaling || isDraggingWall || isTwoFingerRotating || e2.pointerCount > 1) return true
                        renderer.panByScreenPixels(-distanceX, -distanceY)
                        renderer.boostFps(1.6f)
                        return true
                    }
                }
            )

            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (event.pointerCount > 1) {
                    finishCustomizeOrbit()
                    if (activeWallHandle != null) {
                        activeWallHandle = null
                        stopEdgeAutoPan()
                        renderer.setActiveWallEditHandle(null)
                    }
                    if (activeRoofHandle != null) {
                        activeRoofHandle = null
                        renderer.setActiveRoofEdgeHandle(null, 0f)
                    }
                    if (activeHandle != null) {
                        activeHandle = null
                        handleStartFrame = null
                        renderer.setActiveCustomizeHandle(null)
                        post { currentOnCustomizeAxisChanged(null) }
                    }
                    openingDrag = null; openingStart = null
                    currentOnOpeningPreview(null,0f,0f,0f)
                    if (isDraggingDecor) {
                        isDraggingDecor = false
                        downOnSelectedDecor = false
                        stopEdgeAutoPan()
                        mountedDrag = null; mountedStart = null
                        post { currentOnDragCancel() }
                    }
                    if (isDraggingWall) {
                        isDraggingWall = false
                        stopEdgeAutoPan()
                        post { currentOnWallDragUpdate(0f, 0f, 0f, 0f, false) }
                    }
                }
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    finishCustomizeOrbit()
                }
                if (!currentIsCustomizeMode && event.actionMasked == MotionEvent.ACTION_DOWN) {
                    val wh = renderer.hitTestWallEditHandle(event.x, event.y, handleCaptureRadiusPx)
                    val ray = renderer.screenRay(event.x, event.y)
                    if (wh != null && ray != null) {
                        val t0 = FarmCustomizeHandles.closestAxisParam(ray, wh.anchorWorld, wh.dirWorld)
                        if (t0 != null) {
                            activeWallHandle = wh
                            wallHandleStartParam = t0
                            wallHandleLastParam = t0
                            lastDragScreenX = event.x
                            lastDragScreenY = event.y
                            renderer.setActiveWallEditHandle(wh.kind, 0f)
                            startEdgeAutoPan()
                            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            return true
                        }
                    }
                    val rh = renderer.hitTestRoofEdgeHandle(event.x, event.y, handleCaptureRadiusPx)
                    if (rh != null && ray != null) {
                        val t0 = FarmCustomizeHandles.closestAxisParam(ray, rh.anchorWorld, rh.dirWorld)
                        if (t0 != null) {
                            activeRoofHandle = rh
                            roofHandleStartParam = t0
                            roofHandleLastParam = t0
                            renderer.setActiveRoofEdgeHandle(rh.edgeIndex, 0f)
                            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            return true
                        }
                    }
                }
                if (currentIsCustomizeMode && event.actionMasked == MotionEvent.ACTION_DOWN) {
                    val h = renderer.hitTestCustomizeHandle(event.x, event.y, handleCaptureRadiusPx)
                    // Handles have priority; any other single-finger drag orbits around the customized item.
                    customizeOrbitEligible = h == null
                    orbitStartX = event.x
                    orbitLastX = event.x
                    val frame = renderer.getCustomizeFrame()
                    val ray = renderer.screenRay(event.x, event.y)
                    if (h != null && frame != null && ray != null) {
                        val t0 = FarmCustomizeHandles.closestAxisParam(ray, h.anchorWorld, h.primaryDirWorld)
                        if (t0 != null) {
                            activeHandle = h
                            handleStartFrame = frame
                            handleStartSpec = com.example.data.model.ModelCustomSpec.decode(currentCustomizeDraftSpecRaw)
                            handleStartScale = currentCustomizeDraftScale
                            handleStartParam = t0
                            handleStartSecondaryParam = h.secondaryDirWorld?.let {
                                FarmCustomizeHandles.closestAxisParam(ray, h.anchorWorld, it)
                            }
                            renderer.setActiveCustomizeHandle(h.kind)
                            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            post { currentOnCustomizeAxisChanged(h.kind.axisLabel) }
                        }
                    }
                }
                when (event.actionMasked) {
                    MotionEvent.ACTION_POINTER_DOWN -> {
                        if (event.pointerCount >= 2 && !isTwoFingerRotating) {
                            rotatePointerId0 = event.getPointerId(0)
                            rotatePointerId1 = event.getPointerId(1)
                            lastTwoFingerAngleDeg = twoFingerAngleDeg(
                                event.getX(0), event.getY(0),
                                event.getX(1), event.getY(1)
                            )
                            isTwoFingerRotating = true
                            gestureRotating.set(true)
                            renderer.boostFps(1.6f)
                        }
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (isTwoFingerRotating && event.pointerCount >= 2) {
                            val idx0 = event.findPointerIndex(rotatePointerId0)
                            val idx1 = event.findPointerIndex(rotatePointerId1)
                            if (idx0 >= 0 && idx1 >= 0 && !lastTwoFingerAngleDeg.isNaN()) {
                                val angle = twoFingerAngleDeg(
                                    event.getX(idx0), event.getY(idx0),
                                    event.getX(idx1), event.getY(idx1)
                                )
                                val delta = shortestAngleDeltaDeg(lastTwoFingerAngleDeg, angle)
                                lastTwoFingerAngleDeg = angle
                                if (kotlin.math.abs(delta) > 0.05f && kotlin.math.abs(delta) < 45f) {
                                    emitCameraYaw(renderer.rotateByDegrees(delta))
                                }
                            }
                        }
                    }
                    MotionEvent.ACTION_POINTER_UP -> {
                        if (isTwoFingerRotating && (event.pointerCount <= 2 || event.getPointerId(event.actionIndex) == rotatePointerId0 || event.getPointerId(event.actionIndex) == rotatePointerId1)) {
                            isTwoFingerRotating = false
                            rotatePointerId0 = MotionEvent.INVALID_POINTER_ID
                            rotatePointerId1 = MotionEvent.INVALID_POINTER_ID
                            lastTwoFingerAngleDeg = Float.NaN
                            val finalYaw = renderer.getCameraYaw()
                            currentOnCameraYawChanged(finalYaw)
                            gestureRotating.set(false)
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        finishCustomizeOrbit()
                        if (isTwoFingerRotating) {
                            isTwoFingerRotating = false
                            rotatePointerId0 = MotionEvent.INVALID_POINTER_ID
                            rotatePointerId1 = MotionEvent.INVALID_POINTER_ID
                            lastTwoFingerAngleDeg = Float.NaN
                            val finalYaw = renderer.getCameraYaw()
                            currentOnCameraYawChanged(finalYaw)
                            gestureRotating.set(false)
                        }
                    }
                }
                if (event.actionMasked == MotionEvent.ACTION_MOVE &&
                    activeRoofHandle != null &&
                    event.pointerCount == 1 &&
                    !isScaling &&
                    !isTwoFingerRotating
                ) {
                    updateRoofHandleAt(event.x, event.y)
                    return true
                }
                scaleDetector.onTouchEvent(event)
                gestureDetector.onTouchEvent(event)

                when (event.actionMasked) {
                    MotionEvent.ACTION_MOVE -> {
                        val wh = activeWallHandle
                        if (wh != null && event.pointerCount == 1 && !isScaling && !isTwoFingerRotating) {
                            lastDragScreenX = event.x
                            lastDragScreenY = event.y
                            startEdgeAutoPan()
                            updateWallHandleAt(event.x, event.y)
                            return true
                        }
                        val rh = activeRoofHandle
                        if (rh != null && event.pointerCount == 1 && !isScaling && !isTwoFingerRotating) {
                            updateRoofHandleAt(event.x, event.y)
                            return true
                        }
                        if (currentIsCustomizeMode && customizeOrbitEligible &&
                            event.pointerCount == 1 && !isScaling && !isTwoFingerRotating && activeHandle == null) {
                            if (!isCustomizeOrbiting && kotlin.math.abs(event.x - orbitStartX) >= orbitSlop) {
                                isCustomizeOrbiting = true
                                gestureRotating.set(true)
                                orbitLastX = event.x
                            }
                            if (isCustomizeOrbiting) {
                                val dx = event.x - orbitLastX
                                orbitLastX = event.x
                                // Horizontal swipe moves the scene with the finger around the focus.
                                val degrees = -dx * 180f / width.coerceAtLeast(1)
                                emitCameraYaw(renderer.rotateByDegrees(degrees))
                            }
                            return true
                        }
                        val h = activeHandle
                        val hFrame = handleStartFrame
                        if (h != null && hFrame != null && event.pointerCount == 1 && !isScaling && !isTwoFingerRotating) {
                            val ray = renderer.screenRay(event.x, event.y)
                            if (ray != null) {
                                val tCur = FarmCustomizeHandles.closestAxisParam(ray, h.anchorWorld, h.primaryDirWorld)
                                val tSecCur = h.secondaryDirWorld?.let {
                                    FarmCustomizeHandles.closestAxisParam(ray, h.anchorWorld, it)
                                }
                                if (tCur != null) {
                                    val delta = FarmCustomizeHandles.applyDragDelta(
                                        handle = h,
                                        startParam = handleStartParam,
                                        currentParam = tCur,
                                        startSecondaryParam = handleStartSecondaryParam,
                                        currentSecondaryParam = tSecCur,
                                        startSpec = handleStartSpec,
                                        startScale = handleStartScale,
                                        frame = hFrame
                                    )
                                    val nextRaw = delta.nextSpec.encode()
                                    val nextScale = delta.nextScale
                                    val isFloorShiftable = hFrame.openingStartOffset == null && hFrame.wallMountStartOffset == null
                                    val nextPosX = if (isFloorShiftable) {
                                        Farm3DWorld.worldToNormX(hFrame.centerX + delta.centerShiftX)
                                    } else null
                                    val nextPosY = if (isFloorShiftable) {
                                        Farm3DWorld.worldToNormY(hFrame.centerZ + delta.centerShiftZ)
                                    } else null
                                    renderer.boostFps(1.6f)
                                    post {
                                        currentOnCustomizeDraftChanged(
                                            nextRaw,
                                            nextScale,
                                            nextPosX,
                                            nextPosY,
                                            delta.nextWallMountOffset,
                                            delta.nextOpeningOffset
                                        )
                                    }
                                }
                            }
                            return true
                        }
                        val opening = openingDrag
                        val start = openingStart
                        if (opening != null && start != null && !isScaling && !isTwoFingerRotating) {
                            val point = renderer.dragWallPoint(opening.wall.id,event.x,event.y)
                            val op = opening.wall.effectiveOpenings.minByOrNull { kotlin.math.abs(it.offset-opening.hitTNorm) }
                            if (point != null && op != null) {
                                currentOnOpeningPreview(opening.wall.id,op.offset,op.offset+point.offset-start.offset,op.sillHeight+point.height-start.height)
                            }
                        } else if (isDraggingWall && !isScaling && !isTwoFingerRotating) {
                            lastDragScreenX = event.x
                            lastDragScreenY = event.y
                            startEdgeAutoPan()
                            updateWallDragAt(event.x, event.y)
                        } else if (isDraggingDecor && !isScaling && !isTwoFingerRotating) {
                            lastDragScreenX = event.x
                            lastDragScreenY = event.y
                            startEdgeAutoPan()
                            dragDecorAt(event.x,event.y)
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        val wh = activeWallHandle
                        if (wh != null) {
                            if (event.actionMasked == MotionEvent.ACTION_UP) {
                                updateWallHandleAt(event.x, event.y)
                            }
                            activeWallHandle = null
                            stopEdgeAutoPan()
                            renderer.setActiveWallEditHandle(null)
                            if (event.actionMasked == MotionEvent.ACTION_UP) {
                                val delta = wallHandleLastParam - wallHandleStartParam
                                if (kotlin.math.abs(delta) >= 0.12f) {
                                    post {
                                        when (wh.kind) {
                                            Farm3DRenderer.WallEditHandleKind.START -> currentOnWallHandleExtend(wh.wallId, "start", -delta)
                                            Farm3DRenderer.WallEditHandleKind.END -> currentOnWallHandleExtend(wh.wallId, "end", delta)
                                            Farm3DRenderer.WallEditHandleKind.HEIGHT -> currentOnWallHandleHeight(wh.wallId, delta)
                                        }
                                    }
                                }
                            }
                        }
                        val rh = activeRoofHandle
                        if (rh != null) {
                            if (event.actionMasked == MotionEvent.ACTION_UP) {
                                updateRoofHandleAt(event.x, event.y)
                            }
                            activeRoofHandle = null
                            renderer.setActiveRoofEdgeHandle(null, 0f)
                            if (event.actionMasked == MotionEvent.ACTION_UP) {
                                val delta = roofHandleLastParam - roofHandleStartParam
                                if (kotlin.math.abs(delta) >= 0.12f) {
                                    post { currentOnRoofEdgeDragCommit(rh.edge, delta) }
                                }
                            }
                        }
                        if (activeHandle != null) {
                            activeHandle = null
                            handleStartFrame = null
                            renderer.setActiveCustomizeHandle(null)
                            post { currentOnCustomizeAxisChanged(null) }
                        }
                        val opening = openingDrag
                        val start = openingStart
                        openingDrag = null; openingStart = null
                        if (opening != null) currentOnOpeningPreview(null,0f,0f,0f)
                        if (opening != null && start != null && event.actionMasked == MotionEvent.ACTION_UP) {
                            val point = renderer.dragWallPoint(opening.wall.id,event.x,event.y)
                            val op = opening.wall.effectiveOpenings.minByOrNull { kotlin.math.abs(it.offset-opening.hitTNorm) }
                            if (point != null && op != null && (kotlin.math.abs(point.offset-start.offset) > .005f || kotlin.math.abs(point.height-start.height) > .02f)) {
                                post { currentOnOpeningCommit(opening.wall.id,op.offset,op.offset+point.offset-start.offset,op.sillHeight+point.height-start.height) }
                            }
                        }
                        if (isDraggingWall) {
                            if (event.actionMasked == MotionEvent.ACTION_UP) {
                                updateWallDragAt(event.x, event.y)
                            }
                            isDraggingWall = false
                            stopEdgeAutoPan()
                            val sx = wallStartX; val sz = wallStartZ
                            val ex = wallEndX; val ez = wallEndZ
                            post {
                                currentOnWallDragUpdate(sx, sz, ex, ez, false)
                                if (event.actionMasked == MotionEvent.ACTION_UP &&
                                    kotlin.math.hypot(ex - sx, ez - sz) >= 0.48f
                                ) {
                                    currentOnWallDragCommit(sx, sz, ex, ez)
                                }
                            }
                        }
                        if (isDraggingDecor) {
                            isDraggingDecor = false
                            downOnSelectedDecor = false
                            stopEdgeAutoPan()
                            mountedDrag = null; mountedStart = null
                            val cancelled = event.actionMasked == MotionEvent.ACTION_CANCEL
                            post { if (cancelled) currentOnDragCancel() else currentOnDragEnd() }
                        }
                    }
                }
                return true
            }
        }.apply {
            setEGLContextClientVersion(2)
            // Safe EGL config chooser with fallback so emulators & budget GPUs never fail surface creation
            setEGLConfigChooser(SafeEglConfigChooser())
            setRenderer(renderer)
            // Adaptive smart 30/60 FPS pacing driven by Choreographer + RENDERMODE_WHEN_DIRTY
            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
            preserveEGLContextOnPause = true
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        var isGlResumed = false
        var lastPacedNs = 0L
        val choreographer = Choreographer.getInstance()
        val frameCallback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!isGlResumed) return
                val targetIntervalNs = renderer.desiredFrameIntervalNs()
                if (glView.isShown && glView.width > 0 && glView.height > 0 && frameTimeNanos - lastPacedNs >= targetIntervalNs - 2_000_000L) {
                    lastPacedNs = frameTimeNanos
                    glView.requestRender()
                }
                choreographer.postFrameCallback(this)
            }
        }
        fun syncResume() {
            if (!isGlResumed) {
                isGlResumed = true
                glView.onResume()
                lastPacedNs = 0L
                choreographer.postFrameCallback(frameCallback)
            }
        }
        fun syncPause() {
            if (isGlResumed) {
                isGlResumed = false
                choreographer.removeFrameCallback(frameCallback)
                glView.onPause()
            }
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            syncResume()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> syncResume()
                Lifecycle.Event.ON_PAUSE -> syncPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.queueEvent { renderer.releaseGpuResources() }
            syncPause()
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}

/**
 * Selects RGBA8888 + 16-bit depth (preferring 24-bit depth when supported) with graceful fallback
 * so older devices and software renderers never crash on EGL config mismatch.
 */
private class SafeEglConfigChooser : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val candidates = listOf(
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 24,
                EGL10.EGL_NONE
            ),
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16,
                EGL10.EGL_NONE
            ),
            intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 5, EGL10.EGL_GREEN_SIZE, 6, EGL10.EGL_BLUE_SIZE, 5,
                EGL10.EGL_DEPTH_SIZE, 16,
                EGL10.EGL_NONE
            )
        )
        val count = IntArray(1)
        val configs = arrayOfNulls<EGLConfig>(1)
        for (spec in candidates) {
            if (egl.eglChooseConfig(display, spec, configs, 1, count) && count[0] > 0 && configs[0] != null) {
                return configs[0]!!
            }
        }
        error("Uygun OpenGL ES 2.0 EGL yapılandırması bulunamadı.")
    }
}
