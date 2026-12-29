package com.example.data.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * M5 Core: Backward-compatible modular kitchen counter appliances, L/U corner joining metadata,
 * and American bar stool customization (including individual stool style & position per user decision).
 *
 * Encoded inside `ModelCustomSpec` tokens (`ka=...`, `kba=...`, `kbs=...`) using only characters
 * safe inside `ModelCustomSpec` (`;`, `=`), `HouseWallSegment` (`|`, `,`, `:`), and Firestore strings.
 */
enum class KitchenApplianceKind(
    val id: String,
    val label: String,
    val widthM: Float,
    val isCountertop: Boolean,
    val isUnderCounter: Boolean
) {
    SINK("sink", "Lavabo", 0.70f, isCountertop = true, isUnderCounter = true),
    STOVE("stove", "Ocak", 0.80f, isCountertop = true, isUnderCounter = false),
    OVEN("oven", "Fırın", 0.70f, isCountertop = false, isUnderCounter = true),
    DISHWASHER("dishwasher", "Bulaşık Mak.", 0.66f, isCountertop = false, isUnderCounter = true),
    WASHER("washer", "Çamaşır Mak.", 0.66f, isCountertop = false, isUnderCounter = true);

    fun canVerticallyStackWith(other: KitchenApplianceKind): Boolean =
        (this == STOVE && other == OVEN) || (this == OVEN && other == STOVE)

    companion object {
        fun fromId(raw: String): KitchenApplianceKind? =
            entries.firstOrNull { it.id == raw }
    }
}

data class KitchenApplianceSlot(
    val id: String,
    val kind: KitchenApplianceKind,
    /** Local X offset from counter center in meters. */
    val offsetX: Float
)

enum class BarStoolStyle(val id: String, val label: String) {
    WOOD_ROUND("wood_round", "Ahşap Tabure"),
    PADDED_BACK("padded_back", "Sırtlı Bar Sandalyesi"),
    INDUSTRIAL_METAL("industrial_metal", "Metal Tabure"),
    SAGE_CUSHION("sage_cushion", "Adaçayı Minderli");

    companion object {
        fun fromId(raw: String): BarStoolStyle =
            entries.firstOrNull { it.id == raw } ?: WOOD_ROUND
    }
}

data class BarStoolSpec(
    val id: String,
    val style: BarStoolStyle = BarStoolStyle.WOOD_ROUND,
    /** Local X offset along bar width from center in meters. */
    val offsetX: Float = 0f
)

data class KitchenCustomSpec(
    val appliances: List<KitchenApplianceSlot> = emptyList(),
    val attachedCounterId: String = "",
    val stools: List<BarStoolSpec> = emptyList(),
    val appliancesConfigured: Boolean = false
) {
    val isDefault: Boolean
        get() = !appliancesConfigured &&
            appliances.isEmpty() &&
            attachedCounterId.isBlank() &&
            stools.isEmpty()

    fun encodeTokens(): List<String> {
        if (isDefault) return emptyList()
        val out = mutableListOf<String>()
        if (appliancesConfigured || appliances.isNotEmpty()) {
            val payload = if (appliances.isEmpty()) "none"
            else appliances.joinToString("+") { "${cleanId(it.id)}~${it.kind.id}~${fmt(it.offsetX)}" }
            out.add("ka=$payload")
        }
        if (attachedCounterId.isNotBlank()) {
            out.add("kba=${cleanId(attachedCounterId)}")
        }
        if (stools.isNotEmpty()) {
            val payload = stools.joinToString("+") { "${cleanId(it.id)}~${it.style.id}~${fmt(it.offsetX)}" }
            out.add("kbs=$payload")
        }
        return out
    }

    companion object {
        val EMPTY = KitchenCustomSpec()

        private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)

        private fun cleanId(raw: String): String =
            raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(20).ifBlank { "m1" }

        fun parseAppliances(raw: String): List<KitchenApplianceSlot> {
            if (raw.isBlank() || raw == "none") return emptyList()
            val out = mutableListOf<KitchenApplianceSlot>()
            for (entry in raw.split("+")) {
                val p = entry.split("~")
                if (p.size != 3) continue
                val id = cleanId(p[0])
                val kind = KitchenApplianceKind.fromId(p[1]) ?: continue
                val off = p[2].toFloatOrNull()?.takeIf { it.isFinite() } ?: continue
                out.add(KitchenApplianceSlot(id, kind, off.coerceIn(-12f, 12f)))
            }
            return out.take(12)
        }

        fun parseStools(raw: String): List<BarStoolSpec> {
            if (raw.isBlank()) return emptyList()
            val out = mutableListOf<BarStoolSpec>()
            for (entry in raw.split("+")) {
                val p = entry.split("~")
                if (p.size != 3) continue
                val id = cleanId(p[0])
                val style = BarStoolStyle.fromId(p[1])
                val off = p[2].toFloatOrNull()?.takeIf { it.isFinite() } ?: continue
                out.add(BarStoolSpec(id, style, off.coerceIn(-12f, 12f)))
            }
            return out.take(ModularKitchenRules.MAX_BAR_STOOLS)
        }
    }
}

