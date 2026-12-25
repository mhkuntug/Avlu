package com.example.data.model

import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class WindowType(val id: String, val label: String) {
    CASEMENT("casement", "Kanatlı"),
    PANORAMIC("panoramic", "Panoramik"),
    SLIDING("sliding", "Sürgülü"),
    FOLDING("folding", "Katlanır");

    companion object {
        fun fromId(raw: String?): WindowType =
            entries.firstOrNull { it.id == raw } ?: CASEMENT
    }
}

enum class WindowSwingDirection(val id: String, val label: String) {
    OUTWARD("outward", "Dışa"),
    INWARD("inward", "İçe");

    companion object {
        fun fromId(raw: String?): WindowSwingDirection =
            entries.firstOrNull { it.id == raw } ?: OUTWARD
    }
}

enum class WindowStackMode(val id: String, val label: String) {
    LEFT("left", "Sola"),
    RIGHT("right", "Sağa"),
    BOTH("both", "İki Yana");

    companion object {
        fun fromId(raw: String?): WindowStackMode =
            entries.firstOrNull { it.id == raw } ?: BOTH
    }
}

/**
 * Modular configuration embedded inside [ModelCustomSpec] for windows.
 * Default values match legacy casement windows so `isDefault == true` encodes to zero extra tokens.
 */
data class WindowSpec(
    val type: WindowType = WindowType.CASEMENT,
    val manualPanelCount: Int = 0, // 0 = automatic based on window width & type
    val horizontalBars: Int = 1,
    val verticalBars: Int = 0,
    val frameThicknessScale: Float = 1f,
    val swingDirection: WindowSwingDirection = WindowSwingDirection.OUTWARD,
    val stackMode: WindowStackMode = WindowStackMode.BOTH,
    val panoramicOpenableSides: Boolean = true,
    val hasSill: Boolean = true,
    val hasCurtain: Boolean? = null,   // null = auto (width <= 3.0m && sill >= 0.45m)
    val hasFlowerbox: Boolean? = null, // null = auto (exterior && width <= 3.0m && sill >= 0.45m)
    val hasFrenchBalcony: Boolean = false,
    val stableId: String = ""
) {
    val hasDefaultAppearance: Boolean
        get() = type == WindowType.CASEMENT &&
            manualPanelCount == 0 &&
            horizontalBars == 1 &&
            verticalBars == 0 &&
            abs(frameThicknessScale - 1f) < 1e-3f &&
            swingDirection == WindowSwingDirection.OUTWARD &&
            stackMode == WindowStackMode.BOTH &&
            panoramicOpenableSides &&
            hasSill &&
            hasCurtain == null &&
            hasFlowerbox == null &&
            !hasFrenchBalcony

    val isDefault: Boolean
        get() = hasDefaultAppearance && stableId.isBlank()

    fun clamped(): WindowSpec {
        val clampedPanels = if (manualPanelCount <= 0) {
            0
        } else {
            when (type) {
                WindowType.CASEMENT -> {
                    val even = if (manualPanelCount % 2 == 0) manualPanelCount else manualPanelCount + 1
                    even.coerceIn(2, 12)
                }
                WindowType.PANORAMIC -> manualPanelCount.coerceIn(1, 6)
                WindowType.SLIDING -> manualPanelCount.coerceIn(2, 6)
                WindowType.FOLDING -> manualPanelCount.coerceIn(2, 8)
            }
        }
        val cleanId = stableId.trim().take(16).filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        return copy(
            manualPanelCount = clampedPanels,
            horizontalBars = horizontalBars.coerceIn(0, 4),
            verticalBars = verticalBars.coerceIn(0, 4),
            frameThicknessScale = frameThicknessScale.coerceIn(0.65f, 1.65f),
            stableId = cleanId
        )
    }

    fun encodeTokens(): List<String> {
        val c = clamped()
        val out = mutableListOf<String>()
        if (c.type != WindowType.CASEMENT) out.add("wt=${c.type.id}")
        if (c.manualPanelCount > 0) out.add("wp=${c.manualPanelCount}")
        if (c.horizontalBars != 1) out.add("wmh=${c.horizontalBars}")
        if (c.verticalBars != 0) out.add("wmv=${c.verticalBars}")
        if (abs(c.frameThicknessScale - 1f) >= 1e-3f) {
            out.add("wft=${String.format(Locale.US, "%.2f", c.frameThicknessScale)}")
        }
        if (c.swingDirection != WindowSwingDirection.OUTWARD) out.add("wsd=${c.swingDirection.id}")
        if (c.stackMode != WindowStackMode.BOTH) out.add("wst=${c.stackMode.id}")
        if (!c.panoramicOpenableSides) out.add("wpo=0")
        if (!c.hasSill) out.add("wsl=0")
        when (c.hasCurtain) {
            true -> out.add("wct=1")
            false -> out.add("wct=0")
            null -> Unit
        }
        when (c.hasFlowerbox) {
            true -> out.add("wfb=1")
            false -> out.add("wfb=0")
            null -> Unit
        }
        if (c.hasFrenchBalcony) out.add("wfr=1")
        if (c.stableId.isNotBlank()) out.add("wid=${c.stableId}")
        return out
    }

    companion object {
        val DEFAULT = WindowSpec()
    }
}

data class WindowPanelSpec(
    val index: Int,
    val groupIndex: Int, // -1 for fixed non-interactive glass panels
    val isFixed: Boolean,
    val closedStartX: Float, // local X relative to opening center (-innerW/2 .. +innerW/2)
    val width: Float,
    val hingeLocalOffset: Float, // 0f for left-anchored (+X extent), width for right-anchored (-X extent)
    val baseRailZ: Float,
    val slideDeltaX: Float,
    val swingSign: Float, // signed multiplier on openDeg for casement/panoramic/folding
    val isRightAnchored: Boolean, // true when panel local mesh extends -width..0 instead of 0..+width
    val hasHandle: Boolean,
    val hasHinges: Boolean,
    val pivotOriginX: Float, // hinge X in closed position (or start/end for sliding)
    val foldChainParentIndex: Int = -1,
    val foldDirectionSign: Float = 1f, // +1 for left->right accordion, -1 for right->left accordion
    val foldOutSign: Float = 1f // +1 or -1 perpendicular outward/inward fold projection
)

data class WindowPanelPose(
    val spec: WindowPanelSpec,
    val progress: Float,
    val pivotX: Float,
    val pivotZ: Float,
    val rotYDeg: Float,
    val centerX: Float,
    val centerZ: Float,
    val minLocalX: Float,
    val maxLocalX: Float,
    val minLocalZ: Float,
    val maxLocalZ: Float
)

data class ModularWindowLayout(
    val spec: WindowSpec,
    val outerWidth: Float,
    val outerHeight: Float,
    val sillHeight: Float,
    val innerWidth: Float,
    val innerHeight: Float,
    val innerBaseY: Float,
    val casingBar: Float,
    val sashStile: Float,
    val sashDepth: Float,
    val railPitch: Float,
    val trackCount: Int,
    val fixedMullionsX: List<Float>,
    val horizontalBars: Int,
    val verticalBars: Int,
    val panels: List<WindowPanelPose>,
    val groupCount: Int,
    val effectiveSill: Boolean,
    val effectiveCurtain: Boolean,
    val effectiveFlowerbox: Boolean,
    val effectiveFrenchBalcony: Boolean
)

