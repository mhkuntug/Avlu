package com.example.ui.farm3d

import android.content.res.AssetManager
import com.example.data.model.GardenPet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * G5/G6/G7 high-performance skeletal actor renderer.
 *
 * Drives rigged human avatars (body + hair + outfit) and supported rigged farm/animated animal
 * species using [Farm3DSkeleton] matrix evaluation, [Farm3DSkinning] linear blend skinning,
 * and UAL1/UAL2 / animal animation clips.
 *
 * Integrates seamlessly with [Farm3DMeshBuilder] and preserves 100% procedural fallback
 * if GLB assets are still loading, unavailable, or unmapped (e.g. `cat`, `chicken`).
 */
class Farm3DSkinnedActorRenderer(
    private val gltfCache: Farm3DGltfCache
) {
    // Reusable scratch buffers for zero allocations per frame during skinning
    private var scratchPos = FloatArray(36_000)
    private var scratchNorm = FloatArray(36_000)
    private var scratchWorldMats: Array<FloatArray> = emptyArray()
    private var scratchSkinMats: Array<FloatArray> = emptyArray()

    // Cached AnimationPlayer per actor ID to keep transitions, loops, and crossfades persistent
    private val actorPlayers = HashMap<String, Farm3DSkinning.AnimationPlayer>()
    private val actorLastAction = HashMap<String, String>()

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
     * Attempts to render a full skeletal human avatar with active hair and outfits.
     * Returns true if rendered via skeletal GLBs, or false if assets are loading/missing (fallback needed).
     */
    fun renderSkinnedAvatar(
        b: Farm3DMeshBuilder,
        actorId: String,
        wx: Float,
        wy: Float,
        wz: Float,
        yawDeg: Float,
        gender: String, // "female" or "male"
        action: String,
        dtSec: Float,
        hairStyle: String? = null,
        outfitId: String? = null,
        skinColor: Rgba = Rgba.fromHex(0xF2CCAE),
        hairColor: Rgba = Rgba.fromHex(0x5E3624),
        outfitColor: Rgba = Rgba.fromHex(0x5B8C63),
        assets: AssetManager? = null,
        onAssetLoaded: (() -> Unit)? = null,
        onHandSocketResolved: ((Vec3) -> Unit)? = null
    ): Boolean {
        // 1. Resolve body asset and UAL animation library (request async load if missing)
        val bodyModelId = if (gender.lowercase() == "male") "body_male" else "body_female"
        val bodyAsset = resolveAsset(bodyModelId, assets, onAssetLoaded) ?: return false
        val animLibAsset = resolveAsset("ual1_standard", assets, onAssetLoaded)
            ?: resolveAsset("ual2_standard", assets, onAssetLoaded)
        val activeRig = animLibAsset?.rig ?: bodyAsset.rig ?: return false
        val jointCount = activeRig.joints.size
        if (jointCount <= 0) return false

        // 2. Get or initialize persistent AnimationPlayer; upgrade cleanly if rig swapped after async load
        val existingPlayer = actorPlayers[actorId]
        val player = if (existingPlayer != null && existingPlayer.rig === activeRig) {
            existingPlayer
        } else {
            actorLastAction.remove(actorId)
            Farm3DSkinning.AnimationPlayer(activeRig).also { actorPlayers[actorId] = it }
        }

        // 3. Update action crossfade
        val prevAction = actorLastAction[actorId]
        if (prevAction != action) {
            actorLastAction[actorId] = action
            val targetClip = resolveAvatarClip(activeRig, action)
            player.crossfadeTo(targetClip, fadeSec = 0.18f, loop = isLoopingAction(action))
        }

        player.step(dtSec)

        // 4. Compute canonical 65-joint world and skin matrices once for all parts
        ensureMatrixScratch(jointCount)
        player.computeCurrentSkinMatrices(scratchWorldMats, scratchSkinMats)

        var emittedAny = false

        // 5. Skin and emit body primitives
        for (prim in bodyAsset.primitives) {
            val skinned = prim.skinnedData ?: continue
            val count3 = skinned.vertexCount * 3
            ensureScratch(count3)
            Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm)
            b.addSkinnedMesh(
                positions = scratchPos,
                normals = scratchNorm,
                vertexCount = skinned.vertexCount,
                worldX = wx, worldY = wy, worldZ = wz,
                yawDeg = yawDeg,
                color = skinColor,
                gloss = 0.2f,
                matId = Farm3DMaterial.SKIN
            )
            emittedAny = true
        }
        if (!emittedAny) return false

        // 6. Skin and emit hair if specified and cached (request async load if missing)
        if (!hairStyle.isNullOrBlank()) {
            resolveAsset(hairStyle, assets, onAssetLoaded)?.let { hairAsset ->
                for (prim in hairAsset.primitives) {
                    val skinned = prim.skinnedData ?: continue
                    val count3 = skinned.vertexCount * 3
                    ensureScratch(count3)
                    Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm)
                    b.addSkinnedMesh(
                        positions = scratchPos,
                        normals = scratchNorm,
                        vertexCount = skinned.vertexCount,
                        worldX = wx, worldY = wy, worldZ = wz,
                        yawDeg = yawDeg,
                        color = hairColor,
                        gloss = 0.15f,
                        matId = Farm3DMaterial.HAIR
                    )
                }
            }
        }

        // 7. Skin and emit outfit if specified and cached (request async load if missing)
        if (!outfitId.isNullOrBlank()) {
            resolveAsset(outfitId, assets, onAssetLoaded)?.let { outfitAsset ->
                for (prim in outfitAsset.primitives) {
                    val skinned = prim.skinnedData ?: continue
                    val count3 = skinned.vertexCount * 3
                    ensureScratch(count3)
                    Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm)
                    b.addSkinnedMesh(
                        positions = scratchPos,
                        normals = scratchNorm,
                        vertexCount = skinned.vertexCount,
                        worldX = wx, worldY = wy, worldZ = wz,
                        yawDeg = yawDeg,
                        color = outfitColor,
                        gloss = 0.1f,
                        matId = Farm3DMaterial.FABRIC
                    )
                }
            }
        }

        // 8. Resolve attachment socket (e.g. right hand for tools/buckets/remotes)
        if (onHandSocketResolved != null) {
            val socket = player.resolveSocketByJointHints(
                outWorld = scratchWorldMats,
                localOffset = Vec3(0f, 0.12f, 0f),
                avatarHeightScale = 1.0f,
                avatarBodyWidthScale = 1.0f,
                "hand_r", "righthand", "hand.r"
            )
            if (socket != null) {
                val rad = yawDeg * (PI.toFloat() / 180f)
                val cosR = cos(rad)
                val sinR = sin(rad)
                val worldSocket = Vec3(
                    wx + (socket.x * cosR + socket.z * sinR),
                    wy + socket.y,
                    wz + (-socket.x * sinR + socket.z * cosR)
                )
                onHandSocketResolved(worldSocket)
            }
        }

        return true
    }

    /**
     * Attempts to render a skeletal animal (horse, dog, cow, sheep, pig, alpaca, etc.).
     * Returns true if rendered via GLB, or false if unmapped (e.g. cat/chicken) or loading.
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
        color: Rgba = Rgba.fromHex(0x8D5E3B),
        assets: AssetManager? = null,
        onAssetLoaded: (() -> Unit)? = null
    ): Boolean {
        val modelId = Farm3DActorCatalog.resolvePetModelId(pet.species, preferAnimated = true) ?: return false
        val animalAsset = resolveAsset(modelId, assets, onAssetLoaded) ?: return false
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
            isMoving -> "walk"
            isPaused -> "idle"
            else -> "idle"
        }
        val prevAction = actorLastAction[pet.id]
        if (prevAction != actionName) {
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

        var emittedAny = false
        for (prim in animalAsset.primitives) {
            val skinned = prim.skinnedData ?: continue
            val count3 = skinned.vertexCount * 3
            ensureScratch(count3)
            Farm3DSkinning.skinVertices(skinned, scratchSkinMats, scratchPos, scratchNorm)
            b.addSkinnedMesh(
                positions = scratchPos,
                normals = scratchNorm,
                vertexCount = skinned.vertexCount,
                worldX = px, worldY = py, worldZ = pz,
                yawDeg = yawDeg,
                color = color,
                gloss = 0.22f,
                matId = Farm3DMaterial.FABRIC
            )
            emittedAny = true
        }

        return emittedAny
    }

    private fun resolveAvatarClip(rig: PreparedGltfRig, action: String): Farm3DSkeleton.AnimationClip? {
        val key = action.lowercase().trim()
        return when {
            key == "walk" -> rig.findClip("Walk_Loop") ?: rig.resolveClipByRole("walk")
            key in listOf("run", "sprint", "jog") -> rig.findClip("Jog_Fwd_Loop") ?: rig.findClip("Sprint_Loop") ?: rig.resolveClipByRole("run")
            key in listOf("water_crop", "water") -> rig.findClip("Farm_Watering") ?: rig.findClip("Interact")
            key in listOf("plant_seed", "plant") -> rig.findClip("Farm_PlantSeed") ?: rig.findClip("Interact")
            key in listOf("harvest", "gather") -> rig.findClip("Farm_Harvest") ?: rig.findClip("PickUp_Table")
            key in listOf("chop_wood", "axe") -> rig.findClip("TreeChopping_Loop") ?: rig.findClip("Push_Loop")
            key in listOf("pet_animal", "feed_animal", "milk_cow", "shear_sheep") -> rig.findClip("Interact") ?: rig.findClip("Idle_Talking_Loop")
            key in listOf("sit_sofa", "sit", "sip_tea", "eat_popcorn", "watch_tv") -> rig.findClip("Sitting_Idle_Loop") ?: rig.findClip("Sitting_Enter")
            key in listOf("bed_sleep", "sleep") -> rig.findClip("LayToIdle") ?: rig.findClip("Sitting_Idle_Loop")
            key in listOf("bath") -> rig.findClip("Swim_Idle_Loop") ?: rig.findClip("Sitting_Idle_Loop")
            key in listOf("open_door", "interact", "wardrobe_open") -> rig.findClip("Interact") ?: rig.findClip("Chest_Open")
            key in listOf("wave", "greet") -> rig.findClip("Idle_Talking_Loop") ?: rig.findClip("Yes")
            else -> rig.findClip("Idle_Loop") ?: rig.resolveClipByRole("idle")
        }
    }

    private fun isLoopingAction(action: String): Boolean = action !in listOf("open_door", "interact", "jump_start", "roll")

    fun clear() {
        actorPlayers.clear()
        actorLastAction.clear()
    }
}