sealed interface ApplianceMutationResult {
    data class Ok(val appliances: List<KitchenApplianceSlot>, val slotId: String) : ApplianceMutationResult
    data class Rejected(val reason: String) : ApplianceMutationResult
}

sealed interface CounterResizeValidation {
    data class Allowed(val appliances: List<KitchenApplianceSlot>, val shiftedCount: Int) : CounterResizeValidation
    data class Blocked(val reason: String, val conflictingIds: List<String>) : CounterResizeValidation
}

sealed interface BarStoolMutationResult {
    data class Ok(val stools: List<BarStoolSpec>) : BarStoolMutationResult
    data class Rejected(val reason: String) : BarStoolMutationResult
}

object ModularKitchenRules {
    const val MIN_BAR_STOOLS = 2
    const val MAX_BAR_STOOLS = 6
    const val STOOL_MIN_SPACING_M = 0.56f
    const val APPLIANCE_EDGE_MARGIN_M = 0.08f
    const val APPLIANCE_GAP_M = 0.06f

    fun counterWidthFor(level: Int, widthScale: Float): Float =
        (2.48f + (level.coerceIn(1, 3) - 1) * 0.24f) * widthScale.coerceAtLeast(0.5f)

    fun barWidthFor(widthScale: Float): Float =
        (2.12f * widthScale.coerceAtLeast(0.5f))

    fun barCapacityForWidth(widthM: Float): Int =
        (widthM / 0.80f).roundToInt().coerceIn(MIN_BAR_STOOLS, MAX_BAR_STOOLS)

    /**
     * Backward-compatible appliance resolution: legacy `kitchen_counter` records without an explicit
     * `ka=...` token keep their exact original stove + sink layout so cooking jobs & served meals work unchanged.
     */
    fun resolveCounterAppliances(
        spec: KitchenCustomSpec,
        level: Int,
        widthScale: Float
    ): List<KitchenApplianceSlot> {
        if (spec.appliancesConfigured || spec.appliances.isNotEmpty()) return spec.appliances
        val w = counterWidthFor(level, widthScale)
        val sinkMinX = -w * 0.2f
        val sinkMaxX = max(sinkMinX, w * 0.5f - 0.48f)
        val sinkX = (w * 0.28f).coerceIn(sinkMinX, sinkMaxX)
        val sinkW = 0.70f.coerceAtMost(w * 0.38f)
        val stoveMinX = -w * 0.5f + 0.46f
        val stoveMaxX = max(stoveMinX, sinkX - sinkW * 0.5f - 0.48f)
        val stoveX = (-w * 0.25f).coerceIn(stoveMinX, stoveMaxX)
        return listOf(
            KitchenApplianceSlot("legacy_stove", KitchenApplianceKind.STOVE, stoveX),
            KitchenApplianceSlot("legacy_sink", KitchenApplianceKind.SINK, sinkX)
        )
    }

    private fun conflicts(a: KitchenApplianceSlot, b: KitchenApplianceSlot): Boolean {
        if (a.kind.canVerticallyStackWith(b.kind)) return false
        val minDist = (a.kind.widthM + b.kind.widthM) * 0.5f + APPLIANCE_GAP_M
        return abs(a.offsetX - b.offsetX) < minDist - 0.005f
    }

