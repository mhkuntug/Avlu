package com.example.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.data.model.ActiveCookingJob
import com.example.data.model.BASE_WALLS_INIT_MARKER
import com.example.data.model.BuildToolMode
import com.example.data.model.ChatRoom
import com.example.data.model.CoffeeTableTreat
import com.example.data.model.CustomRoofSpec
import com.example.data.model.FOREST_LOG_KEY_PREFIX
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.GardenAvatar
import com.example.data.model.GardenDecor
import com.example.data.model.GardenPlot
import com.example.data.model.HouseWallSegment
import com.example.data.model.KitchenRecipe
import com.example.data.model.WardrobeCatalog
import com.example.data.model.WardrobeSlot
import com.example.data.model.floorLevel
import com.example.ui.farm3d.Farm3DWorld
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.launch

const val KITCHEN_BARREL_CAPACITY = 20L
const val GARDEN_BARREL_CAPACITY = 20L
const val BUCKET_MAX_CHARGES = 5L
/** Retain any water that cannot fit in an almost-full barrel. */
internal fun remainingBucketAfterBarrelPour(carried: Long, barrelWater: Long, capacity: Long): Long =
    (carried - (capacity - barrelWater).coerceAtLeast(0L)).coerceAtLeast(0L)

const val WATERING_CAN_MAX_CHARGES = 10L
const val WOODSHED_CAPACITY = 24L
const val FIREPLACE_MAX_WOOD = 5L
const val FOREST_REGROWTH_MS = 10L * 60L * 1000L // 10 minutes to regrow

/**
 * Modular expansion actions for GardenViewModel:
 * well/bucket/barrel water loops, forest chopping & woodshed, fireplace warmth,
 * seasonal snow/leaf clearing, non-blocking stove cooking + coffee table treats,
 * TV remote holder, corner bowls, dynamic walls/openings/floors/roofs, composite building moves,
 * and personal wardrobe.
 */
fun GardenViewModel.takeWaterBucketFromWell(chat: ChatRoom, selfAvatar: GardenAvatar, actorName: String) {
    syncAvatar(
        chat = chat,
        displayName = actorName,
        avatarId = selfAvatar.avatarId,
        offlineRoutine = selfAvatar.offlineRoutine,
        posX = selfAvatar.posX,
        posY = selfAvatar.posY,
        facingLeft = selfAvatar.facingLeft,
        activeAction = "carry_water",
        zone = selfAvatar.zone,
        waterBucketCharges = BUCKET_MAX_CHARGES
    )
    _gardenMessage.value = "Kuyudan dolu su kovası alındı (5/5). Fıçıya, yalağa veya su kabına dökebilirsin."
}

fun GardenViewModel.pourWaterBucketInto(
    chat: ChatRoom,
    selfAvatar: GardenAvatar,
    targetKind: String,
    actorName: String
): Boolean {
    if (selfAvatar.waterBucketCharges <= 0L) {
        _gardenMessage.value = "Elinde su kovası yok! Önce kuyudan su kovası al."
        return false
    }
    val carried = selfAvatar.waterBucketCharges.coerceAtLeast(1L)
    val partialNextBucket = (carried - 1L).coerceAtLeast(0L)
    when (targetKind) {
        "kitchen_barrel" -> {
            if (chat.kitchenBarrelWater >= KITCHEN_BARREL_CAPACITY) {
                _gardenMessage.value = "Mutfak su fıçısı zaten tamamen dolu."
                return false
            }
            val nextBarrel = (chat.kitchenBarrelWater + carried).coerceAtMost(KITCHEN_BARREL_CAPACITY)
            syncAvatar(
                chat = chat, displayName = actorName, avatarId = selfAvatar.avatarId,
                offlineRoutine = selfAvatar.offlineRoutine, posX = selfAvatar.posX, posY = selfAvatar.posY,
                facingLeft = selfAvatar.facingLeft,
                activeAction = "pour_water",
                zone = selfAvatar.zone,
                waterBucketCharges = remainingBucketAfterBarrelPour(carried, chat.kitchenBarrelWater, KITCHEN_BARREL_CAPACITY)
            )
            if (isTesterMode) {
                mutateLocalChat { it.copy(kitchenBarrelWater = nextBarrel) }
                bumpLocalReward(3L, 8L, "$actorName mutfak su fıçısına su döktü")
                _gardenMessage.value = "Mutfak su fıçısı dolduruldu ($nextBarrel/$KITCHEN_BARREL_CAPACITY)."
            } else {
                viewModelScope.launch {
                    repository?.updateRoomExpansionFields(
                        chat.id,
                        mapOf(
                            "kitchenBarrelWater" to nextBarrel,
                            "gardenLastAction" to "$actorName mutfak su fıçısını doldurdu"
                        )
                    )?.onSuccess {
                        _gardenMessage.value = "Mutfak su fıçısı dolduruldu ($nextBarrel/$KITCHEN_BARREL_CAPACITY)."
                    }?.onFailure { err ->
                        val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
                        _gardenMessage.value = if (detail != null) "Fıçı doldurulamadı: $detail" else "Fıçı doldurulamadı"
                    }
                }
            }
            return true
        }
        "garden_barrel" -> {
            if (chat.gardenBarrelWater >= GARDEN_BARREL_CAPACITY) {
                _gardenMessage.value = "Bahçe su fıçısı zaten tamamen dolu."
                return false
            }
            val nextBarrel = (chat.gardenBarrelWater + carried).coerceAtMost(GARDEN_BARREL_CAPACITY)
            syncAvatar(
                chat = chat, displayName = actorName, avatarId = selfAvatar.avatarId,
                offlineRoutine = selfAvatar.offlineRoutine, posX = selfAvatar.posX, posY = selfAvatar.posY,
                facingLeft = selfAvatar.facingLeft,
                activeAction = "pour_water",
                zone = selfAvatar.zone,
                waterBucketCharges = remainingBucketAfterBarrelPour(carried, chat.gardenBarrelWater, GARDEN_BARREL_CAPACITY)
            )
            if (isTesterMode) {
                mutateLocalChat { it.copy(gardenBarrelWater = nextBarrel) }
                bumpLocalReward(3L, 8L, "$actorName bahçe su fıçısına su döktü")
                _gardenMessage.value = "Bahçe su fıçısı dolduruldu ($nextBarrel/$GARDEN_BARREL_CAPACITY)."
            } else {
                viewModelScope.launch {
                    repository?.updateRoomExpansionFields(
                        chat.id,
                        mapOf(
                            "gardenBarrelWater" to nextBarrel,
                            "gardenLastAction" to "$actorName bahçe su fıçısını doldurdu"
                        )
                    )?.onSuccess {
                        _gardenMessage.value = "Bahçe su fıçısı dolduruldu ($nextBarrel/$GARDEN_BARREL_CAPACITY)."
                    }?.onFailure { err ->
                        val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
                        _gardenMessage.value = if (detail != null) "Fıçı doldurulamadı: $detail" else "Fıçı doldurulamadı"
                    }
                }
            }
            return true
        }
        "water_trough" -> {
            syncAvatar(
                chat = chat, displayName = actorName, avatarId = selfAvatar.avatarId,
                offlineRoutine = selfAvatar.offlineRoutine, posX = selfAvatar.posX, posY = selfAvatar.posY,
                facingLeft = selfAvatar.facingLeft,
                activeAction = if (partialNextBucket > 0L) "carry_water" else "pour_water",
                zone = selfAvatar.zone,
                waterBucketCharges = partialNextBucket
            )
            refillWaterTrough(chat, actorName)
            return true
        }
        "corner_water_bowl" -> {
            syncAvatar(
                chat = chat, displayName = actorName, avatarId = selfAvatar.avatarId,
                offlineRoutine = selfAvatar.offlineRoutine, posX = selfAvatar.posX, posY = selfAvatar.posY,
                facingLeft = selfAvatar.facingLeft,
                activeAction = if (partialNextBucket > 0L) "carry_water" else "pour_water",
                zone = selfAvatar.zone,
                waterBucketCharges = partialNextBucket
            )
            refillCornerBowl(chat, "water", actorName)
            return true
        }
        else -> return false
    }
}

fun GardenViewModel.refillWateringCanFromBarrel(
    chat: ChatRoom,
    selfAvatar: GardenAvatar,
    actorName: String
): Boolean {
    val currentCan = selfAvatar.gardenWaterCharges.coerceIn(0L, WATERING_CAN_MAX_CHARGES)
    if (currentCan >= WATERING_CAN_MAX_CHARGES) {
        _gardenMessage.value = "İbrik zaten tamamen dolu ($currentCan/$WATERING_CAN_MAX_CHARGES)."
        return false
    }
    if (chat.gardenBarrelWater <= 0L) {
        _gardenMessage.value = "Bahçe su fıçısı boş! Önce kuyudan su kovası alıp fıçıyı doldur."
        return false
    }
    val needed = WATERING_CAN_MAX_CHARGES - currentCan
    val drawn = minOf(needed, chat.gardenBarrelWater)
    val nextCan = (currentCan + drawn).coerceIn(0L, WATERING_CAN_MAX_CHARGES)
    val nextBarrel = (chat.gardenBarrelWater - drawn).coerceAtLeast(0L)
    syncAvatar(
        chat = chat,
        displayName = actorName,
        avatarId = selfAvatar.avatarId,
        offlineRoutine = selfAvatar.offlineRoutine,
        posX = selfAvatar.posX,
        posY = selfAvatar.posY,
        facingLeft = selfAvatar.facingLeft,
        activeAction = "draw_water",
        zone = selfAvatar.zone,
        gardenWaterCharges = nextCan
    )
    if (isTesterMode) {
        mutateLocalChat { it.copy(gardenBarrelWater = nextBarrel) }
        _gardenMessage.value = "İbrik dolduruldu ($nextCan/$WATERING_CAN_MAX_CHARGES) · Fıçı: $nextBarrel/$GARDEN_BARREL_CAPACITY"
    } else {
        viewModelScope.launch {
            repository?.updateRoomExpansionFields(
                chat.id,
                mapOf(
                    "gardenBarrelWater" to nextBarrel,
                    "gardenLastAction" to "$actorName ibriğini doldurdu"
                )
            )?.onSuccess {
                _gardenMessage.value = "İbrik dolduruldu ($nextCan/$WATERING_CAN_MAX_CHARGES) · Fıçı: $nextBarrel/$GARDEN_BARREL_CAPACITY"
            }
        }
    }
    return true
}

fun GardenViewModel.consumeGardenWaterCharge(chat: ChatRoom, selfAvatar: GardenAvatar, actorName: String): Boolean {
    val currentCan = selfAvatar.gardenWaterCharges.coerceIn(0L, WATERING_CAN_MAX_CHARGES)
    if (currentCan > 0L) {
        val nextCan = (currentCan - 1L).coerceAtLeast(0L)
        syncAvatar(
            chat = chat,
            displayName = actorName,
            avatarId = selfAvatar.avatarId,
            offlineRoutine = selfAvatar.offlineRoutine,
            posX = selfAvatar.posX,
            posY = selfAvatar.posY,
            facingLeft = selfAvatar.facingLeft,
            activeAction = "water",
            zone = selfAvatar.zone,
            gardenWaterCharges = nextCan
        )
        if (nextCan == 0L) {
            _gardenMessage.value = if (chat.gardenBarrelWater > 0L) {
                "İbrik boşaldı (0/$WATERING_CAN_MAX_CHARGES)! Bahçe fıçısından tekrar doldur."
            } else {
                "İbrik ve bahçe fıçısı boş! Kuyudan su getirip fıçıyı doldur."
            }
        }
        return true
    }
    _gardenMessage.value = if (chat.gardenBarrelWater > 0L) {
        "İbrik boş (0/$WATERING_CAN_MAX_CHARGES)! Sulamak için bahçe fıçısından doldur."
    } else {
        "İbrik ve bahçe fıçısı boş! Kuyudan su kovası alıp fıçıyı doldur."
    }
    return false
}

fun GardenViewModel.consumeKitchenWaterCharge(chat: ChatRoom, selfAvatar: GardenAvatar, actorName: String): Boolean {
    // Shared kitchen water barrel auto-used when filled; otherwise user carries water with bucket from well!
    if (chat.kitchenBarrelWater > 0L) {
        val nextBarrel = (chat.kitchenBarrelWater - 1L).coerceAtLeast(0L)
        if (isTesterMode) {
            mutateLocalChat { it.copy(kitchenBarrelWater = nextBarrel) }
        } else {
            viewModelScope.launch {
                repository?.updateRoomExpansionFields(chat.id, mapOf("kitchenBarrelWater" to nextBarrel))
            }
        }
        return true
    }
    _gardenMessage.value = "Mutfak su fıçısı boş! Kuyudan su kovası alıp fıçıyı doldur."
    return false
}

fun GardenViewModel.fellForestTree(
    chat: ChatRoom,
    treeId: String,
    actorName: String,
    onResult: (Boolean) -> Unit = {}
) {
    val nowMs = System.currentTimeMillis()
    val raw = chat.forestCutData[treeId] ?: 0L
    if (Farm3DWorld.isForestTreeStump(raw, nowMs)) {
        _gardenMessage.value = "Bu ağaç henüz büyüyor."
        onResult(false)
        return
    }
    if (Farm3DWorld.isForestTreeFallen(raw)) {
        onResult(true)
        return
    }
    val fallenStamp = -nowMs.coerceAtLeast(1L)
    val nextCut = chat.forestCutData.toMutableMap().apply { this[treeId] = fallenStamp }
    if (isTesterMode) {
        mutateLocalChat { it.copy(forestCutData = nextCut) }
        _gardenMessage.value = "Ağaç devrildi! Oduna bölmek için yere düşen ağaca tekrar tıkla."
        onResult(true)
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "forestCutData.$treeId" to fallenStamp,
                "gardenLastAction" to "$actorName ormandan ağaç devirdi"
            )
        )?.onSuccess {
            _gardenMessage.value = "Ağaç devrildi! Oduna bölmek için yere düşen ağaca tekrar tıkla."
            onResult(true)
        }?.onFailure { err ->
            val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
            _gardenMessage.value = if (detail != null) "Ağaç devrilemedi: $detail" else "Ağaç devrilemedi"
            onResult(false)
        }
    }
}

fun GardenViewModel.chopForestTree(
    chat: ChatRoom,
    treeId: String,
    actorName: String,
    onResult: (Boolean) -> Unit = {}
) {
    val nowMs = System.currentTimeMillis()
    val regrowAt = chat.forestCutData[treeId] ?: 0L
    if (Farm3DWorld.isForestTreeStump(regrowAt, nowMs)) {
        _gardenMessage.value = "Bu ağaç henüz büyüyor."
        onResult(false)
        return
    }
    val treeScale = Farm3DWorld.FOREST_TREES.firstOrNull { it.id == treeId }?.scale ?: 1.2f
    val logsGained = Farm3DWorld.forestLogYield(treeScale)
    val logKey = "$FOREST_LOG_KEY_PREFIX$treeId"
    val nextGenPacked = com.example.data.model.withIncrementedForestTreeGen(chat.forestCutData, treeId)
    val genKey = com.example.data.model.FOREST_TREE_GEN_KEY
    val nextCut = chat.forestCutData.toMutableMap().apply {
        this[treeId] = nowMs + FOREST_REGROWTH_MS
        this[logKey] = ((this[logKey] ?: 0L) + logsGained).coerceAtMost(8L)
        this[genKey] = nextGenPacked
    }
    if (isTesterMode) {
        mutateLocalChat { it.copy(forestCutData = nextCut) }
        bumpLocalReward(4L, 14L, "$actorName ormandan ağaç kesti ($logsGained odun yerde)")
        _gardenMessage.value = "$logsGained odun yere düştü! El arabasıyla yükleyip odunluğa taşı."
        onResult(true)
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "forestCutData.$treeId" to nextCut.getValue(treeId),
                "forestCutData.$logKey" to nextCut.getValue(logKey),
                "forestCutData.$genKey" to nextGenPacked,
                "gardenLastAction" to "$actorName ormandan ağaç kesti ($logsGained odun yerde)"
            )
        )?.onSuccess {
            _gardenMessage.value = "$logsGained odun yere düştü! El arabasıyla yükleyip odunluğa taşı."
            onResult(true)
        }?.onFailure { err ->
            val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
            _gardenMessage.value = if (detail != null) "Ağaç kesimi kaydedilemedi: $detail" else "Ağaç kesimi kaydedilemedi"
            onResult(false)
        }
    }
}

fun GardenViewModel.pickupForestLogs(
    chat: ChatRoom,
    treeId: String,
    maxToLoad: Int,
    actorName: String,
    onLoaded: (Int) -> Unit
) {
    if (maxToLoad <= 0) {
        _gardenMessage.value = "El arabası dolu! Önce odunluğa boşalt."
        onLoaded(0)
        return
    }
    val logKey = "$FOREST_LOG_KEY_PREFIX$treeId"
    val onGround = (chat.forestCutData[logKey] ?: 0L).toInt()
    if (onGround <= 0) {
        _gardenMessage.value = "Burada yüklenecek odun kalmadı."
        onLoaded(0)
        return
    }
    val loaded = minOf(onGround, maxToLoad)
    val remaining = onGround - loaded
    val nextCut = chat.forestCutData.toMutableMap().apply {
        if (remaining <= 0) remove(logKey) else this[logKey] = remaining.toLong()
    }
    if (isTesterMode) {
        mutateLocalChat { it.copy(forestCutData = nextCut) }
        onLoaded(loaded)
        _gardenMessage.value = "$loaded odun el arabasına yüklendi!"
        return
    }
    viewModelScope.launch {
        val result = repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "forestCutData.$logKey" to remaining.toLong(),
                "gardenLastAction" to "$actorName $loaded odunu el arabasına yükledi"
            )
        )
        if (result?.isSuccess == true) {
            onLoaded(loaded)
            _gardenMessage.value = "$loaded odun el arabasına yüklendi!"
        } else { onLoaded(0); _gardenMessage.value = "Odun yüklenemedi." }
    }
}