data class WindowLocalRayHit(
    val distance: Float,
    val groupIndex: Int,
    val hitFrameOrHardware: Boolean
)

data class WindowPassableSpan(
    val startLocalX: Float,
    val endLocalX: Float
) {
    val width: Float get() = (endLocalX - startLocalX).coerceAtLeast(0f)
}

data class AtomicWindowToggleResult(
    val nextKeys: List<String>,
    val nowOpen: Boolean,
    val actionMessage: String
)

object ModularWindowGeometry {

    const val MIN_PASSABLE_GAP_M = 0.56f
    const val MAX_WALKABLE_SILL_M = 0.15f
    const val MIN_WALKABLE_HEIGHT_M = 1.65f
    const val DEFAULT_RAIL_PITCH = 0.052f
    const val DEFAULT_SASH_DEPTH = 0.036f
    const val MAX_OPEN_WINDOW_KEYS = 300
    const val ACCESSORY_AUTO_MAX_WIDTH_M = 3.0f
    const val ACCESSORY_AUTO_MIN_SILL_M = 0.45f
    private const val MAX_SWING_DEG = 82f

    fun resolveDefaultCurtain(outerWidth: Float, sillHeight: Float): Boolean =
        outerWidth <= ACCESSORY_AUTO_MAX_WIDTH_M && sillHeight >= ACCESSORY_AUTO_MIN_SILL_M

    fun resolveDefaultFlowerbox(outerWidth: Float, sillHeight: Float, isExteriorWall: Boolean): Boolean =
        isExteriorWall && outerWidth <= ACCESSORY_AUTO_MAX_WIDTH_M && sillHeight >= ACCESSORY_AUTO_MIN_SILL_M

    fun ensureStableWindowId(existing: String): String =
        existing.trim().takeIf { it.isNotBlank() }
            ?: ("w" + UUID.randomUUID().toString().replace("-", "").take(7))

    fun windowBaseKey(wallId: String, opening: WallOpening, sortedWindowIndex: Int): String {
        val wid = ModelCustomSpec.decode(opening.customSpec).windowSpec.stableId
        return if (wid.isNotBlank()) "wid:$wid" else "$wallId:w:$sortedWindowIndex"
    }

    fun groupKey(baseKey: String, groupIndex: Int): String =
        if (groupIndex <= 0) baseKey else "$baseKey#g:$groupIndex"

    fun allGroupKeys(baseKey: String, groupCount: Int): List<String> =
        if (groupCount <= 0) emptyList() else (0 until groupCount).map { groupKey(baseKey, it) }

    fun isGroupOpen(
        openWindowKeys: Set<String>,
        baseKey: String,
        groupIndex: Int,
        groupCount: Int
    ): Boolean {
        if (groupCount <= 0 || groupIndex !in 0 until groupCount) return false
        val gKey = groupKey(baseKey, groupIndex)
        if (gKey in openWindowKeys) return true
        // Legacy group-0 key ("wall:w:idx" or "wid:...") already matches gKey for index 0;
        // if an older save recorded bare baseKey and user later expanded to 2+ groups, keep group 0 synced only, not unwanted extra groups.
        return groupIndex == 0 && baseKey in openWindowKeys
    }

    fun toggledOpenWindowKeys(
        current: Set<String>,
        baseKey: String,
        groupIndex: Int,
        groupCount: Int,
        exclusiveSingleActiveGroup: Boolean = false
    ): Pair<Set<String>, Boolean> {
        if (groupCount <= 0 || groupIndex !in 0 until groupCount) return current to false
        val key = groupKey(baseKey, groupIndex)
        val next = current.toMutableSet()
        val wasOpen = (key in next) || (groupIndex == 0 && (baseKey in next || "$baseKey#g:0" in next))
        val nowOpen = if (wasOpen) {
            next.remove(key)
            if (groupIndex == 0) {
                next.remove(baseKey)
                next.remove("$baseKey#g:0")
            }
            false
        } else {
            if (exclusiveSingleActiveGroup) {
                // Coordinated 2-panel sliding: opening the opposite panel retracts the first rather than swapping both into a closed wall.
                next.remove(baseKey)
                next.removeAll { it.startsWith("$baseKey#g:") }
            }
            next.add(key)
            true
        }
        return next to nowOpen
    }

    /**
     * Removes any group keys that exceed [validGroupCount] after a window type or panel count edit.
     */
    fun pruneStaleGroupKeys(
        openWindowKeys: Set<String>,
        baseKey: String,
        validGroupCount: Int
    ): Set<String> {
        if (validGroupCount <= 0) {
            return openWindowKeys.filterNot { it == baseKey || it.startsWith("$baseKey#g:") }.toSet()
        }
        return openWindowKeys.filterNot { key ->
            if (key.startsWith("$baseKey#g:")) {
                val g = key.substringAfter("$baseKey#g:").toIntOrNull()
                g == null || g < 0 || g >= validGroupCount
            } else {
                false
            }
        }.toSet()
    }

    /**
     * Prunes keys belonging to deleted walls/windows or invalid group indices, enforces 2-panel sliding
     * exclusivity, and caps total retained keys at [maxKeys] (default 300 >= 256).
     */
    fun sanitizeOpenWindowKeys(
        openWindowKeys: Collection<String>,
        walls: List<HouseWallSegment>,
        maxKeys: Int = MAX_OPEN_WINDOW_KEYS
    ): List<String> {
        if (openWindowKeys.isEmpty()) return emptyList()
        data class ValidWinMeta(
            val validGroups: Int,
            val exclusiveSingleActive: Boolean
        )
        val validByBaseKey = HashMap<String, ValidWinMeta>(walls.size * 2)
        for (wall in walls) {
            val len = hypot(wall.x1 - wall.x0, wall.z1 - wall.z0)
            val wins = wall.effectiveOpenings.filter { it.kind == "window" }.sortedBy { it.offset }
            for ((wIdx, op) in wins.withIndex()) {
                val parsed = ModelCustomSpec.decode(op.customSpec)
                val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(op, wallLength = len)
                val layout = computeLayout(
                    outerWidth = dims.width,
                    outerHeight = dims.height,
                    sillHeight = op.sillHeight,
                    spec = parsed.windowSpec,
                    isExteriorWall = wall.isExterior
                )
                val meta = ValidWinMeta(
                    validGroups = layout.groupCount,
                    exclusiveSingleActive = parsed.windowSpec.type == WindowType.SLIDING &&
                        layout.panels.size == 2 && layout.groupCount == 2
                )
                val baseKey = windowBaseKey(wall.id, op, wIdx)
                validByBaseKey[baseKey] = meta
                if (parsed.windowSpec.stableId.isBlank()) {
                    validByBaseKey["${wall.id}:w:$wIdx"] = meta
                }
            }
        }
        if (validByBaseKey.isEmpty()) return emptyList()

        val result = ArrayList<String>(openWindowKeys.size.coerceAtMost(maxKeys))
        val seen = HashSet<String>(openWindowKeys.size)
        val activeExclusiveOwner = HashSet<String>()
        for (rawKey in openWindowKeys) {
            val key = rawKey.trim()
            if (key.isEmpty() || !seen.add(key)) continue
            val gPos = key.indexOf("#g:")
            val prefix = if (gPos >= 0) key.substring(0, gPos) else key
            val groupIdx = if (gPos >= 0) key.substring(gPos + 3).toIntOrNull() else 0
            if (groupIdx == null || groupIdx < 0) continue
            val meta = validByBaseKey[prefix] ?: continue
            if (groupIdx >= meta.validGroups) continue
            val normalizedKey = groupKey(prefix, groupIdx)
            if (normalizedKey != key && normalizedKey in seen) continue
            if (meta.exclusiveSingleActive && !activeExclusiveOwner.add(prefix)) {
                continue
            }
            if (normalizedKey != key) seen.add(normalizedKey)
            result.add(normalizedKey)
        }
        return if (result.size > maxKeys) result.takeLast(maxKeys) else result
    }

