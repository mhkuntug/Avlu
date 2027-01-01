package com.example.data.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

/**
 * Capability contract shared by Paket 10 (mode/camera/schema), Paket 11 (parametric handles),
 * and Paket 12 (materials/finishes). Keeping this catalog decoupled from Android/GL lets JVM tests
 * validate bounds, serialization, and framing directly.
 */
enum class CustomizeAxis {
    WIDTH,
    HEIGHT,
    DEPTH,
    LEG_HEIGHT,
    UNIFORM_ONLY
}

enum class MaterialRegion(val id: String, val label: String) {
    FRAME("frame", "Çerçeve"),
    WOOD("wood", "Ahşap"),
    METAL("metal", "Metal"),
    FABRIC("fabric", "Kumaş"),
    PLASTIC("plastic", "Plastik"),
    SURFACE("surface", "Yüzey"),
    GLASS("glass", "Cam"),
    STONE("stone", "Taş"),
    CERAMIC("ceramic", "Seramik")
}

/**
 * Compact, versioned, backward-compatible customization payload.
 * Stored as "" when every property matches the original default so legacy records require zero migration.
 * Wire format avoids '|', ',' and ':' so it embeds safely inside HouseWallSegment.encode()!
 */
data class ModelCustomSpec(
    val version: Int = CURRENT_VERSION,
    val widthScale: Float = 1f,
    val heightScale: Float = 1f,
    val depthScale: Float = 1f,
    val legHeightScale: Float = 1f,
    val materials: Map<String, String> = emptyMap(),
    val windowSill: Float? = null,
    val windowSpec: WindowSpec = WindowSpec.DEFAULT,
    val floor: Int = 1,
    val kitchenSpec: KitchenCustomSpec = KitchenCustomSpec.EMPTY,
    val stairTargetFloor: Int? = null,
    val openingStyle: String = ""
) {
    val isDefault: Boolean
        get() = abs(widthScale - 1f) < EPS &&
            abs(heightScale - 1f) < EPS &&
            abs(depthScale - 1f) < EPS &&
            abs(legHeightScale - 1f) < EPS &&
            materials.isEmpty() && windowSill == null &&
            windowSpec.isDefault &&
            floor <= 1 &&
            stairTargetFloor == null &&
            kitchenSpec.isDefault &&
            openingStyle.isEmpty()

    fun clampedTo(cap: ModelCapability): ModelCustomSpec {
        val lo = cap.minScale
        val hi = cap.maxScale
        val w = if (CustomizeAxis.WIDTH in cap.allowedAxes) widthScale.coerceIn(lo, hi) else 1f
        val h = if (CustomizeAxis.HEIGHT in cap.allowedAxes) heightScale.coerceIn(lo, hi) else 1f
        val d = if (CustomizeAxis.DEPTH in cap.allowedAxes) depthScale.coerceIn(lo, hi) else 1f
        val leg = if (CustomizeAxis.LEG_HEIGHT in cap.allowedAxes) legHeightScale.coerceIn(lo, hi) else 1f
        val allowedRegionIds = cap.materialRegions.map { it.id }.toSet()
        val cleanMats = materials
            .filter { (k, v) -> k in allowedRegionIds && isSafeToken(v) }
            .toSortedMap()
        val cleanWin = if (cap.id == "opening_window") windowSpec.clamped() else WindowSpec.DEFAULT
        val cleanKitchen = if (cap.id == "kitchen_counter" || cap.id == "kitchen_bar") kitchenSpec else KitchenCustomSpec.EMPTY
        val safeFloor = floor.coerceIn(1, MAX_HOUSE_FLOORS)
        val safeTarget = stairTargetFloor?.takeIf { isStairProp(cap.id) }?.coerceIn((safeFloor + 1).coerceAtMost(MAX_HOUSE_FLOORS), MAX_HOUSE_FLOORS)
        val openingKindForCap = when (cap.id) {
            "opening_door" -> "door"
            "opening_window" -> "window"
            else -> null
        }
        val cleanOpeningStyle = if (openingKindForCap != null && isSafeToken(openingStyle)) {
            OpeningStyleCatalog.validStyleId(openingKindForCap, openingStyle)
        } else ""
        return ModelCustomSpec(
            CURRENT_VERSION, w, h, d, leg, cleanMats,
            windowSill?.takeIf { cap.id == "opening_window" }?.coerceIn(0f, WallOpeningGeometry.MAX_OPENING_TOP_Y),
            cleanWin,
            safeFloor,
            cleanKitchen,
            safeTarget?.takeIf { it > safeFloor },
            cleanOpeningStyle
        )
    }

    fun withMaterial(region: MaterialRegion, finishId: String?): ModelCustomSpec {
        val next = materials.toMutableMap()
        if (finishId.isNullOrBlank()) {
            next.remove(region.id)
        } else if (isSafeToken(finishId)) {
            next[region.id] = finishId
        }
        return copy(materials = next.toSortedMap())
    }

    fun withoutRegionMaterial(region: MaterialRegion): ModelCustomSpec =
        withMaterial(region, null)

    fun encode(): String {
        if (isDefault) return ""
        val tokens = mutableListOf<String>()
        tokens.add("v$version")
        if (abs(widthScale - 1f) >= EPS) tokens.add("w=${fmt(widthScale)}")
        if (abs(heightScale - 1f) >= EPS) tokens.add("h=${fmt(heightScale)}")
        if (abs(depthScale - 1f) >= EPS) tokens.add("d=${fmt(depthScale)}")
        if (abs(legHeightScale - 1f) >= EPS) tokens.add("l=${fmt(legHeightScale)}")
        windowSill?.let { tokens.add("s=${fmt3(it)}") }
        if (floor >= 2) tokens.add("fl=${floor.coerceIn(1, MAX_HOUSE_FLOORS)}")
        stairTargetFloor?.takeIf { it in (floor + 1)..MAX_HOUSE_FLOORS }?.let { tokens.add("stf=$it") }
        if (openingStyle.isNotBlank() && isSafeToken(openingStyle)) tokens.add("os=$openingStyle")
        tokens.addAll(windowSpec.encodeTokens())
        tokens.addAll(kitchenSpec.encodeTokens())
        for ((region, mat) in materials.toSortedMap()) {
            if (isSafeToken(region) && isSafeToken(mat)) {
                tokens.add("m.$region=$mat")
            }
        }
        return if (tokens.size <= 1) "" else tokens.joinToString(";")
    }

    companion object {
        const val CURRENT_VERSION = 1
        private const val EPS = 1e-3f
        val DEFAULT = ModelCustomSpec()

        private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)
        private fun fmt3(v: Float): String = String.format(Locale.US, "%.3f", v)

        private fun isSafeToken(raw: String): Boolean =
            raw.isNotBlank() && raw.length <= 24 && raw.all { it.isLetterOrDigit() || it == '_' || it == '-' }

        fun decode(raw: String?): ModelCustomSpec {
            if (raw.isNullOrBlank()) return DEFAULT
            var version = CURRENT_VERSION
            var w = 1f
            var h = 1f
            var d = 1f
            var l = 1f
            var sill: Float? = null
            var fl = 1
            var stf: Int? = null
            val mats = mutableMapOf<String, String>()
            var win = WindowSpec.DEFAULT
            var kitchen = KitchenCustomSpec.EMPTY
            var openingStyle = ""
            for (part in raw.split(";")) {
                val p = part.trim()
                if (p.isEmpty()) continue
                if (p.startsWith("v") && p.length <= 4 && p.drop(1).all { it.isDigit() }) {
                    version = p.drop(1).toIntOrNull()?.coerceAtLeast(1) ?: CURRENT_VERSION
                    continue
                }
                val eq = p.indexOf('=')
                if (eq <= 0 || eq >= p.lastIndex) continue
                val key = p.substring(0, eq)
                val value = p.substring(eq + 1)
                when {
                    key == "w" -> value.toFloatOrNull()?.takeIf { it.isFinite() && it in 0.4f..32f }?.let { w = it }
                    key == "h" -> value.toFloatOrNull()?.takeIf { it.isFinite() && it in 0.4f..16f }?.let { h = it }
                    key == "d" -> value.toFloatOrNull()?.takeIf { it.isFinite() && it in 0.4f..2.5f }?.let { d = it }
                    key == "l" -> value.toFloatOrNull()?.takeIf { it.isFinite() && it in 0.4f..2.5f }?.let { l = it }
                    key == "s" -> value.toFloatOrNull()?.takeIf { it.isFinite() && it in 0f..WallOpeningGeometry.MAX_OPENING_TOP_Y }?.let { sill = it }
                    key == "fl" -> value.toIntOrNull()?.coerceIn(1, MAX_HOUSE_FLOORS)?.let { fl = it }
                    key == "stf" -> value.toIntOrNull()?.coerceIn(2, MAX_HOUSE_FLOORS)?.let { stf = it }
                    key == "wt" -> win = win.copy(type = WindowType.fromId(value))
                    key == "wp" -> value.toIntOrNull()?.takeIf { it in 0..12 }?.let { win = win.copy(manualPanelCount = it) }
                    key == "wmh" -> value.toIntOrNull()?.takeIf { it in 0..4 }?.let { win = win.copy(horizontalBars = it) }
                    key == "wmv" -> value.toIntOrNull()?.takeIf { it in 0..4 }?.let { win = win.copy(verticalBars = it) }
                    key == "wft" -> value.toFloatOrNull()?.takeIf { it.isFinite() && it in 0.65f..1.65f }?.let { win = win.copy(frameThicknessScale = it) }
                    key == "wsd" -> win = win.copy(swingDirection = WindowSwingDirection.fromId(value))
                    key == "wst" -> win = win.copy(stackMode = WindowStackMode.fromId(value))
                    key == "wpo" -> win = win.copy(panoramicOpenableSides = value != "0")
                    key == "wsl" -> win = win.copy(hasSill = value != "0")
                    key == "wct" -> win = win.copy(
                        hasCurtain = when (value) {
                            "1" -> true
                            "0" -> false
                            else -> null
                        }
                    )
                    key == "wfb" -> win = win.copy(
                        hasFlowerbox = when (value) {
                            "1" -> true
                            "0" -> false
                            else -> null
                        }
                    )
                    key == "wfr" -> win = win.copy(hasFrenchBalcony = value == "1")
                    key == "wid" -> if (isSafeToken(value)) win = win.copy(stableId = value.take(16))
                    key == "os" -> if (isSafeToken(value) && OpeningStyleCatalog.styleFor(value) != null) openingStyle = value
                    key == "ka" -> kitchen = kitchen.copy(appliances = KitchenCustomSpec.parseAppliances(value), appliancesConfigured = true)
                    key == "kba" -> kitchen = kitchen.copy(attachedCounterId = value.take(24))
                    key == "kbs" -> kitchen = kitchen.copy(stools = KitchenCustomSpec.parseStools(value))
                    key.startsWith("m.") -> {
                        val region = key.removePrefix("m.")
                        if (isSafeToken(region) && isSafeToken(value)) mats[region] = value
                    }
                }
            }
            return ModelCustomSpec(version, w, h, d, l, mats.toSortedMap(), sill, win.clamped(), fl, kitchen, stf?.takeIf { it > fl }, openingStyle)
        }
    }
}

