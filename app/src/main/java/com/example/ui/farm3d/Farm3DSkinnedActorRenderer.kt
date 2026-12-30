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
    val tint: Rgba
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
    val rightShoulder: Vec3? = null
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
 * - Persistent per-actor animation players and last-loaded outfit/hair retention (zero flickering).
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

    // Cached rest-pose world rotation tables keyed by rig identity
    private val restCaches = IdentityHashMap<PreparedGltfRig, Farm3DSkeleton.RigRestCache>()

    // Persistent AnimationPlayer per actor ID (recreated only when switching between UAL1/UAL2 rigs)
    private val actorPlayers = HashMap<String, Farm3DSkinning.AnimationPlayer>()
    private val actorLastAction = HashMap<String, String>()
    private val actorLastClipName = HashMap<String, String>()

    // Direct asset retention so cache eviction or async swaps can never flash back to procedural/T-pose
    private var retainedUal1Asset: PreparedGltfAsset? = null
    private var retainedUal2Asset: PreparedGltfAsset? = null
    private val actorLastBodyAsset = HashMap<String, PreparedGltfAsset>()
    private val actorLastHairAsset = HashMap<String, PreparedGltfAsset>()
    private val actorLastOutfitAsset = HashMap<String, PreparedGltfAsset>()
    private val actorLastOutfitPartAssets = HashMap<String, List<PreparedGltfAsset>>()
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
            "walk_carry", "carry_meal", "carry_water" -> ual2("Walk_Carry_Loop") ?: ual1("Walk_Loop")
            "idle_carry" -> ual2("Idle_Lantern_Loop") ?: ual1("Idle_Loop")
            "push_wheelbarrow" -> ual1("Push_Loop") ?: ual1("Walk_Loop")
            "ride_horse" -> ual1("Driving_Loop") ?: ual1("Sitting_Idle_Loop")
            "climb_stair", "climb_ladder", "stair_climb_up", "stair_climb_down", "ladder_climb" ->
                ual2("ClimbUp_1m") ?: ual1("Walk_Loop")

            // Seating, sleeping & transitions
            "sit_sofa", "sit", "watch_tv", "cozy_tv", "sit_bench", "sit_gazebo", "sit_patio", "sit_toilet" ->
                ual1("Sitting_Idle_Loop") ?: ual1("Sitting_Enter")
            "bed_sleep", "sleep" ->
                ual2("LayToIdle", loop = false, holdAtStart = true) ?: ual1("Sitting_Idle_Loop")
            "get_up_bed" -> ual2("LayToIdle", loop = false) ?: ual1("Idle_Loop")
            "stand_up_seat", "step_out_tub" -> ual1("Sitting_Exit", loop = false) ?: ual1("Idle_Loop")
            "pull_quilt", "pull_blanket" -> ual1("Interact", loop = false)
            "bath" -> ual1("Swim_Idle_Loop") ?: ual1("Sitting_Idle_Loop")

            // Kitchen & cozy home actions
            "cook", "stir_pot", "prep_pot" -> ual1("PickUp_Table", loop = true) ?: ual1("Interact", loop = true)
            "prep_chop" -> ual2("TreeChopping_Loop", loop = true) ?: ual1("Interact", loop = true)
            "wash" -> ual1("Interact", loop = true)
            "sip_tea", "tea", "eat_popcorn", "sip_eat_combo" -> ual2("Consume", loop = true) ?: ual1("Sitting_Idle_Loop")
            "warm_fire" -> ual2("Idle_FoldArms_Loop", loop = true) ?: ual1("Idle_Loop")
            "open_door", "wardrobe_open" -> ual2("Chest_Open", loop = false) ?: ual1("Interact", loop = false)
            "tv_remote" -> ual2("Idle_TalkingPhone_Loop", loop = true) ?: ual1("Idle_Loop")

            // Farming, forestry & yard chores
            "water_crop", "water", "pour_water", "fill_corner_bowl" -> ual2("Farm_Watering", loop = true) ?: ual1("Interact")
            "draw_water" -> ual1("PickUp_Table", loop = false) ?: ual1("Interact", loop = false)
            "plant_seed", "plant", "plant_tree" -> ual2("Farm_PlantSeed", loop = true) ?: ual1("Interact")
            "harvest", "harvest_tree", "gather" -> ual2("Farm_Harvest", loop = true) ?: ual1("PickUp_Table")
            "chop_wood", "chop_tree", "axe", "pickaxe" -> ual2("TreeChopping_Loop", loop = true) ?: ual1("Push_Loop")
            "dig" -> ual2("Farm_Harvest", loop = true) ?: ual1("Fixing_Kneeling", loop = true)
            "rake", "sweep", "clean_mess" -> ual1("Push_Loop", loop = true) ?: ual1("Interact", loop = true)

            // Animals, social & emotes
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

    /**
     * Advances the actor's persistent animation player across BOTH `ual1_standard` and
     * `ual2_standard` and returns the active `(sourceRig, sourceLocalPose)` pair.
     */
    private fun stepAvatarAnimation(
        actorId: String,
        action: String,
        dtSec: Float,
        fallbackRig: PreparedGltfRig,
        assets: AssetManager?,
        onAssetLoaded: (() -> Unit)?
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
            val fadeSec = if (existingPlayer != null && existingPlayer.rig === targetRig) 0.16f else 0f
            player.crossfadeTo(binding.clip, fadeSec = fadeSec, loop = binding.loop, holdAtStart = binding.holdAtStart)
        }

        player.step(dtSec)
        return targetRig to player.evaluateLocalPose()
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
        sizeMorphWeight: Float = 0f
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
            var p = 0
            var d = 0
            for (v in 0 until vCount) {
                // Copy authored color, alpha, snowMask, gloss, matId, u, v verbatim
                dst[d] = scratchPos[p]
                dst[d + 1] = scratchPos[p + 1]
                dst[d + 2] = scratchPos[p + 2]
                dst[d + 3] = scratchNorm[p]
                dst[d + 4] = scratchNorm[p + 1]
                dst[d + 5] = scratchNorm[p + 2]
                dst[d + 6] = srcStatic[d + 6]
                dst[d + 7] = srcStatic[d + 7]
                dst[d + 8] = srcStatic[d + 8]
                dst[d + 9] = srcStatic[d + 9]
                dst[d + 10] = srcStatic[d + 10]
                dst[d + 11] = srcStatic[d + 11]
                dst[d + 12] = srcStatic[d + 12]
                dst[d + 13] = srcStatic[d + 13]
                dst[d + 14] = srcStatic[d + 14]
                p += 3
                d += PreparedGltfPrimitive.FLOATS_PER_VERTEX
            }
            outDraws.add(
                SkinnedDrawPrimitive(
                    sourceAsset = asset,
                    vertices15 = dst,
                    vertexCount = vCount,
                    material = prim.material,
                    wx = wx,
                    wy = wy,
                    wz = wz,
                    yawDeg = yawDeg,
                    scale = scale,
                    tint = tint
                )
            )
            emitted = true
        }
        return emitted
    }

    /**
     * Primary G5/G6/G7 textured avatar path for `Farm3DRenderer`.
     * Emits body + hair + outfit into [outDraws] for rendering through `modelLitProgram` with
     * embedded JPEG baseColor textures and world-space retargeted UAL1+UAL2 animations.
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

        // Advance dual-library (UAL1 + UAL2) animation player
        val (srcRig, srcPose) = stepAvatarAnimation(actorId, action, dtSec, bodyRig, assets, onAssetLoaded)

        // 1. Retarget onto body's own 65-joint rest pose (exact finger/hand proportions!)
        if (computeRetargetedSkinMatrices(srcRig, srcPose, bodyRig) <= 0) return false
        val emittedBody = emitTexturedPart(actorId, bodyAsset, wx, wy, wz, yawDeg, scale, appearance.bodyTint, outDraws)
        if (!emittedBody) return false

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
            val rightHand = toWorldSocket(bodyRig.findJointIndex("hand_r", "righthand", "hand.r"), Vec3(0f, 0.08f, 0f))
            if (rightHand != null && onHandSocketResolved != null) {
                onHandSocketResolved(rightHand)
            }
            if (onSocketsResolved != null) {
                onSocketsResolved(
                    ResolvedActorSockets(
                        rightHand = rightHand,
                        leftHand = toWorldSocket(bodyRig.findJointIndex("hand_l", "lefthand", "hand.l"), Vec3(0f, 0.08f, 0f)),
                        head = toWorldSocket(bodyRig.findJointIndex("Head", "head"), Vec3(0f, 0.14f, 0f)),
                        pelvis = toWorldSocket(bodyRig.findJointIndex("pelvis", "hips"), Vec3(0f, 0f, 0f)),
                        rightShoulder = toWorldSocket(bodyRig.findJointIndex("upperarm_r", "rightarm"), Vec3(0f, 0f, 0f))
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

        // 4. Retarget modular G6 outfit pieces (retain direct assets so cache eviction never flickers)
        val requestedParts = appearance.outfitPartModelIds
        val loadedParts = if (requestedParts.isNotEmpty()) {
            val list = ArrayList<PreparedGltfAsset>(requestedParts.size)
            var allReady = true
            for (partId in requestedParts) {
                val partAsset = resolveAsset(partId, assets, onAssetLoaded)?.also {
                    gltfCache.pin(partId)
                }
                if (partAsset?.rig != null) list.add(partAsset) else allReady = false
            }
            if (allReady && list.isNotEmpty()) {
                actorLastOutfitPartAssets[actorId] = list
                list
            } else {
                actorLastOutfitPartAssets[actorId]?.takeIf { prev -> prev.isNotEmpty() && prev.all { it.rig != null } }
                    ?: emptyList()
            }
        } else emptyList()

        if (loadedParts.isNotEmpty()) {
            for (partAsset in loadedParts) {
                computeRetargetedSkinMatrices(srcRig, srcPose, partAsset.rig!!)
                emitTexturedPart(
                    actorId, partAsset, wx, wy, wz, yawDeg, scale, appearance.outfitTint, outDraws, appearance.sizeMorphWeight
                )
            }
        } else {
            val requestedOutfit = appearance.outfitModelId
            val resolvedOutfitAsset = if (requestedOutfit.isNotBlank()) {
                resolveAsset(requestedOutfit, assets, onAssetLoaded)?.also {
                    actorLastOutfitAsset[actorId] = it
                    gltfCache.pin(requestedOutfit)
                } ?: actorLastOutfitAsset[actorId]
            } else null
            if (resolvedOutfitAsset?.rig != null) {
                computeRetargetedSkinMatrices(srcRig, srcPose, resolvedOutfitAsset.rig)
                emitTexturedPart(
                    actorId, resolvedOutfitAsset, wx, wy, wz, yawDeg, scale, appearance.outfitTint, outDraws, appearance.sizeMorphWeight
                )
            }
        }

        return true
    }

    /**
     * Primary G5/G7 textured animal path for `Farm3DRenderer`.
     * Animates every supported animal natively on its OWN rig (zero retarget needed).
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

        val actionName = if (isMoving) "walk" else "idle"
        if (actorLastAction[pet.id] != actionName) {
            actorLastAction[pet.id] = actionName
            val clip = if (isMoving) {
                rig.findClip("Gallop") ?: rig.findClip("Run") ?: rig.findClip("Walk") ?: rig.resolveClipByRole("walk")
            } else {
                rig.findClip("Idle") ?: rig.findClip("Idle_2") ?: rig.resolveClipByRole("idle")
            }
            player.crossfadeTo(clip, fadeSec = 0.20f, loop = true)
        }

        player.step(dtSec)
        ensureMatrixScratch(jointCount)
        player.computeCurrentSkinMatrices(scratchWorldMats, scratchSkinMats)

        return emitTexturedPart(pet.id, animalAsset, px, py, pz, yawDeg, animalAsset.appliedScale, tint, outDraws)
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

        val (srcRig, srcPose) = stepAvatarAnimation(actorId, action, dtSec, bodyRig, assets, onAssetLoaded)
        if (computeRetargetedSkinMatrices(srcRig, srcPose, bodyRig) <= 0) return false

        var emittedAny = false
        for (prim in bodyAsset.primitives) {
            val skinned = prim.skinnedData ?: continue
            ensureScratch(skinned.vertexCount * 3)
            Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm)
            val matCol = skinColor ?: Rgba(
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

        val actionName = if (isMoving && !isPaused) "walk" else "idle"
        if (actorLastAction[pet.id] != actionName) {
            actorLastAction[pet.id] = actionName
            val clip = if (actionName == "walk") {
                rig.findClip("Gallop") ?: rig.findClip("Run") ?: rig.findClip("Walk") ?: rig.resolveClipByRole("walk")
            } else {
                rig.findClip("Idle") ?: rig.findClip("Idle_2") ?: rig.resolveClipByRole("idle")
            }
            player.crossfadeTo(clip, fadeSec = 0.20f, loop = true)
        }

        player.step(dtSec)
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
        retainedUal1Asset = null
        retainedUal2Asset = null
        actorLastBodyAsset.clear()
        actorLastHairAsset.clear()
        actorLastOutfitAsset.clear()
        actorLastOutfitPartAssets.clear()
        actorLastAccessoryAssets.clear()
        petLastAsset.clear()
        pooledVerts15.clear()
        restCaches.clear()
    }
}