fun GardenViewModel.depositLogsToWoodshed(
    chat: ChatRoom,
    count: Int,
    actorName: String,
    onDeposited: (Int) -> Unit
) {
    if (count <= 0) { onDeposited(0); return }
    val space = (WOODSHED_CAPACITY - chat.woodshedLogCount).toInt().coerceAtLeast(0)
    if (space <= 0) {
        _gardenMessage.value = "Odunluk zaten tamamen dolu ($WOODSHED_CAPACITY/$WOODSHED_CAPACITY)."
        onDeposited(0)
        return
    }
    val stored = minOf(count, space)
    val nextLogs = (chat.woodshedLogCount + stored.toLong()).coerceAtMost(WOODSHED_CAPACITY)
    if (isTesterMode) {
        mutateLocalChat { it.copy(woodshedLogCount = nextLogs) }
        bumpLocalReward(stored * 2L, stored * 4L, "$actorName $stored odun odunluğa boşalttı")
        onDeposited(stored)
        _gardenMessage.value = "$stored odun odunluğa boşaltıldı! ($nextLogs/$WOODSHED_CAPACITY)"
        return
    }
    viewModelScope.launch {
        val result = repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "woodshedLogCount" to nextLogs,
                "gardenLastAction" to "$actorName $stored odun odunluğa boşalttı"
            )
        )
        if (result?.isSuccess == true) {
            onDeposited(stored)
            _gardenMessage.value = "$stored odun odunluğa boşaltıldı! ($nextLogs/$WOODSHED_CAPACITY)"
        } else { onDeposited(0); _gardenMessage.value = "Odunlar boşaltılamadı." }
    }
}

fun GardenViewModel.setParkedWheelbarrowLogs(chat: ChatRoom, count: Int) {
    val clamped = count.coerceIn(0, 8)
    val nextCut = chat.forestCutData.toMutableMap().apply {
        if (clamped <= 0) remove(com.example.data.model.WHEELBARROW_LOGS_KEY)
        else this[com.example.data.model.WHEELBARROW_LOGS_KEY] = clamped.toLong()
    }
    if (isTesterMode) {
        mutateLocalChat { it.copy(forestCutData = nextCut) }
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf("forestCutData.${com.example.data.model.WHEELBARROW_LOGS_KEY}" to clamped.toLong())
        )
    }
}

fun GardenViewModel.loadFireplaceWood(chat: ChatRoom, actorName: String) {
    if (chat.woodshedLogCount <= 0L) {
        _gardenMessage.value = "Odunluk boş! Yan ormandan ağaç kes."
        return
    }
    if (chat.fireplaceWoodLevel >= FIREPLACE_MAX_WOOD) {
        _gardenMessage.value = "Şömine zaten ağzına kadar dolu ve sıcacık."
        return
    }
    val nextWood = (chat.woodshedLogCount - 1L).coerceAtLeast(0L)
    val nextFire = (chat.fireplaceWoodLevel + 2L).coerceAtMost(FIREPLACE_MAX_WOOD)
    if (isTesterMode) {
        mutateLocalChat { it.copy(woodshedLogCount = nextWood, fireplaceWoodLevel = nextFire) }
        bumpLocalReward(3L, 8L, "$actorName şömineye odun attı")
        _gardenMessage.value = "Şömine harlandı! Ev artık sıcacık."
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "woodshedLogCount" to nextWood,
                "fireplaceWoodLevel" to nextFire,
                "gardenLastAction" to "$actorName şömineye odun attı"
            )
        )?.onSuccess {
            _gardenMessage.value = "Şömine harlandı! Ev artık sıcacık."
        }
    }
}

fun GardenViewModel.toggleHouseLights(chat: ChatRoom, nextOn: Boolean, actorName: String) {
    val msg = if (nextOn) "Ev ışığı açıldı." else "Ev ışığı kapatıldı."
    val actionText = if (nextOn) "$actorName ev ışığını açtı" else "$actorName ev ışığını kapattı"
    if (isTesterMode) {
        mutateLocalChat { it.copy(houseLightsOn = nextOn) }
        _gardenMessage.value = msg
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "houseLightsOn" to nextOn,
                "gardenLastAction" to actionText
            )
        )?.onSuccess {
            _gardenMessage.value = msg
        }
    }
}

fun GardenViewModel.clearYardPile(chat: ChatRoom, pileId: String, kindLabel: String, actorName: String) {
    if (pileId in chat.clearedPileIds) return
    val nextCleared = (chat.clearedPileIds + pileId).distinct().takeLast(32)
    if (isTesterMode) {
        mutateLocalChat { it.copy(clearedPileIds = nextCleared) }
        bumpLocalReward(6L, 12L, "$actorName $kindLabel yığınını temizledi")
        _gardenMessage.value = "$kindLabel temizlendi! (+6 parıltı · +12 XP)"
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "clearedPileIds" to nextCleared,
                "gardenLastAction" to "$actorName $kindLabel temizledi"
            )
        )?.onSuccess {
            _gardenMessage.value = "$kindLabel temizlendi! (+6 parıltı · +12 XP)"
        }
    }
}

fun GardenViewModel.startCookingJob(
    chat: ChatRoom,
    recipe: KitchenRecipe,
    selfAvatar: GardenAvatar,
    actorName: String,
    durationSec: Long = com.example.data.model.DEFAULT_COOKING_DURATION_SEC,
    allowSparkleFallback: Boolean = true
) {
    val level = FarmLifeCatalog.levelFromXp(chat.gardenXp).first
    if (level < recipe.unlockLevel) {
        _gardenMessage.value = "Bu tarif için Çiftlik Sv. ${recipe.unlockLevel} gerekli."
        return
    }
    // Consume 1 kitchen water charge (prefers shared barrel first!)
    if (!consumeKitchenWaterCharge(chat, selfAvatar, actorName)) return

    val pantry = chat.gardenPantry.toMutableMap()
    var sparkleFallbackCost = 0L
    val missingItems = mutableListOf<String>()
    for ((key, need) in recipe.ingredients) {
        val have = pantry[key] ?: 0L
        if (have >= need) {
            pantry[key] = (have - need).coerceAtLeast(0L)
        } else {
            val deficit = need - have
            pantry[key] = 0L
            if (allowSparkleFallback && (recipe.id == "popcorn" || recipe.id == "lavender_tea")) {
                sparkleFallbackCost += deficit * 10L
            } else {
                missingItems.add(FarmLifeCatalog.ingredientLabel(key))
            }
        }
    }
    if (missingItems.isNotEmpty()) {
        _gardenMessage.value = "Eksik malzeme: ${missingItems.joinToString(", ")}"
        return
    }
    if (sparkleFallbackCost > 0L && chat.gardenSparkles < sparkleFallbackCost) {
        _gardenMessage.value = "Tarladan malzeme yok; $sparkleFallbackCost Parıltı gerekli."
        return
    }

    val servesOnTable = recipe.id == "popcorn" || recipe.id == "lavender_tea"
    val job = ActiveCookingJob(
        id = "cook_${UUID.randomUUID().toString().take(8)}",
        recipeId = recipe.id,
        label = recipe.name,
        finishAtMs = System.currentTimeMillis() + durationSec * 1000L,
        servesOnTable = servesOnTable
    )
    val nextJobs = (chat.activeCookingData + job.encode()).takeLast(6)
    val nextSparkles = (chat.gardenSparkles - sparkleFallbackCost).coerceAtLeast(0L)
    val fallbackNote = if (sparkleFallbackCost > 0L) " (-$sparkleFallbackCost Parıltı)" else ""

    if (isTesterMode) {
        mutateLocalChat {
            it.copy(
                gardenPantry = pantry,
                gardenSparkles = nextSparkles,
                activeCookingData = nextJobs
            )
        }
        _gardenMessage.value = "${recipe.name} ocağa kondu (~${durationSec} sn)$fallbackNote. Beklemeden gezebilirsin!"
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "gardenPantry" to pantry,
                "gardenSparkles" to nextSparkles,
                "activeCookingData" to nextJobs,
                "gardenLastAction" to "$actorName ocakta ${recipe.name} başlattı"
            )
        )?.onSuccess {
            _gardenMessage.value = "${recipe.name} ocağa kondu (~${durationSec} sn)$fallbackNote. Beklemeden gezebilirsin!"
        }
    }
}

fun GardenViewModel.tickCookingJobs(chat: ChatRoom, nowMs: Long = System.currentTimeMillis()) {
    if (chat.activeCookingData.isEmpty()) return
    val decoded = chat.activeCookingData.mapNotNull { ActiveCookingJob.decode(it) }
    val done = decoded.filter { nowMs >= it.finishAtMs }
    if (done.isEmpty()) return
    val remaining = decoded.filter { nowMs < it.finishAtMs }.map { it.encode() }

    val readyList = chat.readyMealsData.mapNotNull { com.example.data.model.ReadyMeal.decode(it) }.toMutableList()
    var sparkleBonus = 0L
    var xpBonus = 0L
    for (job in done) {
        val recipe = FarmLifeCatalog.recipes.firstOrNull { it.id == job.recipeId }
        sparkleBonus += recipe?.rewardSparkles ?: 20L
        xpBonus += recipe?.rewardXp ?: 25L
        readyList.add(
            com.example.data.model.ReadyMeal(
                id = "meal_${job.id}",
                recipeId = job.recipeId,
                label = job.label
            )
        )
    }
    val nextReadyRaw = readyList.map { it.encode() }.takeLast(6)
    val names = done.joinToString(", ") { it.label }
    val readyText = "$names pişti! Ocağa dokunup servis edebilirsin."
    _readyMealNotification.value = readyText

    if (isTesterMode) {
        mutateLocalChat { it.copy(activeCookingData = remaining, readyMealsData = nextReadyRaw) }
        bumpLocalReward(sparkleBonus, xpBonus, readyText, questId = "cook_1")
        return
    }
    viewModelScope.launch {
        val newXp = chat.gardenXp + xpBonus
        val newLevel = FarmLifeCatalog.levelFromXp(newXp).first
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "activeCookingData" to remaining,
                "readyMealsData" to nextReadyRaw,
                "gardenSparkles" to (chat.gardenSparkles + sparkleBonus),
                "gardenXp" to newXp,
                "gardenLevel" to newLevel,
                "gardenLastAction" to readyText
            )
        )
    }
}

fun GardenViewModel.serveReadyMeal(
    chat: ChatRoom,
    readyMealId: String,
    targetId: String,
    actorName: String
): Boolean {
    if (targetId !in com.example.data.model.ServedMeal.VALID_TARGETS) return false
    val readyList = chat.readyMealsData.mapNotNull { com.example.data.model.ReadyMeal.decode(it) }.toMutableList()
    val idx = readyList.indexOfFirst { it.id == readyMealId }
    if (idx < 0) return false
    val meal = readyList.removeAt(idx)
    val nextReadyRaw = readyList.map { it.encode() }
    val servedList = chat.servedMealsData.mapNotNull { com.example.data.model.ServedMeal.decode(it) }.toMutableList()
    servedList.add(
        com.example.data.model.ServedMeal(
            id = "srv_${UUID.randomUUID().toString().take(8)}",
            recipeId = meal.recipeId,
            label = meal.label,
            target = targetId,
            servings = 3
        )
    )
    val nextServedRaw = servedList.map { it.encode() }.takeLast(12)
    val tableList = chat.coffeeTableItems.mapNotNull { CoffeeTableTreat.decode(it) }.toMutableList()
    if (targetId == "coffee_table" && (meal.recipeId == "popcorn" || meal.recipeId == "lavender_tea")) {
        val kind = if (meal.recipeId == "popcorn") "popcorn" else "tea"
        val existingIdx = tableList.indexOfFirst { it.kind == kind }
        if (existingIdx >= 0) {
            tableList[existingIdx] = tableList[existingIdx].copy(servings = (tableList[existingIdx].servings + 3).coerceAtMost(9))
        } else {
            tableList.add(CoffeeTableTreat("treat_$kind", kind, 3))
        }
    }
    val nextTableRaw = tableList.map { it.encode() }.takeLast(6)
    val whereLabel = when (targetId) {
        "dining_table" -> "yemek masasına"
        "kitchen_counter" -> "amerikan mutfak tezgahına"
        "kitchen_bar" -> "amerikan bara"
        "coffee_table" -> "sehpaya"
        else -> "buzdolabına"
    }
    val msg = "${meal.label} $whereLabel bırakıldı!"
    if (isTesterMode) {
        mutateLocalChat { it.copy(readyMealsData = nextReadyRaw, servedMealsData = nextServedRaw, coffeeTableItems = nextTableRaw) }
        _gardenMessage.value = msg
        return true
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "readyMealsData" to nextReadyRaw,
                "servedMealsData" to nextServedRaw,
                "coffeeTableItems" to nextTableRaw,
                "gardenLastAction" to "$actorName: $msg"
            )
        )?.onSuccess { _gardenMessage.value = msg }
    }
    return true
}

fun GardenViewModel.consumeServedMeal(chat: ChatRoom, targetId: String, actorName: String): Boolean {
    val list = chat.servedMealsData.mapNotNull { com.example.data.model.ServedMeal.decode(it) }.toMutableList()
    val idx = list.indexOfFirst { it.target == targetId && it.servings > 0 }
    if (idx < 0) return false
    val cur = list[idx]
    val next = cur.copy(servings = cur.servings - 1)
    if (next.servings <= 0) list.removeAt(idx) else list[idx] = next
    val raw = list.map { it.encode() }
    val msg = "${cur.label} afiyetle yeniyor!"
    if (isTesterMode) {
        mutateLocalChat { it.copy(servedMealsData = raw) }
        _gardenMessage.value = msg
        return true
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf("servedMealsData" to raw, "gardenLastAction" to "$actorName: $msg")
        )?.onSuccess { _gardenMessage.value = msg }
    }
    return true
}

fun GardenViewModel.setTvOn(chat: ChatRoom, nextOn: Boolean, actorName: String) {
    val msg = if (nextOn) "TV açıldı." else "TV kapatıldı."
    if (isTesterMode) {
        mutateLocalChat { it.copy(tvOn = nextOn) }
        _gardenMessage.value = msg
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf("tvOn" to nextOn, "gardenLastAction" to "$actorName: $msg")
        )?.onSuccess { _gardenMessage.value = msg }
    }
}

fun GardenViewModel.toggleSprinkler(chat: ChatRoom, sprinklerId: String, actorName: String): Boolean {
    val offSet = chat.sprinklerOffIds.toMutableSet()
    val turningOn = sprinklerId in offSet
    if (turningOn) offSet.remove(sprinklerId) else offSet.add(sprinklerId)
    val nextOff = offSet.toList().takeLast(32)
    val msg = if (turningOn) "Bahçe fıskiyesi açıldı." else "Bahçe fıskiyesi kapatıldı."
    if (isTesterMode) {
        mutateLocalChat { it.copy(sprinklerOffIds = nextOff) }
        _gardenMessage.value = msg
        return turningOn
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf("sprinklerOffIds" to nextOff, "gardenLastAction" to "$actorName: $msg")
        )?.onSuccess { _gardenMessage.value = msg }
    }
    return turningOn
}

fun GardenViewModel.toggleWindowOpen(chat: ChatRoom, windowKey: String, actorName: String): Boolean {
    val openSet = chat.openWindowKeys.toMutableList()
    val nowOpen = if (windowKey in openSet) {
        openSet.removeAll { it == windowKey }
        false
    } else {
        openSet.add(windowKey)
        true
    }
    val nextList = openSet.distinct().takeLast(com.example.data.model.ModularWindowGeometry.MAX_OPEN_WINDOW_KEYS)
    val msg = if (nowOpen) "Pencere açıldı." else "Pencere kapatıldı."
    if (isTesterMode) {
        mutateLocalChat { it.copy(openWindowKeys = nextList) }
        _gardenMessage.value = msg
        return nowOpen
    }
    viewModelScope.launch {
        repository?.toggleWindowOpenAtomic(chat.id, windowKey, actorName)
            ?.onSuccess { opened ->
                _gardenMessage.value = if (opened) "Pencere açıldı." else "Pencere kapatıldı."
            }
            ?.onFailure { err ->
                _gardenMessage.value = err.message ?: "Pencere durumu güncellenemedi."
            }
    }
    return nowOpen
}

fun GardenViewModel.toggleModularWindowGroup(
    chat: ChatRoom,
    wallId: String,
    windowIndex: Int,
    groupIndex: Int,
    actorName: String
): Boolean {
    if (groupIndex < 0) return false
    val walls = editableWallList(chat).mapNotNull { HouseWallSegment.decode(it) }
    val preview = com.example.data.model.ModularWindowGeometry.computeAtomicWindowToggle(
        walls = walls,
        currentOpenKeys = chat.openWindowKeys,
        wallId = wallId,
        windowIndex = windowIndex,
        groupIndex = groupIndex
    ) ?: return false
    if (isTesterMode) {
        mutateLocalChat { it.copy(openWindowKeys = preview.nextKeys) }
        _gardenMessage.value = preview.actionMessage
        return preview.nowOpen
    }
    val defaultFallback = Farm3DWorld.shiftedDefaultHouseWalls(
        chat.houseOffsetX.toFloat(),
        chat.houseOffsetZ.toFloat(),
        chat.roomWallColors
    )
    viewModelScope.launch {
        repository?.toggleModularWindowGroupAtomic(
            chatId = chat.id,
            wallId = wallId,
            windowIndex = windowIndex,
            groupIndex = groupIndex,
            actorName = actorName,
            defaultWallsFallback = defaultFallback
        )?.onSuccess { committed ->
            _gardenMessage.value = committed.actionMessage
        }?.onFailure { err ->
            _gardenMessage.value = err.message ?: "Pencere durumu kaydedilemedi; tekrar dene."
        }
    }
    return preview.nowOpen
}

fun GardenViewModel.toggleCurtainOpen(chat: ChatRoom, curtainId: String, actorName: String): Boolean {
    val openSet = chat.openCurtainIds.toMutableSet()
    val nowOpen = if (curtainId in openSet) { openSet.remove(curtainId); false } else { openSet.add(curtainId); true }
    val nextList = openSet.toList().takeLast(48)
    val msg = if (nowOpen) "Perde açıldı." else "Perde kapatıldı."
    if (isTesterMode) {
        mutateLocalChat { it.copy(openCurtainIds = nextList) }
        _gardenMessage.value = msg
        return nowOpen
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf("openCurtainIds" to nextList, "gardenLastAction" to "$actorName: $msg")
        )?.onSuccess { _gardenMessage.value = msg }
    }
    return nowOpen
}