data class ModelCapability(
    val id: String,
    val label: String,
    val isPlanar: Boolean,
    val refWidth: Float,
    val refHeight: Float,
    val refDepth: Float,
    val centerYOffset: Float,
    val allowedAxes: Set<CustomizeAxis>,
    val materialRegions: List<MaterialRegion>,
    val minScale: Float = 0.65f,
    val maxScale: Float = 1.65f
)

data class ResolvedModelDimensions(
    val width: Float,
    val height: Float,
    val depth: Float,
    val legHeightScale: Float,
    val centerYOffset: Float
)

data class CameraPoseSnapshot(
    val targetX: Float,
    val targetY: Float,
    val targetZ: Float,
    val zoom: Float,
    val yawDeg: Float,
    val pitchDeg: Float
)

data class CustomizeFraming(
    val targetX: Float,
    val targetY: Float,
    val targetZ: Float,
    val yawDeg: Float,
    val pitchDeg: Float,
    val distance: Float,
    val minDistance: Float,
    val maxDistance: Float,
    val focusWallId: String? = null,
    val hideRoofs: Boolean = false
)

sealed class CustomizeSession {
    abstract val label: String
    abstract val modeTitle: String
    abstract val initialSpecRaw: String
    abstract val draftSpecRaw: String
    abstract val savedCamera: CameraPoseSnapshot
    abstract val framing: CustomizeFraming

    open val hasChanges: Boolean
        get() = ModelCustomSpec.decode(initialSpecRaw).encode() != ModelCustomSpec.decode(draftSpecRaw).encode()

    data class Decor(
        val original: GardenDecor,
        override val label: String,
        override val initialSpecRaw: String,
        override val draftSpecRaw: String,
        val initialScale: Double = original.scale,
        val draftScale: Double = original.scale,
        override val savedCamera: CameraPoseSnapshot,
        override val framing: CustomizeFraming,
        val draftPosX: Double = original.posX,
        val draftPosY: Double = original.posY,
        val draftWallMount: String = original.wallMount
    ) : CustomizeSession() {
        override val modeTitle: String = "Dekoru Özelleştir"
        override val hasChanges: Boolean
            get() = super.hasChanges ||
                abs(initialScale - draftScale) >= 1e-3 ||
                abs(original.posX - draftPosX) >= 1e-5 ||
                abs(original.posY - draftPosY) >= 1e-5 ||
                original.wallMount != draftWallMount
    }