    /**
     * Authoritative pure computation for toggling a single modular window group against server/live state.
     * Enforces 2-panel sliding coordination, prunes deleted windows, and keeps unrelated windows intact.
     */
    fun computeAtomicWindowToggle(
        walls: List<HouseWallSegment>,
        currentOpenKeys: Collection<String>,
        wallId: String,
        windowIndex: Int,
        groupIndex: Int,
        maxKeys: Int = MAX_OPEN_WINDOW_KEYS
    ): AtomicWindowToggleResult? {
        if (groupIndex < 0) return null
        val wall = walls.firstOrNull { it.id == wallId } ?: return null
        val windows = wall.effectiveOpenings.filter { it.kind == "window" }.sortedBy { it.offset }
        val opening = windows.getOrNull(windowIndex) ?: return null
        val baseKey = windowBaseKey(wallId, opening, windowIndex)
        val parsed = ModelCustomSpec.decode(opening.customSpec)
        val dims = ModelCustomizationCatalog.resolvedOpeningDimensions(opening, wallLength = wall.wallLength)
        val layout = computeLayout(
            outerWidth = dims.width,
            outerHeight = dims.height,
            sillHeight = opening.sillHeight,
            spec = parsed.windowSpec,
            isExteriorWall = wall.isExterior
        )
        if (groupIndex !in 0 until layout.groupCount) return null

        val sanitized = sanitizeOpenWindowKeys(currentOpenKeys, walls, maxKeys = maxKeys)
        val exclusive = parsed.windowSpec.type == WindowType.SLIDING &&
            layout.panels.size == 2 && layout.groupCount == 2
        val (toggledSet, nowOpen) = toggledOpenWindowKeys(
            current = sanitized.toSet(),
            baseKey = baseKey,
            groupIndex = groupIndex,
            groupCount = layout.groupCount,
            exclusiveSingleActiveGroup = exclusive
        )
        // Preserve existing key ordering and append newly opened key at tail before maxKeys bounding.
        val ordered = sanitized.filter { it in toggledSet }.toMutableList()
        for (k in toggledSet) {
            if (k !in ordered) ordered.add(k)
        }
        val finalKeys = if (ordered.size > maxKeys) ordered.takeLast(maxKeys) else ordered
        val actionWord = if (layout.sillHeight <= MAX_WALKABLE_SILL_M &&
            layout.spec.type in setOf(WindowType.SLIDING, WindowType.FOLDING)
        ) {
            if (nowOpen) "Cam kapı açıldı." else "Cam kapı kapatıldı."
        } else if (layout.groupCount > 1) {
            val label = if (layout.spec.type == WindowType.CASEMENT) "Kanat" else "Panel"
            if (nowOpen) "$label ${groupIndex + 1} açıldı." else "$label ${groupIndex + 1} kapatıldı."
        } else {
            if (nowOpen) "Pencere açıldı." else "Pencere kapatıldı."
        }
        return AtomicWindowToggleResult(
            nextKeys = finalKeys,
            nowOpen = nowOpen,
            actionMessage = actionWord
        )
    }

    /**
     * Stamps missing `wid=` IDs onto every window opening on [wall] and migrates any matching
     * legacy `wallId:w:idx` entries inside [openWindowKeys] so subsequent adds/removes/slides on the wall
     * never cross-wire open states across windows.
     */
    fun migrateWallWindowsToStableIds(
        wall: HouseWallSegment,
        openWindowKeys: Set<String>
    ): Pair<HouseWallSegment, Set<String>> {
        val openings = wall.effectiveOpenings
        val winIndices = openings.indices.filter { openings[it].kind == "window" }
        if (winIndices.isEmpty()) return wall to openWindowKeys

        var changedOpening = false
        val migratedOpen = openWindowKeys.toMutableSet()
        val updatedOpenings = openings.toMutableList()

        // Sorted ascending order matches existing renderer & tap hit indexing
        val sortedWinIndices = winIndices.sortedBy { openings[it].offset }
        for ((wSortedIdx, listIdx) in sortedWinIndices.withIndex()) {
            val op = updatedOpenings[listIdx]
            val parsed = ModelCustomSpec.decode(op.customSpec)
            val currentWid = parsed.windowSpec.stableId
            val wid = ensureStableWindowId(currentWid)
            if (wid != currentWid) {
                changedOpening = true
                val nextSpec = parsed.copy(windowSpec = parsed.windowSpec.copy(stableId = wid)).encode()
                updatedOpenings[listIdx] = op.copy(customSpec = nextSpec)
            }
            val legacyPrefix = "${wall.id}:w:$wSortedIdx"
            val newPrefix = "wid:$wid"
            if (legacyPrefix in migratedOpen) {
                migratedOpen.remove(legacyPrefix)
                migratedOpen.add(newPrefix)
            }
            val matchingGroups = migratedOpen.filter { it.startsWith("$legacyPrefix#g:") }
            for (oldKey in matchingGroups) {
                val suffix = oldKey.removePrefix(legacyPrefix)
                migratedOpen.remove(oldKey)
                migratedOpen.add("$newPrefix$suffix")
            }
        }
        val finalWall = if (changedOpening) wall.withOpenings(updatedOpenings) else wall
        return finalWall to migratedOpen
    }

    fun computeLayoutForOpenKeys(
        outerWidth: Float,
        outerHeight: Float,
        sillHeight: Float,
        spec: WindowSpec,
        openWindowKeys: Set<String>,
        baseKey: String,
        outwardSign: Float = 1f,
        baseY: Float = 0f,
        isExteriorWall: Boolean = true,
        maxSwingFactor: Float = 1f
    ): ModularWindowLayout {
        val probe = computeLayout(
            outerWidth = outerWidth,
            outerHeight = outerHeight,
            sillHeight = sillHeight,
            spec = spec,
            outwardSign = outwardSign,
            baseY = baseY,
            isExteriorWall = isExteriorWall,
            maxSwingFactor = maxSwingFactor
        )
        return computeLayout(
            outerWidth = outerWidth,
            outerHeight = outerHeight,
            sillHeight = sillHeight,
            spec = spec,
            outwardSign = outwardSign,
            baseY = baseY,
            isExteriorWall = isExteriorWall,
            groupProgress = { g ->
                if (isGroupOpen(openWindowKeys, baseKey, g, probe.groupCount)) 1f else 0f
            },
            maxSwingFactor = maxSwingFactor
        )
    }

