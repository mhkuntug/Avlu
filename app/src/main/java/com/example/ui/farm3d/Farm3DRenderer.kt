package com.example.ui.farm3d

import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.model.CameraPoseSnapshot
import com.example.data.model.CustomizeFraming
import com.example.data.model.FarmSeason
import com.example.data.model.GardenAtmosphere
import com.example.data.model.GardenAvatar
import com.example.data.model.GardenClockEngine
import com.example.data.model.GardenDecor
import com.example.data.model.GardenPet
import com.example.data.model.GardenPlot
import com.example.data.model.floorLevel
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Snapshot passed from Compose -> OpenGL render thread cleanly on state change.
 */
data class WallDragPreview(
    val x0: Float,
    val z0: Float,
    val x1: Float,
    val z1: Float,
    val isValid: Boolean,
    val style: String = "wall"
)

data class AnchorWorldTarget(
    val wx: Float,
    val wy: Float,
    val wz: Float
)

data class Farm3DSceneState(
    val plots: List<GardenPlot> = emptyList(),
    val decorItems: List<GardenDecor> = emptyList(),
    val avatars: List<GardenAvatar> = emptyList(),
    val pets: List<GardenPet> = emptyList(),
    val selfUid: String = "",
    val selfAvatarId: String = "farm_girl",
    val selfTargetX: Float = 0f,
    val selfTargetZ: Float = 0f,
    val selfFacingYawDeg: Float? = null,
    val activePetId: String? = null,
    val ridingHorsePetId: String? = null,
    val selfAction: String = "idle",
    val selfActionTick: Long = 0L,
    val selfOutfitTop: String = "top_casual_sage",
    val selfOutfitBottom: String = "bot_casual_jeans",
    val selfOutfitHat: String = "hat_none",
    val selfOutfitShoes: String = "shoe_casual_sneaker",
    val selfHairOverride: String = "",
    val selfBeardEnabled: Boolean = false,
    val selfBodySize: Float = 0f,
    val roofMode: String = "cutaway",
    val wallColors: Map<String, String> = emptyMap(),
    val floorStyles: Map<String, String> = emptyMap(),
    val season: FarmSeason = FarmSeason.SPRING,
    val weatherId: String = "sunny",
    val windSpeedKmh: Float = 8f,
    val atmosphere: GardenAtmosphere? = null,
    val selectedDecorId: String? = null,
    val isMoveMode: Boolean = false,
    val waterTroughLevel: Float = 1.0f,
    val woodshedLogCount: Int = 6,
    val fireplaceWoodLevel: Int = 2,
    val kitchenBarrelWater: Int = 0,
    val gardenBarrelWater: Int = 10,
    val hasWaterBucket: Boolean = false,
    val sofaBlanketCovered: Boolean = false,
    val bedQuiltCovered: Boolean = false,
    val selfActionPhase01: Float = 0.5f,
    val cornerFeedBowlLevel: Float = 1.0f,
    val cornerWaterBowlLevel: Float = 1.0f,
    val coffeeTableItems: List<String> = emptyList(),
    val tvRemoteHolderUid: String = "",
    val wardrobeOpen: Boolean = false,
    val wellDrawRun: WellDrawRun? = null,
    val isShivering: Boolean = false,
    val customWalls: List<com.example.data.model.HouseWallSegment> = emptyList(),
    val useDynamicBaseWalls: Boolean = false,
    val houseHasHall: Boolean = true,
    val floorOverrides: List<com.example.data.model.HouseFloorOverride> = emptyList(),
    val houseRoofs: List<com.example.data.model.CustomRoofSpec> = emptyList(),
    val houseOffsetX: Float = 0f,
    val houseOffsetZ: Float = 0f,
    val barnOffsetX: Float = 0f,
    val barnOffsetZ: Float = 0f,
    val selectedWallIds: Set<String> = emptySet(),
    val selectedRoofId: String? = null,
    val selectedBuildingKind: String? = null,
    val forestCutData: Map<String, Long> = emptyMap(),
    val localFallTriggers: Map<String, Long> = emptyMap(),
    val targetDecorId: String? = null,
    val clearedPileIds: Set<String> = emptySet(),
    val wallDragPreview: WallDragPreview? = null,
    val isPushingWheelbarrow: Boolean = false,
    val carriedLogsCount: Int = 0,
    val graphicsQuality: com.example.data.model.GraphicsQuality = com.example.data.model.GraphicsQuality.AUTO,
    val graphicsFpsCap: Int = 0,
    val anchorTarget: AnchorWorldTarget? = null,
    val showOpeningHighlights: Boolean = false,
    val stoveActive: Boolean = false,
    val houseLightsOn: Boolean = true,
    val tvOn: Boolean = false,
    val sprinklerOffIds: Set<String> = emptySet(),
    val openWindowKeys: Set<String> = emptySet(),
    val openCurtainIds: Set<String> = emptySet(),
    val openPropIds: Set<String> = emptySet(),
    val openGateIds: Set<String> = emptySet(),
    val fridgeOpen: Boolean = false,
    val wallStyles: Map<String, String> = emptyMap(),
    val readyMealsCount: Int = 0,
    val servedMeals: List<com.example.data.model.ServedMeal> = emptyList(),
    val paintSweepWallId: String? = null,
    val paintSweepColorId: String = "cream",
    val paintSweepIsWood: Boolean = false,
    val paintSweepProgress01: Float = 0f,
    val customizeActive: Boolean = false,
    val customizeFocusWallId: String? = null,
    val customizeHideRoofs: Boolean = false,
    val customizeSession: com.example.data.model.CustomizeSession? = null,
    val selectedFloor: Int = 1,
    val showRoofPreview: Boolean = false,
    val selfFloor: Int = 1,
    val selfTargetFloor: Int = 1,
    val allowFloor1GroundPick: Boolean = false,
    val selectedWallForEdit: com.example.data.model.HouseWallSegment? = null,
    val selectedWallCanExtendUp: Boolean = false,
    val hiddenWellBucketIds: Set<String> = emptySet(),
    val activeCookingIsPan: Boolean = false,
    val activePetSpecies: String = "",
    val potLidOpenProgress: Float = 0f,
    val nowMs: Long = System.currentTimeMillis()
)

sealed interface Farm3DHitResult {
    data class PlotHit(val slotIndex: Int) : Farm3DHitResult
    data class DecorHit(
        val decor: GardenDecor,
        val hitWorldX: Float = Float.NaN,
        val hitWorldZ: Float = Float.NaN
    ) : Farm3DHitResult
    data class PetHit(val pet: GardenPet, val worldX: Float, val worldZ: Float) : Farm3DHitResult
    data class PetMessHit(val pet: GardenPet, val worldX: Float, val worldZ: Float) : Farm3DHitResult
    data class ForestLogPileHit(val tree: com.example.data.model.ForestTreeDef, val logCount: Int) : Farm3DHitResult
    data class ForestTreeHit(val tree: com.example.data.model.ForestTreeDef) : Farm3DHitResult
    data class FenceGateHit(val wall: com.example.data.model.HouseWallSegment) : Farm3DHitResult
    data class YardPileHit(val pile: com.example.data.model.YardPileDef) : Farm3DHitResult
    data class GroundHit(val worldX: Float, val worldZ: Float, val zone: String, val floor: Int = 1) : Farm3DHitResult
}

/**
 * Native OpenGL ES 2.0 Renderer delivering an Animal Crossing-inspired soft cozy 3/4 elevation
 * 3D living world with smart 30/60 FPS pacing, GPU VBO caching, dynamic walls, forest grove,
 * seasonal piles, wind/lightning, and live bubble anchor projection.
 */