/// Yeni Paket Faz 2 — öğe bazlı cihaz/kapak/çekmece/lamba aç-kapa durumu.
/// `retro_fridge` eski global `fridgeOpen` akışında kalır (geriye dönük uyumlu);
/// bu aksiyon [com.example.data.model.OpenPropCatalog] kapsamındaki yeni öğeler içindir.
fun GardenViewModel.togglePropOpen(
    chat: ChatRoom,
    decorId: String,
    accessoryId: String,
    actorName: String
): Boolean {
    val spec = com.example.data.model.OpenPropCatalog.specFor(accessoryId) ?: return false
    val nowOpen = decorId !in chat.openPropIds.toSet()
    val nextList = com.example.data.model.OpenPropCatalog.toggleMembership(chat.openPropIds, decorId)
    val msg = com.example.data.model.OpenPropCatalog.messageFor(spec, nowOpen)
    if (isTesterMode) {
        mutateLocalChat { it.copy(openPropIds = nextList) }
        _gardenMessage.value = msg
        return nowOpen
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf("openPropIds" to nextList, "gardenLastAction" to "$actorName: $msg")
        )?.onSuccess { _gardenMessage.value = msg }
    }
    return nowOpen
}

fun GardenViewModel.toggleFenceGate(
    chat: ChatRoom,
    gateId: String,
    actorName: String
): Boolean {
    val current = chat.openGateIds.toSet()
    val nowOpen = gateId !in current
    val nextList = if (nowOpen) {
        (chat.openGateIds + gateId).distinct().takeLast(64)
    } else {
        chat.openGateIds.filterNot { it == gateId }
    }
    val msg = if (nowOpen) "Çit kapısı açıldı." else "Çit kapısı kapatıldı."
    if (isTesterMode) {
        mutateLocalChat { it.copy(openGateIds = nextList) }
        _gardenMessage.value = msg
        return nowOpen
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "openGateIds" to nextList,
                "gardenLastAction" to "$actorName: $msg"
            )
        )?.onSuccess { _gardenMessage.value = msg }
    }
    return nowOpen
}

fun GardenViewModel.setFridgeOpen(chat: ChatRoom, nextOpen: Boolean, actorName: String) {
    val msg = if (nextOpen) "Buzdolabı açıldı." else "Buzdolabı kapatıldı."
    if (isTesterMode) {
        mutateLocalChat { it.copy(fridgeOpen = nextOpen) }
        _gardenMessage.value = msg
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf("fridgeOpen" to nextOpen, "gardenLastAction" to "$actorName: $msg")
        )?.onSuccess { _gardenMessage.value = msg }
    }
}

fun GardenViewModel.commitWallPaintDraft(
    chat: ChatRoom,
    draftColors: Map<String, String>,
    draftStyles: Map<String, String>,
    changes: List<com.example.data.model.PendingWallFinish>,
    actorName: String,
    onCommitted: () -> Unit = {}
): Boolean {
    if (changes.isEmpty()) {
        _gardenMessage.value = "Kaydedilecek duvar değişikliği yok."
        return false
    }
    val cost = com.example.data.model.wallPaintCost(changes)
    if (chat.gardenSparkles < cost) {
        _gardenMessage.value = "Bu boya/döşeme için $cost Parıltı gerekli (mevcut: ${chat.gardenSparkles})."
        return false
    }
    val nextSparkles = (chat.gardenSparkles - cost).coerceAtLeast(0L)
    val mergedColors = chat.roomWallColors.toMutableMap().apply { putAll(draftColors) }
    val mergedStyles = chat.wallStylesData.toMutableMap().apply { putAll(draftStyles) }
    val msg = "${changes.size} duvar güncellendi (-$cost Parıltı)."
    if (isTesterMode) {
        mutateLocalChat {
            it.copy(
                roomWallColors = mergedColors,
                wallStylesData = mergedStyles,
                gardenSparkles = nextSparkles
            )
        }
        _gardenMessage.value = msg
        onCommitted()
        return true
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                "roomWallColors" to mergedColors,
                "wallStylesData" to mergedStyles,
                "gardenSparkles" to nextSparkles,
                "gardenLastAction" to "$actorName: $msg"
            )
        )?.onSuccess {
            _gardenMessage.value = msg
            onCommitted()
        }
    }
    return true
}

fun GardenViewModel.consumeCoffeeTableTreat(chat: ChatRoom, kind: String, actorName: String): Boolean {
    val treats = chat.coffeeTableItems.mapNotNull { CoffeeTableTreat.decode(it) }.toMutableList()
    val idx = treats.indexOfFirst { it.kind == kind && it.servings > 0 }
    if (idx < 0) {
        val label = if (kind == "popcorn") "Patlamış mısır" else "Sıcak çay"
        _gardenMessage.value = "Sehpada $label yok. Mutfakta pişirebilirsin!"
        return false
    }
    val updated = treats[idx].copy(servings = treats[idx].servings - 1)
    if (updated.servings <= 0) treats.removeAt(idx) else treats[idx] = updated
    val raw = treats.map { it.encode() }
    val msg = if (kind == "popcorn") "Sıcak patlamış mısır afiyetle yeniyor!" else "Sıcacık lavanta çayı yudumlanıyor."
    if (isTesterMode) {
        mutateLocalChat { it.copy(coffeeTableItems = raw) }
        _gardenMessage.value = msg
    } else {
        viewModelScope.launch {
            repository?.updateRoomExpansionFields(
                chat.id,
                mapOf(
                    "coffeeTableItems" to raw,
                    "gardenLastAction" to "$actorName: $msg"
                )
            )
        }
        _gardenMessage.value = msg
    }
    return true
}

fun GardenViewModel.claimTvRemote(chat: ChatRoom, uid: String) {
    if (chat.tvRemoteHolderUid.isNotBlank() && chat.tvRemoteHolderUid != uid) return
    if (isTesterMode) {
        mutateLocalChat { it.copy(tvRemoteHolderUid = uid) }
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(chat.id, mapOf("tvRemoteHolderUid" to uid))
    }
}

fun GardenViewModel.releaseTvRemote(chat: ChatRoom, uid: String) {
    if (chat.tvRemoteHolderUid != uid) return
    if (isTesterMode) {
        mutateLocalChat { it.copy(tvRemoteHolderUid = "") }
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(chat.id, mapOf("tvRemoteHolderUid" to ""))
    }
}

fun GardenViewModel.refillCornerBowl(chat: ChatRoom, kind: String, actorName: String) {
    val isFeed = kind == "feed"
    val field = if (isFeed) "cornerFeedBowlLevel" else "cornerWaterBowlLevel"
    val label = if (isFeed) "Köşe yem kabı dolduruldu!" else "Köşe su kabı taze suyla dolduruldu!"
    if (isTesterMode) {
        mutateLocalChat {
            if (isFeed) it.copy(cornerFeedBowlLevel = 1.0) else it.copy(cornerWaterBowlLevel = 1.0)
        }
        bumpLocalReward(4L, 8L, "$actorName: $label")
        _gardenMessage.value = "$label (+4 parıltı)"
        return
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf(
                field to 1.0,
                "gardenLastAction" to "$actorName: $label"
            )
        )?.onSuccess {
            _gardenMessage.value = "$label (+4 parıltı)"
        }
    }
}

/** Validates a wall placed on Floor 2 against garden bounds and existing Floor-2 slab tiles. */
fun validateFloor2WallPlacement(
    x0: Float,
    z0: Float,
    x1: Float,
    z1: Float,
    houseFloorsData: Map<String, String>
): Farm3DWorld.WallValidationResult {
    val len = kotlin.math.hypot(x1 - x0, z1 - z0)
    if (len < 0.48f) return Farm3DWorld.WallValidationResult(false, "Duvar en az 0.5 m olmalı.")
    val slabCells = houseFloorsData.entries.mapNotNull { (k, style) ->
        if (style == com.example.data.model.REMOVED_FLOOR_STYLE) return@mapNotNull null
        val p = com.example.data.model.parseFloorTileKey(k) ?: return@mapNotNull null
        if (p.floor >= 2) (p.gx to p.gz) else null
    }.toSet()
    if (slabCells.isEmpty()) {
        return Farm3DWorld.WallValidationResult(false, "Önce 2. kat zemini ekle.")
    }
    fun touchesSlab(px: Float, pz: Float): Boolean {
        val gx = kotlin.math.floor(px).toInt()
        val gz = kotlin.math.floor(pz).toInt()
        // Allow perimeter walls sitting directly on the outer edge of a slab cell
        for (dx in -1..0) {
            for (dz in -1..0) {
                val cx = if (kotlin.math.abs(px - kotlin.math.round(px)) < 0.25f) gx + dx else gx
                val cz = if (kotlin.math.abs(pz - kotlin.math.round(pz)) < 0.25f) gz + dz else gz
                if ((cx to cz) in slabCells) return true
            }
        }
        return false
    }
    val steps = (len / 0.25f).toInt().coerceAtLeast(3)
    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat()
        val px = x0 + (x1 - x0) * t
        val pz = z0 + (z1 - z0) * t
        if (px < -13.9f || px > 13.9f || pz < -12.7f || pz > 12.7f) {
            return Farm3DWorld.WallValidationResult(false, "Bahçe çitinin dışına duvar çekilemez.")
        }
        if (!touchesSlab(px, pz)) {
            return Farm3DWorld.WallValidationResult(false, "2. kat duvarı zemin üzerine çekilmeli.")
        }
    }
    return Farm3DWorld.WallValidationResult(true)
}

fun GardenViewModel.commitCustomWall(
    chat: ChatRoom,
    x0: Float,
    z0: Float,
    x1: Float,
    z1: Float,
    mode: BuildToolMode,
    decorItems: List<GardenDecor>,
    plots: List<GardenPlot>,
    actorName: String,
    floor: Int = 1,
    onCommitted: () -> Unit = {}
) {
    val safeFloor = floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
    val hox = chat.houseOffsetX.toFloat()
    val hoz = chat.houseOffsetZ.toFloat()
    val box = chat.barnOffsetX.toFloat()
    val boz = chat.barnOffsetZ.toFloat()
    Farm3DWorld.activeHouseOffsetX = hox
    Farm3DWorld.activeHouseOffsetZ = hoz
    Farm3DWorld.activeBarnOffsetX = box
    Farm3DWorld.activeBarnOffsetZ = boz

    val baseList = editableWallList(chat)
    val existingDecoded = baseList
        .filterNot { it == BASE_WALLS_INIT_MARKER }
        .mapNotNull { HouseWallSegment.decode(it) }
    val snapped = com.example.ui.farm3d.FarmWallGeometry.snapWallEndpoints(
        x0 = x0, z0 = z0, x1 = x1, z1 = z1,
        existingWalls = existingDecoded,
        floor = safeFloor
    )
    val sx0 = snapped.x0; val sz0 = snapped.z0; val sx1 = snapped.x1; val sz1 = snapped.z1
    val validation = if (safeFloor >= 2) {
        validateFloor2WallPlacement(sx0, sz0, sx1, sz1, chat.houseFloorsData)
    } else {
        Farm3DWorld.validateWallPlacement(sx0, sz0, sx1, sz1, decorItems, plots)
    }
    if (!validation.valid) {
        _gardenMessage.value = validation.reason
        return
    }
    val opening = when (mode) {
        BuildToolMode.DOOR_WALL -> "door"
        BuildToolMode.WINDOW_WALL -> "window"
        else -> "none"
    }
    val barrierStyle = mode.barrierStyleId
    val isOutdoorBarrier = barrierStyle != "wall"
    val costSparkles = if (isOutdoorBarrier) 3L else 6L
    if (chat.gardenSparkles < costSparkles) {
        val label = if (isOutdoorBarrier) mode.label else "Duvar"
        _gardenMessage.value = "$label için $costSparkles Parıltı gerekli."
        return
    }
    val inheritedHeight = if (isOutdoorBarrier) {
        HouseWallSegment.naturalHeightForStyle(barrierStyle)
    } else {
        com.example.ui.farm3d.FarmWallGeometry.connectedWallHeightForNewWall(
            snapped = snapped,
            existingWalls = existingDecoded,
            floor = safeFloor
        )
    }
    val initialOpenings = when (opening) {
        "window" -> {
            val wid = com.example.data.model.ModularWindowGeometry.ensureStableWindowId("")
            listOf(
                com.example.data.model.WallOpening(
                    kind = "window",
                    offset = 0.5f,
                    customSpec = com.example.data.model.ModelCustomSpec(
                        windowSpec = com.example.data.model.WindowSpec(stableId = wid)
                    ).encode()
                )
            )
        }
        "door" -> listOf(com.example.data.model.WallOpening("door", 0.5f))
        else -> emptyList()
    }
    val seg = HouseWallSegment(
        id = "w_${UUID.randomUUID().toString().take(8)}",
        x0 = minOf(sx0, sx1), z0 = minOf(sz0, sz1), x1 = maxOf(sx0, sx1), z1 = maxOf(sz0, sz1),
        opening = if (isOutdoorBarrier) "none" else opening,
        colorId = "cream",
        isExterior = true,
        openings = if (isOutdoorBarrier) emptyList() else initialOpenings,
        floor = safeFloor,
        height = inheritedHeight,
        style = barrierStyle
    )
    val mergedDecoded = com.example.ui.farm3d.FarmWallGeometry.mergeCollinearWalls(
        walls = existingDecoded + seg,
        targetWallId = seg.id,
        preferExistingId = true
    )
    val mergedOccurred = mergedDecoded.size < existingDecoded.size + 1
    val nextWalls = buildList {
        add(BASE_WALLS_INIT_MARKER)
        addAll(mergedDecoded.map { it.encode() })
    }.take(260)
    val nextFloors = chat.houseFloorsData.toMutableMap()
    var newConcreteCount = 0
    if (safeFloor == 1 && !isOutdoorBarrier) {
        val enclosedCells = Farm3DWorld.computeEnclosedConcreteCells(mergedDecoded.filter { it.floor <= 1 && !it.isOutdoorBarrier }, hox, hoz, box, boz)
        for ((cx, cz) in enclosedCells) {
            val key = "${kotlin.math.floor(cx).toInt()}_${kotlin.math.floor(cz).toInt()}"
            if (key !in nextFloors) {
                nextFloors[key] = "concrete"
                newConcreteCount++
            }
        }
    }
    val note = when {
        isOutdoorBarrier && mergedOccurred -> "${mode.label} uzatıldı (-$costSparkles Parıltı)."
        isOutdoorBarrier -> "${mode.label} çekildi (-$costSparkles Parıltı)."
        safeFloor >= 2 && mergedOccurred -> "2. kat duvarı mevcut duvarla birleştirildi (-$costSparkles Parıltı)."
        safeFloor >= 2 -> "2. kat duvarı inşa edildi (-$costSparkles Parıltı)."
        mergedOccurred -> "Duvar kenetlenip tek duvar olarak birleştirildi (-$costSparkles Parıltı)."
        newConcreteCount > 0 -> "Duvar eklendi! Kapalı alan düz betonla döşendi."
        else -> "Duvar inşa edildi (-$costSparkles Parıltı)."
    }
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseWallsData = nextWalls,
                houseFloorsData = nextFloors,
                gardenSparkles = (it.gardenSparkles - costSparkles).coerceAtLeast(0L)
            )
        }
        _gardenMessage.value = note
        onCommitted()
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(
            chat,
            mapOf(
                "houseWallsData" to nextWalls,
                "houseFloorsData" to nextFloors,
                "gardenSparkles" to (chat.gardenSparkles - costSparkles).coerceAtLeast(0L),
                "gardenLastAction" to "$actorName yeni duvar inşa etti"
            )
        )?.onSuccess {
            _gardenMessage.value = note
            onCommitted()
        }
    }
}

private fun editableWallList(chat: ChatRoom): MutableList<String> {
    return if (BASE_WALLS_INIT_MARKER in chat.houseWallsData) {
        mutableListOf(BASE_WALLS_INIT_MARKER).apply {
            val relocated = Farm3DWorld.relocateLegacyFrontDoor(chat.houseWallsData.mapNotNull { HouseWallSegment.decode(it) }).associateBy { it.id }
            addAll(chat.houseWallsData.filterNot { it == BASE_WALLS_INIT_MARKER }.map { raw ->
                HouseWallSegment.decode(raw)?.let { relocated[it.id]?.encode() } ?: raw
            })
        }
    } else {
        val base = Farm3DWorld.shiftedDefaultHouseWalls(
            chat.houseOffsetX.toFloat(),
            chat.houseOffsetZ.toFloat(),
            chat.roomWallColors
        )
        mutableListOf(BASE_WALLS_INIT_MARKER).apply {
            addAll(base.map { it.encode() })
            addAll(chat.houseWallsData)
        }
    }
}

fun GardenViewModel.demolishLastCustomWall(chat: ChatRoom) {
    val list = chat.houseWallsData.filterNot { it == BASE_WALLS_INIT_MARKER }
    if (list.isEmpty()) {
        _gardenMessage.value = "Kaldırılacak duvar yok."
        return
    }
    val lastId = HouseWallSegment.decode(list.last())?.id ?: ""
    demolishCustomWallById(chat, lastId)
}

private fun sanitizedOpenListForWalls(
    candidateKeys: Collection<String>,
    encodedWalls: List<String>
): List<String> {
    val decoded = encodedWalls
        .filterNot { it == BASE_WALLS_INIT_MARKER }
        .mapNotNull { HouseWallSegment.decode(it) }
    return com.example.data.model.ModularWindowGeometry.sanitizeOpenWindowKeys(
        openWindowKeys = candidateKeys,
        walls = decoded
    )
}