    fun computeLayout(
        outerWidth: Float,
        outerHeight: Float,
        sillHeight: Float,
        spec: WindowSpec,
        outwardSign: Float = 1f,
        baseY: Float = 0f,
        isExteriorWall: Boolean = true,
        groupProgress: (Int) -> Float = { 0f },
        maxSwingFactor: Float = 1f
    ): ModularWindowLayout {
        val clean = spec.clamped()
        // Frame casing thickness stays realistic even on very wide openings (capped in meters!)
        val casingBar = (0.075f * clean.frameThicknessScale)
            .coerceIn(0.042f, minOf(0.125f, outerWidth * 0.14f, outerHeight * 0.14f))
        val innerW = (outerWidth - 2f * casingBar).coerceAtLeast(0.24f)
        val innerH = (outerHeight - 2f * casingBar).coerceAtLeast(0.24f)
        val innerBaseY = baseY + sillHeight + casingBar

        val sashDepth = (DEFAULT_SASH_DEPTH * (0.85f + 0.15f * clean.frameThicknessScale)).coerceIn(0.026f, 0.052f)
        val railPitch = (sashDepth + 0.018f).coerceAtLeast(DEFAULT_RAIL_PITCH)
        val dirSign = if (clean.swingDirection == WindowSwingDirection.INWARD) -outwardSign else outwardSign
        val safeSwing = maxSwingFactor.coerceIn(0.25f, 1f)

        val panelSpecs = mutableListOf<WindowPanelSpec>()
        val mullionsX = mutableListOf<Float>()
        var trackCount = 1
        var groupCount = 0

        when (clean.type) {
            WindowType.CASEMENT -> {
                val maxPairs = (innerW / 0.48f).toInt().coerceIn(1, 6)
                val autoPairs = (innerW / 1.35f).roundToInt().coerceIn(1, maxPairs)
                val pairCount = if (clean.manualPanelCount > 0) {
                    (clean.manualPanelCount / 2).coerceIn(1, maxPairs)
                } else {
                    autoPairs
                }
                groupCount = pairCount
                val mullionW = (casingBar * 0.72f).coerceIn(0.032f, 0.068f)
                val totalMullions = (pairCount - 1).coerceAtLeast(0)
                val pairW = ((innerW - totalMullions * mullionW) / pairCount).coerceAtLeast(0.24f)
                val sashW = (pairW * 0.5f).coerceAtLeast(0.12f)
                var cursorX = -innerW * 0.5f
                for (g in 0 until pairCount) {
                    if (g > 0) {
                        val mx = cursorX + mullionW * 0.5f
                        mullionsX.add(mx)
                        cursorX += mullionW
                    }
                    val leftJamb = cursorX
                    val rightJamb = cursorX + pairW
                    panelSpecs.add(
                        WindowPanelSpec(
                            index = panelSpecs.size,
                            groupIndex = g,
                            isFixed = false,
                            closedStartX = leftJamb,
                            width = sashW,
                            hingeLocalOffset = 0f,
                            baseRailZ = 0f,
                            slideDeltaX = 0f,
                            swingSign = -dirSign,
                            isRightAnchored = false,
                            hasHandle = true,
                            hasHinges = true,
                            pivotOriginX = leftJamb
                        )
                    )
                    panelSpecs.add(
                        WindowPanelSpec(
                            index = panelSpecs.size,
                            groupIndex = g,
                            isFixed = false,
                            closedStartX = leftJamb + sashW,
                            width = sashW,
                            hingeLocalOffset = sashW,
                            baseRailZ = 0f,
                            slideDeltaX = 0f,
                            swingSign = dirSign,
                            isRightAnchored = true,
                            hasHandle = true,
                            hasHinges = true,
                            pivotOriginX = rightJamb
                        )
                    )
                    cursorX += pairW
                }
            }

            WindowType.PANORAMIC -> {
                val maxPanels = (innerW / 0.42f).toInt().coerceIn(1, 6)
                val panelCount = if (clean.manualPanelCount > 0) {
                    clean.manualPanelCount.coerceIn(1, maxPanels)
                } else {
                    when {
                        !clean.panoramicOpenableSides -> 1
                        innerW >= 1.75f -> 3
                        innerW >= 1.15f -> 2
                        else -> 1
                    }.coerceAtMost(maxPanels)
                }
                val mullionW = (casingBar * 0.58f).coerceIn(0.026f, 0.056f)
                val totalMullions = (panelCount - 1).coerceAtLeast(0)
                val usableW = (innerW - totalMullions * mullionW).coerceAtLeast(0.24f)

                // Compute individual widths: panoramic emphasizes a wide uninterrupted center glass!
                val widths: List<Float> = when {
                    panelCount == 1 -> listOf(usableW)
                    panelCount == 2 && clean.panoramicOpenableSides -> {
                        val sideW = (usableW * 0.36f).coerceIn(0.36f, 0.72f)
                        listOf((usableW - sideW).coerceAtLeast(0.30f), sideW)
                    }
                    panelCount >= 3 && clean.panoramicOpenableSides -> {
                        val sideW = (usableW * 0.22f).coerceIn(0.34f, 0.68f)
                        val fixedTotal = (usableW - 2f * sideW).coerceAtLeast(0.36f)
                        val midCount = panelCount - 2
                        val midW = fixedTotal / midCount
                        buildList {
                            add(sideW)
                            repeat(midCount) { add(midW) }
                            add(sideW)
                        }
                    }
                    else -> List(panelCount) { usableW / panelCount }
                }

                var cursorX = -innerW * 0.5f
                var nextGroup = 0
                for (i in 0 until panelCount) {
                    if (i > 0) {
                        val mx = cursorX + mullionW * 0.5f
                        mullionsX.add(mx)
                        cursorX += mullionW
                    }
                    val pw = widths[i]
                    val isSideWing = clean.panoramicOpenableSides && when (panelCount) {
                        1 -> false
                        2 -> i == 1
                        else -> i == 0 || i == panelCount - 1
                    }
                    val gIdx = if (isSideWing) nextGroup++ else -1
                    val hingeRight = isSideWing && i == panelCount - 1
                    panelSpecs.add(
                        WindowPanelSpec(
                            index = i,
                            groupIndex = gIdx,
                            isFixed = !isSideWing,
                            closedStartX = cursorX,
                            width = pw,
                            hingeLocalOffset = if (hingeRight) pw else 0f,
                            baseRailZ = 0f,
                            slideDeltaX = 0f,
                            swingSign = if (!isSideWing) 0f else if (hingeRight) dirSign else -dirSign,
                            isRightAnchored = hingeRight,
                            hasHandle = isSideWing,
                            hasHinges = isSideWing,
                            pivotOriginX = if (hingeRight) cursorX + pw else cursorX
                        )
                    )
                    cursorX += pw
                }
                groupCount = nextGroup
            }

            WindowType.SLIDING -> {
                val maxPanels = (innerW / 0.44f).toInt().coerceIn(2, 6)
                val autoPanels = when {
                    innerW < 2.25f -> 2
                    innerW < 3.55f -> 3
                    innerW < 5.05f -> 4
                    else -> (innerW / 1.15f).roundToInt().coerceIn(4, 6)
                }.coerceIn(2, maxPanels)
                val panelCount = if (clean.manualPanelCount > 0) {
                    clean.manualPanelCount.coerceIn(2, maxPanels)
                } else {
                    autoPanels
                }
                val overlap = 0.024f
                val panelW = ((innerW + (panelCount - 1) * overlap) / panelCount).coerceAtLeast(0.24f)
                val stepX = panelW - overlap
                trackCount = if (panelCount == 3) 3 else 2

                when (panelCount) {
                    2 -> {
                        // Left panel back rail, right panel front rail — both can glide smoothly past each other
                        groupCount = 2
                        val p0Start = -innerW * 0.5f
                        val p1Start = p0Start + stepX
                        panelSpecs.add(
                            WindowPanelSpec(
                                index = 0, groupIndex = 0, isFixed = false,
                                closedStartX = p0Start, width = panelW, hingeLocalOffset = 0f,
                                baseRailZ = -railPitch * 0.5f, slideDeltaX = stepX,
                                swingSign = 0f, isRightAnchored = false,
                                hasHandle = true, hasHinges = false, pivotOriginX = p0Start
                            )
                        )
                        panelSpecs.add(
                            WindowPanelSpec(
                                index = 1, groupIndex = 1, isFixed = false,
                                closedStartX = p1Start, width = panelW, hingeLocalOffset = 0f,
                                baseRailZ = +railPitch * 0.5f, slideDeltaX = -stepX,
                                swingSign = 0f, isRightAnchored = false,
                                hasHandle = true, hasHinges = false, pivotOriginX = p1Start
                            )
                        )
                    }
                    3 -> {
                        // Outer panels slide independently onto front/back tracks over fixed center glass
                        groupCount = 2
                        val baseStart = -innerW * 0.5f
                        panelSpecs.add(
                            WindowPanelSpec(
                                index = 0, groupIndex = 0, isFixed = false,
                                closedStartX = baseStart, width = panelW, hingeLocalOffset = 0f,
                                baseRailZ = -railPitch, slideDeltaX = stepX,
                                swingSign = 0f, isRightAnchored = false,
                                hasHandle = true, hasHinges = false, pivotOriginX = baseStart
                            )
                        )
                        panelSpecs.add(
                            WindowPanelSpec(
                                index = 1, groupIndex = -1, isFixed = true,
                                closedStartX = baseStart + stepX, width = panelW, hingeLocalOffset = 0f,
                                baseRailZ = 0f, slideDeltaX = 0f,
                                swingSign = 0f, isRightAnchored = false,
                                hasHandle = false, hasHinges = false, pivotOriginX = baseStart + stepX
                            )
                        )
                        panelSpecs.add(
                            WindowPanelSpec(
                                index = 2, groupIndex = 1, isFixed = false,
                                closedStartX = baseStart + 2f * stepX, width = panelW, hingeLocalOffset = 0f,
                                baseRailZ = +railPitch, slideDeltaX = -stepX,
                                swingSign = 0f, isRightAnchored = false,
                                hasHandle = true, hasHinges = false, pivotOriginX = baseStart + 2f * stepX
                            )
                        )
                    }
                    else -> {
                        // 4..6 panels: end panels fixed on back rail; interior panels stack neatly toward ends on separate rails!
                        val baseStart = -innerW * 0.5f
                        var nextG = 0
                        val midIdx = panelCount / 2
                        val needThreeTracks = panelCount >= 5
                        if (needThreeTracks) trackCount = 3
                        for (i in 0 until panelCount) {
                            val sx = baseStart + i * stepX
                            val isFixedEdge = (i == 0 || i == panelCount - 1)
                            val goesLeft = i < midIdx
                            val depthStepFromEdge = if (goesLeft) i else (panelCount - 1 - i)
                            val railZ = when {
                                !needThreeTracks -> if (isFixedEdge) -railPitch * 0.5f else +railPitch * 0.5f
                                isFixedEdge -> -railPitch
                                depthStepFromEdge == 1 -> 0f
                                else -> +railPitch
                            }
                            val targetIdx = if (goesLeft) 0 else panelCount - 1
                            val targetX = baseStart + targetIdx * stepX
                            val travel = if (isFixedEdge) 0f else (targetX - sx)
                            val gIdx = if (isFixedEdge) -1 else nextG++
                            panelSpecs.add(
                                WindowPanelSpec(
                                    index = i, groupIndex = gIdx, isFixed = isFixedEdge,
                                    closedStartX = sx, width = panelW, hingeLocalOffset = 0f,
                                    baseRailZ = railZ, slideDeltaX = travel,
                                    swingSign = 0f, isRightAnchored = false,
                                    hasHandle = !isFixedEdge, hasHinges = false, pivotOriginX = sx
                                )
                            )
                        }
                        groupCount = nextG
                    }
                }
            }

            WindowType.FOLDING -> {
                val maxPanels = (innerW / 0.34f).toInt().coerceIn(2, 8)
                val autoPanels = when {
                    innerW < 1.95f -> 2
                    innerW < 3.05f -> 4
                    innerW < 4.35f -> 6
                    else -> (innerW / 0.70f).roundToInt().coerceIn(4, 8)
                }.coerceIn(2, maxPanels)
                val rawCount = if (clean.manualPanelCount > 0) {
                    clean.manualPanelCount.coerceIn(2, maxPanels)
                } else {
                    autoPanels
                }
                val panelCount = if (clean.stackMode == WindowStackMode.BOTH && rawCount >= 4 && rawCount % 2 != 0) {
                    (rawCount - 1).coerceAtLeast(2)
                } else {
                    rawCount
                }
                val panelW = (innerW / panelCount).coerceAtLeast(0.24f)
                val leftCount: Int
                val rightCount: Int
                when (clean.stackMode) {
                    WindowStackMode.LEFT -> {
                        leftCount = panelCount
                        rightCount = 0
                    }
                    WindowStackMode.RIGHT -> {
                        leftCount = 0
                        rightCount = panelCount
                    }
                    WindowStackMode.BOTH -> {
                        leftCount = panelCount / 2
                        rightCount = panelCount - leftCount
                    }
                }
                groupCount = (if (leftCount > 0) 1 else 0) + (if (rightCount > 0) 1 else 0)
                val leftGroup = 0
                val rightGroup = if (leftCount > 0) 1 else 0
                val baseStart = -innerW * 0.5f

                // Left-to-right accordion chain (group 0)
                for (k in 0 until leftCount) {
                    val sx = baseStart + k * panelW
                    panelSpecs.add(
                        WindowPanelSpec(
                            index = panelSpecs.size,
                            groupIndex = leftGroup,
                            isFixed = false,
                            closedStartX = sx,
                            width = panelW,
                            hingeLocalOffset = 0f,
                            baseRailZ = 0f,
                            slideDeltaX = 0f,
                            swingSign = if (k % 2 == 0) -1f else 1f,
                            isRightAnchored = false,
                            hasHandle = k == leftCount - 1,
                            hasHinges = true,
                            pivotOriginX = sx,
                            foldChainParentIndex = if (k == 0) -1 else panelSpecs.size - 1,
                            foldDirectionSign = 1f,
                            foldOutSign = dirSign
                        )
                    )
                }
                // Right-to-left accordion chain (group 0 or 1), anchored at right jamb inward toward center
                for (k in 0 until rightCount) {
                    val rightEdge = innerW * 0.5f - k * panelW
                    val sx = rightEdge - panelW
                    panelSpecs.add(
                        WindowPanelSpec(
                            index = panelSpecs.size,
                            groupIndex = rightGroup,
                            isFixed = false,
                            closedStartX = sx,
                            width = panelW,
                            hingeLocalOffset = panelW,
                            baseRailZ = 0f,
                            slideDeltaX = 0f,
                            swingSign = if (k % 2 == 0) 1f else -1f,
                            isRightAnchored = true,
                            hasHandle = k == rightCount - 1,
                            hasHinges = true,
                            pivotOriginX = rightEdge,
                            foldChainParentIndex = if (k == 0) -1 else panelSpecs.size - 1,
                            foldDirectionSign = -1f,
                            foldOutSign = dirSign
                        )
                    )
                }
            }
        }

        // Compute realistic sash stile (bounded regardless of huge overall width!)
        val avgPanelW = panelSpecs.minOfOrNull { it.width } ?: innerW
        val sashStile = (minOf(avgPanelW, innerH) * 0.11f * clean.frameThicknessScale)
            .coerceIn(0.026f, minOf(0.068f, avgPanelW * 0.24f, innerH * 0.18f))

        // Resolve kinematic poses for all panels
        val isTwoPanelSlider = clean.type == WindowType.SLIDING && panelSpecs.size == 2 && groupCount == 2
        val rawTwo0 = if (isTwoPanelSlider) groupProgress(0).coerceIn(0f, 1f) else 0f
        val rawTwo1 = if (isTwoPanelSlider) groupProgress(1).coerceIn(0f, 1f) else 0f
        val poses = ArrayList<WindowPanelPose>(panelSpecs.size)
        for (ps in panelSpecs) {
            val p = when {
                ps.isFixed || ps.groupIndex < 0 -> 0f
                isTwoPanelSlider && rawTwo0 > 0f && rawTwo1 > 0f -> {
                    // Guard against legacy or concurrent dual-open state: keep only dominant active direction.
                    if (rawTwo0 >= rawTwo1) {
                        if (ps.groupIndex == 0) rawTwo0 else 0f
                    } else {
                        if (ps.groupIndex == 1) rawTwo1 else 0f
                    }
                }
                else -> groupProgress(ps.groupIndex).coerceIn(0f, 1f)
            }
            val pose: WindowPanelPose = when (clean.type) {
                WindowType.SLIDING -> {
                    val curPivotX = ps.pivotOriginX + ps.slideDeltaX * p
                    val curPivotZ = ps.baseRailZ
                    val minX = curPivotX
                    val maxX = curPivotX + ps.width
                    val halfD = sashDepth * 0.5f
                    WindowPanelPose(
                        spec = ps,
                        progress = p,
                        pivotX = curPivotX,
                        pivotZ = curPivotZ,
                        rotYDeg = 0f,
                        centerX = (minX + maxX) * 0.5f,
                        centerZ = curPivotZ,
                        minLocalX = minX,
                        maxLocalX = maxX,
                        minLocalZ = curPivotZ - halfD,
                        maxLocalZ = curPivotZ + halfD
                    )
                }
                WindowType.FOLDING -> {
                    val foldThetaDeg = p * MAX_SWING_DEG * safeSwing
                    val parent = if (ps.foldChainParentIndex >= 0) poses[ps.foldChainParentIndex] else null
                    val pivX: Float
                    val pivZ: Float
                    if (parent == null) {
                        pivX = ps.pivotOriginX
                        pivZ = ps.baseRailZ
                    } else {
                        val pDeg = parent.rotYDeg
                        val pRad = Math.toRadians(pDeg.toDouble()).toFloat()
                        val localVec = if (parent.spec.isRightAnchored) -parent.spec.width else parent.spec.width
                        // Farm3DMeshBuilder.rotateY(deg): (x, 0, 0) -> (x*cos, 0, -x*sin)
                        pivX = parent.pivotX + localVec * cos(pRad)
                        pivZ = parent.pivotZ - localVec * sin(pRad)
                    }
                    // Signed rotation so alternating panels zig-zag along foldOutSign without ever crossing wall plane
                    val rotDeg = if (!ps.isRightAnchored) {
                        val kSign = if (ps.swingSign < 0f) -1f else 1f
                        kSign * ps.foldOutSign * foldThetaDeg
                    } else {
                        val kSign = if (ps.swingSign > 0f) 1f else -1f
                        kSign * ps.foldOutSign * foldThetaDeg
                    }
                    val rRad = Math.toRadians(rotDeg.toDouble()).toFloat()
                    val span = if (ps.isRightAnchored) -ps.width else ps.width
                    val farX = pivX + span * cos(rRad)
                    val farZ = pivZ - span * sin(rRad)
                    val halfD = sashDepth * 0.5f + 0.015f
                    WindowPanelPose(
                        spec = ps,
                        progress = p,
                        pivotX = pivX,
                        pivotZ = pivZ,
                        rotYDeg = rotDeg,
                        centerX = (pivX + farX) * 0.5f,
                        centerZ = (pivZ + farZ) * 0.5f,
                        minLocalX = minOf(pivX, farX) - halfD,
                        maxLocalX = maxOf(pivX, farX) + halfD,
                        minLocalZ = minOf(pivZ, farZ) - halfD,
                        maxLocalZ = maxOf(pivZ, farZ) + halfD
                    )
                }
                else -> {
                    // CASEMENT or PANORAMIC hinged wing
                    val openDeg = if (ps.isFixed) 0f else p * MAX_SWING_DEG * safeSwing
                    val rotDeg = ps.swingSign * openDeg
                    val hingeShiftZ = if (ps.isFixed) {
                        0f
                    } else {
                        val effectiveOut = if (ps.swingSign < 0f) {
                            if (ps.isRightAnchored) -1f else 1f
                        } else {
                            if (ps.isRightAnchored) 1f else -1f
                        }
                        0.05f * effectiveOut * (p * 3f).coerceAtMost(1f)
                    }
                    val pivX = ps.pivotOriginX
                    val pivZ = ps.baseRailZ + hingeShiftZ
                    val rRad = Math.toRadians(rotDeg.toDouble()).toFloat()
                    val span = if (ps.isRightAnchored) -ps.width else ps.width
                    val farX = pivX + span * cos(rRad)
                    val farZ = pivZ - span * sin(rRad)
                    val halfD = sashDepth * 0.5f + 0.015f
                    WindowPanelPose(
                        spec = ps,
                        progress = p,
                        pivotX = pivX,
                        pivotZ = pivZ,
                        rotYDeg = rotDeg,
                        centerX = (pivX + farX) * 0.5f,
                        centerZ = (pivZ + farZ) * 0.5f,
                        minLocalX = minOf(pivX, farX) - halfD,
                        maxLocalX = maxOf(pivX, farX) + halfD,
                        minLocalZ = minOf(pivZ, farZ) - halfD,
                        maxLocalZ = maxOf(pivZ, farZ) + halfD
                    )
                }
            }
            poses.add(pose)
        }

        val effectiveFlowerbox = (clean.hasFlowerbox ?: resolveDefaultFlowerbox(outerWidth, sillHeight, isExteriorWall)) && isExteriorWall
        val effectiveCurtain = clean.hasCurtain ?: resolveDefaultCurtain(outerWidth, sillHeight)
        val effectiveSill = clean.hasSill
        val effectiveFrenchBalcony = clean.hasFrenchBalcony && isExteriorWall && sillHeight <= ACCESSORY_AUTO_MIN_SILL_M

        return ModularWindowLayout(
            spec = clean,
            outerWidth = outerWidth,
            outerHeight = outerHeight,
            sillHeight = sillHeight,
            innerWidth = innerW,
            innerHeight = innerH,
            innerBaseY = innerBaseY,
            casingBar = casingBar,
            sashStile = sashStile,
            sashDepth = sashDepth,
            railPitch = railPitch,
            trackCount = trackCount,
            fixedMullionsX = mullionsX,
            horizontalBars = clean.horizontalBars,
            verticalBars = clean.verticalBars,
            panels = poses,
            groupCount = groupCount,
            effectiveSill = effectiveSill,
            effectiveCurtain = effectiveCurtain,
            effectiveFlowerbox = effectiveFlowerbox,
            effectiveFrenchBalcony = effectiveFrenchBalcony
        )
    }