class Farm3DRenderer(
    private val onWorldPositionChanged: (wx: Float, wz: Float, facingLeft: Boolean) -> Unit = { _, _, _ -> },
    private val onAnchorProjected: (xNorm: Float, yNorm: Float, visible: Boolean) -> Unit = { _, _, _ -> },
    private val onStoveReadyProjected: (xNorm: Float, yNorm: Float, visible: Boolean) -> Unit = { _, _, _ -> },
    private val onWheelbarrowPose: (Float, Float, Float) -> Unit = { _, _, _ -> },
    private val onAudioFrame: (FarmAudioFrame) -> Unit = {},
    private val onAudioCue: (String, Float) -> Unit = { _, _ -> },
    private val onThunderStrike: (String) -> Unit = {},
    private val onPetAteCrop: (petId: String, petName: String, slotIndex: Int) -> Unit = { _, _, _ -> },
    private val textureAssets: AssetManager? = null
) : GLSurfaceView.Renderer {

    private data class QuadTarget(
        val x: Float,
        val z: Float,
        val stopDist: Float,
        val lookYaw: Float?
    )

    @Volatile var state: Farm3DSceneState = Farm3DSceneState()

    // Camera state (parallel 3/4 elevation in normal play; centered close-up orbit in customize mode)
    @Volatile private var camTargetX = 0f
    @Volatile private var camTargetY = 0.7f
    @Volatile private var camTargetZ = 1.6f
    @Volatile private var desiredCamX = 0f
    @Volatile private var desiredCamY = 0.7f
    @Volatile private var desiredCamZ = 1.6f
    @Volatile private var camPitchDeg = 34f
    @Volatile private var desiredPitchDeg = 34f
    @Volatile private var cameraYaw = 0f
    fun getCameraYaw(): Float = cameraYaw
    fun setCameraYaw(degrees: Float) {
        val next = normalizeCameraYaw(degrees)
        if (shortestAngleDeltaDeg(cameraYaw, next) != 0f) {
            cameraYaw = next
            boostFps(1.0f)
        }
    }
    fun rotateByDegrees(deltaDeg: Float): Float {
        val next = normalizeCameraYaw(cameraYaw + deltaDeg)
        cameraYaw = next
        boostFps(1.4f)
        return next
    }
    @Volatile private var camZoom = 1.0f
    @Volatile private var desiredZoom = 1.0f
    @Volatile private var customizeCameraActive = false
    @Volatile private var camDistance = 24.5f
    @Volatile private var desiredDistance = 24.5f
    @Volatile private var customizeMinDist = 1.8f
    @Volatile private var customizeMaxDist = 14.0f
    @Volatile private var lastIdealCustomizeDist = 6.0f
    private var lastProjNear = 2.0f
    private var lastProjCustomize = false

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val invVPMatrix = FloatArray(16)
    private val rayVPMatrix = FloatArray(16)
    private val rayInvVPMatrix = FloatArray(16)
    private val rayLock = Any()
    private val identityModel = FloatArray(16)
    @Volatile private var activeCustomizeFrame: CustomizeGizmoFrame? = null
    @Volatile private var activeCustomizeHandles: List<CustomizeHandle> = emptyList()
    @Volatile private var activeCustomizeHandleKind: CustomizeHandleKind? = null
    @Volatile private var pendingCustomizeFraming: CustomizeFraming? = null
    @Volatile private var activeWallEditHandles: List<WallEditHandle> = emptyList()
    @Volatile private var activeWallEditHandleKind: WallEditHandleKind? = null
    @Volatile private var activeWallHandlePreviewDelta: Float = 0f
    @Volatile private var activeRoofEdgeHandles: List<FarmRoofPolygon.RoofEdgeArrowHandle> = emptyList()
    @Volatile private var activeRoofEdgeIndex: Int? = null
    @Volatile private var activeRoofEdgePreviewDelta: Float = 0f
    private var potLidProgress = 0f

    enum class WallEditHandleKind(val id: String) { START("start"), END("end"), HEIGHT("height") }
    data class WallEditHandle(
        val kind: WallEditHandleKind,
        val wallId: String,
        val anchorWorld: Vec3,
        val dirWorld: Vec3,
        val tipWorld: Vec3
    )

    // GL handles
    private var litProgram = 0
    private var materialAtlasTexture = 0
    private var materialLutTexture = 0
    private var materialAtlasCols = 1f
    private var materialAtlasRows = 1f
    private var uMaterialAtlas = -1
    private var uMaterialLut = -1
    private var uAtlasGrid = -1
    @Volatile private var preparedAtlasFuture: java.util.concurrent.FutureTask<Farm3DTextureAtlas.PreparedAtlas?>? = null
    private var unlitProgram = 0

    // G3 glTF/GLB model shader, CPU LRU cache & GPU VBO/texture store
    private var modelLitProgram = 0
    private var mUMVP = 0; private var mUModel = 0; private var mUNormalMat = -1
    private var mAPos = 0; private var mANormal = 0; private var mAColor = 0; private var mASnowMask = 0; private var mAGloss = -1; private var mAMatId = -1; private var mATexCoord = -1
    private var mUModelTex = -1; private var mUHasModelTex = -1; private var mUModelTint = -1; private var mUAlphaCutoff = -1
    private var mUWindSway = -1; private var mUWindTime = -1; private var mUVpMat = -1; private var mUPlayerBend = -1
    private var mUMaterialAtlas = -1; private var mUMaterialLut = -1; private var mUAtlasGrid = -1
    private var mUSunDir = 0; private var mUSunColor = 0; private var mUAmbientSky = 0; private var mUAmbientGround = 0
    private var mUFogColor = 0; private var mUFogStart = 0; private var mUFogEnd = 0; private var mUSnowCover = 0; private var mUWetness = -1
    private var mUTime = -1; private var mUThunderFlash = -1; private var mUFastShader = -1; private var mUIsShadowPass = 0; private var mUCameraPos = 0
    private var mUPointLight1Pos = 0; private var mUPointLight1Color = 0; private var mUPointLight1Strength = 0
    private var mUPointLight2Pos = 0; private var mUPointLight2Color = 0; private var mUPointLight2Strength = 0
    private var mUPointLight3Pos = 0; private var mUPointLight3Color = 0; private var mUPointLight3Strength = 0

    private val gltfCache = Farm3DGltfCache()
    private val gltfGpuStore = Farm3DGltfGpuStore()
    private val skinnedActorRenderer = Farm3DSkinnedActorRenderer(gltfCache)
    private val activeModelIdsScratch = HashSet<String>(32)
    private val activeSceneSpecsScratch = LinkedHashSet<ExternalModelSpec>(32)
    private val activeCropSpecsScratch = LinkedHashSet<ExternalModelSpec>(32)
    private val activeForestSpecsScratch = LinkedHashSet<ExternalModelSpec>(4)

    private data class ExternalGltfInstance(
        val decorId: String,
        val asset: PreparedGltfAsset,
        val wx: Float,
        val fy: Float,
        val wz: Float,
        val rotationDeg: Float,
        val scaleX: Float,
        val scaleY: Float,
        val scaleZ: Float,
        val flipX: Boolean,
        val tint: Rgba,
        val heightMeters: Float,
        val windSwayStrength: Float,
        val cullDistanceMeters: Float,
        val minDrawDistanceMeters: Float = 0f,
        val leanXDeg: Float = 0f,
        val leanZDeg: Float = 0f,
        val foliageTint: Rgba? = null,
        val accentTint: Rgba? = null,
        val shadowRadiusX: Float = 0f,
        val shadowRadiusZ: Float = 0f,
        val foliageDensity: Float = 1f
    )

    @Volatile private var activeGltfInstances: List<ExternalGltfInstance> = emptyList()
    @Volatile private var activeCropGltfInstances: List<ExternalGltfInstance> = emptyList()
    @Volatile private var activeForestGltfInstances: List<ExternalGltfInstance> = emptyList()
    private val lastCropGltfBySlot = HashMap<Int, PreparedGltfAsset>()
    private val lastForestGltfById = HashMap<String, PreparedGltfAsset>()
    private val lastDecorGltfById = HashMap<String, PreparedGltfAsset>()
    private data class HeldToolGltfDraw(
        val asset: PreparedGltfAsset,
        val modelMatrix: FloatArray,
        val tint: Rgba = Rgba(1f, 1f, 1f, 1f)
    )

    private data class OpeningGltfDraw(
        val asset: PreparedGltfAsset,
        val modelMatrix: FloatArray,
        val primitiveIndices: IntArray? = null,
        val tint: Rgba = Rgba(1f, 1f, 1f, 1f)
    )

    private val activeSkinnedDraws = ArrayList<SkinnedDrawPrimitive>(32)
    private val activeHeldToolDraws = ArrayList<HeldToolGltfDraw>(4)
    private val activeOpeningDraws = ArrayList<OpeningGltfDraw>(8)

    init {
        startAtlasPreloadIfNeeded()
        startGltfPreloadIfNeeded()
    }

    private fun startAtlasPreloadIfNeeded() {
        val assets = textureAssets ?: return
        if (preparedAtlasFuture != null) return
        val task = java.util.concurrent.FutureTask { Farm3DTextureAtlas.prepare(assets) }
        preparedAtlasFuture = task
        Thread(task, "avlu-texture-preload").apply {
            isDaemon = true
            start()
        }
    }

    private fun startGltfPreloadIfNeeded() {
        val assets = textureAssets ?: return
        val coreSpecs = Farm3DActorCatalog.corePreloadSpecs
        val wardrobeSpecs = Farm3DActorCatalog.defaultWardrobePreloadSpecs
        val heldToolSpecs = InteriorCc0ModelSpecs.heldToolModelMap.values
            .mapNotNull { Farm3DModelCatalog.specFor(it.modelId) }
        val forestPineSpecs = PineVarietyCatalog.FOREST_PINE_MODEL_IDS
            .mapNotNull { Farm3DModelCatalog.specFor(it) }
        val forestNatureSpecs = (NatureVarietyCatalog.FOREST_OAK_MODEL_IDS + NatureVarietyCatalog.FOREST_BUSH_MODEL_IDS)
            .distinct()
            .mapNotNull { Farm3DModelCatalog.specFor(it) }
        gltfCache.pinAll((coreSpecs + wardrobeSpecs).map { it.modelId })
        // Load core actors/outfits + handheld tools + compact forest pines, broadleaf trees, and bushes;
        // placed yard crops/furniture stream on demand via getOrRequestAsync.
        gltfCache.preloadAll(coreSpecs + wardrobeSpecs + heldToolSpecs + forestPineSpecs + forestNatureSpecs, assets) {
            boostFps(0.8f)
        }
    }
    private var uMVP = 0; private var uModel = 0
    private var aPos = 0; private var aNormal = 0; private var aColor = 0; private var aSnowMask = 0; private var aGloss = -1; private var aMatId = -1
    private var uSunDir = 0; private var uSunColor = 0
    private var uAmbientSky = 0; private var uAmbientGround = 0
    private var uFogColor = 0; private var uFogStart = 0; private var uFogEnd = 0
    private var uSnowCover = 0; private var uWetness = -1; private var uTime = -1; private var uThunderFlash = -1; private var uFastShader = -1
    private var uPointLight1Pos = 0; private var uPointLight1Color = 0; private var uPointLight1Strength = 0
    private var uPointLight2Pos = 0; private var uPointLight2Color = 0; private var uPointLight2Strength = 0
    private var uPointLight3Pos = 0; private var uPointLight3Color = 0; private var uPointLight3Strength = 0
    private var uIsShadowPass = 0; private var uCameraPos = 0
    @Volatile private var isSoftwareGl: Boolean = false
    fun isSoftwareRenderer(): Boolean = isSoftwareGl

    private var uVP = 0; private var uIsPoint = 0
    private var pAPos = 0; private var pAColor = 0; private var pAPointSize = 0

    // Lazily allocated on GL thread (keeps Compose UI thread creation instant!)
    private val staticWorldBatch by lazy { Farm3DMeshBuilder(32_768) }
    private val barnWaterBatch by lazy { Farm3DMeshBuilder(512) }
    private val staticPropsBatch by lazy { Farm3DMeshBuilder(26_000) }
    private val staticWaterBatch by lazy { Farm3DMeshBuilder(4_096) }
    private val dynamicActorsBatch by lazy { Farm3DMeshBuilder(12_000) }
    private val dynamicWaterBatch by lazy { Farm3DMeshBuilder(2_048) }
    private val blobShadowBatch by lazy { Farm3DMeshBuilder(4_096) }
    private val customizeGizmoBatch by lazy { Farm3DMeshBuilder(2_048) }
    private var worldCacheKey: Int? = null
    private var propsCacheKey: Int? = null
    private var floorSyncKey: Int? = null
    private var initStage = 0 // 0 = fast first clear for SurfaceSyncGroup, 1 = compile shaders, 2 = full 3D
    private val cachedSprinklers = ArrayList<Vec3>()
    private val particles = Farm3DParticles()

    // Local smooth walking state + wall-aware doorway pathfinding queue
    private var selfCurX = -1.6f
    private var selfCurZ = 2.0f
    private var selfYawDeg = 0f
    private var selfInit = false
    private var lastTargetX = Float.NaN
    private var lastTargetZ = Float.NaN
    private val selfPath = ArrayDeque<Farm3DWorld.Point2D>()
    private val selfNavPath = ArrayDeque<Farm3DWorld.NavWaypoint>()
    private var selfCurFloor = 1
    private var selfCurY = Farm3DWorld.HOUSE_FLOOR_Y
    private var selfActiveStairAction: String? = null
    private var selfActiveStairYaw: Float? = null
    private var selfLadderProgress = 0f
    private var selfLadderStartY = 0f
    private var selfLadderEndY = 0f
    private var lastTargetFloor = 1
    private var lastFloorView = 1
    private var lastFloor1CamHeight = Farm3DWorld.WALL_HEIGHT
    private var lastBuiltFloorCount = 1
    var onSelfFloorChanged: (Int) -> Unit = {}
    private var lastActionTick = 0L
    private var actionFxTimer = 0f
    private var bathFxTimer = 0f
    private val petWalkStates = HashMap<String, Triple<Float, Float, Float>>() // wx, wz, yaw
    private val petAtTarget = HashMap<String, Boolean>()

    private var wardrobeOpenAmount = 0f
    private var lastSectionKey: Triple<List<com.example.data.model.HouseWallSegment>, String, Float>? = null
    private var sectionHeights = emptyMap<String, Float>()
    private var lastWallTopologyKey: Triple<List<com.example.data.model.HouseWallSegment>, Float, Float>? = null
    private var cachedWallTopology: Map<String, FarmWallTopology.WallClassification> = emptyMap()
    private fun wallTopologyFor(walls: List<com.example.data.model.HouseWallSegment>, hox: Float, hoz: Float): Map<String, FarmWallTopology.WallClassification> {
        val key = Triple(walls, hox, hoz)
        if (key != lastWallTopologyKey) {
            cachedWallTopology = FarmWallTopology.classifyAllFloors(
                walls = walls,
                includeBaseHouseSeed = walls.none { it.id.startsWith("hw_") },
                hox = hox,
                hoz = hoz
            )
            lastWallTopologyKey = key
        }
        return cachedWallTopology
    }
    private val doorProgress = mutableMapOf<String, Float>()
    private val gateOpenProgress = mutableMapOf<String, Float>()
    private var fenceGatePickMeshes: List<Pair<Farm3DHitResult.FenceGateHit, FarmPickMesh>> = emptyList()
    private val windowProgress = mutableMapOf<String, Float>()
    private val curtainProgress = mutableMapOf<String, Float>()
    private val propOpenProgress = mutableMapOf<String, Float>()
    private var fridgeOpenProgress = 0f
    private var doorReachTimer = 0f
    private var sofaBlanketProgress = 0f
    private var bedQuiltProgress = 0f
    private var fpsBoostUntilNs = 0L
    private var lastAnchorEmitNs = 0L
    private val customWallBoxesCache = ArrayList<Farm3DWorld.WallBox>()
    private val customWallBoxesF2Cache = ArrayList<Farm3DWorld.WallBox>()
    private var gatedEnclosuresCache: List<Farm3DWorld.PenEnclosure> = emptyList()
    private var lastEnclosureWallsHash = 0
    private var lastCustomWallsHash = 0
    private class PetEscapeState(
        var mode: String = "IDLE_INSIDE",
        var timerSec: Float = 0f,
        var targetSlot: Int? = null,
        var eatenCooldownSec: Float = 0f
    )
    private val petEscapeStates = HashMap<String, PetEscapeState>()
    private val decorObstacleCache = ArrayList<Pair<GardenDecor, Farm3DWorld.WallBox>>()
    private var lastDecorObsHash = 0
    private val windowObstacleAABBsCache = ArrayList<FloatArray>()
    private var lastWindowObsHash = 0
    private val forestTreeBoxesCache = ArrayList<Farm3DWorld.WallBox>()
    private var lastCutTreesKey: List<String> = emptyList()
    private var lastCutGenPacked: Long = -1L
    private val treeFallStartNs = HashMap<String, Long>()
    private val seenLocalFallTriggers = HashMap<String, Long>()
    private var prevCutIds: Set<String> = emptySet()
    private var forestFirstSync = false
    private val tempClip = FloatArray(4)
    private val tempWorldPos = FloatArray(4)
    private var lastForestLogsInput: Map<String, Long>? = null
    private var cachedForestLogsDigest: String = ""
    private val decorScaleCache = HashMap<String, Pair<String, Pair<Float, Float>>>()
    private var lastHiddenWallDecorKey: Int = 0
    private var lastProjectedAnchorX = Float.NaN
    private var lastProjectedAnchorY = Float.NaN
    private var lastProjectedAnchorVisible: Boolean? = null
    private var lastStoveEmitNs = 0L
    private var lastProjectedStoveX = Float.NaN
    private var lastProjectedStoveY = Float.NaN
    private var lastProjectedStoveVisible: Boolean? = null

    private fun com.google.firebase.Timestamp?.toEpochMs(): Long =
        this?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: 0L

    private fun com.google.firebase.Timestamp?.toEpochMsOrNull(): Long? =
        this?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L }

    companion object {
        private val COVER_OCCUPANCY_ACTIONS = setOf(
            "cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo", "pull_blanket",
            "sleep", "pull_quilt"
        )

        internal fun targetFpsFor(
            quality: com.example.data.model.GraphicsQuality,
            isActive: Boolean
        ): Int = Farm3DQualityProfile.forQuality(quality).targetFps(isActive)

        internal fun visibleDecorItemsForFloorPick(
            decorItems: List<GardenDecor>,
            selectedFloor: Int,
            showingRoof: Boolean
        ): List<GardenDecor> = when {
            showingRoof -> decorItems
            selectedFloor >= 2 -> decorItems.filter {
                it.floorLevel <= selectedFloor || com.example.data.model.isStairProp(it.accessoryId)
            }
            else -> decorItems.filter { it.floorLevel <= 1 }
        }

        internal fun isBathtubUndressState(
            skinnedAction: String,
            effectiveAction: String,
            targetDecorId: String?,
            decorItems: List<GardenDecor>,
            curX: Float,
            curZ: Float,
            targetX: Float,
            targetZ: Float
        ): Boolean {
            if (skinnedAction == "bath" || effectiveAction == "bath" || effectiveAction == "step_out_tub") {
                return true
            }
            if (targetDecorId != null && hypot(targetX - curX, targetZ - curZ) <= 1.55f) {
                return decorItems.any {
                    it.id == targetDecorId && (it.accessoryId == "bathtub" || it.accessoryId == "shower_head")
                }
            }
            return false
        }
    }

    // Gradual realistic outdoor snow cover & rain wetness (0..1)
    private var snowCover = 0f
    private var wetness = 0f
    private var audioPrevX = Float.NaN
    private var audioPrevZ = Float.NaN
    private var audioStride = 0f
    private var audioElapsed = 1f
    private var audioFloorKey = 0
    @Volatile private var audioEnclosedCells: Set<Pair<Int,Int>> = emptySet()
    private var audioDoorTargets = mutableMapOf<String,Boolean>()
    private var audioImpactAction = ""
    private var audioImpactIndex = -1
    private var lastThunderFlash = 0f
    private var animTime = 0f
    private var lastFrameNs = 0L
    private var fpsWindowStartNs = 0L
    private var fpsWindowFrames = 0
    @Volatile private var measuredFps = 0
    @Volatile private var lastTargetFps = 60
    @Volatile private var lastActiveSkinnedActors = 0
    @Volatile private var lastCulledActors = 0
    private var viewportW = 1
    private var viewportH = 1

    fun boostFps(durationSec: Float = 1.6f) {
        val target = System.nanoTime() + (durationSec * 1_000_000_000f).toLong()
        if (target > fpsBoostUntilNs) fpsBoostUntilNs = target
    }

    fun desiredFrameIntervalNs(): Long {
        val q = state.graphicsQuality
        val isCameraGliding = kotlin.math.abs(desiredCamX - camTargetX) > 0.01f ||
            kotlin.math.abs(desiredCamY - camTargetY) > 0.01f ||
            kotlin.math.abs(desiredCamZ - camTargetZ) > 0.01f ||
            kotlin.math.abs(desiredPitchDeg - camPitchDeg) > 0.05f ||
            kotlin.math.abs(desiredZoom - camZoom) > 0.005f ||
            (customizeCameraActive && kotlin.math.abs(desiredDistance - camDistance) > 0.01f)
        val isActive = System.nanoTime() < fpsBoostUntilNs ||
            isCameraGliding ||
            selfPath.isNotEmpty() ||
            state.wallDragPreview != null ||
            state.wellDrawRun != null ||
            treeFallStartNs.isNotEmpty() ||
            state.selfAction in listOf("get_up_bed", "step_out_tub", "stand_up_seat", "pull_quilt", "pull_blanket") ||
            kotlin.math.abs(sofaBlanketProgress - (if (state.sofaBlanketCovered) 1f else 0f)) > 0.01f ||
            kotlin.math.abs(bedQuiltProgress - (if (state.bedQuiltCovered) 1f else 0f)) > 0.01f
        val profile = Farm3DQualityProfile.forQuality(q, isSoftwareGl)
        val fps = profile.effectiveTargetFps(isActive, state.graphicsFpsCap)
        lastTargetFps = fps
        return 1_000_000_000L / fps
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val rendererName = runCatching { GLES20.glGetString(GLES20.GL_RENDERER) }.getOrNull()
        isSoftwareGl = Farm3DShaders.isSoftwareRendererName(rendererName)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        // Keep back-face culling disabled because foliage blades and water planes are single-sided quads
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        Matrix.setIdentityM(identityModel, 0)
        litProgram = 0
        modelLitProgram = 0
        unlitProgram = 0
        // Old texture/VBO names belong to the previous EGL context.
        gltfGpuStore.onContextLost()
        activeSkinnedDraws.clear()
        activeHeldToolDraws.clear()
        activeOpeningDraws.clear()
        materialAtlasTexture = 0
        materialLutTexture = 0
        uMaterialAtlas = -1
        uMaterialLut = -1
        uAtlasGrid = -1
        mUMaterialAtlas = -1
        mUMaterialLut = -1
        mUAtlasGrid = -1
        mUAlphaCutoff = -1
        uWetness = -1
        mUWetness = -1
        mUWindSway = -1
        mUWindTime = -1
        mUVpMat = -1
        mUPlayerBend = -1
        worldCacheKey = null
        propsCacheKey = null
        staticWorldBatch.invalidateVbo()
        barnWaterBatch.invalidateVbo()
        staticPropsBatch.invalidateVbo()
        staticWaterBatch.invalidateVbo()
        dynamicActorsBatch.invalidateVbo()
        dynamicWaterBatch.invalidateVbo()
        blobShadowBatch.invalidateVbo()
        customizeGizmoBatch.invalidateVbo()
        initStage = 0
        startAtlasPreloadIfNeeded()
        startGltfPreloadIfNeeded()
        lastFrameNs = System.nanoTime()
    }

    /**
     * Releases all GL textures, shaders, and VBOs on the active GL thread (e.g. view disposal).
     */
    fun releaseGpuResources() {
        preparedAtlasFuture?.cancel(false)
        preparedAtlasFuture = null
        skinnedActorRenderer.clear()
        activeSkinnedDraws.clear()
        activeHeldToolDraws.clear()
        activeOpeningDraws.clear()
        gltfCache.shutdown()
        gltfGpuStore.releaseAll()
        val texToDelete = intArrayOf(materialAtlasTexture, materialLutTexture).filter { it != 0 }.toIntArray()
        if (texToDelete.isNotEmpty()) GLES20.glDeleteTextures(texToDelete.size, texToDelete, 0)
        materialAtlasTexture = 0
        materialLutTexture = 0
        uMaterialAtlas = -1
        uMaterialLut = -1
        uAtlasGrid = -1
        mUMaterialAtlas = -1
        mUMaterialLut = -1
        mUAtlasGrid = -1
        mUAlphaCutoff = -1
        uWetness = -1
        mUWetness = -1
        mUWindSway = -1
        mUWindTime = -1
        mUVpMat = -1
        mUPlayerBend = -1
        if (litProgram != 0) {
            GLES20.glDeleteProgram(litProgram)
            litProgram = 0
        }
        if (modelLitProgram != 0) {
            GLES20.glDeleteProgram(modelLitProgram)
            modelLitProgram = 0
        }
        if (unlitProgram != 0) {
            GLES20.glDeleteProgram(unlitProgram)
            unlitProgram = 0
        }
        staticWorldBatch.invalidateVbo()
        barnWaterBatch.invalidateVbo()
        staticPropsBatch.invalidateVbo()
        staticWaterBatch.invalidateVbo()
        dynamicActorsBatch.invalidateVbo()
        dynamicWaterBatch.invalidateVbo()
        blobShadowBatch.invalidateVbo()
        customizeGizmoBatch.invalidateVbo()
        worldCacheKey = null
        propsCacheKey = null
        initStage = 0
    }

    fun gltfDiagnostics(): List<GltfLoadDiagnostic> = gltfCache.allDiagnostics()
    fun gltfDiagnosticsSummary(): String = gltfCache.diagnosticsSummary()
    fun renderStats(): Farm3DRenderStats = Farm3DRenderStats(
        measuredFps = measuredFps,
        targetFps = lastTargetFps,
        isSoftwareGl = isSoftwareGl,
        cachedModelCount = gltfCache.cachedModelCount(),
        cachedCpuBytes = gltfCache.totalCachedBytes(),
        gpuUploadedCount = gltfGpuStore.uploadedCount() + gltfGpuStore.uploadedTextureOnlyCount(),
        gpuBytes = gltfGpuStore.totalGpuBytes(),
        activeSkinnedActors = lastActiveSkinnedActors,
        culledActors = lastCulledActors
    )

    private fun initPrograms() {
        val prepared = runCatching {
            preparedAtlasFuture?.get(2000L, java.util.concurrent.TimeUnit.MILLISECONDS)
        }.getOrNull()
        preparedAtlasFuture = null
        val uploaded = prepared?.let { Farm3DTextureAtlas.upload(it) }
        if (uploaded != null) {
            materialAtlasTexture = uploaded.atlasTextureId
            materialLutTexture = uploaded.lutTextureId
            materialAtlasCols = uploaded.columns.toFloat()
            materialAtlasRows = uploaded.rows.toFloat()
            litProgram = Farm3DShaders.compileProgram(
                Farm3DShaders.LIT_VERTEX_SHADER,
                "#define AVLU_MATERIAL_ATLAS\n" + Farm3DShaders.LIT_FRAGMENT_SHADER
            )
            if (litProgram == 0) {
                // Even a driver-specific shader failure must not prevent drawing the original world.
                GLES20.glDeleteTextures(2, intArrayOf(materialAtlasTexture, materialLutTexture), 0)
                materialAtlasTexture = 0
                materialLutTexture = 0
            }
        }
        if (litProgram == 0) {
            litProgram = Farm3DShaders.compileProgram(Farm3DShaders.LIT_VERTEX_SHADER, Farm3DShaders.LIT_FRAGMENT_SHADER)
        }
        unlitProgram = Farm3DShaders.compileProgram(Farm3DShaders.UNLIT_VERTEX_SHADER, Farm3DShaders.UNLIT_FRAGMENT_SHADER)
        if (materialAtlasTexture != 0 && materialLutTexture != 0 && litProgram != 0) {
            uMaterialAtlas = GLES20.glGetUniformLocation(litProgram, "uMaterialAtlas")
            uMaterialLut = GLES20.glGetUniformLocation(litProgram, "uMaterialLut")
            uAtlasGrid = GLES20.glGetUniformLocation(litProgram, "uAtlasGrid")
        } else {
            uMaterialAtlas = -1
            uMaterialLut = -1
            uAtlasGrid = -1
        }

        uMVP = GLES20.glGetUniformLocation(litProgram, "uMVP")
        uModel = GLES20.glGetUniformLocation(litProgram, "uModel")
        aPos = GLES20.glGetAttribLocation(litProgram, "aPos")
        aNormal = GLES20.glGetAttribLocation(litProgram, "aNormal")
        aColor = GLES20.glGetAttribLocation(litProgram, "aColor")
        aSnowMask = GLES20.glGetAttribLocation(litProgram, "aSnowMask")
        aGloss = GLES20.glGetAttribLocation(litProgram, "aGloss")
        aMatId = GLES20.glGetAttribLocation(litProgram, "aMatId")
        uSunDir = GLES20.glGetUniformLocation(litProgram, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(litProgram, "uSunColor")
        uAmbientSky = GLES20.glGetUniformLocation(litProgram, "uAmbientSky")
        uAmbientGround = GLES20.glGetUniformLocation(litProgram, "uAmbientGround")
        uFogColor = GLES20.glGetUniformLocation(litProgram, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(litProgram, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(litProgram, "uFogEnd")
        uSnowCover = GLES20.glGetUniformLocation(litProgram, "uSnowCover")
        uWetness = GLES20.glGetUniformLocation(litProgram, "uWetness")
        uTime = GLES20.glGetUniformLocation(litProgram, "uTime")
        uThunderFlash = GLES20.glGetUniformLocation(litProgram, "uThunderFlash")
        uFastShader = GLES20.glGetUniformLocation(litProgram, "uFastShader")
        uPointLight1Pos = GLES20.glGetUniformLocation(litProgram, "uPointLight1Pos")
        uPointLight1Color = GLES20.glGetUniformLocation(litProgram, "uPointLight1Color")
        uPointLight1Strength = GLES20.glGetUniformLocation(litProgram, "uPointLight1Strength")
        uPointLight2Pos = GLES20.glGetUniformLocation(litProgram, "uPointLight2Pos")
        uPointLight2Color = GLES20.glGetUniformLocation(litProgram, "uPointLight2Color")
        uPointLight2Strength = GLES20.glGetUniformLocation(litProgram, "uPointLight2Strength")
        uPointLight3Pos = GLES20.glGetUniformLocation(litProgram, "uPointLight3Pos")
        uPointLight3Color = GLES20.glGetUniformLocation(litProgram, "uPointLight3Color")
        uPointLight3Strength = GLES20.glGetUniformLocation(litProgram, "uPointLight3Strength")
        uIsShadowPass = GLES20.glGetUniformLocation(litProgram, "uIsShadowPass")
        uCameraPos = GLES20.glGetUniformLocation(litProgram, "uCameraPos")

        uVP = GLES20.glGetUniformLocation(unlitProgram, "uVP")
        uIsPoint = GLES20.glGetUniformLocation(unlitProgram, "uIsPoint")
        pAPos = GLES20.glGetAttribLocation(unlitProgram, "aPos")
        pAColor = GLES20.glGetAttribLocation(unlitProgram, "aColor")
        pAPointSize = GLES20.glGetAttribLocation(unlitProgram, "aPointSize")

        val atlasDefine = if (materialAtlasTexture != 0 && materialLutTexture != 0) "#define AVLU_MATERIAL_ATLAS\n" else ""
        modelLitProgram = Farm3DShaders.compileProgram(
            "#define AVLU_MODEL_UV_TEX\n" + Farm3DShaders.LIT_VERTEX_SHADER,
            "#define AVLU_MODEL_UV_TEX\n" + atlasDefine + Farm3DShaders.LIT_FRAGMENT_SHADER
        )
        if (modelLitProgram != 0) {
            mUMVP = GLES20.glGetUniformLocation(modelLitProgram, "uMVP")
            mUModel = GLES20.glGetUniformLocation(modelLitProgram, "uModel")
            mUNormalMat = GLES20.glGetUniformLocation(modelLitProgram, "uNormalMat")
            mAPos = GLES20.glGetAttribLocation(modelLitProgram, "aPos")
            mANormal = GLES20.glGetAttribLocation(modelLitProgram, "aNormal")
            mAColor = GLES20.glGetAttribLocation(modelLitProgram, "aColor")
            mASnowMask = GLES20.glGetAttribLocation(modelLitProgram, "aSnowMask")
            mAGloss = GLES20.glGetAttribLocation(modelLitProgram, "aGloss")
            mAMatId = GLES20.glGetAttribLocation(modelLitProgram, "aMatId")
            mATexCoord = GLES20.glGetAttribLocation(modelLitProgram, "aTexCoord")
            mUModelTex = GLES20.glGetUniformLocation(modelLitProgram, "uModelTex")
            mUHasModelTex = GLES20.glGetUniformLocation(modelLitProgram, "uHasModelTex")
            mUModelTint = GLES20.glGetUniformLocation(modelLitProgram, "uModelTint")
            mUAlphaCutoff = GLES20.glGetUniformLocation(modelLitProgram, "uAlphaCutoff")
            mUWindSway = GLES20.glGetUniformLocation(modelLitProgram, "uWindSway")
            mUWindTime = GLES20.glGetUniformLocation(modelLitProgram, "uWindTime")
            mUVpMat = GLES20.glGetUniformLocation(modelLitProgram, "uVP")
            mUPlayerBend = GLES20.glGetUniformLocation(modelLitProgram, "uPlayerBend")
            if (materialAtlasTexture != 0 && materialLutTexture != 0) {
                mUMaterialAtlas = GLES20.glGetUniformLocation(modelLitProgram, "uMaterialAtlas")
                mUMaterialLut = GLES20.glGetUniformLocation(modelLitProgram, "uMaterialLut")
                mUAtlasGrid = GLES20.glGetUniformLocation(modelLitProgram, "uAtlasGrid")
            } else {
                mUMaterialAtlas = -1; mUMaterialLut = -1; mUAtlasGrid = -1
            }
            mUSunDir = GLES20.glGetUniformLocation(modelLitProgram, "uSunDir")
            mUSunColor = GLES20.glGetUniformLocation(modelLitProgram, "uSunColor")
            mUAmbientSky = GLES20.glGetUniformLocation(modelLitProgram, "uAmbientSky")
            mUAmbientGround = GLES20.glGetUniformLocation(modelLitProgram, "uAmbientGround")
            mUFogColor = GLES20.glGetUniformLocation(modelLitProgram, "uFogColor")
            mUFogStart = GLES20.glGetUniformLocation(modelLitProgram, "uFogStart")
            mUFogEnd = GLES20.glGetUniformLocation(modelLitProgram, "uFogEnd")
            mUSnowCover = GLES20.glGetUniformLocation(modelLitProgram, "uSnowCover")
            mUWetness = GLES20.glGetUniformLocation(modelLitProgram, "uWetness")
            mUTime = GLES20.glGetUniformLocation(modelLitProgram, "uTime")
            mUThunderFlash = GLES20.glGetUniformLocation(modelLitProgram, "uThunderFlash")
            mUFastShader = GLES20.glGetUniformLocation(modelLitProgram, "uFastShader")
            mUIsShadowPass = GLES20.glGetUniformLocation(modelLitProgram, "uIsShadowPass")
            mUCameraPos = GLES20.glGetUniformLocation(modelLitProgram, "uCameraPos")
            mUPointLight1Pos = GLES20.glGetUniformLocation(modelLitProgram, "uPointLight1Pos")
            mUPointLight1Color = GLES20.glGetUniformLocation(modelLitProgram, "uPointLight1Color")
            mUPointLight1Strength = GLES20.glGetUniformLocation(modelLitProgram, "uPointLight1Strength")
            mUPointLight2Pos = GLES20.glGetUniformLocation(modelLitProgram, "uPointLight2Pos")
            mUPointLight2Color = GLES20.glGetUniformLocation(modelLitProgram, "uPointLight2Color")
            mUPointLight2Strength = GLES20.glGetUniformLocation(modelLitProgram, "uPointLight2Strength")
            mUPointLight3Pos = GLES20.glGetUniformLocation(modelLitProgram, "uPointLight3Pos")
            mUPointLight3Color = GLES20.glGetUniformLocation(modelLitProgram, "uPointLight3Color")
            mUPointLight3Strength = GLES20.glGetUniformLocation(modelLitProgram, "uPointLight3Strength")
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        // Tightened near/far ratio (2.0..85.0) eliminates rug & blob shadow Z-fighting on 16-bit depth buffers!
        val near = if (customizeCameraActive) 0.35f else 2.0f
        val far = if (customizeCameraActive) 150f else 85f
        lastProjNear = near
        lastProjCustomize = customizeCameraActive
        Matrix.perspectiveM(projMatrix, 0, 42f, aspect, near, far)
    }

    fun panByScreenPixels(dx: Float, dy: Float) {
        if (customizeCameraActive) return
        val scale = 0.028f / camZoom.coerceAtLeast(0.5f)
        val a = Math.toRadians(cameraYaw.toDouble())
        val c = cos(a).toFloat(); val sn = sin(a).toFloat()
        desiredCamX = (desiredCamX - (dx*c + dy*1.35f*sn) * scale).coerceIn(-20.5f, 11.5f)
        desiredCamZ = (desiredCamZ - (-dx*sn + dy*1.35f*c) * scale).coerceIn(-10.5f, 10.5f)
    }

    fun zoomByFactor(factor: Float) {
        if (!factor.isFinite() || factor <= 0f) return
        if (customizeCameraActive) {
            desiredDistance = (desiredDistance / factor).coerceIn(customizeMinDist, customizeMaxDist)
        } else {
            desiredZoom = (desiredZoom * factor).coerceIn(0.62f, 2.35f)
        }
    }

    fun focusCamera(wx: Float, wz: Float, zoom: Float) {
        if (customizeCameraActive) return
        desiredCamX = wx.coerceIn(-20.5f, 11.5f)
        desiredCamZ = wz.coerceIn(-10.5f, 10.5f)
        desiredZoom = zoom.coerceIn(0.62f, 2.35f)
    }

    fun captureCameraState(): CameraPoseSnapshot = CameraPoseSnapshot(
        targetX = desiredCamX,
        targetY = desiredCamY,
        targetZ = desiredCamZ,
        zoom = desiredZoom,
        yawDeg = cameraYaw,
        pitchDeg = desiredPitchDeg
    )

    fun enterCustomizeCamera(framing: CustomizeFraming) {
        if (!customizeCameraActive) {
            camDistance = 24.5f / camZoom.coerceAtLeast(0.55f)
        }
        customizeCameraActive = true
        customizeMinDist = framing.minDistance
        customizeMaxDist = framing.maxDistance
        lastIdealCustomizeDist = framing.distance.coerceAtLeast(0.5f)
        pendingCustomizeFraming = framing
        desiredCamX = framing.targetX
        desiredCamY = framing.targetY
        desiredCamZ = framing.targetZ
        desiredPitchDeg = framing.pitchDeg
        desiredDistance = framing.distance.coerceIn(framing.minDistance, framing.maxDistance)
        cameraYaw = normalizeCameraYaw(framing.yawDeg)
        boostFps(2.2f)
    }

    fun updateCustomizeFraming(framing: CustomizeFraming) {
        if (!customizeCameraActive) return
        pendingCustomizeFraming = framing
        customizeMinDist = framing.minDistance
        customizeMaxDist = framing.maxDistance
        if (activeCustomizeHandleKind == null) {
            desiredCamX = framing.targetX
            desiredCamY = framing.targetY
            desiredCamZ = framing.targetZ
            desiredPitchDeg = framing.pitchDeg
        }
        val prevIdeal = lastIdealCustomizeDist.coerceAtLeast(0.5f)
        val ratio = (framing.distance / prevIdeal).coerceIn(0.4f, 3.0f)
        lastIdealCustomizeDist = framing.distance.coerceAtLeast(0.5f)
        val scaled = desiredDistance * ratio
        desiredDistance = if (framing.distance > prevIdeal * 1.04f) {
            maxOf(scaled, framing.distance).coerceIn(framing.minDistance, framing.maxDistance)
        } else if (activeCustomizeHandleKind == null) {
            scaled.coerceIn(framing.minDistance, framing.maxDistance)
        } else {
            desiredDistance.coerceIn(framing.minDistance, framing.maxDistance)
        }
        boostFps(1.8f)
    }

    fun restoreCameraState(pose: CameraPoseSnapshot) {
        customizeCameraActive = false
        pendingCustomizeFraming = null
        desiredCamX = pose.targetX.coerceIn(-20.5f, 11.5f)
        desiredCamY = pose.targetY
        desiredCamZ = pose.targetZ.coerceIn(-10.5f, 10.5f)
        desiredZoom = pose.zoom.coerceIn(0.62f, 2.35f)
        desiredPitchDeg = pose.pitchDeg
        cameraYaw = normalizeCameraYaw(pose.yawDeg)
        boostFps(2.2f)
    }

    private fun currentRayInvVP(): FloatArray {
        val copy = FloatArray(16)
        synchronized(rayLock) {
            System.arraycopy(rayInvVPMatrix, 0, copy, 0, 16)
        }
        return copy
    }

    data class WallHitInfo(
        val wall: com.example.data.model.HouseWallSegment,
        val hitTNorm: Float,
        val isOpening: Boolean = false
    )

    fun rayCastGroundOnly(sx: Float, sy: Float): Farm3DHitResult.GroundHit? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val snap = state
        if (snap.selectedFloor >= 2) {
            val houseF2Cells = Farm3DWorld.houseElevatedFloor2Cells(snap.floorOverrides, snap.houseOffsetX, snap.houseOffsetZ)
            val topPickFloor = snap.selectedFloor.coerceIn(2, com.example.data.model.MAX_HOUSE_FLOORS)
            for (fl in topPickFloor downTo 2) {
                val fHouseY = Farm3DWorld.floorBaseY(fl, true)
                val fHouseHit = Farm3DWorld.intersectRayPlaneY(ray, fHouseY)
                if (fHouseHit != null) {
                    val hGx = kotlin.math.floor(fHouseHit.x).toInt()
                    val hGz = kotlin.math.floor(fHouseHit.z).toInt()
                    val hasFloorTile = snap.floorOverrides.any {
                        it.floor == fl && it.gx == hGx && it.gz == hGz && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE
                    } || (fl == 2 && Farm3DWorld.isInsideHouse(fHouseHit.x, fHouseHit.z, snap.houseOffsetX, snap.houseOffsetZ))
                    if (hasFloorTile) {
                        val inHouse = (hGx to hGz) in houseF2Cells ||
                            Farm3DWorld.isInsideHouse(fHouseHit.x, fHouseHit.z, snap.houseOffsetX, snap.houseOffsetZ)
                        return Farm3DHitResult.GroundHit(
                            fHouseHit.x.coerceIn(-13.8f, 13.8f),
                            fHouseHit.z.coerceIn(-12.6f, 12.6f),
                            if (inHouse) "house" else Farm3DWorld.zoneAtFloor(
                                fHouseHit.x, fHouseHit.z, floor = fl,
                                hox = snap.houseOffsetX, hoz = snap.houseOffsetZ,
                                box = snap.barnOffsetX, boz = snap.barnOffsetZ
                            ),
                            floor = fl
                        )
                    }
                }
                if (fl == 2) {
                    val customHeights = Farm3DWorld.activeCustomFloor1HeightsByCell.values.distinct()
                        .ifEmpty { listOf(Farm3DWorld.activeCustomFloor1Height) }
                    for (ch in customHeights) {
                        val f2CustomHit = Farm3DWorld.intersectRayPlaneY(ray, ch) ?: continue
                        val gx = kotlin.math.floor(f2CustomHit.x).toInt()
                        val gz = kotlin.math.floor(f2CustomHit.z).toInt()
                        val cellH = Farm3DWorld.activeCustomFloor1HeightsByCell[gx to gz] ?: Farm3DWorld.activeCustomFloor1Height
                        if (kotlin.math.abs(cellH - ch) > 0.02f) continue
                        val hasTile = (gx to gz) !in houseF2Cells && snap.floorOverrides.any {
                            it.floor == 2 && it.gx == gx && it.gz == gz && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE
                        }
                        if (hasTile) {
                            return Farm3DHitResult.GroundHit(
                                f2CustomHit.x.coerceIn(-13.8f, 13.8f),
                                f2CustomHit.z.coerceIn(-12.6f, 12.6f),
                                Farm3DWorld.zoneAtFloor(
                                    f2CustomHit.x, f2CustomHit.z, floor = 2,
                                    hox = snap.houseOffsetX, hoz = snap.houseOffsetZ,
                                    box = snap.barnOffsetX, boz = snap.barnOffsetZ
                                ),
                                floor = 2
                            )
                        }
                    }
                }
            }
            // Fall through to lower-floor/ground plane when user clicks empty/garden space outside upper slabs.
        }
        val houseHit = Farm3DWorld.intersectRayPlaneY(ray, Farm3DWorld.HOUSE_FLOOR_Y)
        if (houseHit != null) {
            val hGx = kotlin.math.floor(houseHit.x).toInt()
            val hGz = kotlin.math.floor(houseHit.z).toInt()
            if (Farm3DWorld.isInsideHouse(houseHit.x, houseHit.z, snap.houseOffsetX, snap.houseOffsetZ)) {
                return Farm3DHitResult.GroundHit(
                    houseHit.x.coerceIn(Farm3DWorld.HOUSE_MIN_X + snap.houseOffsetX + 0.55f, Farm3DWorld.HOUSE_MAX_X + snap.houseOffsetX - 0.55f),
                    houseHit.z.coerceIn(Farm3DWorld.HOUSE_MIN_Z + snap.houseOffsetZ + 0.55f, Farm3DWorld.HOUSE_MAX_Z + snap.houseOffsetZ - 0.45f),
                    "house"
                )
            } else if ((hGx to hGz) in Farm3DWorld.activeConcreteCells) {
                return Farm3DHitResult.GroundHit(
                    houseHit.x.coerceIn(-13.8f, 13.8f),
                    houseHit.z.coerceIn(-12.4f, 12.6f),
                    "garden"
                )
            }
        }
        val barnHit = Farm3DWorld.intersectRayPlaneY(ray, Farm3DWorld.BARN_FLOOR_Y)
        if (barnHit != null && Farm3DWorld.isInsideBarn(barnHit.x, barnHit.z, snap.barnOffsetX, snap.barnOffsetZ))
            return Farm3DHitResult.GroundHit(barnHit.x, barnHit.z, "barn")
        val groundHit = Farm3DWorld.intersectRayPlaneY(ray, 0f) ?: return null
        val clampedX = groundHit.x.coerceIn(-25.6f, 13.8f)
        val clampedZ = groundHit.z.coerceIn(-12.4f, 12.6f)
        return Farm3DHitResult.GroundHit(clampedX, clampedZ, Farm3DWorld.zoneAt(clampedX, clampedZ, snap.houseOffsetX, snap.houseOffsetZ, snap.barnOffsetX, snap.barnOffsetZ))
    }

    private fun isShowingRoof(snap: Farm3DSceneState): Boolean =
        !(snap.customizeActive && snap.customizeHideRoofs) && (
            snap.showRoofPreview ||
                snap.roofMode == "closed" ||
                (snap.roofMode == "cutaway" && snap.selectedRoofId != null)
            )

    fun rayCastDecorOnly(sx: Float, sy: Float): Farm3DHitResult.DecorHit? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val snap = state
        val showingRoof = isShowingRoof(snap)
        val visible = when {
            showingRoof -> snap.decorItems
            snap.selectedFloor >= 2 -> snap.decorItems.filter { it.floorLevel >= 2 }
            else -> snap.decorItems.filter { it.floorLevel <= 1 }
        }
        return nearestDecorHit(ray, visible)?.let { (decor, dist) ->
            val p = ray.origin + ray.dir * dist
            Farm3DHitResult.DecorHit(decor, p.x, p.z)
        }
    }

    private fun anchorWalls(snap: Farm3DSceneState): List<com.example.data.model.HouseWallSegment> {
        val editable = if (snap.useDynamicBaseWalls) {
            snap.customWalls
        } else {
            Farm3DWorld.shiftedDefaultHouseWalls(snap.houseOffsetX, snap.houseOffsetZ) + snap.customWalls
        }
        return editable + Farm3DWorld.shiftedDefaultBarnWalls(snap.barnOffsetX, snap.barnOffsetZ)
    }

    fun rayCastWallHit(sx: Float, sy: Float, includeBarnWalls: Boolean = false): WallHitInfo? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val snap = state
        val allWalls = if (includeBarnWalls) {
            anchorWalls(snap)
        } else if (snap.useDynamicBaseWalls) {
            snap.customWalls
        } else {
            Farm3DWorld.shiftedDefaultHouseWalls(snap.houseOffsetX, snap.houseOffsetZ) + snap.customWalls
        }
        val showingRoof = isShowingRoof(snap)
        val walls = when {
            showingRoof -> allWalls
            snap.selectedFloor <= 1 -> allWalls.filter { it.floor <= 1 }
            else -> allWalls.filter { it.floor >= 2 }
        }
        if (walls.isEmpty()) return null
        val effectiveMode = if (showingRoof) "closed" else snap.roofMode
        val heights = Farm3DWorld.customCutawayHeights(walls, effectiveMode, cameraYaw)
        val focusWallId = if (snap.customizeActive && !showingRoof) snap.customizeFocusWallId else null
        var best: WallHitInfo? = null
        var bestT = Float.MAX_VALUE
        for (seg in walls) {
            val minX = minOf(seg.x0, seg.x1) - 0.22f
            val maxX = maxOf(seg.x0, seg.x1) + 0.22f
            val minZ = minOf(seg.z0, seg.z1) - 0.22f
            val maxZ = maxOf(seg.z0, seg.z1) + 0.22f
            val baseY = wallBaseY(seg)
            val wallMode = if (seg.floor <= 1 && (snap.selectedFloor >= 2 || showingRoof)) "closed" else effectiveMode
            val wallH = when {
                seg.id.startsWith("bw_") -> Farm3DWorld.barnFixedWallHeight(seg.id, effectiveMode, cameraYaw, focusWallId)
                focusWallId != null -> if (seg.id == focusWallId) seg.height else 0.18f
                wallMode == "closed" -> seg.height
                else -> heights[seg.id] ?: Farm3DWorld.cutawayWallHeight(seg.id, wallMode, cameraYaw)
            }
            val t = Farm3DWorld.intersectRayAABB(
                ray,
                minX, baseY, minZ,
                maxX, baseY + wallH, maxZ
            )
            if (t != null && t < bestT) {
                bestT = t
                val pt = ray.origin + ray.dir * t
                val dx = seg.x1 - seg.x0
                val dz = seg.z1 - seg.z0
                val lenSq = dx * dx + dz * dz
                val hitTNorm = if (lenSq > 1e-4f) {
                    (((pt.x - seg.x0) * dx + (pt.z - seg.z0) * dz) / lenSq).coerceIn(0.18f, 0.82f)
                } else 0.5f
                best = WallHitInfo(seg, hitTNorm)
            }
        }
        return best
    }

    internal fun resolvedWallMount(decor: GardenDecor): WallMount? =
        resolveWallDecor(decor, anchorWalls(state))?.let { WallMount.decode(it.wallMount) }

    internal fun dragWallPoint(wallId: String, sx: Float, sy: Float): WallPlanePoint? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val wall = anchorWalls(state).firstOrNull { it.id == wallId } ?: return null
        return wallPlanePoint(ray,wall)
    }

    fun rayCastCustomWall(sx: Float, sy: Float): String? = rayCastWallHit(sx, sy)?.wall?.id

    /**
     * Strictly ray-casts door and window opening frames on walls so plain wall sections
     * can never be accidentally selected when editing openings.
     */
    fun rayCastOpeningHit(sx: Float, sy: Float, includeCutaway: Boolean = false): WallHitInfo? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val snap = state
        val allWalls = if (snap.useDynamicBaseWalls) {
            snap.customWalls
        } else {
            Farm3DWorld.shiftedDefaultHouseWalls(snap.houseOffsetX, snap.houseOffsetZ) + snap.customWalls
        }
        val showingRoof = isShowingRoof(snap)
        val walls = when {
            showingRoof -> allWalls
            snap.selectedFloor <= 1 -> allWalls.filter { it.floor <= 1 }
            else -> allWalls.filter { it.floor >= 2 }
        }
        val effectiveMode = if (showingRoof) "closed" else snap.roofMode
        val heights = Farm3DWorld.customCutawayHeights(walls, effectiveMode, cameraYaw)
        var structureLimit = Float.MAX_VALUE
        for (mesh in structurePickMeshes) mesh.hit(ray, structureLimit)?.let { structureLimit = it }
        var best: WallHitInfo? = null
        var bestT = Float.MAX_VALUE
        val allowCutawayDoors = includeCutaway || snap.showOpeningHighlights
        for (seg in walls) {
            val openings = seg.effectiveOpenings
            if (openings.isEmpty()) continue
            val baseY = wallBaseY(seg)
            for (op in openings) {
                val p = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningPlacement(seg, op, baseY)
                val halfSpan = p.width * 0.5f + 0.12f
                val depth = 0.42f
                val minX = if (p.isHorizontal) p.cx - halfSpan else p.cx - depth
                val maxX = if (p.isHorizontal) p.cx + halfSpan else p.cx + depth
                val minZ = if (p.isHorizontal) p.cz - depth else p.cz - halfSpan
                val maxZ = if (p.isHorizontal) p.cz + depth else p.cz + halfSpan
                val y0 = if (op.kind == "door") p.baseY else (p.baseY + p.sillHeight - 0.08f).coerceAtLeast(p.baseY)
                val y1 = if (op.kind == "door") p.baseY + p.height + 0.08f else p.baseY + p.sillHeight + p.height + 0.08f
                val hitT = Farm3DWorld.intersectRayAABB(ray, minX, y0, minZ, maxX, y1, maxZ)
                val wallMode = if (seg.floor <= 1 && (snap.selectedFloor >= 2 || showingRoof)) "closed" else effectiveMode
                val visibleHeight = if (wallMode == "closed") seg.height else (heights[seg.id] ?: Farm3DWorld.cutawayWallHeight(seg.id, wallMode, cameraYaw))
                if (!allowCutawayDoors && (visibleHeight < y0 - p.baseY + 0.1f || (op.kind == "door" && visibleHeight < 1f))) continue
                if (hitT != null && hitT <= structureLimit + 0.55f && hitT < bestT) {
                    bestT = hitT
                    best = WallHitInfo(seg, op.offset, true)
                }
            }
        }
        return best
    }

    data class WindowTapHit(
        val wall: com.example.data.model.HouseWallSegment,
        val windowIndex: Int,
        val groupIndex: Int,
        val hitT: Float
    )

    private fun decorTopHeightEstimate(decor: GardenDecor): Float {
        val id = decor.accessoryId
        // Pending-license prepared packs keep their real prepared height (od_tree reaches ~14.6 m)
        // so tall models are never clipped by the default estimates.
        val pendingH = com.example.data.model.PendingPackCatalog.topHeightFor(id)
            ?: com.example.data.model.InteriorCc0PackCatalog.topHeightFor(id)
        if (pendingH != null) {
            return (pendingH * decor.scale.toFloat().coerceIn(0.45f, 2.0f)).coerceAtLeast(0.40f)
        }
        val baseH = when (id) {
            "wardrobe", "retro_fridge", "bookshelf", "fireplace", "gazebo",
            "oak_tree", "cypress_tree", "pine_tree", "apple_tree", "tree_apple", "tree_orange",
            "tree_cherry", "tree_lemon", "tree_peach", "flower_arch",
            "maple_tree", "birch_tree",
            "common_tree_3", "common_tree_5", "pine_tree_1", "pine_tree_5", "twisted_tree_3",
            in PineVarietyCatalog.allCatalogIds(),
            in NatureVarietyCatalog.treeCatalogIds() -> 2.20f
            "dead_tree", "dead_tree_1" -> 1.50f
            "rock_medium_1", "rock_medium_2", "rock_medium_3" -> 1.00f
            "kitchen_counter", "dining_table", "kitchen_bar", "stove", "tv_stand" -> 0.90f
            else -> 0.68f
        }
        return (baseH * decor.scale.toFloat().coerceIn(0.45f, 2.0f)).coerceAtLeast(0.40f)
    }

    private fun tryQueueHeldToolGlb(
        heldProp: String,
        handPos: Vec3,
        handMat: FloatArray?,
        yawDeg: Float,
        isGrippedTool: Boolean,
        isSweepingTool: Boolean
    ): Boolean {
        if (modelLitProgram == 0) return false
        val toolSpec = InteriorCc0ModelSpecs.heldToolModelMap[heldProp] ?: return false
        val modelSpec = Farm3DModelCatalog.specFor(toolSpec.modelId) ?: return false
        val asset = gltfCache.getOrRequestAsync(modelSpec, textureAssets) { boostFps(0.8f) } ?: return false
        val m = FloatArray(16)
        if (isGrippedTool && handMat != null) {
            System.arraycopy(handMat, 0, m, 0, 16)
            Matrix.rotateM(m, 0, 180f, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, 135f, 1f, 0f, 0f)
        } else {
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, handPos.x, handPos.y, handPos.z)
            Matrix.rotateM(m, 0, yawDeg, 0f, 1f, 0f)
            if (isSweepingTool) Matrix.rotateM(m, 0, -22f, 1f, 0f, 0f)
        }
        if (toolSpec.offsetX != 0f || toolSpec.offsetY != 0f || toolSpec.offsetZ != 0f) {
            Matrix.translateM(m, 0, toolSpec.offsetX, toolSpec.offsetY, toolSpec.offsetZ)
        }
        if (toolSpec.rotYDeg != 0f) Matrix.rotateM(m, 0, toolSpec.rotYDeg, 0f, 1f, 0f)
        if (toolSpec.rotXDeg != 0f) Matrix.rotateM(m, 0, toolSpec.rotXDeg, 1f, 0f, 0f)
        if (toolSpec.rotZDeg != 0f) Matrix.rotateM(m, 0, toolSpec.rotZDeg, 0f, 0f, 1f)
        if (toolSpec.scale != 1f) Matrix.scaleM(m, 0, toolSpec.scale, toolSpec.scale, toolSpec.scale)
        activeHeldToolDraws.add(HeldToolGltfDraw(asset, m))
        return true
    }

    /**
     * Builds the world matrix for a CC0 GLB door/window leaf. [hingeLocalX] is the hinge pivot in
     * opening space (±width/2), so rotating around it swings the leaf like the parametric door
     * (local X along wall, local +Z = outwardSign outward normal after the -90° vertical wall turn).
     */
    private fun buildOpeningModelMatrix(
        out: FloatArray,
        cx: Float,
        baseY: Float,
        cz: Float,
        horizontal: Boolean,
        hingeLocalX: Float,
        sweepDeg: Float,
        scaleX: Float,
        scaleY: Float,
        scaleZ: Float
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, cx, baseY, cz)
        if (!horizontal) Matrix.rotateM(out, 0, -90f, 0f, 1f, 0f)
        Matrix.translateM(out, 0, hingeLocalX, 0f, 0f)
        Matrix.rotateM(out, 0, sweepDeg, 0f, 1f, 0f)
        Matrix.translateM(out, 0, -hingeLocalX, 0f, 0f)
        Matrix.scaleM(out, 0, scaleX, scaleY, scaleZ)
    }

    /** Splits a double-door GLB into its negative-X (left) and positive-X (right) leaf primitives. */
    private fun splitOpeningLeafPrimitives(asset: PreparedGltfAsset): Pair<IntArray, IntArray>? {
        if (asset.primitives.size < 2) return null
        val left = ArrayList<Int>(2)
        val right = ArrayList<Int>(2)
        for ((idx, prim) in asset.primitives.withIndex()) {
            val v = prim.vertices15
            var sumX = 0f
            var count = 0
            var i = 0
            while (i + 2 < v.size) {
                sumX += v[i]
                count++
                i += PreparedGltfPrimitive.FLOATS_PER_VERTEX
            }
            if (count == 0) continue
            if (sumX / count < 0f) left.add(idx) else right.add(idx)
        }
        if (left.isEmpty() || right.isEmpty()) return null
        return left.toIntArray() to right.toIntArray()
    }

    private fun tryQueueOpeningGlb(
        kind: String,
        style: com.example.data.model.OpeningStyle,
        cx: Float,
        cz: Float,
        baseY: Float,
        horizontal: Boolean,
        width: Float,
        height: Float,
        progress: Float,
        outwardSign: Float = 1f
    ): Boolean {
        if (modelLitProgram == 0) return false
        val modelSpec = Farm3DModelCatalog.specFor(style.modelId) ?: return false
        val asset = gltfCache.getOrRequestAsync(modelSpec, textureAssets) { boostFps(0.8f) } ?: return false
        val sx = (width / style.widthMeters.coerceAtLeast(0.01f)).coerceIn(0.05f, 6f)
        val sy = (height / style.heightMeters.coerceAtLeast(0.01f)).coerceIn(0.05f, 6f)
        val sz = ((sx + sy) * 0.5f).coerceAtLeast(0.05f)
        val p = progress.coerceIn(0f, 1f)
        val white = Rgba(1f, 1f, 1f, 1f)
        if (kind == "window") {
            val m = FloatArray(16)
            // Fused frame+glass GLB window: swing whole panel outward about its outer vertical edge.
            val sweep = -outwardSign * p * 80f
            buildOpeningModelMatrix(m, cx, baseY, cz, horizontal, -width * 0.5f, sweep, sx, sy, sz)
            activeOpeningDraws.add(OpeningGltfDraw(asset, m, tint = white))
            return true
        }
        if (style.leafCount >= 2) {
            val split = splitOpeningLeafPrimitives(asset)
            if (split != null) {
                val leftM = FloatArray(16)
                buildOpeningModelMatrix(leftM, cx, baseY, cz, horizontal, -width * 0.5f, p * 100f, sx, sy, sz)
                activeOpeningDraws.add(OpeningGltfDraw(asset, leftM, split.first, white))
                val rightM = FloatArray(16)
                buildOpeningModelMatrix(rightM, cx, baseY, cz, horizontal, width * 0.5f, -p * 100f, sx, sy, sz)
                activeOpeningDraws.add(OpeningGltfDraw(asset, rightM, split.second, white))
                return true
            }
        }
        val m = FloatArray(16)
        buildOpeningModelMatrix(m, cx, baseY, cz, horizontal, -width * 0.5f, p * 100f, sx, sy, sz)
        activeOpeningDraws.add(OpeningGltfDraw(asset, m, tint = white))
        return true
    }

    /**
     * Yeni Paket Faz 2 — GLB perde primitive'lerini rod (ince, Y aralığı dar) ve
     * drape (Y aralığı yükseklik kabasını kaplar) olarak sınıflandırır.
     */
    private fun curtainRodAndDrapePrimitiveIndices(asset: PreparedGltfAsset): Pair<IntArray, IntArray>? {
        if (asset.primitives.isEmpty()) return null
        val totalH = asset.normalizedBounds.height
        val rod = ArrayList<Int>(2)
        val drape = ArrayList<Int>(2)
        for ((idx, prim) in asset.primitives.withIndex()) {
            val v = prim.vertices15
            var minY = Float.POSITIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            var i = 0
            while (i + 2 < v.size) {
                val y = v[i + 1]
                if (y < minY) minY = y
                if (y > maxY) maxY = y
                i += PreparedGltfPrimitive.FLOATS_PER_VERTEX
            }
            if ((maxY - minY) > totalH * 0.30f) drape.add(idx) else rod.add(idx)
        }
        if (rod.isEmpty() && drape.isEmpty()) return null
        return rod.toIntArray() to drape.toIntArray()
    }

    /**
     * Yeni Paket Faz 2 — GLB perdeyi per-frame kuyruklar: rod instance matrisiyle,
     * drape açıkken yukarı toplanmış (bunch) büzülmüş matrisle. Statik pass bu
     * GLB'yi zaten atlıyor (curtainGlbPropIds), buradaki draws opening pipeline'ında çizilir.
     */
    private fun queueCurtainGlbDraw(
        decor: GardenDecor,
        asset: PreparedGltfAsset,
        openProgress: Float,
        wx: Float,
        wz: Float,
        fy: Float
    ) {
        val split = curtainRodAndDrapePrimitiveIndices(asset) ?: return
        val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
        val cSpec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val xf = InteriorCc0ModelSpecs.visualTransformFor(decor.accessoryId, 0, 1f)
        val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
        val sx = s * cSpec.widthScale * (xf?.scaleX ?: 1f)
        val sy = s * cSpec.heightScale * (xf?.scaleY ?: 1f)
        val sz = s * cSpec.depthScale * (xf?.scaleZ ?: 1f)
        val effRot = decor.rotationDeg.toFloat() + (xf?.yawOffsetDeg ?: 0f)
        val effSx = if (decor.flipX) -sx else sx
        val white = Rgba(1f, 1f, 1f, 1f)
        val totalH = asset.normalizedBounds.height
        val base = FloatArray(16)
        Matrix.setIdentityM(base, 0)
        Matrix.translateM(base, 0, wx, fy, wz)
        if (effRot != 0f) Matrix.rotateM(base, 0, effRot, 0f, 1f, 0f)
        Matrix.scaleM(base, 0, effSx, sy, sz)
        if (split.first.isNotEmpty()) {
            activeOpeningDraws.add(OpeningGltfDraw(asset, base.copyOf(), split.first, white))
        }
        if (split.second.isNotEmpty()) {
            val p = openProgress.coerceIn(0f, 1f)
            val drape = FloatArray(16)
            System.arraycopy(base, 0, drape, 0, 16)
            val sqY = 1f - 0.72f * p
            val offY = (1f - sqY) * totalH * 0.45f
            Matrix.translateM(drape, 0, 0f, offY, 0f)
            Matrix.scaleM(drape, 0, 1f, sqY, 1f)
            activeOpeningDraws.add(OpeningGltfDraw(asset, drape, split.second, white))
        }
    }

    private fun ensureWindowObstacleCache(snap: Farm3DSceneState) {
        val key = arrayOf<Any?>(
            snap.useDynamicBaseWalls,
            snap.houseOffsetX,
            snap.houseOffsetZ,
            snap.barnOffsetX,
            snap.barnOffsetZ,
            lastCustomWallsHash,
            lastDecorObsHash
        ).contentHashCode()
        if (key == lastWindowObsHash) return
        lastWindowObsHash = key
        windowObstacleAABBsCache.clear()
        val staticWalls = if (snap.useDynamicBaseWalls) {
            Farm3DWorld.staticNonHouseWalls
        } else {
            Farm3DWorld.baseWallsWithOffsets(snap.houseOffsetX, snap.houseOffsetZ, snap.barnOffsetX, snap.barnOffsetZ)
        }
        for (w in staticWalls) {
            windowObstacleAABBsCache.add(
                floatArrayOf(w.minX, 0f, w.minZ, w.maxX, Farm3DWorld.WALL_HEIGHT + Farm3DWorld.HOUSE_FLOOR_Y, w.maxZ)
            )
        }
        for (w in snap.customWalls) {
            val wBase = if (w.id.startsWith("hw_")) Farm3DWorld.HOUSE_FLOOR_Y else 0f
            val hT = Farm3DWorld.WALL_THICKNESS * 0.5f
            windowObstacleAABBsCache.add(
                floatArrayOf(
                    minOf(w.x0, w.x1) - hT,
                    wBase,
                    minOf(w.z0, w.z1) - hT,
                    maxOf(w.x0, w.x1) + hT,
                    wBase + FarmWallGeometry.clampWallHeight(w.height),
                    maxOf(w.z0, w.z1) + hT
                )
            )
        }
        for ((d, box) in decorObstacleCache) {
            val fy = Farm3DWorld.floorYAt(Farm3DWorld.normToWorldX(d.posX), Farm3DWorld.normToWorldZ(d.posY))
            val mount = WallMount.decode(d.wallMount)
            val minY = if (mount != null) fy + mount.bottom else fy
            val topY = minY + decorTopHeightEstimate(d)
            windowObstacleAABBsCache.add(floatArrayOf(box.minX, minY, box.minZ, box.maxX, topY, box.maxZ))
        }
    }

    private fun computeWindowSafeSwing(
        p: com.example.data.model.ModelCustomizationCatalog.ResolvedOpeningPlacement,
        outwardSign: Float,
        spec: com.example.data.model.WindowSpec
    ): Float {
        if (spec.type == com.example.data.model.WindowType.SLIDING) return 1f
        val maxSpan = when (spec.type) {
            com.example.data.model.WindowType.FOLDING -> (p.width / 2f).coerceIn(0.32f, 0.85f)
            com.example.data.model.WindowType.PANORAMIC -> (p.width * 0.30f).coerceIn(0.34f, 0.72f)
            else -> (p.width * 0.5f).coerceIn(0.30f, 0.85f)
        }
        return com.example.data.model.ModularWindowGeometry.computeSafeSwingFactorFromAABBs(
            cx = p.cx,
            cz = p.cz,
            baseY = p.baseY,
            sillHeight = p.sillHeight,
            isHorizontal = p.isHorizontal,
            outwardSign = outwardSign,
            spec = spec,
            maxPanelSpan = maxSpan,
            obstacleAABBs = windowObstacleAABBsCache
        )
    }

    /** Ray-casts visible modular window panels/casing at their actual animated poses so open air voids never intercept ghost taps. */
    fun rayCastWindowTapHit(sx: Float, sy: Float): WindowTapHit? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val snap = state
        val showingRoof = isShowingRoof(snap)
        val effectiveMode = if (showingRoof) "closed" else snap.roofMode
        if (!isDoorVisibleInRoofMode(effectiveMode)) return null
        ensureWindowObstacleCache(snap)
        val allWalls = if (snap.useDynamicBaseWalls) {
            snap.customWalls
        } else {
            Farm3DWorld.shiftedDefaultHouseWalls(snap.houseOffsetX, snap.houseOffsetZ) + snap.customWalls
        }
        val walls = when {
            showingRoof -> allWalls
            snap.selectedFloor <= 1 -> allWalls.filter { it.floor <= 1 }
            else -> allWalls.filter { it.floor >= 2 }
        }
        val heights = Farm3DWorld.customCutawayHeights(walls, effectiveMode, cameraYaw)
        val winTopology = wallTopologyFor(walls, snap.houseOffsetX, snap.houseOffsetZ)
        var structureLimit = Float.MAX_VALUE
        for (mesh in structurePickMeshes) mesh.hit(ray, structureLimit)?.let { structureLimit = it }
        var best: WindowTapHit? = null
        var bestT = Float.MAX_VALUE
        for (seg in walls) {
            val wallLen = hypot(seg.x1 - seg.x0, seg.z1 - seg.z0)
            if (wallLen < 1.25f) continue
            val wallMode = if (seg.floor <= 1 && (snap.selectedFloor >= 2 || showingRoof)) "closed" else effectiveMode
            val visibleHeight = if (wallMode == "closed") FarmWallGeometry.clampWallHeight(seg.height) else (heights[seg.id] ?: Farm3DWorld.cutawayWallHeight(seg.id, wallMode, cameraYaw))
            if (visibleHeight <= 2.35f) continue
            val windows = seg.effectiveOpenings.filter { it.kind == "window" }.sortedBy { it.offset }
            if (windows.isEmpty()) continue
            val baseY = wallBaseY(seg)
            val segCls = winTopology[seg.id]
            for ((wIdx, op) in windows.withIndex()) {
                val p = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningPlacement(seg, op, baseY)
                val winSpec = com.example.data.model.ModelCustomSpec.decode(op.customSpec).windowSpec
                val fallbackOut = Farm3DModularWindowRenderer.outwardSignForOpening(
                    p.cx, p.cz, p.isHorizontal, snap.houseOffsetX, snap.houseOffsetZ
                )
                val outward = segCls?.outwardSignAtOffset(op.offset, p.isHorizontal, fallbackOut) ?: fallbackOut
                val baseKey = com.example.data.model.ModularWindowGeometry.windowBaseKey(seg.id, op, wIdx)
                val safeSwing = computeWindowSafeSwing(p, outward, winSpec)
                val layout = com.example.data.model.ModularWindowGeometry.computeLayout(
                    outerWidth = p.width,
                    outerHeight = p.height,
                    sillHeight = p.sillHeight,
                    spec = winSpec,
                    outwardSign = outward,
                    baseY = p.baseY,
                    isExteriorWall = FarmWallTopology.isOpeningExterior(seg, op.offset, segCls),
                    groupProgress = { g ->
                        val gKey = com.example.data.model.ModularWindowGeometry.groupKey(baseKey, g)
                        windowProgress[gKey] ?: if (g == 0) windowProgress[baseKey] ?: 0f else 0f
                    },
                    maxSwingFactor = safeSwing
                )
                val localRay = worldRayToWindowLocal(ray, p.cx, layout.innerBaseY, p.cz, p.isHorizontal)
                val hit = com.example.data.model.ModularWindowGeometry.rayIntersectPanelsLocal(
                    originX = localRay.origin.x,
                    originY = localRay.origin.y,
                    originZ = localRay.origin.z,
                    dirX = localRay.dir.x,
                    dirY = localRay.dir.y,
                    dirZ = localRay.dir.z,
                    layout = layout,
                    wallThickness = Farm3DWorld.WALL_THICKNESS
                )
                if (hit != null && hit.distance <= structureLimit + 0.22f && hit.distance < bestT) {
                    bestT = hit.distance
                    best = WindowTapHit(seg, wIdx, hit.groupIndex, hit.distance)
                }
            }
        }
        return best
    }

    fun setActiveCustomizeHandle(kind: CustomizeHandleKind?) {
        val prev = activeCustomizeHandleKind
        activeCustomizeHandleKind = kind
        if (prev != null && kind == null && customizeCameraActive) {
            pendingCustomizeFraming?.let { framing ->
                desiredCamX = framing.targetX
                desiredCamY = framing.targetY
                desiredCamZ = framing.targetZ
                desiredPitchDeg = framing.pitchDeg
            }
        }
        boostFps(0.8f)
    }

    fun getCustomizeFrame(): CustomizeGizmoFrame? = activeCustomizeFrame

    fun screenRay(sx: Float, sy: Float): Ray3D? =
        Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP())

    fun hitTestCustomizeHandle(sx: Float, sy: Float, captureRadiusPx: Float): CustomizeHandle? {
        val handles = activeCustomizeHandles
        if (handles.isEmpty() || viewportW <= 0 || viewportH <= 0) return null
        val vpCopy = FloatArray(16)
        synchronized(rayLock) { System.arraycopy(rayVPMatrix, 0, vpCopy, 0, 16) }
        val clip = FloatArray(4)
        var best: CustomizeHandle? = null
        var bestDist = captureRadiusPx
        for (h in handles) {
            val pos = floatArrayOf(h.tipWorld.x, h.tipWorld.y, h.tipWorld.z, 1f)
            Matrix.multiplyMV(clip, 0, vpCopy, 0, pos, 0)
            if (clip[3] <= 0.05f) continue
            val ndcX = clip[0] / clip[3]
            val ndcY = clip[1] / clip[3]
            if (ndcX !in -1.15f..1.15f || ndcY !in -1.15f..1.15f) continue
            val px = (ndcX * 0.5f + 0.5f) * viewportW
            val py = (0.5f - ndcY * 0.5f) * viewportH
            val d = hypot(sx - px, sy - py)
            if (d <= bestDist) {
                bestDist = d
                best = h
            }
        }
        return best
    }

    fun setActiveWallEditHandle(kind: WallEditHandleKind?, previewDelta: Float = 0f) {
        activeWallEditHandleKind = kind
        activeWallHandlePreviewDelta = if (kind == null) 0f else previewDelta
        boostFps(0.8f)
    }

    fun hitTestWallEditHandle(sx: Float, sy: Float, captureRadiusPx: Float): WallEditHandle? {
        val handles = activeWallEditHandles
        if (handles.isEmpty() || viewportW <= 0 || viewportH <= 0) return null
        val vpCopy = FloatArray(16)
        synchronized(rayLock) { System.arraycopy(rayVPMatrix, 0, vpCopy, 0, 16) }
        val clip = FloatArray(4)
        var best: WallEditHandle? = null
        var bestDist = captureRadiusPx
        for (h in handles) {
            val pos = floatArrayOf(h.tipWorld.x, h.tipWorld.y, h.tipWorld.z, 1f)
            Matrix.multiplyMV(clip, 0, vpCopy, 0, pos, 0)
            if (clip[3] <= 0.05f) continue
            val ndcX = clip[0] / clip[3]
            val ndcY = clip[1] / clip[3]
            if (ndcX !in -1.15f..1.15f || ndcY !in -1.15f..1.15f) continue
            val px = (ndcX * 0.5f + 0.5f) * viewportW
            val py = (0.5f - ndcY * 0.5f) * viewportH
            val d = hypot(sx - px, sy - py)
            if (d <= bestDist) {
                bestDist = d
                best = h
            }
        }
        return best
    }

    fun setActiveRoofEdgeHandle(edgeIndex: Int?, previewDeltaM: Float = 0f) {
        activeRoofEdgeIndex = edgeIndex
        activeRoofEdgePreviewDelta = if (edgeIndex == null) 0f else previewDeltaM
        boostFps(1.2f)
    }

    fun hitTestRoofEdgeHandle(sx: Float, sy: Float, captureRadiusPx: Float): FarmRoofPolygon.RoofEdgeArrowHandle? {
        val handles = activeRoofEdgeHandles
        if (handles.isEmpty() || viewportW <= 0 || viewportH <= 0) return null
        val vpCopy = FloatArray(16)
        synchronized(rayLock) { System.arraycopy(rayVPMatrix, 0, vpCopy, 0, 16) }
        val clip = FloatArray(4)
        var best: FarmRoofPolygon.RoofEdgeArrowHandle? = null
        var bestDist = captureRadiusPx
        for (h in handles) {
            val midX = (h.anchorWorld.x + h.tipWorld.x) * 0.5f
            val midY = (h.anchorWorld.y + h.tipWorld.y) * 0.5f
            val midZ = (h.anchorWorld.z + h.tipWorld.z) * 0.5f
            val candidates = arrayOf(
                floatArrayOf(h.tipWorld.x, h.tipWorld.y, h.tipWorld.z, 1f),
                floatArrayOf(midX, midY, midZ, 1f),
                floatArrayOf(h.tipWorld.x + h.dirWorld.x * 0.14f, h.tipWorld.y, h.tipWorld.z + h.dirWorld.z * 0.14f, 1f)
            )
            for (pos in candidates) {
                Matrix.multiplyMV(clip, 0, vpCopy, 0, pos, 0)
                if (clip[3] <= 0.05f) continue
                val ndcX = clip[0] / clip[3]
                val ndcY = clip[1] / clip[3]
                if (ndcX !in -1.15f..1.15f || ndcY !in -1.15f..1.15f) continue
                val px = (ndcX * 0.5f + 0.5f) * viewportW
                val py = (0.5f - ndcY * 0.5f) * viewportH
                val d = hypot(sx - px, sy - py)
                if (d <= bestDist) {
                    bestDist = d
                    best = h
                }
            }
        }
        return best
    }

    fun rayCastCustomRoof(sx: Float, sy: Float, includeHidden: Boolean = false): com.example.data.model.CustomRoofSpec? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val snap = state
        if (snap.houseRoofs.isEmpty() || snap.roofMode == "open" || snap.roofMode == "full_cutaway") return null
        var visibleLimit = Float.MAX_VALUE
        for (mesh in structurePickMeshes) mesh.hit(ray, visibleLimit)?.let { visibleLimit = it }
        val visible = roofPickMeshes.mapNotNull { (roof, mesh) ->
            mesh.hit(ray, visibleLimit + 0.03f)?.let { RayCandidate(roof, it) }
        }
        val visibleRoof = pickClosestUnoccludedCandidate(visibleLimit + 0.04f, visible)
        if (visibleRoof != null || !includeHidden || snap.roofMode != "cutaway") return visibleRoof
        var best: com.example.data.model.CustomRoofSpec? = null
        var bestT = Float.MAX_VALUE
        for (roof in snap.houseRoofs) {
            if (roof.style == "none") continue
            val isElevated = roof.floor >= 2 || snap.floorOverrides.any {
                it.floor >= 2 && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE &&
                    (it.gx + 0.5f) in (roof.minX - 0.3f)..(roof.maxX + 0.3f) &&
                    (it.gz + 0.5f) in (roof.minZ - 0.3f)..(roof.maxZ + 0.3f)
            }
            val base = Farm3DWorld.roofBaseYForRect(
                minX = roof.minX,
                minZ = roof.minZ,
                maxX = roof.maxX,
                maxZ = roof.maxZ,
                isBaseHouse = roof.id == com.example.data.model.BASE_HOUSE_ROOF_ID,
                isFloor2 = isElevated
            )
            val top = base + if (roof.style == "flat") 0.24f else if (roof.id == com.example.data.model.BASE_HOUSE_ROOF_ID) 2.65f else 1.75f
            val t = Farm3DWorld.intersectRayAABB(
                ray,
                roof.minX - 0.35f, base - 0.12f, roof.minZ - 0.35f,
                roof.maxX + 0.35f, top, roof.maxZ + 0.35f
            )
            if (t != null && t < bestT) {
                bestT = t
                best = roof
            }
        }
        return best
    }

    fun rayCastFloorCell(sx: Float, sy: Float): Pair<Int, Int>? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val snap = state
        if (snap.selectedFloor >= 2) {
            val houseF2Cells = Farm3DWorld.houseElevatedFloor2Cells(snap.floorOverrides, snap.houseOffsetX, snap.houseOffsetZ)
            val hHit = Farm3DWorld.intersectRayPlaneY(ray, Farm3DWorld.floorBaseY(2, true))
            if (hHit != null) {
                val gx = kotlin.math.floor(hHit.x).toInt()
                val gz = kotlin.math.floor(hHit.z).toInt()
                val key = com.example.data.model.floorTileKey(gx, gz, 2)
                if ((gx to gz) in houseF2Cells &&
                    snap.floorOverrides.any { it.key() == key && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE }
                ) {
                    return gx to gz
                }
            }
            val customHeights = Farm3DWorld.activeCustomFloor1HeightsByCell.values.distinct()
                .ifEmpty { listOf(Farm3DWorld.activeCustomFloor1Height) }
            for (ch in customHeights) {
                val cHit = Farm3DWorld.intersectRayPlaneY(ray, ch) ?: continue
                val gx = kotlin.math.floor(cHit.x).toInt()
                val gz = kotlin.math.floor(cHit.z).toInt()
                val cellH = Farm3DWorld.activeCustomFloor1HeightsByCell[gx to gz] ?: Farm3DWorld.activeCustomFloor1Height
                if (kotlin.math.abs(cellH - ch) > 0.02f) continue
                val key = com.example.data.model.floorTileKey(gx, gz, 2)
                if ((gx to gz) !in houseF2Cells &&
                    snap.floorOverrides.any { it.key() == key && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE }
                ) {
                    return gx to gz
                }
            }
            return null
        }
        val hit = Farm3DWorld.intersectRayPlaneY(ray, Farm3DWorld.HOUSE_FLOOR_Y) ?: return null
        val gx = kotlin.math.floor(hit.x).toInt()
        val gz = kotlin.math.floor(hit.z).toInt()
        val key = com.example.data.model.floorTileKey(gx, gz, 1)
        val override = snap.floorOverrides.firstOrNull { it.key() == key }
        val exists = override?.let { it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE }
            ?: (Farm3DWorld.defaultFloorStyle(gx, gz, snap.houseOffsetX, snap.houseOffsetZ, snap.floorStyles, snap.houseHasHall) != null ||
                Farm3DWorld.computeEnclosedConcreteCells(snap.customWalls.filter { it.floor <= 1 }, snap.houseOffsetX, snap.houseOffsetZ, snap.barnOffsetX, snap.barnOffsetZ)
                    .any { kotlin.math.floor(it.first).toInt() == gx && kotlin.math.floor(it.second).toInt() == gz })
        return if (exists) gx to gz else null
    }

    private fun hasCustomFloorCellAt(wx: Float, wz: Float, snap: Farm3DSceneState): Boolean {
        val gx = kotlin.math.floor(wx).toInt()
        val gz = kotlin.math.floor(wz).toInt()
        val key = "${gx}_${gz}"
        val override = snap.floorOverrides.firstOrNull { it.key() == key }
        return override?.let { it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE }
            ?: ((Farm3DWorld.isInsideHouse(wx, wz, snap.houseOffsetX, snap.houseOffsetZ) &&
                Farm3DWorld.defaultFloorStyle(gx, gz, snap.houseOffsetX, snap.houseOffsetZ, snap.floorStyles, snap.houseHasHall) != null) ||
                (gx to gz) in audioEnclosedCells)
    }

    fun rayCastBuildingStructure(sx: Float, sy: Float): String? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val snap = state
        val wallHit = rayCastWallHit(sx, sy)
        if (wallHit != null) {
            return if (wallHit.wall.id.startsWith("hw_")) "house" else "wall:${wallHit.wall.id}"
        }
        val roofMaxY = if (snap.roofMode == "closed") 5.2f else 3.5f
        val houseT = Farm3DWorld.intersectRayAABB(
            ray,
            Farm3DWorld.HOUSE_MIN_X + snap.houseOffsetX - 0.25f, 0f, Farm3DWorld.HOUSE_MIN_Z + snap.houseOffsetZ - 0.25f,
            Farm3DWorld.HOUSE_MAX_X + snap.houseOffsetX + 0.25f, roofMaxY, Farm3DWorld.HOUSE_MAX_Z + snap.houseOffsetZ + 0.25f
        )
        val barnT = Farm3DWorld.intersectRayAABB(
            ray,
            Farm3DWorld.BARN_MIN_X + snap.barnOffsetX - 0.25f, 0f, Farm3DWorld.BARN_MIN_Z + snap.barnOffsetZ - 0.25f,
            Farm3DWorld.BARN_MAX_X + snap.barnOffsetX + 0.25f, roofMaxY, Farm3DWorld.BARN_MAX_Z + snap.barnOffsetZ + 0.25f
        )
        return when {
            houseT != null && barnT != null -> if (houseT <= barnT) "house" else "barn"
            houseT != null -> "house"
            barnT != null -> "barn"
            else -> {
                val roofHit = rayCastCustomRoof(sx, sy)
                if (roofHit != null) {
                    val nearestWall = snap.customWalls.minByOrNull { w ->
                        val cx = (w.x0 + w.x1) * 0.5f; val cz = (w.z0 + w.z1) * 0.5f
                        val rcx = (roofHit.minX + roofHit.maxX) * 0.5f; val rcz = (roofHit.minZ + roofHit.maxZ) * 0.5f
                        hypot(cx - rcx, cz - rcz)
                    }
                    nearestWall?.let { if (it.id.startsWith("hw_")) "house" else "wall:${it.id}" }
                } else null
            }
        }
    }

    private fun isWorldPointNearView(wx: Float, wy: Float, wz: Float): Boolean {
        tempWorldPos[0] = wx; tempWorldPos[1] = wy; tempWorldPos[2] = wz; tempWorldPos[3] = 1f
        Matrix.multiplyMV(tempClip, 0, vpMatrix, 0, tempWorldPos, 0)
        val w = tempClip[3]
        if (w <= 0.1f) return false
        val ndcX = tempClip[0] / w
        val ndcY = tempClip[1] / w
        return ndcX in -1.4f..1.4f && ndcY in -1.4f..1.4f
    }

    private data class DecorPick(val id: String, val mesh: FarmPickMesh)
    @Volatile private var decorPickMeshes: List<DecorPick> = emptyList()
    @Volatile private var structurePickMeshes: List<FarmPickMesh> = emptyList()
    @Volatile private var floor2SlabPickMesh: FarmPickMesh? = null
    @Volatile private var forestPickMeshes: List<Pair<Farm3DHitResult, FarmPickMesh>> = emptyList()
    @Volatile private var roofPickMeshes: List<Pair<com.example.data.model.CustomRoofSpec, FarmPickMesh>> = emptyList()
    @Volatile private var hiddenWallDecorIdsCache: Set<String> = emptySet()

    private fun nearestDecorHit(ray: Ray3D, items: List<GardenDecor>): Pair<GardenDecor, Float>? {
        val byId = items.associateBy { it.id }
        var best: Pair<GardenDecor, Float>? = null
        var limit = Float.MAX_VALUE
        for (mesh in structurePickMeshes) mesh.hit(ray, limit)?.let { limit = it }
        for (entry in decorPickMeshes) {
            val decor = byId[entry.id] ?: continue
            val distance = entry.mesh.hit(ray, limit) ?: continue
            limit = distance
            best = decor to distance
        }
        val snap = state
        val walls = anchorWalls(snap)
        val hidden = hiddenWallDecorIdsCache
        for (rawDecor in items) {
            if (rawDecor.id in hidden) continue
            val accId = rawDecor.accessoryId
            if (accId != "curtain" && accId != "retro_fridge") continue
            val resolved = resolveWallDecor(rawDecor, walls) ?: continue
            val wx = Farm3DWorld.normToWorldX(resolved.posX)
            val wz = Farm3DWorld.normToWorldZ(resolved.posY)
            val fy = WallMount.decode(resolved.wallMount)?.let { mount ->
                val mountWall = walls.firstOrNull { it.id == mount.wallId }
                mountBounds(accId)?.let {
                    val base = if (mountWall != null) wallBaseY(mountWall) else wallBaseY(mount.wallId, resolved.floorLevel, wx, wz)
                    base + mount.bottom - it.low * resolved.scale.toFloat()
                }
            } ?: Farm3DWorld.decorFloorY(resolved, snap.houseOffsetX, snap.houseOffsetZ)
            val localRay = worldRayToLocalDecor(
                ray = ray,
                wx = wx,
                fy = fy,
                wz = wz,
                rotationDeg = resolved.rotationDeg.toFloat(),
                scale = resolved.scale.toFloat(),
                flipX = resolved.flipX
            )
            val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(accId)
            val cSpec = com.example.data.model.ModelCustomSpec.decode(resolved.customSpec).clampedTo(cap)
            if (accId == "curtain") {
                val open = curtainProgress[rawDecor.id] ?: if (rawDecor.id in snap.openCurtainIds) 1f else 0f
                for (box in curtainDrapeLocalBoxes(open, cSpec.widthScale, cSpec.heightScale)) {
                    val t = Farm3DWorld.intersectRayAABB(localRay, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)
                    if (t != null && t < limit) {
                        limit = t
                        best = rawDecor to t
                    }
                }
            } else if (accId == "retro_fridge" && fridgeOpenProgress > 0.04f) {
                val t = intersectOpenFridgeDoorLocal(
                    localRay = localRay,
                    openProgress = fridgeOpenProgress,
                    widthScale = cSpec.widthScale,
                    heightScale = cSpec.heightScale,
                    depthScale = cSpec.depthScale
                )
                if (t != null && t < limit) {
                    limit = t
                    best = rawDecor to t
                }
            }
        }
        return best
    }

    private fun findBestDecorHit(ray: Ray3D, items: List<GardenDecor>): GardenDecor? =
        nearestDecorHit(ray, items)?.first

    fun rayCastTap(sx: Float, sy: Float): Farm3DHitResult? =
        rayCastTapWithDistance(sx, sy)?.first

    internal fun rayCastTapWithDistance(sx: Float, sy: Float): Pair<Farm3DHitResult, Float>? {
        val ray = Farm3DWorld.screenToRay(sx, sy, viewportW, viewportH, currentRayInvVP()) ?: return null
        val snap = state

        var structureLimit = Float.MAX_VALUE
        for (mesh in structurePickMeshes) mesh.hit(ray, structureLimit)?.let { structureLimit = it }

        var bestT = structureLimit
        var bestResult: Farm3DHitResult? = null

        // 1. Exact triangle mesh picking for placed furniture, rugs, wall art, stairs & yard trees
        val showingRoofForPick = isShowingRoof(snap)
        val visibleDecorForPick = visibleDecorItemsForFloorPick(snap.decorItems, snap.selectedFloor, showingRoofForPick)
        val nearestDecor = nearestDecorHit(ray, visibleDecorForPick)
        if (nearestDecor != null && nearestDecor.second < bestT) {
            bestT = nearestDecor.second
            val hitPt = ray.origin + ray.dir * nearestDecor.second
            bestResult = Farm3DHitResult.DecorHit(nearestDecor.first, hitPt.x, hitPt.z)
        }

        // Always allow clicking pets, mess puddles, seasonal yard piles & forest trees visible outside upper-floor slabs.
        run {
            // 2. Pets compete directly on camera ray distance
            for (pet in snap.pets) {
                val st = petWalkStates[pet.id]
                val wx = st?.first ?: Farm3DWorld.normToWorldX(pet.posX)
                val wz = st?.second ?: Farm3DWorld.normToWorldZ(pet.posY)
                val fy = Farm3DWorld.floorYAt(wx, wz)
                val hitT = Farm3DWorld.intersectRayAABB(ray, wx - 0.56f, fy, wz - 0.56f, wx + 0.56f, fy + 1.18f, wz + 0.56f)
                if (hitT != null && hitT < bestT) {
                    bestT = hitT
                    bestResult = Farm3DHitResult.PetHit(pet, wx, wz)
                }
            }

            // 3. Active pet potty/mess puddles compete on camera ray distance
            for (pet in snap.pets) {
                if (!pet.needsClean) continue
                val mx = Farm3DWorld.normToWorldX(pet.messPosX)
                val mz = Farm3DWorld.normToWorldZ(pet.messPosY)
                val my = Farm3DWorld.floorYAt(mx, mz)
                val hitT = Farm3DWorld.intersectRayAABB(ray, mx - 0.48f, my, mz - 0.48f, mx + 0.48f, my + 0.36f, mz + 0.48f)
                if (hitT != null && hitT < bestT) {
                    bestT = hitT
                    bestResult = Farm3DHitResult.PetMessHit(pet, mx, mz)
                }
            }

            // 4. Seasonal yard snow/leaf piles compete on camera ray distance
            if (snap.season == FarmSeason.WINTER || snap.season == FarmSeason.AUTUMN) {
                for (pile in Farm3DWorld.YARD_PILES) {
                    if (pile.id in snap.clearedPileIds) continue
                    val hitT = Farm3DWorld.intersectRayAABB(
                        ray,
                        pile.wx - pile.radius, 0f, pile.wz - pile.radius,
                        pile.wx + pile.radius, 0.52f, pile.wz + pile.radius
                    )
                    if (hitT != null && hitT < bestT) {
                        bestT = hitT
                        bestResult = Farm3DHitResult.YardPileHit(pile)
                    }
                }
            }

            // Match the exact rendered geometry for stumps, regrowing or falling trees and log piles.
            for ((hit, mesh) in forestPickMeshes) {
                val t = mesh.hit(ray, bestT) ?: continue
                if (t < bestT) {
                    bestT = t
                    bestResult = hit
                }
            }

            // Fence gates (openable/closable outdoor barriers) compete on ray distance
            for ((hit, mesh) in fenceGatePickMeshes) {
                val t = mesh.hit(ray, bestT) ?: continue
                if (t < bestT) {
                    bestT = t
                    bestResult = hit
                }
            }
        }

        if (bestResult != null) return bestResult to bestT

        // Floor planes compete at their actual rendered height, including upper-floor slabs (2..5) and the garden below.
        val floors = mutableListOf<RayCandidate<Farm3DHitResult>>()
        fun candidate(y: Float, valid: (Vec3) -> Boolean, hit: (Vec3) -> Farm3DHitResult) {
            val point = Farm3DWorld.intersectRayPlaneY(ray, y) ?: return
            if (valid(point)) floors.add(RayCandidate(hit(point), (y - ray.origin.y) / ray.dir.y))
        }
        if (snap.selectedFloor >= 2 && !showingRoofForPick) {
            val f2SlabT = floor2SlabPickMesh?.hit(ray, structureLimit + 0.18f)
            if (f2SlabT != null) {
                val p = ray.origin + ray.dir * f2SlabT
                val x = p.x.coerceIn(-13.8f, 13.8f)
                val z = p.z.coerceIn(-12.6f, 12.6f)
                val zone = Farm3DWorld.zoneAtFloor(
                    x, z, floor = 2,
                    hox = snap.houseOffsetX, hoz = snap.houseOffsetZ,
                    box = snap.barnOffsetX, boz = snap.barnOffsetZ
                )
                floors.add(RayCandidate(Farm3DHitResult.GroundHit(x, z, zone, floor = 2), f2SlabT))
            }
            for (fl in snap.selectedFloor.coerceIn(2, com.example.data.model.MAX_HOUSE_FLOORS) downTo 3) {
                val flY = Farm3DWorld.floorBaseY(fl, true)
                candidate(flY, { p ->
                    val gx = kotlin.math.floor(p.x).toInt(); val gz = kotlin.math.floor(p.z).toInt()
                    snap.floorOverrides.any {
                        it.floor == fl && it.gx == gx && it.gz == gz && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE
                    }
                }) { p ->
                    Farm3DHitResult.GroundHit(
                        p.x.coerceIn(-13.8f, 13.8f), p.z.coerceIn(-12.6f, 12.6f),
                        Farm3DWorld.zoneAtFloor(p.x, p.z, floor = fl, hox = snap.houseOffsetX, hoz = snap.houseOffsetZ, box = snap.barnOffsetX, boz = snap.barnOffsetZ),
                        floor = fl
                    )
                }
            }
        }
        run {
            candidate(Farm3DWorld.HOUSE_FLOOR_Y, { p ->
                hasCustomFloorCellAt(p.x, p.z, snap)
            }) { p -> Farm3DHitResult.GroundHit(p.x, p.z, Farm3DWorld.zoneAt(p.x, p.z,
                snap.houseOffsetX, snap.houseOffsetZ, snap.barnOffsetX, snap.barnOffsetZ)) }
            candidate(Farm3DWorld.BARN_FLOOR_Y, { p ->
                Farm3DWorld.isInsideBarn(p.x, p.z, snap.barnOffsetX, snap.barnOffsetZ)
            }) { p -> Farm3DHitResult.GroundHit(p.x, p.z, "barn") }
            candidate(0f, { true }) { p ->
                val x = p.x.coerceIn(-25.6f, 13.8f)
                val z = p.z.coerceIn(-12.4f, 12.6f)
                val slot = Farm3DWorld.plotIndexAt(x, z, snap.houseOffsetX, snap.houseOffsetZ, snap.barnOffsetX, snap.barnOffsetZ)
                if (slot != null) Farm3DHitResult.PlotHit(slot)
                else Farm3DHitResult.GroundHit(x, z, Farm3DWorld.zoneAt(x, z, snap.houseOffsetX, snap.houseOffsetZ, snap.barnOffsetX, snap.barnOffsetZ))
            }
        }
        var floorBestT = structureLimit + 0.18f
        var floorBest: Farm3DHitResult? = null
        for (c in floors) {
            if (c.t < floorBestT) {
                floorBestT = c.t
                floorBest = c.value
            }
        }
        return floorBest?.let { it to floorBestT }
    }

    // Use the same seat and mattress heights as the parametric mesh, for both avatars.
    private fun furniturePoseLift(items: List<com.example.data.model.GardenDecor>, x: Float, z: Float, action: String): Float =
        Farm3DWorld.computeFurniturePoseOffset(items, x, z, action, forSkinnedAvatar = false).y

    private fun computeFurniturePoseOffset(
        items: List<com.example.data.model.GardenDecor>,
        x: Float,
        z: Float,
        action: String,
        forSkinnedAvatar: Boolean = true
    ): Vec3 = Farm3DWorld.computeFurniturePoseOffset(items, x, z, action, forSkinnedAvatar)

    private fun inferYawForAvatar(
        wx: Float,
        wz: Float,
        action: String,
        decorItems: List<GardenDecor>,
        fallbackYaw: Float
    ): Float {
        val targetTypes = when (action) {
            "cozy_tv", "sit_sofa" -> listOf("cozy_sofa", "bench", "lounge_set", "patio_sofa_set")
            // Yeni Paket Faz 3 — GLB-native oturma ailesi yaw çıkarımına dahil.
            "sit_bench" -> listOf("bench", "lounge_set", "kitchen_chair", "kitchen_bar") +
                com.example.data.model.SeatingFurnitureCatalog.idsIn(com.example.data.model.SeatingFurnitureFamily.CHAIR)
            "sit_gazebo" -> listOf("gazebo")
            "sit_patio" -> listOf("patio_sofa_set")
            "watch_tv" -> listOf("tv_stand")
            "draw_water", "well_crank", "well_pickup" -> listOf("wishing_well")
            "fill_trough" -> listOf("water_trough")
            "restock_hay" -> listOf("hay_bale")
            "watch_birds" -> listOf("birdbath")
            "tend_prop" -> listOf("wheelbarrow", "ceramic_pot", "blossom_bush", "sprinkler", "garden_planter")
            // Yeni Paket Faz 3 — GLB-native yataklar + eksik sleep_mat parametrik dahil.
            "sleep" -> listOf("double_bed", "sleep_mat") +
                com.example.data.model.SeatingFurnitureCatalog.idsIn(com.example.data.model.SeatingFurnitureFamily.BED)
            "sit_toilet" -> listOf("toilet")
            "bath" -> listOf("bathtub")
            "warm_fire" -> listOf("fireplace")
            "cook" -> listOf("kitchen_counter")
            "wash" -> listOf("bathroom_sink", "kitchen_counter")
            "tea" -> listOf("coffee_table")
            else -> return fallbackYaw
        }
        val nearest = decorItems
            .filter { it.accessoryId in targetTypes }
            .minByOrNull { hypot(Farm3DWorld.normToWorldX(it.posX) - wx, Farm3DWorld.normToWorldZ(it.posY) - wz) }
            ?: return fallbackYaw
        return Farm3DWorld.facingYawForDecorAction(nearest, action)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs
        if (fpsWindowStartNs == 0L) {
            fpsWindowStartNs = nowNs
            fpsWindowFrames = 1
        } else {
            fpsWindowFrames++
            val elapsedNs = nowNs - fpsWindowStartNs
            if (elapsedNs >= 500_000_000L) {
                measuredFps = ((fpsWindowFrames * 1_000_000_000L) / elapsedNs).toInt().coerceIn(0, 240)
                fpsWindowStartNs = nowNs
                fpsWindowFrames = 0
            }
        }
        val snap = state
        val wellRun = snap.wellDrawRun
        val wellFrame = wellRun?.frameAt(android.os.SystemClock.elapsedRealtime())
        val handoffWell = if (wellFrame?.isHandoff == true) snap.decorItems.firstOrNull { it.id == wellRun?.wellId } else null
        Farm3DWorld.activeHouseHasHall = snap.houseHasHall
        Farm3DWorld.activeHouseOffsetX = snap.houseOffsetX
        Farm3DWorld.removedFloorCells = snap.floorOverrides.filter { it.styleId == com.example.data.model.REMOVED_FLOOR_STYLE }.map { it.key() }.toSet()
        Farm3DWorld.activeHouseOffsetZ = snap.houseOffsetZ
        Farm3DWorld.activeBarnOffsetX = snap.barnOffsetX
        Farm3DWorld.activeBarnOffsetZ = snap.barnOffsetZ
        val nextFloorSyncKey = arrayOf<Any?>(
            snap.customWalls,
            snap.floorOverrides,
            snap.houseOffsetX,
            snap.houseOffsetZ,
            snap.barnOffsetX,
            snap.barnOffsetZ
        ).contentHashCode()
        if (nextFloorSyncKey != floorSyncKey) {
            floorSyncKey = nextFloorSyncKey
            val concreteSet = HashSet<Pair<Int, Int>>()
            for ((cx, cz) in Farm3DWorld.computeEnclosedConcreteCells(
                snap.customWalls.filter { it.floor <= 1 },
                snap.houseOffsetX, snap.houseOffsetZ, snap.barnOffsetX, snap.barnOffsetZ
            )) {
                concreteSet.add(kotlin.math.floor(cx).toInt() to kotlin.math.floor(cz).toInt())
            }
            for (ov in snap.floorOverrides) {
                if (ov.floor <= 1 && ov.styleId != com.example.data.model.REMOVED_FLOOR_STYLE) {
                    concreteSet.add(ov.gx to ov.gz)
                }
            }
            Farm3DWorld.activeConcreteCells = concreteSet
            Farm3DWorld.syncFloorHeights(
                walls = snap.customWalls,
                floorOverrides = snap.floorOverrides,
                hox = snap.houseOffsetX,
                hoz = snap.houseOffsetZ
            )
        }

        // Stage initialization across vsyncs so Android SurfaceSyncGroup commits frame 1 instantly (<10ms)
        if (initStage < 2) {
            val isNightFast = snap.atmosphere?.isNightVisual ?: false
            val sky = when {
                isNightFast -> Rgba(0.09f, 0.13f, 0.24f)
                snap.weatherId == "storm" -> Rgba(0.32f, 0.39f, 0.48f)
                snap.weatherId == "rain" -> Rgba(0.52f, 0.61f, 0.70f)
                snap.weatherId == "snow" -> Rgba(0.82f, 0.88f, 0.94f)
                else -> Rgba(0.68f, 0.87f, 0.97f)
            }
            GLES20.glClearColor(sky.r, sky.g, sky.b, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            if (initStage == 0) {
                initStage = 1
                return
            }
            initPrograms()
            initStage = 2
            return
        }
        if (litProgram == 0 || unlitProgram == 0) return

        animTime += dt
        if (!selfInit) {
            selfCurX = snap.selfTargetX
            selfCurZ = snap.selfTargetZ
            selfInit = true
        }

        // Smooth camera vertical shift when switching floors or when dynamic Floor-1 height changes
        val activeF1H = Farm3DWorld.activeHouseFloor1Height
        if (!customizeCameraActive && (snap.selectedFloor != lastFloorView || (snap.selectedFloor >= 2 && kotlin.math.abs(activeF1H - lastFloor1CamHeight) > 0.01f))) {
            lastFloorView = snap.selectedFloor
            lastFloor1CamHeight = activeF1H
            desiredCamY = 0.7f + (if (snap.selectedFloor >= 2) activeF1H else 0f)
        }
        // Smooth camera glide
        val camLerp = (dt * 7.5f).coerceAtMost(1f)
        camTargetX += (desiredCamX - camTargetX) * camLerp
        camTargetY += (desiredCamY - camTargetY) * camLerp
        camTargetZ += (desiredCamZ - camTargetZ) * camLerp
        camPitchDeg += (desiredPitchDeg - camPitchDeg) * camLerp
        if (customizeCameraActive) {
            camDistance += (desiredDistance - camDistance) * camLerp
        } else {
            camZoom += (desiredZoom - camZoom) * camLerp
        }
        val activeNear = if (customizeCameraActive) 0.35f else 2.0f
        val activeFar = if (customizeCameraActive) 150f else 85f
        if (activeNear != lastProjNear || customizeCameraActive != lastProjCustomize) {
            lastProjNear = activeNear
            lastProjCustomize = customizeCameraActive
            val aspect = viewportW.toFloat() / viewportH.toFloat()
            Matrix.perspectiveM(projMatrix, 0, 42f, aspect, activeNear, activeFar)
        }

        // Update gradual snow accumulation across entire world!
        val targetSnow = when {
            snap.weatherId == "snow" -> 1.0f
            snap.season == FarmSeason.WINTER && snap.weatherId == "cloudy" -> 0.65f
            snap.season == FarmSeason.WINTER -> 0.35f
            else -> 0.0f
        }
        val snowRate = if (targetSnow > snowCover) 0.05f else 0.08f
        snowCover += (targetSnow - snowCover) * (dt * snowRate * 6f).coerceAtMost(1f)
        wetness = Farm3DEnvironment.stepWetness(
            current = wetness,
            target = Farm3DEnvironment.targetWetness(snap.weatherId, snap.season),
            dt = dt
        )

        // Keep cached dynamic wall, decor prop, and living forest tree collision boxes synchronized
        val cwHash = (snap.customWalls.hashCode() * 31 + snap.openWindowKeys.hashCode()) * 31 + snap.openGateIds.hashCode()
        if (cwHash != lastCustomWallsHash) {
            lastCustomWallsHash = cwHash
            customWallBoxesCache.clear()
            customWallBoxesCache.addAll(Farm3DWorld.customWallsToBoxes(snap.customWalls.filter { it.floor <= 1 }, snap.openWindowKeys, snap.openGateIds))
            customWallBoxesF2Cache.clear()
            customWallBoxesF2Cache.addAll(Farm3DWorld.customWallsToBoxes(snap.customWalls.filter { it.floor >= 2 }, snap.openWindowKeys, snap.openGateIds))
        }
        val encHash = snap.customWalls.hashCode()
        if (encHash != lastEnclosureWallsHash) {
            lastEnclosureWallsHash = encHash
            gatedEnclosuresCache = Farm3DWorld.findGatedEnclosures(snap.customWalls)
        }
        var dObsHash = 17
        for (d in snap.decorItems) {
            dObsHash = 31 * dObsHash + d.id.hashCode()
            dObsHash = 31 * dObsHash + d.accessoryId.hashCode()
            dObsHash = 31 * dObsHash + (d.posX * 1000.0).toInt()
            dObsHash = 31 * dObsHash + (d.posY * 1000.0).toInt()
            dObsHash = 31 * dObsHash + (d.rotationDeg * 10.0).toInt()
            dObsHash = 31 * dObsHash + (d.scale * 100.0).toInt()
            dObsHash = 31 * dObsHash + d.customSpec.hashCode()
        }
        if (dObsHash != lastDecorObsHash) {
            lastDecorObsHash = dObsHash
            decorObstacleCache.clear()
            for (d in snap.decorItems) {
                val box = Farm3DWorld.decorCollisionBox(d)
                if (box != null) decorObstacleCache.add(d to box)
            }
        }
        val activeCutIds = snap.forestCutData.entries
            .filter { it.key.startsWith("ft_") && (it.value > snap.nowMs || it.value < 0L) }
            .map { "${it.key}:${if (it.value < 0L) "F" else "S"}" }
            .sorted()
        val cutGenPacked = snap.forestCutData[com.example.data.model.FOREST_TREE_GEN_KEY] ?: 0L
        if (activeCutIds != lastCutTreesKey || cutGenPacked != lastCutGenPacked) {
            lastCutTreesKey = activeCutIds
            lastCutGenPacked = cutGenPacked
            forestTreeBoxesCache.clear()
            forestTreeBoxesCache.addAll(Farm3DWorld.forestTreeCollisionBoxes(snap.forestCutData, snap.nowMs))
        }
        // Exempt the active target prop while walking toward it OR while sitting, sleeping, or bathing
        val exemptDecorId = when {
            snap.targetDecorId != null && decorObstacleCache.any { it.first.id == snap.targetDecorId } ->
                snap.targetDecorId
            snap.selfAction in listOf(
                "sleep", "bath", "sit_toilet", "flush_toilet", "cozy_tv", "sit_sofa",
                "sit_bench", "sit_gazebo", "sit_patio", "sip_tea", "eat_popcorn", "sip_eat_combo",
                "get_up_bed", "step_out_tub", "stand_up_seat", "pull_quilt", "pull_blanket"
            ) -> {
                val matchTypes = when (snap.selfAction) {
                    // Yeni Paket Faz 3 — GLB-native yatak/oturma aileleri muafiyette.
                    "sleep", "get_up_bed", "pull_quilt" -> listOf("double_bed", "sleep_mat") +
                        com.example.data.model.SeatingFurnitureCatalog.idsIn(com.example.data.model.SeatingFurnitureFamily.BED)
                    "bath", "step_out_tub" -> listOf("bathtub")
                    "sit_toilet", "flush_toilet" -> listOf("toilet")
                    "cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo", "stand_up_seat", "pull_blanket" -> listOf("cozy_sofa", "bench", "kitchen_chair", "kitchen_bar", "lounge_set", "patio_sofa_set", "toilet", "gazebo")
                    "sit_bench" -> listOf("bench", "lounge_set", "kitchen_chair", "kitchen_bar") +
                        com.example.data.model.SeatingFurnitureCatalog.idsIn(com.example.data.model.SeatingFurnitureFamily.CHAIR)
                    "sit_gazebo" -> listOf("gazebo")
                    "sit_patio" -> listOf("patio_sofa_set")
                    else -> emptyList()
                }
                decorObstacleCache
                    .filter { (d, _) -> d.accessoryId in matchTypes }
                    .minByOrNull { (d, _) ->
                        hypot(Farm3DWorld.normToWorldX(d.posX) - snap.selfTargetX, Farm3DWorld.normToWorldZ(d.posY) - snap.selfTargetZ)
                    }?.takeIf { (d, _) ->
                        hypot(Farm3DWorld.normToWorldX(d.posX) - snap.selfTargetX, Farm3DWorld.normToWorldZ(d.posY) - snap.selfTargetZ) <= 1.65f
                    }?.first?.id
            }
            else -> null
        }
        val extraWallsF1 = ArrayList<Farm3DWorld.WallBox>(
            customWallBoxesCache.size + decorObstacleCache.size + forestTreeBoxesCache.size
        )
        extraWallsF1.addAll(customWallBoxesCache)
        for ((d, box) in decorObstacleCache) {
            if (d.floorLevel <= 1 && d.id != exemptDecorId) extraWallsF1.add(box)
        }
        extraWallsF1.addAll(forestTreeBoxesCache)
        val extraWallsF2 = ArrayList<Farm3DWorld.WallBox>(customWallBoxesF2Cache.size + 4)
        extraWallsF2.addAll(customWallBoxesF2Cache)
        for ((d, box) in decorObstacleCache) {
            if (d.floorLevel >= 2 && d.id != exemptDecorId) extraWallsF2.add(box)
        }
        val activeExtraWalls = if (selfCurFloor >= 2) extraWallsF2 else extraWallsF1

        // Smooth wardrobe door swing & sofa blanket / bed quilt drape animations (0..1)
        val targetWardrobe = if (snap.wardrobeOpen) 1f else 0f
        wardrobeOpenAmount += (targetWardrobe - wardrobeOpenAmount) * (dt * 6.5f).coerceAtMost(1f)
        val targetSofaBlanket = if (snap.sofaBlanketCovered) 1f else 0f
        sofaBlanketProgress += (targetSofaBlanket - sofaBlanketProgress) * (dt * 5.2f).coerceAtMost(1f)
        if (kotlin.math.abs(targetSofaBlanket - sofaBlanketProgress) < 0.008f) sofaBlanketProgress = targetSofaBlanket
        val targetBedQuilt = if (snap.bedQuiltCovered) 1f else 0f
        bedQuiltProgress += (targetBedQuilt - bedQuiltProgress) * (dt * 5.2f).coerceAtMost(1f)
        if (kotlin.math.abs(targetBedQuilt - bedQuiltProgress) < 0.008f) bedQuiltProgress = targetBedQuilt
        if (sofaBlanketProgress != targetSofaBlanket || bedQuiltProgress != targetBedQuilt) boostFps(0.35f)

        val baseWallsOverride = if (snap.useDynamicBaseWalls) Farm3DWorld.staticNonHouseWalls else null
        val targetFloor = snap.selfTargetFloor.coerceIn(1, 2)
        // Recompute wall-free multi-floor doorway path whenever target or floor shifts
        if (lastTargetX.isNaN() || hypot(snap.selfTargetX - lastTargetX, snap.selfTargetZ - lastTargetZ) > 0.08f || targetFloor != lastTargetFloor) {
            lastTargetX = snap.selfTargetX
            lastTargetZ = snap.selfTargetZ
            lastTargetFloor = targetFloor
            selfPath.clear()
            selfNavPath.clear()
            selfActiveStairAction = null
            selfActiveStairYaw = null
            selfLadderProgress = 0f
            if (hypot(snap.selfTargetX - selfCurX, snap.selfTargetZ - selfCurZ) > 0.14f || targetFloor != selfCurFloor) {
                val goalFloorWalls = if (targetFloor >= 2) extraWallsF2 else extraWallsF1
                val goalBaseOverride = if (targetFloor >= 2) emptyList() else baseWallsOverride
                val safeGoalRaw = if (exemptDecorId != null) {
                    Farm3DWorld.Point2D(snap.selfTargetX, snap.selfTargetZ)
                } else {
                    Farm3DWorld.clampOutsideWalls(snap.selfTargetX, snap.selfTargetZ, 0.26f, goalFloorWalls, goalBaseOverride)
                }
                val safeGoal = if (targetFloor >= 2 && exemptDecorId == null) {
                    Farm3DWorld.clampToFloor2Walkable(safeGoalRaw.x, safeGoalRaw.z, 0.24f, snap.floorOverrides, snap.houseOffsetX, snap.houseOffsetZ)
                } else safeGoalRaw
                val navPts = Farm3DWorld.findPathTwoFloors(
                    startX = selfCurX, startZ = selfCurZ, startFloor = selfCurFloor,
                    endX = safeGoal.x, endZ = safeGoal.z, endFloor = targetFloor,
                    floor1ExtraWalls = extraWallsF1,
                    floor2Walls = extraWallsF2,
                    floor1BaseWallsOverride = baseWallsOverride,
                    decorItems = snap.decorItems,
                    hox = snap.houseOffsetX, hoz = snap.houseOffsetZ
                )
                if (navPts != null) {
                    selfNavPath.addAll(navPts)
                    for (np in navPts) {
                        if (np.floor == selfCurFloor) selfPath.add(Farm3DWorld.Point2D(np.x, np.z))
                    }
                }
            }
        }

        // Smooth articulated avatar walking & stair/ladder climbing along multi-floor waypoints
        var nwp = selfNavPath.firstOrNull()
        while (nwp != null && nwp.stairKind == null) {
            val wpTol = if (selfNavPath.size == 1 && exemptDecorId != null) 0.08f else 0.16f
            if (hypot(nwp.x - selfCurX, nwp.z - selfCurZ) <= wpTol && nwp.floor == selfCurFloor) {
                selfNavPath.removeFirst()
                if (selfPath.isNotEmpty()) selfPath.removeFirst()
                nwp = selfNavPath.firstOrNull()
            } else {
                break
            }
        }
        val selfMoving = nwp != null
        val isRiding = snap.ridingHorsePetId != null
        val turnLerp = (dt * 12f).coerceAtMost(1f)
        val liveStairs = snap.decorItems.filter { it.floorLevel == 1 && com.example.data.model.isStairProp(it.accessoryId) }
            .mapNotNull { Farm3DWorld.stairEndpoints(it, snap.houseOffsetX, snap.houseOffsetZ) }
        if (nwp != null) {
            if (nwp.stairKind == "climb_ladder" && nwp.floor != selfCurFloor) {
                // Vertical shaft climb / descend while holding ladder rungs!
                if (selfActiveStairAction != "ladder_climb") {
                    selfLadderProgress = 0f
                    val inHouse = Farm3DWorld.isPointOnHouseFloor2(selfCurX, selfCurZ, snap.houseOffsetX, snap.houseOffsetZ)
                    selfLadderStartY = Farm3DWorld.floorBaseY(selfCurFloor, inHouse, selfCurX, selfCurZ)
                    selfLadderEndY = Farm3DWorld.floorBaseY(nwp.floor, inHouse, selfCurX, selfCurZ)
                }
                selfActiveStairAction = "ladder_climb"
                selfActiveStairYaw = nwp.stairYawDeg
                selfLadderProgress = (selfLadderProgress + dt * 0.85f).coerceAtMost(1f)
                selfCurY = selfLadderStartY + (selfLadderEndY - selfLadderStartY) * selfLadderProgress
                selfYawDeg = Farm3DWorld.normalizeYawDeg(selfYawDeg + Farm3DWorld.shortestYawDelta(selfYawDeg, nwp.stairYawDeg ?: selfYawDeg) * turnLerp)
                if (selfLadderProgress >= 1f) {
                    selfCurX = nwp.x
                    selfCurZ = nwp.z
                    selfCurFloor = nwp.floor
                    selfCurY = selfLadderEndY
                    selfActiveStairAction = null
                    selfActiveStairYaw = null
                    selfLadderProgress = 0f
                    selfNavPath.removeFirst()
                    selfPath.clear()
                    for (rest in selfNavPath) {
                        if (rest.floor == selfCurFloor) selfPath.add(Farm3DWorld.Point2D(rest.x, rest.z))
                    }
                    onSelfFloorChanged(selfCurFloor)
                }
                onWorldPositionChanged(selfCurX, selfCurZ, false)
            } else {
                val dx = nwp.x - selfCurX
                val dz = nwp.z - selfCurZ
                val dist = hypot(dx, dz)
                val isStairTraverse = (nwp.stairKind == "straight_stairs" && nwp.floor != selfCurFloor) ||
                    nwp.stairKind == "u_turn_stairs"
                val speed = when {
                    isRiding -> 6.9f
                    isStairTraverse -> 2.85f
                    snap.isPushingWheelbarrow -> 3.6f
                    else -> 4.6f
                }
                if (isStairTraverse) {
                    selfActiveStairAction = if (nwp.isClimbingUp) "stair_climb_up" else "stair_climb_down"
                    selfActiveStairYaw = nwp.stairYawDeg
                } else {
                    selfActiveStairAction = null
                    selfActiveStairYaw = null
                }
                val step = if (dist > 1e-4f) (speed * dt).coerceAtMost(dist) else 0f
                val nextX = if (dist > 1e-4f) selfCurX + (dx / dist) * step else nwp.x
                val nextZ = if (dist > 1e-4f) selfCurZ + (dz / dist) * step else nwp.z
                if (isStairTraverse) {
                    selfCurX = nextX
                    selfCurZ = nextZ
                } else {
                    val prevX = selfCurX
                    val prevZ = selfCurZ
                    val activeBase = if (selfCurFloor >= 2) emptyList() else baseWallsOverride
                    val safeWall = Farm3DWorld.clampOutsideWalls(nextX, nextZ, 0.24f, activeExtraWalls, activeBase)
                    val safe = if (selfCurFloor >= 2) {
                        Farm3DWorld.clampToFloor2Walkable(safeWall.x, safeWall.z, 0.24f, snap.floorOverrides, snap.houseOffsetX, snap.houseOffsetZ)
                    } else safeWall
                    selfCurX = safe.x
                    selfCurZ = safe.z
                    if (selfNavPath.size == 1 && exemptDecorId != null && hypot(safe.x - prevX, safe.z - prevZ) < 0.002f && dist < 0.45f) {
                        selfNavPath.removeFirst()
                        if (selfPath.isNotEmpty()) selfPath.removeFirst()
                    }
                }
                if (dist > 0.01f) {
                    val moveYaw = (atan2(dx.toDouble(), dz.toDouble()) * 180.0 / PI).toFloat()
                    selfYawDeg = Farm3DWorld.normalizeYawDeg(selfYawDeg + Farm3DWorld.shortestYawDelta(selfYawDeg, moveYaw) * turnLerp)
                }
                if (isStairTraverse && dist <= 0.18f) {
                    val floorChanged = nwp.floor != selfCurFloor
                    if (floorChanged) {
                        selfCurFloor = nwp.floor
                        onSelfFloorChanged(selfCurFloor)
                    }
                    selfNavPath.removeFirst()
                    val nextStairAfter = selfNavPath.firstOrNull()?.stairKind == "u_turn_stairs"
                    if (!nextStairAfter) {
                        selfActiveStairAction = null
                        selfActiveStairYaw = null
                    }
                    if (floorChanged) {
                        selfPath.clear()
                        for (rest in selfNavPath) {
                            if (rest.floor == selfCurFloor) selfPath.add(Farm3DWorld.Point2D(rest.x, rest.z))
                        }
                    }
                } else if (nwp.stairKind != null && dist <= 0.18f) {
                    selfNavPath.removeFirst()
                }
                onWorldPositionChanged(selfCurX, selfCurZ, dx < 0f)
            }
        } else {
            selfActiveStairAction = null
            selfActiveStairYaw = null
            if (exemptDecorId != null && hypot(snap.selfTargetX - selfCurX, snap.selfTargetZ - selfCurZ) in 0.005f..0.42f) {
                val snapLerp = (dt * 16f).coerceAtMost(1f)
                selfCurX += (snap.selfTargetX - selfCurX) * snapLerp
                selfCurZ += (snap.selfTargetZ - selfCurZ) * snapLerp
                onWorldPositionChanged(selfCurX, selfCurZ, false)
            }
            val desiredYaw = when {
                snap.activePetId != null && !isRiding -> {
                    val pState = petWalkStates[snap.activePetId]
                    if (pState != null) {
                        (atan2((pState.first - selfCurX).toDouble(), (pState.second - selfCurZ).toDouble()) * 180.0 / PI).toFloat()
                    } else snap.selfFacingYawDeg ?: selfYawDeg
                }
                snap.selfFacingYawDeg != null -> snap.selfFacingYawDeg
                else -> inferYawForAvatar(selfCurX, selfCurZ, snap.selfAction, snap.decorItems, selfYawDeg)
            }
            selfYawDeg = Farm3DWorld.normalizeYawDeg(selfYawDeg + Farm3DWorld.shortestYawDelta(selfYawDeg, desiredYaw) * turnLerp)
        }

        // A step is emitted only after actual distance travelled; teleport and riding do not sound like shoes.
        val audioDistance = hypot(selfCurX-audioPrevX,selfCurZ-audioPrevZ)
        audioPrevX = selfCurX; audioPrevZ = selfCurZ
        if (!selfMoving || isRiding || !audioDistance.isFinite() || audioDistance > 2f) audioStride = 0f
        else audioStride += audioDistance
        val stride = if(snap.isPushingWheelbarrow) 1.05f else 1.15f
        val audioStep = audioStride >= stride
        if (audioStep) audioStride -= stride

        if (snap.isPushingWheelbarrow) onWheelbarrowPose(selfCurX, selfCurZ, selfYawDeg)
        // Strike foley follows the same animation phase as the axe/hoe model.
        val strikeAction = if (!selfMoving && !isRiding) snap.selfAction else ""
        val strikePhase = when(strikeAction) {
            "chop_tree" -> animTime * 1.12f - .65f
            "chop_fallen_tree" -> animTime * 1.15f - .58f
            "dig" -> animTime * .92f - .64f
            else -> null
        }
        if (strikePhase != null) {
            val strikeIndex = kotlin.math.floor(strikePhase).toInt()
            if (audioImpactAction == strikeAction && audioImpactIndex != strikeIndex) {
                onAudioCue(if (strikeAction == "chop_tree" || strikeAction == "chop_fallen_tree") "axe" else "hoe", .7f)
            }
            audioImpactIndex = strikeIndex
        }
        audioImpactAction = strikeAction
        val fySelf = when {
            selfActiveStairAction == "ladder_climb" -> selfCurY
            selfActiveStairAction != null -> Farm3DWorld.stairHeightAt(selfCurX, selfCurZ, liveStairs)
                ?: Farm3DWorld.floorBaseY(selfCurFloor, Farm3DWorld.isPointOnHouseFloor2(selfCurX, selfCurZ, snap.houseOffsetX, snap.houseOffsetZ), selfCurX, selfCurZ)
            selfCurFloor >= 2 -> Farm3DWorld.floorBaseY(selfCurFloor, Farm3DWorld.isPointOnHouseFloor2(selfCurX, selfCurZ, snap.houseOffsetX, snap.houseOffsetZ), selfCurX, selfCurZ)
            else -> Farm3DWorld.floorYAt(selfCurX, selfCurZ)
        }
        selfCurY = fySelf
        // Compute world-space spout / hand tip so watering can water pours straight from the rose nozzle!
        val yawRad = selfYawDeg * (PI / 180.0)
        val fwdX = sin(yawRad).toFloat()
        val fwdZ = cos(yawRad).toFloat()
        val rightX = cos(yawRad).toFloat()
        val rightZ = -sin(yawRad).toFloat()
        val spoutX = selfCurX + fwdX * 0.66f + rightX * 0.22f
        val spoutZ = selfCurZ + fwdZ * 0.66f + rightZ * 0.22f
        val spoutY = fySelf + 0.88f

        // Trigger bursts on new avatar actions! (Bath foam is emitted strictly from the bathtub below, never the avatar!)
        if (snap.selfActionTick != lastActionTick && !selfMoving) {
            lastActionTick = snap.selfActionTick
            if (snap.selfAction in listOf("kiss", "heart", "pet_animal", "feed_animal", "dance", "sparkle", "water", "wash", "dig", "rake", "sweep", "angry", "sleep", "cook", "tea", "prep_chop", "prep_pot", "chop_tree", "chop_fallen_tree")) {
                val fxType = when (snap.selfAction) {
                    "wash" -> "water"
                    "feed_animal", "prep_chop", "prep_pot" -> "sparkle"
                    "chop_tree", "chop_fallen_tree" -> "dig"
                    else -> snap.selfAction
                }
                val fxX = if (snap.selfAction == "water") spoutX else selfCurX
                val fxY = if (snap.selfAction == "water") spoutY else fySelf
                val fxZ = if (snap.selfAction == "water") spoutZ else selfCurZ
                particles.emitBurst(fxX, fxY, fxZ, fxType)
            }
        }
        actionFxTimer += dt
        if (!selfMoving && actionFxTimer > 0.45f) {
            actionFxTimer = 0f
            when (snap.selfAction) {
                "water" -> particles.emitBurst(spoutX, spoutY, spoutZ, "water")
                "dig", "rake", "sweep", "cook", "tea", "sleep", "angry", "kiss" ->
                    particles.emitBurst(selfCurX, fySelf, selfCurZ, snap.selfAction)
                "prep_chop", "prep_pot" -> particles.emitBurst(selfCurX, fySelf, selfCurZ, "cook")
                "chop_tree", "chop_fallen_tree" -> particles.emitBurst(selfCurX, fySelf, selfCurZ, "dig")
                "clean_mess" -> particles.emitBurst(selfCurX, fySelf, selfCurZ, "sweep")
                "fertilize" -> particles.emitBurst(selfCurX + fwdX * 0.48f, fySelf, selfCurZ + fwdZ * 0.48f, "fertilize")
                "paint_roller" -> particles.emitBurst(selfCurX + fwdX * 0.50f, fySelf, selfCurZ + fwdZ * 0.50f, "paint_drip")
                "hammer_wall" -> particles.emitBurst(selfCurX + fwdX * 0.48f, fySelf, selfCurZ + fwdZ * 0.48f, "hammer_dust")
                "stir_pot" -> particles.emitBurst(selfCurX + fwdX * 0.42f, fySelf, selfCurZ + fwdZ * 0.42f, "cook")
                "wash" -> particles.emitBurst(selfCurX + fwdX * 0.42f, fySelf + 0.85f, selfCurZ + fwdZ * 0.42f, "water")
                "fill_trough", "pour_water" -> particles.emitBurst(spoutX, spoutY - 0.1f, spoutZ, "water")
                "pet_animal" -> particles.emitBurst(selfCurX, fySelf, selfCurZ, "heart")
            }
        }

        // Autonomous animal routines (sleep in barn straw, drink at trough, potty at edge, or wander)
        val troughDecor = snap.decorItems.firstOrNull { it.accessoryId == "water_trough" }
        val waterBowl = snap.decorItems.firstOrNull { it.accessoryId == "corner_water_bowl" }
        val feedBowl = snap.decorItems.firstOrNull { it.accessoryId == "corner_feed_bowl" }
        snap.pets.forEachIndexed { idx, pet ->
            val cur = petWalkStates.getOrPut(pet.id) {
                Triple(Farm3DWorld.normToWorldX(pet.posX), Farm3DWorld.normToWorldZ(pet.posY), 0f)
            }
            val isPausedForSelf = snap.activePetId == pet.id
            if (isPausedForSelf) {
                // Pet pauses cleanly and turns straight toward the approaching/petting avatar!
                val faceAvatarYaw = (atan2((selfCurX - cur.first).toDouble(), (selfCurZ - cur.second).toDouble()) * 180.0 / PI).toFloat()
                val nextYaw = Farm3DWorld.normalizeYawDeg(cur.third + Farm3DWorld.shortestYawDelta(cur.third, faceAvatarYaw) * (dt * 9.5f).coerceAtMost(1f))
                petWalkStates[pet.id] = Triple(cur.first, cur.second, nextYaw)
                petAtTarget[pet.id] = true
            } else {
                val homeX = Farm3DWorld.normToWorldX(pet.posX)
                val homeZ = Farm3DWorld.normToWorldZ(pet.posY)
                // Check if pet belongs to a gated outdoor enclosure (e.g. sheep pasture)
                val homeEnc = if (pet.zone != "house") {
                    gatedEnclosuresCache.firstOrNull { homeX in it.minX..it.maxX && homeZ in it.minZ..it.maxZ }
                } else null
                val gateIsOpen = homeEnc != null && homeEnc.gate.id in snap.openGateIds
                val esc = if (homeEnc != null) petEscapeStates.getOrPut(pet.id) { PetEscapeState() } else null
                if (esc != null && esc.eatenCooldownSec > 0f) esc.eatenCooldownSec = (esc.eatenCooldownSec - dt).coerceAtLeast(0f)

                var overrideTarget: QuadTarget? = null
                if (homeEnc != null && esc != null) {
                    val curInsidePen = cur.first in homeEnc.minX..homeEnc.maxX && cur.second in homeEnc.minZ..homeEnc.maxZ
                    if (!gateIsOpen && curInsidePen) {
                        esc.mode = "IDLE_INSIDE"
                        esc.timerSec = 0f
                        esc.targetSlot = null
                    } else if (gateIsOpen && esc.mode == "IDLE_INSIDE") {
                        esc.timerSec += dt
                        if (esc.timerSec >= 3.2f + (idx % 3) * 1.1f) {
                            esc.mode = "EXIT_GATE"
                            esc.timerSec = 0f
                        }
                    } else if (esc.mode == "EXIT_GATE") {
                        if (!gateIsOpen && curInsidePen) {
                            esc.mode = "IDLE_INSIDE"
                        } else {
                            val dGate = hypot(homeEnc.gateMidX - cur.first, homeEnc.gateMidZ - cur.second)
                            val dOut = hypot(homeEnc.outX - cur.first, homeEnc.outZ - cur.second)
                            if (curInsidePen && dGate > 0.35f) {
                                overrideTarget = QuadTarget(homeEnc.gateMidX, homeEnc.gateMidZ, 0.22f, null)
                            } else if (dOut > 0.40f) {
                                overrideTarget = QuadTarget(homeEnc.outX, homeEnc.outZ, 0.25f, null)
                            } else {
                                esc.mode = "ROAMING"
                                esc.timerSec = 0f
                            }
                        }
                    } else if (esc.mode == "ROAMING") {
                        esc.timerSec += dt
                        val roamX = (homeEnc.outX - 2.6f + sin(animTime * 0.32f + idx * 1.9f) * 2.4f).coerceIn(-10.5f, 7.6f)
                        val roamZ = (homeEnc.outZ + cos(animTime * 0.27f + idx * 1.5f) * 2.8f).coerceIn(1.5f, 10.6f)
                        overrideTarget = QuadTarget(roamX, roamZ, 0.16f, null)
                        if (esc.timerSec >= 6.5f && esc.eatenCooldownSec <= 0f) {
                            val candidate = snap.plots
                                .filter { p ->
                                    p.species.isNotBlank() && !p.bitten &&
                                        Farm3DWorld.isFarmableSlot(p.slotIndex.toInt()) &&
                                        GardenClockEngine.evaluatePlotHealth(p, snap.nowMs).state != com.example.data.model.CropHealthState.WITHERED
                                }
                                .minByOrNull { p ->
                                    val c = Farm3DWorld.plotWorldCenter(p.slotIndex.toInt())
                                    hypot(c.x - cur.first, c.z - cur.second)
                                }
                            if (candidate != null) {
                                esc.targetSlot = candidate.slotIndex.toInt()
                                esc.mode = "TO_CROP"
                                esc.timerSec = 0f
                            }
                        }
                    } else if (esc.mode == "TO_CROP") {
                        val slot = esc.targetSlot
                        val plot = slot?.let { s -> snap.plots.firstOrNull { it.slotIndex.toInt() == s && it.species.isNotBlank() && !it.bitten } }
                        if (plot == null) {
                            esc.targetSlot = null
                            esc.mode = "ROAMING"
                            esc.timerSec = 2f
                        } else {
                            val pc = Farm3DWorld.plotWorldCenter(plot.slotIndex.toInt())
                            if (hypot(pc.x - cur.first, pc.z - cur.second) <= 0.85f) {
                                esc.mode = "EATING"
                                esc.timerSec = 0f
                            } else {
                                overrideTarget = QuadTarget(pc.x, pc.z, 0.55f, null)
                            }
                        }
                    } else if (esc.mode == "EATING") {
                        val slot = esc.targetSlot
                        val plot = slot?.let { s -> snap.plots.firstOrNull { it.slotIndex.toInt() == s && it.species.isNotBlank() && !it.bitten } }
                        if (plot == null) {
                            esc.targetSlot = null
                            esc.mode = "ROAMING"
                            esc.timerSec = 2f
                        } else {
                            val pc = Farm3DWorld.plotWorldCenter(plot.slotIndex.toInt())
                            val faceYaw = (atan2((pc.x - cur.first).toDouble(), (pc.z - cur.second).toDouble()) * 180.0 / PI).toFloat()
                            overrideTarget = QuadTarget(cur.first, cur.second, 0.05f, faceYaw)
                            esc.timerSec += dt
                            if (esc.timerSec >= 2.2f) {
                                onPetAteCrop(pet.id, pet.name, plot.slotIndex.toInt())
                                particles.emitBurst(pc.x, 0.35f, pc.z, "dig")
                                esc.targetSlot = null
                                esc.eatenCooldownSec = 18f
                                esc.mode = "ROAMING"
                                esc.timerSec = 0f
                            }
                        }
                    }
                }

                val baseTarget = overrideTarget ?: when (pet.routineState) {
                    "sleep" -> {
                        val sx = 7.4f + (idx % 3 - 1) * 1.1f
                        val sz = -6.1f + (idx / 3) * 0.9f
                        QuadTarget(sx, sz, 0.16f, 0f)
                    }
                    "drink" -> {
                        val dish = if (pet.species == "horse") troughDecor
                            else if (snap.cornerWaterBowlLevel > 0.06f) waterBowl ?: troughDecor
                            else troughDecor ?: waterBowl
                        if (dish != null) {
                            val anchor = Farm3DWorld.interactionAnchor(dish, 0f, 0.65f, 180f)
                            QuadTarget(anchor.wx, anchor.wz, 0.16f, anchor.yawDeg)
                        } else QuadTarget(homeX, homeZ, 0.16f, null)
                    }
                    "eat" -> if (feedBowl != null) {
                        val anchor = Farm3DWorld.interactionAnchor(feedBowl, 0f, 0.65f, 180f)
                        QuadTarget(anchor.wx, anchor.wz, 0.16f, anchor.yawDeg)
                    } else QuadTarget(homeX, homeZ, 0.16f, null)
                    "potty" -> {
                        val px = if (pet.messPosX > 0.01) Farm3DWorld.normToWorldX(pet.messPosX) else (homeX + 1.1f).coerceIn(-11.5f, 11.5f)
                        val pz = if (pet.messPosY > 0.01) Farm3DWorld.normToWorldZ(pet.messPosY) else (homeZ + 0.9f).coerceIn(-10.2f, 10.2f)
                        QuadTarget(px, pz, 0.14f, null)
                    }
                    else -> {
                        val wanderR = when (pet.species) {
                            "chicken" -> 1.8f
                            "sheep" -> 1.5f
                            "dog" -> 1.3f
                            "horse" -> 1.0f
                            else -> 0.65f
                        }
                        QuadTarget(
                            homeX + sin(animTime * 0.35f + idx * 2.1f) * wanderR,
                            homeZ + cos(animTime * 0.28f + idx * 1.7f) * wanderR,
                            0.08f,
                            null
                        )
                    }
                }
                val (tgtX, tgtZ, stopDist, fixedLookYaw) = if (homeEnc != null && !gateIsOpen && cur.first in homeEnc.minX..homeEnc.maxX && cur.second in homeEnc.minZ..homeEnc.maxZ) {
                    baseTarget.copy(
                        x = baseTarget.x.coerceIn(homeEnc.minX + 0.55f, homeEnc.maxX - 0.55f),
                        z = baseTarget.z.coerceIn(homeEnc.minZ + 0.55f, homeEnc.maxZ - 0.55f)
                    )
                } else baseTarget
                val pdx = tgtX - cur.first
                val pdz = tgtZ - cur.second
                val pd = hypot(pdx, pdz)
                if (pd > stopDist) {
                    petAtTarget[pet.id] = false
                    val pSpeed = if (esc != null && (esc.mode == "EXIT_GATE" || esc.mode == "TO_CROP")) 1.18f else 0.85f
                    val pStep = (dt * pSpeed).coerceAtMost(pd)
                    val rawNx = cur.first + (pdx / pd) * pStep
                    val rawNz = cur.second + (pdz / pd) * pStep
                    val petPad = when (pet.species) {
                        "horse" -> 0.42f
                        "chicken" -> 0.22f
                        else -> 0.30f
                    }
                    val petBaseWalls = if (pet.zone == "house") baseWallsOverride else Farm3DWorld.solidWalls
                    val safePos = if (Farm3DWorld.isBlockedByWall(rawNx, rawNz, petPad, extraWallsF1, petBaseWalls)) {
                        val slideX = Farm3DWorld.isBlockedByWall(rawNx, cur.second, petPad, extraWallsF1, petBaseWalls)
                        val slideZ = Farm3DWorld.isBlockedByWall(cur.first, rawNz, petPad, extraWallsF1, petBaseWalls)
                        when {
                            !slideX -> Farm3DWorld.Point2D(rawNx, cur.second)
                            !slideZ -> Farm3DWorld.Point2D(cur.first, rawNz)
                            else -> Farm3DWorld.Point2D(cur.first, cur.second)
                        }
                    } else {
                        Farm3DWorld.Point2D(rawNx, rawNz)
                    }
                    val movedX = safePos.x - cur.first
                    val movedZ = safePos.z - cur.second
                    val nextYaw = if (hypot(movedX, movedZ) > 0.002f) {
                        val tgtYaw = (atan2(movedX.toDouble(), movedZ.toDouble()) * 180.0 / PI).toFloat()
                        Farm3DWorld.normalizeYawDeg(cur.third + Farm3DWorld.shortestYawDelta(cur.third, tgtYaw) * (dt * 6f).coerceAtMost(1f))
                    } else {
                        cur.third
                    }
                    petWalkStates[pet.id] = Triple(safePos.x, safePos.z, nextYaw)
                } else {
                    petAtTarget[pet.id] = when {
                        esc != null && esc.mode == "EATING" -> true
                        pet.routineState == "sleep" || pet.routineState == "potty" -> true
                        pet.routineState == "eat" -> feedBowl != null
                        pet.routineState == "drink" -> if (pet.species == "horse") troughDecor != null else troughDecor != null || waterBowl != null
                        else -> false
                    }
                    if (fixedLookYaw != null) {
                        val nextYaw = Farm3DWorld.normalizeYawDeg(cur.third + Farm3DWorld.shortestYawDelta(cur.third, fixedLookYaw) * (dt * 6f).coerceAtMost(1f))
                        petWalkStates[pet.id] = Triple(cur.first, cur.second, nextYaw)
                    }
                }
            }
        }

        audioElapsed += dt
        if (audioStep || audioElapsed >= .12f) {
            audioElapsed = 0f
            val key = listOf(snap.customWalls,snap.houseOffsetX,snap.houseOffsetZ,snap.barnOffsetX,snap.barnOffsetZ).hashCode()
            if (key != audioFloorKey) {
                audioFloorKey = key
                audioEnclosedCells = Farm3DWorld.computeEnclosedConcreteCells(snap.customWalls,snap.houseOffsetX,snap.houseOffsetZ,snap.barnOffsetX,snap.barnOffsetZ)
                    .map { kotlin.math.floor(it.first).toInt() to kotlin.math.floor(it.second).toInt() }.toSet()
            }
            val cell = kotlin.math.floor(selfCurX).toInt() to kotlin.math.floor(selfCurZ).toInt()
            val livePetPositions = if (snap.pets.isEmpty()) emptyMap() else {
                petWalkStates.mapValues { (_, st) -> st.first to st.second }
            }
            onAudioFrame(audioFrameAt(snap,selfCurX,selfCurZ,snowCover,selfMoving,audioStep,cell in audioEnclosedCells,livePetPositions,petAtTarget))
        }


        // Camera setup: STRICT parallel 3/4 elevation (~34° pitch) in normal play, centered close-up orbit in customize mode
        val distCam = if (customizeCameraActive) camDistance else 24.5f / camZoom.coerceAtLeast(0.55f)
        val pitchRad = Math.toRadians(camPitchDeg.toDouble())
        val camY = camTargetY + (sin(pitchRad) * distCam).toFloat() + (if (customizeCameraActive) 0f else 0.7f)
        val camZOffset = (cos(pitchRad) * distCam).toFloat()
        val yaw = cameraYaw
        val cameraYawRad = Math.toRadians(yaw.toDouble())
        val eyeX = camTargetX + sin(cameraYawRad).toFloat()*camZOffset
        val eyeY = camY
        val eyeZ = camTargetZ + cos(cameraYawRad).toFloat()*camZOffset

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, camTargetX, camTargetY, camTargetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.invertM(invVPMatrix, 0, vpMatrix, 0)
        synchronized(rayLock) {
            System.arraycopy(vpMatrix, 0, rayVPMatrix, 0, 16)
            System.arraycopy(invVPMatrix, 0, rayInvVPMatrix, 0, 16)
        }

        // 6-hour sun/moon cycle lighting & pastel Animal Crossing sky color
        val progress = snap.atmosphere?.cycleProgress ?: 0.30f
        val isNight = snap.atmosphere?.isNightVisual ?: false
        val sunAngle = (progress - 0.12f) * 2f * PI.toFloat()
        val sunX = cos(sunAngle) * 0.85f
        val sunY = (sin(sunAngle) * 0.80f).coerceAtLeast(0.40f)
        val sunZ = 0.60f

        val atmo = Farm3DEnvironment.resolveAtmosphereColors(progress, isNight, snap.weatherId, snap.season)
        val skyColor = Rgba(atmo.sky.r, atmo.sky.g, atmo.sky.b)
        val sunColor = Rgba(atmo.sun.r, atmo.sun.g, atmo.sun.b)

        GLES20.glClearColor(skyColor.r, skyColor.g, skyColor.b, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Rebuild static world batch ONLY when plots, house customization, season, lighting or snow step change
        val snowStep = (snowCover * 20f).toInt()
        var plotsDigest = 17
        for (p in snap.plots) {
            plotsDigest = 31 * plotsDigest + p.slotIndex.toInt()
            plotsDigest = 31 * plotsDigest + p.soilState.hashCode()
            plotsDigest = 31 * plotsDigest + p.species.hashCode()
            plotsDigest = 31 * plotsDigest + p.stage.toInt()
            plotsDigest = 31 * plotsDigest + p.hydration.toInt()
            plotsDigest = 31 * plotsDigest + p.waterCount.toInt()
            plotsDigest = 31 * plotsDigest + (if (p.fertilizedAt != null) 1 else 0)
            plotsDigest = 31 * plotsDigest + (p.fertilizedAt?.seconds?.toInt() ?: 0)
            plotsDigest = 31 * plotsDigest + (if (p.bitten) 1 else 0)
        }
        if (snap.forestCutData !== lastForestLogsInput && snap.forestCutData != lastForestLogsInput) {
            lastForestLogsInput = snap.forestCutData
            cachedForestLogsDigest = snap.forestCutData.entries
                .filter {
                    it.key.startsWith(com.example.data.model.FOREST_LOG_KEY_PREFIX) ||
                        it.key == com.example.data.model.FOREST_TREE_GEN_KEY
                }
                .sortedBy { it.key }
                .joinToString(",") { "${it.key}=${it.value}" }
        }
        val forestLogsDigest = cachedForestLogsDigest
        val qualityProfile = Farm3DQualityProfile.forQuality(snap.graphicsQuality, isSoftwareGl)
        val useFastShader = qualityProfile.useFastShader
        val lodReduced = useFastShader
        val activeFallIds = activeCutIds.filter { it.endsWith(":F") }.map { it.substringBefore(':') }.toSet()
        val activeStumpIds = activeCutIds.filter { it.endsWith(":S") }.map { it.substringBefore(':') }.toSet()
        // Immediately cancel any active fall animation once a tree is chopped into stump + logs
        for (stumpId in activeStumpIds) {
            treeFallStartNs.remove(stumpId)
        }
        for ((treeId, stampMs) in snap.localFallTriggers) {
            if (seenLocalFallTriggers[treeId] != stampMs) {
                seenLocalFallTriggers[treeId] = stampMs
                if (treeId !in activeStumpIds) {
                    treeFallStartNs[treeId] = nowNs
                }
            }
        }
        if (!forestFirstSync) {
            forestFirstSync = true
            prevCutIds = activeFallIds
        } else {
            for (fallId in activeFallIds) {
                if (fallId !in prevCutIds && fallId.startsWith("ft_")) {
                    treeFallStartNs.putIfAbsent(fallId, nowNs)
                }
            }
            prevCutIds = activeFallIds
        }
        val fallingTrees = HashMap<String, Float>()
        val fallIt = treeFallStartNs.iterator()
        while (fallIt.hasNext()) {
            val entry = fallIt.next()
            val frac = ((nowNs - entry.value) / 1_100_000_000f).coerceIn(0f, 1f)
            val isStumpNow = entry.key in activeStumpIds
            val isLocallyTriggered = entry.key in snap.localFallTriggers
            if (isStumpNow || frac >= 1f || (!isLocallyTriggered && entry.key !in activeFallIds)) {
                fallIt.remove()
            } else {
                fallingTrees[entry.key] = frac
            }
        }
        if (fallingTrees.isNotEmpty()) boostFps(0.4f)
        val fallDigest = if (fallingTrees.isEmpty()) 0 else fallingTrees.entries
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${(it.value * 30f).toInt()}" }
            .hashCode()

        val effectiveRoofMode = when {
            snap.customizeActive && snap.customizeFocusWallId != null -> "cutaway"
            snap.customizeActive && snap.customizeHideRoofs && snap.roofMode == "closed" -> "cutaway"
            else -> snap.roofMode
        }
        val focusWallId = if (snap.customizeActive) snap.customizeFocusWallId else null
        val hideRoofs = snap.customizeActive && snap.customizeHideRoofs

        val sectionKey = Triple(snap.customWalls, effectiveRoofMode, if (effectiveRoofMode == "cutaway") yaw else 0f)
        if (sectionKey != lastSectionKey) {
            lastSectionKey = sectionKey
            sectionHeights = Farm3DWorld.customCutawayHeights(snap.customWalls, effectiveRoofMode, yaw)
        }
        val cutawayDigest = if (effectiveRoofMode == "cutaway") {
            var h = 17
            for (id in listOf("hw_south", "hw_north", "hw_east", "hw_west")) {
                h = 31 * h + (Farm3DWorld.cutawayWallHeight(id, "cutaway", yaw) * 100f).toInt()
            }
            for ((nx, nz) in listOf(0f to -1f, -1f to 0f, 1f to 0f)) {
                h = 31 * h + (if (sectionFacing(nx, nz, yaw)) 1 else 0)
            }
            for (seg in snap.customWalls) {
                h = 31 * h + seg.id.hashCode()
                h = 31 * h + ((sectionHeights[seg.id] ?: Farm3DWorld.WALL_HEIGHT) * 100f).toInt()
            }
            h
        } else 0
        val stairCutoutCells = Farm3DWorld.stairOpeningCells(
            snap.decorItems.filterNot { it.accessoryId == "climb_ladder" },
            snap.houseOffsetX,
            snap.houseOffsetZ
        )
        val ladderCutoutRects = Farm3DWorld.stairLadderOpeningRects(
            snap.decorItems,
            snap.houseOffsetX,
            snap.houseOffsetZ
        )
        val showingRoof = !hideRoofs && (
            snap.showRoofPreview ||
                effectiveRoofMode == "closed" ||
                (effectiveRoofMode == "cutaway" && snap.selectedRoofId != null)
            )
        val showFloor2 = snap.selectedFloor >= 2 || showingRoof
        val hasAnyF2 = snap.floorOverrides.any {
            it.floor >= 2 && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE
        }
        val hasHouseF2 = snap.floorOverrides.any {
            it.floor >= 2 && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE &&
                Farm3DWorld.isInsideHouse(it.gx + 0.5f, it.gz + 0.5f, snap.houseOffsetX, snap.houseOffsetZ)
        }
        val hideRoofsEffective = hideRoofs || (!showingRoof && hasAnyF2)
        val worldRoofMode = if (showingRoof) "closed" else effectiveRoofMode
        val floor1RoofModeEffective = if (showFloor2 || showingRoof) "closed" else worldRoofMode
        val effectiveFocusWallId = if (showingRoof) null else focusWallId
        activeCropSpecsScratch.clear()
        for (p in snap.plots) {
            if (p.species.isNotBlank() && Farm3DWorld.isFarmableSlot(p.slotIndex.toInt())) {
                Farm3DModelCatalog.cropSpecForPlot(p.species, p.stage.toInt().coerceIn(0, 3))?.let {
                    activeCropSpecsScratch.add(it)
                }
            }
        }
        val cropGltfLoadedDigest = gltfCache.loadedDigest(activeCropSpecsScratch)
        activeForestSpecsScratch.clear()
        for (pid in PineVarietyCatalog.FOREST_PINE_MODEL_IDS) {
            Farm3DModelCatalog.specFor(pid)?.let { activeForestSpecsScratch.add(it) }
        }
        for (nid in NatureVarietyCatalog.FOREST_OAK_MODEL_IDS) {
            Farm3DModelCatalog.specFor(nid)?.let { activeForestSpecsScratch.add(it) }
        }
        for (bid in NatureVarietyCatalog.FOREST_BUSH_MODEL_IDS) {
            Farm3DModelCatalog.specFor(bid)?.let { activeForestSpecsScratch.add(it) }
        }
        val forestGltfLoadedDigest = gltfCache.loadedDigest(activeForestSpecsScratch)
        val cropHealthBucket = if (snap.plots.any { it.species.isNotBlank() }) snap.nowMs / 60_000L else 0L
        val nextWorldKey = arrayOf<Any?>(
            plotsDigest,
            cropGltfLoadedDigest,
            forestGltfLoadedDigest,
            cropHealthBucket,
            modelLitProgram != 0,
            worldRoofMode,
            floor1RoofModeEffective,
            showingRoof,
            showFloor2,
            snap.selectedFloor,
            snap.showRoofPreview,
            stairCutoutCells.hashCode(),
            ladderCutoutRects.hashCode(),
            Farm3DWorld.activeFloorHeightsDigest,
            effectiveFocusWallId,
            hideRoofsEffective,
            cutawayDigest,
            snap.wallColors,
            snap.wallStyles,
            snap.floorStyles,
            snap.season,
            isNight,
            snowStep,
            cwHash,
            snap.useDynamicBaseWalls,
            snap.houseHasHall,
            snap.floorOverrides.hashCode(),
            snap.houseRoofs.hashCode(),
            snap.houseOffsetX,
            snap.houseOffsetZ,
            snap.barnOffsetX,
            snap.barnOffsetZ,
            snap.selectedWallIds,
            snap.selectedRoofId,
            snap.selectedBuildingKind,
            activeCutIds,
            forestLogsDigest,
            fallDigest,
            if (activeCutIds.isNotEmpty()) snap.nowMs / 60_000L else 0L,
            snap.clearedPileIds,
            lodReduced
        ).contentHashCode()
        if (nextWorldKey != worldCacheKey) {
            worldCacheKey = nextWorldKey
            staticWorldBatch.reset()
            barnWaterBatch.reset()
            Farm3DWorldModels.buildGroundAndPathsWithPlots(staticWorldBatch, snap.season, snowCover, snap.plots, isNight, lodReduced)
            val structureStart = staticWorldBatch.vertexCount
            Farm3DWorldModels.buildFarmhouse(
                staticWorldBatch, floor1RoofModeEffective, snap.wallColors, snap.floorStyles, isNight,
                useDynamicBaseWalls = snap.useDynamicBaseWalls,
                season = snap.season,
                offsetX = snap.houseOffsetX,
                offsetZ = snap.houseOffsetZ,
                isSelected = snap.selectedBuildingKind == "house",
                floorOverrides = snap.floorOverrides.filter { it.floor <= 1 },
                renderBaseRoof = false, cameraYaw = yaw,
                focusWallId = if (snap.selectedFloor <= 1) effectiveFocusWallId else null,
                hideRoofs = hideRoofsEffective,
                hasHall = snap.houseHasHall,
                hasFloor2 = hasHouseF2
            )
            Farm3DWorldModels.buildCustomWallsAndFloors(
                staticWorldBatch, snap.customWalls, snap.floorOverrides,
                floor1RoofModeEffective, isNight,
                selectedWallIds = snap.selectedWallIds, cameraYaw = yaw, wallColors = snap.wallColors,
                focusWallId = if (snap.selectedFloor <= 1) effectiveFocusWallId else null, wallStyles = snap.wallStyles,
                floorFilter = 1,
                season = snap.season,
                openGateIds = snap.openGateIds,
                renderDynamicGates = true
            )
            var nextFloor2SlabPickMesh: FarmPickMesh? = null
            if (showFloor2) {
                val maxVisibleFloor = if (showingRoof) {
                    com.example.data.model.MAX_HOUSE_FLOORS
                } else {
                    snap.selectedFloor.coerceIn(2, com.example.data.model.MAX_HOUSE_FLOORS)
                }
                for (fl in 2..maxVisibleFloor) {
                    val hasFloorData = fl == 2 ||
                        snap.floorOverrides.any { it.floor == fl && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE } ||
                        snap.customWalls.any { it.floor == fl }
                    if (!hasFloorData) continue
                    val flStairCutouts = if (fl == 2) stairCutoutCells else {
                        Farm3DWorld.stairOpeningCells(
                            snap.decorItems.filterNot { it.accessoryId == "climb_ladder" },
                            snap.houseOffsetX, snap.houseOffsetZ, targetFloor = fl
                        )
                    }
                    val flLadderCutouts = if (fl == 2) ladderCutoutRects else {
                        Farm3DWorld.stairLadderOpeningRects(
                            snap.decorItems, snap.houseOffsetX, snap.houseOffsetZ, targetFloor = fl
                        )
                    }
                    Farm3DWorldModels.buildCustomWallsAndFloors(
                        staticWorldBatch, snap.customWalls, snap.floorOverrides, worldRoofMode, isNight,
                        selectedWallIds = snap.selectedWallIds, cameraYaw = yaw, wallColors = snap.wallColors,
                        focusWallId = if (snap.selectedFloor == fl) effectiveFocusWallId else null, wallStyles = snap.wallStyles,
                        floorFilter = fl,
                        stairCutoutCells = flStairCutouts,
                        ladderCutoutRects = flLadderCutouts,
                        onFloorSlabPickMesh = if (fl == 2) { m -> nextFloor2SlabPickMesh = m } else null,
                        season = snap.season,
                        openGateIds = snap.openGateIds,
                        renderDynamicGates = true
                    )
                }
            }
            floor2SlabPickMesh = nextFloor2SlabPickMesh
            val roofs = mutableListOf<Pair<com.example.data.model.CustomRoofSpec, FarmPickMesh>>()
            Farm3DWorldModels.buildCustomRoofs(
                staticWorldBatch, snap.houseRoofs, worldRoofMode,
                selectedRoofId = snap.selectedRoofId,
                hideRoofs = hideRoofsEffective,
                elevatedRoofCheck = { roof ->
                    snap.floorOverrides.any {
                        it.floor >= 2 && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE &&
                            (it.gx + 0.5f) in (roof.minX - 0.3f)..(roof.maxX + 0.3f) &&
                            (it.gz + 0.5f) in (roof.minZ - 0.3f)..(roof.maxZ + 0.3f)
                    }
                },
                onPickMesh = { roof, mesh -> roofs.add(roof to mesh) }
            )
            roofPickMeshes = roofs
            val housePickMesh = staticWorldBatch.pickMesh(structureStart)
            val forest = mutableListOf<Pair<Farm3DHitResult, FarmPickMesh>>()
            val nextForestGltfInstances = mutableListOf<ExternalGltfInstance>()
            val renderedForestTreeIds = HashSet<String>()
            if (modelLitProgram != 0) {
                val regrowthMs = com.example.viewmodel.FOREST_REGROWTH_MS.toFloat().coerceAtLeast(1f)
                for (tree in Farm3DWorld.FOREST_TREES) {
                    val modelId: String
                    val scaleXZ: Float
                    val scaleY: Float
                    val yawOffsetDeg: Float
                    val flipX: Boolean
                    val barkTint: Rgba
                    val foliageTint: Rgba
                    val shadowRadiusX: Float
                    val shadowRadiusZ: Float
                    if (tree.species == "pine") {
                        val v = PineVarietyCatalog.forestPineVisual(tree, snap.season)
                        modelId = v.modelId; scaleXZ = v.scaleXZ; scaleY = v.scaleY
                        yawOffsetDeg = v.yawOffsetDeg; flipX = v.flipX
                        barkTint = v.barkTint; foliageTint = v.foliageTint
                        shadowRadiusX = v.shadowRadiusX; shadowRadiusZ = v.shadowRadiusZ
                    } else {
                        val v = NatureVarietyCatalog.forestOakVisual(tree, snap.season)
                        modelId = v.modelId; scaleXZ = v.scaleXZ; scaleY = v.scaleY
                        yawOffsetDeg = v.yawOffsetDeg; flipX = v.flipX
                        barkTint = v.barkTint; foliageTint = v.foliageTint
                        shadowRadiusX = v.shadowRadiusX; shadowRadiusZ = v.shadowRadiusZ
                    }
                    val treeSpec = Farm3DModelCatalog.specFor(modelId) ?: continue
                    val treeAsset = gltfCache.getOrRequestAsync(treeSpec, textureAssets) { boostFps(0.8f) }?.also {
                        lastForestGltfById[tree.id] = it
                    } ?: lastForestGltfById[tree.id] ?: continue

                    val regrowAt = snap.forestCutData[tree.id] ?: 0L
                    val fallProgress = fallingTrees[tree.id]
                    val isFalling = fallProgress != null && fallProgress < 1f
                    val isFallen = !isFalling && Farm3DWorld.isForestTreeFallen(regrowAt)
                    val isRegrowing = !isFalling && !isFallen && regrowAt > snap.nowMs
                    val growth01 = if (isRegrowing) {
                        (1f - ((regrowAt - snap.nowMs).toFloat() / regrowthMs)).coerceIn(0f, 1f)
                    } else 1f
                    val isStumpOnly = isRegrowing && growth01 < 0.16f
                    val treeLeafDensity = if (tree.species == "pine") 1.0f else NatureVarietyCatalog.seasonalLeafDensity(modelId, snap.season)
                    renderedForestTreeIds.add(tree.id)

                    if (fallProgress != null && fallProgress < 1f) {
                        val ease = fallProgress * fallProgress
                        val stumpPos = Farm3DWorld.forestTreeStumpPos(tree, snap.forestCutData)
                        nextForestGltfInstances.add(
                            ExternalGltfInstance(
                                decorId = "forest_${tree.id}",
                                asset = treeAsset,
                                wx = stumpPos.x,
                                fy = 0.28f * tree.scale.coerceAtLeast(0.8f),
                                wz = stumpPos.z,
                                rotationDeg = tree.yawDeg + yawOffsetDeg,
                                scaleX = scaleXZ,
                                scaleY = scaleY,
                                scaleZ = scaleXZ,
                                flipX = flipX,
                                tint = barkTint,
                                heightMeters = (treeAsset.normalizedBounds.height * scaleY).coerceAtLeast(1.2f),
                                windSwayStrength = 0f,
                                cullDistanceMeters = 68f,
                                minDrawDistanceMeters = 58f,
                                leanXDeg = tree.leanX,
                                leanZDeg = tree.leanZ + ease * 84f,
                                foliageTint = foliageTint,
                                foliageDensity = treeLeafDensity
                            )
                        )
                    } else if (isFallen) {
                        val stumpPos = Farm3DWorld.forestTreeStumpPos(tree, snap.forestCutData)
                        val effRot = tree.yawDeg + yawOffsetDeg
                        nextForestGltfInstances.add(
                            ExternalGltfInstance(
                                decorId = "forest_${tree.id}",
                                asset = treeAsset,
                                wx = stumpPos.x,
                                fy = 0.24f * tree.scale.coerceAtLeast(0.8f),
                                wz = stumpPos.z,
                                rotationDeg = effRot,
                                scaleX = scaleXZ,
                                scaleY = scaleY,
                                scaleZ = scaleXZ,
                                flipX = flipX,
                                tint = barkTint,
                                heightMeters = (treeAsset.normalizedBounds.height * scaleY).coerceAtLeast(1.2f),
                                windSwayStrength = 0f,
                                cullDistanceMeters = 68f,
                                minDrawDistanceMeters = 58f,
                                leanXDeg = tree.leanX,
                                leanZDeg = tree.leanZ + 84f,
                                foliageTint = foliageTint,
                                foliageDensity = treeLeafDensity
                            )
                        )
                        gltfGpuStore.buildWorldPickMesh(
                            prepared = treeAsset,
                            wx = stumpPos.x,
                            fy = 0.24f * tree.scale.coerceAtLeast(0.8f),
                            wz = stumpPos.z,
                            rotationDeg = effRot,
                            scaleX = scaleXZ,
                            scaleY = scaleY,
                            scaleZ = scaleXZ,
                            flipX = flipX,
                            leanXDeg = tree.leanX,
                            leanZDeg = tree.leanZ + 84f
                        )?.let { pick ->
                            forest.add(Farm3DHitResult.ForestTreeHit(tree.copy(wx = stumpPos.x, wz = stumpPos.z)) to pick)
                        }
                    } else if (!isStumpOnly) {
                        val growScale = if (isRegrowing) {
                            val g = ((growth01 - 0.16f) / 0.84f).coerceIn(0f, 1f)
                            0.22f + 0.78f * (g * (2f - g))
                        } else 1f
                        val livePos = Farm3DWorld.forestTreeLivePos(tree, snap.forestCutData)
                        val effRot = tree.yawDeg + (if (isRegrowing) 38f else 0f) + yawOffsetDeg
                        val sx = scaleXZ * growScale
                        val sy = scaleY * growScale
                        nextForestGltfInstances.add(
                            ExternalGltfInstance(
                                decorId = "forest_${tree.id}",
                                asset = treeAsset,
                                wx = livePos.x,
                                fy = 0f,
                                wz = livePos.z,
                                rotationDeg = effRot,
                                scaleX = sx,
                                scaleY = sy,
                                scaleZ = sx,
                                flipX = flipX,
                                tint = barkTint,
                                heightMeters = (treeAsset.normalizedBounds.height * sy).coerceAtLeast(1.0f),
                                windSwayStrength = treeSpec.windSwayStrength,
                                cullDistanceMeters = 68f,
                                minDrawDistanceMeters = 58f,
                                leanXDeg = tree.leanX,
                                leanZDeg = tree.leanZ,
                                foliageTint = foliageTint,
                                shadowRadiusX = shadowRadiusX * growScale,
                                shadowRadiusZ = shadowRadiusZ * growScale,
                                foliageDensity = treeLeafDensity
                            )
                        )
                        gltfGpuStore.buildWorldPickMesh(
                            prepared = treeAsset,
                            wx = livePos.x,
                            fy = 0f,
                            wz = livePos.z,
                            rotationDeg = effRot,
                            scaleX = sx,
                            scaleY = sy,
                            scaleZ = sx,
                            flipX = flipX,
                            leanXDeg = tree.leanX,
                            leanZDeg = tree.leanZ
                        )?.let { pick ->
                            forest.add(Farm3DHitResult.ForestTreeHit(tree.copy(wx = livePos.x, wz = livePos.z)) to pick)
                        }
                    }
                }

                for (bush in NatureVarietyCatalog.forestUndergrowthBushes(snap.season)) {
                    val bushSpec = Farm3DModelCatalog.specFor(bush.modelId) ?: continue
                    val bushAsset = gltfCache.getOrRequestAsync(bushSpec, textureAssets) { boostFps(0.8f) }?.also {
                        lastForestGltfById[bush.id] = it
                    } ?: lastForestGltfById[bush.id] ?: continue
                    val bushLeafDensity = NatureVarietyCatalog.forestBushLeafDensity(bush.modelId, snap.season)
                    nextForestGltfInstances.add(
                        ExternalGltfInstance(
                            decorId = bush.id,
                            asset = bushAsset,
                            wx = bush.wx,
                            fy = 0f,
                            wz = bush.wz,
                            rotationDeg = bush.yawDeg,
                            scaleX = bush.scaleXZ,
                            scaleY = bush.scaleY,
                            scaleZ = bush.scaleXZ,
                            flipX = bush.flipX,
                            tint = Rgba(1f, 1f, 1f, 1f),
                            heightMeters = (bushAsset.normalizedBounds.height * bush.scaleY).coerceAtLeast(0.4f),
                            windSwayStrength = bushSpec.windSwayStrength,
                            cullDistanceMeters = 68f,
                            minDrawDistanceMeters = 58f,
                            foliageTint = bush.foliageTint,
                            accentTint = bush.accentTint,
                            shadowRadiusX = bush.shadowRadiusX,
                            shadowRadiusZ = bush.shadowRadiusZ,
                            foliageDensity = bushLeafDensity
                        )
                    )
                }
            }
            activeForestGltfInstances = nextForestGltfInstances
            Farm3DWorldModels.buildForestGrove(staticWorldBatch, snap.season, snap.forestCutData, snap.nowMs, fallingTrees,
                lodReduced = lodReduced, hasExternalForestTree = { id -> id in renderedForestTreeIds },
                onPickMesh = { hit, mesh -> forest.add(hit to mesh) })
            forestPickMeshes = forest
            Farm3DWorldModels.buildYardPiles(staticWorldBatch, snap.season, snap.clearedPileIds)
            val barnStart = staticWorldBatch.vertexCount
            Farm3DWorldModels.buildBarn(
                staticWorldBatch, effectiveRoofMode, isNight, barnWaterBatch,
                offsetX = snap.barnOffsetX,
                offsetZ = snap.barnOffsetZ,
                isSelected = snap.selectedBuildingKind == "barn",
                cameraYaw = yaw,
                focusWallId = focusWallId
            )
            structurePickMeshes = listOfNotNull(housePickMesh, staticWorldBatch.pickMesh(barnStart))
            val nextCropGltfInstances = mutableListOf<ExternalGltfInstance>()
            val renderedGlbPlotSlots = HashSet<Int>(snap.plots.size)
            val liveCropSlots = HashSet<Int>(snap.plots.size)
            if (modelLitProgram != 0) {
                for (plot in snap.plots) {
                    val slot = plot.slotIndex.toInt()
                    if (!Farm3DWorld.isFarmableSlot(slot) || plot.species.isBlank()) continue
                    liveCropSlots.add(slot)
                    val stage = plot.stage.toInt().coerceIn(0, 3)
                    val cropSpec = Farm3DModelCatalog.cropSpecForPlot(plot.species, stage) ?: continue
                    val cropAsset = gltfCache.getOrRequestAsync(cropSpec, textureAssets) { boostFps(0.8f) }?.also {
                        lastCropGltfBySlot[slot] = it
                    } ?: lastCropGltfBySlot[slot] ?: continue
                    renderedGlbPlotSlots.add(slot)
                    val center = Farm3DWorld.plotWorldCenter(slot)
                    val health = GardenClockEngine.evaluatePlotHealth(plot, snap.nowMs)
                    val sat = health.state.saturation.coerceIn(0.08f, 1f)
                    val effSat = if (plot.bitten) (sat * 0.58f).coerceIn(0.18f, 0.58f) else sat
                    val tint = if (effSat >= 0.99f) {
                        Rgba(1f, 1f, 1f, 1f)
                    } else {
                        Rgba.lerp(Rgba.fromHex(0x886F4B), Rgba(1f, 1f, 1f, 1f), effSat)
                    }
                    val scaleY = (1f - (1f - sat) * 0.14f) * (if (plot.bitten) 0.58f else 1f)
                    val scaleXZ = if (plot.bitten) 0.78f else 1f
                    val hMeters = (cropAsset.normalizedBounds.height * scaleY).coerceAtLeast(0.22f)
                    for ((dx, dz, yawDeg) in Farm3DModelCatalog.cropClusterOffsets(plot.species, slot)) {
                        nextCropGltfInstances.add(
                            ExternalGltfInstance(
                                decorId = "plot_${slot}_${plot.species}",
                                asset = cropAsset,
                                wx = center.x + dx,
                                fy = 0.23f,
                                wz = center.z + dz,
                                rotationDeg = yawDeg,
                                scaleX = scaleXZ,
                                scaleY = scaleY,
                                scaleZ = scaleXZ,
                                flipX = false,
                                tint = tint,
                                heightMeters = hMeters,
                                windSwayStrength = if (plot.bitten) 0f else cropSpec.windSwayStrength,
                                cullDistanceMeters = cropSpec.cullDistanceMeters,
                                leanXDeg = if (plot.bitten) 14f else 0f,
                                leanZDeg = if (plot.bitten) -18f else 0f
                            )
                        )
                    }
                    if (plot.bitten) {
                        Farm3DWorldModels.buildBittenCropOverlay(staticWorldBatch, center.x, 0.23f, center.z, plot.species)
                    }
                }
            }
            lastCropGltfBySlot.keys.retainAll(liveCropSlots)
            activeCropGltfInstances = nextCropGltfInstances
            Farm3DWorldModels.buildFarmFieldAndCrops(
                b = staticWorldBatch,
                plots = snap.plots,
                nowMs = snap.nowMs,
                animTime = 0f,
                hasExternalCropModel = { slot, _, _ -> slot in renderedGlbPlotSlots }
            )
        }

        // Rebuild static decor/tree/furniture batch ONLY when decor transforms/state/selection/season/trough change
        val hasCoverActors = snap.selfAction in COVER_OCCUPANCY_ACTIONS ||
            snap.avatars.any { it.userId != snap.selfUid && it.activeAction in COVER_OCCUPANCY_ACTIONS }
        val coverOccupancy: Map<String, Int> = if (!hasCoverActors) {
            emptyMap()
        } else {
            val out = HashMap<String, Int>(4)
            for (decor in snap.decorItems) {
                if (decor.accessoryId != "cozy_sofa" && decor.accessoryId != "double_bed") continue
                val sofa = decor.accessoryId == "cozy_sofa"
                val cx = Farm3DWorld.normToWorldX(decor.posX)
                val cz = Farm3DWorld.normToWorldZ(decor.posY)
                val cachedScale = decorScaleCache[decor.id]
                val (wScale, dScale) = if (cachedScale != null && cachedScale.first == decor.customSpec) {
                    cachedScale.second
                } else {
                    val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
                    val cSpec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
                    val pair = cSpec.widthScale to cSpec.depthScale
                    decorScaleCache[decor.id] = decor.customSpec to pair
                    pair
                }
                var mask = 0
                fun checkSeat(wx: Float, wz: Float, action: String) {
                    val matches = if (sofa) {
                        action in setOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo", "pull_blanket")
                    } else {
                        action == "sleep" || action == "pull_quilt"
                    }
                    if (matches) {
                        mask = mask or coverSeatMask(
                            wx - cx,
                            wz - cz,
                            decor.rotationDeg,
                            decor.scale,
                            decor.flipX,
                            widthScale = wScale,
                            depthScale = dScale
                        )
                    }
                }
                checkSeat(selfCurX, selfCurZ, snap.selfAction)
                for (av in snap.avatars) {
                    if (av.userId != snap.selfUid) {
                        checkSeat(Farm3DWorld.normToWorldX(av.posX), Farm3DWorld.normToWorldZ(av.posY), av.activeAction)
                    }
                }
                if (mask != 0) out[decor.id] = mask
            }
            out
        }
        val sofaSittingCount = snap.avatars.count { it.userId != snap.selfUid && it.activeAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo") } +
            (if (snap.selfAction in listOf("cozy_tv", "sit_sofa", "sip_tea", "eat_popcorn", "sip_eat_combo")) 1 else 0)
        val sofaOccupiedByTwo = sofaSittingCount >= 2
        val bathOccupied = snap.selfAction == "bath" || snap.avatars.any { it.activeAction == "bath" }
        val troughStep = (snap.waterTroughLevel * 20f).toInt()

        var propsDigest = 17
        for (decor in snap.decorItems) {
            val treeGrowth = computeTreeGrowthVisual(
                isStarter = decor.id.startsWith("std_"),
                plantedMs = decor.plantedAt.toEpochMsOrNull(),
                nowMs = snap.nowMs
            )
            val treeStage = treeGrowth.stage
            val lastH = decor.lastHarvestedAt.toEpochMs()
            val hasFruit = (snap.nowMs - lastH) >= 120_000L
            propsDigest = 31 * propsDigest + decor.id.hashCode()
            propsDigest = 31 * propsDigest + decor.accessoryId.hashCode()
            propsDigest = 31 * propsDigest + (decor.posX * 1000.0).toInt()
            propsDigest = 31 * propsDigest + (decor.posY * 1000.0).toInt()
            propsDigest = 31 * propsDigest + (decor.rotationDeg * 10.0).toInt()
            propsDigest = 31 * propsDigest + (decor.scale * 100.0).toInt()
            propsDigest = 31 * propsDigest + (if (decor.flipX) 1 else 0)
            propsDigest = 31 * propsDigest + decor.level.toInt()
            propsDigest = 31 * propsDigest + decor.floorLevel
            propsDigest = 31 * propsDigest + decor.wallMount.hashCode()
            propsDigest = 31 * propsDigest + decor.customSpec.hashCode()
            propsDigest = 31 * propsDigest + treeStage
            propsDigest = 31 * propsDigest + (if (hasFruit) 1 else 0)
        }
        val wardrobeStep = (wardrobeOpenAmount * 12f).toInt()
        val feedStep = (snap.cornerFeedBowlLevel * 10f).toInt()
        val waterBowlStep = (snap.cornerWaterBowlLevel * 10f).toInt()
        val sofaBlanketStep = (sofaBlanketProgress * 16f).toInt()
        val bedQuiltStep = (bedQuiltProgress * 16f).toInt()
        val parkedWheelbarrowLogs = (snap.forestCutData[com.example.data.model.WHEELBARROW_LOGS_KEY] ?: 0L).toInt().coerceIn(0, 8)
        val doorWalls = (if (snap.useDynamicBaseWalls) emptyList() else Farm3DWorld.shiftedDefaultHouseWalls(snap.houseOffsetX, snap.houseOffsetZ)) + snap.customWalls
        val barnAnchorWalls = Farm3DWorld.shiftedDefaultBarnWalls(snap.barnOffsetX, snap.barnOffsetZ)
        val decorAnchorWalls = doorWalls + barnAnchorWalls
        val hiddenWallKey = arrayOf<Any?>(
            cwHash,
            effectiveRoofMode,
            worldRoofMode,
            floor1RoofModeEffective,
            showFloor2,
            snap.selectedFloor,
            cutawayDigest,
            effectiveFocusWallId,
            propsDigest,
            snap.useDynamicBaseWalls,
            snap.houseOffsetX,
            snap.houseOffsetZ,
            snap.barnOffsetX,
            snap.barnOffsetZ
        ).contentHashCode()
        if (hiddenWallKey != lastHiddenWallDecorKey) {
            lastHiddenWallDecorKey = hiddenWallKey
            val wallsWithHeight = doorWalls.map { w ->
                val wMode = if (w.floor <= 1) floor1RoofModeEffective else worldRoofMode
                val wFocus = if (w.floor <= 1) {
                    if (snap.selectedFloor <= 1) effectiveFocusWallId else null
                } else {
                    if (snap.selectedFloor >= 2) effectiveFocusWallId else null
                }
                val h = when {
                    wFocus != null -> if (w.id == wFocus) w.height else 0.18f
                    wMode == "closed" -> w.height
                    wMode == effectiveRoofMode -> sectionHeights[w.id] ?: Farm3DWorld.cutawayWallHeight(w.id, wMode, yaw)
                    else -> Farm3DWorld.cutawayWallHeight(w.id, wMode, yaw)
                }
                w to h
            } + barnAnchorWalls.map { w ->
                w to Farm3DWorld.barnFixedWallHeight(w.id, effectiveRoofMode, yaw, effectiveFocusWallId)
            }
            val nextHidden = HashSet<String>()
            for (decor in snap.decorItems) {
                val decorRoofMode = when {
                    decor.zone == "barn" -> effectiveRoofMode
                    decor.floorLevel <= 1 -> floor1RoofModeEffective
                    else -> worldRoofMode
                }
                if (isWallMountedDecor(decor.accessoryId) && !isWallMountedDecorVisible(
                        accessoryId = decor.accessoryId,
                        wx = Farm3DWorld.normToWorldX(decor.posX),
                        wz = Farm3DWorld.normToWorldZ(decor.posY),
                        wallsWithHeight = wallsWithHeight,
                        roofMode = decorRoofMode,
                        wallMountRaw = decor.wallMount
                    )
                ) {
                    nextHidden.add(decor.id)
                }
            }
            hiddenWallDecorIdsCache = nextHidden
        }
        val hiddenWallDecorIds = hiddenWallDecorIdsCache
        val yardGrowthBucket = if (snap.decorItems.any {
                val plantedMs = it.plantedAt.toEpochMsOrNull()
                !it.id.startsWith("std_") && plantedMs != null && (snap.nowMs - plantedMs) < 18 * 3_600_000L
            }
        ) {
            snap.nowMs / 60_000L
        } else 0L
        activeSceneSpecsScratch.clear()
        for (d in snap.decorItems) {
            val treeGrowth = computeTreeGrowthVisual(
                isStarter = d.id.startsWith("std_"),
                plantedMs = d.plantedAt.toEpochMsOrNull(),
                nowMs = snap.nowMs
            )
            val lastH = d.lastHarvestedAt.toEpochMs()
            val hasFruit = (snap.nowMs - lastH) >= 120_000L
            Farm3DModelCatalog.decorSpecForState(d.accessoryId, treeGrowth.stage, hasFruit)?.let {
                activeSceneSpecsScratch.add(it)
            }
        }
        val gltfLoadedDigest = gltfCache.loadedDigest(activeSceneSpecsScratch)
        val nextPropsKey = arrayOf<Any?>(
            propsDigest,
            decorAnchorWalls,
            snap.selectedFloor,
            Farm3DWorld.activeFloorHeightsDigest,
            snap.showRoofPreview,
            showFloor2,
            showingRoof,
            snap.season,
            isNight,
            effectiveRoofMode,
            worldRoofMode,
            floor1RoofModeEffective,
            hiddenWallDecorIds,
            snap.selectedDecorId,
            snap.isMoveMode,
            sofaOccupiedByTwo,
            coverOccupancy,
            sofaBlanketStep,
            bedQuiltStep,
            bathOccupied,
            troughStep,
            snap.woodshedLogCount,
            snap.fireplaceWoodLevel,
            snap.kitchenBarrelWater,
            snap.gardenBarrelWater,
            feedStep,
            waterBowlStep,
            snap.coffeeTableItems,
            wardrobeStep,
            snap.isPushingWheelbarrow,
            parkedWheelbarrowLogs,
            yardGrowthBucket,
            snap.houseLightsOn,
            snap.sprinklerOffIds,
            snap.servedMeals,
            gltfLoadedDigest,
            modelLitProgram != 0
        ).contentHashCode()
        if (nextPropsKey != propsCacheKey) {
            propsCacheKey = nextPropsKey
            staticPropsBatch.reset()
            staticWaterBatch.reset()
            cachedSprinklers.clear()
            val nextPickMeshes = mutableListOf<DecorPick>()
            val nextGltfInstances = mutableListOf<ExternalGltfInstance>()
            val counterJoins = Farm3DKitchenGeometry.solveCounterJoins(snap.decorItems)
            for (rawDecor in snap.decorItems) {
                if (rawDecor.floorLevel >= 2 && (!showFloor2 || (!showingRoof && rawDecor.floorLevel > snap.selectedFloor))) continue
                val decor = resolveWallDecor(rawDecor, decorAnchorWalls) ?: continue
                if (decor.accessoryId == "wheelbarrow" && snap.isPushingWheelbarrow) continue
                if (decor.id in hiddenWallDecorIds) continue
                val wx = Farm3DWorld.normToWorldX(decor.posX)
                val wz = Farm3DWorld.normToWorldZ(decor.posY)
                if (decor.accessoryId == "sprinkler" && decor.id !in snap.sprinklerOffIds) {
                    cachedSprinklers.add(Vec3(wx, Farm3DWorld.floorYAt(wx, wz), wz))
                }
                val treeGrowth = computeTreeGrowthVisual(
                    isStarter = decor.id.startsWith("std_"),
                    plantedMs = decor.plantedAt.toEpochMsOrNull(),
                    nowMs = snap.nowMs
                )
                val treeStage = treeGrowth.stage
                val treeGrowth01 = treeGrowth.growth01
                val lastH = decor.lastHarvestedAt.toEpochMs()
                val hasFruit = (snap.nowMs - lastH) >= 120_000L
                val gltfSpec = if (modelLitProgram != 0) {
                    Farm3DModelCatalog.decorSpecForState(decor.accessoryId, treeStage, hasFruit)
                } else null
                val gltfAsset = gltfSpec?.let { spec ->
                    gltfCache.getOrRequestAsync(spec, textureAssets) { boostFps(0.8f) }?.also {
                        lastDecorGltfById[decor.id] = it
                    } ?: lastDecorGltfById[decor.id]
                }
                if (gltfSpec != null && gltfAsset != null) {
                    if (decor.id == snap.selectedDecorId) {
                        Farm3DPropModels.buildSelectionRingOnly(
                            b = staticPropsBatch,
                            decor = decor,
                            isMoveMode = snap.isMoveMode,
                            houseOffsetX = snap.houseOffsetX,
                            houseOffsetZ = snap.houseOffsetZ
                        )
                    }
                    val fy = Farm3DWorld.decorFloorY(decor, snap.houseOffsetX, snap.houseOffsetZ)
                    val s = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
                    val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
                    val cSpec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
                    val rXf = InteriorCc0ModelSpecs.visualTransformFor(decor.accessoryId, treeStage, treeGrowth01)
                    val effRotDeg = decor.rotationDeg.toFloat() + (rXf?.yawOffsetDeg ?: 0f)
                    val sx = s * cSpec.widthScale * (rXf?.scaleX ?: 1f)
                    val sy = s * cSpec.heightScale * (rXf?.scaleY ?: 1f)
                    val sz = s * (if (gltfSpec.symmetricFootprint || decor.accessoryId == "ceramic_pot") cSpec.widthScale else cSpec.depthScale) * (rXf?.scaleZ ?: 1f)
                    val baseTint = if (gltfSpec.allowMaterialTint) {
                        val overrides = Farm3DMaterialOverrides.overridesForDecor(cap, cSpec)
                        overrides[gltfSpec.defaultMatId]?.color ?: Rgba(1f, 1f, 1f, 1f)
                    } else {
                        PineVarietyCatalog.placedPineBarkTint(decor.accessoryId)
                            ?: NatureVarietyCatalog.placedBarkTint(decor.accessoryId)
                            ?: Rgba(1f, 1f, 1f, 1f)
                    }
                    val foliageTint = PineVarietyCatalog.placedPineFoliageTint(decor.id, decor.accessoryId, snap.season)
                        ?: NatureVarietyCatalog.placedFoliageTint(decor.id, decor.accessoryId, snap.season)
                    val accentTint = NatureVarietyCatalog.placedAccentTint(decor.id, decor.accessoryId, snap.season)
                    val foliageDensity = NatureVarietyCatalog.seasonalLeafDensity(decor.accessoryId, snap.season)
                    // Yeni Paket Faz 2 — GLB perdeler açılış animasyonu için per-frame çizilir:
                    // statik instance'a eklenmez (rod+drape ayrımı dynamic pass'te primitive bazında yapılır).
                    if (decor.accessoryId !in com.example.data.model.OpenPropCatalog.curtainGlbPropIds) {
                        nextGltfInstances.add(
                        ExternalGltfInstance(
                            decorId = decor.id,
                            asset = gltfAsset,
                            wx = wx,
                            fy = fy,
                            wz = wz,
                            rotationDeg = effRotDeg,
                            scaleX = sx,
                            scaleY = sy,
                            scaleZ = sz,
                            flipX = decor.flipX,
                            tint = baseTint,
                            heightMeters = (gltfAsset.normalizedBounds.height * sy).coerceAtLeast(0.4f),
                            windSwayStrength = gltfSpec.windSwayStrength,
                            cullDistanceMeters = gltfSpec.cullDistanceMeters,
                            foliageTint = foliageTint,
                            accentTint = accentTint,
                            foliageDensity = foliageDensity
                        )
                    )
                    }
                    gltfGpuStore.buildWorldPickMesh(
                        prepared = gltfAsset,
                        wx = wx,
                        fy = fy,
                        wz = wz,
                        rotationDeg = effRotDeg,
                        scaleX = sx,
                        scaleY = sy,
                        scaleZ = sz,
                        flipX = decor.flipX
                    )?.let { nextPickMeshes.add(DecorPick(decor.id, it)) }
                    continue
                }
                var pickStart = staticPropsBatch.vertexCount
                val propRoofMode = when {
                    decor.zone == "barn" -> effectiveRoofMode
                    decor.floorLevel <= 1 -> floor1RoofModeEffective
                    else -> worldRoofMode
                }
                Farm3DPropModels.buildDecorProp(
                    b = staticPropsBatch,
                    decor = decor,
                    season = snap.season,
                    animTime = 0f,
                    isNight = isNight,
                    isSelected = decor.id == snap.selectedDecorId,
                    isMoveMode = snap.isMoveMode && decor.id == snap.selectedDecorId,
                    isSofaOccupiedByTwo = sofaOccupiedByTwo,
                    isBathtubOccupied = bathOccupied,
                    treeStage = treeStage,
                    treeHasFruit = hasFruit,
                    roofMode = propRoofMode,
                    includeDynamicFx = false,
                    waterB = staticWaterBatch,
                    waterTroughLevel = snap.waterTroughLevel,
                    woodshedLogCount = snap.woodshedLogCount,
                    fireplaceWoodLevel = snap.fireplaceWoodLevel,
                    kitchenBarrelWater = snap.kitchenBarrelWater,
                    cornerFeedBowlLevel = snap.cornerFeedBowlLevel,
                    cornerWaterBowlLevel = snap.cornerWaterBowlLevel,
                    coffeeTableItems = snap.coffeeTableItems,
                    wardrobeOpenAmount = wardrobeOpenAmount,
                    sofaBlanket = snap.sofaBlanketCovered,
                    bedQuiltClosed = snap.bedQuiltCovered,
                    gardenBarrelWater = snap.gardenBarrelWater,
                    sofaBlanketProgress = sofaBlanketProgress,
                    bedQuiltProgress = bedQuiltProgress,
                    coverOccupancy = coverOccupancy[decor.id] ?: 0,
                    parkedWheelbarrowLogs = parkedWheelbarrowLogs,
                    treeGrowth01 = treeGrowth01,
                    houseLightsOn = snap.houseLightsOn,
                    tvOn = snap.tvOn,
                    sprinklerOn = decor.id !in snap.sprinklerOffIds,
                    readyMealsCount = snap.readyMealsCount,
                    servedMeals = snap.servedMeals,
                    counterJoin = if (decor.accessoryId == "kitchen_counter") counterJoins[decor.id] else null,
                    onPickGeometryStart = { pickStart = staticPropsBatch.vertexCount }
                )
                staticPropsBatch.pickMesh(pickStart)?.let { nextPickMeshes.add(DecorPick(decor.id, it)) }
            }
            if (lastDecorGltfById.isNotEmpty()) {
                val liveDecorIds = HashSet<String>(snap.decorItems.size)
                for (d in snap.decorItems) liveDecorIds.add(d.id)
                lastDecorGltfById.keys.retainAll(liveDecorIds)
            }
            decorPickMeshes = nextPickMeshes
            activeGltfInstances = nextGltfInstances
        }
        val sprinklers = cachedSprinklers

        // Rebuild only lightweight animated actors, pets, dynamic prop FX, and ground contact blob shadows
        dynamicActorsBatch.reset()
        dynamicWaterBatch.reset()
        blobShadowBatch.reset()
        val shadowProj = Farm3DEnvironment.resolveShadowProjection(sunX, sunY, sunZ, isNight, snap.weatherId)
        val liveDoors = mutableSetOf<String>()
        val liveWindows = mutableSetOf<String>()
        val houseMidX = Farm3DWorld.HOUSE_MID_X + snap.houseOffsetX
        val houseMidZ = Farm3DWorld.HOUSE_MID_Z + snap.houseOffsetZ
        val doorWallsTopology = wallTopologyFor(doorWalls, snap.houseOffsetX, snap.houseOffsetZ)
        for (wall in doorWalls) {
            if (!showFloor2 && wall.floor >= 2) continue
            val wallRoofMode = if (wall.floor <= 1) floor1RoofModeEffective else worldRoofMode
            if (!isDoorVisibleInRoofMode(wallRoofMode)) continue
            val horizontal = kotlin.math.abs(wall.x1-wall.x0) >= kotlin.math.abs(wall.z1-wall.z0)
            val len = if (horizontal) kotlin.math.abs(wall.x1-wall.x0) else kotlin.math.abs(wall.z1-wall.z0)
            if (len < 0.35f) continue
            val wallFocusId = if (wall.floor <= 1) {
                if (snap.selectedFloor <= 1) effectiveFocusWallId else null
            } else {
                if (snap.selectedFloor >= 2) effectiveFocusWallId else null
            }
            val wallH = when {
                wallFocusId != null -> if (wall.id == wallFocusId) wall.height else 0.18f
                wallRoofMode == "closed" -> wall.height
                wallRoofMode == effectiveRoofMode -> sectionHeights[wall.id] ?: Farm3DWorld.cutawayWallHeight(wall.id, wallRoofMode, yaw)
                else -> Farm3DWorld.cutawayWallHeight(wall.id, wallRoofMode, yaw)
            }
            val wallFloor = if (wall.floor >= 2) 2 else 1
            for ((index, opening) in wall.effectiveOpenings.filter { it.kind == "door" }.sortedBy { it.offset }.withIndex()) {
                val key = "${wall.id}:$index"
                liveDoors.add(key)
                val base = wallBaseY(wall)
                val p = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningPlacement(wall, opening, base)
                val selfOnWallFloor = selfCurFloor == wallFloor
                val near = (selfOnWallFloor && shouldDoorOpenForPath(
                    actorX = selfCurX,
                    actorZ = selfCurZ,
                    path = selfPath.toList(),
                    doorCx = p.cx,
                    doorCz = p.cz,
                    doorWidth = p.width,
                    isHorizontal = p.isHorizontal
                )) || (wallFloor == 1 && snap.avatars.any {
                    it.userId != snap.selfUid && isActorInDoorThreshold(
                        actorX = Farm3DWorld.normToWorldX(it.posX),
                        actorZ = Farm3DWorld.normToWorldZ(it.posY),
                        doorCx = p.cx,
                        doorCz = p.cz,
                        doorWidth = p.width,
                        isHorizontal = p.isHorizontal,
                        thresholdDepth = 0.72f,
                        halfWidthMargin = 0.25f
                    )
                })
                val priorTarget = audioDoorTargets.put(key, near)
                if (priorTarget != null && priorTarget != near && selfOnWallFloor) {
                    val distance = hypot(selfCurX-p.cx,selfCurZ-p.cz)
                    if (distance < 7f) onAudioCue("door",(.64f*(1f-distance/8f)).coerceAtLeast(.12f))
                    if (near && distance < 2.2f) doorReachTimer = 0.55f
                }
                val prev = doorProgress[key] ?: 0f
                val next = advanceDoorProgress(prev, near, dt)
                doorProgress[key] = next
                if (next != prev) boostFps(0.4f)
                val doorStyleId = com.example.data.model.OpeningStyleCatalog.validStyleId(
                    "door",
                    com.example.data.model.ModelCustomSpec.decode(opening.customSpec).openingStyle
                )
                val doorStyle = com.example.data.model.OpeningStyleCatalog.styleFor(doorStyleId)
                val queuedDoorGlb = doorStyle != null && tryQueueOpeningGlb(
                    kind = "door",
                    style = doorStyle,
                    cx = p.cx,
                    cz = p.cz,
                    baseY = p.baseY,
                    horizontal = p.isHorizontal,
                    width = p.width,
                    height = p.height,
                    progress = next
                )
                if (!queuedDoorGlb) {
                    Farm3DWorldModels.buildAnimatedDoor(
                        dynamicActorsBatch,
                        p.cx,
                        p.cz,
                        p.baseY,
                        p.isHorizontal,
                        p.width,
                        p.height,
                        next,
                        rightHinged = (wall.id == "hw_south_door"),
                        customSpecRaw = opening.customSpec
                    )
                }
            }
            val showWindowsOnWall = wallH > 2.35f && len >= 1.25f
            if (showWindowsOnWall) ensureWindowObstacleCache(snap)
            val wallTopology = doorWallsTopology[wall.id]
            for ((wIdx, opening) in wall.effectiveOpenings.filter { it.kind == "window" }.sortedBy { it.offset }.withIndex()) {
                val baseKey = com.example.data.model.ModularWindowGeometry.windowBaseKey(wall.id, opening, wIdx)
                val winSpec = com.example.data.model.ModelCustomSpec.decode(opening.customSpec).windowSpec
                val wallBase = wallBaseY(wall)
                val p = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningPlacement(wall, opening, wallBase)
                val fallbackOut = Farm3DModularWindowRenderer.outwardSignForOpening(
                    p.cx, p.cz, p.isHorizontal, snap.houseOffsetX, snap.houseOffsetZ
                )
                val outwardSign = wallTopology?.outwardSignAtOffset(opening.offset, p.isHorizontal, fallbackOut) ?: fallbackOut
                val isExtWin = FarmWallTopology.isOpeningExterior(wall, opening.offset, wallTopology)
                val windowStyleId = com.example.data.model.OpeningStyleCatalog.validStyleId(
                    "window",
                    com.example.data.model.ModelCustomSpec.decode(opening.customSpec).openingStyle
                )
                val windowStyle = com.example.data.model.OpeningStyleCatalog.styleFor(windowStyleId)
                val safeSwing = computeWindowSafeSwing(p, outwardSign, winSpec)
                // First determine groupCount with zero-progress lookup, then update each group's animation progress
                val probeLayout = com.example.data.model.ModularWindowGeometry.computeLayout(
                    outerWidth = p.width,
                    outerHeight = p.height,
                    sillHeight = p.sillHeight,
                    spec = winSpec,
                    outwardSign = outwardSign,
                    baseY = p.baseY,
                    isExteriorWall = isExtWin,
                    maxSwingFactor = safeSwing
                )
                val gCount = probeLayout.groupCount
                val isTwoPanelSlider = probeLayout.spec.type == com.example.data.model.WindowType.SLIDING &&
                    probeLayout.panels.size == 2 &&
                    gCount == 2
                val g0RawOpen = isTwoPanelSlider && com.example.data.model.ModularWindowGeometry.isGroupOpen(
                    snap.openWindowKeys, baseKey, 0, gCount
                )
                val resolvedGroupProgress = FloatArray(gCount.coerceAtLeast(0))
                var anyGroupOpenOrMoving = false
                for (g in 0 until gCount) {
                    val gKey = com.example.data.model.ModularWindowGeometry.groupKey(baseKey, g)
                    liveWindows.add(gKey)
                    val isOpenRaw = com.example.data.model.ModularWindowGeometry.isGroupOpen(
                        snap.openWindowKeys, baseKey, g, gCount
                    )
                    val isOpen = if (isTwoPanelSlider && g == 1 && g0RawOpen) false else isOpenRaw
                    val prev = windowProgress[gKey] ?: 0f
                    val next = advanceDoorProgress(prev, isOpen, dt)
                    windowProgress[gKey] = next
                    resolvedGroupProgress[g] = next
                    if (next > 0.001f) anyGroupOpenOrMoving = true
                    if (next != prev) boostFps(0.4f)
                }
                if (showWindowsOnWall) {
                    val queuedWindowGlb = if (windowStyle != null) {
                        val styleProgress = resolvedGroupProgress.maxOrNull() ?: 0f
                        tryQueueOpeningGlb(
                            kind = "window",
                            style = windowStyle,
                            cx = p.cx,
                            cz = p.cz,
                            baseY = p.baseY + p.sillHeight,
                            horizontal = p.isHorizontal,
                            width = p.width,
                            height = p.height,
                            progress = styleProgress,
                            outwardSign = outwardSign
                        )
                    } else false
                    if (!queuedWindowGlb) {
                        val animatedLayout = if (!anyGroupOpenOrMoving) {
                            probeLayout
                        } else {
                            com.example.data.model.ModularWindowGeometry.computeLayout(
                                outerWidth = p.width,
                                outerHeight = p.height,
                                sillHeight = p.sillHeight,
                                spec = winSpec,
                                outwardSign = outwardSign,
                                baseY = p.baseY,
                                isExteriorWall = isExtWin,
                                groupProgress = { g -> resolvedGroupProgress.getOrElse(g) { 0f } },
                                maxSwingFactor = safeSwing
                            )
                        }
                        Farm3DModularWindowRenderer.buildModularWindowPanels(
                            b = dynamicActorsBatch,
                            glassB = dynamicWaterBatch,
                            cx = p.cx,
                            cz = p.cz,
                            isHorizontal = p.isHorizontal,
                            layout = animatedLayout,
                            isNight = isNight,
                            customSpecRaw = opening.customSpec
                        )
                    }
                }
            }
        }
        doorProgress.keys.retainAll(liveDoors)
        windowProgress.keys.retainAll(liveWindows)
        audioDoorTargets.keys.retainAll(liveDoors)
        if (doorReachTimer > 0f) doorReachTimer = (doorReachTimer - dt).coerceAtLeast(0f)

        // Smooth animated fence gates + raycast pick meshes
        val liveGateIds = HashSet<String>()
        val nextGatePicks = ArrayList<Pair<Farm3DHitResult.FenceGateHit, FarmPickMesh>>()
        for (gw in snap.customWalls) {
            if (!gw.isFenceGate) continue
            if (snap.selectedFloor >= 2 && gw.floor < 2 && showingRoof.not()) continue
            liveGateIds.add(gw.id)
            val isOpen = gw.id in snap.openGateIds
            val gPrev = gateOpenProgress[gw.id] ?: if (isOpen) 1f else 0f
            val gNext = advanceDoorProgress(gPrev, isOpen, dt)
            gateOpenProgress[gw.id] = gNext
            if (kotlin.math.abs(gNext - (if (isOpen) 1f else 0f)) > 0.008f) boostFps(0.35f)
            val baseY = if (gw.floor >= 2) {
                val gcx = (gw.x0 + gw.x1) * 0.5f; val gcz = (gw.z0 + gw.z1) * 0.5f
                Farm3DWorld.floorBaseY(gw.floor, Farm3DWorld.isPointOnHouseFloor2(gcx, gcz, snap.houseOffsetX, snap.houseOffsetZ), gcx, gcz)
            } else 0f
            val pickStart = dynamicActorsBatch.vertexCount
            Farm3DWorldModels.buildFenceGateLeaf(dynamicActorsBatch, gw, gNext, gw.id in snap.selectedWallIds, baseY)
            dynamicActorsBatch.pickMesh(pickStart)?.let { pm ->
                nextGatePicks.add(Farm3DHitResult.FenceGateHit(gw) to pm)
            }
        }
        gateOpenProgress.keys.retainAll(liveGateIds)
        fenceGatePickMeshes = nextGatePicks

        // Smooth fridge door swing
        val fridgeTarget = if (snap.fridgeOpen) 1f else 0f
        if (kotlin.math.abs(fridgeOpenProgress - fridgeTarget) > 0.005f) {
            fridgeOpenProgress = advanceDoorProgress(fridgeOpenProgress, snap.fridgeOpen, dt)
            boostFps(0.4f)
        } else {
            fridgeOpenProgress = fridgeTarget
        }

        // Paint / wood-panel sweep cinematic overlay
        val sweepWallId = snap.paintSweepWallId
        if (sweepWallId != null && snap.paintSweepProgress01 > 0f) {
            val sw = doorWalls.firstOrNull { it.id == sweepWallId }
            if (sw != null) {
                Farm3DWorldModels.buildWallFinishSweepOverlay(
                    dynamicActorsBatch,
                    sw,
                    snap.paintSweepColorId,
                    snap.paintSweepIsWood,
                    snap.paintSweepProgress01
                )
            }
        }

        bathFxTimer += dt
        val emitBathFoam = bathOccupied && bathFxTimer > 0.42f
        if (emitBathFoam) bathFxTimer = 0f
        val bathers = if (bathOccupied) {
            buildList {
                if (snap.selfAction == "bath") {
                    add(Triple(snap.selfTargetX, Farm3DWorld.floorYAt(snap.selfTargetX, snap.selfTargetZ), snap.selfTargetZ))
                }
                for (av in snap.avatars) {
                    if (av.userId != snap.selfUid && av.activeAction == "bath") {
                        val ax = Farm3DWorld.normToWorldX(av.posX)
                        val az = Farm3DWorld.normToWorldZ(av.posY)
                        add(Triple(ax, Farm3DWorld.floorYAt(ax, az), az))
                    }
                }
            }
        } else emptyList()

        val potStirActive = snap.selfAction in setOf("stir_pot", "cook", "prep_pot") && !snap.activeCookingIsPan
        potLidProgress = advanceDoorProgress(potLidProgress, potStirActive || snap.potLidOpenProgress > 0.5f, dt * 1.4f)

        for (decor in snap.decorItems) {
            if (decor.floorLevel >= 2 && (!showFloor2 || (!showingRoof && decor.floorLevel > snap.selectedFloor))) continue
            if (decor.accessoryId == "wheelbarrow" && snap.isPushingWheelbarrow) continue
            if (decor.id in hiddenWallDecorIds) continue
            val dwx = Farm3DWorld.normToWorldX(decor.posX)
            val dwz = Farm3DWorld.normToWorldZ(decor.posY)
            val dfy = Farm3DWorld.decorFloorY(decor, snap.houseOffsetX, snap.houseOffsetZ)
            val isBathFixtureActive = bathers.any { (bx, by, bz) ->
                kotlin.math.abs(by - dfy) < 1.2f && hypot(bx - dwx, bz - dwz) <= 2.45f
            }
            if (emitBathFoam && isBathFixtureActive && (decor.accessoryId == "bathtub" || decor.accessoryId == "shower_head")) {
                particles.emitBurst(dwx, dfy + 0.56f, dwz, "bath")
                particles.emitBurst(dwx, dfy - 0.25f, dwz, "steam")
            }
            if (!isWorldPointNearView(dwx, dfy + 0.8f, dwz)) continue
            if (decor.accessoryId in setOf(
                    "fireplace", "sprinkler", "wishing_well", "tv_stand",
                    "retro_fridge", "curtain", "kitchen_counter", "shower_head"
                )
            ) {
                val cOpen = if (decor.accessoryId == "curtain") {
                    val cPrev = curtainProgress[decor.id] ?: 0f
                    val cNext = advanceDoorProgress(cPrev, decor.id in snap.openCurtainIds, dt)
                    curtainProgress[decor.id] = cNext
                    if (cNext != cPrev) boostFps(0.4f)
                    cNext
                } else 0f
                Farm3DPropModels.buildDynamicPropFx(
                    dynamicActorsBatch,
                    decor,
                    animTime,
                    fireplaceWoodLevel = snap.fireplaceWoodLevel,
                    wellFrame = if (decor.id == wellRun?.wellId) wellFrame ?: WellDrawFrame() else WellDrawFrame(),
                    tvOn = snap.tvOn,
                    sprinklerOn = decor.id !in snap.sprinklerOffIds,
                    fridgeOpenProgress = fridgeOpenProgress,
                    curtainOpenProgress = cOpen,
                    readyMealsCount = snap.readyMealsCount,
                    hideWellBucket = decor.id in snap.hiddenWellBucketIds,
                    potLidOpenProgress = maxOf(potLidProgress, snap.potLidOpenProgress),
                    showerActive = decor.accessoryId == "shower_head" && isBathFixtureActive
                )
            }
            // Yeni Paket Faz 2 — öğe bazlı açılabilir cihaz/kapak/çekmece/lamba bindirmesi
            // (fused GLB gövdeleri için runtime kapak çözümü) + GLB perde drape bunch.
            val openPropSpec = if (modelLitProgram != 0) {
                com.example.data.model.OpenPropCatalog.specFor(decor.accessoryId)
            } else null
            if (openPropSpec != null) {
                if (openPropSpec.kind == com.example.data.model.OpenPropKind.CURTAIN) {
                    val cGlbOpen = decor.id in snap.openCurtainIds
                    val cGlbPrev = curtainProgress[decor.id] ?: if (cGlbOpen) 1f else 0f
                    val cGlbNext = advanceDoorProgress(cGlbPrev, cGlbOpen, dt)
                    curtainProgress[decor.id] = cGlbNext
                    if (cGlbNext != cGlbPrev) boostFps(0.4f)
                    lastDecorGltfById[decor.id]?.let { cAsset ->
                        // Perde duvar-mount: statik GLB pass'iyle aynı duvar/pencere çözümünü kullan;
                        // duvarı çözülemez perde çizilmez (statik gövde de çizilmiyordur).
                        val cResolved = resolveWallDecor(decor, decorAnchorWalls) ?: return@let
                        val cWx = Farm3DWorld.normToWorldX(cResolved.posX)
                        val cWz = Farm3DWorld.normToWorldZ(cResolved.posY)
                        val cFy = Farm3DWorld.decorFloorY(cResolved, snap.houseOffsetX, snap.houseOffsetZ)
                        queueCurtainGlbDraw(cResolved, cAsset, cGlbNext, cWx, cWz, cFy)
                    }
                } else {
                    val pOpen = decor.id in snap.openPropIds
                    val pPrev = propOpenProgress[decor.id] ?: if (pOpen) 1f else 0f
                    val pNext = advanceDoorProgress(pPrev, pOpen, dt)
                    propOpenProgress[decor.id] = pNext
                    if (pNext != pPrev) boostFps(0.4f)
                    if (pNext > 0.004f) {
                        // Duvar-mount Faz 2 cihazları (ör. upper_cabinet) statik gövde gibi
                        // resolveWallDecor konumuyla çizilir; çözülemezse gövde de yok, overlay çizilmez.
                        val pResolved = resolveWallDecor(decor, decorAnchorWalls)
                        if (pResolved != null) {
                        val propAsset = lastDecorGltfById[decor.id]
                        val (pW, pH, pD) = if (propAsset != null) {
                            Triple(propAsset.normalizedBounds.width, propAsset.normalizedBounds.height, propAsset.normalizedBounds.depth)
                        } else {
                            val dd = com.example.data.model.ModelCustomizationCatalog.resolvedDecorDimensions(pResolved)
                            Triple(dd.width, dd.height, dd.depth)
                        }
                        val propCap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
                        val propCSpec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(propCap)
                        val propXf = InteriorCc0ModelSpecs.visualTransformFor(decor.accessoryId, 0, 1f)
                        val propS = pResolved.scale.toFloat().coerceIn(0.45f, 2.0f)
                        val propSx = propS * propCSpec.widthScale * (propXf?.scaleX ?: 1f)
                        val propSy = propS * propCSpec.heightScale * (propXf?.scaleY ?: 1f)
                        val propSz = propS * propCSpec.depthScale * (propXf?.scaleZ ?: 1f)
                        dynamicActorsBatch.push()
                        dynamicActorsBatch.translate(
                            Farm3DWorld.normToWorldX(pResolved.posX),
                            Farm3DWorld.decorFloorY(pResolved, snap.houseOffsetX, snap.houseOffsetZ),
                            Farm3DWorld.normToWorldZ(pResolved.posY)
                        )
                        dynamicActorsBatch.rotateY(pResolved.rotationDeg.toFloat() + (propXf?.yawOffsetDeg ?: 0f))
                        dynamicActorsBatch.scale(if (pResolved.flipX) -propSx else propSx, propSy, propSz)
                        OpenPropOverlayModels.buildOverlay(
                            b = dynamicActorsBatch,
                            spec = openPropSpec,
                            openProgress = pNext,
                            widthM = pW,
                            heightM = pH,
                            depthM = pD,
                            leafTintHex = com.example.data.model.OpenPropCatalog.tintHexFor(decor.accessoryId),
                            isNight = isNight
                        )
                        dynamicActorsBatch.pop()
                        }
                    }
                }
            }
            // Yeni Paket Faz 3 — GLB yataklara yorgan örtü bindirmesi: double_bed/sleep_mat
            // GLB ile değişince (bed_double/bedroll) parametric buildDecorProp yorganı GLB
            // dalındaki `continue` ile atlandığı için burada bedQuiltProgress'e bağlı
            // runtime drape kumaş çizilir. Yalnız GLB asset'i çözülmüş yataklarda çizilir
            // (parametric yolun kendi yorganı ile çift çizim olmaz).
            if (modelLitProgram != 0 && bedQuiltProgress > 0.004f) {
                val quiltVisualId = InteriorCc0ModelSpecs.resolveVisualModelId(decor.accessoryId)
                if (com.example.data.model.SeatingFurnitureCatalog.familyFor(quiltVisualId) ==
                    com.example.data.model.SeatingFurnitureFamily.BED
                ) {
                    val qAsset = lastDecorGltfById[decor.id]
                    if (qAsset != null) {
                        val qResolved = resolveWallDecor(decor, decorAnchorWalls)
                        if (qResolved != null) {
                            val (qW, qH, qD) = Triple(
                                qAsset.normalizedBounds.width,
                                qAsset.normalizedBounds.height,
                                qAsset.normalizedBounds.depth
                            )
                            val qCap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor(decor.accessoryId)
                            val qCSpec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec).clampedTo(qCap)
                            val qXf = InteriorCc0ModelSpecs.visualTransformFor(decor.accessoryId, 0, 1f)
                            val qS = qResolved.scale.toFloat().coerceIn(0.45f, 2.0f)
                            val qSx = qS * qCSpec.widthScale * (qXf?.scaleX ?: 1f)
                            val qSy = qS * qCSpec.heightScale * (qXf?.scaleY ?: 1f)
                            val qSym = Farm3DModelCatalog.isSymmetric(decor.accessoryId)
                            val qSz = qS * (if (qSym) qCSpec.widthScale else qCSpec.depthScale) * (qXf?.scaleZ ?: 1f)
                            dynamicActorsBatch.push()
                            dynamicActorsBatch.translate(
                                Farm3DWorld.normToWorldX(qResolved.posX),
                                Farm3DWorld.decorFloorY(qResolved, snap.houseOffsetX, snap.houseOffsetZ),
                                Farm3DWorld.normToWorldZ(qResolved.posY)
                            )
                            dynamicActorsBatch.rotateY(qResolved.rotationDeg.toFloat() + (qXf?.yawOffsetDeg ?: 0f))
                            dynamicActorsBatch.scale(if (qResolved.flipX) -qSx else qSx, qSy, qSz)
                            SeatingFurnitureOverlayModels.buildQuilt(
                                b = dynamicActorsBatch,
                                widthM = qW,
                                heightM = qH,
                                depthM = qD,
                                quiltProgress = bedQuiltProgress
                            )
                            dynamicActorsBatch.pop()
                        }
                    }
                }
            }
            if (decor.accessoryId == "fairy_lights" ||
                decor.accessoryId.startsWith("rug_") ||
                decor.accessoryId == "sleep_mat" ||
                decor.accessoryId == "wildflower_clump" ||
                decor.accessoryId == "grass_tuft" ||
                decor.accessoryId == "flower_3_group" ||
                decor.accessoryId == "flower_4_group" ||
                decor.accessoryId == "clover_1" ||
                decor.accessoryId == "grass_wispy_tall" ||
                decor.accessoryId == "grass_common_tall" ||
                decor.accessoryId == "pebble_round_1" ||
                decor.accessoryId == "pebble_round_4" ||
                decor.accessoryId == "pebble_square_1" ||
                decor.accessoryId == "rock_path_round_small_1" ||
                decor.accessoryId == "rock_path_square_small_2" ||
                decor.accessoryId == "rock_path_square_wide" ||
                decor.accessoryId == "mushroom_common" ||
                isWallMountedDecor(decor.accessoryId)
            ) continue
            val ds = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
            val dDims = com.example.data.model.ModelCustomizationCatalog.resolvedDecorDimensions(decor)
            val (rx, rz, alpha) = when {
                decor.accessoryId.startsWith("tree_") || decor.accessoryId in listOf("oak_tree", "apple_tree", "cypress_tree") -> {
                    val r = if (decor.accessoryId == "cypress_tree") 0.85f else 1.28f
                    Triple(r * ds, r * ds, 0.25f)
                }
                decor.accessoryId == "maple_tree" -> Triple(1.55f * ds, 1.35f * ds, 0.24f)
                decor.accessoryId == "birch_tree" -> Triple(1.05f * ds, 0.95f * ds, 0.22f)
                decor.accessoryId == "common_tree_3" -> Triple(1.08f * ds, 1.08f * ds, 0.23f)
                decor.accessoryId == "common_tree_5" -> Triple(1.25f * ds, 1.32f * ds, 0.23f)
                decor.accessoryId == "pine_tree_1" -> Triple(1.25f * ds, 1.20f * ds, 0.24f)
                decor.accessoryId == "pine_tree_5" -> Triple(1.42f * ds, 1.38f * ds, 0.24f)
                PineVarietyCatalog.isPineAccessory(decor.accessoryId) -> {
                    val v = PineVarietyCatalog.variantForAccessory(decor.accessoryId)
                    val xs = v?.scaleXZ ?: 1f
                    Triple(1.32f * ds * xs, 1.28f * ds * xs, 0.24f)
                }
                decor.accessoryId == "twisted_tree_3" -> Triple(1.45f * ds, 1.45f * ds, 0.24f)
                decor.accessoryId == "dead_tree" -> Triple(0.72f * ds, 0.72f * ds, 0.18f)
                decor.accessoryId == "dead_tree_1" -> Triple(0.95f * ds, 0.90f * ds, 0.19f)
                decor.accessoryId == "flowering_bush" -> Triple(0.68f * ds, 0.68f * ds, 0.20f)
                decor.accessoryId == "leafy_bush" -> Triple(0.80f * ds, 0.36f * ds, 0.20f)
                decor.accessoryId == "bush_common" || decor.accessoryId == "bush_common_flowers" -> Triple(0.66f * ds, 0.66f * ds, 0.20f)
                decor.accessoryId == "fern_1" -> Triple(0.60f * ds, 0.56f * ds, 0.16f)
                decor.accessoryId == "plant_1" -> Triple(0.36f * ds, 0.38f * ds, 0.16f)
                decor.accessoryId == "rock_medium_1" -> Triple(0.78f * ds, 0.72f * ds, 0.22f)
                decor.accessoryId == "rock_medium_2" -> Triple(0.74f * ds, 0.62f * ds, 0.22f)
                decor.accessoryId == "rock_medium_3" -> Triple(0.88f * ds, 0.88f * ds, 0.23f)
                decor.accessoryId == "mushroom_laetiporus" -> Triple(0.42f * ds, 0.36f * ds, 0.16f)
                decor.accessoryId in listOf("double_bed", "cozy_sofa", "bathtub", "kitchen_counter", "fireplace", "lounge_set", "patio_sofa_set", "dining_table", "kitchen_bar", "study_desk") ->
                    Triple((dDims.width * 0.54f).coerceAtLeast(0.45f), (dDims.depth * 0.56f).coerceAtLeast(0.38f), 0.19f)
                decor.accessoryId == "gazebo" ->
                    Triple(1.65f * ds, 1.45f * ds, 0.22f)
                decor.accessoryId in listOf("wishing_well", "water_trough", "hay_bale", "wheelbarrow", "birdbath") ->
                    Triple(0.92f * ds, 0.78f * ds, 0.22f)
                decor.accessoryId in listOf("bench", "coffee_table", "tv_stand", "blossom_bush", "bush_rose", "bush_lavender", "bush_boxwood", "garden_planter", "wardrobe", "bookshelf", "retro_fridge") ->
                    Triple((dDims.width * 0.55f).coerceAtLeast(0.36f), (dDims.depth * 0.55f).coerceAtLeast(0.32f), 0.20f)
                else -> Triple((dDims.width * 0.62f).coerceAtLeast(0.34f), (dDims.depth * 0.62f).coerceAtLeast(0.34f), 0.18f)
            }
            val isIndoorDecor = decor.floorLevel >= 2 ||
                Farm3DWorld.isInsideHouse(dwx, dwz, snap.houseOffsetX, snap.houseOffsetZ) ||
                Farm3DWorld.isInsideBarn(dwx, dwz, snap.barnOffsetX, snap.barnOffsetZ)
            val shadowHeight = when {
                isIndoorDecor -> 0f
                decor.accessoryId.startsWith("tree_") || decor.accessoryId in listOf(
                    "oak_tree", "apple_tree", "cypress_tree", "maple_tree", "birch_tree",
                    "common_tree_3", "common_tree_5", "pine_tree_1", "pine_tree_5", "twisted_tree_3", "dead_tree", "dead_tree_1", "gazebo"
                ) || PineVarietyCatalog.isPineAccessory(decor.accessoryId) ||
                    decor.accessoryId in NatureVarietyCatalog.treeCatalogIds() -> 1.15f
                decor.accessoryId in listOf("rock_medium_1", "rock_medium_2", "rock_medium_3", "mushroom_laetiporus") -> 0.45f
                else -> 0.72f
            }
            blobShadowBatch.addProjectedShadow(
                cx = dwx, groundY = dfy, cz = dwz,
                rx = rx, rz = rz, alpha = alpha,
                proj = shadowProj, heightScale = shadowHeight, segments = 10
            )
        }
        for (forestInst in activeForestGltfInstances) {
            if (forestInst.shadowRadiusX <= 0f || !isWorldPointNearView(forestInst.wx, 0.8f, forestInst.wz)) continue
            blobShadowBatch.addProjectedShadow(
                cx = forestInst.wx,
                groundY = 0f,
                cz = forestInst.wz,
                rx = forestInst.shadowRadiusX,
                rz = forestInst.shadowRadiusZ,
                alpha = 0.24f,
                proj = shadowProj,
                heightScale = 1.15f,
                segments = 10
            )
        }

        // Rebuild 3D customize gizmo frame & grab handles (or selected wall edit arrows)
        customizeGizmoBatch.reset()
        val cSession = snap.customizeSession
        if (cSession != null) {
            activeWallEditHandles = emptyList()
            val gFrame = FarmCustomizeHandles.buildFrameForSession(cSession, doorWalls, snap.houseOffsetX, snap.houseOffsetZ)
            if (gFrame != null) {
                val gHandles = FarmCustomizeHandles.buildHandles(gFrame)
                activeCustomizeFrame = gFrame
                activeCustomizeHandles = gHandles
                FarmCustomizeHandles.buildGizmoMesh(customizeGizmoBatch, gFrame, gHandles, activeCustomizeHandleKind)
            } else {
                activeCustomizeFrame = null
                activeCustomizeHandles = emptyList()
            }
        } else {
            activeCustomizeFrame = null
            activeCustomizeHandles = emptyList()
            activeCustomizeHandleKind = null
            val editWall = snap.selectedWallForEdit
            if (editWall != null) {
                val wBase = wallBaseY(editWall)
                val horiz = FarmWallGeometry.isHorizontal(editWall)
                val midY = wBase + editWall.height * 0.55f
                val midX = (editWall.x0 + editWall.x1) * 0.5f
                val midZ = (editWall.z0 + editWall.z1) * 0.5f
                val startLo = if (horiz) minOf(editWall.x0, editWall.x1) else minOf(editWall.z0, editWall.z1)
                val endHi = if (horiz) maxOf(editWall.x0, editWall.x1) else maxOf(editWall.z0, editWall.z1)
                val lineC = if (horiz) (editWall.z0 + editWall.z1) * 0.5f else (editWall.x0 + editWall.x1) * 0.5f
                val sAnchor = if (horiz) Vec3(startLo, midY, lineC) else Vec3(lineC, midY, startLo)
                val eAnchor = if (horiz) Vec3(endHi, midY, lineC) else Vec3(lineC, midY, endHi)
                val sDir = if (horiz) Vec3(-1f, 0f, 0f) else Vec3(0f, 0f, -1f)
                val eDir = if (horiz) Vec3(1f, 0f, 0f) else Vec3(0f, 0f, 1f)
                val arrowLen = 0.72f
                val built = mutableListOf(
                    WallEditHandle(WallEditHandleKind.START, editWall.id, sAnchor, sDir, sAnchor + sDir * arrowLen),
                    WallEditHandle(WallEditHandleKind.END, editWall.id, eAnchor, eDir, eAnchor + eDir * arrowLen)
                )
                if (snap.selectedWallCanExtendUp) {
                    val hAnchor = Vec3(midX, wBase + editWall.height, midZ)
                    val hDir = Vec3(0f, 1f, 0f)
                    built.add(WallEditHandle(WallEditHandleKind.HEIGHT, editWall.id, hAnchor, hDir, hAnchor + hDir * arrowLen))
                }
                activeWallEditHandles = built
                customizeGizmoBatch.setMaterial(Farm3DMaterial.PLAIN)
                for (wh in built) {
                    val active = activeWallEditHandleKind == wh.kind
                    val col = when {
                        active -> Rgba(1f, 0.92f, 0.25f, 0.98f)
                        wh.kind == WallEditHandleKind.HEIGHT -> Rgba(0.28f, 0.72f, 1f, 0.95f)
                        else -> Rgba(0.25f, 0.88f, 0.48f, 0.95f)
                    }
                    val mid = wh.anchorWorld + wh.dirWorld * (arrowLen * 0.42f)
                    val sx = if (kotlin.math.abs(wh.dirWorld.x) > 0.5f) arrowLen * 0.78f else 0.11f
                    val sy = if (kotlin.math.abs(wh.dirWorld.y) > 0.5f) arrowLen * 0.78f else 0.11f
                    val sz = if (kotlin.math.abs(wh.dirWorld.z) > 0.5f) arrowLen * 0.78f else 0.11f
                    customizeGizmoBatch.addRoundedBoxFromBase(mid.x, mid.y - sy * 0.5f, mid.z, sx, sy, sz, col, bevel = 0.02f, snowMask = 0f)
                    val knob = if (active) 0.24f else 0.19f
                    customizeGizmoBatch.addEllipsoid(wh.tipWorld.x, wh.tipWorld.y, wh.tipWorld.z, knob, knob, knob, col, stacks = 5, slices = 8)
                }
                val pKind = activeWallEditHandleKind
                val pDelta = activeWallHandlePreviewDelta
                if ((pKind == WallEditHandleKind.START || pKind == WallEditHandleKind.END) && kotlin.math.abs(pDelta) >= 0.08f) {
                    val activeWh = built.firstOrNull { it.kind == pKind }
                    if (activeWh != null) {
                        val endPt = activeWh.anchorWorld + activeWh.dirWorld * pDelta
                        Farm3DWorldModels.buildWallDragPreview(
                            dynamicWaterBatch,
                            activeWh.anchorWorld.x, activeWh.anchorWorld.z,
                            endPt.x, endPt.z,
                            isValid = true,
                            baseY = wBase + 0.04f
                        )
                    }
                }
            } else {
                activeWallEditHandles = emptyList()
                activeWallEditHandleKind = null
                activeWallHandlePreviewDelta = 0f
            }
            val selRoof = snap.selectedRoofId?.let { rid ->
                snap.houseRoofs.firstOrNull { it.id == rid && it.style != "none" }
            }
            if (selRoof != null) {
                val isBase = selRoof.id == com.example.data.model.BASE_HOUSE_ROOF_ID
                val isFloor2 = selRoof.floor >= 2 || snap.floorOverrides.any {
                    it.floor >= 2 && it.styleId != com.example.data.model.REMOVED_FLOOR_STYLE &&
                        (it.gx + 0.5f) in (selRoof.minX - 0.3f)..(selRoof.maxX + 0.3f) &&
                        (it.gz + 0.5f) in (selRoof.minZ - 0.3f)..(selRoof.maxZ + 0.3f)
                }
                val guideY = Farm3DWorld.roofBaseYForRect(
                    minX = selRoof.minX,
                    minZ = selRoof.minZ,
                    maxX = selRoof.maxX,
                    maxZ = selRoof.maxZ,
                    isBaseHouse = isBase,
                    isFloor2 = isFloor2
                ) + 0.08f
                val baseContourEdges = FarmRoofPolygon.computeContourEdges(selRoof)
                val dragIdx = activeRoofEdgeIndex
                val rawDragDelta = activeRoofEdgePreviewDelta
                val dragEdge = if (dragIdx != null) baseContourEdges.getOrNull(dragIdx) else null
                val dragResult = if (dragEdge != null && kotlin.math.abs(rawDragDelta) >= 0.04f) {
                    FarmRoofPolygon.computeAdjustedRoofEdge(selRoof, dragEdge, rawDragDelta)
                } else null
                val displayRoof = dragResult?.updatedRoof ?: selRoof
                val contourEdges = if (dragResult != null) {
                    FarmRoofPolygon.computeContourEdges(displayRoof)
                } else {
                    baseContourEdges
                }

                // Live translucent roof preview while dragging an arrow so the user sees the exact pulled size.
                if (dragResult != null && displayRoof != selRoof) {
                    val previewY = guideY - 0.06f
                    val previewRects = FarmRoofPolygon.mergeAdjacentRects(displayRoof.effectiveRects)
                    val previewCol = if (dragResult.snappedToCoord != null) {
                        Rgba(0.22f, 0.90f, 0.62f, 0.52f)
                    } else {
                        Rgba(0.98f, 0.78f, 0.28f, 0.48f)
                    }
                    dynamicWaterBatch.setMaterial(Farm3DMaterial.PLAIN)
                    for (pr in previewRects) {
                        dynamicWaterBatch.addBoxFromBase(
                            pr.centerX,
                            previewY,
                            pr.centerZ,
                            pr.width.coerceAtLeast(0.3f),
                            0.20f,
                            pr.depth.coerceAtLeast(0.3f),
                            previewCol,
                            snowMask = 0f
                        )
                    }
                    // Highlight magnetic alignment axis when snapped to merge with an adjacent edge.
                    val snapCoord = dragResult.snappedToCoord
                    if (snapCoord != null && dragEdge != null) {
                        val b = FarmRoofPolygon.boundingRectOf(previewRects)
                        if (b != null) {
                            val snapCol = Rgba(0.16f, 0.98f, 0.68f, 0.95f)
                            val isNS = dragEdge.side == FarmRoofPolygon.EdgeSide.NORTH || dragEdge.side == FarmRoofPolygon.EdgeSide.SOUTH
                            if (isNS) {
                                customizeGizmoBatch.addRoundedBoxFromBase(
                                    b.centerX, guideY + 0.06f, snapCoord,
                                    (b.width + 1.4f).coerceAtLeast(1.0f), 0.14f, 0.14f,
                                    snapCol, bevel = 0.02f, snowMask = 0f
                                )
                            } else {
                                customizeGizmoBatch.addRoundedBoxFromBase(
                                    snapCoord, guideY + 0.06f, b.centerZ,
                                    0.14f, 0.14f, (b.depth + 1.4f).coerceAtLeast(1.0f),
                                    snapCol, bevel = 0.02f, snowMask = 0f
                                )
                            }
                        }
                    }
                }

                customizeGizmoBatch.setMaterial(Farm3DMaterial.PLAIN)
                for (edge in contourEdges) {
                    val col = when {
                        dragResult?.snappedToCoord != null && dragEdge != null &&
                            edge.side == dragEdge.side &&
                            kotlin.math.abs(edge.coord - dragResult.snappedToCoord) <= 0.08f -> Rgba(0.16f, 0.98f, 0.68f, 0.98f)
                        edge.isConcave -> Rgba(0.18f, 0.94f, 0.62f, 0.95f)
                        edge.isManualExtension -> Rgba(0.28f, 0.78f, 1.0f, 0.92f)
                        else -> Rgba(1.0f, 0.86f, 0.28f, 0.85f)
                    }
                    val isNS = edge.side == FarmRoofPolygon.EdgeSide.NORTH || edge.side == FarmRoofPolygon.EdgeSide.SOUTH
                    val sx = if (isNS) edge.length.coerceAtLeast(0.25f) else 0.14f
                    val sz = if (isNS) 0.14f else edge.length.coerceAtLeast(0.25f)
                    customizeGizmoBatch.addRoundedBoxFromBase(
                        edge.midX,
                        guideY,
                        edge.midZ,
                        sx,
                        0.11f,
                        sz,
                        col,
                        bevel = 0.02f,
                        snowMask = 0f
                    )
                }
                val arrowHandles = FarmRoofPolygon.buildRoofEdgeArrowHandles(selRoof, guideY)
                activeRoofEdgeHandles = arrowHandles
                // Shift the actively dragged arrow visually along the live drag delta.
                val displayHandles = if (dragResult != null && dragIdx != null) {
                    arrowHandles.map { h ->
                        if (h.edgeIndex != dragIdx) h else {
                            val shift = dragResult.appliedDeltaM
                            h.copy(
                                anchorWorld = h.anchorWorld + h.dirWorld * shift,
                                tipWorld = h.tipWorld + h.dirWorld * shift
                            )
                        }
                    }
                } else {
                    arrowHandles
                }
                FarmRoofPolygon.buildRoofEdgeArrowsMesh(customizeGizmoBatch, displayHandles, activeRoofEdgeIndex)
            } else {
                activeRoofEdgeHandles = emptyList()
                activeRoofEdgeIndex = null
                activeRoofEdgePreviewDelta = 0f
            }
        }

        // Live translucent wall-drag preview box (green valid / red blocked!)
        snap.wallDragPreview?.let { prev ->
            val prevCx = (prev.x0 + prev.x1) * 0.5f; val prevCz = (prev.z0 + prev.z1) * 0.5f
            val prevBaseY = if (snap.selectedFloor >= 2) {
                Farm3DWorld.floorBaseY(snap.selectedFloor, Farm3DWorld.isPointOnHouseFloor2(prevCx, prevCz, snap.houseOffsetX, snap.houseOffsetZ), prevCx, prevCz) + 0.04f
            } else 0.05f
            Farm3DWorldModels.buildWallDragPreview(dynamicWaterBatch, prev.x0, prev.z0, prev.x1, prev.z1, prev.isValid, baseY = prevBaseY, style = prev.style)
        }

        // Self & partner/pet skeletal textured draw list rebuilt each frame on the GL thread
        activeSkinnedDraws.clear()
        activeHeldToolDraws.clear()
        activeOpeningDraws.clear()
        var skinnedActorsFrame = 0
        var culledActorsFrame = 0

        // Self skeletal 3D avatar (G5 retargeted UAL1+UAL2 + G6 modular hair/outfit + G7 hand sockets)
        val selfCarryingItem = snap.hasWaterBucket || snap.carriedLogsCount > 0
        val doorReachActive = doorReachTimer > 0f && !isRiding && !snap.isPushingWheelbarrow &&
            !selfCarryingItem && (snap.selfAction == "idle" || selfMoving)
        val showStandaloneDoorReach = doorReachActive && !selfMoving && snap.selfAction == "idle" && selfActiveStairAction == null
        val doorReachProgress01 = if (doorReachActive) (1f - doorReachTimer / 0.55f).coerceIn(0f, 1f) else 0f
        val effectiveSelfAction = when {
            selfActiveStairAction != null -> selfActiveStairAction!!
            showStandaloneDoorReach -> "open_door"
            wellFrame?.isReaching == true -> "well_pickup"
            else -> snap.selfAction
        }
        val effectiveSelfPhase = if (wellFrame?.isReaching == true) wellFrame.reach01 else if (doorReachActive) doorReachProgress01 else snap.selfActionPhase01
        val selfPoseOffset = if (!isRiding && !selfMoving) {
            computeFurniturePoseOffset(snap.decorItems, selfCurX, selfCurZ, effectiveSelfAction, forSkinnedAvatar = true)
        } else Vec3(0f, 0f, 0f)
        val selfWx = selfCurX + selfPoseOffset.x
        val selfWz = selfCurZ + selfPoseOffset.z
        val selfWy = fySelf + when {
            isRiding -> {
                // Calibrated seat height on scaled 1.65m horse + gentle stride-synced bob
                val gaitBob = if (selfMoving) 0.026f * kotlin.math.abs(sin(animTime * 5.2f)) else 0.008f * sin(animTime * 1.8f)
                0.56f + gaitBob
            }
            !selfMoving -> selfPoseOffset.y
            else -> 0f
        }
        val activePetIsHorse = (snap.activePetSpecies.contains("horse", ignoreCase = true)) ||
            (snap.activePetId != null && snap.pets.any { it.id == snap.activePetId && it.species.contains("horse", ignoreCase = true) })
        val selfSkinnedAction = when {
            isRiding -> "ride_horse"
            snap.isPushingWheelbarrow && selfMoving -> "push_wheelbarrow"
            snap.isPushingWheelbarrow && effectiveSelfAction !in setOf("load_logs", "woodshed_unload", "unload_logs") ->
                "hold_wheelbarrow"
            selfActiveStairAction != null -> selfActiveStairAction!!
            selfMoving && snap.carriedLogsCount > 0 -> "walk_carry"
            selfMoving && snap.hasWaterBucket -> "walk_carry_bucket"
            selfMoving && effectiveSelfAction == "carry_meal" -> "walk_carry"
            selfMoving -> "walk"
            effectiveSelfAction in setOf("load_logs", "woodshed_unload", "unload_logs") -> effectiveSelfAction
            effectiveSelfAction == "pet_animal" && activePetIsHorse -> "pet_horse"
            effectiveSelfAction in setOf("cook", "stir_pot", "prep_pot") -> if (snap.activeCookingIsPan) "stir_pan" else "stir_pot"
            effectiveSelfAction == "pour_water" -> "pour_water"
            effectiveSelfAction in setOf("well_crank", "well_pickup") -> effectiveSelfAction
            snap.carriedLogsCount > 0 -> "idle_carry"
            snap.hasWaterBucket -> "idle_carry_bucket"
            snap.isShivering -> "shiver"
            snap.tvRemoteHolderUid == snap.selfUid && snap.selfUid.isNotBlank() && effectiveSelfAction == "idle" -> "tv_remote"
            else -> effectiveSelfAction
        }
        val selfIsBathing = isBathtubUndressState(
            skinnedAction = selfSkinnedAction,
            effectiveAction = effectiveSelfAction,
            targetDecorId = snap.targetDecorId,
            decorItems = snap.decorItems,
            curX = selfCurX,
            curZ = selfCurZ,
            targetX = snap.selfTargetX,
            targetZ = snap.selfTargetZ
        )
        val selfAppearance = Farm3DActorCatalog.resolveAppearance(
            avatarId = snap.selfAvatarId,
            outfitTop = snap.selfOutfitTop,
            outfitBottom = snap.selfOutfitBottom,
            outfitHat = snap.selfOutfitHat,
            outfitShoes = snap.selfOutfitShoes,
            hairOverride = snap.selfHairOverride,
            beardEnabled = snap.selfBeardEnabled,
            sizeMorphWeight = snap.selfBodySize,
            isBathing = selfIsBathing
        )
        val selfAnimRate = when (selfSkinnedAction) {
            "walk", "walk_carry_bucket" -> 2.667f
            "walk_carry" -> 3.00f
            "push_wheelbarrow" -> 2.45f
            "stair_climb_up", "stair_climb_down", "climb_stair" -> 2.45f
            "climb_ladder", "ladder_climb" -> 1.80f
            else -> 1.0f
        }
        val selfHeldProp = resolveHeldPropName(
            isRiding = isRiding,
            isPushingWheelbarrow = snap.isPushingWheelbarrow,
            hasWaterBucket = snap.hasWaterBucket,
            hasRemote = snap.tvRemoteHolderUid == snap.selfUid && snap.selfUid.isNotBlank(),
            isMoving = selfMoving,
            action = effectiveSelfAction,
            rawAction = snap.selfAction
        )
        val activePetReachTarget = if (!selfMoving && snap.activePetId != null && effectiveSelfAction in listOf("pet_animal", "feed_animal")) {
            val petYOff = if (activePetIsHorse) 1.08f else 0.55f
            petWalkStates[snap.activePetId]?.let { (px, pz, _) ->
                Vec3(px, Farm3DWorld.floorYAt(px, pz) + petYOff, pz)
            }
        } else null
        // During handoff the well no longer renders the bucket; the very same model moves
        // from the raised handle position to the real retargeted right-hand socket.
        var handoffDrawn = false
        fun drawWellHandoff(hand: Vec3) {
            val well = handoffWell ?: return
            val frame = wellFrame ?: return
            val t = frame.handoff01
            val scale = well.scale.toFloat().coerceIn(0.45f, 2.0f)
            val x = Farm3DWorld.normToWorldX(well.posX)
            val z = Farm3DWorld.normToWorldZ(well.posY)
            val y = Farm3DWorld.decorFloorY(well) + frame.handleY * scale
            dynamicActorsBatch.push()
            dynamicActorsBatch.translate(x + (hand.x - x) * t, y + (hand.y - y) * t, z + (hand.z - z) * t)
            dynamicActorsBatch.rotateY(well.rotationDeg.toFloat() + shortestAngleDeltaDeg(well.rotationDeg.toFloat(), selfYawDeg) * t)
            dynamicActorsBatch.scale(scale + (1f - scale) * t)
            Farm3DActorModels.buildHeldProp(dynamicActorsBatch, "water_bucket", 0f, animTime, "carry_water")
            dynamicActorsBatch.pop()
            handoffDrawn = true
        }
        val selfSkinnedRendered = skinnedActorRenderer.buildTexturedAvatarDraws(
            actorId = snap.selfUid.ifBlank { "self" },
            wx = selfWx,
            wy = selfWy,
            wz = selfWz,
            yawDeg = selfYawDeg,
            appearance = selfAppearance,
            action = selfSkinnedAction,
            dtSec = dt,
            playbackRate = selfAnimRate,
            overlayDoorReach01 = if (doorReachActive && selfMoving) doorReachProgress01 else 0f,
            wellReach01 = wellFrame?.takeIf { it.isReaching }?.reach01,
            assets = textureAssets,
            onAssetLoaded = { boostFps(0.8f) },
            onSocketsResolved = if (selfHeldProp != null || activePetReachTarget != null || selfIsBathing || handoffWell != null) { sockets ->
                if (selfIsBathing) {
                    Farm3DActorModels.buildSkinnedBathTowelAndSuds(
                        b = dynamicActorsBatch,
                        sockets = sockets,
                        yawDeg = selfYawDeg,
                        isFemale = selfAppearance.gender == "female",
                        isInWater = (effectiveSelfAction == "bath" || selfSkinnedAction == "bath"),
                        animTime = animTime,
                        sizeMorphWeight = selfAppearance.sizeMorphWeight
                    )
                }
                val handPos = sockets.rightHand
                val handMat = sockets.rightHandMatrix
                if (handoffWell != null && handPos != null) drawWellHandoff(handPos)
                if (selfHeldProp != null && handPos != null) {
                    val isGrippedTool = selfHeldProp in setOf("axe", "pickaxe", "chef_knife", "ladle", "hammer")
                    val isSweepingTool = selfHeldProp in setOf("broom", "rake", "shovel")
                    val drewGlb = tryQueueHeldToolGlb(selfHeldProp, handPos, handMat, selfYawDeg, isGrippedTool, isSweepingTool)
                    if (!drewGlb) {
                        dynamicActorsBatch.push()
                        if (isGrippedTool && handMat != null) {
                            dynamicActorsBatch.multiplyMatrix(handMat)
                            dynamicActorsBatch.rotateY(180f)
                            dynamicActorsBatch.rotateX(135f)
                            Farm3DActorModels.buildHeldProp(dynamicActorsBatch, selfHeldProp, 0f, animTime, effectiveSelfAction, isSkinnedSocket = true)
                        } else {
                            dynamicActorsBatch.translate(handPos.x, handPos.y, handPos.z)
                            dynamicActorsBatch.rotateY(selfYawDeg)
                            if (isSweepingTool) dynamicActorsBatch.rotateX(-22f)
                            Farm3DActorModels.buildHeldProp(dynamicActorsBatch, selfHeldProp, 0f, animTime, effectiveSelfAction)
                        }
                        dynamicActorsBatch.pop()
                    }
                }
                val shoulder = sockets.rightShoulder
                if (activePetReachTarget != null && shoulder != null) {
                    val ik = Farm3DSkeleton.solveTwoBoneIk(
                        root = shoulder,
                        target = activePetReachTarget,
                        upperLen = 0.28f,
                        lowerLen = 0.26f,
                        poleDir = Vec3(0f, 0.35f, -0.9f)
                    )
                    if (effectiveSelfAction == "feed_animal") {
                        dynamicActorsBatch.push()
                        dynamicActorsBatch.translate(ik.endPos.x, ik.endPos.y, ik.endPos.z)
                        dynamicActorsBatch.rotateY(selfYawDeg)
                        Farm3DActorModels.buildHeldProp(dynamicActorsBatch, "seed_pouch", 0f, animTime, effectiveSelfAction)
                        dynamicActorsBatch.pop()
                    }
                }
            } else null,
            outDraws = activeSkinnedDraws
        )
        if (selfSkinnedRendered) skinnedActorsFrame++
        if (selfSkinnedRendered && snap.isPushingWheelbarrow && !isRiding) {
            dynamicActorsBatch.push()
            dynamicActorsBatch.translate(selfCurX, fySelf, selfCurZ)
            dynamicActorsBatch.rotateY(selfYawDeg)
            dynamicActorsBatch.translate(0f, 0f, Farm3DWorld.WHEELBARROW_PUSH_OFFSET)
            dynamicActorsBatch.rotateY(-90f)
            Farm3DPropModels.buildWheelbarrowStatic(dynamicActorsBatch, snap.carriedLogsCount, pushing = true)
            dynamicActorsBatch.pop()
        }
        if (!selfSkinnedRendered) {
            var proceduralHand: Vec3? = null
            val procWy = fySelf + when {
                isRiding -> 0.56f
                !selfMoving -> furniturePoseLift(snap.decorItems, selfCurX, selfCurZ, effectiveSelfAction)
                else -> 0f
            }
            Farm3DActorModels.buildAvatar(
                b = dynamicActorsBatch,
                wx = selfCurX,
                wy = procWy,
                wz = selfCurZ,
                yawDeg = selfYawDeg,
                avatarId = snap.selfAvatarId,
                action = effectiveSelfAction,
                animTime = animTime,
                isMoving = selfMoving,
                outfitTop = snap.selfOutfitTop,
                outfitBottom = snap.selfOutfitBottom,
                outfitHat = snap.selfOutfitHat,
                outfitShoes = snap.selfOutfitShoes,
                isShivering = snap.isShivering && wellRun == null,
                isRidingHorse = isRiding,
                hasTvRemote = snap.tvRemoteHolderUid == snap.selfUid && snap.selfUid.isNotBlank(),
                isPushingWheelbarrow = snap.isPushingWheelbarrow && !isRiding,
                carriedLogsCount = snap.carriedLogsCount,
                hasWaterBucket = snap.hasWaterBucket,
                actionPhase01 = effectiveSelfPhase,
                onRightHandResolved = if (handoffWell != null) { hand -> proceduralHand = hand } else null
            )
            if (!handoffDrawn) proceduralHand?.let(::drawWellHandoff)
        }
        if (handoffWell != null && !handoffDrawn) {
            val yaw = selfYawDeg * PI.toFloat() / 180f
            drawWellHandoff(Vec3(selfWx + sin(yaw) * 0.35f, selfWy + 1.02f, selfWz + cos(yaw) * 0.35f))
        }
        if (!isRiding) {
            val selfIndoor = fySelf >= 1.8f ||
                Farm3DWorld.isInsideHouse(selfCurX, selfCurZ, snap.houseOffsetX, snap.houseOffsetZ) ||
                Farm3DWorld.isInsideBarn(selfCurX, selfCurZ, snap.barnOffsetX, snap.barnOffsetZ)
            blobShadowBatch.addProjectedShadow(
                cx = selfWx, groundY = fySelf, cz = selfWz,
                rx = 0.42f, rz = 0.42f, alpha = 0.25f,
                proj = shadowProj, heightScale = if (selfIndoor) 0f else 1.0f, segments = 10
            )
        }

        // Partner/friend synced skeletal 3D avatars (distance-culled per G13 profile)
        val actorCullDist = qualityProfile.actorCullDistanceMeters
        snap.avatars.filter { it.userId != snap.selfUid }.forEach { other ->
            val ox = Farm3DWorld.normToWorldX(other.posX)
            val oz = Farm3DWorld.normToWorldZ(other.posY)
            if (Farm3DQualityProfile.shouldCullActor(ox, oz, eyeX, eyeZ, actorCullDist)) {
                culledActorsFrame++
                return@forEach
            }
            val oy = Farm3DWorld.floorYAt(ox, oz)
            val otherPoseOffset = if (!other.ridingHorse) {
                computeFurniturePoseOffset(snap.decorItems, ox, oz, other.activeAction, forSkinnedAvatar = true)
            } else Vec3(0f, 0f, 0f)
            val otherWx = ox + otherPoseOffset.x
            val otherWz = oz + otherPoseOffset.z
            val otherWy = oy + when {
                other.ridingHorse -> 0.56f + if (other.activeAction == "walk") 0.024f * kotlin.math.abs(sin(animTime * 5.2f)) else 0.008f * sin(animTime * 1.8f)
                else -> otherPoseOffset.y
            }
            val fallbackYaw = if (other.facingLeft) -90f else 90f
            val yaw = inferYawForAvatar(ox, oz, other.activeAction, snap.decorItems, fallbackYaw)
            val otherHasBucket = other.waterBucketCharges > 0L
            val otherHasRemote = snap.tvRemoteHolderUid == other.userId && other.userId.isNotBlank()
            val otherSkinnedAction = when {
                other.ridingHorse -> "ride_horse"
                otherHasBucket && other.activeAction == "walk" -> "walk_carry_bucket"
                otherHasBucket && other.activeAction == "idle" -> "idle_carry_bucket"
                otherHasRemote && other.activeAction == "idle" -> "tv_remote"
                else -> other.activeAction
            }
            val otherIsBathing = (otherSkinnedAction == "bath" || other.activeAction == "bath" || other.activeAction == "step_out_tub")
            val otherAppearance = Farm3DActorCatalog.resolveAppearance(
                avatarId = other.avatarId,
                outfitTop = other.outfitTop,
                outfitBottom = other.outfitBottom,
                outfitHat = other.outfitHat,
                outfitShoes = other.outfitShoes,
                isBathing = otherIsBathing
            )
            val otherAnimRate = when (otherSkinnedAction) {
                "walk", "walk_carry_bucket" -> 2.667f
                "walk_carry" -> 3.00f
                "push_wheelbarrow" -> 2.45f
                "stair_climb_up", "stair_climb_down", "climb_stair" -> 2.45f
                else -> 1.0f
            }
            val otherHeldProp = resolveHeldPropName(
                isRiding = other.ridingHorse,
                isPushingWheelbarrow = false,
                hasWaterBucket = otherHasBucket,
                hasRemote = otherHasRemote,
                isMoving = other.activeAction == "walk",
                action = other.activeAction,
                rawAction = other.activeAction
            )
            val otherSkinnedRendered = skinnedActorRenderer.buildTexturedAvatarDraws(
                actorId = other.userId.ifBlank { "other_${other.avatarId}" },
                wx = otherWx,
                wy = otherWy,
                wz = otherWz,
                yawDeg = yaw,
                appearance = otherAppearance,
                action = otherSkinnedAction,
                dtSec = dt,
                playbackRate = otherAnimRate,
                assets = textureAssets,
                onAssetLoaded = { boostFps(0.8f) },
                onSocketsResolved = if (otherHeldProp != null || otherIsBathing) { sockets ->
                    if (otherIsBathing) {
                        Farm3DActorModels.buildSkinnedBathTowelAndSuds(
                            b = dynamicActorsBatch,
                            sockets = sockets,
                            yawDeg = yaw,
                            isFemale = otherAppearance.gender == "female",
                            isInWater = (otherSkinnedAction == "bath" || other.activeAction == "bath"),
                            animTime = animTime + 0.7f,
                            sizeMorphWeight = otherAppearance.sizeMorphWeight
                        )
                    }
                    val handPos = sockets.rightHand
                    val handMat = sockets.rightHandMatrix
                    if (otherHeldProp != null && handPos != null) {
                        val isGrippedTool = otherHeldProp in setOf("axe", "pickaxe", "chef_knife", "ladle", "hammer")
                        val isSweepingTool = otherHeldProp in setOf("broom", "rake", "shovel")
                        val drewGlb = tryQueueHeldToolGlb(otherHeldProp, handPos, handMat, yaw, isGrippedTool, isSweepingTool)
                        if (!drewGlb) {
                            dynamicActorsBatch.push()
                            if (isGrippedTool && handMat != null) {
                                dynamicActorsBatch.multiplyMatrix(handMat)
                                dynamicActorsBatch.rotateY(180f)
                                dynamicActorsBatch.rotateX(135f)
                                Farm3DActorModels.buildHeldProp(dynamicActorsBatch, otherHeldProp, 0f, animTime + 0.7f, other.activeAction, isSkinnedSocket = true)
                            } else {
                                dynamicActorsBatch.translate(handPos.x, handPos.y, handPos.z)
                                dynamicActorsBatch.rotateY(yaw)
                                if (isSweepingTool) dynamicActorsBatch.rotateX(-22f)
                                Farm3DActorModels.buildHeldProp(dynamicActorsBatch, otherHeldProp, 0f, animTime + 0.7f, other.activeAction)
                            }
                            dynamicActorsBatch.pop()
                        }
                    }
                } else null,
                outDraws = activeSkinnedDraws
            )
            if (otherSkinnedRendered) skinnedActorsFrame++
            if (!otherSkinnedRendered) {
                val procOtherWy = oy + when {
                    other.ridingHorse -> 0.56f
                    else -> furniturePoseLift(snap.decorItems, ox, oz, other.activeAction)
                }
                Farm3DActorModels.buildAvatar(
                    b = dynamicActorsBatch,
                    wx = ox,
                    wy = procOtherWy,
                    wz = oz,
                    yawDeg = yaw,
                    avatarId = other.avatarId,
                    action = other.activeAction,
                    animTime = animTime + 0.7f,
                    isMoving = other.activeAction == "walk",
                    outfitTop = other.outfitTop,
                    outfitBottom = other.outfitBottom,
                    outfitHat = other.outfitHat,
                    outfitShoes = other.outfitShoes,
                    isRidingHorse = other.ridingHorse,
                    hasWaterBucket = otherHasBucket,
                    hasTvRemote = otherHasRemote
                )
            }
            val otherIndoor = Farm3DWorld.isInsideHouse(ox, oz, snap.houseOffsetX, snap.houseOffsetZ) ||
                Farm3DWorld.isInsideBarn(ox, oz, snap.barnOffsetX, snap.barnOffsetZ)
            blobShadowBatch.addProjectedShadow(
                cx = otherWx, groundY = oy, cz = otherWz,
                rx = 0.42f, rz = 0.42f, alpha = 0.23f,
                proj = shadowProj, heightScale = if (otherIndoor) 0f else 1.0f, segments = 10
            )
        }

        // Articulated 3D pets (skeletal GLB with real textures for supported species, procedural only for cat/chicken)
        for (pet in snap.pets) {
            val isMountedHorse = snap.ridingHorsePetId == pet.id
            val st = petWalkStates[pet.id]
            val px = if (isMountedHorse) selfCurX else st?.first ?: Farm3DWorld.normToWorldX(pet.posX)
            val pz = if (isMountedHorse) selfCurZ else st?.second ?: Farm3DWorld.normToWorldZ(pet.posY)
            if (!isMountedHorse && Farm3DQualityProfile.shouldCullActor(px, pz, eyeX, eyeZ, actorCullDist)) {
                culledActorsFrame++
                continue
            }
            val py = Farm3DWorld.floorYAt(px, pz)
            val yaw = if (isMountedHorse) selfYawDeg else st?.third ?: 0f
            if (isMountedHorse) {
                petWalkStates[pet.id] = Triple(px, pz, yaw)
            }
            val isPaused = if (isMountedHorse) !selfMoving else (snap.activePetId == pet.id || (petAtTarget[pet.id] == true))
            val isPetted = (snap.activePetId == pet.id) && !selfMoving && snap.selfAction in listOf("pet_animal", "feed_animal")
            val petFast = isMountedHorse && !isPaused
            val petRate = when {
                isPaused -> 1.0f
                petFast -> 2.40f
                pet.species == "horse" -> 1.25f
                pet.species == "dog" || pet.species == "husky" -> 2.10f
                pet.species == "sheep" -> 2.35f
                else -> 1.60f
            }
            val petSkinnedRendered = skinnedActorRenderer.buildTexturedPetDraws(
                pet = pet,
                px = px,
                py = py,
                pz = pz,
                yawDeg = yaw,
                isMoving = !isPaused,
                dtSec = dt,
                tint = Rgba(1f, 1f, 1f, 1f),
                isFast = petFast,
                playbackRate = petRate,
                assets = textureAssets,
                onAssetLoaded = { boostFps(0.8f) },
                outDraws = activeSkinnedDraws
            )
            if (petSkinnedRendered) skinnedActorsFrame++
            if (!petSkinnedRendered) {
                Farm3DActorModels.buildPet(
                    b = dynamicActorsBatch,
                    pet = pet,
                    wx = px,
                    wy = py,
                    wz = pz,
                    yawDeg = yaw,
                    isMoving = !isPaused,
                    animTime = animTime,
                    isBeingPetted = isPetted,
                    showHorseSaddle = isMountedHorse
                )
            }
            if (pet.needsClean) {
                Farm3DActorModels.buildPetMess(dynamicActorsBatch, dynamicWaterBatch, pet, animTime)
            }
            val (prx, prz) = when (pet.species) {
                "horse" -> 0.74f to 0.56f
                "sheep" -> 0.50f to 0.42f
                "dog" -> 0.44f to 0.36f
                "cat" -> 0.34f to 0.30f
                else -> 0.24f to 0.22f
            }
            val petIndoor = Farm3DWorld.isInsideHouse(px, pz, snap.houseOffsetX, snap.houseOffsetZ) ||
                Farm3DWorld.isInsideBarn(px, pz, snap.barnOffsetX, snap.barnOffsetZ)
            blobShadowBatch.addProjectedShadow(
                cx = px, groundY = py, cz = pz,
                rx = prx, rz = prz, alpha = 0.22f,
                proj = shadowProj, heightScale = if (petIndoor) 0f else 0.7f, segments = 8
            )
        }

        // Crisp golden focus markers over every door & window opening when in Kapı/Pencere Düzenle mode
        if (snap.showOpeningHighlights) {
            val hlWalls = if (snap.useDynamicBaseWalls) {
                snap.customWalls
            } else {
                Farm3DWorld.shiftedDefaultHouseWalls(snap.houseOffsetX, snap.houseOffsetZ) + snap.customWalls
            }
            val pulse = 0.85f + 0.15f * sin(animTime * 4.5f)
            val doorHl = Rgba(1.0f, 0.78f * pulse, 0.20f)
            val winHl = Rgba(0.32f, 0.84f * pulse, 1.0f)
            dynamicActorsBatch.setMaterial(Farm3DMaterial.PLAIN)
            for (seg in hlWalls) {
                val ops = seg.effectiveOpenings
                if (ops.isEmpty()) continue
                val dx = seg.x1 - seg.x0
                val dz = seg.z1 - seg.z0
                val isHoriz = kotlin.math.abs(dx) >= kotlin.math.abs(dz)
                val baseY = wallBaseY(seg)
                for (op in ops) {
                    val p = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningPlacement(seg, op, baseY)
                    val c = if (op.kind == "door") doorHl else winHl
                    val span = p.width
                    val yTop = p.baseY + p.sillHeight + p.height + 0.06f
                    val wX = if (p.isHorizontal) span else 0.44f
                    val wZ = if (p.isHorizontal) 0.44f else span
                    dynamicActorsBatch.addRoundedBoxFromBase(p.cx, yTop, p.cz, wX, 0.12f, wZ, c, bevel = 0.03f, snowMask = 0f)
                    dynamicActorsBatch.addEllipsoid(p.cx, yTop + 0.24f, p.cz, 0.16f, 0.16f, 0.16f, c, stacks = 4, slices = 8)
                }
            }
        }

        // --- Render Lit World Pass ---
        GLES20.glUseProgram(litProgram)
        if (uMaterialAtlas >= 0 && uMaterialLut >= 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, materialAtlasTexture)
            GLES20.glUniform1i(uMaterialAtlas, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, materialLutTexture)
            GLES20.glUniform1i(uMaterialLut, 1)
            if (uAtlasGrid >= 0) GLES20.glUniform2f(uAtlasGrid, materialAtlasCols, materialAtlasRows)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        }
        GLES20.glUniformMatrix4fv(uMVP, 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, identityModel, 0)
        GLES20.glUniform3f(uSunDir, sunX, sunY, sunZ)
        GLES20.glUniform3f(uSunColor, sunColor.r, sunColor.g, sunColor.b)
        val ambScale = if (isNight) 0.36f else 0.56f
        GLES20.glUniform3f(uAmbientSky, skyColor.r * ambScale + 0.22f, skyColor.g * ambScale + 0.22f, skyColor.b * ambScale + 0.24f)
        GLES20.glUniform3f(uAmbientGround, 0.32f, 0.29f, 0.26f)
        GLES20.glUniform3f(uFogColor, skyColor.r, skyColor.g, skyColor.b)
        val effFogStart = qualityProfile.fogStart * atmo.fogStartScale
        val effFogEnd = qualityProfile.fogEnd * atmo.fogEndScale
        GLES20.glUniform1f(uFogStart, effFogStart)
        GLES20.glUniform1f(uFogEnd, effFogEnd)
        GLES20.glUniform1f(uSnowCover, snowCover)
        if (uWetness >= 0) GLES20.glUniform1f(uWetness, wetness)
        if (uTime >= 0) GLES20.glUniform1f(uTime, animTime)
        if (uThunderFlash >= 0) GLES20.glUniform1f(uThunderFlash, particles.thunderFlash)
        if (uFastShader >= 0) GLES20.glUniform1f(uFastShader, if (useFastShader) 1f else 0f)
        GLES20.glUniform3f(uCameraPos, eyeX, eyeY, eyeZ)

        // Track live fireplace decor so point light AND chimney smoke move/rotate/scale with it!
        val fpDecor = snap.decorItems.firstOrNull { it.accessoryId == "fireplace" }
        val fireplaceLightPos: Vec3?
        val chimneyTopPos: Vec3?
        if (fpDecor != null && snap.fireplaceWoodLevel > 0) {
            val fpScale = fpDecor.scale.toFloat().coerceIn(0.45f, 2.0f)
            val fpFloorY = Farm3DWorld.decorFloorY(fpDecor, snap.houseOffsetX, snap.houseOffsetZ)
            val fireFront = Farm3DWorld.interactionAnchor(fpDecor, 0f, 0.55f)
            val chAnchor = Farm3DWorld.interactionAnchor(fpDecor, 0f, -0.22f)
            val chTopLocal = when (effectiveRoofMode) {
                "closed" -> 5.95f
                "cutaway" -> 3.75f
                else -> 2.35f
            }
            fireplaceLightPos = Vec3(fireFront.wx, fpFloorY + 0.95f * fpScale, fireFront.wz)
            chimneyTopPos = Vec3(chAnchor.wx, fpFloorY + (chTopLocal + 0.48f) * fpScale, chAnchor.wz)
        } else {
            fireplaceLightPos = null
            chimneyTopPos = null
        }

        // Flickering fireplace point light (Point Light 1 — off when wood empty!)
        val flicker = Farm3DEnvironment.hearthFlicker(animTime)
        if (fireplaceLightPos != null) {
            GLES20.glUniform3f(uPointLight1Pos, fireplaceLightPos.x, fireplaceLightPos.y, fireplaceLightPos.z)
            GLES20.glUniform3f(uPointLight1Color, 1.0f, 0.62f, 0.28f)
            GLES20.glUniform1f(uPointLight1Strength, (if (isNight) 2.2f else 0.95f) * flicker)
        } else {
            GLES20.glUniform3f(uPointLight1Pos, 0f, 0f, 0f)
            GLES20.glUniform3f(uPointLight1Color, 0f, 0f, 0f)
            GLES20.glUniform1f(uPointLight1Strength, 0f)
        }

        // Dusk / storm / night outdoor lamp glow (Point Light 2 — smooth ramp + fairy_lights shimmer)
        // Yeni Paket Faz 2: öğe bazlı söndürülmüş lambalar (openPropIds'te yok) dış ışık adayından çıkarılır.
        val lampDecor = Farm3DEnvironment.pickExteriorLamp(
            snap.decorItems.filterNot { d ->
                com.example.data.model.OpenPropCatalog.isLampProp(d.accessoryId) && d.id !in snap.openPropIds
            }
        )
        val lampX = lampDecor?.let { Farm3DWorld.normToWorldX(it.posX) } ?: -1.8f
        val lampZ = lampDecor?.let { Farm3DWorld.normToWorldZ(it.posY) } ?: -0.5f
        val lampBaseY = lampDecor?.let { Farm3DWorld.decorFloorY(it, snap.houseOffsetX, snap.houseOffsetZ) }
            ?: Farm3DWorld.floorYAt(lampX, lampZ)
        val lampY = lampBaseY + Farm3DEnvironment.lampEmitterHeight(lampDecor?.accessoryId)
        val extLampStrength = Farm3DEnvironment.exteriorLampStrength(
            progress = progress,
            isNight = isNight,
            weatherId = snap.weatherId,
            hasCustomLamp = lampDecor != null,
            animTime = animTime,
            isFairyLights = lampDecor?.accessoryId == "fairy_lights"
        )
        GLES20.glUniform3f(uPointLight2Pos, lampX, lampY, lampZ)
        GLES20.glUniform3f(uPointLight2Color, 1.0f, 0.84f, 0.48f)
        GLES20.glUniform1f(uPointLight2Strength, extLampStrength)

        // Warm interior house ceiling light controlled by wall light switch (Point Light 3)
        val houseLightX = snap.houseOffsetX - 3.2f
        val houseLightZ = snap.houseOffsetZ - 6.1f
        val houseCeilingLightY = (Farm3DWorld.HOUSE_FLOOR_Y + Farm3DWorld.activeHouseFloor1Height - 0.40f).coerceAtLeast(1.60f)
        GLES20.glUniform3f(uPointLight3Pos, houseLightX, houseCeilingLightY, houseLightZ)
        GLES20.glUniform3f(uPointLight3Color, 1.0f, 0.90f, 0.68f)
        GLES20.glUniform1f(uPointLight3Strength, if (snap.houseLightsOn) (if (isNight) 2.45f else 0.92f) else 0.0f)

        GLES20.glUniform1f(uIsShadowPass, 0f)
        staticWorldBatch.uploadAndDraw(aPos, aNormal, aColor, aSnowMask, aGloss, aMatId)
        staticPropsBatch.uploadAndDraw(aPos, aNormal, aColor, aSnowMask, aGloss, aMatId)
        dynamicActorsBatch.uploadAndDraw(aPos, aNormal, aColor, aSnowMask, aGloss, aMatId)

        lastActiveSkinnedActors = skinnedActorsFrame
        lastCulledActors = culledActorsFrame

        // --- Render External glTF / GLB Prop, Crop & Skinned Actor Instances (G3-G7) ---
        val gltfList = activeGltfInstances
        val cropGltfList = activeCropGltfInstances
        val forestGltfList = activeForestGltfInstances
        val skinnedList = activeSkinnedDraws
        val heldToolList = activeHeldToolDraws
        val openingList = activeOpeningDraws
        if ((gltfList.isNotEmpty() || cropGltfList.isNotEmpty() || forestGltfList.isNotEmpty() || skinnedList.isNotEmpty() || heldToolList.isNotEmpty() || openingList.isNotEmpty()) && modelLitProgram != 0) {
            activeModelIdsScratch.clear()
            for (inst in gltfList) {
                activeModelIdsScratch.add(inst.asset.modelId)
                gltfGpuStore.ensureUploaded(inst.asset)
            }
            for (inst in cropGltfList) {
                activeModelIdsScratch.add(inst.asset.modelId)
                gltfGpuStore.ensureUploaded(inst.asset)
            }
            for (inst in forestGltfList) {
                activeModelIdsScratch.add(inst.asset.modelId)
                gltfGpuStore.ensureUploaded(inst.asset)
            }
            for (tool in heldToolList) {
                activeModelIdsScratch.add(tool.asset.modelId)
                gltfGpuStore.ensureUploaded(tool.asset)
            }
            for (opening in openingList) {
                activeModelIdsScratch.add(opening.asset.modelId)
                gltfGpuStore.ensureUploaded(opening.asset)
            }
            for (draw in skinnedList) {
                activeModelIdsScratch.add(draw.sourceAsset.modelId)
            }
            gltfGpuStore.trimUnused(activeModelIdsScratch, qualityProfile.gltfGpuBudgetBytes)

            GLES20.glUseProgram(modelLitProgram)
            if (mUMaterialAtlas >= 0 && mUMaterialLut >= 0 && materialAtlasTexture != 0 && materialLutTexture != 0) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, materialAtlasTexture)
                GLES20.glUniform1i(mUMaterialAtlas, 0)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, materialLutTexture)
                GLES20.glUniform1i(mUMaterialLut, 1)
                if (mUAtlasGrid >= 0) GLES20.glUniform2f(mUAtlasGrid, materialAtlasCols, materialAtlasRows)
            }
            GLES20.glUniform3f(mUSunDir, sunX, sunY, sunZ)
            GLES20.glUniform3f(mUSunColor, sunColor.r, sunColor.g, sunColor.b)
            GLES20.glUniform3f(mUAmbientSky, skyColor.r * ambScale + 0.22f, skyColor.g * ambScale + 0.22f, skyColor.b * ambScale + 0.24f)
            GLES20.glUniform3f(mUAmbientGround, 0.32f, 0.29f, 0.26f)
            GLES20.glUniform3f(mUFogColor, skyColor.r, skyColor.g, skyColor.b)
            GLES20.glUniform1f(mUFogStart, effFogStart)
            GLES20.glUniform1f(mUFogEnd, effFogEnd)
            GLES20.glUniform1f(mUSnowCover, snowCover)
            if (mUWetness >= 0) GLES20.glUniform1f(mUWetness, wetness)
            if (mUTime >= 0) GLES20.glUniform1f(mUTime, animTime)
            if (mUWindTime >= 0) GLES20.glUniform1f(mUWindTime, animTime % 628.3185f)
            if (mUThunderFlash >= 0) GLES20.glUniform1f(mUThunderFlash, particles.thunderFlash)
            if (mUFastShader >= 0) GLES20.glUniform1f(mUFastShader, if (useFastShader) 1f else 0f)
            GLES20.glUniform3f(mUCameraPos, eyeX, eyeY, eyeZ)
            if (fireplaceLightPos != null) {
                GLES20.glUniform3f(mUPointLight1Pos, fireplaceLightPos.x, fireplaceLightPos.y, fireplaceLightPos.z)
                GLES20.glUniform3f(mUPointLight1Color, 1.0f, 0.62f, 0.28f)
                GLES20.glUniform1f(mUPointLight1Strength, (if (isNight) 2.2f else 0.95f) * flicker)
            } else {
                GLES20.glUniform3f(mUPointLight1Pos, 0f, 0f, 0f)
                GLES20.glUniform3f(mUPointLight1Color, 0f, 0f, 0f)
                GLES20.glUniform1f(mUPointLight1Strength, 0f)
            }
            if (mUVpMat >= 0) GLES20.glUniformMatrix4fv(mUVpMat, 1, false, vpMatrix, 0)
            GLES20.glUniform3f(mUPointLight2Pos, lampX, lampY, lampZ)
            GLES20.glUniform3f(mUPointLight2Color, 1.0f, 0.84f, 0.48f)
            GLES20.glUniform1f(mUPointLight2Strength, extLampStrength)
            GLES20.glUniform3f(mUPointLight3Pos, houseLightX, 2.85f, houseLightZ)
            GLES20.glUniform3f(mUPointLight3Color, 1.0f, 0.90f, 0.68f)
            GLES20.glUniform1f(mUPointLight3Strength, if (snap.houseLightsOn) (if (isNight) 2.45f else 0.92f) else 0.0f)
            GLES20.glUniform1f(mUIsShadowPass, 0f)

            val weatherWindScale = Farm3DEnvironment.windSwayMultiplier(snap.weatherId, snap.windSpeedKmh)
            for (pass in 0..2) {
                val passList = when (pass) {
                    0 -> gltfList
                    1 -> cropGltfList
                    else -> forestGltfList
                }
                for (inst in passList) {
                    val dx = inst.wx - eyeX
                    val dz = inst.wz - eyeZ
                    val effCap = maxOf(qualityProfile.maxDrawDistanceMeters, inst.minDrawDistanceMeters)
                    val maxDist = minOf(inst.cullDistanceMeters, effCap)
                    if (dx * dx + dz * dz > maxDist * maxDist) continue
                    val nearView = isWorldPointNearView(inst.wx, inst.fy + 0.35f, inst.wz) ||
                        (inst.heightMeters > 1.0f && (
                            isWorldPointNearView(inst.wx, inst.fy + inst.heightMeters * 0.5f, inst.wz) ||
                                isWorldPointNearView(inst.wx, inst.fy + inst.heightMeters, inst.wz)
                            ))
                    if (!nearView) continue
                    val isShakingTree = (pass == 0 || pass == 2) &&
                        inst.heightMeters >= 1.8f &&
                        (effectiveSelfAction == "harvest_tree" || snap.avatars.any { it.activeAction == "harvest_tree" }) &&
                        run {
                            val selfNear = effectiveSelfAction == "harvest_tree" &&
                                hypot(inst.wx - selfCurX, inst.wz - selfCurZ) <= 2.65f
                            val otherNear = snap.avatars.any { other ->
                                other.activeAction == "harvest_tree" &&
                                    hypot(inst.wx - Farm3DWorld.normToWorldX(other.posX), inst.wz - Farm3DWorld.normToWorldZ(other.posY)) <= 2.65f
                            }
                            selfNear || otherNear
                        }
                    if (isShakingTree) boostFps(0.3f)
                    val shakeLeanX = if (isShakingTree) sin(animTime * 24f) * 3.8f else 0f
                    val shakeLeanZ = if (isShakingTree) cos(animTime * 19f) * 2.8f else 0f
                    gltfGpuStore.drawInstance(
                        modelId = inst.asset.modelId,
                        vpMatrix = vpMatrix,
                        wx = inst.wx,
                        fy = inst.fy,
                        wz = inst.wz,
                        rotationDeg = inst.rotationDeg,
                        scaleX = inst.scaleX,
                        scaleY = inst.scaleY,
                        scaleZ = inst.scaleZ,
                        flipX = inst.flipX,
                        tint = inst.tint,
                        aPos = mAPos,
                        aNormal = mANormal,
                        aColor = mAColor,
                        aSnowMask = mASnowMask,
                        aGloss = mAGloss,
                        aMatId = mAMatId,
                        aTexCoord = mATexCoord,
                        uMVP = mUMVP,
                        uModel = mUModel,
                        uNormalMat = mUNormalMat,
                        uModelTex = mUModelTex,
                        uHasModelTex = mUHasModelTex,
                        uModelTint = mUModelTint,
                        uAlphaCutoff = mUAlphaCutoff,
                        uWindSway = mUWindSway,
                        windSwayStrength = if (qualityProfile.enableWindSway) inst.windSwayStrength * weatherWindScale else 0f,
                        uPlayerBend = mUPlayerBend,
                        playerX = selfCurX,
                        playerY = fySelf,
                        playerZ = selfCurZ,
                        playerBendRadius = Farm3DEnvironment.foliageBendRadius(
                            heightMeters = inst.heightMeters,
                            windSwayStrength = inst.windSwayStrength,
                            enableWindSway = qualityProfile.enableWindSway
                        ),
                        leanXDeg = inst.leanXDeg + shakeLeanX,
                        leanZDeg = inst.leanZDeg + shakeLeanZ,
                        foliageTint = inst.foliageTint,
                        accentTint = inst.accentTint,
                        foliageDensity = inst.foliageDensity
                    )
                }
            }
            for (draw in skinnedList) {
                val baseTexIds = gltfGpuStore.ensureTexturesUploaded(draw.sourceAsset)
                val texIds = if (draw.sanitizeBathSkin) {
                    gltfGpuStore.ensureBathSkinTextureUploaded(draw.sourceAsset, draw.material, baseTexIds)
                } else {
                    baseTexIds
                }
                gltfGpuStore.drawDynamicSkinnedPrimitive(
                    vertices15 = draw.vertices15,
                    vertexCount = draw.vertexCount,
                    material = draw.material,
                    textureIds = texIds,
                    vpMatrix = vpMatrix,
                    wx = draw.wx,
                    wy = draw.wy,
                    wz = draw.wz,
                    yawDeg = draw.yawDeg,
                    scale = draw.scale,
                    tint = draw.tint,
                    aPos = mAPos,
                    aNormal = mANormal,
                    aColor = mAColor,
                    aSnowMask = mASnowMask,
                    aGloss = mAGloss,
                    aMatId = mAMatId,
                    aTexCoord = mATexCoord,
                    uMVP = mUMVP,
                    uModel = mUModel,
                    uNormalMat = mUNormalMat,
                    uModelTex = mUModelTex,
                    uHasModelTex = mUHasModelTex,
                    uModelTint = mUModelTint,
                    uAlphaCutoff = mUAlphaCutoff,
                    uWindSway = mUWindSway,
                    uPlayerBend = mUPlayerBend
                )
            }
            for (tool in heldToolList) {
                gltfGpuStore.drawInstanceWithMatrix(
                    modelId = tool.asset.modelId,
                    vpMatrix = vpMatrix,
                    modelMatrix = tool.modelMatrix,
                    tint = tool.tint,
                    aPos = mAPos,
                    aNormal = mANormal,
                    aColor = mAColor,
                    aSnowMask = mASnowMask,
                    aGloss = mAGloss,
                    aMatId = mAMatId,
                    aTexCoord = mATexCoord,
                    uMVP = mUMVP,
                    uModel = mUModel,
                    uNormalMat = mUNormalMat,
                    uModelTex = mUModelTex,
                    uHasModelTex = mUHasModelTex,
                    uModelTint = mUModelTint,
                    uAlphaCutoff = mUAlphaCutoff,
                    uWindSway = mUWindSway,
                    uPlayerBend = mUPlayerBend
                )
            }
            for (opening in openingList) {
                gltfGpuStore.drawInstanceWithMatrix(
                    modelId = opening.asset.modelId,
                    vpMatrix = vpMatrix,
                    modelMatrix = opening.modelMatrix,
                    tint = opening.tint,
                    aPos = mAPos,
                    aNormal = mANormal,
                    aColor = mAColor,
                    aSnowMask = mASnowMask,
                    aGloss = mAGloss,
                    aMatId = mAMatId,
                    aTexCoord = mATexCoord,
                    uMVP = mUMVP,
                    uModel = mUModel,
                    uNormalMat = mUNormalMat,
                    uModelTex = mUModelTex,
                    uHasModelTex = mUHasModelTex,
                    uModelTint = mUModelTint,
                    uAlphaCutoff = mUAlphaCutoff,
                    uWindSway = mUWindSway,
                    uPlayerBend = mUPlayerBend,
                    primitiveIndices = opening.primitiveIndices
                )
            }
            if (mATexCoord >= 0) GLES20.glDisableVertexAttribArray(mATexCoord)
            GLES20.glUseProgram(litProgram)
        }

        // --- Simplified Soft Ground Contact Blob Shadow Pass ---
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glUniform1f(uIsShadowPass, 1f)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, identityModel, 0)
        blobShadowBatch.uploadAndDraw(aPos, aNormal, aColor, aSnowMask, aGloss, aMatId)

        // --- Translucent Sunlit Water & Wall Preview Pass ---
        GLES20.glUniform1f(uIsShadowPass, 0f)
        barnWaterBatch.uploadAndDraw(aPos, aNormal, aColor, aSnowMask, aGloss, aMatId)
        staticWaterBatch.uploadAndDraw(aPos, aNormal, aColor, aSnowMask, aGloss, aMatId)
        dynamicWaterBatch.uploadAndDraw(aPos, aNormal, aColor, aSnowMask, aGloss, aMatId)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)

        // --- Always-visible 3D Customize Gizmo Handles Pass ---
        if (customizeGizmoBatch.vertexCount > 0) {
            GLES20.glDisable(GLES20.GL_DEPTH_TEST)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glUniform1f(uIsShadowPass, 0f)
            GLES20.glUniformMatrix4fv(uMVP, 1, false, vpMatrix, 0)
            GLES20.glUniformMatrix4fv(uModel, 1, false, identityModel, 0)
            customizeGizmoBatch.uploadAndDraw(aPos, aNormal, aColor, aSnowMask, aGloss, aMatId)
            GLES20.glDisable(GLES20.GL_BLEND)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        }

        // --- World-Space 3D Weather & Action FX Particles (wind-driven + lightning + quality scaled!) ---
        particles.update(
            dt = dt,
            time = animTime,
            weatherId = snap.weatherId,
            chimneyTop = chimneyTopPos,
            sprinklerPositions = sprinklers,
            windSpeedKmh = snap.windSpeedKmh,
            season = snap.season
        )
        if (particles.thunderFlash > 0.35f && lastThunderFlash <= 0.1f) {
            onThunderStrike(snap.weatherId)
        }
        lastThunderFlash = particles.thunderFlash
        GLES20.glUseProgram(unlitProgram)
        GLES20.glUniformMatrix4fv(uVP, 1, false, vpMatrix, 0)
        val effectiveParticleScale = snap.graphicsQuality.particleScale
        particles.draw(
            weatherId = snap.weatherId,
            aPos = pAPos,
            aColor = pAColor,
            aPointSize = pAPointSize,
            uIsPoint = uIsPoint,
            densityScale = effectiveParticleScale
        )

        // --- Project active floating bubble anchor to normalized screen coordinates (delta-throttled) ---
        val anchor = snap.anchorTarget
        if (anchor == null) {
            lastProjectedAnchorVisible = null
        } else if (nowNs - lastAnchorEmitNs >= 32_000_000L) {
            lastAnchorEmitNs = nowNs
            val pos = floatArrayOf(anchor.wx, anchor.wy, anchor.wz, 1f)
            val clip = FloatArray(4)
            Matrix.multiplyMV(clip, 0, vpMatrix, 0, pos, 0)
            val xNorm: Float
            val yNorm: Float
            val vis: Boolean
            if (clip[3] > 0.05f) {
                val ndcX = clip[0] / clip[3]
                val ndcY = clip[1] / clip[3]
                xNorm = (ndcX * 0.5f + 0.5f).coerceIn(0.05f, 0.95f)
                yNorm = (0.5f - ndcY * 0.5f).coerceIn(0.08f, 0.88f)
                vis = ndcX in -1.2f..1.2f && ndcY in -1.2f..1.2f
            } else {
                xNorm = 0.5f
                yNorm = 0.5f
                vis = false
            }
            val changed = lastProjectedAnchorVisible != vis ||
                lastProjectedAnchorX.isNaN() ||
                kotlin.math.abs(xNorm - lastProjectedAnchorX) >= 0.004f ||
                kotlin.math.abs(yNorm - lastProjectedAnchorY) >= 0.004f
            if (changed) {
                lastProjectedAnchorX = xNorm
                lastProjectedAnchorY = yNorm
                lastProjectedAnchorVisible = vis
                onAnchorProjected(xNorm, yNorm, vis)
            }
        }

        // --- Project ready-meal round ball indicator directly over the kitchen stove ---
        val stoveDecor = if (snap.readyMealsCount > 0) {
            snap.decorItems.firstOrNull { d ->
                if (d.accessoryId != "kitchen_counter") return@firstOrNull false
                val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor("kitchen_counter")
                val cSpec = com.example.data.model.ModelCustomSpec.decode(d.customSpec).clampedTo(cap)
                com.example.data.model.ModularKitchenRules.resolveCounterAppliances(
                    cSpec.kitchenSpec, d.level.toInt(), cSpec.widthScale
                ).any { it.kind == com.example.data.model.KitchenApplianceKind.STOVE }
            } ?: snap.decorItems.firstOrNull { it.accessoryId == "kitchen_counter" }
        } else null
        if (stoveDecor == null) {
            if (lastProjectedStoveVisible == true) {
                lastProjectedStoveVisible = false
                onStoveReadyProjected(0.5f, 0.5f, false)
            }
        } else if (nowNs - lastStoveEmitNs >= 32_000_000L) {
            lastStoveEmitNs = nowNs
            val wx = Farm3DWorld.normToWorldX(stoveDecor.posX)
            val wz = Farm3DWorld.normToWorldZ(stoveDecor.posY)
            val fy = Farm3DWorld.decorFloorY(stoveDecor, snap.houseOffsetX, snap.houseOffsetZ)
            val cap = com.example.data.model.ModelCustomizationCatalog.capabilityForDecor("kitchen_counter")
            val cSpec = com.example.data.model.ModelCustomSpec.decode(stoveDecor.customSpec).clampedTo(cap)
            val sc = stoveDecor.scale.toFloat().coerceIn(0.45f, 2.0f)
            val lvl = stoveDecor.level.toInt().coerceIn(1, 3)
            val appliances = com.example.data.model.ModularKitchenRules.resolveCounterAppliances(
                cSpec.kitchenSpec, lvl, cSpec.widthScale
            )
            val stoveX = appliances.firstOrNull { it.kind == com.example.data.model.KitchenApplianceKind.STOVE }?.offsetX ?: 0f
            val localX = (if (stoveDecor.flipX) -1f else 1f) * (stoveX * sc)
            val localZ = 0.06f * sc
            val yawRad = stoveDecor.rotationDeg.toFloat() * (Math.PI.toFloat() / 180f)
            val cosY = kotlin.math.cos(yawRad)
            val sinY = kotlin.math.sin(yawRad)
            val offX = localX * cosY + localZ * sinY
            val offZ = -localX * sinY + localZ * cosY
            val pos = floatArrayOf(wx + offX, fy + (0.88f * cSpec.heightScale + 0.78f) * sc, wz + offZ, 1f)
            val clip = FloatArray(4)
            Matrix.multiplyMV(clip, 0, vpMatrix, 0, pos, 0)
            val xNorm: Float
            val yNorm: Float
            val vis: Boolean
            if (clip[3] > 0.05f) {
                val ndcX = clip[0] / clip[3]
                val ndcY = clip[1] / clip[3]
                xNorm = (ndcX * 0.5f + 0.5f).coerceIn(0.06f, 0.94f)
                yNorm = (0.5f - ndcY * 0.5f).coerceIn(0.08f, 0.86f)
                vis = ndcX in -1.05f..1.05f && ndcY in -1.05f..1.05f
            } else {
                xNorm = 0.5f
                yNorm = 0.5f
                vis = false
            }
            val changed = lastProjectedStoveVisible != vis ||
                lastProjectedStoveX.isNaN() ||
                kotlin.math.abs(xNorm - lastProjectedStoveX) >= 0.004f ||
                kotlin.math.abs(yNorm - lastProjectedStoveY) >= 0.004f
            if (changed) {
                lastProjectedStoveX = xNorm
                lastProjectedStoveY = yNorm
                lastProjectedStoveVisible = vis
                onStoveReadyProjected(xNorm, yNorm, vis)
            }
        }
    }
}