fun GardenViewModel.demolishCustomWallById(chat: ChatRoom, wallId: String) {
    val list = editableWallList(chat)
    val targetIdx = list.indexOfFirst { encoded ->
        encoded != BASE_WALLS_INIT_MARKER && HouseWallSegment.decode(encoded)?.id == wallId
    }
    if (targetIdx < 0) {
        _gardenMessage.value = "Bu duvar artık mevcut değil."
        return
    }
    val removedSeg = HouseWallSegment.decode(list[targetIdx])
    var nextKeys = chat.openWindowKeys.toSet()
    if (removedSeg != null) {
        val winOps = removedSeg.effectiveOpenings.filter { it.kind == "window" }.sortedBy { it.offset }
        for ((wIdx, op) in winOps.withIndex()) {
            val baseKey = com.example.data.model.ModularWindowGeometry.windowBaseKey(wallId, op, wIdx)
            nextKeys = com.example.data.model.ModularWindowGeometry.pruneStaleGroupKeys(nextKeys, baseKey, validGroupCount = 0)
            nextKeys = com.example.data.model.ModularWindowGeometry.pruneStaleGroupKeys(nextKeys, "$wallId:w:$wIdx", validGroupCount = 0)
        }
    }
    list.removeAt(targetIdx)
    val nextOpenList = sanitizedOpenListForWalls(nextKeys, list)
    val openChanged = nextOpenList != chat.openWindowKeys
    val isCustom = !wallId.startsWith("hw_")
    val refund = if (isCustom) 3L else 0L
    val msg = if (isCustom) "Seçilen duvar kaldırıldı (+3 Parıltı iade)." else "Ana ev duvarı kaldırıldı."
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseWallsData = list,
                openWindowKeys = if (openChanged) nextOpenList else it.openWindowKeys,
                gardenSparkles = it.gardenSparkles + refund
            )
        }
        _gardenMessage.value = msg
        return
    }
    val fields = mutableMapOf<String, Any>(
        "houseWallsData" to list,
        "gardenSparkles" to (chat.gardenSparkles + refund)
    )
    if (openChanged) fields["openWindowKeys"] = nextOpenList
    viewModelScope.launch {
        val res = updateTrackedStructure(chat, fields)
        if (res?.isSuccess == true) {
            _gardenMessage.value = msg
        }
    }
}

fun GardenViewModel.addOpeningToWall(
    chat: ChatRoom,
    wallId: String,
    kind: String,
    tNorm: Float,
    styleId: String = "",
    onAdded: () -> Unit = {}
) {
    if (kind != "door" && kind != "window") return
    val list = editableWallList(chat)
    val idx = list.indexOfFirst { encoded ->
        encoded != BASE_WALLS_INIT_MARKER && HouseWallSegment.decode(encoded)?.id == wallId
    }
    if (idx < 0) {
        _gardenMessage.value = "Bu duvar bulunamadı."
        return
    }
    val rawSeg = HouseWallSegment.decode(list[idx]) ?: return
    val (seg, migratedKeys) = if (kind == "window") {
        com.example.data.model.ModularWindowGeometry.migrateWallWindowsToStableIds(
            rawSeg,
            chat.openWindowKeys.toSet()
        )
    } else {
        rawSeg to chat.openWindowKeys.toSet()
    }
    val wallLen = seg.wallLength
    if (wallLen < com.example.data.model.WallOpeningGeometry.MIN_WALL_LENGTH_M) {
        _gardenMessage.value = "Bu duvar kapı veya pencere için çok kısa."
        return
    }
    val existing = seg.effectiveOpenings
    val validStyleId = com.example.data.model.OpeningStyleCatalog.validStyleId(kind, styleId)
    val initialCustomSpec = if (kind == "window") {
        val wid = com.example.data.model.ModularWindowGeometry.ensureStableWindowId("")
        com.example.data.model.ModelCustomSpec(
            windowSpec = com.example.data.model.WindowSpec(stableId = wid),
            openingStyle = validStyleId
        ).encode()
    } else if (validStyleId.isNotEmpty()) {
        com.example.data.model.ModelCustomSpec(openingStyle = validStyleId).encode()
    } else ""
    val candidate = com.example.data.model.WallOpening(kind, tNorm, customSpec = initialCustomSpec)
    val validOffset = com.example.ui.farm3d.validOpeningOffset(wallLen, tNorm, existing, candidate)
    if (validOffset == null) {
        _gardenMessage.value = "Bu noktada zaten bir kapı veya pencere var."
        return
    }
    val updated = seg.withOpenings(existing + candidate.copy(offset = validOffset))
    list[idx] = updated.encode()
    val nextOpenList = sanitizedOpenListForWalls(migratedKeys, list)
    val openChanged = nextOpenList != chat.openWindowKeys
    val label = if (kind == "door") "Kapı" else "Pencere"
    val msg = "$label duvara eklendi! (Bu duvarda toplam ${updated.effectiveOpenings.size})"
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseWallsData = list,
                openWindowKeys = if (openChanged) nextOpenList else it.openWindowKeys
            )
        }
        _gardenMessage.value = msg
        onAdded()
        return
    }
    val fields = mutableMapOf<String, Any>("houseWallsData" to list)
    if (openChanged) fields["openWindowKeys"] = nextOpenList
    viewModelScope.launch {
        val res = updateTrackedStructure(chat, fields)
        if (res?.isSuccess == true) {
            _gardenMessage.value = msg
            onAdded()
        }
    }
}

fun GardenViewModel.removeWallOpeningAt(chat: ChatRoom, wallId: String, offset: Float) {
    val list = editableWallList(chat)
    val index = list.indexOfFirst { HouseWallSegment.decode(it)?.id == wallId }
    if (index < 0) return
    val rawSeg = HouseWallSegment.decode(list[index]) ?: return
    val (seg, migratedKeys) = com.example.data.model.ModularWindowGeometry.migrateWallWindowsToStableIds(
        rawSeg,
        chat.openWindowKeys.toSet()
    )
    val openings = seg.effectiveOpenings
    val chosen = com.example.ui.farm3d.selectedOpeningIndex(openings, offset) ?: return
    val removed = openings[chosen]
    var nextKeys = migratedKeys
    if (removed.kind == "window") {
        val sortedWinIdx = openings.filter { it.kind == "window" }.sortedBy { it.offset }.indexOfFirst {
            kotlin.math.abs(it.offset - removed.offset) < 1e-4f && it.customSpec == removed.customSpec
        }.coerceAtLeast(0)
        val baseKey = com.example.data.model.ModularWindowGeometry.windowBaseKey(wallId, removed, sortedWinIdx)
        nextKeys = com.example.data.model.ModularWindowGeometry.pruneStaleGroupKeys(nextKeys, baseKey, validGroupCount = 0)
    }
    list[index] = seg.withOpenings(openings.filterIndexed { idx, _ -> idx != chosen }).encode()
    val nextOpenList = sanitizedOpenListForWalls(nextKeys, list)
    val openChanged = nextOpenList != chat.openWindowKeys
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseWallsData = list,
                openWindowKeys = if (openChanged) nextOpenList else it.openWindowKeys
            )
        }
        _gardenMessage.value = "Seçilen kapı/pencere kaldırıldı."
        return
    }
    val fields = mutableMapOf<String, Any>("houseWallsData" to list)
    if (openChanged) fields["openWindowKeys"] = nextOpenList
    viewModelScope.launch {
        val res = updateTrackedStructure(chat, fields)
        if (res?.isSuccess == true) {
            _gardenMessage.value = "Seçilen kapı/pencere kaldırıldı."
        }
    }
}

fun GardenViewModel.cycleWallOpeningById(
    chat: ChatRoom,
    wallId: String,
    onCycled: (String) -> Unit = {}
) {
    val list = editableWallList(chat)
    val idx = list.indexOfFirst { encoded ->
        encoded != BASE_WALLS_INIT_MARKER && HouseWallSegment.decode(encoded)?.id == wallId
    }
    if (idx < 0) {
        _gardenMessage.value = "Bu duvar bulunamadı."
        return
    }
    val rawSeg = HouseWallSegment.decode(list[idx]) ?: return
    val (seg, migratedKeys) = com.example.data.model.ModularWindowGeometry.migrateWallWindowsToStableIds(
        rawSeg,
        chat.openWindowKeys.toSet()
    )
    val existing = seg.effectiveOpenings
    var nextKeys = migratedKeys
    val (nextList, label) = if (existing.isEmpty()) {
        val wid = com.example.data.model.ModularWindowGeometry.ensureStableWindowId("")
        val spec = com.example.data.model.ModelCustomSpec(
            windowSpec = com.example.data.model.WindowSpec(stableId = wid)
        ).encode()
        listOf(com.example.data.model.WallOpening("window", 0.5f, customSpec = spec)) to "pencere"
    } else if (existing.size == 1) {
        val first = existing.first()
        if (first.kind == "window") {
            val baseKey = com.example.data.model.ModularWindowGeometry.windowBaseKey(wallId, first, 0)
            nextKeys = com.example.data.model.ModularWindowGeometry.pruneStaleGroupKeys(nextKeys, baseKey, validGroupCount = 0)
            listOf(first.copy(kind = "door")) to "kapı"
        } else {
            emptyList<com.example.data.model.WallOpening>() to "düz duvar"
        }
    } else {
        // Flip last opening type (window <-> door) or remove on third click by dropping last
        val last = existing.last()
        if (last.kind == "window") {
            val sortedWinIdx = existing.filter { it.kind == "window" }.sortedBy { it.offset }.indexOf(last).coerceAtLeast(0)
            val baseKey = com.example.data.model.ModularWindowGeometry.windowBaseKey(wallId, last, sortedWinIdx)
            nextKeys = com.example.data.model.ModularWindowGeometry.pruneStaleGroupKeys(nextKeys, baseKey, validGroupCount = 0)
            (existing.dropLast(1) + last.copy(kind = "door")) to "kapı"
        } else {
            existing.dropLast(1) to "son açıklık kaldırıldı"
        }
    }
    list[idx] = seg.withOpenings(nextList).encode()
    val nextOpenList = sanitizedOpenListForWalls(nextKeys, list)
    val openChanged = nextOpenList != chat.openWindowKeys
    val msg = "Duvar güncellendi: $label."
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseWallsData = list,
                openWindowKeys = if (openChanged) nextOpenList else it.openWindowKeys
            )
        }
        _gardenMessage.value = msg
        onCycled(label)
        return
    }
    val fields = mutableMapOf<String, Any>("houseWallsData" to list)
    if (openChanged) fields["openWindowKeys"] = nextOpenList
    viewModelScope.launch {
        val res = updateTrackedStructure(chat, fields)
        if (res?.isSuccess == true) {
            _gardenMessage.value = msg
            onCycled(label)
        }
    }
}

/** Opening selection uses the picked offset; never implicitly move the last window. */
fun GardenViewModel.slideWallOpening(
    chat: ChatRoom, wallId: String, deltaOffset: Float, selectedOffset: Float? = null,
    onSaved: (Float) -> Unit = {}
) {
    val seg = editableWallList(chat).mapNotNull { HouseWallSegment.decode(it) }.firstOrNull { it.id == wallId } ?: return
    val selected = selectedOffset ?: seg.effectiveOpenings.singleOrNull()?.offset ?: return
    transferWallOpeningToWall(chat, wallId, wallId, selected + deltaOffset, selected, onSaved = onSaved)
}

fun GardenViewModel.transferWallOpeningToWall(
    chat: ChatRoom, sourceWallId: String, targetWallId: String, targetOffset: Float = 0.5f,
    selectedOffset: Float? = null, targetSill: Float? = null, onSaved: (Float) -> Unit = {}
) {
    val list = editableWallList(chat)
    val srcIdx = list.indexOfFirst { HouseWallSegment.decode(it)?.id == sourceWallId }
    val dstIdx = list.indexOfFirst { HouseWallSegment.decode(it)?.id == targetWallId }
    if (srcIdx < 0 || dstIdx < 0) return
    val rawSrc = HouseWallSegment.decode(list[srcIdx]) ?: return
    val rawDst = HouseWallSegment.decode(list[dstIdx]) ?: return
    val (src, openAfterSrc) = com.example.data.model.ModularWindowGeometry.migrateWallWindowsToStableIds(
        rawSrc,
        chat.openWindowKeys.toSet()
    )
    val (dst, migratedKeys) = if (srcIdx == dstIdx) {
        src to openAfterSrc
    } else {
        com.example.data.model.ModularWindowGeometry.migrateWallWindowsToStableIds(rawDst, openAfterSrc)
    }
    val openings = src.effectiveOpenings
    val selected = selectedOffset ?: openings.singleOrNull()?.offset ?: return
    val chosen = com.example.ui.farm3d.selectedOpeningIndex(openings, selected) ?: return
    val moved = openings[chosen]
    val remaining = openings.filterIndexed { idx, _ -> idx != chosen }
    val destination = if (srcIdx == dstIdx) remaining else dst.effectiveOpenings
    val length = kotlin.math.hypot(dst.x1 - dst.x0, dst.z1 - dst.z0)
    val offset = com.example.ui.farm3d.validOpeningOffset(length, targetOffset, destination, moved)
    if (offset == null) {
        _gardenMessage.value = "Kapı/pencere burada başka bir açıklığa veya duvar kenarına denk geliyor."
        return
    }
    val movedDims = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(moved, wallLength = length)
    val nextSill = if (moved.kind == "door") {
        0f
    } else {
        (targetSill ?: moved.sillHeight).coerceIn(
            0f,
            com.example.data.model.WallOpeningGeometry.maxSillForHeight(moved.kind, movedDims.height)
        )
    }
    if (srcIdx == dstIdx && kotlin.math.abs(offset - moved.offset) < .001f && kotlin.math.abs(nextSill - moved.sillHeight) < .001f) return
    if (srcIdx != dstIdx) list[srcIdx] = src.withOpenings(remaining).encode()
    list[dstIdx] = dst.withOpenings(destination + moved.copy(offset = offset, sillHeight = nextSill)).encode()
    val nextOpenList = sanitizedOpenListForWalls(migratedKeys, list)
    val openChanged = nextOpenList != chat.openWindowKeys
    val label = if (moved.kind == "door") "Kapı" else "Pencere"
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseWallsData = list,
                openWindowKeys = if (openChanged) nextOpenList else it.openWindowKeys
            )
        }
        onSaved(offset)
        _gardenMessage.value = "$label taşındı."
        return
    }
    val fields = mutableMapOf<String, Any>("houseWallsData" to list)
    if (openChanged) fields["openWindowKeys"] = nextOpenList
    viewModelScope.launch {
        val res = updateTrackedStructure(chat, fields)
        if (res?.isSuccess == true) {
            onSaved(offset)
            _gardenMessage.value = "$label taşındı."
        }
    }
}

fun GardenViewModel.updateWallOpeningCustomSpec(
    chat: ChatRoom,
    wallId: String,
    selectedOffset: Float,
    customSpec: String,
    newOffset: Float? = null,
    onSaved: () -> Unit = {}
) {
    val list = editableWallList(chat)
    val idx = list.indexOfFirst { HouseWallSegment.decode(it)?.id == wallId }
    if (idx < 0) return
    val rawSeg = HouseWallSegment.decode(list[idx]) ?: return
    val (seg, migratedKeys) = com.example.data.model.ModularWindowGeometry.migrateWallWindowsToStableIds(
        rawSeg,
        chat.openWindowKeys.toSet()
    )
    val openings = seg.effectiveOpenings
    val chosen = com.example.ui.farm3d.selectedOpeningIndex(openings, selectedOffset) ?: return
    val current = openings[chosen]
    val appliedDraft = com.example.data.model.ModelCustomizationCatalog.applyOpeningDraft(current, customSpec)
    val baseCandidate = if (current.kind == "window") {
        val currentWid = com.example.data.model.ModelCustomSpec.decode(current.customSpec).windowSpec.stableId
        val draftParsed = com.example.data.model.ModelCustomSpec.decode(appliedDraft.customSpec)
        val preservedWid = com.example.data.model.ModularWindowGeometry.ensureStableWindowId(
            draftParsed.windowSpec.stableId.ifBlank { currentWid }
        )
        appliedDraft.copy(
            customSpec = draftParsed.copy(
                windowSpec = draftParsed.windowSpec.copy(stableId = preservedWid)
            ).encode()
        )
    } else {
        appliedDraft
    }
    val others = openings.filterIndexed { i, _ -> i != chosen }
    val validatedOffset = if (newOffset != null && newOffset.isFinite()) {
        com.example.ui.farm3d.validOpeningOffset(seg.wallLength, newOffset, others, baseCandidate)
            ?: com.example.ui.farm3d.validOpeningOffset(seg.wallLength, current.offset, others, baseCandidate)
            ?: baseCandidate.offset
    } else {
        baseCandidate.offset
    }
    val candidate = baseCandidate.copy(offset = validatedOffset)
    var prunedKeys = migratedKeys
    if (candidate.kind == "window") {
        val cSpec = com.example.data.model.ModelCustomSpec.decode(candidate.customSpec).windowSpec
        val dims = com.example.data.model.ModelCustomizationCatalog.resolvedOpeningDimensions(
            candidate,
            wallLength = seg.wallLength
        )
        val newLayout = com.example.data.model.ModularWindowGeometry.computeLayout(
            outerWidth = dims.width,
            outerHeight = dims.height,
            sillHeight = candidate.sillHeight,
            spec = cSpec,
            isExteriorWall = seg.isExterior
        )
        prunedKeys = com.example.data.model.ModularWindowGeometry.pruneStaleGroupKeys(
            openWindowKeys = prunedKeys,
            baseKey = "wid:${cSpec.stableId}",
            validGroupCount = newLayout.groupCount
        )
    }
    val updated = openings.mapIndexed { i, op ->
        if (i == chosen) candidate else op
    }
    list[idx] = seg.withOpenings(updated).encode()
    val nextOpenList = sanitizedOpenListForWalls(prunedKeys, list)
    val openChanged = nextOpenList != chat.openWindowKeys
    if (rawSeg == seg && current == candidate && !openChanged) {
        onSaved()
        return
    }
    val label = if (current.kind == "door") "Kapı" else "Pencere"
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseWallsData = list,
                openWindowKeys = if (openChanged) nextOpenList else it.openWindowKeys
            )
        }
        _gardenMessage.value = "$label özelleştirmesi kaydedildi."
        onSaved()
        return
    }
    val fields = mutableMapOf<String, Any>("houseWallsData" to list)
    if (openChanged) fields["openWindowKeys"] = nextOpenList
    viewModelScope.launch {
        val res = updateTrackedStructure(chat, fields)
        if (res?.isSuccess == true) {
            _gardenMessage.value = "$label özelleştirmesi kaydedildi."
            onSaved()
        }
    }
}