    data class Opening(
        val wallId: String,
        val openingOffset: Float,
        val openingKind: String,
        override val label: String,
        override val initialSpecRaw: String,
        override val draftSpecRaw: String,
        override val savedCamera: CameraPoseSnapshot,
        override val framing: CustomizeFraming,
        val initialSillHeight: Float = if (openingKind == "door") 0f else WallOpeningGeometry.DEFAULT_WINDOW_SILL,
        val draftOffset: Float = openingOffset
    ) : CustomizeSession() {
        override val modeTitle: String = "Yapıyı Özelleştir"
        override val hasChanges: Boolean
            get() {
                val base = WallOpening(
                    kind = openingKind,
                    offset = openingOffset,
                    sillHeight = initialSillHeight,
                    customSpec = initialSpecRaw
                )
                val normalizedInitial = ModelCustomizationCatalog.applyOpeningDraft(base, initialSpecRaw)
                val normalizedDraft = ModelCustomizationCatalog.applyOpeningDraft(base, draftSpecRaw)
                return abs(normalizedDraft.sillHeight - normalizedInitial.sillHeight) >= 1e-3f ||
                    normalizedDraft.customSpec != normalizedInitial.customSpec ||
                    abs(draftOffset - openingOffset) >= 1e-4f
            }
    }
}

object ModelCustomizationCatalog {

    private val uniformOnly = setOf(CustomizeAxis.UNIFORM_ONLY)
    private val planarWH = setOf(CustomizeAxis.WIDTH, CustomizeAxis.HEIGHT)
    private val planarWD = setOf(CustomizeAxis.WIDTH, CustomizeAxis.DEPTH)
    private val cabinetWHD = setOf(CustomizeAxis.WIDTH, CustomizeAxis.HEIGHT, CustomizeAxis.DEPTH)
    private val tableWDL = setOf(CustomizeAxis.WIDTH, CustomizeAxis.DEPTH, CustomizeAxis.LEG_HEIGHT)
    private val heightOnly = setOf(CustomizeAxis.HEIGHT)

    /**
     * Capability of a wall opening. When [openingStyleId] is a valid CC0 GLB style for [kind],
     * reference dimensions follow that model's natural bounding box so default scale (1,1) means
     * "native model size"; otherwise the legacy parametric reference dimensions are used.
     */
    fun capabilityForOpening(kind: String, openingStyleId: String = ""): ModelCapability {
        val style = OpeningStyleCatalog.styleFor(openingStyleId)?.takeIf { it.kind == kind }
        val refW = style?.widthMeters ?: if (kind == "door") 1.04f else 1.24f
        val refH = style?.heightMeters ?: if (kind == "door") 2.15f else 1.18f
        val refD = style?.depthMeters ?: 0.28f
        return if (kind == "door") {
            ModelCapability(
                id = "opening_door",
                label = "Kapı",
                isPlanar = true,
                refWidth = refW,
                refHeight = refH,
                refDepth = refD,
                centerYOffset = if (style != null) refH * 0.5f else 1.08f,
                allowedAxes = planarWH,
                materialRegions = listOf(MaterialRegion.WOOD, MaterialRegion.FRAME, MaterialRegion.METAL),
                minScale = 0.78f,
                maxScale = 1.38f
            )
        } else {
            ModelCapability(
                id = "opening_window",
                label = "Pencere",
                isPlanar = true,
                refWidth = refW,
                refHeight = refH,
                refDepth = refD,
                centerYOffset = if (style != null) refH * 0.5f else 0.59f,
                allowedAxes = planarWH,
                materialRegions = listOf(MaterialRegion.FRAME, MaterialRegion.METAL, MaterialRegion.GLASS, MaterialRegion.FABRIC),
                minScale = 0.65f,
                maxScale = 16f
            )
        }
    }

    fun openingStyleIdFor(opening: WallOpening, raw: String = opening.customSpec): String =
        OpeningStyleCatalog.validStyleId(opening.kind, ModelCustomSpec.decode(raw).openingStyle)

    /** Switches an opening spec to [styleId] ("" = classic parametric) at natural scale while keeping materials and window stableId. */
    fun withOpeningStyle(raw: String, kind: String, styleId: String): String {
        val valid = OpeningStyleCatalog.validStyleId(kind, styleId)
        val spec = ModelCustomSpec.decode(raw)
        return spec.copy(openingStyle = valid, widthScale = 1f, heightScale = 1f).encode()
    }

    fun applyOpeningDraft(opening: WallOpening, raw: String): WallOpening {
        val decoded = ModelCustomSpec.decode(raw)
        val styleId = OpeningStyleCatalog.validStyleId(opening.kind, decoded.openingStyle)
        val cap = capabilityForOpening(opening.kind, styleId)
        val spec = decoded.copy(openingStyle = styleId).clampedTo(cap)
        val minH = cap.refHeight * cap.minScale
        // Preserve sillHeight first; clamp heightScale against ceiling clearance so bottom edge never shifts on top resize.
        val sill = if (opening.kind == "door") {
            0f
        } else {
            (spec.windowSill ?: opening.sillHeight).coerceIn(0f, WallOpeningGeometry.maxSillForHeight(opening.kind, minH))
        }
        val maxHeightScale = ((WallOpeningGeometry.MAX_OPENING_TOP_Y - sill) / cap.refHeight).coerceAtLeast(cap.minScale)
        val height = spec.heightScale.coerceIn(cap.minScale, maxHeightScale)
        return opening.copy(
            sillHeight = sill,
            customSpec = spec.copy(heightScale = height, windowSill = null).encode()
        )
    }