    private fun clampOffsetFor(kind: KitchenApplianceKind, counterWidth: Float, offsetX: Float): Float {
        val half = (counterWidth * 0.5f - kind.widthM * 0.5f - APPLIANCE_EDGE_MARGIN_M).coerceAtLeast(0f)
        return offsetX.coerceIn(-half, half)
    }

    fun addAppliance(
        current: List<KitchenApplianceSlot>,
        kind: KitchenApplianceKind,
        counterWidth: Float,
        preferredOffsetX: Float = 0f,
        newId: String = "ap_${kind.id}_${current.size + 1}"
    ): ApplianceMutationResult {
        if (counterWidth < kind.widthM + APPLIANCE_EDGE_MARGIN_M * 2f) {
            return ApplianceMutationResult.Rejected("${kind.label} için tezgâh çok dar.")
        }
        val clampedPref = clampOffsetFor(kind, counterWidth, preferredOffsetX)
        val candidate = KitchenApplianceSlot(newId, kind, clampedPref)
        if (current.none { conflicts(it, candidate) }) {
            return ApplianceMutationResult.Ok(current + candidate, newId)
        }
        // Special UX: placing an OVEN near an existing STOVE snaps right underneath it.
        if (kind == KitchenApplianceKind.OVEN) {
            val stove = current.firstOrNull { it.kind == KitchenApplianceKind.STOVE }
            if (stove != null) {
                val underStove = KitchenApplianceSlot(newId, kind, clampOffsetFor(kind, counterWidth, stove.offsetX))
                if (current.none { conflicts(it, underStove) }) {
                    return ApplianceMutationResult.Ok(current + underStove, newId)
                }
            }
        }
        // Scan free slots along counter width
        val minOff = clampOffsetFor(kind, counterWidth, -counterWidth)
        val maxOff = clampOffsetFor(kind, counterWidth, counterWidth)
        val step = 0.12f
        var x = minOff
        var bestX: Float? = null
        var bestDist = Float.MAX_VALUE
        while (x <= maxOff + 0.001f) {
            val probe = KitchenApplianceSlot(newId, kind, x)
            if (current.none { conflicts(it, probe) }) {
                val d = abs(x - clampedPref)
                if (d < bestDist) {
                    bestDist = d
                    bestX = x
                }
            }
            x += step
        }
        return if (bestX != null) {
            ApplianceMutationResult.Ok(current + KitchenApplianceSlot(newId, kind, bestX), newId)
        } else {
            ApplianceMutationResult.Rejected("${kind.label} için tezgâhta boş yer yok.")
        }
    }

    fun moveAppliance(
        current: List<KitchenApplianceSlot>,
        slotId: String,
        desiredOffsetX: Float,
        counterWidth: Float
    ): ApplianceMutationResult {
        val idx = current.indexOfFirst { it.id == slotId }
        if (idx < 0) return ApplianceMutationResult.Rejected("Cihaz bulunamadı.")
        val target = current[idx]
        val clamped = clampOffsetFor(target.kind, counterWidth, desiredOffsetX)
        val moved = target.copy(offsetX = clamped)
        val others = current.filterIndexed { i, _ -> i != idx }
        if (others.none { conflicts(it, moved) }) {
            val next = current.toMutableList()
            next[idx] = moved
            return ApplianceMutationResult.Ok(next, slotId)
        }
        return ApplianceMutationResult.Rejected("${target.kind.label} başka bir cihazla çakışıyor.")
    }

    fun removeAppliance(current: List<KitchenApplianceSlot>, slotId: String): List<KitchenApplianceSlot> =
        current.filterNot { it.id == slotId }