fun GardenViewModel.moveCustomWallBy(
    chat: ChatRoom,
    wallId: String,
    dx: Float,
    dz: Float,
    decorItems: List<GardenDecor>,
    plots: List<GardenPlot>
) {
    val hox = chat.houseOffsetX.toFloat(); val hoz = chat.houseOffsetZ.toFloat()
    val box = chat.barnOffsetX.toFloat(); val boz = chat.barnOffsetZ.toFloat()
    Farm3DWorld.activeHouseOffsetX = hox; Farm3DWorld.activeHouseOffsetZ = hoz
    Farm3DWorld.activeBarnOffsetX = box; Farm3DWorld.activeBarnOffsetZ = boz
    val list = editableWallList(chat)
    val idx = list.indexOfFirst { encoded ->
        encoded != BASE_WALLS_INIT_MARKER && HouseWallSegment.decode(encoded)?.id == wallId
    }
    if (idx < 0) {
        _gardenMessage.value = "Duvar bulunamadı."
        return
    }
    val seg = HouseWallSegment.decode(list[idx]) ?: return
    val nx0 = seg.x0 + dx; val nz0 = seg.z0 + dz
    val nx1 = seg.x1 + dx; val nz1 = seg.z1 + dz
    val valRes = if (seg.floor >= 2) {
        validateFloor2WallPlacement(nx0, nz0, nx1, nz1, chat.houseFloorsData)
    } else {
        Farm3DWorld.validateWallPlacement(nx0, nz0, nx1, nz1, decorItems, plots)
    }
    if (!valRes.valid) {
        _gardenMessage.value = valRes.reason
        return
    }
    val oldDecoded = list.filterNot { it == BASE_WALLS_INIT_MARKER }.mapNotNull { HouseWallSegment.decode(it) }
    val movedSeg = seg.copy(x0 = nx0, z0 = nz0, x1 = nx1, z1 = nz1)
    val replacedDecoded = oldDecoded.map { if (it.id == wallId) movedSeg else it }
    val mergedDecoded = com.example.ui.farm3d.FarmWallGeometry.mergeCollinearWalls(replacedDecoded, wallId)
    val nextWalls = listOf(BASE_WALLS_INIT_MARKER) + mergedDecoded.map { it.encode() }
    val nextFloors = chat.houseFloorsData.toMutableMap()
    if (seg.floor <= 1) {
        val enclosedCells = Farm3DWorld.computeEnclosedConcreteCells(mergedDecoded.filter { it.floor <= 1 }, hox, hoz, box, boz)
        for ((cx, cz) in enclosedCells) {
            val key = "${kotlin.math.floor(cx).toInt()}_${kotlin.math.floor(cz).toInt()}"
            if (key !in nextFloors) nextFloors[key] = "concrete"
        }
    }
    val attachedPairs = decorItems.mapNotNull { decor ->
        if (!com.example.ui.farm3d.isWallMountedDecor(decor.accessoryId)) return@mapNotNull null
        val resolved = com.example.ui.farm3d.resolveWallDecor(decor, oldDecoded) ?: return@mapNotNull null
        val mount = com.example.ui.farm3d.WallMount.decode(resolved.wallMount) ?: return@mapNotNull null
        if (mount.wallId != wallId) return@mapNotNull null
        val moved = com.example.ui.farm3d.resolveWallDecor(resolved, mergedDecoded) ?: return@mapNotNull null
        decor to moved
    }
    commitCompositeBuildingMove(chat, mapOf("houseWallsData" to nextWalls, "houseFloorsData" to nextFloors),
        attachedPairs, if (mergedDecoded.size < replacedDecoded.size) "Duvar taşındı ve aynı hizadaki duvarla birleşti." else "Duvar ve bağlı dekorlar taşındı.")
}

fun GardenViewModel.resizeCustomWallEndpoint(
    chat: ChatRoom,
    wallId: String,
    end: String,
    deltaAlongAxis: Float,
    decorItems: List<GardenDecor>,
    plots: List<GardenPlot>,
    mergeAfter: Boolean = true
) {
    val list = editableWallList(chat)
    val oldDecoded = list.filterNot { it == BASE_WALLS_INIT_MARKER }.mapNotNull { HouseWallSegment.decode(it) }
    val target = oldDecoded.firstOrNull { it.id == wallId } ?: run {
        _gardenMessage.value = "Duvar bulunamadı."
        return
    }
    val resized = com.example.ui.farm3d.FarmWallGeometry.extendWallEndpoint(target, end, deltaAlongAxis, oldDecoded)
    val valRes = if (target.floor >= 2) {
        validateFloor2WallPlacement(resized.x0, resized.z0, resized.x1, resized.z1, chat.houseFloorsData)
    } else {
        Farm3DWorld.validateWallPlacement(resized.x0, resized.z0, resized.x1, resized.z1, decorItems, plots)
    }
    if (!valRes.valid) {
        _gardenMessage.value = valRes.reason
        return
    }
    val replaced = oldDecoded.map { if (it.id == wallId) resized else it }
    val finalDecoded = if (mergeAfter) com.example.ui.farm3d.FarmWallGeometry.mergeCollinearWalls(replaced, wallId) else replaced
    val nextWalls = listOf(BASE_WALLS_INIT_MARKER) + finalDecoded.map { it.encode() }
    val nextFloors = chat.houseFloorsData.toMutableMap()
    if (target.floor <= 1) {
        val hox = chat.houseOffsetX.toFloat(); val hoz = chat.houseOffsetZ.toFloat()
        val box = chat.barnOffsetX.toFloat(); val boz = chat.barnOffsetZ.toFloat()
        val enclosedCells = Farm3DWorld.computeEnclosedConcreteCells(finalDecoded.filter { it.floor <= 1 }, hox, hoz, box, boz)
        for ((cx, cz) in enclosedCells) {
            val key = "${kotlin.math.floor(cx).toInt()}_${kotlin.math.floor(cz).toInt()}"
            if (key !in nextFloors) nextFloors[key] = "concrete"
        }
    }
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseWallsData = nextWalls, houseFloorsData = nextFloors) }
        _gardenMessage.value = if (finalDecoded.size < replaced.size) "Duvar uzatıldı ve komşu duvarla birleşti." else "Duvar boyu güncellendi."
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseWallsData" to nextWalls, "houseFloorsData" to nextFloors))?.onSuccess {
            _gardenMessage.value = if (finalDecoded.size < replaced.size) "Duvar uzatıldı ve komşu duvarla birleşti." else "Duvar boyu güncellendi."
        }
    }
}

fun GardenViewModel.setWallHeight(
    chat: ChatRoom,
    wallId: String,
    newHeight: Float
) {
    val list = editableWallList(chat)
    val decoded = list.filterNot { it == BASE_WALLS_INIT_MARKER }.mapNotNull { HouseWallSegment.decode(it) }
    val target = decoded.firstOrNull { it.id == wallId } ?: return
    if (com.example.ui.farm3d.FarmWallGeometry.hasUpperFloorAbove(target, chat.houseFloorsData, decoded)) {
        _gardenMessage.value = "Üzerinde üst kat olan duvar tek başına yükseltilemez; Bina modundan kat seç."
        return
    }
    val clamped = if (target.isOutdoorBarrier) {
        newHeight.coerceIn(0.6f, 2.2f)
    } else {
        com.example.ui.farm3d.FarmWallGeometry.clampWallHeight(newHeight)
    }
    val sameFloorWalls = decoded.filter { it.floor == target.floor && it.isOutdoorBarrier == target.isOutdoorBarrier }
    val connectedIds = if (target.isOutdoorBarrier) {
        setOf(wallId)
    } else {
        Farm3DWorld.findConnectedWallClusterIds(sameFloorWalls, wallId)
    }
    var adjustedTotal = 0
    val nextDecoded = decoded.map { w ->
        if (w.id in connectedIds) {
            if (w.isOutdoorBarrier) {
                w.copy(height = clamped)
            } else {
                val res = com.example.ui.farm3d.FarmWallGeometry.fitOpeningsToWallHeight(w, clamped)
                if (res.blockedReason != null) {
                    if (w.id == wallId) {
                        _gardenMessage.value = res.blockedReason
                        return
                    }
                    w
                } else {
                    adjustedTotal += res.adjustedCount
                    res.wall
                }
            }
        } else w
    }
    val nextWalls = listOf(BASE_WALLS_INIT_MARKER) + nextDecoded.map { it.encode() }
    val msg = when {
        target.isOutdoorBarrier -> "${target.barrierLabel} yüksekliği: ${"%.1f".format(clamped)} m"
        connectedIds.size > 1 -> "Bağlı duvar yüksekliği: ${"%.1f".format(clamped)} m (${connectedIds.size} duvar kilitlendi)"
        adjustedTotal > 0 -> "Duvar yüksekliği: ${"%.1f".format(clamped)} m ($adjustedTotal açıklık hizalandı)"
        else -> "Duvar yüksekliği: ${"%.1f".format(clamped)} m"
    }
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseWallsData = nextWalls) }
        _gardenMessage.value = msg
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseWallsData" to nextWalls))?.onSuccess {
            _gardenMessage.value = msg
        }
    }
}

fun GardenViewModel.setOutdoorBarrierStyle(
    chat: ChatRoom,
    wallId: String,
    nextStyle: String
) {
    if (nextStyle !in HouseWallSegment.SUPPORTED_STYLES || nextStyle == "wall") return
    val list = editableWallList(chat)
    val decoded = list.filterNot { it == BASE_WALLS_INIT_MARKER }.mapNotNull { HouseWallSegment.decode(it) }
    val target = decoded.firstOrNull { it.id == wallId && it.isOutdoorBarrier } ?: return
    if (target.style == nextStyle) return
    val wasNatural = kotlin.math.abs(target.height - HouseWallSegment.naturalHeightForStyle(target.style)) < 0.06f
    val updated = target.copy(
        style = nextStyle,
        height = if (wasNatural) HouseWallSegment.naturalHeightForStyle(nextStyle) else target.height
    )
    val replaced = decoded.map { if (it.id == wallId) updated else it }
    val merged = com.example.ui.farm3d.FarmWallGeometry.mergeCollinearWalls(replaced, wallId)
    val nextWalls = listOf(BASE_WALLS_INIT_MARKER) + merged.map { it.encode() }
    val msg = "${HouseWallSegment.barrierStyleLabel(nextStyle)} uygulandı."
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseWallsData = nextWalls) }
        _gardenMessage.value = msg
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseWallsData" to nextWalls))?.onSuccess {
            _gardenMessage.value = msg
        }
    }
}

fun GardenViewModel.setBuildingFloorWallsHeight(
    chat: ChatRoom,
    clusterIds: Set<String>,
    selectedFloors: Set<Int>,
    newHeight: Float
) {
    if (clusterIds.isEmpty() || selectedFloors.isEmpty()) return
    val list = editableWallList(chat)
    val decoded = list.filterNot { it == BASE_WALLS_INIT_MARKER }.mapNotNull { HouseWallSegment.decode(it) }
    val clamped = com.example.ui.farm3d.FarmWallGeometry.clampWallHeight(newHeight)
    val candidates = decoded.filter { seg ->
        seg.id in clusterIds && seg.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) in selectedFloors
    }
    if (candidates.isEmpty()) {
        _gardenMessage.value = "Seçili katta güncellenecek duvar yok."
        return
    }
    // Keep intentional low/half walls independent when the floor also has full-height walls.
    val fullInSelection = candidates.filter { com.example.ui.farm3d.FarmWallGeometry.isFullHeightWall(it) }
    val targetIds = (if (fullInSelection.isNotEmpty()) fullInSelection else candidates).map { it.id }.toSet()
    val updatedById = HashMap<String, HouseWallSegment>(targetIds.size)
    var adjustedOpenings = 0
    for (seg in decoded) {
        if (seg.id !in targetIds) continue
        val fit = com.example.ui.farm3d.FarmWallGeometry.fitOpeningsToWallHeight(seg, clamped)
        if (fit.blockedReason != null) {
            _gardenMessage.value = fit.blockedReason
            return
        }
        updatedById[seg.id] = fit.wall
        adjustedOpenings += fit.adjustedCount
    }
    val updatedCount = updatedById.size
    val nextWalls = listOf(BASE_WALLS_INIT_MARKER) + decoded.map { seg ->
        (updatedById[seg.id] ?: seg).encode()
    }
    val floorLabel = selectedFloors.sorted().joinToString(" & ") { "$it. kat" }
    val skippedHalfCount = candidates.size - updatedCount
    val extraNote = buildString {
        if (adjustedOpenings > 0) append(", $adjustedOpenings açıklık hizalandı")
        if (skippedHalfCount > 0) append(", $skippedHalfCount alçak duvar korundu")
    }
    val msg = "$floorLabel duvar yüksekliği: ${"%.1f".format(clamped)} m ($updatedCount duvar$extraNote)."
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseWallsData = nextWalls) }
        _gardenMessage.value = msg
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseWallsData" to nextWalls))?.onSuccess {
            _gardenMessage.value = msg
        }
    }
}

fun GardenViewModel.paintFloorTile(
    chat: ChatRoom,
    cellX: Float,
    cellZ: Float,
    styleId: String,
    floor: Int = 1,
    onNewTilePlaced: () -> Unit = {}
) {
    if (styleId == com.example.data.model.REMOVED_FLOOR_STYLE) {
        removeFloorTile(chat, cellX, cellZ, floor)
        return
    }
    val safeFloor = floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
    val gx = kotlin.math.floor(cellX).toInt()
    val gz = kotlin.math.floor(cellZ).toInt()
    val key = com.example.data.model.floorTileKey(gx, gz, safeFloor)
    val previousStyle = chat.houseFloorsData[key]
    val isNewPlacement = previousStyle == null || previousStyle == com.example.data.model.REMOVED_FLOOR_STYLE
    val nextFloors = chat.houseFloorsData.toMutableMap().apply { this[key] = styleId }
    val label = FarmLifeCatalog.floorStyleById(styleId).label
    val floorMsg = when {
        safeFloor >= 2 -> "2. kat zemini $label olarak döşendi."
        FarmLifeCatalog.isNatureTextureStyle(styleId) -> "Doğa dokusu uygulandı: $label"
        else -> "Zemin $label olarak döşendi."
    }
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseFloorsData = nextFloors) }
        _gardenMessage.value = floorMsg
        if (isNewPlacement) onNewTilePlaced()
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseFloorsData" to nextFloors))
            ?.onSuccess {
                _gardenMessage.value = floorMsg
                if (isNewPlacement) onNewTilePlaced()
            }
    }
}

fun GardenViewModel.moveFloorTileTo(chat: ChatRoom, fromGx: Int, fromGz: Int, toGx: Int, toGz: Int, floor: Int = 1) {
    val safeFloor = floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
    val srcKey = com.example.data.model.floorTileKey(fromGx, fromGz, safeFloor)
    val dstKey = com.example.data.model.floorTileKey(toGx, toGz, safeFloor)
    val style = chat.houseFloorsData[srcKey] ?: if (safeFloor == 1) {
        Farm3DWorld.defaultFloorStyle(fromGx, fromGz, chat.houseOffsetX.toFloat(), chat.houseOffsetZ.toFloat(), chat.roomFloorStyles) ?: "concrete"
    } else return
    if (style == com.example.data.model.REMOVED_FLOOR_STYLE) return
    if (toGx !in -14..13 || toGz !in -13..12) {
        _gardenMessage.value = "Zemin bahçe sınırları içinde kalmalı."
        return
    }
    val nextFloors = chat.houseFloorsData.toMutableMap().apply {
        if (safeFloor >= 2) remove(srcKey) else this[srcKey] = com.example.data.model.REMOVED_FLOOR_STYLE
        this[dstKey] = style
    }
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseFloorsData = nextFloors) }
        _gardenMessage.value = "Zemin karosu taşındı."
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseFloorsData" to nextFloors))
            ?.onSuccess { _gardenMessage.value = "Zemin karosu taşındı." }
    }
}

fun GardenViewModel.removeFloorTile(chat: ChatRoom, cellX: Float, cellZ: Float, floor: Int = 1) {
    val safeFloor = floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
    val gx = kotlin.math.floor(cellX).toInt()
    val gz = kotlin.math.floor(cellZ).toInt()
    val key = com.example.data.model.floorTileKey(gx, gz, safeFloor)
    val isDefaultHouseCell = safeFloor == 1 && Farm3DWorld.defaultFloorStyle(
        gx, gz, chat.houseOffsetX.toFloat(), chat.houseOffsetZ.toFloat(), chat.roomFloorStyles
    ) != null
    val nextFloors = chat.houseFloorsData.toMutableMap().apply {
        if (safeFloor >= 2 || !isDefaultHouseCell) remove(key)
        else this[key] = com.example.data.model.REMOVED_FLOOR_STYLE
    }
    val msg = when {
        safeFloor >= 2 -> "${safeFloor}. kat zemin karosu kaldırıldı."
        !isDefaultHouseCell -> "Alan doğal çim dokusuna döndürüldü."
        else -> "Zemin karosu kaldırıldı."
    }
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseFloorsData = nextFloors) }
        _gardenMessage.value = msg
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseFloorsData" to nextFloors))
            ?.onSuccess { _gardenMessage.value = msg }
    }
}

/**
 * Adds an empty buildable 2nd-floor slab over either the main house or any enclosed custom building.
 * Also lifts any existing roof covering that footprint up to floor 2 (or adds a flat roof on floor 2).
 */