    fun capabilityForDecor(accessoryId: String): ModelCapability = when (accessoryId) {
        // Wall-mounted planar decor
        "wall_art_botanical" -> ModelCapability(accessoryId, "Botanik Tablo", true, 0.92f, 0.72f, 0.08f, 0.36f, planarWH, listOf(MaterialRegion.FRAME, MaterialRegion.SURFACE), maxScale = 30f)
        "wall_art_landscape" -> ModelCapability(accessoryId, "Manzara Tablosu", true, 1.08f, 0.82f, 0.08f, 0.41f, planarWH, listOf(MaterialRegion.FRAME, MaterialRegion.SURFACE), maxScale = 30f)
        "bathroom_mirror" -> ModelCapability(accessoryId, "Banyo Aynası", true, 0.98f, 1.04f, 0.09f, 0.52f, planarWH, listOf(MaterialRegion.FRAME))
        "towel_shelf" -> ModelCapability(accessoryId, "Havlu Rafı", true, 0.95f, 0.34f, 0.22f, 0.17f, planarWH, listOf(MaterialRegion.WOOD, MaterialRegion.METAL, MaterialRegion.FABRIC))
        "shower_head" -> ModelCapability(accessoryId, "Duş Başlığı", true, 0.32f, 1.64f, 0.18f, 0.82f, heightOnly, listOf(MaterialRegion.METAL))
        "light_switch" -> ModelCapability(accessoryId, "Işık Anahtarı", true, 0.32f, 0.44f, 0.08f, 0.22f, uniformOnly, listOf(MaterialRegion.PLASTIC, MaterialRegion.FRAME), 0.75f, 1.40f)
        "upper_cabinet" -> ModelCapability(accessoryId, "Mutfak Üst Dolabı", false, 1.32f, 0.78f, 0.42f, 0.39f, cabinetWHD, listOf(MaterialRegion.WOOD, MaterialRegion.METAL))
        "range_hood" -> ModelCapability(accessoryId, "Davlumbaz", false, 0.78f, 0.93f, 0.56f, 0.47f, cabinetWHD, listOf(MaterialRegion.METAL))

        // Floor rugs (planar horizontal) — aligned to real mesh footprints in Farm3DPropModels
        "rug_living" -> ModelCapability(accessoryId, "Salon Halısı", true, 3.65f, 0.04f, 2.40f, 0.05f, planarWD, listOf(MaterialRegion.FABRIC))
        "rug_bedroom" -> ModelCapability(accessoryId, "Yatak Odası Halısı", true, 2.95f, 0.04f, 1.85f, 0.05f, planarWD, listOf(MaterialRegion.FABRIC))
        "rug_bathroom" -> ModelCapability(accessoryId, "Banyo Paspası", true, 1.42f, 0.04f, 0.78f, 0.05f, planarWD, listOf(MaterialRegion.FABRIC))

        // Cabinets / storage / counters
        "wardrobe" -> ModelCapability(accessoryId, "Gardırop", false, 1.55f, 2.05f, 0.72f, 1.03f, cabinetWHD, listOf(MaterialRegion.WOOD, MaterialRegion.METAL))
        "bookshelf" -> ModelCapability(accessoryId, "Köşe Kitaplık", false, 0.92f, 1.85f, 0.46f, 0.93f, cabinetWHD, listOf(MaterialRegion.WOOD))
        "kitchen_counter" -> ModelCapability(accessoryId, "Mutfak Tezgahı", false, 2.40f, 1.00f, 0.85f, 0.50f, cabinetWHD, listOf(MaterialRegion.WOOD, MaterialRegion.STONE, MaterialRegion.METAL))
        "retro_fridge" -> ModelCapability(accessoryId, "Retro Buzdolabı", false, 0.86f, 1.98f, 0.68f, 0.99f, cabinetWHD, listOf(MaterialRegion.METAL, MaterialRegion.PLASTIC))
        "curtain" -> ModelCapability(accessoryId, "Perde", true, 1.62f, 1.56f, 0.12f, 0.78f, planarWH, listOf(MaterialRegion.FABRIC, MaterialRegion.FRAME))
        "kitchen_bar" -> ModelCapability(accessoryId, "Amerikan Bar", false, 2.12f, 1.03f, 0.78f, 0.52f, cabinetWHD, listOf(MaterialRegion.WOOD, MaterialRegion.STONE))
        "straight_stairs" -> ModelCapability(accessoryId, "Düz Merdiven", false, 1.08f, 3.25f, 3.10f, 1.62f, tableWDL, listOf(MaterialRegion.WOOD))
        "u_turn_stairs" -> ModelCapability(accessoryId, "Dönüşlü Merdiven", false, 1.54f, 3.25f, 2.30f, 1.62f, tableWDL, listOf(MaterialRegion.WOOD))
        "climb_ladder" -> ModelCapability(accessoryId, "Tırmanma Merdiveni", false, 0.68f, 3.85f, 0.30f, 1.92f, heightOnly, listOf(MaterialRegion.WOOD))
        "tv_stand" -> ModelCapability(accessoryId, "Televizyon", false, 1.80f, 1.35f, 0.62f, 0.68f, cabinetWHD, listOf(MaterialRegion.WOOD, MaterialRegion.METAL, MaterialRegion.PLASTIC))

        // Tables, seating, beds, tubs (width/depth/leg height)
        "dining_table" -> ModelCapability(accessoryId, "Yemek Masası", false, 1.92f, 0.83f, 1.06f, 0.42f, tableWDL, listOf(MaterialRegion.WOOD))
        "coffee_table" -> ModelCapability(accessoryId, "Sehpa", false, 1.25f, 0.52f, 0.78f, 0.26f, tableWDL, listOf(MaterialRegion.WOOD, MaterialRegion.METAL))
        "kitchen_chair" -> ModelCapability(accessoryId, "Mutfak Sandalyesi", false, 0.62f, 0.96f, 0.62f, 0.48f, tableWDL, listOf(MaterialRegion.WOOD, MaterialRegion.FABRIC))
        "bench" -> ModelCapability(accessoryId, "Ahşap Bank", false, 1.75f, 0.88f, 0.72f, 0.44f, tableWDL, listOf(MaterialRegion.WOOD, MaterialRegion.METAL), maxScale = 2.2f)
        "cozy_sofa" -> ModelCapability(accessoryId, "Kanepe", false, 2.08f, 1.08f, 0.92f, 0.54f, tableWDL, listOf(MaterialRegion.FABRIC, MaterialRegion.WOOD), maxScale = 2.2f)
        "lounge_set", "patio_sofa_set" -> ModelCapability(accessoryId, "Oturma Seti", false, 2.50f, 0.96f, 1.65f, 0.48f, tableWDL, listOf(MaterialRegion.FABRIC, MaterialRegion.WOOD), maxScale = 2.2f)
        "double_bed" -> ModelCapability(accessoryId, "Yatak", false, 2.08f, 1.26f, 2.34f, 0.63f, tableWDL, listOf(MaterialRegion.WOOD, MaterialRegion.FABRIC))
        "bathtub" -> ModelCapability(accessoryId, "Banyo Küveti", false, 1.94f, 0.70f, 0.98f, 0.35f, tableWDL, listOf(MaterialRegion.CERAMIC, MaterialRegion.METAL))
        "nightstand" -> ModelCapability(accessoryId, "Komodin ve Lamba", false, 0.68f, 1.12f, 0.58f, 0.56f, heightOnly, listOf(MaterialRegion.WOOD, MaterialRegion.FABRIC))

        // Planters & pots (explicitly requested parametric resizing)
        "ceramic_pot" -> ModelCapability(accessoryId, "Seramik Saksı", false, 0.66f, 0.76f, 0.66f, 0.38f, planarWH, listOf(MaterialRegion.CERAMIC))
        "anadolu_amphora" -> ModelCapability(accessoryId, "Anadolu Testisi", false, 0.56f, 0.84f, 0.56f, 0.42f, planarWH, listOf(MaterialRegion.CERAMIC))
        "garden_planter" -> ModelCapability(accessoryId, "Bahçe Saksısı", false, 1.46f, 0.68f, 0.72f, 0.34f, cabinetWHD, listOf(MaterialRegion.WOOD, MaterialRegion.METAL))

        // Vertical-only props (lamps / well)
        "lamp_post", "fairy_lights" -> ModelCapability(accessoryId, "Lamba Direği", false, 0.6f, 2.65f, 0.6f, 1.35f, heightOnly, listOf(MaterialRegion.METAL, MaterialRegion.GLASS))
        "fence_lamp", "lantern" -> ModelCapability(accessoryId, "Lamba", false, 0.48f, 1.15f, 0.48f, 0.58f, heightOnly, listOf(MaterialRegion.METAL, MaterialRegion.STONE, MaterialRegion.GLASS))
        "wishing_well" -> ModelCapability(accessoryId, "Taş Kuyu", false, 1.75f, 2.45f, 1.75f, 1.18f, heightOnly, listOf(MaterialRegion.STONE, MaterialRegion.WOOD))

        // Fixed-shape / uniform-only props (trees, cart, barrels, bowls, fixtures)
        "gazebo" -> ModelCapability(accessoryId, "Ahşap Kamelya", false, 3.2f, 2.9f, 3.2f, 1.35f, uniformOnly, listOf(MaterialRegion.WOOD, MaterialRegion.FABRIC))
        "fireplace" -> ModelCapability(accessoryId, "Şömine", false, 1.65f, 2.2f, 0.88f, 1.05f, uniformOnly, listOf(MaterialRegion.STONE, MaterialRegion.WOOD))
        "bathroom_sink" -> ModelCapability(accessoryId, "Banyo Lavabosu", false, 0.92f, 1.05f, 0.62f, 0.54f, uniformOnly, listOf(MaterialRegion.CERAMIC, MaterialRegion.METAL))
        "toilet" -> ModelCapability(accessoryId, "Klozet", false, 0.65f, 0.92f, 0.78f, 0.46f, uniformOnly, listOf(MaterialRegion.CERAMIC))
        "wheelbarrow" -> ModelCapability(accessoryId, "El Arabası", false, 1.45f, 0.78f, 0.82f, 0.42f, uniformOnly, listOf(MaterialRegion.WOOD, MaterialRegion.METAL))
        "woodshed" -> ModelCapability(accessoryId, "Odunluk", false, 2.2f, 1.95f, 1.25f, 0.95f, uniformOnly, listOf(MaterialRegion.WOOD))
        "kitchen_water_barrel", "garden_water_barrel" -> ModelCapability(accessoryId, "Su Fıçısı", false, 0.88f, 1.12f, 0.88f, 0.56f, uniformOnly, listOf(MaterialRegion.WOOD, MaterialRegion.METAL))
        "water_trough" -> ModelCapability(accessoryId, "Suluk", false, 1.65f, 0.68f, 0.78f, 0.35f, uniformOnly, listOf(MaterialRegion.WOOD, MaterialRegion.METAL))
        "birdbath" -> ModelCapability(accessoryId, "Kuş Banyosu", false, 0.92f, 1.18f, 0.92f, 0.60f, uniformOnly, listOf(MaterialRegion.STONE))
        "hay_bale" -> ModelCapability(accessoryId, "Saman Balyası", false, 1.35f, 0.76f, 0.92f, 0.38f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "fence" -> ModelCapability(accessoryId, "Ahşap Çit", false, 1.6f, 1.05f, 0.25f, 0.52f, setOf(CustomizeAxis.WIDTH, CustomizeAxis.HEIGHT), listOf(MaterialRegion.WOOD))
        "study_desk" -> ModelCapability(accessoryId, "Çalışma Masası", false, 1.48f, 1.24f, 0.78f, 0.62f, tableWDL, listOf(MaterialRegion.WOOD, MaterialRegion.FABRIC, MaterialRegion.METAL))
        "sleep_mat" -> ModelCapability(accessoryId, "Uyku Minderi", true, 1.05f, 0.22f, 1.98f, 0.11f, setOf(CustomizeAxis.WIDTH, CustomizeAxis.DEPTH), listOf(MaterialRegion.FABRIC))
        "blossom_bush" -> ModelCapability(accessoryId, "Çiçekli Çalı", false, 1.35f, 1.05f, 1.35f, 0.52f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "sprinkler" -> ModelCapability(accessoryId, "Fıskiye", false, 0.58f, 0.65f, 0.58f, 0.32f, heightOnly, listOf(MaterialRegion.METAL))
        "corner_feed_bowl" -> ModelCapability(accessoryId, "Mama Kabı", false, 0.62f, 0.26f, 0.62f, 0.13f, uniformOnly, listOf(MaterialRegion.CERAMIC))
        "corner_water_bowl" -> ModelCapability(accessoryId, "Su Kabı", false, 0.62f, 0.26f, 0.62f, 0.13f, uniformOnly, listOf(MaterialRegion.CERAMIC))
        "tree_cherry" -> ModelCapability(accessoryId, "Kiraz Ağacı", false, 2.25f, 3.35f, 2.25f, 1.65f, uniformOnly, listOf(MaterialRegion.WOOD))
        "tree_lemon" -> ModelCapability(accessoryId, "Limon Ağacı", false, 2.10f, 3.05f, 2.10f, 1.52f, uniformOnly, listOf(MaterialRegion.WOOD))
        "tree_peach" -> ModelCapability(accessoryId, "Şeftali Ağacı", false, 2.20f, 3.25f, 2.20f, 1.62f, uniformOnly, listOf(MaterialRegion.WOOD))
        "oak_tree" -> ModelCapability(accessoryId, "Meşe Ağacı", false, 2.29f, 4.20f, 2.63f, 2.10f, uniformOnly, listOf(MaterialRegion.WOOD))
        "cypress_tree" -> ModelCapability(accessoryId, "Selvi Ağacı", false, 1.39f, 4.69f, 1.35f, 2.34f, uniformOnly, listOf(MaterialRegion.WOOD))

        // G4 nature pack (CC0 3D models) — uniform-only scale, natural textures preserved
        "maple_tree" -> ModelCapability(accessoryId, "Kızıl Akçaağaç", false, 3.56f, 3.8f, 2.80f, 1.9f, uniformOnly, listOf(MaterialRegion.WOOD))
        "birch_tree" -> ModelCapability(accessoryId, "Huş Ağacı", false, 1.89f, 3.8f, 1.35f, 1.9f, uniformOnly, listOf(MaterialRegion.WOOD))
        "dead_tree" -> ModelCapability(accessoryId, "Kuru Ağaç", false, 1.27f, 2.3f, 1.35f, 1.15f, uniformOnly, listOf(MaterialRegion.WOOD))
        "flowering_bush" -> ModelCapability(accessoryId, "Renkli Çiçekli Çalı", false, 1.36f, 0.95f, 1.39f, 0.475f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "leafy_bush" -> ModelCapability(accessoryId, "Yapraklı Çalı", false, 1.63f, 1.05f, 0.62f, 0.525f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "wildflower_clump" -> ModelCapability(accessoryId, "Kır Çiçeği Öbeği", false, 0.39f, 0.55f, 0.36f, 0.275f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "grass_tuft" -> ModelCapability(accessoryId, "Çim Öbeği", false, 0.67f, 0.45f, 0.47f, 0.225f, uniformOnly, listOf(MaterialRegion.SURFACE))
        // G4 Part 2: Stylized Nature MegaKit (CC0 3D models)
        "common_tree_3" -> ModelCapability(accessoryId, "Ulu Yeşil Ağaç", false, 1.77f, 4.10f, 1.84f, 2.05f, uniformOnly, listOf(MaterialRegion.WOOD))
        "common_tree_5" -> ModelCapability(accessoryId, "Geniş Taçlı Meşe", false, 2.20f, 4.20f, 2.53f, 2.10f, uniformOnly, listOf(MaterialRegion.WOOD))
        "dead_tree_1" -> ModelCapability(accessoryId, "Büyük Kuru Ağaç", false, 2.07f, 3.20f, 1.94f, 1.60f, uniformOnly, listOf(MaterialRegion.WOOD))
        "pine_tree_1" -> ModelCapability(accessoryId, "Kızılçam Ağacı", false, 2.64f, 3.90f, 2.42f, 1.95f, uniformOnly, listOf(MaterialRegion.WOOD))
        "pine_tree_5" -> ModelCapability(accessoryId, "İnce Orman Çamı", false, 3.16f, 4.30f, 3.07f, 2.15f, uniformOnly, listOf(MaterialRegion.WOOD))
        "pine_tree_silver" -> ModelCapability(accessoryId, "Mavi Ladin Çamı", false, 3.32f, 4.64f, 3.22f, 2.32f, uniformOnly, listOf(MaterialRegion.WOOD))
        "pine_tree_emerald" -> ModelCapability(accessoryId, "Karaçam Ağacı", false, 2.88f, 4.37f, 2.64f, 2.18f, uniformOnly, listOf(MaterialRegion.WOOD))
        "pine_tree_alpine" -> ModelCapability(accessoryId, "Dağ Çamı", false, 2.81f, 3.66f, 2.73f, 1.83f, uniformOnly, listOf(MaterialRegion.WOOD))
        "pine_tree_dwarf" -> ModelCapability(accessoryId, "Bodur Fıstık Çamı", false, 2.48f, 3.04f, 2.30f, 1.52f, uniformOnly, listOf(MaterialRegion.WOOD))
        "twisted_tree_3" -> ModelCapability(accessoryId, "Bükümlü Masal Ağacı", false, 3.10f, 4.40f, 3.14f, 2.20f, uniformOnly, listOf(MaterialRegion.WOOD))
        "bush_common" -> ModelCapability(accessoryId, "Orman Çalısı", false, 1.21f, 1.00f, 1.24f, 0.50f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "bush_common_flowers" -> ModelCapability(accessoryId, "Mavi Çiçekli Çalı", false, 1.26f, 1.04f, 1.29f, 0.52f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "flower_3_group" -> ModelCapability(accessoryId, "Sarı Kır Çiçeği", false, 0.41f, 0.56f, 0.43f, 0.28f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "flower_4_group" -> ModelCapability(accessoryId, "Beyaz Papatya Kümesi", false, 0.44f, 0.62f, 0.34f, 0.31f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "clover_1" -> ModelCapability(accessoryId, "Yonca Öbeği", false, 0.32f, 0.46f, 0.31f, 0.23f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "fern_1" -> ModelCapability(accessoryId, "Orman Eğrelti Otu", false, 1.28f, 0.38f, 1.20f, 0.19f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "grass_wispy_tall" -> ModelCapability(accessoryId, "Tüylü Çayır Otu", false, 0.50f, 0.54f, 0.51f, 0.27f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "grass_common_tall" -> ModelCapability(accessoryId, "Yüksek Çayır Otu", false, 0.28f, 0.58f, 0.31f, 0.29f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "plant_1" -> ModelCapability(accessoryId, "Geniş Yapraklı Bitki", false, 0.65f, 0.52f, 0.71f, 0.26f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "rock_medium_1" -> ModelCapability(accessoryId, "Yosunlu Büyük Kaya", false, 1.50f, 1.05f, 1.39f, 0.525f, uniformOnly, listOf(MaterialRegion.STONE))
        "rock_medium_2" -> ModelCapability(accessoryId, "Yassı Bahçe Kayası", false, 1.44f, 0.90f, 1.17f, 0.45f, uniformOnly, listOf(MaterialRegion.STONE))
        "rock_medium_3" -> ModelCapability(accessoryId, "Katmanlı Kaya", false, 1.70f, 1.15f, 1.73f, 0.575f, uniformOnly, listOf(MaterialRegion.STONE))
        "pebble_round_1" -> ModelCapability(accessoryId, "Yuvarlak Çakıl", false, 0.63f, 0.12f, 0.46f, 0.06f, uniformOnly, listOf(MaterialRegion.STONE))
        "pebble_round_4" -> ModelCapability(accessoryId, "Dere Çakılı Kümesi", false, 0.45f, 0.11f, 0.50f, 0.055f, uniformOnly, listOf(MaterialRegion.STONE))
        "pebble_square_1" -> ModelCapability(accessoryId, "Köşeli Çakıl", false, 0.47f, 0.14f, 0.47f, 0.07f, uniformOnly, listOf(MaterialRegion.STONE))
        "rock_path_round_small_1" -> ModelCapability(accessoryId, "Yuvarlak Adım Taşı", false, 1.03f, 0.11f, 1.44f, 0.055f, uniformOnly, listOf(MaterialRegion.STONE))
        "rock_path_square_small_2" -> ModelCapability(accessoryId, "Kare Adım Taşı", false, 0.93f, 0.14f, 0.91f, 0.07f, uniformOnly, listOf(MaterialRegion.STONE))
        "rock_path_square_wide" -> ModelCapability(accessoryId, "Geniş Taş Yolu", false, 1.86f, 0.16f, 1.80f, 0.08f, uniformOnly, listOf(MaterialRegion.STONE))
        "mushroom_common" -> ModelCapability(accessoryId, "Orman Mantarı", false, 0.44f, 0.36f, 0.61f, 0.18f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "mushroom_laetiporus" -> ModelCapability(accessoryId, "Kükürt Mantarı Kümesi", false, 0.85f, 0.48f, 0.69f, 0.24f, uniformOnly, listOf(MaterialRegion.SURFACE))
        "tree_apple", "apple_tree" -> ModelCapability(accessoryId, "Elma Ağacı", false, 2.19f, 3.25f, 1.86f, 1.62f, uniformOnly, listOf(MaterialRegion.WOOD))
        "tree_orange" -> ModelCapability(accessoryId, "Portakal Ağacı", false, 2.19f, 3.25f, 1.86f, 1.62f, uniformOnly, listOf(MaterialRegion.WOOD))
        // Pending-license prepared packs: explicit Turkish labels & real prepared bounds,
        // never the generic "Dekor"/"Ağaç" fallback (G8CatalogAuditTest enforces this).
        else -> com.example.ui.farm3d.NatureVarietyCatalog.variantForAccessory(accessoryId)?.let { v ->
            ModelCapability(
                id = accessoryId,
                label = v.label,
                isPlanar = false,
                refWidth = v.widthMeters,
                refHeight = v.heightMeters,
                refDepth = v.depthMeters,
                centerYOffset = v.heightMeters * 0.5f,
                allowedAxes = uniformOnly,
                materialRegions = if (v.subCategory == "trees") listOf(MaterialRegion.WOOD) else listOf(MaterialRegion.SURFACE)
            )
        }
            ?: PendingPackCatalog.capabilityFor(accessoryId)
            ?: InteriorCc0PackCatalog.capabilityFor(accessoryId)
            ?: run {
            val isTree = accessoryId.startsWith("tree_") || accessoryId in setOf("oak_tree", "apple_tree", "cypress_tree")
            ModelCapability(
                id = accessoryId,
                label = if (isTree) "Ağaç" else "Dekor",
                isPlanar = false,
                refWidth = if (isTree) 2.2f else 1.0f,
                refHeight = if (isTree) 3.4f else 1.0f,
                refDepth = if (isTree) 2.2f else 1.0f,
                centerYOffset = if (isTree) 1.65f else 0.5f,
                allowedAxes = uniformOnly,
                materialRegions = if (isTree) listOf(MaterialRegion.WOOD) else listOf(MaterialRegion.SURFACE)
            )
        }
    }

    /** Approximate leg height ratio for table/seating/bed/tub props so leg dragging raises body & frame accurately. */
    fun legHeightFraction(accessoryId: String): Float = when (accessoryId) {
        "dining_table" -> 0.74f / 0.83f
        "coffee_table" -> 0.36f / 0.52f
        "kitchen_chair" -> 0.44f / 0.96f
        "bench" -> 0.40f / 0.88f
        "cozy_sofa" -> 0.20f / 1.08f
        "lounge_set", "patio_sofa_set" -> 0.22f / 0.96f
        "double_bed" -> 0.28f / 1.26f
        "bathtub" -> 0.16f / 0.70f
        "study_desk" -> 0.72f / 1.24f
        else -> 0f
    }

    /** Single parametric dimension source shared by Paket 11 geometry/gizmo/collision/anchor consumers. */
    fun resolvedDecorDimensions(decor: GardenDecor): ResolvedModelDimensions {
        val cap = capabilityForDecor(decor.accessoryId)
        val uniform = decor.scale.toFloat().coerceIn(0.45f, 2.0f)
        val spec = ModelCustomSpec.decode(decor.customSpec).clampedTo(cap)
        val depthScaleEff = if (cap.id == "ceramic_pot" || cap.id == "anadolu_amphora") spec.widthScale else spec.depthScale
        val legFrac = if (CustomizeAxis.LEG_HEIGHT in cap.allowedAxes) legHeightFraction(cap.id) else 0f
        val extraLegH = cap.refHeight * uniform * legFrac * (spec.legHeightScale - 1f)
        val baseHeight = cap.refHeight * uniform * spec.heightScale
        val totalHeight = (baseHeight + extraLegH).coerceAtLeast(0.04f)
        val centerY = (cap.centerYOffset * uniform * spec.heightScale + extraLegH * 0.5f).coerceAtLeast(0.03f)
        return ResolvedModelDimensions(
            width = cap.refWidth * uniform * spec.widthScale,
            height = totalHeight,
            depth = cap.refDepth * uniform * depthScaleEff,
            legHeightScale = spec.legHeightScale,
            centerYOffset = centerY
        )
    }

    fun formatDimensionSummary(
        dims: ResolvedModelDimensions,
        cap: ModelCapability,
        spec: ModelCustomSpec,
        uniformScale: Float = 1f
    ): String {
        val w = String.format(Locale.US, "%.2f", dims.width)
        val h = String.format(Locale.US, "%.2f", dims.height)
        val d = String.format(Locale.US, "%.2f", dims.depth)
        return when {
            cap.allowedAxes == uniformOnly -> "Ölçek %${(uniformScale * 100f).toInt()}"
            cap.id == "ceramic_pot" || cap.id == "anadolu_amphora" -> "Çap $w m · Y $h m"
            CustomizeAxis.LEG_HEIGHT in cap.allowedAxes ->
                "G $w × D $d m · Bacak %${(spec.legHeightScale * 100f).toInt()}"
            cap.isPlanar && cap.id.startsWith("rug_") -> "G $w × D $d m"
            cap.isPlanar -> "G $w × Y $h m"
            cap.allowedAxes == heightOnly -> "Y $h m"
            else -> "G $w × Y $h × D $d m"
        }
    }

    data class ResolvedOpeningPlacement(
        val cx: Float,
        val cz: Float,
        val width: Float,
        val height: Float,
        val sillHeight: Float,
        val isHorizontal: Boolean,
        val baseY: Float,
        val centerAlong: Float,
        val wallLength: Float,
        val isShortDoor: Boolean
    )

    fun resolvedOpeningDimensions(
        opening: WallOpening,
        wallLength: Float? = null,
        maxWallHeight: Float = WallOpeningGeometry.WALL_HEIGHT
    ): ResolvedModelDimensions {
        val decoded = ModelCustomSpec.decode(opening.customSpec)
        val styleId = OpeningStyleCatalog.validStyleId(opening.kind, decoded.openingStyle)
        val cap = capabilityForOpening(opening.kind, styleId)
        val spec = decoded.copy(openingStyle = styleId).clampedTo(cap)
        val sill = if (opening.kind == "door") {
            0f
        } else {
            opening.sillHeight.coerceIn(0f, WallOpeningGeometry.maxSillForHeight(opening.kind, cap.refHeight * cap.minScale))
        }
        val rawW = cap.refWidth * spec.widthScale
        val width = if (wallLength != null && wallLength >= WallOpeningGeometry.MIN_WALL_LENGTH_M) {
            rawW.coerceAtMost((wallLength - 2f * WallOpeningGeometry.EDGE_MARGIN_M).coerceAtLeast(0.45f))
        } else {
            rawW
        }
        val maxH = (minOf(maxWallHeight - WallOpeningGeometry.CEILING_CLEARANCE, WallOpeningGeometry.MAX_OPENING_TOP_Y) - sill)
            .coerceAtLeast(0.45f)
        val height = (cap.refHeight * spec.heightScale).coerceAtMost(maxH)
        return ResolvedModelDimensions(
            width = width,
            height = height,
            depth = cap.refDepth,
            legHeightScale = 1f,
            centerYOffset = cap.centerYOffset * (height / cap.refHeight)
        )
    }

    /** Single physical placement formula shared by rendering, highlights, raycasts, doors, windows, and gizmos. */
    fun resolvedOpeningPlacement(
        wall: HouseWallSegment,
        opening: WallOpening,
        baseY: Float = if (wall.id.startsWith("hw_")) 0.28f else 0f,
        maxWallHeight: Float = WallOpeningGeometry.WALL_HEIGHT
    ): ResolvedOpeningPlacement {
        val dx = wall.x1 - wall.x0
        val dz = wall.z1 - wall.z0
        val isHorizontal = abs(dx) >= abs(dz)
        val len = hypot(dx, dz).coerceAtLeast(0.01f)
        val lo = if (isHorizontal) minOf(wall.x0, wall.x1) else minOf(wall.z0, wall.z1)
        val hi = lo + len
        val reversed = if (isHorizontal) wall.x0 > wall.x1 else wall.z0 > wall.z1
        val along = if (reversed) 1f - WallOpeningGeometry.clampRawOffset(opening.offset) else WallOpeningGeometry.clampRawOffset(opening.offset)
        val isShortDoor = opening.kind == "door" && len < WallOpeningGeometry.SHORT_DOOR_WALL_THRESHOLD_M
        val dims = resolvedOpeningDimensions(opening, wallLength = len, maxWallHeight = maxWallHeight)
        val width = if (isShortDoor) (len - 0.24f).coerceAtLeast(0.15f) else dims.width
        val height = if (isShortDoor) WallOpeningGeometry.SHORT_DOOR_HEIGHT_M.coerceAtMost(maxWallHeight - WallOpeningGeometry.CEILING_CLEARANCE) else dims.height
        val sill = if (opening.kind == "door") 0f else opening.sillHeight.coerceIn(0f, WallOpeningGeometry.maxSillForHeight(opening.kind, height))
        val center = if (isShortDoor) {
            lo + len * 0.5f
        } else {
            WallOpeningGeometry.clampedCenterAlong(lo, hi, along, width * 0.5f)
        }
        val cx = if (isHorizontal) center else (wall.x0 + wall.x1) * 0.5f
        val cz = if (isHorizontal) (wall.z0 + wall.z1) * 0.5f else center
        return ResolvedOpeningPlacement(
            cx = cx,
            cz = cz,
            width = width,
            height = height,
            sillHeight = sill,
            isHorizontal = isHorizontal,
            baseY = baseY,
            centerAlong = center,
            wallLength = len,
            isShortDoor = isShortDoor
        )
    }

    /**
     * Computes an auto-framing close-up camera pose around the selected object center.
     * - Planar wall items (doors/windows/paintings/mirrors/switches): nearly perpendicular (~20° slight angle) & lower pitch (~14°).
     * - Horizontal rugs: steeper top-angled view so the full pattern fits cleanly.
     * - 3D furniture/props: balanced 3/4 perspective (~28° pitch).
     */
    fun computeCustomizeFraming(
        worldX: Float,
        floorY: Float,
        worldZ: Float,
        dims: ResolvedModelDimensions,
        cap: ModelCapability,
        objectFrontYawDeg: Float,
        isIndoor: Boolean,
        focusWallId: String? = null,
        aspectRatio: Float = 0.56f,
        bottomOverlayFraction: Float = 0.24f,
        currentCameraYawDeg: Float? = null
    ): CustomizeFraming {
        val objectCenterY = floorY + dims.centerYOffset
        val isHorizontalRug = cap.isPlanar && cap.id.startsWith("rug_")
        val pitchDeg = when {
            isHorizontalRug -> 44f
            cap.isPlanar && focusWallId != null -> 14f
            cap.isPlanar -> 22f
            else -> 28f
        }
        val defaultYawOffset = if (cap.isPlanar && !isHorizontalRug) 20f else 28f
        val idealYaw = normalizeYaw0To360(objectFrontYawDeg + defaultYawOffset)
        val effectiveYawOffset = currentCameraYawDeg?.let { liveYaw ->
            val rawDiff = ((liveYaw - objectFrontYawDeg + 540f) % 360f) - 180f
            abs(rawDiff)
        } ?: defaultYawOffset

        val axes = cap.allowedAxes
        val padX = if (CustomizeAxis.WIDTH in axes || CustomizeAxis.UNIFORM_ONLY in axes) 0.48f else 0.10f
        val padZ = if (CustomizeAxis.DEPTH in axes || CustomizeAxis.UNIFORM_ONLY in axes) 0.48f else 0.10f
        val padTop = if (CustomizeAxis.HEIGHT in axes || CustomizeAxis.LEG_HEIGHT in axes || CustomizeAxis.UNIFORM_ONLY in axes) 0.48f else 0.10f
        val padBot = if (cap.id == "opening_window" || CustomizeAxis.HEIGHT in axes) 0.48f else 0.12f

        val halfW = (dims.width * 0.5f).coerceAtLeast(0.24f) + padX
        val halfD = (dims.depth * 0.5f).coerceAtLeast(0.16f) + padZ
        val halfH = (dims.height + padTop + padBot).coerceAtLeast(0.32f) * 0.5f

        val yawRad = Math.toRadians(effectiveYawOffset.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val cosY = abs(kotlin.math.cos(yawRad)).toFloat()
        val sinY = abs(kotlin.math.sin(yawRad)).toFloat()
        val cosP = kotlin.math.cos(pitchRad).toFloat()
        val sinP = kotlin.math.sin(pitchRad).toFloat()

        val projHalfW = halfW * cosY + halfD * sinY
        val depthFlat = halfW * sinY + halfD * cosY
        val projHalfH = halfH * cosP + depthFlat * sinP
        val nearDepthPad = depthFlat * cosP * 0.5f + halfH * sinP * 0.35f

        // Projection matrix uses vertical FOV = 42 deg. Keep object + gizmo arrows inside unobstructed upper viewport above bottom bar.
        val topMarginFrac = 0.08f
        val botClearFrac = bottomOverlayFraction.takeIf { it.isFinite() }?.coerceIn(0f, 0.58f)?.plus(0.03f) ?: 0.27f
        val usableVFrac = (1f - topMarginFrac - botClearFrac).coerceIn(0.30f, 0.88f)
        val ndcCenterAboveMid = (1f - 2f * (topMarginFrac + usableVFrac * 0.5f)).coerceIn(0f, 0.56f)

        val tanHalfY = 0.383864f // tan(21 deg)
        val safeAspect = aspectRatio.takeIf { it.isFinite() && it > 0.25f }?.coerceIn(0.42f, 2.5f) ?: 0.56f
        val tanHalfX = tanHalfY * safeAspect
        val distForW = nearDepthPad + projHalfW / (tanHalfX * 0.82f)
        val distForH = nearDepthPad + projHalfH / (tanHalfY * usableVFrac * 0.88f)
        val idealDist = max(distForW, distForH).coerceIn(2.8f, 95.0f)

        // Shift look target slightly down so object & bottom drag arrows stay well above the bottom customize bar.
        val shiftDown = ((ndcCenterAboveMid * tanHalfY * idealDist) / cosP.coerceAtLeast(0.45f))
            .coerceAtMost(max(projHalfH * 1.15f, 1.8f))
        val targetY = objectCenterY - shiftDown

        val minDist = (idealDist * 0.52f).coerceIn(1.5f, (idealDist * 0.88f).coerceAtLeast(1.5f))
        val maxDist = max(idealDist * 2.4f, idealDist + 8.0f).coerceAtMost(115.0f)
        return CustomizeFraming(
            targetX = worldX,
            targetY = targetY,
            targetZ = worldZ,
            yawDeg = idealYaw,
            pitchDeg = pitchDeg,
            distance = idealDist,
            minDistance = minDist,
            maxDistance = maxDist,
            focusWallId = focusWallId,
            hideRoofs = isIndoor || focusWallId != null
        )
    }

    private fun normalizeYaw0To360(deg: Float): Float {
        val m = deg % 360f
        return if (m < 0f) m + 360f else m
    }
}