    /**
     * Prevents shortening a counter from ever silently deleting installed appliances.
     * Gently shifts appliances inward if they still fit without overlap; otherwise blocks resize.
     */
    fun validateCounterResize(
        current: List<KitchenApplianceSlot>,
        newWidth: Float
    ): CounterResizeValidation {
        if (current.isEmpty()) return CounterResizeValidation.Allowed(emptyList(), 0)
        // Check if any individual appliance is wider than the target counter
        val tooWide = current.filter { newWidth < it.kind.widthM + APPLIANCE_EDGE_MARGIN_M * 2f }
        if (tooWide.isNotEmpty()) {
            return CounterResizeValidation.Blocked(
                reason = "Tezgâh bu kadar kısaltılamaz: ${tooWide.first().kind.label} sığmıyor.",
                conflictingIds = tooWide.map { it.id }
            )
        }
        // First try simple inward clamping preserving oven/stove stacks
        var shifted = 0
        val clamped = current.map { slot ->
            val nx = clampOffsetFor(slot.kind, newWidth, slot.offsetX)
            if (abs(nx - slot.offsetX) > 0.01f) shifted++
            slot.copy(offsetX = nx)
        }
        var hasConflict = false
        for (i in clamped.indices) {
            for (j in i + 1 until clamped.size) {
                if (conflicts(clamped[i], clamped[j])) {
                    hasConflict = true
                    break
                }
            }
            if (hasConflict) break
        }
        if (!hasConflict) {
            return CounterResizeValidation.Allowed(clamped, shifted)
        }
        // Try compact left-to-right packing (keeping stacked oven paired with its stove)
        val stoves = current.filter { it.kind == KitchenApplianceKind.STOVE }
        val ovens = current.filter { it.kind == KitchenApplianceKind.OVEN }
        val nonStacked = current.filterNot { it.kind == KitchenApplianceKind.OVEN && stoves.isNotEmpty() }
            .sortedBy { it.offsetX }
        val requiredWidth = nonStacked.sumOf { it.kind.widthM.toDouble() }.toFloat() +
            APPLIANCE_GAP_M * max(0, nonStacked.size - 1) +
            APPLIANCE_EDGE_MARGIN_M * 2f
        if (requiredWidth > newWidth + 0.01f) {
            return CounterResizeValidation.Blocked(
                reason = "Yerleşik cihazlar sığmadığı için tezgâh kısaltılamıyor. Önce cihaz taşıyın veya kaldırın.",
                conflictingIds = current.map { it.id }
            )
        }
        var cursor = -newWidth * 0.5f + APPLIANCE_EDGE_MARGIN_M
        val packed = ArrayList<KitchenApplianceSlot>(current.size)
        for (slot in nonStacked) {
            val nx = cursor + slot.kind.widthM * 0.5f
            packed.add(slot.copy(offsetX = nx))
            cursor += slot.kind.widthM + APPLIANCE_GAP_M
        }
        if (stoves.isNotEmpty() && ovens.isNotEmpty()) {
            val stoveX = packed.first { it.kind == KitchenApplianceKind.STOVE }.offsetX
            ovens.forEachIndexed { idx, ov ->
                if (idx == 0) {
                    packed.add(ov.copy(offsetX = stoveX))
                } else {
                    packed.add(ov.copy(offsetX = clampOffsetFor(ov.kind, newWidth, ov.offsetX)))
                }
            }
        }
        val finalOrder = current.map { orig -> packed.first { it.id == orig.id } }
        val finalShifted = current.zip(finalOrder).count { (a, b) -> abs(a.offsetX - b.offsetX) > 0.01f }
        return CounterResizeValidation.Allowed(finalOrder, finalShifted)
    }

    /** Generates evenly spaced default bar stools (always at least `MIN_BAR_STOOLS = 2`). */
    fun defaultBarStools(barWidth: Float, style: BarStoolStyle = BarStoolStyle.WOOD_ROUND): List<BarStoolSpec> {
        val count = barCapacityForWidth(barWidth)
        val span = (barWidth - 0.60f).coerceAtLeast(0.65f)
        return List(count) { i ->
            val off = if (count <= 1) 0f else -span * 0.5f + span * (i.toFloat() / (count - 1))
            BarStoolSpec("st_${i + 1}", style, off)
        }
    }

    fun resolveBarStools(spec: KitchenCustomSpec, barWidth: Float): List<BarStoolSpec> {
        if (spec.stools.size >= MIN_BAR_STOOLS) return spec.stools
        return defaultBarStools(barWidth)
    }