fun GardenViewModel.placeSecondFloorSlab(
    chat: ChatRoom,
    worldX: Float,
    worldZ: Float,
    styleId: String,
    actorName: String,
    onCommitted: () -> Unit = {}
) {
    val hox = chat.houseOffsetX.toFloat()
    val hoz = chat.houseOffsetZ.toFloat()
    val box = chat.barnOffsetX.toFloat()
    val boz = chat.barnOffsetZ.toFloat()
    Farm3DWorld.activeHouseOffsetX = hox
    Farm3DWorld.activeHouseOffsetZ = hoz
    Farm3DWorld.activeBarnOffsetX = box
    Farm3DWorld.activeBarnOffsetZ = boz

    val isMainHouse = Farm3DWorld.isInsideHouse(worldX, worldZ, hox, hoz)
    val bounds = if (isMainHouse) {
        Farm3DWorld.WallBox(
            minX = Farm3DWorld.HOUSE_MIN_X + hox,
            maxX = Farm3DWorld.HOUSE_MAX_X + hox,
            minZ = Farm3DWorld.HOUSE_MIN_Z + hoz,
            maxZ = Farm3DWorld.HOUSE_MAX_Z + hoz
        )
    } else {
        val f1Walls = chat.houseWallsData
            .filterNot { it == BASE_WALLS_INIT_MARKER }
            .mapNotNull { HouseWallSegment.decode(it) }
            .filter { it.floor <= 1 }
        Farm3DWorld.findEnclosedRoomBoundsAt(worldX, worldZ, f1Walls, hox, hoz, box, boz)
    }
    if (bounds == null) {
        _gardenMessage.value = "Önce ana eve veya duvarlarla kapalı bir binaya dokun."
        return
    }
    val minGx = kotlin.math.floor(bounds.minX + 0.05f).toInt()
    val maxGx = kotlin.math.ceil(bounds.maxX - 0.05f).toInt() - 1
    val minGz = kotlin.math.floor(bounds.minZ + 0.05f).toInt()
    val maxGz = kotlin.math.ceil(bounds.maxZ - 0.05f).toInt() - 1
    if (minGx > maxGx || minGz > maxGz) {
        _gardenMessage.value = "Bu alan 2. kat için çok küçük."
        return
    }
    val nextFloors = chat.houseFloorsData.toMutableMap()
    var addedCount = 0
    for (gx in minGx..maxGx) {
        for (gz in minGz..maxGz) {
            val key = com.example.data.model.floorTileKey(gx, gz, 2)
            val cur = nextFloors[key]
            if (cur == null || cur == com.example.data.model.REMOVED_FLOOR_STYLE) {
                nextFloors[key] = styleId.ifBlank { "oak" }
                addedCount++
            }
        }
    }
    if (addedCount == 0) {
        _gardenMessage.value = "Bu yapının 2. kat zemini zaten hazır."
        onCommitted()
        return
    }
    val cost = com.example.data.model.SECOND_FLOOR_SLAB_COST
    if (chat.gardenSparkles < cost) {
        _gardenMessage.value = "2. kat zemini için $cost Parıltı gerekli."
        return
    }
    if (nextFloors.size > 400) {
        _gardenMessage.value = "Zemin kaydı sınırına ulaşıldı."
        return
    }
    val storedRoofs = chat.houseRoofsData.mapNotNull { CustomRoofSpec.decode(it) }.toMutableList()
    var matchedRoof = false
    for (i in storedRoofs.indices) {
        val r = storedRoofs[i]
        val rcx = (r.minX + r.maxX) * 0.5f
        val rcz = (r.minZ + r.maxZ) * 0.5f
        if (rcx in (bounds.minX - 0.5f)..(bounds.maxX + 0.5f) &&
            rcz in (bounds.minZ - 0.5f)..(bounds.maxZ + 0.5f) &&
            r.style != "none"
        ) {
            storedRoofs[i] = r.copy(floor = 2)
            matchedRoof = true
        }
    }
    if (!matchedRoof && storedRoofs.size < 95) {
        if (isMainHouse) {
            val baseRoof = Farm3DWorld.defaultHouseRoof(hox, hoz).copy(floor = 2)
            storedRoofs.add(baseRoof)
        } else {
            storedRoofs.add(
                CustomRoofSpec(
                    id = "rf_${UUID.randomUUID().toString().take(8)}",
                    minX = bounds.minX,
                    maxX = bounds.maxX,
                    minZ = bounds.minZ,
                    maxZ = bounds.maxZ,
                    style = "flat",
                    colorId = "brick",
                    floor = 2
                )
            )
        }
    }
    val nextRoofs = storedRoofs.map { it.encode() }.take(95)
    val msg = if (isMainHouse) {
        "Ana eve boş 2. kat eklendi! Duvar örebilir veya merdiven koyabilirsin."
    } else {
        "Binaya boş 2. kat eklendi! Üst katı dilediğin gibi tasarla."
    }
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseFloorsData = nextFloors,
                houseRoofsData = nextRoofs,
                gardenSparkles = (it.gardenSparkles - cost).coerceAtLeast(0L)
            )
        }
        _gardenMessage.value = msg
        onCommitted()
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(
            chat,
            mapOf(
                "houseFloorsData" to nextFloors,
                "houseRoofsData" to nextRoofs,
                "gardenSparkles" to (chat.gardenSparkles - cost).coerceAtLeast(0L),
                "gardenLastAction" to "$actorName 2. kat zemini ekledi"
            )
        )?.onSuccess {
            _gardenMessage.value = msg
            onCommitted()
        }
    }
}

fun GardenViewModel.addCustomRoofAt(
    chat: ChatRoom,
    worldX: Float,
    worldZ: Float,
    style: String = "gable_x",
    colorId: String = "brick",
    actorName: String,
    floor: Int = 1,
    detailLevel: Int = 3
): CustomRoofSpec? {
    val safeDetail = detailLevel.coerceIn(1, 3)
    val safeFloor = floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
    val hox = chat.houseOffsetX.toFloat(); val hoz = chat.houseOffsetZ.toFloat()
    val box = chat.barnOffsetX.toFloat(); val boz = chat.barnOffsetZ.toFloat()
    val decodedWalls = chat.houseWallsData
        .filterNot { it == BASE_WALLS_INIT_MARKER }
        .mapNotNull { HouseWallSegment.decode(it) }
    val bounds = Farm3DWorld.findRoofBoundsAlongWallsAt(worldX, worldZ, decodedWalls.filter { it.floor <= 1 }, hox, hoz, box, boz)
    val hasF2Under = chat.houseFloorsData.entries.any { (k, s) ->
        if (s == com.example.data.model.REMOVED_FLOOR_STYLE) return@any false
        val p = com.example.data.model.parseFloorTileKey(k) ?: return@any false
        p.floor >= 2 && (p.gx + 0.5f) in (bounds.minX - 0.3f)..(bounds.maxX + 0.3f) &&
            (p.gz + 0.5f) in (bounds.minZ - 0.3f)..(bounds.maxZ + 0.3f)
    }
    val roofFloor = if (hasF2Under) 2 else safeFloor
    val stored = chat.houseRoofsData.mapNotNull { CustomRoofSpec.decode(it) }
    val existing = Farm3DWorld.effectiveRoofs(chat.houseRoofsData, hox, hoz)
    val autoRects = com.example.ui.farm3d.FarmRoofPolygon.computeAutoRoofRectsAt(
        walls = decodedWalls,
        floor = roofFloor,
        seedX = worldX,
        seedZ = worldZ,
        includeBaseHouseSeed = roofFloor == 1 && decodedWalls.none { it.id.startsWith("hw_") },
        hox = hox,
        hoz = hoz,
        detailLevel = safeDetail
    )
    val autoBounds = com.example.ui.farm3d.FarmRoofPolygon.boundingRectOf(autoRects)
    val existingRoof = (existing + stored.filter { it.style == "none" }).firstOrNull { r ->
        if (r.floor != roofFloor) return@firstOrNull false
        val sameBoundsCenter =
            kotlin.math.abs((r.minX + r.maxX) * 0.5f - (bounds.minX + bounds.maxX) * 0.5f) < 0.8f &&
            kotlin.math.abs((r.minZ + r.maxZ) * 0.5f - (bounds.minZ + bounds.maxZ) * 0.5f) < 0.8f
        val sameAutoComponent = autoBounds != null &&
            kotlin.math.abs((r.minX + r.maxX) * 0.5f - autoBounds.centerX) < 0.9f &&
            kotlin.math.abs((r.minZ + r.maxZ) * 0.5f - autoBounds.centerZ) < 0.9f
        val coversTap = com.example.ui.farm3d.FarmRoofPolygon.isPointCovered(worldX, worldZ, r.effectiveRects, eps = 0.05f)
        sameBoundsCenter || sameAutoComponent || (r.isAutoContour && coversTap && autoRects.isNotEmpty())
    }
    if (existingRoof != null) {
        val updatedFootprint = if (existingRoof.isAutoContour && autoRects.isNotEmpty()) autoRects else existingRoof.footprintRects
        val revised = com.example.ui.farm3d.FarmRoofPolygon.withSyncedBounds(
            existingRoof.copy(
                style = style,
                colorId = colorId,
                floor = roofFloor,
                footprintRects = updatedFootprint,
                detailLevel = safeDetail
            )
        )
        val next = stored.filterNot { it.id == revised.id }.map { it.encode() } + revised.encode()
        if (isTesterMode) mutateTrackedStructure { it.copy(houseRoofsData = next) }
        else viewModelScope.launch {
            updateTrackedStructure(chat, mapOf("houseRoofsData" to next))
                ?.onSuccess { _gardenMessage.value = "Çatı değiştirildi." }
                ?.onFailure { _gardenMessage.value = "Çatı kaydedilemedi." }
        }
        return revised
    }
    val cost = 8L
    if (chat.gardenSparkles < cost) {
        _gardenMessage.value = "Çatı için $cost Parıltı gerekli."
        return null
    }
    val spec = if (autoBounds != null && autoRects.isNotEmpty()) {
        CustomRoofSpec(
            id = "rf_${UUID.randomUUID().toString().take(8)}",
            minX = autoBounds.minX,
            maxX = autoBounds.maxX,
            minZ = autoBounds.minZ,
            maxZ = autoBounds.maxZ,
            style = style,
            colorId = colorId,
            floor = roofFloor,
            isAutoContour = true,
            footprintRects = autoRects,
            detailLevel = safeDetail
        )
    } else {
        CustomRoofSpec(
            id = "rf_${UUID.randomUUID().toString().take(8)}",
            minX = bounds.minX,
            maxX = bounds.maxX,
            minZ = bounds.minZ,
            maxZ = bounds.maxZ,
            style = style,
            colorId = colorId,
            floor = roofFloor,
            detailLevel = safeDetail
        )
    }
    val nextRoofs = (chat.houseRoofsData + spec.encode()).take(90)
    val isAlongWalls = decodedWalls.isNotEmpty()
    val successMsg = if (isAlongWalls) "Çatı duvarlara göre eklendi (-$cost Parıltı)!" else "Serbest çatı eklendi (-$cost Parıltı)!"
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseRoofsData = nextRoofs,
                gardenSparkles = (it.gardenSparkles - cost).coerceAtLeast(0L)
            )
        }
        _gardenMessage.value = successMsg
        return spec
    }
    viewModelScope.launch {
        updateTrackedStructure(
            chat,
            mapOf(
                "houseRoofsData" to nextRoofs,
                "gardenSparkles" to (chat.gardenSparkles - cost).coerceAtLeast(0L),
                "gardenLastAction" to "$actorName yeni çatı ekledi"
            )
        )?.onSuccess { _gardenMessage.value = successMsg }
    }
    return spec
}

fun GardenViewModel.moveCustomRoofBy(chat: ChatRoom, roofId: String, dx: Float, dz: Float): CustomRoofSpec? {
    val decoded = chat.houseRoofsData.mapNotNull { CustomRoofSpec.decode(it) }.toMutableList()
    if (roofId == com.example.data.model.BASE_HOUSE_ROOF_ID && decoded.none { it.id == roofId }) {
        decoded.add(Farm3DWorld.defaultHouseRoof(chat.houseOffsetX.toFloat(), chat.houseOffsetZ.toFloat()))
    }
    val idx = decoded.indexOfFirst { it.id == roofId }
    if (idx < 0) {
        _gardenMessage.value = "Seçilen çatı bulunamadı."
        return null
    }
    val shifted = decoded[idx].translated(dx, dz)
    val outOfBounds = shifted.effectiveRects.any { rect ->
        rect.minX < -14.2f || rect.maxX > 14.2f || rect.minZ < -13.2f || rect.maxZ > 13.2f
    }
    if (outOfBounds) {
        _gardenMessage.value = "Çatı bahçe sınırlarının dışına taşınamaz."
        return null
    }
    decoded[idx] = shifted
    val nextRaw = decoded.map { it.encode() }
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseRoofsData = nextRaw) }
        _gardenMessage.value = "Çatı taşındı."
        return shifted
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseRoofsData" to nextRaw))
            ?.onSuccess { _gardenMessage.value = "Çatı taşındı." }
    }
    return shifted
}

fun GardenViewModel.setCustomRoofStyleAndColor(
    chat: ChatRoom,
    roofId: String,
    style: String,
    colorId: String
): CustomRoofSpec? {
    if (style !in CustomRoofSpec.VALID_STYLES || style == "none") return null
    val decoded = chat.houseRoofsData.mapNotNull { CustomRoofSpec.decode(it) }.toMutableList()
    if (roofId == com.example.data.model.BASE_HOUSE_ROOF_ID && decoded.none { it.id == roofId }) {
        decoded.add(Farm3DWorld.defaultHouseRoof(chat.houseOffsetX.toFloat(), chat.houseOffsetZ.toFloat()))
    }
    val idx = decoded.indexOfFirst { it.id == roofId }
    if (idx < 0) return null
    val updated = decoded[idx].copy(style = style, colorId = colorId)
    decoded[idx] = updated
    val nextRaw = decoded.map { it.encode() }
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseRoofsData = nextRaw) }
        _gardenMessage.value = "Çatı güncellendi."
        return updated
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseRoofsData" to nextRaw))
            ?.onSuccess { _gardenMessage.value = "Çatı güncellendi." }
    }
    return updated
}

/**
 * M4 Core: Extends a single roof edge (including concave veranda/terrace edges) in a single undo step,
 * recording the newly covered area in `manualExtensionRects` so future wall changes preserve it.
 */
fun GardenViewModel.extendCustomRoofEdge(
    chat: ChatRoom,
    roofId: String,
    edge: com.example.ui.farm3d.FarmRoofPolygon.RoofContourEdge,
    deltaM: Float
): CustomRoofSpec? {
    val decoded = chat.houseRoofsData.mapNotNull { CustomRoofSpec.decode(it) }.toMutableList()
    if (roofId == com.example.data.model.BASE_HOUSE_ROOF_ID && decoded.none { it.id == roofId }) {
        decoded.add(Farm3DWorld.defaultHouseRoof(chat.houseOffsetX.toFloat(), chat.houseOffsetZ.toFloat()))
    }
    val idx = decoded.indexOfFirst { it.id == roofId }
    if (idx < 0) return null
    val updated = com.example.ui.farm3d.FarmRoofPolygon.adjustRoofEdge(decoded[idx], edge, deltaM)
    if (updated == decoded[idx]) {
        _gardenMessage.value = if (deltaM >= 0f) "Çatı bu yönde daha fazla uzatılamıyor." else "Çatı bu yönde daha fazla küçültülemiyor."
        return null
    }
    decoded[idx] = updated
    val nextRaw = decoded.map { it.encode() }
    val msg = if (deltaM >= 0f) "Çatı veranda uzantısı genişletildi." else "Çatı kenarı daraltıldı."
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseRoofsData = nextRaw) }
        _gardenMessage.value = msg
        return updated
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseRoofsData" to nextRaw))
            ?.onSuccess { _gardenMessage.value = msg }
    }
    return updated
}

/**
 * Updates an existing roof's contour detail level (1 = coarse, 2 = balanced, 3 = detailed)
 * and immediately recomputes auto-contour footprints while preserving manual extensions.
 */
fun GardenViewModel.updateCustomRoofDetailLevel(
    chat: ChatRoom,
    roofId: String,
    detailLevel: Int
): CustomRoofSpec? {
    val safeDetail = detailLevel.coerceIn(1, 3)
    val decoded = chat.houseRoofsData.mapNotNull { CustomRoofSpec.decode(it) }.toMutableList()
    if (roofId == com.example.data.model.BASE_HOUSE_ROOF_ID && decoded.none { it.id == roofId }) {
        decoded.add(Farm3DWorld.defaultHouseRoof(chat.houseOffsetX.toFloat(), chat.houseOffsetZ.toFloat()))
    }
    val idx = decoded.indexOfFirst { it.id == roofId }
    if (idx < 0) return null
    val current = decoded[idx].copy(detailLevel = safeDetail)
    val decodedWalls = chat.houseWallsData
        .filterNot { it == BASE_WALLS_INIT_MARKER }
        .mapNotNull { HouseWallSegment.decode(it) }
    val includeSeed = decodedWalls.none { it.id.startsWith("hw_") }
    val updated = if (current.isAutoContour) {
        com.example.ui.farm3d.FarmRoofPolygon.reconcileRoofWithWalls(
            roof = current,
            walls = decodedWalls,
            includeBaseHouseSeed = includeSeed,
            hox = chat.houseOffsetX.toFloat(),
            hoz = chat.houseOffsetZ.toFloat()
        )
    } else {
        current
    }
    decoded[idx] = updated
    val nextRaw = decoded.map { it.encode() }
    val label = when (safeDetail) {
        1 -> "Kaba (1)"
        2 -> "Dengeli (2)"
        else -> "Detaylı (3)"
    }
    val msg = "Çatı detayı: $label"
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseRoofsData = nextRaw) }
        _gardenMessage.value = msg
        return updated
    }
    viewModelScope.launch {
        updateTrackedStructure(chat, mapOf("houseRoofsData" to nextRaw))
            ?.onSuccess { _gardenMessage.value = msg }
    }
    return updated
}

/**
 * M4 Core: Updates auto-contour roofs to match changed walls while preserving user's manual
 * veranda/terrace extensions verbatim.
 */
fun reconcileCustomRoofsForWalls(
    roofsRaw: List<String>,
    walls: List<HouseWallSegment>,
    hox: Float,
    hoz: Float
): List<String> {
    if (roofsRaw.isEmpty()) return roofsRaw
    val includeSeed = walls.none { it.id.startsWith("hw_") }
    return roofsRaw.map { raw ->
        val decoded = CustomRoofSpec.decode(raw) ?: return@map raw
        if (!decoded.isAutoContour) return@map raw
        com.example.ui.farm3d.FarmRoofPolygon.reconcileRoofWithWalls(
            roof = decoded,
            walls = walls,
            includeBaseHouseSeed = includeSeed,
            hox = hox,
            hoz = hoz
        ).encode()
    }
}

fun GardenViewModel.removeCustomRoofById(chat: ChatRoom, roofId: String) {
    val decoded = chat.houseRoofsData.mapNotNull { CustomRoofSpec.decode(it) }
    val baseRoof = roofId == com.example.data.model.BASE_HOUSE_ROOF_ID
    val current = if (baseRoof) decoded.firstOrNull { it.id == roofId }
        ?: Farm3DWorld.defaultHouseRoof(chat.houseOffsetX.toFloat(), chat.houseOffsetZ.toFloat()) else decoded.firstOrNull { it.id == roofId }
    val next = decoded.filterNot { it.id == roofId }.map { it.encode() } +
        if (baseRoof && current != null) listOf(current.copy(style = "none").encode()) else emptyList()
    if (current == null || current.style == "none") {
        _gardenMessage.value = "Çatı bulunamadı."
        return
    }
    val refund = if (baseRoof) 0L else 4L
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseRoofsData = next, gardenSparkles = it.gardenSparkles + refund) }
        _gardenMessage.value = "Çatı kaldırıldı."
        return
    }
    viewModelScope.launch {
        updateTrackedStructure(
            chat,
            mapOf(
                "houseRoofsData" to next,
                "gardenSparkles" to (chat.gardenSparkles + refund)
            )
        )?.onSuccess { _gardenMessage.value = "Çatı kaldırıldı." }
    }
}