internal fun resolveHeldPropName(
    isRiding: Boolean,
    isPushingWheelbarrow: Boolean,
    hasWaterBucket: Boolean,
    hasRemote: Boolean,
    isMoving: Boolean,
    action: String,
    rawAction: String = action
): String? = when {
    isRiding || isPushingWheelbarrow -> null
    // Always show watering can during watering/bowl-fill actions (even while walking up or holding a bucket charge)
    action in setOf("water_crop", "water", "fill_corner_bowl") ||
        rawAction in setOf("water_crop", "water", "fill_corner_bowl") -> "watering_can"
    action == "pour_water" && (hasWaterBucket || rawAction == "pour_water") -> "water_bucket"
    hasWaterBucket -> "water_bucket"
    action == "carry_meal" -> "meal_plate"
    hasRemote && (action == "watch_tv" || action == "sit_sofa" || action == "idle") -> "tv_remote"
    isMoving -> null
    action == "draw_water" -> "water_bucket"
    action in setOf("chop_wood", "chop_tree", "chop_fallen_tree", "axe") -> "axe"
    action in setOf("pickaxe", "dig") -> "pickaxe"
    action == "prep_chop" -> "chef_knife"
    action in setOf("cook", "stir_pot", "prep_pot") -> "ladle"
    action in setOf("plant_seed", "plant", "plant_tree") -> "seed_pouch"
    action in setOf("sip_tea", "tea", "sip_eat_combo") -> "cup"
    action == "eat_popcorn" -> "popcorn_bowl"
    action in setOf("shovel", "clear_snow", "snow_shovel") -> "shovel"
    action in setOf("sweep", "rake", "clean_mess") -> "broom"
    else -> null
}