    /**
     * Adjusts bar stool count and positions when the American bar is resized:
     * - Expanding adds new stools in open slots automatically.
     * - Shrinking never drops below `MIN_BAR_STOOLS = 2` and never deletes occupied stools.
     */
    fun syncBarStoolsForWidth(
        spec: KitchenCustomSpec,
        newWidth: Float,
        occupiedStoolIds: Set<String> = emptySet()
    ): BarStoolMutationResult {
        val targetCount = barCapacityForWidth(newWidth)
        val current = resolveBarStools(spec, newWidth).toMutableList()
        val half = (newWidth * 0.5f - 0.28f).coerceAtLeast(0.32f)
        if (targetCount > current.size) {
            var seq = current.size + 1
            while (current.size < targetCount) {
                val id = "st_$seq"
                seq++
                // Place new stool at the midpoint of the widest gap
                val xs = current.map { it.offsetX }.sorted()
                val candidates = mutableListOf<Pair<Float, Float>>() // center to gapWidth
                if (xs.isNotEmpty()) {
                    val leftGap = xs.first() - (-half)
                    val leftLimit = xs.first() - STOOL_MIN_SPACING_M
                    val leftX = if (leftGap >= STOOL_MIN_SPACING_M) {
                        ((-half + leftLimit) * 0.5f).coerceIn(-half, leftLimit)
                    } else {
                        -half
                    }
                    candidates.add(leftX to leftGap)
                    for (i in 0 until xs.size - 1) {
                        candidates.add(((xs[i] + xs[i + 1]) * 0.5f) to (xs[i + 1] - xs[i]))
                    }
                    val rightGap = half - xs.last()
                    val rightLimit = xs.last() + STOOL_MIN_SPACING_M
                    val rightX = if (rightGap >= STOOL_MIN_SPACING_M) {
                        ((half + rightLimit) * 0.5f).coerceIn(rightLimit, half)
                    } else {
                        half
                    }
                    candidates.add(rightX to rightGap)
                }
                val bestX = candidates.maxByOrNull { it.second }?.first ?: 0f
                val defaultStyle = current.lastOrNull()?.style ?: BarStoolStyle.WOOD_ROUND
                current.add(BarStoolSpec(id, defaultStyle, bestX.coerceIn(-half, half)))
            }
            return BarStoolMutationResult.Ok(current.sortedBy { it.offsetX })
        }
        if (targetCount < current.size) {
            val minKeep = max(MIN_BAR_STOOLS, current.count { it.id in occupiedStoolIds })
            if (newWidth < (minKeep - 1) * STOOL_MIN_SPACING_M + 0.52f) {
                return BarStoolMutationResult.Rejected("Oturan karakter veya minimum 2 sandalye kuralı nedeniyle bar daha fazla kısaltılamıyor.")
            }
            while (current.size > max(targetCount, minKeep)) {
                val removable = current.lastOrNull { it.id !in occupiedStoolIds }
                    ?: return BarStoolMutationResult.Rejected("Sandalyede karakter oturduğu için kaldırılamıyor.")
                current.remove(removable)
            }
        }
        // Clamp remaining stools cleanly inside the new span
        val reclamped = current.sortedBy { it.offsetX }.mapIndexed { i, st ->
            val maxAllowed = half
            val clamped = if (current.size > 1 && newWidth < current.size * 0.65f) {
                -half + (half * 2f) * (i.toFloat() / (current.size - 1))
            } else {
                st.offsetX.coerceIn(-maxAllowed, maxAllowed)
            }
            st.copy(offsetX = clamped)
        }
        return BarStoolMutationResult.Ok(reclamped)
    }

    fun updateBarStoolStyle(
        spec: KitchenCustomSpec,
        stoolId: String,
        barWidth: Float,
        newStyle: BarStoolStyle
    ): BarStoolMutationResult {
        val current = resolveBarStools(spec, barWidth)
        if (current.none { it.id == stoolId }) return BarStoolMutationResult.Rejected("Bar sandalyesi bulunamadı.")
        return BarStoolMutationResult.Ok(current.map { if (it.id == stoolId) it.copy(style = newStyle) else it })
    }