fun GardenViewModel.moveHouseBy(
    chat: ChatRoom,
    dx: Float,
    dz: Float,
    decorItems: List<GardenDecor>,
    plots: List<GardenPlot>,
    actorName: String
): Boolean {
    val oldHox = chat.houseOffsetX.toFloat()
    val oldHoz = chat.houseOffsetZ.toFloat()
    val nextHox = (oldHox + dx).coerceIn(-4.2f, 9.5f)
    val nextHoz = (oldHoz + dz).coerceIn(-2.0f, 10.0f)
    val actDx = nextHox - oldHox
    val actDz = nextHoz - oldHoz
    if (kotlin.math.abs(actDx) < 0.02f && kotlin.math.abs(actDz) < 0.02f) {
        _gardenMessage.value = "Ev daha fazla bu yöne taşınamıyor."
        return false
    }
    val box = chat.barnOffsetX.toFloat(); val boz = chat.barnOffsetZ.toFloat()
    val newMinX = Farm3DWorld.HOUSE_MIN_X + nextHox
    val newMaxX = Farm3DWorld.HOUSE_MAX_X + nextHox
    val newMinZ = Farm3DWorld.HOUSE_MIN_Z + nextHoz
    val newMaxZ = Farm3DWorld.HOUSE_MAX_Z + nextHoz
    if (newMinX < -13.9f || newMaxX > 13.9f || newMinZ < -12.7f || (newMaxZ + 1.5f) > 12.6f) {
        _gardenMessage.value = "Ev bahçe çitinin dışına çıkamaz."
        return false
    }
    val barnMinX = Farm3DWorld.BARN_MIN_X + box; val barnMaxX = Farm3DWorld.BARN_MAX_X + box
    val barnMinZ = Farm3DWorld.BARN_MIN_Z + boz; val barnMaxZ = Farm3DWorld.BARN_MAX_Z + boz
    if (newMaxX + 0.4f > barnMinX && newMinX - 0.4f < barnMaxX &&
        newMaxZ + 0.4f > barnMinZ && newMinZ - 0.4f < barnMaxZ
    ) {
        _gardenMessage.value = "Ev ahırın üzerine taşınamaz."
        return false
    }
    for (p in plots) {
        if (p.species.isNotBlank()) {
            val c = Farm3DWorld.plotWorldCenter(p.slotIndex.toInt())
            if (c.x + Farm3DWorld.PLOT_SIZE / 2 > newMinX && c.x - Farm3DWorld.PLOT_SIZE / 2 < newMaxX &&
                c.z + Farm3DWorld.PLOT_SIZE / 2 > newMinZ && c.z - Farm3DWorld.PLOT_SIZE / 2 < newMaxZ + 1.55f) {
                _gardenMessage.value = "Ekili tarla karesinin üzerine ev taşınamaz."
                return false
            }
        }
    }
    // Shift custom house wall segments (hw_*) if base walls were initialized
    val nextWalls = chat.houseWallsData.map { encoded ->
        if (encoded == BASE_WALLS_INIT_MARKER) encoded
        else {
            val seg = HouseWallSegment.decode(encoded)
            if (seg != null && seg.id.startsWith("hw_")) {
                seg.copy(x0 = seg.x0 + actDx, z0 = seg.z0 + actDz, x1 = seg.x1 + actDx, z1 = seg.z1 + actDz).encode()
            } else encoded
        }
    }
    val nextRoofs = chat.houseRoofsData.map { raw ->
        val roof = CustomRoofSpec.decode(raw)
        if (roof?.id == com.example.data.model.BASE_HOUSE_ROOF_ID)
            roof.translated(actDx, actDz).encode()
        else raw
    }
    val nextFloors = chat.houseFloorsData.toMutableMap()
    val shiftX = nextHox.roundToInt() - oldHox.roundToInt()
    val shiftZ = nextHoz.roundToInt() - oldHoz.roundToInt()
    val movedFloors = mutableListOf<Pair<String, String>>()
    for ((key, style) in chat.houseFloorsData) {
        val parsed = com.example.data.model.parseFloorTileKey(key) ?: continue
        val gx = parsed.gx
        val gz = parsed.gz
        val inOldHouse = Farm3DWorld.defaultFloorStyle(gx, gz, oldHox, oldHoz, chat.roomFloorStyles) != null ||
            Farm3DWorld.isInsideHouse(gx + 0.5f, gz + 0.5f, oldHox, oldHoz)
        if (inOldHouse) {
            nextFloors.remove(key)
            movedFloors.add(com.example.data.model.floorTileKey(gx + shiftX, gz + shiftZ, parsed.floor) to style)
        }
    }
    for ((key, style) in movedFloors) nextFloors[key] = style
    // Also shift any custom floor-2 walls standing over the old house footprint
    val oldHouseWallsShifted = nextWalls.map { encoded ->
        if (encoded == BASE_WALLS_INIT_MARKER) encoded
        else {
            val seg = HouseWallSegment.decode(encoded)
            val isHouseF2Wall = seg != null && seg.floor >= 2 && !seg.id.startsWith("hw_") &&
                Farm3DWorld.isInsideHouse((seg.x0 + seg.x1) * 0.5f, (seg.z0 + seg.z1) * 0.5f, oldHox, oldHoz)
            if (isHouseF2Wall) {
                seg.copy(x0 = seg.x0 + actDx, z0 = seg.z0 + actDz, x1 = seg.x1 + actDx, z1 = seg.z1 + actDz).encode()
            } else encoded
        }
    }
    // Shift decor belonging to the house and collect pairs for one atomic undo step
    val houseDecorToShift = decorItems.filter { d ->
        val mount = com.example.ui.farm3d.WallMount.decode(d.wallMount)
        if (mount != null) mount.wallId.startsWith("hw_")
        else d.zone == "house" || Farm3DWorld.isInsideHouse(Farm3DWorld.normToWorldX(d.posX), Farm3DWorld.normToWorldZ(d.posY), oldHox, oldHoz)
    }
    val shiftedPairs = houseDecorToShift.map { d ->
        val nwX = Farm3DWorld.normToWorldX(d.posX) + actDx
        val nwZ = Farm3DWorld.normToWorldZ(d.posY) + actDz
        val moved = d.copy(
            posX = Farm3DWorld.worldToNormX(nwX),
            posY = Farm3DWorld.worldToNormY(nwZ)
        )
        d to moved
    }
    val afterFields = mapOf(
        "houseOffsetX" to nextHox.toDouble(),
        "houseOffsetZ" to nextHoz.toDouble(),
        "houseFloorsData" to nextFloors,
        "houseRoofsData" to nextRoofs,
        "houseWallsData" to oldHouseWallsShifted
    )
    return commitCompositeBuildingMove(chat, afterFields, shiftedPairs, "Ev ve içindeki eşyalar bütün olarak taşındı!")
}

fun GardenViewModel.moveBarnBy(
    chat: ChatRoom,
    dx: Float,
    dz: Float,
    decorItems: List<GardenDecor>,
    plots: List<GardenPlot>,
    actorName: String
): Boolean {
    val oldBox = chat.barnOffsetX.toFloat()
    val oldBoz = chat.barnOffsetZ.toFloat()
    val nextBox = (oldBox + dx).coerceIn(-12.0f, 12.0f)
    val nextBoz = (oldBoz + dz).coerceIn(-12.0f, 12.0f)
    val actDx = nextBox - oldBox
    val actDz = nextBoz - oldBoz
    if (kotlin.math.abs(actDx) < 0.02f && kotlin.math.abs(actDz) < 0.02f) {
        _gardenMessage.value = "Ahır daha fazla bu yöne taşınamıyor."
        return false
    }
    val hox = chat.houseOffsetX.toFloat(); val hoz = chat.houseOffsetZ.toFloat()
    val newMinX = Farm3DWorld.BARN_MIN_X + nextBox
    val newMaxX = Farm3DWorld.BARN_MAX_X + nextBox
    val newMinZ = Farm3DWorld.BARN_MIN_Z + nextBoz
    val newMaxZ = Farm3DWorld.BARN_MAX_Z + nextBoz
    if (newMinX < -13.9f || newMaxX > 13.9f || newMinZ < -12.7f || newMaxZ > 12.6f) {
        _gardenMessage.value = "Ahır bahçe çitinin dışına çıkamaz."
        return false
    }
    val houseMinX = Farm3DWorld.HOUSE_MIN_X + hox; val houseMaxX = Farm3DWorld.HOUSE_MAX_X + hox
    val houseMinZ = Farm3DWorld.HOUSE_MIN_Z + hoz; val houseMaxZ = Farm3DWorld.HOUSE_MAX_Z + hoz
    if (newMaxX + 0.4f > houseMinX && newMinX - 0.4f < houseMaxX &&
        newMaxZ + 0.4f > houseMinZ && newMinZ - 0.4f < houseMaxZ
    ) {
        _gardenMessage.value = "Ahır evin üzerine taşınamaz."
        return false
    }
    for (p in plots) {
        if (p.species.isNotBlank()) {
            val c = Farm3DWorld.plotWorldCenter(p.slotIndex.toInt())
            if (c.x + Farm3DWorld.PLOT_SIZE / 2 > newMinX && c.x - Farm3DWorld.PLOT_SIZE / 2 < newMaxX &&
                c.z + Farm3DWorld.PLOT_SIZE / 2 > newMinZ && c.z - Farm3DWorld.PLOT_SIZE / 2 < newMaxZ) {
                _gardenMessage.value = "Ekili tarla karesinin üzerine ahır taşınamaz."
                return false
            }
        }
    }
    val barnDecorToShift = decorItems.filter { d ->
        val mount = com.example.ui.farm3d.WallMount.decode(d.wallMount)
        if (mount != null) mount.wallId.startsWith("bw_")
        else d.zone == "barn" || Farm3DWorld.isInsideBarn(Farm3DWorld.normToWorldX(d.posX), Farm3DWorld.normToWorldZ(d.posY), oldBox, oldBoz)
    }
    val shiftedPairs = barnDecorToShift.map { d ->
        val nwX = Farm3DWorld.normToWorldX(d.posX) + actDx
        val nwZ = Farm3DWorld.normToWorldZ(d.posY) + actDz
        val moved = d.copy(
            posX = Farm3DWorld.worldToNormX(nwX),
            posY = Farm3DWorld.worldToNormY(nwZ)
        )
        d to moved
    }
    val afterFields = mapOf(
        "barnOffsetX" to nextBox.toDouble(),
        "barnOffsetZ" to nextBoz.toDouble()
    )
    return commitCompositeBuildingMove(chat, afterFields, shiftedPairs, "Ahır ve içindeki eşyalar bütün olarak taşındı!")
}

fun GardenViewModel.moveCustomBuildingBy(
    chat: ChatRoom,
    clusterIds: Set<String>,
    dx: Float,
    dz: Float,
    decorItems: List<GardenDecor>,
    plots: List<GardenPlot>,
    actorName: String
): Boolean {
    if (clusterIds.isEmpty()) return false
    if (clusterIds.any { it.startsWith("hw_") }) {
        return moveHouseBy(chat, dx, dz, decorItems, plots, actorName)
    }
    val list = editableWallList(chat)
    val decodedAll = list.filterNot { it == BASE_WALLS_INIT_MARKER }.mapNotNull { HouseWallSegment.decode(it) }
    val clusterWalls = decodedAll.filter { it.id in clusterIds }
    if (clusterWalls.isEmpty()) return false
    val bounds = Farm3DWorld.connectedComponentBounds(decodedAll, clusterIds)
    if (bounds != null && plots.any { p ->
            val c = Farm3DWorld.plotWorldCenter(p.slotIndex.toInt())
            val half = Farm3DWorld.PLOT_SIZE / 2
            p.species.isNotBlank() && c.x + half > bounds.minX + dx && c.x - half < bounds.maxX + dx &&
                c.z + half > bounds.minZ + dz && c.z - half < bounds.maxZ + dz
        }) {
        _gardenMessage.value = "Ekili tarla karesinin üzerine yapı taşınamaz."
        return false
    }
    val f2OverlayIds = if (bounds != null) {
        decodedAll.filter { w ->
            w.floor >= 2 && w.id !in clusterIds &&
                ((w.x0 + w.x1) * 0.5f) in (bounds.minX - 0.25f)..(bounds.maxX + 0.25f) &&
                ((w.z0 + w.z1) * 0.5f) in (bounds.minZ - 0.25f)..(bounds.maxZ + 0.25f)
        }.map { it.id }.toSet()
    } else emptySet()
    val allMoveWallIds = clusterIds + f2OverlayIds

    // Validate each shifted floor-1 wall segment
    for (seg in clusterWalls.filter { it.floor <= 1 }) {
        val v = Farm3DWorld.validateWallPlacement(
            seg.x0 + dx, seg.z0 + dz, seg.x1 + dx, seg.z1 + dz, decorItems, plots.filter { it.species.isNotBlank() }
        )
        if (!v.valid) {
            _gardenMessage.value = v.reason
            return false
        }
    }
    val nextWalls = list.map { encoded ->
        if (encoded == BASE_WALLS_INIT_MARKER) encoded
        else {
            val seg = HouseWallSegment.decode(encoded)
            if (seg != null && seg.id in allMoveWallIds) {
                seg.copy(x0 = seg.x0 + dx, z0 = seg.z0 + dz, x1 = seg.x1 + dx, z1 = seg.z1 + dz).encode()
            } else encoded
        }
    }
    // Shift any custom roof whose center lies inside old cluster bounds
    val nextRoofs = if (bounds != null) {
        chat.houseRoofsData.map { raw ->
            val r = CustomRoofSpec.decode(raw)
            if (r != null) {
                val rcx = (r.minX + r.maxX) * 0.5f
                val rcz = (r.minZ + r.maxZ) * 0.5f
                if (rcx in (bounds.minX - 0.5f)..(bounds.maxX + 0.5f) &&
                    rcz in (bounds.minZ - 0.5f)..(bounds.maxZ + 0.5f)
                ) {
                    r.copy(minX = r.minX + dx, maxX = r.maxX + dx, minZ = r.minZ + dz, maxZ = r.maxZ + dz).encode()
                } else raw
            } else raw
        }
    } else chat.houseRoofsData

    // Shift custom floor tiles (floor 1 and floor 2!) inside old bounds
    val nextFloors = chat.houseFloorsData.toMutableMap()
    val shiftedPairs = mutableListOf<Pair<GardenDecor, GardenDecor>>()
    if (bounds != null) {
        val shiftGx = dx.roundToInt()
        val shiftGz = dz.roundToInt()
        val toMove = mutableListOf<Triple<String, String, String>>()
        for ((key, style) in chat.houseFloorsData) {
            val parsed = com.example.data.model.parseFloorTileKey(key) ?: continue
            val gx = parsed.gx
            val gz = parsed.gz
            val cx = gx + 0.5f; val cz = gz + 0.5f
            if (cx in bounds.minX..bounds.maxX && cz in bounds.minZ..bounds.maxZ) {
                toMove.add(Triple(key, com.example.data.model.floorTileKey(gx + shiftGx, gz + shiftGz, parsed.floor), style))
            }
        }
        for ((oldKey, _, _) in toMove) nextFloors.remove(oldKey)
        for ((_, newKey, style) in toMove) nextFloors[newKey] = style

        for (d in decorItems) {
            val wx = Farm3DWorld.normToWorldX(d.posX)
            val wz = Farm3DWorld.normToWorldZ(d.posY)
            val mount = com.example.ui.farm3d.WallMount.decode(d.wallMount)
            val belongs = if (mount != null) mount.wallId in allMoveWallIds else wx in bounds.minX..bounds.maxX && wz in bounds.minZ..bounds.maxZ
            if (belongs && d.accessoryId != "wishing_well" && d.accessoryId != "woodshed") {
                val moved = d.copy(
                    posX = Farm3DWorld.worldToNormX(wx + dx),
                    posY = Farm3DWorld.worldToNormY(wz + dz)
                )
                shiftedPairs.add(d to moved)
            }
        }
    }

    val afterFields = mapOf(
        "houseWallsData" to nextWalls,
        "houseFloorsData" to nextFloors,
        "houseRoofsData" to nextRoofs
    )
    return commitCompositeBuildingMove(chat, afterFields, shiftedPairs, "Yapı bütün olarak yeni konumuna taşındı!")
}

fun GardenViewModel.moveRoomClusterBy(
    chat: ChatRoom,
    roomWallIds: Set<String>,
    dx: Float,
    dz: Float,
    decorItems: List<GardenDecor>,
    plots: List<GardenPlot>,
    actorName: String
): Boolean {
    if (roomWallIds.isEmpty()) return false
    if (roomWallIds.any { it.startsWith("hw_") }) {
        return moveHouseBy(chat, dx, dz, decorItems, plots, actorName)
    }
    return moveCustomBuildingBy(chat, roomWallIds, dx, dz, decorItems, plots, actorName)
}