    /**
     * Computes open floor-level passable intervals in local opening coordinates `[-outerW/2 .. +outerW/2]`.
     * Elevated windows, fixed panoramic glass, French balconies, and closed panels always remain physical obstacles.
     */
    fun passableOpeningSpans(
        layout: ModularWindowLayout,
        openThreshold: Float = 0.72f
    ): List<WindowPassableSpan> {
        if (layout.sillHeight > MAX_WALKABLE_SILL_M ||
            layout.innerHeight < MIN_WALKABLE_HEIGHT_M ||
            layout.effectiveFrenchBalcony
        ) {
            return emptyList()
        }
        // Build solid horizontal occupancy intervals inside [-innerW/2 .. +innerW/2]
        val halfInner = layout.innerWidth * 0.5f
        val solidIntervals = mutableListOf<Pair<Float, Float>>()

        // Fixed intermediate mullions block if wider than a sliver, add tiny margin
        val mullionHalf = (layout.casingBar * 0.36f)
        for (mx in layout.fixedMullionsX) {
            solidIntervals.add((mx - mullionHalf) to (mx + mullionHalf))
        }

        for (pose in layout.panels) {
            if (pose.spec.isFixed || pose.progress < openThreshold) {
                // Closed or fixed panel occupies its full horizontal span [minX..maxX]
                val s0 = if (pose.spec.isRightAnchored) pose.pivotX - pose.spec.width else pose.pivotX
                val s1 = s0 + pose.spec.width
                solidIntervals.add(s0 to s1)
            } else {
                // Open panel still occupies its swung/folded/parked projection footprint!
                when (layout.spec.type) {
                    WindowType.SLIDING -> {
                        val s0 = pose.pivotX
                        val s1 = pose.pivotX + pose.spec.width
                        solidIntervals.add(s0 to s1)
                    }
                    WindowType.FOLDING -> {
                        val cosA = abs(cos(Math.toRadians(pose.rotYDeg.toDouble())).toFloat())
                        val stackProj = (pose.spec.width * cosA + layout.sashDepth).coerceAtMost(pose.spec.width)
                        val s0 = minOf(pose.pivotX, pose.pivotX + (if (pose.spec.isRightAnchored) -stackProj else stackProj))
                        val s1 = maxOf(pose.pivotX, pose.pivotX + (if (pose.spec.isRightAnchored) -stackProj else stackProj))
                        solidIntervals.add(s0 to s1)
                    }
                    else -> {
                        val jHalf = (layout.sashDepth * 0.8f).coerceAtLeast(0.04f)
                        solidIntervals.add((pose.pivotX - jHalf) to (pose.pivotX + jHalf))
                    }
                }
            }
        }

        if (solidIntervals.isEmpty()) {
            return if (layout.innerWidth >= MIN_PASSABLE_GAP_M) {
                listOf(WindowPassableSpan(-halfInner, halfInner))
            } else emptyList()
        }

        val sorted = solidIntervals
            .map { (a, b) -> min(a, b).coerceIn(-halfInner, halfInner) to max(a, b).coerceIn(-halfInner, halfInner) }
            .filter { (a, b) -> b > a + 0.005f }
            .sortedBy { it.first }

        val merged = mutableListOf<Pair<Float, Float>>()
        for (seg in sorted) {
            if (merged.isEmpty() || seg.first > merged.last().second + 0.01f) {
                merged.add(seg)
            } else {
                val prev = merged.removeAt(merged.lastIndex)
                merged.add(prev.first to max(prev.second, seg.second))
            }
        }

        val openSpans = mutableListOf<WindowPassableSpan>()
        var cursor = -halfInner
        for ((sa, sb) in merged) {
            if (sa - cursor >= MIN_PASSABLE_GAP_M) {
                openSpans.add(WindowPassableSpan(cursor, sa))
            }
            cursor = max(cursor, sb)
        }
        if (halfInner - cursor >= MIN_PASSABLE_GAP_M) {
            openSpans.add(WindowPassableSpan(cursor, halfInner))
        }
        return openSpans
    }

