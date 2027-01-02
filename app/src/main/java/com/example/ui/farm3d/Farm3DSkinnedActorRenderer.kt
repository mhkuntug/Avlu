package com.example.ui.farm3d

import android.content.res.AssetManager
import com.example.data.model.GardenPet
import java.util.IdentityHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * One CPU-skinned GLB primitive ready to stream into `modelLitProgram` with its real
 * embedded JPEG texture, UV coordinates, authored material gloss/matId, and tint.
 */
class SkinnedDrawPrimitive(
    val sourceAsset: PreparedGltfAsset,
    val vertices15: FloatArray,
    val vertexCount: Int,
    val material: GltfPbrMaterial,
    val wx: Float,
    val wy: Float,
    val wz: Float,
    val yawDeg: Float,
    val scale: Float,
    val tint: Rgba,
    val sanitizeBathSkin: Boolean = false
)

/**
 * World-space skeletal attachment sockets resolved directly from the retargeted body rig
 * for G7 props, furniture seating alignment, and two-bone IK reach.
 */
data class ResolvedActorSockets(
    val rightHand: Vec3? = null,
    val leftHand: Vec3? = null,
    val head: Vec3? = null,
    val pelvis: Vec3? = null,
    val rightShoulder: Vec3? = null,
    val rightHandMatrix: FloatArray? = null,
    val chest: Vec3? = null,
    val upperChest: Vec3? = null,
    val leftShoulder: Vec3? = null
)

/**
 * Resolved clip selection pairing an [Farm3DSkeleton.AnimationClip] with the exact source rig
 * (`ual1_standard` or `ual2_standard`) that authored its keyframes and rest pose.
 */
private data class ClipBinding(
    val clip: Farm3DSkeleton.AnimationClip,
    val sourceRig: PreparedGltfRig,
    val loop: Boolean,
    val holdAtStart: Boolean = false
)

/**
 * G5/G6/G7 high-performance skeletal actor renderer with:
 * - Dual animation library playback (`ual1_standard.glb` + `ual2_standard.glb`, 86 clips total).
 * - World-space rotation delta retargeting so every 65-joint character, hair, and outfit mesh
 *   preserves its exact authored bone lengths and `rest * inverseBind == identity` (no oversized
 *   hands, no stretched limbs, no T-pose offset drift).
 * - Real embedded JPEG baseColor texture streaming through `modelLitProgram` (no flat green tint).
 * - Persistent per-actor animation players, progressive modular outfit retention, and occluded-underbody
 *   triangle culling so underlying superhero skin/suit never pokes through dressed clothes.
 * - Zero-allocation pooled vertex/matrix scratch buffers per frame.
 */