fun GardenViewModel.deleteBuildingOrRoomCluster(
    chat: ChatRoom,
    clusterWallIds: Set<String>,
    decorItems: List<GardenDecor>,
    isRoom: Boolean
): Boolean {
    if (clusterWallIds.isEmpty()) return false
    if (!isRoom && clusterWallIds.any { it.startsWith("hw_") }) {
        _gardenMessage.value = "Ana ev tamamen silinemez; sadece taşıyabilir veya duvarlarını düzenleyebilirsin."
        return false
    }
    val list = editableWallList(chat)
    val decodedAll = list.filterNot { it == BASE_WALLS_INIT_MARKER }.mapNotNull { HouseWallSegment.decode(it) }
    val clusterWalls = decodedAll.filter { it.id in clusterWallIds }
    if (clusterWalls.isEmpty()) return false
    val bounds = Farm3DWorld.connectedComponentBounds(decodedAll, clusterWallIds)
    val removeWallIds = if (!isRoom && bounds != null) {
        val f2Overlay = decodedAll.filter { w ->
            w.floor >= 2 && w.id !in clusterWallIds &&
                ((w.x0 + w.x1) * 0.5f) in (bounds.minX - 0.25f)..(bounds.maxX + 0.25f) &&
                ((w.z0 + w.z1) * 0.5f) in (bounds.minZ - 0.25f)..(bounds.maxZ + 0.25f)
        }.map { it.id }.toSet()
        clusterWallIds + f2Overlay
    } else {
        clusterWallIds
    }
    val targetFloor = if (isRoom) clusterWalls.first().floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS) else null
    val nextWalls = listOf(BASE_WALLS_INIT_MARKER) + decodedAll.filterNot { it.id in removeWallIds }.map { it.encode() }
    val nextFloors = chat.houseFloorsData.toMutableMap()
    if (bounds != null) {
        val toRemove = nextFloors.keys.filter { key ->
            val p = com.example.data.model.parseFloorTileKey(key) ?: return@filter false
            val floorMatches = targetFloor == null || p.floor == targetFloor
            val cx = p.gx + 0.5f; val cz = p.gz + 0.5f
            floorMatches && cx in bounds.minX..bounds.maxX && cz in bounds.minZ..bounds.maxZ
        }
        toRemove.forEach { nextFloors.remove(it) }
    }
    val nextRoofs = if (!isRoom && bounds != null) {
        chat.houseRoofsData.filter { raw ->
            val r = CustomRoofSpec.decode(raw) ?: return@filter true
            val rcx = (r.minX + r.maxX) * 0.5f
            val rcz = (r.minZ + r.maxZ) * 0.5f
            !(rcx in (bounds.minX - 0.5f)..(bounds.maxX + 0.5f) &&
                rcz in (bounds.minZ - 0.5f)..(bounds.maxZ + 0.5f))
        }
    } else chat.houseRoofsData
    val nextOpenList = sanitizedOpenListForWalls(chat.openWindowKeys, nextWalls)
    val decorToDelete = decorItems.filter { d ->
        if (d.id.startsWith("std_") || d.accessoryId in setOf("wishing_well", "woodshed")) return@filter false
        val mount = com.example.ui.farm3d.WallMount.decode(d.wallMount)
        if (mount != null) return@filter mount.wallId in removeWallIds
        if (bounds == null) return@filter false
        val wx = Farm3DWorld.normToWorldX(d.posX)
        val wz = Farm3DWorld.normToWorldZ(d.posY)
        val floorMatches = targetFloor == null || d.floorLevel == targetFloor
        floorMatches && wx in bounds.minX..bounds.maxX && wz in bounds.minZ..bounds.maxZ
    }
    val msg = if (isRoom) "Oda, duvarları ve içindeki eşyalarla silindi." else "Bina, çatısı ve içindeki eşyalarla silindi."
    if (isTesterMode) {
        mutateTrackedStructure {
            it.copy(
                houseWallsData = nextWalls,
                houseFloorsData = nextFloors,
                houseRoofsData = nextRoofs,
                openWindowKeys = nextOpenList
            )
        }
        decorToDelete.forEach { removeDecor(it, chat.memberUids) }
        _gardenMessage.value = msg
        return true
    }
    viewModelScope.launch {
        updateTrackedStructure(
            chat,
            mapOf(
                "houseWallsData" to nextWalls,
                "houseFloorsData" to nextFloors,
                "houseRoofsData" to nextRoofs,
                "openWindowKeys" to nextOpenList
            )
        )?.onSuccess {
            decorToDelete.forEach { removeDecor(it, chat.memberUids) }
            _gardenMessage.value = msg
        }
    }
    return true
}

fun GardenViewModel.equipWardrobeItem(
    chat: ChatRoom,
    selfAvatar: GardenAvatar,
    itemId: String,
    actorName: String
) {
    val item = WardrobeCatalog.byId(itemId) ?: return
    val owned = WardrobeCatalog.defaultUnlockedIds + selfAvatar.unlockedOutfits
    if (item.id !in owned) {
        _gardenMessage.value = "Bu parça kilitli (${item.cost} Parıltı)."
        return
    }
    val top = if (item.slot == WardrobeSlot.TOP) item.id else selfAvatar.outfitTop
    val bot = if (item.slot == WardrobeSlot.BOTTOM) item.id else selfAvatar.outfitBottom
    val hat = if (item.slot == WardrobeSlot.HAT) item.id else selfAvatar.outfitHat
    val shoe = if (item.slot == WardrobeSlot.SHOES) item.id else selfAvatar.outfitShoes
    syncAvatar(
        chat = chat,
        displayName = actorName,
        avatarId = selfAvatar.avatarId,
        offlineRoutine = selfAvatar.offlineRoutine,
        posX = selfAvatar.posX,
        posY = selfAvatar.posY,
        facingLeft = selfAvatar.facingLeft,
        activeAction = selfAvatar.activeAction,
        zone = selfAvatar.zone,
        outfitTop = top,
        outfitBottom = bot,
        outfitHat = hat,
        outfitShoes = shoe
    )
    _gardenMessage.value = "${item.name} giyildi."
}

fun GardenViewModel.unlockWardrobeItem(
    chat: ChatRoom,
    selfAvatar: GardenAvatar,
    itemId: String,
    actorName: String
) {
    val item = WardrobeCatalog.byId(itemId) ?: return
    val owned = WardrobeCatalog.defaultUnlockedIds + selfAvatar.unlockedOutfits
    if (item.id in owned) {
        equipWardrobeItem(chat, selfAvatar, itemId, actorName)
        return
    }
    val cost = item.cost.toLong()
    if (chat.gardenSparkles < cost) {
        _gardenMessage.value = "${item.name} için $cost Parıltı gerekli."
        return
    }
    val nextUnlocked = (selfAvatar.unlockedOutfits + item.id).distinct()
    val top = if (item.slot == WardrobeSlot.TOP) item.id else selfAvatar.outfitTop
    val bot = if (item.slot == WardrobeSlot.BOTTOM) item.id else selfAvatar.outfitBottom
    val hat = if (item.slot == WardrobeSlot.HAT) item.id else selfAvatar.outfitHat
    val shoe = if (item.slot == WardrobeSlot.SHOES) item.id else selfAvatar.outfitShoes

    if (isTesterMode) {
        mutateLocalChat { it.copy(gardenSparkles = (it.gardenSparkles - cost).coerceAtLeast(0L)) }
        syncAvatar(
            chat = chat,
            displayName = actorName,
            avatarId = selfAvatar.avatarId,
            offlineRoutine = selfAvatar.offlineRoutine,
            posX = selfAvatar.posX,
            posY = selfAvatar.posY,
            facingLeft = selfAvatar.facingLeft,
            activeAction = selfAvatar.activeAction,
            zone = selfAvatar.zone,
            outfitTop = top,
            outfitBottom = bot,
            outfitHat = hat,
            outfitShoes = shoe,
            unlockedOutfits = nextUnlocked
        )
        _gardenMessage.value = "${item.name} açıldı ve askıdan giyildi!"
        return
    }
    viewModelScope.launch {
        repository?.spendSparkles(chat, cost, "$actorName ${item.name} açtı")
            ?.onSuccess {
                syncAvatar(
                    chat = chat,
                    displayName = actorName,
                    avatarId = selfAvatar.avatarId,
                    offlineRoutine = selfAvatar.offlineRoutine,
                    posX = selfAvatar.posX,
                    posY = selfAvatar.posY,
                    facingLeft = selfAvatar.facingLeft,
                    activeAction = selfAvatar.activeAction,
                    zone = selfAvatar.zone,
                    outfitTop = top,
                    outfitBottom = bot,
                    outfitHat = hat,
                    outfitShoes = shoe,
                    unlockedOutfits = nextUnlocked
                )
                _gardenMessage.value = "${item.name} açıldı ve giyildi!"
            }
            ?.onFailure { err -> _gardenMessage.value = err.localizedMessage ?: "Satın alma başarısız." }
    }
}

fun GardenViewModel.setRidingHorseState(
    chat: ChatRoom,
    selfAvatar: GardenAvatar,
    riding: Boolean,
    actorName: String
) {
    syncAvatar(
        chat = chat,
        displayName = actorName,
        avatarId = selfAvatar.avatarId,
        offlineRoutine = selfAvatar.offlineRoutine,
        posX = selfAvatar.posX,
        posY = selfAvatar.posY,
        facingLeft = selfAvatar.facingLeft,
        activeAction = if (riding) "ride_horse" else "idle",
        zone = selfAvatar.zone,
        ridingHorse = riding
    )
}

fun GardenViewModel.addHouseFloor(
    chat: ChatRoom,
    decorItems: List<GardenDecor>,
    actorName: String
): Int? {
    val currentMax = Farm3DWorld.builtFloorCount(chat.houseFloorsData, chat.houseWallsData, decorItems)
    if (currentMax >= com.example.data.model.MAX_HOUSE_FLOORS) {
        _gardenMessage.value = "En fazla ${com.example.data.model.MAX_HOUSE_FLOORS} kat eklenebilir."
        return null
    }
    val nextFloor = currentMax + 1
    val nextFloors = chat.houseFloorsData.toMutableMap()
    val hox = chat.houseOffsetX.toFloat()
    val hoz = chat.houseOffsetZ.toFloat()
    // Seed floor tiles matching the previous floor (or main house bounds) so the new level is immediately usable
    val prevTiles = chat.houseFloorsData.entries.mapNotNull { (k, style) ->
        if (style == com.example.data.model.REMOVED_FLOOR_STYLE) return@mapNotNull null
        val p = com.example.data.model.parseFloorTileKey(k) ?: return@mapNotNull null
        if (p.floor == currentMax) (p.gx to p.gz) to style else null
    }
    if (prevTiles.isNotEmpty() && currentMax >= 2) {
        for ((cell, style) in prevTiles) {
            nextFloors[com.example.data.model.floorTileKey(cell.first, cell.second, nextFloor)] = style
        }
    } else {
        val x0 = kotlin.math.floor(Farm3DWorld.HOUSE_MIN_X + hox).toInt()
        val x1 = kotlin.math.floor(Farm3DWorld.HOUSE_MAX_X + hox - 0.01f).toInt()
        val z0 = kotlin.math.floor(Farm3DWorld.HOUSE_MIN_Z + hoz).toInt()
        val z1 = kotlin.math.floor(Farm3DWorld.HOUSE_MAX_Z + hoz - 0.01f).toInt()
        for (gx in x0..x1) {
            for (gz in z0..z1) {
                nextFloors[com.example.data.model.floorTileKey(gx, gz, nextFloor)] = "oak"
            }
        }
    }
    val msg = "$nextFloor. kat eklendi! Duvar örebilir veya merdivenle bağlayabilirsin."
    if (isTesterMode) {
        mutateTrackedStructure { it.copy(houseFloorsData = nextFloors) }
        _gardenMessage.value = msg
        return nextFloor
    }
    viewModelScope.launch {
        updateTrackedStructure(
            chat,
            mapOf(
                "houseFloorsData" to nextFloors,
                "gardenLastAction" to "$actorName $nextFloor. katı ekledi"
            )
        )?.onSuccess { _gardenMessage.value = msg }
    }
    return nextFloor
}

data class FloorDeleteImpact(val floor: Int, val tileCount: Int, val wallCount: Int, val decorCount: Int) {
    val isEmpty: Boolean get() = tileCount == 0 && wallCount == 0 && decorCount == 0
    val hasContent: Boolean get() = wallCount > 0 || decorCount > 0
}

fun floorDeleteImpact(
    chat: ChatRoom,
    decorItems: List<GardenDecor>,
    floor: Int
): FloorDeleteImpact {
    val tiles = chat.houseFloorsData.count { (k, style) ->
        style != com.example.data.model.REMOVED_FLOOR_STYLE &&
            com.example.data.model.parseFloorTileKey(k)?.floor == floor
    }
    val walls = chat.houseWallsData.count { raw ->
        raw != BASE_WALLS_INIT_MARKER &&
            (HouseWallSegment.decode(raw)?.floor ?: 1) == floor
    }
    val decors = decorItems.count { it.floorLevel == floor }
    return FloorDeleteImpact(floor, tiles, walls, decors)
}

fun GardenViewModel.deleteHouseFloor(
    chat: ChatRoom,
    floorToDelete: Int,
    decorItems: List<GardenDecor>,
    actorName: String
): Boolean {
    if (floorToDelete <= 1) {
        _gardenMessage.value = "1. kat silinemez."
        return false
    }
    val nextFloors = chat.houseFloorsData.filterKeys { key ->
        com.example.data.model.parseFloorTileKey(key)?.floor != floorToDelete
    }
    val hasMarker = BASE_WALLS_INIT_MARKER in chat.houseWallsData
    val nextWalls = buildList {
        if (hasMarker) add(BASE_WALLS_INIT_MARKER)
        for (raw in chat.houseWallsData) {
            if (raw == BASE_WALLS_INIT_MARKER) continue
            val seg = HouseWallSegment.decode(raw) ?: continue
            if (seg.floor != floorToDelete) add(seg.encode())
        }
    }
    val nextRoofs = chat.houseRoofsData.filter { raw ->
        val rf = CustomRoofSpec.decode(raw)
        rf == null || rf.floor != floorToDelete
    }
    val removedDecors = decorItems.filter { it.floorLevel == floorToDelete }
    val beforeStruct = structureFields(chat)
    val afterStruct = mapOf(
        "houseFloorsData" to nextFloors,
        "houseWallsData" to nextWalls,
        "houseRoofsData" to nextRoofs
    )
    val msg = "$floorToDelete. kat ve üzerindeki öğeler silindi."
    if (isTesterMode) {
        val beforeDecors = localDecor?.value.orEmpty()
        val afterDecors = beforeDecors.filterNot { it.floorLevel == floorToDelete }
        mutateLocalChat { applyStructureFields(it, afterStruct) }
        localDecor?.value = afterDecors
        pushEditUndoRedo(
            undo = {
                mutateLocalChat { applyStructureFields(it, beforeStruct) }
                localDecor?.value = beforeDecors
                true
            },
            redo = {
                mutateLocalChat { applyStructureFields(it, afterStruct) }
                localDecor?.value = afterDecors
                true
            }
        )
        _gardenMessage.value = msg
        return true
    }
    viewModelScope.launch {
        val seq = beginTrackedEdit()
        try {
            val res = repository?.restoreExpansionIfUnchanged(chat.id, beforeStruct.filterKeys { it in afterStruct }, afterStruct)
            if (res?.isSuccess == true) {
                removedDecors.forEach { d -> repository.removeDecorIfUnchanged(chat.id, d) }
                pushEditUndoRedo(
                    sequence = seq,
                    undo = {
                        val restored = repository.restoreExpansionIfUnchanged(
                            chat.id, afterStruct, beforeStruct.filterKeys { it in afterStruct }
                        )?.isSuccess == true
                        if (restored) {
                            removedDecors.forEach { d -> repository.restoreDecorDocument(chat.id, d.memberUids, d) }
                        }
                        restored
                    },
                    redo = {
                        val reDeleted = repository.restoreExpansionIfUnchanged(
                            chat.id, beforeStruct.filterKeys { it in afterStruct }, afterStruct
                        )?.isSuccess == true
                        if (reDeleted) {
                            removedDecors.forEach { d -> repository.removeDecorIfUnchanged(chat.id, d) }
                        }
                        reDeleted
                    }
                )
                _gardenMessage.value = msg
            }
        } finally {
            finishTrackedEdit(seq)
        }
    }
    return true
}

fun GardenViewModel.setStairTargetFloor(
    chat: ChatRoom,
    decor: GardenDecor,
    targetFloor: Int,
    actorName: String
): GardenDecor {
    val safeTarget = targetFloor.coerceIn((decor.floorLevel + 1).coerceAtMost(com.example.data.model.MAX_HOUSE_FLOORS), com.example.data.model.MAX_HOUSE_FLOORS)
    val curSpec = com.example.data.model.ModelCustomSpec.decode(decor.customSpec)
    val baseFl = curSpec.floor.coerceIn(1, com.example.data.model.MAX_HOUSE_FLOORS)
    val updated = decor.copy(
        customSpec = curSpec.copy(stairTargetFloor = safeTarget.takeIf { it > baseFl + 1 }).encode()
    )
    saveOrPromoteDecorTransform(chat, updated, actorName)
    rememberDecorUndo(decor, updated)
    _gardenMessage.value = "Merdiven hedef katı $safeTarget. kat olarak ayarlandı."
    return updated
}

fun GardenViewModel.transferServedMealFromFridge(
    chat: ChatRoom,
    servedMealId: String,
    nextTargetId: String,
    actorName: String
): Boolean {
    if (nextTargetId !in com.example.data.model.ServedMeal.VALID_TARGETS || nextTargetId == "retro_fridge") return false
    val servedList = chat.servedMealsData.mapNotNull { com.example.data.model.ServedMeal.decode(it) }.toMutableList()
    val idx = servedList.indexOfFirst { it.id == servedMealId && it.target == "retro_fridge" }
        .takeIf { it >= 0 }
        ?: servedList.indexOfFirst { it.target == "retro_fridge" }
    if (idx < 0) return false
    val meal = servedList[idx]
    servedList[idx] = meal.copy(target = nextTargetId)
    val nextRaw = servedList.map { it.encode() }
    val whereLabel = when (nextTargetId) {
        "dining_table" -> "yemek masasına"
        "kitchen_counter" -> "amerikan mutfak tezgahına"
        "kitchen_bar" -> "amerikan bara"
        "coffee_table" -> "sehpaya"
        else -> "masaya"
    }
    val msg = "${meal.label} buzdolabından alınıp $whereLabel servis edildi!"
    if (isTesterMode) {
        mutateLocalChat { it.copy(servedMealsData = nextRaw) }
        _gardenMessage.value = msg
        return true
    }
    viewModelScope.launch {
        repository?.updateRoomExpansionFields(
            chat.id,
            mapOf("servedMealsData" to nextRaw, "gardenLastAction" to "$actorName: $msg")
        )?.onSuccess { _gardenMessage.value = msg }
    }
    return true
}

fun GardenViewModel.cleanupOrphanCurtains(
    chat: ChatRoom,
    decorItems: List<GardenDecor>,
    walls: List<HouseWallSegment>
): Int {
    val (_, orphans) = com.example.ui.farm3d.partitionOrphanCurtains(decorItems, walls)
    if (orphans.isEmpty()) return 0
    for (orphan in orphans) {
        if (!orphan.id.startsWith("std_")) {
            removeDecor(orphan, orphan.memberUids)
        }
    }
    _gardenMessage.value = "Pencere dışında kalan ${orphans.size} perde kaldırıldı."
    return orphans.size
}

