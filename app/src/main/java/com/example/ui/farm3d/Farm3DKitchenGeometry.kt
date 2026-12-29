package com.example.ui.farm3d

import com.example.data.model.GardenDecor
import com.example.data.model.KitchenCustomSpec
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModularKitchenRules
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * M5 Core Geometry:
 * 1) L / U corner join solver for touching perpendicular `kitchen_counter` runs on the same floor.
 * 2) Exact world seat anchors for individual American bar stools (rotation, flipX, scale aware).
 */
object Farm3DKitchenGeometry {

    enum class CounterJoinKind { NONE, L_CORNER_LEFT, L_CORNER_RIGHT, U_BOTH }

    data class CounterJoinInfo(
        val decorId: String,
        val kind: CounterJoinKind,
        val leftTrimM: Float,
        val rightTrimM: Float,
        val cornerCapLeft: Boolean,
        val cornerCapRight: Boolean
    )

    data class BarStoolSeatAnchor(
        val stoolId: String,
        val worldX: Float,
        val worldZ: Float,
        val facingYawDeg: Float,
        val styleId: String
    )

    private const val COUNTER_HALF_DEPTH = 0.43f
    private const val END_TOUCH_TOL_M = 0.52f

    /**
     * Detects perpendicular touching `kitchen_counter` items on the same floor to produce clean
     * L and U corner joins with zero duplicate cabinet overlap and zero corner gaps.
     * Separate counters farther than `END_TOUCH_TOL_M` remain strictly unjoined.
     */
    fun solveCounterJoins(counters: List<GardenDecor>): Map<String, CounterJoinInfo> {
        val result = LinkedHashMap<String, CounterJoinInfo>(counters.size)
        if (counters.isEmpty()) return result

        data class EndpointInfo(
            val decor: GardenDecor,
            val leftX: Float, val leftZ: Float,
            val rightX: Float, val rightZ: Float,
            val dirX: Float, val dirZ: Float,
            val depthM: Float,
            val floor: Int
        )

        val infos = counters.filter { it.accessoryId == "kitchen_counter" }.map { d ->
            val spec = ModelCustomSpec.decode(d.customSpec)
            val halfW = ModularKitchenRules.counterWidthFor(d.level.toInt(), spec.widthScale) * 0.5f * d.scale.toFloat().coerceIn(0.45f, 2.0f)
            val depthM = COUNTER_HALF_DEPTH * 2f * spec.depthScale * d.scale.toFloat().coerceIn(0.45f, 2.0f)
            val rad = Math.toRadians(d.rotationDeg)
            val sdx = if (d.flipX) -1f else 1f
            val dirX = sdx * cos(rad).toFloat()
            val dirZ = -sdx * sin(rad).toFloat()
            val cx = Farm3DWorld.normToWorldX(d.posX)
            val cz = Farm3DWorld.normToWorldZ(d.posY)
            val fl = if (spec.floor >= 2) 2 else 1
            EndpointInfo(
                decor = d,
                leftX = cx - dirX * halfW,
                leftZ = cz - dirZ * halfW,
                rightX = cx + dirX * halfW,
                rightZ = cz + dirZ * halfW,
                dirX = dirX,
                dirZ = dirZ,
                depthM = depthM,
                floor = fl
            )
        }

        for (a in infos) {
            var joinLeft = false
            var joinRight = false
            var capLeft = false
            var capRight = false
            var trimLeft = 0f
            var trimRight = 0f

            for (b in infos) {
                if (b.decor.id == a.decor.id || b.floor != a.floor) continue
                // Require perpendicular orientation (|dot| <= 0.25 ~ within ~14 deg of 90 deg)
                val dot = abs(a.dirX * b.dirX + a.dirZ * b.dirZ)
                if (dot > 0.25f) continue

                val bEnds = arrayOf(b.leftX to b.leftZ, b.rightX to b.rightZ)
                // Check A's left endpoint touching either endpoint of B
                for ((bx, bz) in bEnds) {
                    val dl = hypot(a.leftX - bx, a.leftZ - bz)
                    if (dl <= END_TOUCH_TOL_M && !joinLeft) {
                        joinLeft = true
                        // Deterministic ownership: lexicographically smaller ID owns the full corner cap
                        if (a.decor.id < b.decor.id) {
                            capLeft = true
                        } else {
                            trimLeft = (b.depthM * 0.5f).coerceIn(0.25f, 0.55f)
                        }
                    }
                    val dr = hypot(a.rightX - bx, a.rightZ - bz)
                    if (dr <= END_TOUCH_TOL_M && !joinRight) {
                        joinRight = true
                        if (a.decor.id < b.decor.id) {
                            capRight = true
                        } else {
                            trimRight = (b.depthM * 0.5f).coerceIn(0.25f, 0.55f)
                        }
                    }
                }
            }
            val kind = when {
                joinLeft && joinRight -> CounterJoinKind.U_BOTH
                joinLeft -> CounterJoinKind.L_CORNER_LEFT
                joinRight -> CounterJoinKind.L_CORNER_RIGHT
                else -> CounterJoinKind.NONE
            }
            result[a.decor.id] = CounterJoinInfo(a.decor.id, kind, trimLeft, trimRight, capLeft, capRight)
        }
        return result
    }

    /**
     * Exact world-space seat anchors for every stool on an American bar (`kitchen_bar`),
     * respecting rotation, flipX, scale, and customized individual stool positions.
     */
    fun barStoolSeatAnchors(barDecor: GardenDecor): List<BarStoolSeatAnchor> {
        val spec = ModelCustomSpec.decode(barDecor.customSpec)
        val barWidth = ModularKitchenRules.barWidthFor(spec.widthScale)
        val stools = ModularKitchenRules.resolveBarStools(spec.kitchenSpec, barWidth)
        val topD = 0.78f * spec.depthScale
        val stoolLocalZ = topD * 0.49f + 0.14f
        val baseWx = Farm3DWorld.normToWorldX(barDecor.posX)
        val baseWz = Farm3DWorld.normToWorldZ(barDecor.posY)
        val s = barDecor.scale.toFloat().coerceIn(0.45f, 2.0f)
        val rad = Math.toRadians(barDecor.rotationDeg)
        val cosR = cos(rad).toFloat()
        val sinR = sin(rad).toFloat()
        val sdx = if (barDecor.flipX) -1f else 1f
        val facingYaw = Farm3DWorld.normalizeYawDeg(barDecor.rotationDeg.toFloat() + 180f)

        return stools.map { st ->
            val lx = st.offsetX * sdx * s
            val lz = stoolLocalZ * s
            BarStoolSeatAnchor(
                stoolId = st.id,
                worldX = baseWx + lx * cosR + lz * sinR,
                worldZ = baseWz - lx * sinR + lz * cosR,
                facingYawDeg = facingYaw,
                styleId = st.style.id
            )
        }
    }
}
