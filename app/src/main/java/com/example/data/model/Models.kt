package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val publicKeyB64: String = "",
    val avatarColorHex: String = "#4F6D5A",
    val statusText: String = "Avlu'da çevrimiçi",
    val online: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val phoneHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PhoneIndexEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarColorHex: String = "#4F6D5A",
    val publicKeyB64: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val kind: String = "direct",
    val createdBy: String = "",
    val lastMessagePreview: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageType: String = "text",
    val themeId: String = "sage",
    val bubbleStyle: String = "soft",
    val pattern: String = "arches",
    val cornerRadius: Long = 20L,
    val themeUpdatedBy: String = "",
    val avatarColorHex: String = "#4F6D5A",
    val encryptionKeyHint: String = "",
    val gardenSparkles: Long = 40L,
    val gardenMood: String = "auto",
    val gardenLastAction: String = "",
    val gardenXp: Long = 0L,
    val gardenLevel: Long = 1L,
    val gardenPantry: Map<String, Long> = emptyMap(),
    val gardenBadges: List<String> = emptyList(),
    val gardenWeather: String = "sunny",
    val gardenCity: String = "İstanbul",
    val gardenWeatherUpdatedAt: Timestamp? = null,
    val dailyQuestKey: String = "",
    val dailyQuestProgress: Map<String, Long> = emptyMap(),
    val gardenRoofOpen: Boolean = false,
    val roofMode: String = "cutaway",
    val roomWallColors: Map<String, String> = emptyMap(),
    val roomFloorStyles: Map<String, String> = emptyMap(),
    val houseFloorLevel: Long = 0L,
    val waterTroughLevel: Double = 1.0,
    val cornerFeedBowlLevel: Double = 1.0,
    val cornerWaterBowlLevel: Double = 1.0,
    val kitchenBarrelWater: Long = 8L,
    val gardenBarrelWater: Long = 10L,
    val woodshedLogCount: Long = 6L,
    val fireplaceWoodLevel: Long = 2L,
    val tvRemoteHolderUid: String = "",
    val coffeeTableItems: List<String> = emptyList(),
    val houseWallsData: List<String> = emptyList(),
    val houseFloorsData: Map<String, String> = emptyMap(),
    val houseRoofsData: List<String> = emptyList(),
    val houseOffsetX: Double = 0.0,
    val houseOffsetZ: Double = 0.0,
    val barnOffsetX: Double = 0.0,
    val barnOffsetZ: Double = 0.0,
    val forestCutData: Map<String, Long> = emptyMap(),
    val clearedPileIds: List<String> = emptyList(),
    val activeCookingData: List<String> = emptyList(),
    val windSpeedKmh: Double = 8.0,
    val houseLightsOn: Boolean = true,
    val tvOn: Boolean = false,
    val sprinklerOffIds: List<String> = emptyList(),
    val openWindowKeys: List<String> = emptyList(),
    val openCurtainIds: List<String> = emptyList(),
    val openPropIds: List<String> = emptyList(),
    val openGateIds: List<String> = emptyList(),
    val fridgeOpen: Boolean = false,
    val wallStylesData: Map<String, String> = emptyMap(),
    val readyMealsData: List<String> = emptyList(),
    val servedMealsData: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val type: String = "text",
    val ciphertext: String = "",
    val iv: String = "",
    val quality: String = "",
    val caption: String = "",
    val durationSec: Long = 0L,
    val stickerId: String = "",
    val replyToText: String = "",
    val reactions: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GardenPlot(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val slotIndex: Long = 0L,
    val soilState: String = "tilled",
    val species: String = "",
    val stage: Long = 0L,
    val hydration: Long = 70L,
    val waterCount: Long = 0L,
    val plantedBy: String = "",
    val lastWateredBy: String = "",
    val lastWateredAt: Timestamp? = null,
    val fertilizedAt: Timestamp? = null,
    val bitten: Boolean = false,
    val bittenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

const val EMPTY_SOIL_RESET_MS = 6L * 60L * 60L * 1000L
const val FERTILIZER_DURATION_MS = 24L * 60L * 60L * 1000L

fun GardenPlot.isFertilized(nowMs: Long = System.currentTimeMillis()): Boolean {
    val applied = fertilizedAt?.toDate()?.time ?: return false
    return nowMs >= applied && nowMs - applied < FERTILIZER_DURATION_MS
}

/** Only empty cultivated soil expires; timestamps are server-backed in shared gardens. */
fun GardenPlot.shouldResetSoil(nowMs: Long): Boolean {
    if (species.isNotBlank() || soilState !in setOf("tilled", "fertile")) return false
    val changed = (updatedAt ?: createdAt)?.toDate()?.time ?: return false
    return nowMs >= changed && nowMs - changed >= EMPTY_SOIL_RESET_MS
}

@Keep
@IgnoreExtraProperties
data class GardenDecor(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val accessoryId: String = "lantern",
    val posX: Double = 0.5,
    val posY: Double = 0.5,
    val placedBy: String = "",
    val zone: String = "garden",
    val rotationDeg: Double = 0.0,
    val scale: Double = 1.0,
    val flipX: Boolean = false,
    val layerOrder: Long = 0L,
    val level: Long = 1L,
    val variant: String = "standard",
    val plantedAt: Timestamp? = null,
    val lastHarvestedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val wallMount: String = "",
    val customSpec: String = ""
)

@Keep
@IgnoreExtraProperties
data class GardenAvatar(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val userId: String = "",
    val displayName: String = "",
    val avatarId: String = "farm_girl",
    val offlineRoutine: String = "sleep",
    val posX: Double = 0.5,
    val posY: Double = 0.42,
    val facingLeft: Boolean = false,
    val activeAction: String = "idle",
    val emote: String = "",
    val emoteAt: Timestamp? = null,
    val zone: String = "garden",
    val gardenWaterCharges: Long = 10L,
    val kitchenWaterCharges: Long = 5L,
    val waterBucketCharges: Long = 0L,
    val outfitTop: String = "top_casual_sage",
    val outfitBottom: String = "bot_casual_jeans",
    val outfitHat: String = "hat_none",
    val outfitShoes: String = "shoe_casual_sneaker",
    val unlockedOutfits: List<String> = emptyList(),
    val ridingHorse: Boolean = false,
    val shivering: Boolean = false,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GardenPet(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val ownerUid: String = "",
    val species: String = "dog",
    val colorVariant: String = "golden",
    val name: String = "Pati",
    val zone: String = "garden",
    val posX: Double = 0.44,
    val posY: Double = 0.62,
    val facingLeft: Boolean = false,
    val mood: String = "happy",
    val level: Long = 1L,
    val energy: Long = 85L,
    val thirst: Long = 80L,
    val hygiene: Long = 90L,
    val routineState: String = "wander",
    val needsClean: Boolean = false,
    val messPosX: Double = 0.0,
    val messPosY: Double = 0.0,
    val lastPettedAt: Timestamp? = null,
    val lastCaredAt: Timestamp? = null,
    val lastFedAt: Timestamp? = null,
    val lastWateredAt: Timestamp? = null,
    val lastCleanedAt: Timestamp? = null,
    val nextPoopAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val chatTitle: String = "",
    val memberUids: List<String> = emptyList(),
    val callerId: String = "",
    val callerName: String = "",
    val callType: String = "voice",
    val quality: String = "hd",
    val status: String = "ringing",
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