    /**
     * Exact ray intersection in wall-local opening coordinates:
     * origin = `(openingCenter.x, innerBaseY, openingCenter.z)`,
     * local +X = along wall, local +Y = up, local +Z = perpendicular to wall.
     *
     * Hits:
     * 1. Each moving/fixed panel OBB at its exact animated angle/slide position!
     *    (Never leaves a ghost closed-glass hitbox across an open air void!)
     * 2. Outer casing perimeter bars + fixed mullions + sill so even a 100%-open window can be tapped to close!
     */
    fun rayIntersectPanelsLocal(
        originX: Float, originY: Float, originZ: Float,
        dirX: Float, dirY: Float, dirZ: Float,
        layout: ModularWindowLayout,
        wallThickness: Float = WallOpeningGeometry.WALL_THICKNESS
    ): WindowLocalRayHit? {
        var bestT = Float.MAX_VALUE
        var bestGroup = -1
        var bestIsFrame = false

        fun intersectAABB(
            minX: Float, minY: Float, minZ: Float,
            maxX: Float, maxY: Float, maxZ: Float
        ): Float? {
            var tMin = 0f
            var tMax = Float.MAX_VALUE
            val axes = arrayOf(
                floatArrayOf(originX, dirX, minX, maxX),
                floatArrayOf(originY, dirY, minY, maxY),
                floatArrayOf(originZ, dirZ, minZ, maxZ)
            )
            for (ax in axes) {
                val o = ax[0]; val d = ax[1]; val lo = ax[2]; val hi = ax[3]
                if (abs(d) < 1e-6f) {
                    if (o < lo || o > hi) return null
                } else {
                    var t1 = (lo - o) / d
                    var t2 = (hi - o) / d
                    if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                    tMin = max(tMin, t1)
                    tMax = min(tMax, t2)
                    if (tMin > tMax) return null
                }
            }
            return if (tMax >= 0f) tMin else null
        }

        val panelMinY = 0f
        val panelMaxY = layout.innerHeight
        val halfThick = (layout.sashDepth * 0.5f + 0.025f).coerceAtLeast(0.045f)
        for (pose in layout.panels) {
            val rad = Math.toRadians((-pose.rotYDeg).toDouble()).toFloat()
            val c = cos(rad)
            val s = sin(rad)
            val relOX = originX - pose.pivotX
            val relOZ = originZ - pose.pivotZ
            val locOX = relOX * c + relOZ * s
            val locOZ = -relOX * s + relOZ * c
            val locDX = dirX * c + dirZ * s
            val locDZ = -dirX * s + dirZ * c

            val x0 = if (pose.spec.isRightAnchored) -pose.spec.width else 0f
            val x1 = if (pose.spec.isRightAnchored) 0f else pose.spec.width
            var tMin = 0f
            var tMax = Float.MAX_VALUE
            val axes = arrayOf(
                floatArrayOf(locOX, locDX, x0, x1),
                floatArrayOf(originY, dirY, panelMinY, panelMaxY),
                floatArrayOf(locOZ, locDZ, -halfThick, halfThick)
            )
            var hit = true
            for (ax in axes) {
                val o = ax[0]; val d = ax[1]; val lo = ax[2]; val hi = ax[3]
                if (abs(d) < 1e-6f) {
                    if (o < lo || o > hi) { hit = false; break }
                } else {
                    var t1 = (lo - o) / d
                    var t2 = (hi - o) / d
                    if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                    tMin = max(tMin, t1)
                    tMax = min(tMax, t2)
                    if (tMin > tMax) { hit = false; break }
                }
            }
            if (hit && tMax >= 0f && tMin < bestT) {
                bestT = tMin
                bestGroup = pose.spec.groupIndex
                bestIsFrame = false
            }
        }

        val halfOuterW = layout.outerWidth * 0.5f + 0.03f
        val halfInnerW = layout.innerWidth * 0.5f
        val frameD = (wallThickness * 0.5f + 0.08f).coerceAtLeast(0.16f)
        val cBar = layout.casingBar + 0.02f
        val casingBoxes = arrayOf(
            floatArrayOf(-halfOuterW, -layout.casingBar - 0.05f, -frameD - 0.04f, halfOuterW, 0.02f, frameD + 0.04f),
            floatArrayOf(-halfOuterW, layout.innerHeight - 0.02f, -frameD, halfOuterW, layout.innerHeight + cBar, frameD),
            floatArrayOf(-halfOuterW, 0f, -frameD, -halfInnerW + 0.02f, layout.innerHeight, frameD),
            floatArrayOf(halfInnerW - 0.02f, 0f, -frameD, halfOuterW, layout.innerHeight, frameD)
        )
        fun nearestOpenableGroup(hitX: Float): Int {
            val openable = layout.panels.filter { !it.spec.isFixed && it.spec.groupIndex >= 0 }
            if (openable.isEmpty()) return -1
            return openable.minByOrNull { pose ->
                val anchorX = if (layout.spec.type == WindowType.SLIDING && pose.progress > 0.5f) {
                    pose.spec.pivotOriginX + pose.spec.width * 0.5f
                } else {
                    pose.centerX
                }
                abs(anchorX - hitX)
            }?.spec?.groupIndex ?: 0
        }

        for (box in casingBoxes) {
            val ht = intersectAABB(box[0], box[1], box[2], box[3], box[4], box[5])
            if (ht != null && ht < bestT) {
                val hitX = originX + dirX * ht
                val grp = nearestOpenableGroup(hitX)
                bestT = ht
                bestGroup = grp
                bestIsFrame = true
            }
        }

        return if (bestT < Float.MAX_VALUE) {
            WindowLocalRayHit(bestT, bestGroup, bestIsFrame)
        } else null
    }