class Farm3DSkinnedActorRenderer(
    private val gltfCache: Farm3DGltfCache
) {
    // Scratch buffers for untextured Farm3DMeshBuilder fallback/test path
    private var scratchPos = FloatArray(36_000)
    private var scratchNorm = FloatArray(36_000)

    // Pooled 15-float interleaved vertex buffers per (actorId:modelId:primIdx) for textured GL pass
    private val pooledVerts15 = HashMap<String, FloatArray>()

    // Reusable matrix & pose scratch arrays per joint count
    private var scratchWorldMats: Array<FloatArray> = emptyArray()
    private var scratchSkinMats: Array<FloatArray> = emptyArray()
    private var scratchRetargetedPose: Array<Farm3DSkeleton.LocalBonePose> = emptyArray()
    private var scratchModifiedSrcPose: Array<Farm3DSkeleton.LocalBonePose> = emptyArray()
    private var scratchSrcWorldRot: Array<Farm3DSkeleton.Quat> = emptyArray()

    // Cached rest-pose world rotation tables keyed by rig identity
    private val restCaches = IdentityHashMap<PreparedGltfRig, Farm3DSkeleton.RigRestCache>()

    // Persistent AnimationPlayer per actor ID (recreated only when switching between UAL1/UAL2 rigs)
    private val actorPlayers = HashMap<String, Farm3DSkinning.AnimationPlayer>()
    private val actorLastAction = HashMap<String, String>()
    private val actorLastClipName = HashMap<String, String>()
    private val actorPhaseSec = HashMap<String, Float>()

    // Direct asset retention so cache eviction or async swaps can never flash back to procedural/T-pose
    private var retainedUal1Asset: PreparedGltfAsset? = null
    private var retainedUal2Asset: PreparedGltfAsset? = null
    private val actorLastBodyAsset = HashMap<String, PreparedGltfAsset>()
    private val actorLastHairAsset = HashMap<String, PreparedGltfAsset>()
    private val actorLastOutfitAsset = HashMap<String, PreparedGltfAsset>()
    private val actorLastOutfitPartMap = HashMap<String, HashMap<String, PreparedGltfAsset>>()
    private val actorLastAccessoryAssets = HashMap<String, HashMap<String, PreparedGltfAsset>>()
    private val petLastAsset = HashMap<String, PreparedGltfAsset>()

    private fun ensureScratch(neededFloats: Int) {
        if (scratchPos.size < neededFloats) {
            scratchPos = FloatArray(neededFloats * 2)
            scratchNorm = FloatArray(neededFloats * 2)
        }
    }

    private fun ensureMatrixScratch(jointCount: Int) {
        if (scratchWorldMats.size < jointCount) {
            scratchWorldMats = Array(jointCount) { FloatArray(16) }
            scratchSkinMats = Array(jointCount) { FloatArray(16) }
        }
        if (scratchRetargetedPose.size < jointCount) {
            scratchRetargetedPose = Array(jointCount) { Farm3DSkeleton.LocalBonePose() }
        }
    }

    private fun getOrBuildRestCache(rig: PreparedGltfRig): Farm3DSkeleton.RigRestCache =
        restCaches.getOrPut(rig) { Farm3DSkeleton.RigRestCache(rig.joints) }

    private fun acquireVerts15Pool(key: String, neededFloats: Int): FloatArray {
        val existing = pooledVerts15[key]
        if (existing != null && existing.size >= neededFloats) return existing
        val created = FloatArray(neededFloats)
        pooledVerts15[key] = created
        return created
    }

    private fun resolveAsset(
        modelId: String,
        assets: AssetManager?,
        onAssetLoaded: (() -> Unit)?
    ): PreparedGltfAsset? {
        gltfCache.get(modelId)?.let { return it }
        if (assets == null) return null
        val spec = Farm3DActorCatalog.specFor(modelId) ?: return null
        return gltfCache.getOrRequestAsync(spec, assets, onAssetLoaded)
    }

    /**
     * Resolves an action string across BOTH `ual1_standard` and `ual2_standard` animation libraries.
     */
    private fun resolveAvatarClipBinding(
        action: String,
        ual1Rig: PreparedGltfRig?,
        ual2Rig: PreparedGltfRig?
    ): ClipBinding? {
        fun ual1(name: String, loop: Boolean = true, holdAtStart: Boolean = false): ClipBinding? {
            val c = ual1Rig?.findClip(name) ?: return null
            return ClipBinding(c, ual1Rig, loop, holdAtStart)
        }
        fun ual2(name: String, loop: Boolean = true, holdAtStart: Boolean = false): ClipBinding? {
            val c = ual2Rig?.findClip(name) ?: return null
            return ClipBinding(c, ual2Rig, loop, holdAtStart)
        }

        val key = action.lowercase().trim()
        val chosen = when (key) {
            // Locomotion & traversal
            "walk" -> ual1("Walk_Loop") ?: ual1("Jog_Fwd_Loop")
            "run", "sprint", "jog" -> ual1("Jog_Fwd_Loop") ?: ual1("Sprint_Loop")
            "walk_carry", "carry_meal" -> ual2("Walk_Carry_Loop") ?: ual1("Walk_Loop")
            "walk_carry_bucket", "carry_water" -> ual1("Walk_Loop") ?: ual1("Jog_Fwd_Loop")
            "idle_carry" -> ual2("Idle_Lantern_Loop") ?: ual1("Idle_Loop")
            "idle_carry_bucket" -> ual1("Idle_Loop") ?: ual2("Idle_FoldArms_Loop")
            "push_wheelbarrow" -> ual1("Walk_Loop") ?: ual1("Push_Loop")
            "hold_wheelbarrow" -> ual1("Idle_Loop") ?: ual2("Idle_FoldArms_Loop")
            "ride_horse" -> ual1("Sitting_Idle_Loop") ?: ual1("Driving_Loop")
            "climb_stair", "stair_climb_up", "stair_climb_down" ->
                ual1("Walk_Loop") ?: ual2("ClimbUp_1m")
            "climb_ladder", "ladder_climb" ->
                ual2("ClimbUp_1m") ?: ual1("Walk_Loop")

            // Seating, sleeping & transitions
            "sit_sofa", "sit", "watch_tv", "cozy_tv", "sit_bench", "sit_gazebo", "sit_patio", "sit_toilet" ->
                ual1("Sitting_Idle_Loop") ?: ual1("Sitting_Enter")
            "bed_sleep", "sleep", "pull_quilt" ->
                ual2("LayToIdle", loop = false, holdAtStart = true) ?: ual1("Sitting_Idle_Loop")
            "get_up_bed" -> ual2("LayToIdle", loop = false) ?: ual1("Idle_Loop")
            "stand_up_seat", "step_out_tub" -> ual1("Sitting_Exit", loop = false) ?: ual1("Idle_Loop")
            "flush_toilet" -> ual2("Farm_Watering", loop = false) ?: ual1("PickUp_Table", loop = false)
            "pull_blanket" -> ual1("Interact", loop = false)
            "bath" -> ual1("Sitting_Idle_Loop") ?: ual1("Swim_Idle_Loop")

            // Kitchen & cozy home actions
            "cook", "stir_pot", "stir_pan", "prep_pot", "prep_chop" -> ual1("PickUp_Table", loop = true) ?: ual1("Idle_Loop")
            "wash" -> ual2("Farm_Watering", loop = true) ?: ual1("PickUp_Table", loop = true)
            "sip_tea", "tea", "eat_popcorn", "sip_eat_combo" -> ual2("Consume", loop = true) ?: ual1("Sitting_Idle_Loop")
            "warm_fire" -> ual2("Idle_FoldArms_Loop", loop = true) ?: ual1("Idle_Loop")
            "open_door", "wardrobe_open" -> ual1("PickUp_Table", loop = false) ?: ual1("Interact", loop = false)
            "tv_remote" -> ual2("Idle_TalkingPhone_Loop", loop = true) ?: ual1("Idle_Loop")

            // Farming, forestry & yard chores
            "water_crop", "water", "pour_water", "fill_corner_bowl" -> ual2("Farm_Watering", loop = true) ?: ual1("Interact")
            "well_crank", "well_pickup" -> ual1("Idle_Loop") ?: ual1("Interact", loop = true)
            "draw_water" -> ual1("PickUp_Table", loop = false) ?: ual1("Interact", loop = false)
            "plant_seed", "plant", "plant_tree" -> ual2("Farm_PlantSeed", loop = true) ?: ual1("Interact")
            "harvest", "gather" -> ual2("Farm_Harvest", loop = true) ?: ual1("PickUp_Table")
            "harvest_tree" -> ual2("Farm_Watering", loop = true) ?: ual1("PickUp_Table")
            "chop_wood", "chop_tree", "axe", "pickaxe" -> ual2("TreeChopping_Loop", loop = true) ?: ual1("Push_Loop")
            "chop_fallen_tree" -> ual2("TreeChopping_Loop", loop = true) ?: ual1("PickUp_Table", loop = true)
            "dig" -> ual2("TreeChopping_Loop", loop = true) ?: ual2("Farm_Harvest", loop = true)
            "shovel", "clear_snow", "snow_shovel" -> ual1("Idle_Loop") ?: ual2("Farm_Harvest", loop = true)
            "rake", "sweep", "clean_mess" -> ual1("PickUp_Table", loop = true) ?: ual1("Interact", loop = true)
            "load_logs" -> ual2("Farm_Harvest", loop = true) ?: ual1("PickUp_Table", loop = true)
            "woodshed_unload", "unload_logs" -> ual1("PickUp_Table", loop = true) ?: ual1("Interact", loop = true)

            // Animals, social & emotes
            "pet_horse" -> ual1("Idle_Loop") ?: ual1("Interact", loop = true)
            "pet_animal", "feed_animal", "milk_cow", "shear_sheep" -> ual1("Fixing_Kneeling", loop = true) ?: ual1("Interact")
            "study" -> ual2("Idle_TalkingPhone_Loop", loop = true) ?: ual1("Idle_Loop")
            "tend_prop", "inspect_prop", "interact" -> ual1("Interact", loop = false)
            "shiver" -> ual2("Idle_FoldArms_Loop", loop = true) ?: ual1("Idle_Loop")
            "wave", "greet", "kiss", "heart" -> ual2("Yes", loop = false) ?: ual1("Idle_Talking_Loop")
            "angry" -> ual2("Idle_No_Loop", loop = false) ?: ual1("Idle_Loop")
            "dance" -> ual1("Dance_Loop", loop = true)
            else -> ual1("Idle_Loop") ?: ual2("Idle_FoldArms_Loop")
        }
        return chosen
            ?: ual1Rig?.resolveClipByRole("idle")?.let { ClipBinding(it, ual1Rig, true) }
            ?: ual2Rig?.resolveClipByRole("idle")?.let { ClipBinding(it, ual2Rig, true) }
    }

    private fun ensureSrcOverlayScratch(srcCount: Int) {
        if (scratchModifiedSrcPose.size < srcCount) {
            scratchModifiedSrcPose = Array(srcCount) { Farm3DSkeleton.LocalBonePose() }
        }
        if (scratchSrcWorldRot.size < srcCount) {
            scratchSrcWorldRot = Array(srcCount) { Farm3DSkeleton.Quat.IDENTITY }
        }
    }

    private fun computeSrcWorldRotations(
        srcRest: Farm3DSkeleton.RigRestCache,
        pose: Array<Farm3DSkeleton.LocalBonePose>
    ) {
        val joints = srcRest.joints
        for (idx in srcRest.topologicalOrder) {
            val parent = joints[idx].parentIndex
            val lq = pose[idx].rotation.normalized()
            scratchSrcWorldRot[idx] = if (parent in joints.indices && parent != idx) {
                Farm3DSkeleton.quatMul(scratchSrcWorldRot[parent], lq).normalized()
            } else {
                lq
            }
        }
    }

    private fun quatFromTo(
        fx: Float, fy: Float, fz: Float,
        tx: Float, ty: Float, tz: Float
    ): Farm3DSkeleton.Quat {
        val fl = kotlin.math.sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-6f)
        val tl = kotlin.math.sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-6f)
        val ax = fx / fl; val ay = fy / fl; val az = fz / fl
        val bx = tx / tl; val by = ty / tl; val bz = tz / tl
        val dot = ax * bx + ay * by + az * bz
        if (dot > 0.9998f) return Farm3DSkeleton.Quat.IDENTITY
        if (dot < -0.9998f) {
            val ox = if (kotlin.math.abs(ay) < 0.9f) 0f else 1f
            val oy = if (kotlin.math.abs(ay) < 0.9f) 1f else 0f
            return Farm3DSkeleton.Quat.fromAxisAngle(ox, oy, 0f, PI.toFloat())
        }
        val cx = ay * bz - az * by
        val cy = az * bx - ax * bz
        val cz = ax * by - ay * bx
        return Farm3DSkeleton.Quat(cx, cy, cz, 1f + dot).normalized()
    }

    private fun rotateBoneInCharSpace(
        srcRest: Farm3DSkeleton.RigRestCache,
        pose: Array<Farm3DSkeleton.LocalBonePose>,
        boneName: String,
        charDelta: Farm3DSkeleton.Quat,
        weight: Float = 1f
    ) {
        val idx = srcRest.nameToIndex[boneName.lowercase()] ?: return
        val parent = srcRest.joints[idx].parentIndex
        val parentWorld = if (parent in srcRest.joints.indices && parent != idx) {
            scratchSrcWorldRot[parent]
        } else Farm3DSkeleton.Quat.IDENTITY
        val curLocal = pose[idx].rotation.normalized()
        val curWorld = Farm3DSkeleton.quatMul(parentWorld, curLocal).normalized()
        val targetWorld = Farm3DSkeleton.quatMul(charDelta, curWorld).normalized()
        val targetLocal = Farm3DSkeleton.quatMul(Farm3DSkeleton.quatInv(parentWorld), targetWorld).normalized()
        val outLocal = if (weight >= 0.999f) targetLocal else Farm3DSkeleton.slerp(curLocal, targetLocal, weight)
        pose[idx] = pose[idx].copy(rotation = outLocal)
        computeSrcWorldRotations(srcRest, pose)
    }

    private fun aimBoneFromRestInCharSpace(
        srcRest: Farm3DSkeleton.RigRestCache,
        pose: Array<Farm3DSkeleton.LocalBonePose>,
        boneName: String,
        restDirX: Float, restDirY: Float, restDirZ: Float,
        targetDirX: Float, targetDirY: Float, targetDirZ: Float,
        rollRad: Float = 0f,
        weight: Float = 1f
    ) {
        val idx = srcRest.nameToIndex[boneName.lowercase()] ?: return
        val parent = srcRest.joints[idx].parentIndex
        val parentWorld = if (parent in srcRest.joints.indices && parent != idx) {
            scratchSrcWorldRot[parent]
        } else Farm3DSkeleton.Quat.IDENTITY
        val qAlign = quatFromTo(restDirX, restDirY, restDirZ, targetDirX, targetDirY, targetDirZ)
        val qChar = if (kotlin.math.abs(rollRad) > 1e-4f) {
            Farm3DSkeleton.quatMul(Farm3DSkeleton.Quat.fromAxisAngle(targetDirX, targetDirY, targetDirZ, rollRad), qAlign).normalized()
        } else qAlign
        val targetWorld = Farm3DSkeleton.quatMul(qChar, srcRest.restWorldRotations[idx]).normalized()
        val targetLocal = Farm3DSkeleton.quatMul(Farm3DSkeleton.quatInv(parentWorld), targetWorld).normalized()
        val curLocal = pose[idx].rotation.normalized()
        val outLocal = if (weight >= 0.999f) targetLocal else Farm3DSkeleton.slerp(curLocal, targetLocal, weight)
        pose[idx] = pose[idx].copy(rotation = outLocal)
        computeSrcWorldRotations(srcRest, pose)
    }

    private fun applyActionPoseOverlay(
        srcRig: PreparedGltfRig,
        rawPose: Array<Farm3DSkeleton.LocalBonePose>,
        action: String,
        phaseSec: Float,
        overlayDoorReach01: Float,
        wellReach01: Float? = null
    ): Array<Farm3DSkeleton.LocalBonePose> {
        val key = action.lowercase().trim()
        val doorWeight = if (overlayDoorReach01 in 0.001f..0.999f) {
            sin(overlayDoorReach01 * PI.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val needsOverlay = doorWeight > 0.001f || key in setOf(
            "push_wheelbarrow", "hold_wheelbarrow",
            "walk_carry_bucket", "idle_carry_bucket", "carry_water",
            "well_crank", "well_pickup",
            "stair_climb_up", "stair_climb_down", "climb_stair",
            "harvest_tree", "chop_wood", "chop_tree", "chop_fallen_tree", "axe", "dig",
            "shovel", "clear_snow", "snow_shovel",
            "prep_chop", "stir_pot", "stir_pan", "cook", "prep_pot",
            "pet_horse", "ride_horse", "pour_water",
            "wash", "rake", "sweep", "clean_mess",
            "woodshed_unload", "unload_logs", "load_logs",
            "flush_toilet", "open_door", "wardrobe_open",
            "bath", "sleep", "bed_sleep", "pull_quilt"
        )
        if (!needsOverlay) return rawPose

        val srcCount = minOf(srcRig.joints.size, rawPose.size)
        ensureSrcOverlayScratch(srcCount)
        for (i in 0 until srcCount) scratchModifiedSrcPose[i] = rawPose[i]
        val pose = scratchModifiedSrcPose
        val rest = getOrBuildRestCache(srcRig)
        computeSrcWorldRotations(rest, pose)

        fun rotBone(name: String, ax: Float, ay: Float, az: Float, rad: Float, w: Float = 1f) {
            rotateBoneInCharSpace(rest, pose, name, Farm3DSkeleton.Quat.fromAxisAngle(ax, ay, az, rad), w)
        }
        fun aimRight(name: String, tx: Float, ty: Float, tz: Float, roll: Float = 0f, w: Float = 1f) {
            aimBoneFromRestInCharSpace(rest, pose, name, -1f, 0f, 0f, tx, ty, tz, roll, w)
        }
        fun aimLeft(name: String, tx: Float, ty: Float, tz: Float, roll: Float = 0f, w: Float = 1f) {
            aimBoneFromRestInCharSpace(rest, pose, name, 1f, 0f, 0f, tx, ty, tz, roll, w)
        }

        when (key) {
            "push_wheelbarrow", "hold_wheelbarrow" -> {
                val bob = if (key == "push_wheelbarrow") 0.025f * sin(phaseSec * 7.5f) else 0f
                rotBone("spine_01", 1f, 0f, 0f, 0.05f)
                rotBone("spine_02", 1f, 0f, 0f, 0.04f)
                rotBone("Head", 1f, 0f, 0f, -0.05f)
                aimRight("upperarm_r", -0.18f, -0.78f + bob, 0.60f)
                aimRight("lowerarm_r", -0.06f, -0.28f + bob * 0.5f, 0.96f)
                aimLeft("upperarm_l", 0.18f, -0.78f + bob, 0.60f)
                aimLeft("lowerarm_l", 0.06f, -0.28f + bob * 0.5f, 0.96f)
            }
            "well_crank" -> {
                val stroke = sin(phaseSec * 6.0f)
                rotBone("spine_01", 1f, 0f, 0f, 0.12f)
                rotBone("Head", 1f, 0f, 0f, 0.10f)
                aimRight("upperarm_r", -0.18f, -0.54f + 0.25f * stroke, 0.82f)
                aimRight("lowerarm_r", 0.06f, 0.12f - 0.30f * stroke, 0.96f)
                aimLeft("upperarm_l", 0.18f, -0.68f, 0.72f)
                aimLeft("lowerarm_l", -0.06f, -0.15f, 0.96f)
            }
            "well_pickup" -> {
                val reach = wellReach01 ?: WellDrawTimeline.frameAt(WellDrawTimeline.REACH_START_MS + (phaseSec * 1000f).toLong()).reach01
                rotBone("spine_01", 1f, 0f, 0f, 0.15f * reach)
                rotBone("Head", 1f, 0f, 0f, 0.12f * reach)
                aimRight("upperarm_r", -0.24f, -0.96f + 0.55f * reach, 0.10f + 0.79f * reach)
                aimRight("lowerarm_r", -0.12f + 0.18f * reach, -0.94f + 1.05f * reach, 0.28f + 0.68f * reach)
            }
            "walk_carry_bucket", "idle_carry_bucket", "carry_water" -> {
                // Natural relaxed side-hang grip at hip height — upright torso, NO lantern raise, NO backward lean
                val sway = if (key == "walk_carry_bucket") 0.03f * sin(phaseSec * 5.6f) else 0f
                aimRight("upperarm_r", -0.24f, -0.96f, 0.10f + sway)
                aimRight("lowerarm_r", -0.12f, -0.94f, 0.28f + sway * 0.5f)
            }
            "pour_water" -> {
                val tilt = 0.5f - 0.5f * cos(phaseSec * 4.4f)
                rotBone("spine_01", 1f, 0f, 0f, 0.10f)
                rotBone("Head", 1f, 0f, 0f, 0.14f)
                aimRight("upperarm_r", -0.18f, -0.58f + 0.12f * tilt, 0.78f)
                aimRight("lowerarm_r", 0.06f, -0.08f + 0.16f * tilt, 0.98f)
            }
            "prep_chop" -> {
                // Crisp vertical knife strokes directly over the counter cutting board
                val chop = 0.5f - 0.5f * cos(phaseSec * 12.0f)
                rotBone("spine_01", 1f, 0f, 0f, 0.08f)
                rotBone("Head", 1f, 0f, 0f, 0.18f)
                aimRight("upperarm_r", -0.20f, -0.68f + 0.10f * chop, 0.70f)
                aimRight("lowerarm_r", 0.12f, -0.24f + 0.36f * chop, 0.94f)
                // Left hand gently steadies food on the board beside the knife
                aimLeft("upperarm_l", 0.20f, -0.70f, 0.68f)
                aimLeft("lowerarm_l", -0.22f, -0.20f, 0.94f)
            }
            "stir_pot", "cook", "prep_pot" -> {
                // Circular ladle motion centered right inside the lifted-lid pot on the stove
                val sx = 0.16f * sin(phaseSec * 5.2f)
                val sz = 0.12f * cos(phaseSec * 5.2f)
                rotBone("spine_01", 1f, 0f, 0f, 0.07f)
                rotBone("Head", 1f, 0f, 0f, 0.14f)
                aimRight("upperarm_r", -0.18f + sx * 0.4f, -0.62f, 0.76f + sz * 0.3f)
                aimRight("lowerarm_r", 0.18f + sx, -0.10f, 0.94f + sz)
                aimLeft("upperarm_l", 0.22f, -0.76f, 0.60f)
                aimLeft("lowerarm_l", -0.20f, -0.18f, 0.95f)
            }
            "stir_pan" -> {
                // Wider flat sauté motion over a frying pan on the stove burner
                val sweep = sin(phaseSec * 6.4f)
                rotBone("spine_01", 1f, 0f, 0f, 0.06f)
                rotBone("Head", 1f, 0f, 0f, 0.13f)
                aimRight("upperarm_r", -0.20f + 0.10f * sweep, -0.64f, 0.74f)
                aimRight("lowerarm_r", 0.16f + 0.22f * sweep, -0.18f, 0.94f)
            }
            "pet_horse" -> {
                // Standing upright reaching smoothly up to horse chest/shoulder height (NO kneeling!)
                val stroke = sin(phaseSec * 3.8f)
                rotBone("spine_01", 1f, 0f, 0f, 0.05f)
                rotBone("Head", 1f, 0f, 0f, -0.06f)
                aimRight("upperarm_r", -0.16f, -0.18f + 0.08f * stroke, 0.96f)
                aimRight("lowerarm_r", 0.06f, 0.18f + 0.16f * stroke, 0.98f)
            }
            "ride_horse" -> {
                // Upright balanced rider posture holding reins comfortably
                rotBone("spine_01", 1f, 0f, 0f, 0.04f)
                rotBone("spine_02", 1f, 0f, 0f, 0.02f)
                aimRight("upperarm_r", -0.20f, -0.70f, 0.68f)
                aimRight("lowerarm_r", 0.14f, -0.08f, 0.98f)
                aimLeft("upperarm_l", 0.20f, -0.70f, 0.68f)
                aimLeft("lowerarm_l", -0.14f, -0.08f, 0.98f)
            }
            "shovel", "clear_snow", "snow_shovel" -> {
                // Distinct scoop forward -> lift snow -> toss aside cycle
                val cycle = (phaseSec * 0.72f) % 1.0f
                val scoop = when {
                    cycle < 0.35f -> cycle / 0.35f // bend & push blade into snow
                    cycle < 0.70f -> 1f - (cycle - 0.35f) / 0.35f * 0.8f // lift load
                    else -> 0.2f * (1f - (cycle - 0.70f) / 0.30f) // return
                }
                val tossYaw = if (cycle in 0.45f..0.85f) 0.42f * sin(((cycle - 0.45f) / 0.40f) * PI.toFloat()) else 0f
                rotBone("spine_01", 1f, 0f, 0f, 0.22f * scoop)
                rotBone("spine_02", 0f, 1f, 0f, tossYaw)
                rotBone("Head", 1f, 0f, 0f, 0.14f * scoop)
                aimRight("upperarm_r", -0.18f + tossYaw * 0.3f, -0.76f + 0.16f * (1f - scoop), 0.62f + 0.18f * scoop)
                aimRight("lowerarm_r", 0.14f + tossYaw * 0.4f, -0.26f + 0.22f * (1f - scoop), 0.94f)
                aimLeft("upperarm_l", 0.22f + tossYaw * 0.3f, -0.82f + 0.18f * scoop, 0.56f)
                aimLeft("lowerarm_l", -0.18f + tossYaw * 0.3f, -0.34f + 0.20f * (1f - scoop), 0.90f)
            }
            "stair_climb_up", "climb_stair" -> {
                rotBone("spine_01", 1f, 0f, 0f, 0.06f)
                rotBone("spine_02", 1f, 0f, 0f, 0.05f)
                rotBone("Head", 1f, 0f, 0f, -0.07f)
            }
            "stair_climb_down" -> {
                rotBone("spine_01", 1f, 0f, 0f, -0.04f)
                rotBone("Head", 1f, 0f, 0f, 0.08f)
            }
            "harvest_tree" -> {
                val shakeX = 0.22f * sin(phaseSec * 13.5f)
                val shakeY = 0.14f * cos(phaseSec * 13.5f)
                rotBone("spine_02", 0f, 0f, 1f, 0.06f * sin(phaseSec * 13.5f))
                rotBone("Head", 1f, 0f, 0f, -0.26f)
                aimRight("upperarm_r", -0.20f, 0.44f + shakeY * 0.5f, 0.87f)
                aimRight("lowerarm_r", 0.08f + shakeX, 0.72f + shakeY, 0.68f)
                aimLeft("upperarm_l", 0.20f, 0.44f - shakeY * 0.5f, 0.87f)
                aimLeft("lowerarm_l", -0.08f + shakeX, 0.72f - shakeY, 0.68f)
            }
            "chop_wood", "chop_tree", "axe", "pickaxe" -> {
                // Soften overhead wind-up so axe swings cleanly toward trunk height instead of high behind the head
                rotBone("upperarm_r", 1f, 0f, 0f, 0.54f)
                rotBone("upperarm_r", 0f, 0f, 1f, 0.34f)
                rotBone("lowerarm_r", 1f, 0f, 0f, 0.28f)
            }
            "chop_fallen_tree" -> {
                // Vertical overhead downward chop onto a fallen tree trunk resting on the ground
                val cyc = (phaseSec * 1.15f) % 1.0f
                val down = when {
                    cyc < 0.42f -> -(cyc / 0.42f) // wind-up high overhead
                    cyc < 0.60f -> -1f + ((cyc - 0.42f) / 0.18f) * 2.15f // crisp vertical slam down
                    else -> 1.15f * (1f - (cyc - 0.60f) / 0.40f) // brief recoil back to stance
                }
                val strike01 = down.coerceIn(0f, 1f)
                val lift01 = (-down).coerceIn(0f, 1f)
                rotBone("spine_01", 1f, 0f, 0f, 0.22f + strike01 * 0.22f - lift01 * 0.10f)
                rotBone("spine_02", 1f, 0f, 0f, 0.20f + strike01 * 0.18f - lift01 * 0.08f)
                rotBone("Head", 1f, 0f, 0f, 0.26f + strike01 * 0.14f)
                val armY = (0.94f * lift01 - 0.72f * strike01).coerceIn(-0.88f, 0.96f)
                val armZ = (0.34f + (1f - kotlin.math.abs(armY)) * 0.56f).coerceIn(0.28f, 0.94f)
                aimRight("upperarm_r", -0.06f, armY, armZ)
                aimRight("lowerarm_r", 0.04f, (armY - 0.16f).coerceIn(-0.92f, 0.95f), armZ)
                aimLeft("upperarm_l", 0.08f, armY * 0.92f, armZ)
                aimLeft("lowerarm_l", -0.05f, (armY - 0.14f).coerceIn(-0.90f, 0.94f), armZ)
            }
            "dig" -> {
                rotBone("spine_01", 1f, 0f, 0f, 0.16f)
                rotBone("spine_02", 1f, 0f, 0f, 0.16f)
                rotBone("Head", 1f, 0f, 0f, 0.14f)
                rotBone("upperarm_r", 1f, 0f, 0f, 0.48f)
                rotBone("upperarm_r", 0f, 0f, 1f, 0.28f)
                rotBone("lowerarm_r", 1f, 0f, 0f, 0.24f)
            }
            "wash" -> {
                val rub = 0.10f * sin(phaseSec * 10.5f)
                val upDown = 0.05f * cos(phaseSec * 10.5f)
                rotBone("spine_01", 1f, 0f, 0f, 0.10f)
                rotBone("spine_02", 1f, 0f, 0f, 0.10f)
                rotBone("Head", 1f, 0f, 0f, 0.14f)
                aimRight("upperarm_r", -0.22f, -0.74f, 0.63f)
                aimRight("lowerarm_r", 0.56f, -0.06f + upDown, 0.82f + rub * 0.5f)
                aimLeft("upperarm_l", 0.22f, -0.74f, 0.63f)
                aimLeft("lowerarm_l", -0.56f, -0.06f - upDown, 0.82f - rub * 0.5f)
            }
            "rake" -> {
                val stroke = sin(phaseSec * 5.8f)
                rotBone("spine_01", 1f, 0f, 0f, 0.12f + 0.05f * stroke)
                rotBone("spine_02", 1f, 0f, 0f, 0.10f)
                rotBone("Head", 1f, 0f, 0f, 0.12f)
                aimRight("upperarm_r", -0.18f, -0.76f + 0.14f * stroke, 0.60f + 0.18f * stroke)
                aimRight("lowerarm_r", 0.18f, -0.32f + 0.12f * stroke, 0.93f)
                aimLeft("upperarm_l", 0.22f, -0.82f + 0.12f * stroke, 0.54f + 0.16f * stroke)
                aimLeft("lowerarm_l", -0.22f, -0.46f + 0.10f * stroke, 0.86f)
            }
            "sweep", "clean_mess" -> {
                val sw = sin(phaseSec * 6.4f)
                rotBone("spine_01", 1f, 0f, 0f, 0.08f)
                rotBone("spine_02", 0f, 1f, 0f, 0.20f * sw)
                rotBone("Head", 1f, 0f, 0f, 0.10f)
                aimRight("upperarm_r", -0.18f + 0.18f * sw, -0.78f, 0.60f)
                aimRight("lowerarm_r", 0.16f + 0.36f * sw, -0.24f, 0.94f)
                aimLeft("upperarm_l", 0.22f + 0.16f * sw, -0.80f, 0.56f)
                aimLeft("lowerarm_l", -0.22f + 0.36f * sw, -0.36f, 0.88f)
            }
            "load_logs" -> {
                val lift = 0.5f - 0.5f * cos(phaseSec * 4.5f)
                rotBone("upperarm_r", 0f, 1f, 0f, 0.22f + 0.25f * lift)
                rotBone("upperarm_l", 0f, 1f, 0f, -0.22f - 0.25f * lift)
            }
            "woodshed_unload", "unload_logs" -> {
                val lift = 0.5f - 0.5f * cos(phaseSec * 6.0f)
                rotBone("spine_01", 1f, 0f, 0f, 0.08f - 0.06f * lift)
                rotBone("spine_02", 1f, 0f, 0f, 0.06f - 0.04f * lift)
                aimRight("upperarm_r", -0.16f, -0.68f + 0.36f * lift, 0.72f)
                aimRight("lowerarm_r", 0.24f, -0.05f + 0.42f * lift, 0.90f)
                aimLeft("upperarm_l", 0.16f, -0.68f + 0.36f * lift, 0.72f)
                aimLeft("lowerarm_l", -0.24f, -0.05f + 0.42f * lift, 0.90f)
            }
            "flush_toilet" -> {
                val press = 0.5f - 0.5f * cos(phaseSec * 7.5f)
                rotBone("spine_01", 1f, 0f, 0f, 0.08f)
                rotBone("Head", 1f, 0f, 0f, 0.10f)
                aimRight("upperarm_r", -0.14f, -0.44f, 0.88f)
                aimRight("lowerarm_r", 0.12f, 0.18f - 0.12f * press, 0.97f)
            }
            "open_door", "wardrobe_open" -> {
                val reach = 0.5f - 0.5f * cos(phaseSec * 6.0f)
                aimRight("upperarm_r", -0.16f, -0.50f + 0.16f * reach, 0.85f)
                aimRight("lowerarm_r", 0.06f, 0.14f + 0.12f * reach, 0.98f)
            }
            "bath" -> {
                val sway = 0.03f * sin(phaseSec * 1.8f)
                rotBone("spine_01", 1f, 0f, 0f, -0.20f)
                rotBone("spine_02", 1f, 0f, 0f, -0.14f + sway)
                rotBone("Head", 1f, 0f, 0f, 0.12f)
                aimRight("upperarm_r", -0.28f, -0.82f, 0.50f)
                aimRight("lowerarm_r", 0.05f, -0.35f, 0.93f)
                aimLeft("upperarm_l", 0.28f, -0.82f, 0.50f)
                aimLeft("lowerarm_l", -0.05f, -0.35f, 0.93f)
            }
            "sleep", "bed_sleep", "pull_quilt" -> {
                // Keep elbows tucked gently inside sleeping berth so quilt cleanly drapes over shoulders
                rotBone("upperarm_r", 0f, 1f, 0f, -0.26f)
                rotBone("upperarm_l", 0f, 1f, 0f, 0.26f)
            }
        }

        if (doorWeight > 0.001f) {
            aimRight("upperarm_r", -0.16f, -0.48f, 0.86f, w = doorWeight)
            aimRight("lowerarm_r", 0.06f, 0.16f, 0.98f, w = doorWeight)
        }
        return pose
    }

    /**
     * Advances the actor's persistent animation player across BOTH `ual1_standard` and
     * `ual2_standard` and returns the active `(sourceRig, sourceLocalPose)` pair.
     */
    private fun stepAvatarAnimation(
        actorId: String,
        action: String,
        dtSec: Float,
        playbackRate: Float,
        fallbackRig: PreparedGltfRig,
        assets: AssetManager?,
        onAssetLoaded: (() -> Unit)?,
        overlayDoorReach01: Float = 0f,
        wellReach01: Float? = null
    ): Pair<PreparedGltfRig, Array<Farm3DSkeleton.LocalBonePose>> {
        val ual1Asset = resolveAsset("ual1_standard", assets, onAssetLoaded)?.also {
            retainedUal1Asset = it
            gltfCache.pin("ual1_standard")
        } ?: retainedUal1Asset
        val ual2Asset = resolveAsset("ual2_standard", assets, onAssetLoaded)?.also {
            retainedUal2Asset = it
            gltfCache.pin("ual2_standard")
        } ?: retainedUal2Asset
        val ual1Rig = ual1Asset?.rig
        val ual2Rig = ual2Asset?.rig
        val binding = resolveAvatarClipBinding(action, ual1Rig, ual2Rig)

        if (binding == null) {
            val rest = Array(fallbackRig.joints.size) { i -> fallbackRig.joints[i].restPose }
            return fallbackRig to rest
        }

        val targetRig = binding.sourceRig
        val existingPlayer = actorPlayers[actorId]
        val player = if (existingPlayer != null && existingPlayer.rig === targetRig) {
            existingPlayer
        } else {
            actorLastClipName.remove(actorId)
            Farm3DSkinning.AnimationPlayer(targetRig).also { actorPlayers[actorId] = it }
        }

        val prevAction = actorLastAction[actorId]
        val prevClip = actorLastClipName[actorId]
        if (prevAction != action || prevClip != binding.clip.name || player.holdAtStart != binding.holdAtStart) {
            actorLastAction[actorId] = action
            actorLastClipName[actorId] = binding.clip.name
            actorPhaseSec[actorId] = 0f
            val fadeSec = if (existingPlayer != null && existingPlayer.rig === targetRig) 0.16f else 0f
            player.crossfadeTo(binding.clip, fadeSec = fadeSec, loop = binding.loop, holdAtStart = binding.holdAtStart)
        }

        val scaledDt = dtSec * playbackRate.coerceAtLeast(0.1f)
        val phaseSec = (actorPhaseSec[actorId] ?: 0f) + scaledDt
        actorPhaseSec[actorId] = phaseSec
        player.step(scaledDt)
        val rawPose = player.evaluateLocalPose()
        val finalPose = applyActionPoseOverlay(targetRig, rawPose, action, phaseSec, overlayDoorReach01, wellReach01)
        return targetRig to finalPose
    }

    /**
     * Computes retargeted skin matrices for [targetRig] from [sourceRig] + [sourcePose].
     * Strictly preserves [targetRig]'s authored bone lengths, scales, and `rest * IBM == identity`.
     */
    private fun computeRetargetedSkinMatrices(
        sourceRig: PreparedGltfRig,
        sourcePose: Array<Farm3DSkeleton.LocalBonePose>,
        targetRig: PreparedGltfRig
    ): Int {
        val jointCount = targetRig.joints.size
        if (jointCount <= 0) return 0
        ensureMatrixScratch(jointCount)
        if (sourceRig === targetRig && sourcePose.size == jointCount) {
            Farm3DSkeleton.computeSkinMatrices(targetRig.joints, sourcePose, scratchWorldMats, scratchSkinMats)
        } else {
            val srcRest = getOrBuildRestCache(sourceRig)
            val tgtRest = getOrBuildRestCache(targetRig)
            Farm3DSkeleton.retargetPose(srcRest, sourcePose, tgtRest, scratchRetargetedPose)
            Farm3DSkeleton.computeSkinMatrices(targetRig.joints, scratchRetargetedPose, scratchWorldMats, scratchSkinMats)
        }
        return jointCount
    }

    /**
     * Marks joints on the underlying base body mesh whose triangles are completely covered by
     * rendered outfit meshes, while preserving head, neck, eyes, eyebrows, and any bare hands
     * (e.g. `male_peasant` has sleeves without gloves).
     */
    internal fun buildOccludedJointMask(
        bodyRig: PreparedGltfRig,
        renderedOutfits: List<PreparedGltfAsset>
    ): BooleanArray? {
        var coverTorso = false
        var coverLegs = false
        var coverFeet = false
        var coverUpperArms = false
        var coverForearms = false
        var coverHands = false
        for (outfit in renderedOutfits) {
            if (outfit.rig == null) continue
            val id = outfit.modelId
            when {
                id == "female_peasant" || id == "female_ranger" || id == "male_ranger" -> {
                    coverTorso = true; coverLegs = true; coverFeet = true
                    coverUpperArms = true; coverForearms = true; coverHands = true
                }
                id == "male_peasant" -> {
                    // male_peasant_arms.glb ends mid-bicep (x <= 0.523m) with bare forearms & hands
                    coverTorso = true; coverLegs = true; coverFeet = true; coverUpperArms = true
                }
                id.endsWith("_body") -> coverTorso = true
                id.endsWith("_legs") -> coverLegs = true
                id.endsWith("_feet") || id.endsWith("_feet_boots") -> coverFeet = true
                id.endsWith("_arms") -> {
                    coverUpperArms = true
                    if (!id.startsWith("male_peasant")) {
                        coverForearms = true
                        coverHands = true
                    }
                }
            }
        }
        if (!coverTorso && !coverLegs && !coverFeet && !coverUpperArms && !coverForearms && !coverHands) return null

        val mask = BooleanArray(bodyRig.joints.size)
        fun mark(vararg names: String) {
            for (n in names) {
                val idx = bodyRig.jointNameToIndex[n.lowercase()]
                if (idx != null && idx in mask.indices) mask[idx] = true
            }
        }
        if (coverTorso) mark("pelvis", "spine_01", "spine_02", "spine_03", "clavicle_l", "clavicle_r")
        if (coverLegs) mark("pelvis", "thigh_l", "thigh_r", "calf_l", "calf_r")
        if (coverFeet) mark("foot_l", "foot_r", "ball_l", "ball_r", "ball_leaf_l", "ball_leaf_r")
        if (coverUpperArms) mark("upperarm_l", "upperarm_r")
        if (coverForearms) mark("lowerarm_l", "lowerarm_r")
        if (coverHands) {
            mark(
                "hand_l", "hand_r",
                "thumb_01_l", "thumb_02_l", "thumb_03_l", "thumb_04_leaf_l",
                "thumb_01_r", "thumb_02_r", "thumb_03_r", "thumb_04_leaf_r",
                "index_01_l", "index_02_l", "index_03_l", "index_04_leaf_l",
                "index_01_r", "index_02_r", "index_03_r", "index_04_leaf_r",
                "middle_01_l", "middle_02_l", "middle_03_l", "middle_04_leaf_l",
                "middle_01_r", "middle_02_r", "middle_03_r", "middle_04_leaf_r",
                "ring_01_l", "ring_02_l", "ring_03_l", "ring_04_leaf_l",
                "ring_01_r", "ring_02_r", "ring_03_r", "ring_04_leaf_r",
                "pinky_01_l", "pinky_02_l", "pinky_03_l", "pinky_04_leaf_l",
                "pinky_01_r", "pinky_02_r", "pinky_03_r", "pinky_04_leaf_r"
            )
        }
        return mask
    }

    private fun dominantJointIndex(skinned: Farm3DSkinning.SkinnedVertexData, vertexIndex: Int): Int {
        val jBase = vertexIndex * 4
        var bestJ = skinned.joints4[jBase]
        var bestW = skinned.weights4[jBase]
        for (k in 1 until 4) {
            val w = skinned.weights4[jBase + k]
            if (w > bestW) {
                bestW = w
                bestJ = skinned.joints4[jBase + k]
            }
        }
        return bestJ
    }

    private fun buildWorldBoneMatrix(
        boneWorldMat: FloatArray,
        socketWorldPos: Vec3,
        yawDeg: Float
    ): FloatArray {
        var c0x = boneWorldMat[0]; var c0y = boneWorldMat[1]; var c0z = boneWorldMat[2]
        val l0 = kotlin.math.sqrt(c0x * c0x + c0y * c0y + c0z * c0z).coerceAtLeast(1e-5f)
        c0x /= l0; c0y /= l0; c0z /= l0

        var c1x = boneWorldMat[4]; var c1y = boneWorldMat[5]; var c1z = boneWorldMat[6]
        val dot01 = c0x * c1x + c0y * c1y + c0z * c1z
        c1x -= dot01 * c0x; c1y -= dot01 * c0y; c1z -= dot01 * c0z
        val l1 = kotlin.math.sqrt(c1x * c1x + c1y * c1y + c1z * c1z).coerceAtLeast(1e-5f)
        c1x /= l1; c1y /= l1; c1z /= l1

        val c2x = c0y * c1z - c0z * c1y
        val c2y = c0z * c1x - c0x * c1z
        val c2z = c0x * c1y - c0y * c1x

        val rad = yawDeg * (PI.toFloat() / 180f)
        val cosR = cos(rad)
        val sinR = sin(rad)
        return floatArrayOf(
            c0x * cosR + c0z * sinR, c0y, -c0x * sinR + c0z * cosR, 0f,
            c1x * cosR + c1z * sinR, c1y, -c1x * sinR + c1z * cosR, 0f,
            c2x * cosR + c2z * sinR, c2y, -c2x * sinR + c2z * cosR, 0f,
            socketWorldPos.x, socketWorldPos.y, socketWorldPos.z, 1f
        )
    }

    /**
     * Skins all primitives of [asset] using the currently computed `scratchSkinMats` and appends
     * textured 15-float [SkinnedDrawPrimitive] items into [outDraws].
     */
    private fun emitTexturedPart(
        actorId: String,
        asset: PreparedGltfAsset,
        wx: Float,
        wy: Float,
        wz: Float,
        yawDeg: Float,
        scale: Float,
        tint: Rgba,
        outDraws: MutableList<SkinnedDrawPrimitive>,
        sizeMorphWeight: Float = 0f,
        occludedJoints: BooleanArray? = null,
        closeEyes: Boolean = false,
        sanitizeBathSkin: Boolean = false
    ): Boolean {
        var emitted = false
        for ((primIdx, prim) in asset.primitives.withIndex()) {
            val skinned = prim.skinnedData ?: continue
            val vCount = skinned.vertexCount
            if (vCount <= 0) continue
            val neededPos = vCount * 3
            ensureScratch(neededPos)
            Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm, sizeMorphWeight)

            val needed15 = vCount * PreparedGltfPrimitive.FLOATS_PER_VERTEX
            val dst = acquireVerts15Pool("$actorId:${asset.modelId}:$primIdx", needed15)
            val srcStatic = prim.vertices15
            val matLower = prim.material.name.lowercase()
            val isEyeMesh = matLower.contains("eye")
            val applyClosedLids = closeEyes && isEyeMesh
            var eyeCenterY = 0f
            if (applyClosedLids) {
                var sumY = 0f
                for (v in 0 until vCount) sumY += scratchPos[v * 3 + 1]
                eyeCenterY = sumY / vCount
            }
            val outVertexCount: Int
            if (occludedJoints == null || isEyeMesh || matLower.contains("hair")) {
                var p = 0
                var d = 0
                for (v in 0 until vCount) {
                    dst[d] = scratchPos[p]
                    dst[d + 1] = scratchPos[p + 1]
                    dst[d + 2] = scratchPos[p + 2]
                    dst[d + 3] = scratchNorm[p]
                    dst[d + 4] = scratchNorm[p + 1]
                    dst[d + 5] = scratchNorm[p + 2]
                    if (applyClosedLids) {
                        val dy = scratchPos[v * 3 + 1] - eyeCenterY
                        val onLashCrease = dy in -0.0055f..-0.0012f
                        dst[d + 6] = if (onLashCrease) 0.22f else 0.88f
                        dst[d + 7] = if (onLashCrease) 0.14f else 0.96f
                        dst[d + 8] = if (onLashCrease) 0.10f else 0.82f
                        dst[d + 9] = srcStatic[d + 9]
                        dst[d + 10] = srcStatic[d + 10]
                        dst[d + 11] = 0.05f
                        dst[d + 12] = Farm3DMaterial.SKIN
                        // Sample solid flesh-peach corner of T_Eye_Brown so bright sclera & iris disappear
                        dst[d + 13] = 0.02f
                        dst[d + 14] = 0.02f
                    } else {
                        dst[d + 6] = srcStatic[d + 6]
                        dst[d + 7] = srcStatic[d + 7]
                        dst[d + 8] = srcStatic[d + 8]
                        dst[d + 9] = srcStatic[d + 9]
                        dst[d + 10] = srcStatic[d + 10]
                        dst[d + 11] = srcStatic[d + 11]
                        dst[d + 12] = srcStatic[d + 12]
                        dst[d + 13] = srcStatic[d + 13]
                        dst[d + 14] = srcStatic[d + 14]
                    }
                    p += 3
                    d += PreparedGltfPrimitive.FLOATS_PER_VERTEX
                }
                outVertexCount = vCount
            } else {
                val occ = occludedJoints
                var d = 0
                var kept = 0
                var v = 0
                while (v + 2 < vCount) {
                    val j0 = dominantJointIndex(skinned, v)
                    val j1 = dominantJointIndex(skinned, v + 1)
                    val j2 = dominantJointIndex(skinned, v + 2)
                    val skipTri = (j0 in occ.indices && occ[j0]) &&
                        (j1 in occ.indices && occ[j1]) &&
                        (j2 in occ.indices && occ[j2])
                    if (!skipTri) {
                        for (k in 0..2) {
                            val vi = v + k
                            val p = vi * 3
                            val s = vi * PreparedGltfPrimitive.FLOATS_PER_VERTEX
                            dst[d] = scratchPos[p]
                            dst[d + 1] = scratchPos[p + 1]
                            dst[d + 2] = scratchPos[p + 2]
                            dst[d + 3] = scratchNorm[p]
                            dst[d + 4] = scratchNorm[p + 1]
                            dst[d + 5] = scratchNorm[p + 2]
                            dst[d + 6] = srcStatic[s + 6]
                            dst[d + 7] = srcStatic[s + 7]
                            dst[d + 8] = srcStatic[s + 8]
                            dst[d + 9] = srcStatic[s + 9]
                            dst[d + 10] = srcStatic[s + 10]
                            dst[d + 11] = srcStatic[s + 11]
                            dst[d + 12] = srcStatic[s + 12]
                            dst[d + 13] = srcStatic[s + 13]
                            dst[d + 14] = srcStatic[s + 14]
                            d += PreparedGltfPrimitive.FLOATS_PER_VERTEX
                        }
                        kept += 3
                    }
                    v += 3
                }
                outVertexCount = kept
            }
            if (outVertexCount <= 0) continue

            outDraws.add(
                SkinnedDrawPrimitive(
                    sourceAsset = asset,
                    vertices15 = dst,
                    vertexCount = outVertexCount,
                    material = prim.material,
                    wx = wx,
                    wy = wy,
                    wz = wz,
                    yawDeg = yawDeg,
                    scale = scale,
                    tint = tint,
                    sanitizeBathSkin = sanitizeBathSkin && matLower.contains("superhero")
                )
            )
            emitted = true
        }
        return emitted
    }

    /**
     * Primary G5/G6/G7 textured avatar path for `Farm3DRenderer`.
     * Emits body (with outfit-covered torso/limb triangles occluded) + hair + accessories + outfit
     * into [outDraws] for rendering through `modelLitProgram` with embedded JPEG textures.
     *
     * Returns `true` if the skeletal body rendered (zero flickering back to old model!).
     */
    fun buildTexturedAvatarDraws(
        actorId: String,
        wx: Float,
        wy: Float,
        wz: Float,
        yawDeg: Float,
        appearance: Farm3DActorCatalog.CharacterAppearance,
        action: String,
        dtSec: Float,
        scale: Float = 1.0f,
        playbackRate: Float = 1.0f,
        overlayDoorReach01: Float = 0f,
        wellReach01: Float? = null,
        assets: AssetManager? = null,
        onAssetLoaded: (() -> Unit)? = null,
        onHandSocketResolved: ((Vec3) -> Unit)? = null,
        onSocketsResolved: ((ResolvedActorSockets) -> Unit)? = null,
        outDraws: MutableList<SkinnedDrawPrimitive>
    ): Boolean {
        val bodyAsset = resolveAsset(appearance.bodyModelId, assets, onAssetLoaded)?.also {
            actorLastBodyAsset[actorId] = it
            gltfCache.pin(appearance.bodyModelId)
        } ?: actorLastBodyAsset[actorId] ?: return false
        val bodyRig = bodyAsset.rig ?: return false

        // Resolve modular outfit parts progressively before emitting body so occluded under-body triangles can be culled
        val requestedParts = appearance.outfitPartModelIds
        val partRetained = actorLastOutfitPartMap.getOrPut(actorId) { HashMap() }
        val resolvedModularParts = ArrayList<PreparedGltfAsset>(requestedParts.size)
        if (requestedParts.isNotEmpty()) {
            partRetained.keys.retainAll(requestedParts.toSet())
            for (partId in requestedParts) {
                val partAsset = resolveAsset(partId, assets, onAssetLoaded)?.also {
                    partRetained[partId] = it
                    gltfCache.pin(partId)
                } ?: partRetained[partId]
                if (partAsset?.rig != null) resolvedModularParts.add(partAsset)
            }
        } else {
            partRetained.clear()
        }

        val hasCoreModularPart = resolvedModularParts.any {
            val id = it.modelId
            id.endsWith("_body") || id.endsWith("_legs") || id.endsWith("_feet") || id.endsWith("_feet_boots") || id.endsWith("_arms")
        }
        val renderedOutfits: List<PreparedGltfAsset> = if (hasCoreModularPart) {
            resolvedModularParts
        } else {
            val requestedOutfit = appearance.outfitModelId
            val fullOutfit = if (requestedOutfit.isNotBlank()) {
                resolveAsset(requestedOutfit, assets, onAssetLoaded)?.also {
                    actorLastOutfitAsset[actorId] = it
                    gltfCache.pin(requestedOutfit)
                } ?: actorLastOutfitAsset[actorId]
            } else {
                actorLastOutfitAsset.remove(actorId)
                null
            }
            if (fullOutfit?.rig != null) listOf(fullOutfit) else resolvedModularParts
        }

        // Advance dual-library (UAL1 + UAL2) animation player + procedural action overlays
        val (srcRig, srcPose) = stepAvatarAnimation(actorId, action, dtSec, playbackRate, bodyRig, assets, onAssetLoaded, overlayDoorReach01, wellReach01)

        // 1. Retarget onto body's own 65-joint rest pose, masking covered superhero zones
        if (computeRetargetedSkinMatrices(srcRig, srcPose, bodyRig) <= 0) return false
        val occludedJoints = if (renderedOutfits.isEmpty()) null else buildOccludedJointMask(bodyRig, renderedOutfits)
        val isSleepingEyesClosed = action.lowercase().trim() in setOf("sleep", "bed_sleep", "pull_quilt")
        val emittedBody = emitTexturedPart(
            actorId = actorId,
            asset = bodyAsset,
            wx = wx,
            wy = wy,
            wz = wz,
            yawDeg = yawDeg,
            scale = scale,
            tint = appearance.bodyTint,
            outDraws = outDraws,
            occludedJoints = occludedJoints,
            closeEyes = isSleepingEyesClosed,
            sanitizeBathSkin = appearance.isBathing
        )
        if (!emittedBody && renderedOutfits.isEmpty()) return false

        // Resolve G7 world sockets directly from the retargeted body skeleton
        if (onHandSocketResolved != null || onSocketsResolved != null) {
            val rad = yawDeg * (PI.toFloat() / 180f)
            val cosR = cos(rad)
            val sinR = sin(rad)
            fun toWorldSocket(jointIdx: Int, localOffset: Vec3): Vec3? {
                if (jointIdx !in scratchWorldMats.indices) return null
                val s = Farm3DSkeleton.resolveScaledSocket(
                    boneWorldMat = scratchWorldMats[jointIdx],
                    localOffset = localOffset,
                    avatarHeightScale = scale,
                    avatarBodyWidthScale = scale
                )
                return Vec3(
                    wx + (s.x * cosR + s.z * sinR),
                    wy + s.y,
                    wz + (-s.x * sinR + s.z * cosR)
                )
            }
            val rightHandIdx = bodyRig.findJointIndex("hand_r", "righthand", "hand.r")
            val rightHand = toWorldSocket(rightHandIdx, Vec3(0f, 0.08f, 0f))
            if (rightHand != null && onHandSocketResolved != null) {
                onHandSocketResolved(rightHand)
            }
            if (onSocketsResolved != null) {
                val rightHandMat = if (rightHand != null && rightHandIdx in scratchWorldMats.indices) {
                    buildWorldBoneMatrix(scratchWorldMats[rightHandIdx], rightHand, yawDeg)
                } else null
                onSocketsResolved(
                    ResolvedActorSockets(
                        rightHand = rightHand,
                        leftHand = toWorldSocket(bodyRig.findJointIndex("hand_l", "lefthand", "hand.l"), Vec3(0f, 0.08f, 0f)),
                        head = toWorldSocket(bodyRig.findJointIndex("Head", "head"), Vec3(0f, 0.14f, 0f)),
                        pelvis = toWorldSocket(bodyRig.findJointIndex("pelvis", "hips"), Vec3(0f, 0f, 0f)),
                        rightShoulder = toWorldSocket(bodyRig.findJointIndex("upperarm_r", "rightarm"), Vec3(0f, 0f, 0f)),
                        rightHandMatrix = rightHandMat,
                        chest = toWorldSocket(bodyRig.findJointIndex("spine_02", "spine2", "chest"), Vec3(0f, 0f, 0f)),
                        upperChest = toWorldSocket(bodyRig.findJointIndex("spine_03", "spine3", "upperchest"), Vec3(0f, 0f, 0f)),
                        leftShoulder = toWorldSocket(bodyRig.findJointIndex("upperarm_l", "leftarm"), Vec3(0f, 0f, 0f))
                    )
                )
            }
        }

        // 2. Retarget onto hair's own 65-joint rest pose (retain previous loaded asset directly while loading/evicted)
        val requestedHair = appearance.hairModelId
        val resolvedHairAsset = if (requestedHair.isNotBlank()) {
            resolveAsset(requestedHair, assets, onAssetLoaded)?.also {
                actorLastHairAsset[actorId] = it
                gltfCache.pin(requestedHair)
            } ?: actorLastHairAsset[actorId]
        } else {
            actorLastHairAsset.remove(actorId)
            null
        }
        if (resolvedHairAsset?.rig != null) {
            computeRetargetedSkinMatrices(srcRig, srcPose, resolvedHairAsset.rig)
            emitTexturedPart(actorId, resolvedHairAsset, wx, wy, wz, yawDeg, scale, appearance.hairTint, outDraws)
        }

        // 3. Render G6 facial/head accessories (eyebrows, beard, etc.) retaining loaded ones per ID
        val retainedAccs = actorLastAccessoryAssets.getOrPut(actorId) { HashMap() }
        retainedAccs.keys.retainAll(appearance.accessoryModelIds.toSet())
        for (accId in appearance.accessoryModelIds) {
            val accAsset = resolveAsset(accId, assets, onAssetLoaded)?.also {
                retainedAccs[accId] = it
                gltfCache.pin(accId)
            } ?: retainedAccs[accId] ?: continue
            val accRig = accAsset.rig ?: continue
            computeRetargetedSkinMatrices(srcRig, srcPose, accRig)
            emitTexturedPart(actorId, accAsset, wx, wy, wz, yawDeg, scale, appearance.hairTint, outDraws, appearance.sizeMorphWeight)
        }

        // 4. Retarget and emit active outfit meshes (either modular pieces or full outfit fallback)
        for (outfitAsset in renderedOutfits) {
            val outfitRig = outfitAsset.rig ?: continue
            computeRetargetedSkinMatrices(srcRig, srcPose, outfitRig)
            emitTexturedPart(
                actorId, outfitAsset, wx, wy, wz, yawDeg, scale, appearance.outfitTint, outDraws, appearance.sizeMorphWeight
            )
        }

        return true
    }

    /**
     * Primary G5/G7 textured animal path for `Farm3DRenderer`.
     * Animates every supported animal natively on its OWN rig (zero retarget needed).
     * Vertices are already normalized to catalog meters on parse, so emit with `scale = 1.0f`.
     */
    fun buildTexturedPetDraws(
        pet: GardenPet,
        px: Float,
        py: Float,
        pz: Float,
        yawDeg: Float,
        isMoving: Boolean,
        dtSec: Float,
        tint: Rgba = Rgba(1f, 1f, 1f, 1f),
        isFast: Boolean = false,
        playbackRate: Float = 1.0f,
        assets: AssetManager? = null,
        onAssetLoaded: (() -> Unit)? = null,
        outDraws: MutableList<SkinnedDrawPrimitive>
    ): Boolean {
        val modelId = Farm3DActorCatalog.resolvePetModelId(pet.species, preferAnimated = true) ?: return false
        val animalAsset = resolveAsset(modelId, assets, onAssetLoaded)?.also {
            petLastAsset[pet.id] = it
            gltfCache.pin(modelId)
        } ?: petLastAsset[pet.id] ?: return false
        val rig = animalAsset.rig ?: return false
        val jointCount = rig.joints.size
        if (jointCount <= 0) return false

        val existingPlayer = actorPlayers[pet.id]
        val player = if (existingPlayer != null && existingPlayer.rig === rig) {
            existingPlayer
        } else {
            actorLastAction.remove(pet.id)
            Farm3DSkinning.AnimationPlayer(rig).also { actorPlayers[pet.id] = it }
        }

        val actionName = when {
            !isMoving -> "idle"
            isFast -> "run"
            else -> "walk"
        }
        if (actorLastAction[pet.id] != actionName) {
            actorLastAction[pet.id] = actionName
            val clip = when (actionName) {
                "run" -> rig.findClip("Gallop") ?: rig.findClip("Run") ?: rig.findClip("Walk") ?: rig.resolveClipByRole("run")
                    ?: rig.resolveClipByRole("walk")
                "walk" -> rig.findClip("Walk") ?: rig.findClip("WalkSlow") ?: rig.resolveClipByRole("walk")
                    ?: rig.findClip("Run") ?: rig.findClip("Gallop")
                else -> rig.findClip("Idle") ?: rig.findClip("Idle_2") ?: rig.resolveClipByRole("idle")
            }
            if (clip != null) actorLastClipName[pet.id] = clip.name
            player.crossfadeTo(clip, fadeSec = 0.20f, loop = true)
        }

        player.step(dtSec * playbackRate.coerceAtLeast(0.1f))
        ensureMatrixScratch(jointCount)
        player.computeCurrentSkinMatrices(scratchWorldMats, scratchSkinMats)

        return emitTexturedPart(pet.id, animalAsset, px, py, pz, yawDeg, 1.0f, tint, outDraws)
    }

    /**
     * Retargeted CPU-skinned emitter into [Farm3DMeshBuilder] (used by JVM/Robolectric tests
     * and untextured previews). Uses each primitive's real GLB material color rather than flat green.
     */
    fun renderSkinnedAvatar(
        b: Farm3DMeshBuilder,
        actorId: String,
        wx: Float,
        wy: Float,
        wz: Float,
        yawDeg: Float,
        gender: String,
        action: String,
        dtSec: Float,
        hairStyle: String? = null,
        outfitId: String? = null,
        skinColor: Rgba? = null,
        hairColor: Rgba? = null,
        outfitColor: Rgba? = null,
        playbackRate: Float = 1.0f,
        assets: AssetManager? = null,
        onAssetLoaded: (() -> Unit)? = null,
        onHandSocketResolved: ((Vec3) -> Unit)? = null
    ): Boolean {
        val bodyModelId = if (gender.lowercase() == "male") "body_male" else "body_female"
        val bodyAsset = resolveAsset(bodyModelId, assets, onAssetLoaded)?.also {
            actorLastBodyAsset[actorId] = it
            gltfCache.pin(bodyModelId)
        } ?: actorLastBodyAsset[actorId] ?: return false
        val bodyRig = bodyAsset.rig ?: return false

        val (srcRig, srcPose) = stepAvatarAnimation(actorId, action, dtSec, playbackRate, bodyRig, assets, onAssetLoaded)
        if (computeRetargetedSkinMatrices(srcRig, srcPose, bodyRig) <= 0) return false

        val isSleepingEyesClosed = action.lowercase().trim() in setOf("sleep", "bed_sleep", "pull_quilt")
        var emittedAny = false
        for (prim in bodyAsset.primitives) {
            val skinned = prim.skinnedData ?: continue
            ensureScratch(skinned.vertexCount * 3)
            Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm)
            val isEyeMesh = prim.material.name.lowercase().contains("eye")
            val matCol = when {
                isSleepingEyesClosed && isEyeMesh -> Rgba(0.55f, 0.38f, 0.28f, 1f)
                else -> skinColor ?: Rgba(
                    prim.material.baseColorR, prim.material.baseColorG, prim.material.baseColorB, prim.material.baseColorA
                )
            }
            b.addSkinnedMesh(
                positions = scratchPos,
                normals = scratchNorm,
                vertexCount = skinned.vertexCount,
                worldX = wx, worldY = wy, worldZ = wz,
                yawDeg = yawDeg,
                color = matCol,
                gloss = if (isSleepingEyesClosed && isEyeMesh) 0.05f else prim.material.derivedGloss,
                matId = Farm3DMaterial.SKIN
            )
            emittedAny = true
        }
        if (!emittedAny) return false

        if (onHandSocketResolved != null) {
            val handIdx = bodyRig.findJointIndex("hand_r", "righthand", "hand.r")
            if (handIdx in scratchWorldMats.indices) {
                val socket = Farm3DSkeleton.resolveScaledSocket(
                    boneWorldMat = scratchWorldMats[handIdx],
                    localOffset = Vec3(0f, 0.08f, 0f)
                )
                val rad = yawDeg * (PI.toFloat() / 180f)
                val cosR = cos(rad)
                val sinR = sin(rad)
                onHandSocketResolved(
                    Vec3(
                        wx + (socket.x * cosR + socket.z * sinR),
                        wy + socket.y,
                        wz + (-socket.x * sinR + socket.z * cosR)
                    )
                )
            }
        }

        if (!hairStyle.isNullOrBlank()) {
            val hairAsset = resolveAsset(hairStyle, assets, onAssetLoaded)
            if (hairAsset?.rig != null) {
                computeRetargetedSkinMatrices(srcRig, srcPose, hairAsset.rig)
                for (prim in hairAsset.primitives) {
                    val skinned = prim.skinnedData ?: continue
                    ensureScratch(skinned.vertexCount * 3)
                    Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm)
                    val matCol = hairColor ?: Rgba(
                        prim.material.baseColorR, prim.material.baseColorG, prim.material.baseColorB, prim.material.baseColorA
                    )
                    b.addSkinnedMesh(
                        positions = scratchPos,
                        normals = scratchNorm,
                        vertexCount = skinned.vertexCount,
                        worldX = wx, worldY = wy, worldZ = wz,
                        yawDeg = yawDeg,
                        color = matCol,
                        gloss = prim.material.derivedGloss,
                        matId = Farm3DMaterial.HAIR
                    )
                }
            }
        }

        if (!outfitId.isNullOrBlank()) {
            val outfitAsset = resolveAsset(outfitId, assets, onAssetLoaded)
            if (outfitAsset?.rig != null) {
                computeRetargetedSkinMatrices(srcRig, srcPose, outfitAsset.rig)
                for (prim in outfitAsset.primitives) {
                    val skinned = prim.skinnedData ?: continue
                    ensureScratch(skinned.vertexCount * 3)
                    Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm)
                    val matCol = outfitColor ?: Rgba(
                        prim.material.baseColorR, prim.material.baseColorG, prim.material.baseColorB, prim.material.baseColorA
                    )
                    b.addSkinnedMesh(
                        positions = scratchPos,
                        normals = scratchNorm,
                        vertexCount = skinned.vertexCount,
                        worldX = wx, worldY = wy, worldZ = wz,
                        yawDeg = yawDeg,
                        color = matCol,
                        gloss = prim.material.derivedGloss,
                        matId = Farm3DMaterial.FABRIC
                    )
                }
            }
        }

        return true
    }

    /**
     * Native-rig animal emitter into [Farm3DMeshBuilder] (used by JVM/Robolectric tests).
     */
    fun renderSkinnedPet(
        b: Farm3DMeshBuilder,
        pet: GardenPet,
        px: Float,
        py: Float,
        pz: Float,
        yawDeg: Float,
        isMoving: Boolean,
        isPaused: Boolean,
        dtSec: Float,
        color: Rgba? = null,
        isFast: Boolean = false,
        playbackRate: Float = 1.0f,
        assets: AssetManager? = null,
        onAssetLoaded: (() -> Unit)? = null
    ): Boolean {
        val modelId = Farm3DActorCatalog.resolvePetModelId(pet.species, preferAnimated = true) ?: return false
        val animalAsset = resolveAsset(modelId, assets, onAssetLoaded)?.also {
            petLastAsset[pet.id] = it
            gltfCache.pin(modelId)
        } ?: petLastAsset[pet.id] ?: return false
        val rig = animalAsset.rig ?: return false
        val jointCount = rig.joints.size
        if (jointCount <= 0) return false

        val existingPlayer = actorPlayers[pet.id]
        val player = if (existingPlayer != null && existingPlayer.rig === rig) {
            existingPlayer
        } else {
            actorLastAction.remove(pet.id)
            Farm3DSkinning.AnimationPlayer(rig).also { actorPlayers[pet.id] = it }
        }

        val actionName = when {
            !isMoving || isPaused -> "idle"
            isFast -> "run"
            else -> "walk"
        }
        if (actorLastAction[pet.id] != actionName) {
            actorLastAction[pet.id] = actionName
            val clip = when (actionName) {
                "run" -> rig.findClip("Gallop") ?: rig.findClip("Run") ?: rig.findClip("Walk") ?: rig.resolveClipByRole("run")
                    ?: rig.resolveClipByRole("walk")
                "walk" -> rig.findClip("Walk") ?: rig.findClip("WalkSlow") ?: rig.resolveClipByRole("walk")
                    ?: rig.findClip("Run") ?: rig.findClip("Gallop")
                else -> rig.findClip("Idle") ?: rig.findClip("Idle_2") ?: rig.resolveClipByRole("idle")
            }
            if (clip != null) actorLastClipName[pet.id] = clip.name
            player.crossfadeTo(clip, fadeSec = 0.20f, loop = true)
        }

        player.step(dtSec * playbackRate.coerceAtLeast(0.1f))
        ensureMatrixScratch(jointCount)
        player.computeCurrentSkinMatrices(scratchWorldMats, scratchSkinMats)

        var emittedAny = false
        for (prim in animalAsset.primitives) {
            val skinned = prim.skinnedData ?: continue
            ensureScratch(skinned.vertexCount * 3)
            Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm)
            val matCol = color ?: Rgba(
                prim.material.baseColorR, prim.material.baseColorG, prim.material.baseColorB, prim.material.baseColorA
            )
            b.addSkinnedMesh(
                positions = scratchPos,
                normals = scratchNorm,
                vertexCount = skinned.vertexCount,
                worldX = px, worldY = py, worldZ = pz,
                yawDeg = yawDeg,
                color = matCol,
                gloss = prim.material.derivedGloss,
                matId = Farm3DMaterial.FABRIC
            )
            emittedAny = true
        }

        return emittedAny
    }

    /** Expose active clip name for diagnostics & unit tests. */
    fun activeClipNameFor(actorId: String): String? = actorLastClipName[actorId]

    /** Expose whether [actorId] is currently holding its clip at t=0 (e.g. sleeping pose). */
    fun isHoldingStartFor(actorId: String): Boolean = actorPlayers[actorId]?.holdAtStart == true

    /** Resolve the clip name that [action] maps to against the currently loaded/retained UAL1+UAL2 rigs. */
    fun resolvedClipNameFor(action: String): String? {
        val ual1Rig = (gltfCache.get("ual1_standard") ?: retainedUal1Asset)?.rig
        val ual2Rig = (gltfCache.get("ual2_standard") ?: retainedUal2Asset)?.rig
        return resolveAvatarClipBinding(action, ual1Rig, ual2Rig)?.clip?.name
    }

    /** Expose active rig joint count for diagnostics & unit tests. */
    fun hasDualAnimLibrariesLoaded(): Boolean =
        (gltfCache.get("ual1_standard") ?: retainedUal1Asset)?.rig != null &&
            (gltfCache.get("ual2_standard") ?: retainedUal2Asset)?.rig != null

    fun clear() {
        actorPlayers.clear()
        actorLastAction.clear()
        actorLastClipName.clear()
        actorPhaseSec.clear()
        retainedUal1Asset = null
        retainedUal2Asset = null
        actorLastBodyAsset.clear()
        actorLastHairAsset.clear()
        actorLastOutfitAsset.clear()
        actorLastOutfitPartMap.clear()
        actorLastAccessoryAssets.clear()
        petLastAsset.clear()
        pooledVerts15.clear()
        restCaches.clear()
    }
}