    fun moveBarStool(
        spec: KitchenCustomSpec,
        stoolId: String,
        barWidth: Float,
        desiredOffsetX: Float
    ): BarStoolMutationResult {
        val current = resolveBarStools(spec, barWidth)
        val idx = current.indexOfFirst { it.id == stoolId }
        if (idx < 0) return BarStoolMutationResult.Rejected("Bar sandalyesi bulunamadı.")
        val half = (barWidth * 0.5f - 0.28f).coerceAtLeast(0.32f)
        val targetX = desiredOffsetX.coerceIn(-half, half)
        val clash = current.withIndex().any { (i, st) -> i != idx && abs(st.offsetX - targetX) < STOOL_MIN_SPACING_M }
        if (clash) return BarStoolMutationResult.Rejected("Sandalye başka bir sandalyeye çok yakın.")
        val next = current.toMutableList()
        next[idx] = next[idx].copy(offsetX = targetX)
        return BarStoolMutationResult.Ok(next.sortedBy { it.offsetX })
    }

    fun addBarStool(
        spec: KitchenCustomSpec,
        barWidth: Float
    ): BarStoolMutationResult {
        val current = resolveBarStools(spec, barWidth)
        if (current.size >= MAX_BAR_STOOLS) {
            return BarStoolMutationResult.Rejected("Amerikan barda en fazla $MAX_BAR_STOOLS tabure olabilir.")
        }
        val half = (barWidth * 0.5f - 0.28f).coerceAtLeast(0.32f)
        val xs = current.map { it.offsetX }.sorted()
        val candidates = mutableListOf<Pair<Float, Float>>()
        if (xs.isEmpty()) {
            candidates.add(0f to (half * 2f))
        } else {
            val leftGap = xs.first() - (-half)
            if (leftGap >= STOOL_MIN_SPACING_M) {
                val leftLimit = xs.first() - STOOL_MIN_SPACING_M
                candidates.add(((-half + leftLimit) * 0.5f).coerceIn(-half, leftLimit) to leftGap)
            }
            for (i in 0 until xs.size - 1) {
                val gap = xs[i + 1] - xs[i]
                if (gap >= STOOL_MIN_SPACING_M * 1.9f) {
                    candidates.add(((xs[i] + xs[i + 1]) * 0.5f) to (gap * 0.5f))
                }
            }
            val rightGap = half - xs.last()
            if (rightGap >= STOOL_MIN_SPACING_M) {
                val rightLimit = xs.last() + STOOL_MIN_SPACING_M
                candidates.add(((half + rightLimit) * 0.5f).coerceIn(rightLimit, half) to rightGap)
            }
        }
        val best = candidates.maxByOrNull { it.second }
            ?: return BarStoolMutationResult.Rejected("Bu bar genişliğine daha fazla tabure sığmıyor.")
        var seq = current.size + 1
        val existingIds = current.map { it.id }.toSet()
        while ("st_$seq" in existingIds) seq++
        val defaultStyle = current.lastOrNull()?.style ?: BarStoolStyle.WOOD_ROUND
        val next = (current + BarStoolSpec("st_$seq", defaultStyle, best.first.coerceIn(-half, half)))
            .sortedBy { it.offsetX }
        return BarStoolMutationResult.Ok(next)
    }

    fun removeBarStool(
        spec: KitchenCustomSpec,
        stoolId: String,
        barWidth: Float,
        occupiedStoolIds: Set<String> = emptySet()
    ): BarStoolMutationResult {
        val current = resolveBarStools(spec, barWidth)
        if (current.size <= MIN_BAR_STOOLS) {
            return BarStoolMutationResult.Rejected("Amerikan barda en az 2 sandalye bulunmalıdır.")
        }
        if (stoolId in occupiedStoolIds) {
            return BarStoolMutationResult.Rejected("Oturan karakter varken sandalye kaldırılamaz.")
        }
        if (current.none { it.id == stoolId }) {
            return BarStoolMutationResult.Rejected("Bar sandalyesi bulunamadı.")
        }
        return BarStoolMutationResult.Ok(current.filterNot { it.id == stoolId })
    }
}