    /**
     * Prevents inward or outward swung casement/folding panels from clipping uncontrollably into
     * perpendicular walls or placed furniture in their swing arc.
     */
    fun computeSafeSwingFactorFromAABBs(
        cx: Float,
        cz: Float,
        baseY: Float,
        sillHeight: Float,
        isHorizontal: Boolean,
        outwardSign: Float,
        spec: WindowSpec,
        maxPanelSpan: Float,
        obstacleAABBs: List<FloatArray> // each [minX, minY, minZ, maxX, maxY, maxZ]
    ): Float {
        if (spec.type == WindowType.SLIDING || obstacleAABBs.isEmpty()) return 1f
        val swingSide = if (spec.swingDirection == WindowSwingDirection.INWARD) -outwardSign else outwardSign
        val winMinY = baseY + sillHeight + 0.04f
        val winMaxY = winMinY + 2.2f
        val reach = maxPanelSpan.coerceAtLeast(0.25f)
        var minClearance = reach
        for (box in obstacleAABBs) {
            if (box.size < 6) continue
            val bMinX = box[0]; val bMinY = box[1]; val bMinZ = box[2]
            val bMaxX = box[3]; val bMaxY = box[4]; val bMaxZ = box[5]
            if (bMaxY <= winMinY || bMinY >= winMaxY) continue
            if (isHorizontal) {
                if (bMaxX <= cx - reach || bMinX >= cx + reach) continue
                // Skip thin co-linear host wall strip centered on cz
                if (bMinZ >= cz - 0.15f && bMaxZ <= cz + 0.15f) continue
                if (swingSide > 0f) {
                    if (bMaxZ <= cz + 0.14f) continue
                    if (bMinZ >= cz + 0.14f) {
                        val dist = bMinZ - (cz + 0.14f)
                        if (dist < minClearance) minClearance = dist
                    } else if (bMaxZ > cz + 0.24f && bMinX < cx + reach * 0.85f && bMaxX > cx - reach * 0.85f) {
                        minClearance = min(minClearance, reach * 0.35f)
                    }
                } else {
                    if (bMinZ >= cz - 0.14f) continue
                    if (bMaxZ <= cz - 0.14f) {
                        val dist = (cz - 0.14f) - bMaxZ
                        if (dist < minClearance) minClearance = dist
                    } else if (bMinZ < cz - 0.24f && bMinX < cx + reach * 0.85f && bMaxX > cx - reach * 0.85f) {
                        minClearance = min(minClearance, reach * 0.35f)
                    }
                }
            } else {
                if (bMaxZ <= cz - reach || bMinZ >= cz + reach) continue
                // Skip thin co-linear host wall strip centered on cx
                if (bMinX >= cx - 0.15f && bMaxX <= cx + 0.15f) continue
                if (swingSide > 0f) {
                    if (bMaxX <= cx + 0.14f) continue
                    if (bMinX >= cx + 0.14f) {
                        val dist = bMinX - (cx + 0.14f)
                        if (dist < minClearance) minClearance = dist
                    } else if (bMaxX > cx + 0.24f && bMinZ < cz + reach * 0.85f && bMaxZ > cz - reach * 0.85f) {
                        minClearance = min(minClearance, reach * 0.35f)
                    }
                } else {
                    if (bMinX >= cx - 0.14f) continue
                    if (bMaxX <= cx - 0.14f) {
                        val dist = (cx - 0.14f) - bMaxX
                        if (dist < minClearance) minClearance = dist
                    } else if (bMinX < cx - 0.24f && bMinZ < cz + reach * 0.85f && bMaxZ > cz - reach * 0.85f) {
                        minClearance = min(minClearance, reach * 0.35f)
                    }
                }
            }
        }
        return if (minClearance >= reach - 0.02f) {
            1f
        } else {
            val sinTarget = (minClearance / reach).coerceIn(0.28f, 1f)
            val maxAngleDeg = Math.toDegrees(kotlin.math.asin(sinTarget.toDouble())).toFloat()
            (maxAngleDeg / MAX_SWING_DEG).coerceIn(0.30f, 1f)
        }
    }
}
