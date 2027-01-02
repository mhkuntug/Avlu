package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AvatarEmote
import com.example.data.model.ChatRoom
import com.example.data.model.DayPhase
import com.example.data.model.FarmCityOption
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmSeason
import com.example.data.model.FarmWeather
import com.example.data.model.GardenAvatar
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenDecor
import com.example.data.model.GardenPet
import com.example.data.model.GardenPlot
import com.example.data.model.isFertilized
import com.example.data.model.shouldResetSoil
import com.example.data.model.KitchenRecipe
import com.example.data.model.OfflineRoutine
import com.example.data.model.SocialActivity
import com.example.data.model.TesterGardenSeed
import com.example.data.model.UiState
import com.example.data.repository.AvluRepository
import com.example.data.repository.WeatherService
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GardenViewModel(
    internal val chatId: String,
    internal val repository: AvluRepository?,
    val isTesterMode: Boolean = false
) : ViewModel() {

    internal val localChat = if (isTesterMode) MutableStateFlow<ChatRoom?>(TesterGardenSeed.createChat()) else null
    private val localPlots = if (isTesterMode) MutableStateFlow(TesterGardenSeed.createPlots()) else null
    internal val localDecor = if (isTesterMode) MutableStateFlow(TesterGardenSeed.createDecor()) else null
    internal val localAvatars = if (isTesterMode) MutableStateFlow(TesterGardenSeed.createAvatars()) else null
    internal val localPets = if (isTesterMode) MutableStateFlow(TesterGardenSeed.createPets()) else null

    val currentUserId: String
        get() = if (isTesterMode) TesterGardenSeed.TESTER_UID else repository?.currentUidOrNull().orEmpty()

    val chatState: StateFlow<UiState<ChatRoom?>> = if (isTesterMode && localChat != null) {
        localChat
            .map<ChatRoom?, UiState<ChatRoom?>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Success(localChat.value))
    } else {
        requireNotNull(repository).observeChat(chatId)
            .map<ChatRoom?, UiState<ChatRoom?>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Bahçe yüklenemedi"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    val plotsState: StateFlow<List<GardenPlot>> = if (isTesterMode && localPlots != null) {
        localPlots.asStateFlow()
    } else {
        requireNotNull(repository).observeGardenPlots(chatId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val decorState: StateFlow<List<GardenDecor>> = if (isTesterMode && localDecor != null) {
        localDecor.asStateFlow()
    } else {
        requireNotNull(repository).observeGardenDecor(chatId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val avatarsState: StateFlow<List<GardenAvatar>> = if (isTesterMode && localAvatars != null) {
        localAvatars.asStateFlow()
    } else {
        requireNotNull(repository).observeGardenAvatars(chatId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val petsState: StateFlow<List<GardenPet>> = if (isTesterMode && localPets != null) {
        localPets.asStateFlow()
    } else {
        requireNotNull(repository).observeGardenPets(chatId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    internal val _gardenMessage = MutableStateFlow<String?>(null)
    val gardenMessage: StateFlow<String?> = _gardenMessage.asStateFlow()

    internal val _weatherTempC = MutableStateFlow<Double?>(if (isTesterMode) 22.0 else null)
    val weatherTempC: StateFlow<Double?> = _weatherTempC.asStateFlow()

    internal val _windSpeedKmh = MutableStateFlow(if (isTesterMode) 8f else 8f)
    val windSpeedKmh: StateFlow<Float> = _windSpeedKmh.asStateFlow()

    internal val _readyMealNotification = MutableStateFlow<String?>(null)
    val readyMealNotification: StateFlow<String?> = _readyMealNotification.asStateFlow()

    fun dismissReadyMealNotification() {
        _readyMealNotification.value = null
    }

    private val _weatherLoading = MutableStateFlow(false)
    val weatherLoading: StateFlow<Boolean> = _weatherLoading.asStateFlow()

    // Instant tester overrides (only active in Test Bahçesi mode)
    private val _testerSeasonOverride = MutableStateFlow<FarmSeason?>(null)
    val testerSeasonOverride: StateFlow<FarmSeason?> = _testerSeasonOverride.asStateFlow()

    private val _testerWeatherOverride = MutableStateFlow<String?>(null)
    val testerWeatherOverride: StateFlow<String?> = _testerWeatherOverride.asStateFlow()

    private val _testerPhaseOverride = MutableStateFlow<DayPhase?>(null)
    val testerPhaseOverride: StateFlow<DayPhase?> = _testerPhaseOverride.asStateFlow()

    fun setTesterSeason(season: FarmSeason?) {
        if (!isTesterMode) return
        _testerSeasonOverride.value = season
        _gardenMessage.value = "Mevsim: ${season?.label ?: "Otomatik"}"
    }

    fun setTesterWeather(weatherId: String?) {
        if (!isTesterMode) return
        _testerWeatherOverride.value = weatherId
        val weather = FarmWeather.byId(weatherId ?: "sunny")
        val keepStrongWind = FarmWeather.isStrongWind(_windSpeedKmh.value.toDouble()) && weather != FarmWeather.WINDY
        val wind = when (weather) {
            FarmWeather.STORM -> 42.0
            FarmWeather.WINDY -> 36.0
            FarmWeather.HEAVY_RAIN -> if (keepStrongWind) 34.0 else 18.0
            FarmWeather.RAIN -> if (keepStrongWind) 32.0 else 12.0
            else -> if (keepStrongWind) 32.0 else 8.0
        }
        _windSpeedKmh.value = wind.toFloat()
        mutateLocalChat { it.copy(gardenWeather = weather.id, windSpeedKmh = wind) }
        _gardenMessage.value = "Hava: ${FarmWeather.displayLabel(weather, wind)}"
    }

    fun setTesterStrongWind(enabled: Boolean) {
        if (!isTesterMode) return
        val currentWeather = FarmWeather.byId(_testerWeatherOverride.value ?: localChat?.value?.gardenWeather ?: "sunny")
        val wind = if (enabled) 36.0 else if (currentWeather == FarmWeather.WINDY) 32.0 else if (currentWeather == FarmWeather.HEAVY_RAIN) 18.0 else 8.0
        _windSpeedKmh.value = wind.toFloat()
        mutateLocalChat { it.copy(windSpeedKmh = wind) }
        _gardenMessage.value = "Hava: ${FarmWeather.displayLabel(currentWeather, wind)}"
    }

    fun setTesterPhase(phase: DayPhase?) {
        if (!isTesterMode) return
        _testerPhaseOverride.value = phase
        _gardenMessage.value = "Zaman: ${phase?.label ?: "Otomatik"}"
    }

    internal fun nowTs(): Timestamp = Timestamp(Date())

    internal fun mutateLocalChat(transform: (ChatRoom) -> ChatRoom) {
        val flow = localChat ?: return
        val current = flow.value ?: return
        flow.value = transform(current).copy(updatedAt = nowTs())
    }

    private data class EditHistoryEntry(
        val undo: suspend () -> Boolean,
        val redo: (suspend () -> Boolean)? = null
    )

    private val editUndo = sortedMapOf<Long, EditHistoryEntry>()
    private val editRedo = sortedMapOf<Long, EditHistoryEntry>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()
    private var editSequence = 0L
    private val pendingEdits = mutableSetOf<Long>()
    fun beginTrackedEdit(): Long = (++editSequence).also { pendingEdits.add(it) }
    fun finishTrackedEdit(sequence: Long) { pendingEdits.remove(sequence) }
    private var undoRunning = false

    internal fun pushEditUndo(sequence: Long = ++editSequence, action: suspend () -> Boolean) {
        pushEditUndoRedo(sequence, undo = action, redo = null)
    }

    internal fun pushEditUndoRedo(
        sequence: Long = ++editSequence,
        undo: suspend () -> Boolean,
        redo: (suspend () -> Boolean)?
    ) {
        editUndo[sequence] = EditHistoryEntry(undo = undo, redo = redo)
        if (editUndo.size > 24) editUndo.remove(editUndo.firstKey())
        editRedo.clear()
        _canUndo.value = editUndo.isNotEmpty()
        _canRedo.value = false
    }

    internal fun structureFields(chat: ChatRoom): Map<String, Any> = mapOf(
        "houseWallsData" to chat.houseWallsData,
        "openWindowKeys" to chat.openWindowKeys,
        "houseFloorsData" to chat.houseFloorsData,
        "houseRoofsData" to chat.houseRoofsData,
        "houseOffsetX" to chat.houseOffsetX,
        "houseOffsetZ" to chat.houseOffsetZ,
        "barnOffsetX" to chat.barnOffsetX,
        "barnOffsetZ" to chat.barnOffsetZ,
        "forestCutData" to chat.forestCutData,
        "roomWallColors" to (FarmLifeCatalog.defaultRoomWalls + chat.roomWallColors),
        "roomFloorStyles" to (FarmLifeCatalog.defaultRoomFloors + chat.roomFloorStyles)
    )

    @Suppress("UNCHECKED_CAST")
    internal fun applyStructureFields(chat: ChatRoom, values: Map<String, Any>): ChatRoom = chat.copy(
        houseWallsData = values["houseWallsData"] as? List<String> ?: chat.houseWallsData,
        openWindowKeys = (values["openWindowKeys"] as? List<*>)?.filterIsInstance<String>() ?: chat.openWindowKeys,
        houseFloorsData = values["houseFloorsData"] as? Map<String, String> ?: chat.houseFloorsData,
        houseRoofsData = values["houseRoofsData"] as? List<String> ?: chat.houseRoofsData,
        houseOffsetX = (values["houseOffsetX"] as? Number)?.toDouble() ?: chat.houseOffsetX,
        houseOffsetZ = (values["houseOffsetZ"] as? Number)?.toDouble() ?: chat.houseOffsetZ,
        barnOffsetX = (values["barnOffsetX"] as? Number)?.toDouble() ?: chat.barnOffsetX,
        barnOffsetZ = (values["barnOffsetZ"] as? Number)?.toDouble() ?: chat.barnOffsetZ,
        forestCutData = values["forestCutData"] as? Map<String, Long> ?: chat.forestCutData,
        roomWallColors = values["roomWallColors"] as? Map<String, String> ?: chat.roomWallColors,
        roomFloorStyles = values["roomFloorStyles"] as? Map<String, String> ?: chat.roomFloorStyles,
        gardenSparkles = (values["gardenSparkles"] as? Number)?.toLong() ?: chat.gardenSparkles
    )

    private fun sameStructureValue(a: Any?, b: Any?): Boolean {
        if (a == b) return true
        if (a is Number && b is Number) {
            return kotlin.math.abs(a.toDouble() - b.toDouble()) < 1e-6
        }
        return false
    }

    internal fun rememberStructureUndo(
        before: Map<String, Any>,
        after: Map<String, Any>,
        sequence: Long = ++editSequence,
        sparkleDeltaOnUndo: Long = 0L,
        decorPairs: List<Pair<GardenDecor, GardenDecor>> = emptyList()
    ) {
        val changed = before.keys.filter { it in after && !sameStructureValue(before[it], after[it]) }
        if (changed.isEmpty() && decorPairs.isEmpty()) return
        val restore = before.filterKeys { it in changed }
        val expected = after.filterKeys { it in changed }
        pushEditUndoRedo(
            sequence = sequence,
            undo = {
                if (isTesterMode) {
                    val current = localChat?.value ?: return@pushEditUndoRedo false
                    val curFields = structureFields(current)
                    if (expected.any { (key, value) -> !sameStructureValue(curFields[key], value) }) return@pushEditUndoRedo false
                    val curDecors = localDecor?.value.orEmpty()
                    for ((_, afterDecor) in decorPairs) {
                        val live = curDecors.firstOrNull { it.id == afterDecor.id } ?: return@pushEditUndoRedo false
                        if (!sameDecorTransform(live, afterDecor)) return@pushEditUndoRedo false
                    }
                    val restoreById = decorPairs.associate { (b, a) -> a.id to b }
                    if (localDecor != null && restoreById.isNotEmpty()) {
                        localDecor.value = curDecors.map { current -> restoreById[current.id]?.let { restoreTransform(current, it) } ?: current }
                    }
                    mutateLocalChat {
                        val updated = applyStructureFields(it, restore)
                        if (sparkleDeltaOnUndo != 0L) {
                            updated.copy(gardenSparkles = (updated.gardenSparkles + sparkleDeltaOnUndo).coerceAtLeast(0L))
                        } else updated
                    }
                    true
                } else {
                    repository?.restoreExpansionIfUnchanged(
                        chatId = chatId,
                        expected = expected,
                        restore = restore,
                        sparkleDelta = sparkleDeltaOnUndo,
                        decorPairs = decorPairs
                    )?.isSuccess == true
                }
            },
            redo = {
                if (isTesterMode) {
                    val current = localChat?.value ?: return@pushEditUndoRedo false
                    val curFields = structureFields(current)
                    if (restore.any { (key, value) -> !sameStructureValue(curFields[key], value) }) return@pushEditUndoRedo false
                    val curDecors = localDecor?.value.orEmpty()
                    for ((beforeDecor, _) in decorPairs) {
                        val live = curDecors.firstOrNull { it.id == beforeDecor.id } ?: return@pushEditUndoRedo false
                        if (!sameDecorTransform(live, beforeDecor)) return@pushEditUndoRedo false
                    }
                    val redoById = decorPairs.associate { (b, a) -> b.id to a }
                    if (localDecor != null && redoById.isNotEmpty()) {
                        localDecor.value = curDecors.map { current -> redoById[current.id]?.let { restoreTransform(current, it) } ?: current }
                    }
                    mutateLocalChat {
                        val updated = applyStructureFields(it, expected)
                        if (sparkleDeltaOnUndo != 0L) {
                            updated.copy(gardenSparkles = (updated.gardenSparkles - sparkleDeltaOnUndo).coerceAtLeast(0L))
                        } else updated
                    }
                    true
                } else {
                    repository?.restoreExpansionIfUnchanged(
                        chatId = chatId,
                        expected = restore,
                        restore = expected,
                        sparkleDelta = -sparkleDeltaOnUndo,
                        decorPairs = decorPairs.map { (b, a) -> a to b }
                    )?.isSuccess == true
                }
            }
        )
    }

    /** A composite move is persisted and recorded as exactly one edit. */
    internal fun commitCompositeBuildingMove(
        chat: ChatRoom, fields: Map<String, Any>, pairs: List<Pair<GardenDecor, GardenDecor>>, message: String
    ): Boolean {
        if (undoRunning || pendingEdits.isNotEmpty()) {
            _gardenMessage.value = "Önceki düzenleme kaydediliyor; biraz bekle."
            return false
        }
        // The cart's authoritative position lives in the room map, not a decor document.
        val cart = pairs.firstOrNull { it.first.accessoryId == "wheelbarrow" }
        val decorPairs = pairs.filterNot { it.first.accessoryId == "wheelbarrow" }
        if (decorPairs.any { (_, d) -> d.posX !in 0.0..1.0 || d.posY !in 0.0..1.0 }) {
            _gardenMessage.value = "Bina içindeki bir eşya bahçe sınırını aşar."
            return false
        }
        val after = fields.toMutableMap()
        if (cart != null) {
            val logs = (chat.forestCutData[com.example.data.model.WHEELBARROW_LOGS_KEY] ?: 0L).toInt()
            after["forestCutData"] = chat.forestCutData + com.example.data.model.wheelbarrowParkingData(cart.second, logs)
        }
        val before = structureFields(chat).filterKeys { it in after }
        val seq = beginTrackedEdit()
        if (isTesterMode) {
            try {
                val live = localChat?.value ?: return false
                if (before.any { (key, value) -> !sameStructureValue(structureFields(live)[key], value) }) return false
                val current = localDecor?.value.orEmpty()
                if (decorPairs.any { (old, _) -> current.none { it.id == old.id && sameDecorTransform(it, old) } }) return false
                val moved = decorPairs.associate { (old, next) -> old.id to next }
                if (localDecor != null) localDecor.value = current.map { d -> moved[d.id]?.let { restoreTransform(d, it) } ?: d }
                mutateLocalChat { applyStructureFields(it, after) }
                rememberStructureUndo(before, after, seq, decorPairs = decorPairs)
                _gardenMessage.value = message
                return true
            } finally { finishTrackedEdit(seq) }
        }
        viewModelScope.launch {
            try {
                val result = repository?.restoreExpansionIfUnchanged(chat.id, before, after,
                    decorPairs = decorPairs.map { (old, next) -> next to old }, createMissingStarters = true)
                if (result?.isSuccess == true) {
                    rememberStructureUndo(before, after, seq, decorPairs = decorPairs)
                    _gardenMessage.value = message
                } else _gardenMessage.value = "Bina taşınamadı; hiçbir parçası değiştirilmedi."
            } finally { finishTrackedEdit(seq) }
        }
        return true
    }

    private fun restoreTransform(current: GardenDecor, target: GardenDecor) = current.copy(
        posX = target.posX, posY = target.posY, rotationDeg = target.rotationDeg, scale = target.scale,
        level = target.level, zone = target.zone, flipX = target.flipX, layerOrder = target.layerOrder,
        wallMount = target.wallMount, customSpec = target.customSpec)

    private fun adjustLocalEditProgress(sparkles: Long, xp: Long) {
        mutateLocalChat {
            val nextXp = (it.gardenXp + xp).coerceAtLeast(0L)
            it.copy(gardenSparkles = (it.gardenSparkles + sparkles).coerceAtLeast(0L),
                gardenXp = nextXp, gardenLevel = FarmLifeCatalog.levelFromXp(nextXp).first)
        }
    }

    internal fun mutateTrackedStructure(
        sparkleDeltaOnUndo: Long? = null,
        transform: (ChatRoom) -> ChatRoom
    ) {
        val before = localChat?.value ?: return
        mutateLocalChat { cur ->
            val next = transform(cur)
            if (next.houseWallsData != cur.houseWallsData && next.houseRoofsData == cur.houseRoofsData) {
                val decodedWalls = next.houseWallsData
                    .filterNot { it == com.example.data.model.BASE_WALLS_INIT_MARKER }
                    .mapNotNull { com.example.data.model.HouseWallSegment.decode(it) }
                val reconciled = reconcileCustomRoofsForWalls(
                    next.houseRoofsData, decodedWalls, next.houseOffsetX.toFloat(), next.houseOffsetZ.toFloat()
                )
                if (reconciled != next.houseRoofsData) next.copy(houseRoofsData = reconciled) else next
            } else next
        }
        val after = localChat?.value ?: return
        val computedDelta = sparkleDeltaOnUndo ?: (before.gardenSparkles - after.gardenSparkles)
        rememberStructureUndo(
            before = structureFields(before),
            after = structureFields(after),
            sparkleDeltaOnUndo = computedDelta
        )
    }

    internal suspend fun updateTrackedStructure(chat: ChatRoom, fields: Map<String, Any>): Result<Unit>? {
        val sequence = beginTrackedEdit()
        try {
            val effectiveFields = if ("houseWallsData" in fields && "houseRoofsData" !in fields) {
                @Suppress("UNCHECKED_CAST")
                val rawWalls = fields["houseWallsData"] as? List<String>
                if (rawWalls != null) {
                    val decodedWalls = rawWalls
                        .filterNot { it == com.example.data.model.BASE_WALLS_INIT_MARKER }
                        .mapNotNull { com.example.data.model.HouseWallSegment.decode(it) }
                    val reconciled = reconcileCustomRoofsForWalls(
                        chat.houseRoofsData, decodedWalls, chat.houseOffsetX.toFloat(), chat.houseOffsetZ.toFloat()
                    )
                    if (reconciled != chat.houseRoofsData) fields + ("houseRoofsData" to reconciled) else fields
                } else fields
            } else fields
            val before = structureFields(chat).filterKeys { it in effectiveFields }
            val afterSparkles = (effectiveFields["gardenSparkles"] as? Number)?.toLong() ?: chat.gardenSparkles
            val delta = afterSparkles - chat.gardenSparkles
            val result = repository?.restoreExpansionIfUnchanged(chat.id, before,
                effectiveFields.filterKeys { it != "gardenSparkles" }, sparkleDelta = delta)
            if (result?.isSuccess == true) {
                rememberStructureUndo(before, effectiveFields, sequence, sparkleDeltaOnUndo = -delta)
            } else _gardenMessage.value = "Düzenleme kaydedilemedi; güncel yapı veya parıltı durumunu kontrol et."
            return result
        } finally { finishTrackedEdit(sequence) }
    }

    fun rememberDecorUndo(
        before: GardenDecor,
        after: GardenDecor,
        sequence: Long = ++editSequence,
        sparkleDeltaOnUndo: Long = 0L,
        xpDeltaOnUndo: Long = 0L,
        onRestored: (GardenDecor) -> Unit = {}
    ) {
        if (sameDecorTransform(before, after) && sparkleDeltaOnUndo == 0L && xpDeltaOnUndo == 0L) return
        pushEditUndoRedo(
            sequence = sequence,
            undo = {
                val success = if (isTesterMode && localDecor != null) {
                    val current = localDecor.value.firstOrNull { it.id == after.id }
                    if (current == null || !sameDecorTransform(current, after)) false
                    else {
                        localDecor.value = localDecor.value.map { if (it.id == after.id) restoreTransform(it, before) else it }
                        adjustLocalEditProgress(sparkleDeltaOnUndo, xpDeltaOnUndo)
                        true
                    }
                } else {
                    repository?.restoreDecorIfUnchanged(chatId, after, before, sparkleDeltaOnUndo, xpDeltaOnUndo)?.isSuccess == true
                }
                if (success) onRestored(before.copy(id = after.id))
                success
            },
            redo = {
                val success = if (isTesterMode && localDecor != null) {
                    val current = localDecor.value.firstOrNull { it.id == before.id }
                    if (current == null || !sameDecorTransform(current, before)) false
                    else {
                        localDecor.value = localDecor.value.map { if (it.id == before.id) restoreTransform(it, after) else it }
                        adjustLocalEditProgress(-sparkleDeltaOnUndo, -xpDeltaOnUndo)
                        true
                    }
                } else {
                    repository?.restoreDecorIfUnchanged(chatId, before, after, -sparkleDeltaOnUndo, -xpDeltaOnUndo)?.isSuccess == true
                }
                if (success) onRestored(after.copy(id = before.id))
                success
            }
        )
    }

    fun rememberWheelbarrowUndo(chat: ChatRoom, before: GardenDecor, after: GardenDecor, logs: Int, sequence: Long = ++editSequence, onRestored: (GardenDecor) -> Unit) {
        if (sameDecorTransform(before, after)) return
        val cargoKey = com.example.data.model.WHEELBARROW_LOGS_KEY
        val data = com.example.data.model.wheelbarrowParkingData(before, logs).filterKeys { it != cargoKey }
        val expected = com.example.data.model.wheelbarrowParkingData(after, logs).filterKeys { it != cargoKey }
        pushEditUndoRedo(
            sequence = sequence,
            undo = {
                val success = if (isTesterMode) {
                    val current = localChat?.value?.forestCutData.orEmpty()
                    if (expected.any { (key, value) -> current[key] != value }) false
                    else { mutateLocalChat { it.copy(forestCutData = it.forestCutData + data) }; true }
                } else repository?.restoreExpansionIfUnchanged(chat.id,
                    expected.mapKeys { "forestCutData.${it.key}" }, data.mapKeys { "forestCutData.${it.key}" })?.isSuccess == true
                if (success) onRestored(before)
                success
            },
            redo = {
                val success = if (isTesterMode) {
                    val current = localChat?.value?.forestCutData.orEmpty()
                    if (data.any { (key, value) -> current[key] != value }) false
                    else { mutateLocalChat { it.copy(forestCutData = it.forestCutData + expected) }; true }
                } else repository?.restoreExpansionIfUnchanged(chat.id,
                    data.mapKeys { "forestCutData.${it.key}" }, expected.mapKeys { "forestCutData.${it.key}" })?.isSuccess == true
                if (success) onRestored(after)
                success
            }
        )
    }

    internal fun sameDecorTransform(a: GardenDecor, b: GardenDecor) =
        a.posX == b.posX && a.posY == b.posY && a.rotationDeg == b.rotationDeg &&
            a.scale == b.scale && a.level == b.level && a.zone == b.zone && a.flipX == b.flipX &&
            a.layerOrder == b.layerOrder && a.wallMount == b.wallMount && a.customSpec == b.customSpec

    fun undoLastEdit() {
        if (undoRunning) return
        if (pendingEdits.isNotEmpty()) { _gardenMessage.value = "Düzenleme kaydediliyor; biraz bekle."; return }
        val sequence = editUndo.keys.lastOrNull()
        if (sequence == null) {
            _canUndo.value = false
            _gardenMessage.value = "Geri alınacak düzenleme yok."
            return
        }
        val entry = editUndo.getValue(sequence)
        undoRunning = true
        viewModelScope.launch {
            try {
                if (entry.undo()) {
                    editUndo.remove(sequence)
                    if (entry.redo != null) {
                        editRedo[sequence] = entry
                        if (editRedo.size > 24) editRedo.remove(editRedo.firstKey())
                    }
                    _canUndo.value = editUndo.isNotEmpty()
                    _canRedo.value = editRedo.isNotEmpty()
                    _gardenMessage.value = "Son düzenleme geri alındı."
                } else {
                    _gardenMessage.value = "Geri alınamadı; bağlantıyı veya eşya durumunu kontrol et. İşlem geçmişte korundu."
                }
            } finally { undoRunning = false }
        }
    }

    fun redoLastEdit() {
        if (undoRunning) return
        if (pendingEdits.isNotEmpty()) { _gardenMessage.value = "Düzenleme kaydediliyor; biraz bekle."; return }
        val sequence = editRedo.keys.lastOrNull()
        if (sequence == null) {
            _canRedo.value = false
            _gardenMessage.value = "İleri alınacak düzenleme yok."
            return
        }
        val entry = editRedo.getValue(sequence)
        val redoAction = entry.redo
        if (redoAction == null) {
            editRedo.remove(sequence)
            _canRedo.value = editRedo.isNotEmpty()
            return
        }
        undoRunning = true
        viewModelScope.launch {
            try {
                if (redoAction()) {
                    editRedo.remove(sequence)
                    editUndo[sequence] = entry
                    if (editUndo.size > 24) editUndo.remove(editUndo.firstKey())
                    _canUndo.value = editUndo.isNotEmpty()
                    _canRedo.value = editRedo.isNotEmpty()
                    _gardenMessage.value = "Düzenleme ileri alındı."
                } else {
                    _gardenMessage.value = "İleri alınamadı; bağlantıyı veya eşya durumunu kontrol et."
                }
            } finally { undoRunning = false }
        }
    }

    internal fun bumpLocalReward(sparkleDelta: Long, xpDelta: Long, label: String, questId: String? = null) {
        mutateLocalChat { chat ->
            val newXp = (chat.gardenXp + xpDelta).coerceAtLeast(0L)
            val newLevel = FarmLifeCatalog.levelFromXp(newXp).first
            val newSparkles = (chat.gardenSparkles + sparkleDelta).coerceAtLeast(0L)
            val todayKey = FarmLifeCatalog.todayQuestKey()
            val curProg = if (chat.dailyQuestKey == todayKey) chat.dailyQuestProgress.toMutableMap() else mutableMapOf()
            if (questId != null) {
                curProg[questId] = (curProg[questId] ?: 0L) + 1L
            }
            chat.copy(
                gardenSparkles = newSparkles,
                gardenXp = newXp,
                gardenLevel = newLevel,
                gardenLastAction = label,
                dailyQuestKey = todayKey,
                dailyQuestProgress = curProg
            )
        }
    }

    fun clearMessage() {
        _gardenMessage.value = null
    }

    fun showHint(msg: String) {
        _gardenMessage.value = msg
    }

    fun recordActivityHint(chat: ChatRoom, actorName: String, label: String) {
        _gardenMessage.value = label
        if (isTesterMode) {
            bumpLocalReward(6L, 10L, "$actorName: $label")
            return
        }
        viewModelScope.launch {
            repository?.recordSharedActivity(chat, actorName, label, sparkleBonus = 6L, xpBonus = 10L)
        }
    }

    fun till(chat: ChatRoom, slotIndex: Int, existingPlot: GardenPlot?, actorName: String, clearedWithered: Boolean = false) {
        if (isTesterMode && localPlots != null) {
            val now = nowTs()
            val plotId = existingPlot?.id?.ifBlank { "slot_$slotIndex" } ?: "slot_$slotIndex"
            val updated = GardenPlot(
                id = plotId,
                memberUids = listOf(TesterGardenSeed.TESTER_UID),
                slotIndex = slotIndex.toLong(),
                soilState = "tilled",
                species = "",
                stage = 0L,
                hydration = 30L,
                waterCount = 0L,
                createdAt = existingPlot?.createdAt ?: now,
                updatedAt = now
            )
            localPlots.value = localPlots.value.filterNot { it.slotIndex == slotIndex.toLong() } + updated
            bumpLocalReward(2L, 6L, "$actorName toprağı kazdı")
            val wasBitten = existingPlot?.bitten == true
            _gardenMessage.value = when {
                wasBitten -> "Yenmiş ekin kazmayla temizlendi."
                clearedWithered -> "Kurumuş ekin kazmayla temizlendi."
                else -> "Toprak kazıldı! Tırmıkla verimli yap veya tohum ek."
            }
            return
        }
        val wasBitten = existingPlot?.bitten == true
        viewModelScope.launch {
            repository?.tillPlot(chat, slotIndex, existingPlot, actorName, clearedWithered)
                ?.onSuccess {
                    _gardenMessage.value = when {
                        wasBitten -> "Yenmiş ekin kazmayla temizlendi."
                        clearedWithered -> "Kurumuş ekin kazmayla temizlendi."
                        else -> "Toprak kazıldı! Tırmıkla verimli yap veya tohum ek."
                    }
                }
                ?.onFailure { err ->
                    val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
                    _gardenMessage.value = if (detail != null) "Toprak kazılamadı: $detail" else "Toprak kazılamadı"
                }
        }
    }

    private val soilResetPending = mutableSetOf<String>()

    fun resetExpiredSoil(plots: List<GardenPlot>, nowMs: Long) {
        val expired = plots.filter { it.shouldResetSoil(nowMs) }
        if (expired.isEmpty()) return
        if (isTesterMode && localPlots != null) {
            localPlots.value = localPlots.value.map {
                if (it.shouldResetSoil(nowMs)) it.copy(soilState = "grass", hydration = 0L,
                    stage = 0L, waterCount = 0L, updatedAt = nowTs()) else it
            }
            return
        }
        for (plot in expired) {
            if (plot.id.isBlank() || !soilResetPending.add(plot.id)) continue
            viewModelScope.launch {
                try { repository?.resetExpiredSoil(chatId, plot.id, nowMs) }
                finally { soilResetPending.remove(plot.id) }
            }
        }
    }

    fun rake(chat: ChatRoom, plot: GardenPlot, actorName: String) {
        if (isTesterMode && localPlots != null) {
            val updated = plot.copy(soilState = "fertile", hydration = plot.hydration.coerceAtLeast(50L), updatedAt = nowTs())
            localPlots.value = localPlots.value.map { if (it.slotIndex == plot.slotIndex) updated else it }
            bumpLocalReward(2L, 8L, "$actorName toprağı tırmıkladı")
            _gardenMessage.value = "Toprak verimli hale getirildi (+2 parıltı, +15 hasat bonusu)"
            return
        }
        viewModelScope.launch {
            repository?.rakePlot(chat, plot, actorName)
                ?.onSuccess {
                    _gardenMessage.value = "Toprak verimli hale getirildi (+2 parıltı, +15 hasat bonusu)"
                }
                ?.onFailure { err ->
                    val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
                    _gardenMessage.value = if (detail != null) "Tırmıklama başarısız oldu: $detail" else "Tırmıklama başarısız oldu"
                }
        }
    }

    fun fertilize(chat: ChatRoom, plot: GardenPlot, actorName: String) {
        if (isTesterMode && localPlots != null) {
            val now = nowTs()
            val nextStage = if (plot.species.isNotBlank() && plot.stage < 3L) (plot.stage + 1L).coerceAtMost(3L) else plot.stage
            val updated = plot.copy(
                soilState = "fertile",
                fertilizedAt = now,
                hydration = (plot.hydration + 15L).coerceAtMost(100L),
                stage = nextStage,
                updatedAt = now
            )
            localPlots.value = localPlots.value.map { if (it.slotIndex == plot.slotIndex) updated else it }
            bumpLocalReward(3L, 10L, "$actorName toprağı gübreledi")
            _gardenMessage.value = "Toprak gübrelendi! Gelişim hızlandı, kuruma yavaşladı."
            return
        }
        viewModelScope.launch {
            repository?.fertilizePlot(chat, plot, actorName)
                ?.onSuccess {
                    _gardenMessage.value = "Toprak gübrelendi! Gelişim hızlandı, kuruma yavaşladı."
                }
                ?.onFailure { err ->
                    val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
                    _gardenMessage.value = if (detail != null) "Gübreleme başarısız oldu: $detail" else "Gübreleme başarısız oldu"
                }
        }
    }

    fun plant(chat: ChatRoom, slotIndex: Int, speciesId: String, actorName: String, existingPlot: GardenPlot?) {
        val species = GardenCatalog.plantById(speciesId)
        if (chat.gardenSparkles < species.seedCost) {
            _gardenMessage.value = "Yeterli Bahçe Parıltısı yok (${species.seedCost} gerekli)"
            return
        }
        if (isTesterMode && localPlots != null) {
            val now = nowTs()
            val soil = existingPlot?.soilState?.takeIf { it == "fertile" || it == "tilled" } ?: "tilled"
            val updated = GardenPlot(
                id = existingPlot?.id?.ifBlank { "slot_$slotIndex" } ?: "slot_$slotIndex",
                memberUids = listOf(TesterGardenSeed.TESTER_UID),
                slotIndex = slotIndex.toLong(),
                soilState = soil,
                species = speciesId,
                stage = 0L,
                hydration = 75L,
                waterCount = 1L,
                plantedBy = actorName,
                lastWateredBy = actorName,
                lastWateredAt = now,
                fertilizedAt = existingPlot?.fertilizedAt,
                createdAt = existingPlot?.createdAt ?: now,
                updatedAt = now
            )
            localPlots.value = localPlots.value.filterNot { it.slotIndex == slotIndex.toLong() } + updated
            bumpLocalReward(-species.seedCost.toLong(), 10L, "$actorName ${species.name} ekti")
            _gardenMessage.value = "${species.name} ekildi! 24 saat içinde sulamayı unutma."
            return
        }
        viewModelScope.launch {
            repository?.plantSeed(chat, slotIndex, speciesId, actorName, existingPlot)
                ?.onSuccess {
                    _gardenMessage.value = "${species.name} ekildi! 24 saat içinde sulamayı unutma."
                }
                ?.onFailure { err ->
                    val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
                    _gardenMessage.value = if (detail != null) "Ekim yapılamadı: $detail" else "Ekim yapılamadı"
                }
        }
    }

    fun water(chat: ChatRoom, plot: GardenPlot, actorName: String) {
        if (isTesterMode && localPlots != null) {
            val growthBoost = if (plot.isFertilized()) 2L else 1L
            val nextStage = (plot.stage + growthBoost).coerceAtMost(3L)
            val updated = plot.copy(
                stage = nextStage,
                hydration = 100L,
                waterCount = plot.waterCount + growthBoost,
                lastWateredBy = actorName,
                lastWateredAt = nowTs(),
                updatedAt = nowTs()
            )
            localPlots.value = localPlots.value.map { if (it.slotIndex == plot.slotIndex) updated else it }
            val species = GardenCatalog.plantById(plot.species)
            bumpLocalReward(5L, 12L, "$actorName ${species.name} suladı", questId = "water_3")
            _gardenMessage.value = "${species.name} sulandı! +5 parıltı · +12 XP"
            return
        }
        viewModelScope.launch {
            repository?.waterPlot(chat, plot, actorName)
                ?.onSuccess {
                    val species = GardenCatalog.plantById(plot.species)
                    _gardenMessage.value = "${species.name} sulandı! +5 parıltı · +12 XP"
                }
                ?.onFailure { err ->
                    _gardenMessage.value = err.localizedMessage ?: "Sulama başarısız oldu"
                }
        }
    }

    fun markCropBitten(chat: ChatRoom, plot: GardenPlot, petName: String): Boolean {
        if (plot.species.isBlank() || plot.bitten) return false
        val eatenName = GardenCatalog.plotDisplayName(plot.species, bitten = true)
        val msg = "$petName bahçeye girip yedi: $eatenName!"
        if (isTesterMode && localPlots != null) {
            val now = nowTs()
            localPlots.value = localPlots.value.map {
                if (it.slotIndex == plot.slotIndex && !it.bitten && it.species.isNotBlank()) {
                    it.copy(bitten = true, bittenAt = now, updatedAt = now)
                } else it
            }
            mutateLocalChat { it.copy(gardenLastAction = "$petName: $eatenName") }
            _gardenMessage.value = msg
            return true
        }
        viewModelScope.launch {
            repository?.markPlotBitten(chat, plot, petName)
                ?.onSuccess { _gardenMessage.value = msg }
        }
        return true
    }

    fun harvest(chat: ChatRoom, plot: GardenPlot, actorName: String) {
        if (isTesterMode && localPlots != null) {
            val species = GardenCatalog.plantById(plot.species)
            val bonus = (if (plot.soilState == "fertile") 15L else 0L) + (if (plot.isFertilized()) 10L else 0L)
            val reward = species.harvestReward.toLong() + bonus
            val cleared = plot.copy(
                species = "",
                stage = 0L,
                hydration = 45L,
                waterCount = 0L,
                updatedAt = nowTs()
            )
            localPlots.value = localPlots.value.map { if (it.slotIndex == plot.slotIndex) cleared else it }
            mutateLocalChat { cur ->
                val pantry = cur.gardenPantry.toMutableMap()
                pantry[plot.species] = (pantry[plot.species] ?: 0L) + 1L
                cur.copy(gardenPantry = pantry)
            }
            bumpLocalReward(reward, 20L, "$actorName ${species.name} hasat etti", questId = "harvest_2")
            _gardenMessage.value = "${species.name} hasat edildi! +$reward parıltı · Kilere eklendi"
            return
        }
        viewModelScope.launch {
            repository?.harvestPlot(chat, plot, actorName)
                ?.onSuccess { reward ->
                    val species = GardenCatalog.plantById(plot.species)
                    _gardenMessage.value = "${species.name} hasat edildi! +$reward parıltı · Kilere eklendi"
                }
                ?.onFailure { _gardenMessage.value = "Hasat yapılamadı" }
        }
    }

    fun placeDecor(
        chat: ChatRoom,
        accessoryId: String,
        posX: Double,
        posY: Double,
        actorName: String,
        zone: String = "garden",
        wallMount: String = "",
        rotationDeg: Double = 0.0,
        customSpec: String = ""
    ) {
        val prop = FarmLifeCatalog.propById(accessoryId)
        val curLevel = FarmLifeCatalog.levelFromXp(chat.gardenXp).first
        if (curLevel < prop.unlockLevel) {
            _gardenMessage.value = "${prop.name} için Çiftlik Sv. ${prop.unlockLevel} gerekli"
            return
        }
        if (chat.gardenSparkles < prop.cost) {
            _gardenMessage.value = "${prop.name} için ${prop.cost} parıltı gerekli"
            return
        }
        val refundCost = prop.cost.toLong()
        if (isTesterMode && localDecor != null) {
            val now = nowTs()
            val decorId = "test_decor_${UUID.randomUUID().toString().take(8)}"
            val item = GardenDecor(
                id = decorId,
                memberUids = listOf(TesterGardenSeed.TESTER_UID),
                accessoryId = accessoryId,
                posX = posX,
                posY = posY,
                placedBy = actorName,
                zone = zone,
                wallMount = wallMount,
                rotationDeg = rotationDeg,
                customSpec = customSpec.take(240),
                level = 1L,
                plantedAt = if (prop.isTree) now else null,
                createdAt = now,
                updatedAt = now
            )
            localDecor.value = localDecor.value + item
            bumpLocalReward(-refundCost, 8L, "$actorName ${prop.name} yerleştirdi")
            pushEditUndoRedo(
                undo = {
                    val cur = localDecor.value
                    val live = cur.firstOrNull { it.id == decorId } ?: return@pushEditUndoRedo false
                    if (!sameDecorTransform(live, item) || live.lastHarvestedAt != item.lastHarvestedAt) return@pushEditUndoRedo false
                    localDecor.value = cur.filterNot { it.id == decorId }
                    adjustLocalEditProgress(refundCost, -8L)
                    true
                },
                redo = {
                    if (localDecor.value.any { it.id == decorId }) return@pushEditUndoRedo false
                    localDecor.value = localDecor.value + item
                    adjustLocalEditProgress(-refundCost, 8L)
                    true
                }
            )
            _gardenMessage.value = "${prop.name} yerleştirildi. Üzerine dokunup döndür/ölçekle!"
            return
        }
        val seq = beginTrackedEdit()
        viewModelScope.launch {
            try {
                repository?.placeDecor(
                    chat, accessoryId, posX, posY, actorName, zone,
                    wallMount = wallMount, rotationDeg = rotationDeg, customSpec = customSpec
                )
                    ?.onSuccess { placed ->
                        pushEditUndoRedo(
                            sequence = seq,
                            undo = {
                                repository.removeDecorIfUnchanged(chatId, placed, refundCost).isSuccess
                            },
                            redo = {
                                repository.restoreDecorDocument(chatId, placed.memberUids, placed).isSuccess
                            }
                        )
                        _gardenMessage.value = "${prop.name} yerleştirildi. Üzerine dokunup döndür/ölçekle!"
                    }
                    ?.onFailure { _gardenMessage.value = "Eşya yerleştirilemedi" }
            } finally {
                finishTrackedEdit(seq)
            }
        }
    }

    fun saveDecorTransform(decor: GardenDecor) {
        if (isTesterMode && localDecor != null) {
            localDecor.value = localDecor.value.map { if (it.id == decor.id) decor.copy(updatedAt = nowTs()) else it }
            return
        }
        viewModelScope.launch {
            repository?.updateDecorTransform(
                chatId = chatId,
                decorId = decor.id,
                posX = decor.posX,
                posY = decor.posY,
                rotationDeg = decor.rotationDeg,
                scale = decor.scale,
                flipX = decor.flipX,
                layerOrder = decor.layerOrder,
                zone = decor.zone, wallMount = decor.wallMount,
                customSpec = decor.customSpec, accessoryId = decor.accessoryId
            )?.onFailure {
                _gardenMessage.value = "Konum kaydedilemedi"
            }
        }
    }

    fun saveOrPromoteDecorTransform(
        chat: ChatRoom,
        decor: GardenDecor,
        actorName: String,
        onPersisted: (GardenDecor) -> Unit = {},
        onFailed: () -> Unit = {}
    ) {
        if (isTesterMode && localDecor != null) {
            val saved = decor.copy(updatedAt = nowTs())
            val exists = localDecor.value.any { it.id == decor.id }
            localDecor.value = if (exists) {
                localDecor.value.map { if (it.id == decor.id) saved else it }
            } else {
                localDecor.value + saved
            }
            onPersisted(saved)
            return
        }
        viewModelScope.launch {
            if (decor.id.startsWith("std_")) {
                repository?.persistStarterDecor(chat, decor, actorName)
                    ?.onSuccess { saved -> onPersisted(saved) }
                    ?.onFailure { _gardenMessage.value = "Eşya kaydedilemedi"; onFailed() }
            } else {
                repository?.updateDecorTransform(
                    chatId = chatId,
                    decorId = decor.id,
                    posX = decor.posX,
                    posY = decor.posY,
                    rotationDeg = decor.rotationDeg,
                    scale = decor.scale,
                    flipX = decor.flipX,
                    layerOrder = decor.layerOrder,
                    zone = decor.zone, wallMount = decor.wallMount,
                    customSpec = decor.customSpec, accessoryId = decor.accessoryId
                )?.onSuccess { onPersisted(decor) }?.onFailure {
                    _gardenMessage.value = "Konum kaydedilemedi"
                    onFailed()
                }
            }
            if (repository == null) onFailed()
        }
    }

    fun discardWaterBucket(chat: ChatRoom, onComplete: (Boolean) -> Unit) {
        if (isTesterMode && localAvatars != null) {
            val avatar = localAvatars.value.firstOrNull()
            if (avatar == null) { onComplete(false); return }
            localAvatars.value = listOf(avatar.copy(waterBucketCharges = 0L, activeAction = "idle"))
            onComplete(true)
            return
        }
        viewModelScope.launch {
            val result = repository?.discardWaterBucket(chat)
            onComplete(result?.isSuccess == true)
            if (result?.isSuccess != true) _gardenMessage.value = "Kova bırakılamadı; su korunuyor."
        }
    }

    fun parkWheelbarrow(chat: ChatRoom, decor: GardenDecor, logs: Int, onComplete: (GardenDecor?) -> Unit) {
        if (isTesterMode && localDecor != null) {
            val saved = decor.copy(updatedAt = nowTs())
            localDecor.value = localDecor.value.filterNot { it.id == decor.id } + saved
            mutateLocalChat { it.copy(forestCutData = it.forestCutData +
                com.example.data.model.wheelbarrowParkingData(saved, logs)) }
            onComplete(saved)
            return
        }
        viewModelScope.launch {
            val result = repository?.parkWheelbarrow(chat, decor, logs)
            onComplete(result?.getOrNull())
            if (result?.isSuccess != true) _gardenMessage.value = "El arabası kaydedilemedi; odunlar hâlâ arabada."
        }
    }

    fun removeDecor(decor: GardenDecor, memberUids: List<String> = emptyList()) {
        if (isTesterMode && localDecor != null) {
            val before = localDecor.value.firstOrNull { it.id == decor.id } ?: decor
            localDecor.value = localDecor.value.filterNot { it.id == decor.id }
            pushEditUndoRedo(
                undo = {
                    if (localDecor.value.any { it.id == before.id }) return@pushEditUndoRedo false
                    localDecor.value = localDecor.value + before
                    true
                },
                redo = {
                    if (localDecor.value.none { it.id == before.id }) return@pushEditUndoRedo false
                    localDecor.value = localDecor.value.filterNot { it.id == before.id }
                    true
                }
            )
            _gardenMessage.value = "Eşya kaldırıldı"
            return
        }
        val seq = beginTrackedEdit()
        viewModelScope.launch {
            try {
                repository?.removeDecorIfUnchanged(chatId, decor)
                    ?.onSuccess { removed ->
                        pushEditUndoRedo(
                            sequence = seq,
                            undo = {
                                repository.restoreDecorDocument(chatId, memberUids, removed).isSuccess
                            },
                            redo = {
                                repository.removeDecorIfUnchanged(chatId, removed).isSuccess
                            }
                        )
                        _gardenMessage.value = "Eşya kaldırıldı"
                    }
            } finally {
                finishTrackedEdit(seq)
            }
        }
    }

    fun addPet(chat: ChatRoom, species: String, colorVariant: String, name: String) {
        if (isTesterMode && localPets != null) {
            val sp = FarmLifeCatalog.petSpeciesById(species)
            val resolvedName = name.ifBlank { sp.label }
            val now = nowTs()
            val pet = GardenPet(
                id = "test_pet_${UUID.randomUUID().toString().take(8)}",
                memberUids = listOf(TesterGardenSeed.TESTER_UID),
                ownerUid = TesterGardenSeed.TESTER_UID,
                species = species,
                colorVariant = colorVariant,
                name = resolvedName,
                zone = sp.defaultZone,
                posX = sp.homeX,
                posY = sp.homeY,
                mood = "happy",
                level = 1L,
                energy = 85L,
                thirst = 80L,
                hygiene = 90L,
                routineState = "wander",
                createdAt = now,
                updatedAt = now
            )
            localPets.value = localPets.value + pet
            bumpLocalReward(10L, 15L, "$resolvedName çiftliğe katıldı")
            _gardenMessage.value = "$resolvedName çiftliğe katıldı! (+10 parıltı)"
            return
        }
        viewModelScope.launch {
            repository?.addPet(chat, species, colorVariant, name)
                ?.onSuccess {
                    _gardenMessage.value = "${name.ifBlank { FarmLifeCatalog.petSpeciesById(species).label }} çiftliğe katıldı! (+10 parıltı)"
                }
                ?.onFailure { _gardenMessage.value = "Evcil hayvan eklenemedi" }
        }
    }

    fun petAnimal(chat: ChatRoom, pet: GardenPet, actorName: String) {
        if (isTesterMode && localPets != null) {
            val updated = pet.copy(lastPettedAt = nowTs(), mood = "happy", level = pet.level + 1L, updatedAt = nowTs())
            localPets.value = localPets.value.map { if (it.id == pet.id) updated else it }
            bumpLocalReward(6L, 12L, "$actorName ${pet.name} sevdi", questId = "pet_2")
            _gardenMessage.value = "${pet.name} çok sevindi! (+6 parıltı · +12 XP)"
            return
        }
        viewModelScope.launch {
            repository?.petAnimal(chat, pet, actorName)
                ?.onSuccess {
                    _gardenMessage.value = "${pet.name} çok sevindi! (+6 parıltı · +12 XP)"
                }
        }
    }

    fun refillWaterTrough(chat: ChatRoom, actorName: String) {
        if (isTesterMode) {
            mutateLocalChat { it.copy(waterTroughLevel = 1.0) }
            bumpLocalReward(4L, 10L, "$actorName hayvan suluğunu doldurdu")
            _gardenMessage.value = "Suluk taze suyla dolduruldu! (+4 parıltı)"
            return
        }
        viewModelScope.launch {
            repository?.refillWaterTrough(chat, actorName)
                ?.onSuccess {
                    _gardenMessage.value = "Suluk taze suyla dolduruldu! (+4 parıltı)"
                }
        }
    }

    fun cleanPetMess(chat: ChatRoom, pet: GardenPet, actorName: String) {
        if (isTesterMode && localPets != null) {
            val now = nowTs()
            val updated = pet.copy(
                needsClean = false,
                hygiene = 100L,
                routineState = "wander",
                lastCleanedAt = now,
                lastCaredAt = now,
                nextPoopAt = Timestamp(Date(System.currentTimeMillis() + FarmLifeCatalog.PET_DAY_MS)),
                updatedAt = now
            )
            localPets.value = localPets.value.map { if (it.id == pet.id) updated else it }
            bumpLocalReward(8L, 16L, "$actorName ${pet.name} dostunun alanını temizledi")
            _gardenMessage.value = "${pet.name} tertemiz oldu! (+8 parıltı · +16 XP)"
            return
        }
        viewModelScope.launch {
            repository?.cleanPetMess(chat, pet, actorName)
                ?.onSuccess {
                    _gardenMessage.value = "${pet.name} tertemiz oldu! (+8 parıltı · +16 XP)"
                }
        }
    }

    fun feedPet(chat: ChatRoom, pet: GardenPet, actorName: String) {
        if (isTesterMode && localPets != null) {
            val now = nowTs()
            val updated = pet.copy(
                energy = 100L,
                mood = "happy",
                routineState = "wander",
                lastFedAt = now,
                lastCaredAt = now,
                updatedAt = now
            )
            localPets.value = localPets.value.map { if (it.id == pet.id) updated else it }
            bumpLocalReward(5L, 10L, "$actorName ${pet.name} dostunu besledi (24 sa tok)")
            _gardenMessage.value = "${pet.name} doydu! 24 saat tok kalacak (+5 parıltı)"
            return
        }
        viewModelScope.launch {
            repository?.feedPet(chat, pet, actorName)
                ?.onSuccess {
                    _gardenMessage.value = "${pet.name} doydu! 24 saat tok kalacak (+5 parıltı)"
                }
        }
    }

    fun waterPet(chat: ChatRoom, pet: GardenPet, actorName: String) {
        if (isTesterMode && localPets != null) {
            val now = nowTs()
            val updated = pet.copy(
                thirst = 100L,
                mood = "happy",
                routineState = "wander",
                lastWateredAt = now,
                lastCaredAt = now,
                updatedAt = now
            )
            localPets.value = localPets.value.map { if (it.id == pet.id) updated else it }
            bumpLocalReward(5L, 10L, "$actorName ${pet.name} dostuna su verdi (24 sa)")
            _gardenMessage.value = "${pet.name} su içip ferahladı! 24 saat susamaz (+5 parıltı)"
            return
        }
        viewModelScope.launch {
            repository?.waterPet(chat, pet, actorName)
                ?.onSuccess {
                    _gardenMessage.value = "${pet.name} su içip ferahladı! 24 saat susamaz (+5 parıltı)"
                }
        }
    }

    fun advancePetRoutines(chat: ChatRoom) {
        val currentPets = petsState.value
        if (currentPets.isEmpty()) return
        var trough = chat.waterTroughLevel
        var cornerFeed = chat.cornerFeedBowlLevel
        var cornerWater = chat.cornerWaterBowlLevel
        if (isTesterMode && localPets != null) {
            val updatedList = currentPets.map { pet ->
                val step = FarmLifeCatalog.evaluatePetRoutineTick(pet, trough, cornerFeed, cornerWater)
                if (step.waterConsumed > 0.0) trough = (trough - step.waterConsumed).coerceIn(0.0, 1.0)
                if (step.cornerFeedConsumed > 0.0) cornerFeed = (cornerFeed - step.cornerFeedConsumed).coerceIn(0.0, 1.0)
                if (step.cornerWaterConsumed > 0.0) cornerWater = (cornerWater - step.cornerWaterConsumed).coerceIn(0.0, 1.0)
                pet.copy(
                    energy = step.energy,
                    thirst = step.thirst,
                    hygiene = step.hygiene,
                    routineState = step.routineState,
                    needsClean = step.needsClean,
                    messPosX = step.messPosX,
                    messPosY = step.messPosY,
                    updatedAt = nowTs()
                )
            }
            localPets.value = updatedList
            if (trough != chat.waterTroughLevel || cornerFeed != chat.cornerFeedBowlLevel || cornerWater != chat.cornerWaterBowlLevel) {
                mutateLocalChat {
                    it.copy(
                        waterTroughLevel = trough,
                        cornerFeedBowlLevel = cornerFeed,
                        cornerWaterBowlLevel = cornerWater
                    )
                }
            }
            return
        }
        viewModelScope.launch {
            currentPets.forEach { pet ->
                val step = FarmLifeCatalog.evaluatePetRoutineTick(pet, trough, cornerFeed, cornerWater)
                if (step.waterConsumed > 0.0) trough = (trough - step.waterConsumed).coerceIn(0.0, 1.0)
                if (step.cornerFeedConsumed > 0.0) cornerFeed = (cornerFeed - step.cornerFeedConsumed).coerceIn(0.0, 1.0)
                if (step.cornerWaterConsumed > 0.0) cornerWater = (cornerWater - step.cornerWaterConsumed).coerceIn(0.0, 1.0)
                repository?.syncPetRoutine(chat, pet, step)
            }
            if (trough != chat.waterTroughLevel || cornerFeed != chat.cornerFeedBowlLevel || cornerWater != chat.cornerWaterBowlLevel) {
                repository?.updateRoomExpansionFields(
                    chat.id,
                    mapOf(
                        "waterTroughLevel" to trough,
                        "cornerFeedBowlLevel" to cornerFeed,
                        "cornerWaterBowlLevel" to cornerWater
                    )
                )
            }
        }
    }

    fun removePet(pet: GardenPet) {
        if (isTesterMode && localPets != null) {
            localPets.value = localPets.value.filterNot { it.id == pet.id }
            _gardenMessage.value = "${pet.name} veda etti"
            return
        }
        viewModelScope.launch {
            repository?.removePet(chatId, pet.id)
                ?.onSuccess { _gardenMessage.value = "${pet.name} veda etti" }
        }
    }

    fun performSocialActivity(chat: ChatRoom, activity: SocialActivity, actorName: String) {
        if (isTesterMode) {
            bumpLocalReward(
                sparkleDelta = if (activity == SocialActivity.SWEEP) 8L else 5L,
                xpDelta = if (activity == SocialActivity.SWEEP) 15L else 10L,
                label = "$actorName: ${activity.bubbleText.lowercase()}",
                questId = activity.questKey
            )
            _gardenMessage.value = when (activity) {
                SocialActivity.SWEEP -> "Yapraklar süpürüldü! (+8 parıltı · +15 XP)"
                SocialActivity.COZY_TV -> "Battaniye altında TV keyfi başladı"
                SocialActivity.DANCE -> "Bahçede dans ediliyor!"
                else -> activity.bubbleText
            }
            return
        }
        viewModelScope.launch {
            repository?.recordSharedActivity(
                chat = chat,
                actorName = actorName,
                label = activity.bubbleText.lowercase(),
                questId = activity.questKey,
                badgeId = if (activity == SocialActivity.SWEEP) "tidy_yard" else "social_duo",
                sparkleBonus = if (activity == SocialActivity.SWEEP) 8L else 5L,
                xpBonus = if (activity == SocialActivity.SWEEP) 15L else 10L
            )
            _gardenMessage.value = when (activity) {
                SocialActivity.SWEEP -> "Yapraklar süpürüldü! (+8 parıltı · +15 XP)"
                SocialActivity.COZY_TV -> "Battaniye altında TV keyfi başladı"
                SocialActivity.DANCE -> "Bahçede dans ediliyor!"
                else -> activity.bubbleText
            }
        }
    }

    fun sendEmote(chat: ChatRoom, actorName: String, emote: AvatarEmote, avatarId: String, routine: OfflineRoutine, posX: Double, posY: Double, facingLeft: Boolean, zone: String, activeAction: String) {
        syncAvatar(chat, actorName, avatarId, routine.id, posX, posY, facingLeft, activeAction, zone, emote.id)
        if (isTesterMode) {
            bumpLocalReward(2L, 5L, "$actorName ${emote.label.lowercase()} gönderdi ${emote.symbol}")
            _gardenMessage.value = "${emote.symbol} ${emote.label}"
            return
        }
        viewModelScope.launch {
            repository?.recordSharedActivity(
                chat = chat,
                actorName = actorName,
                label = "${emote.label.lowercase()} gönderdi ${emote.symbol}",
                badgeId = "social_duo",
                sparkleBonus = 2L,
                xpBonus = 5L
            )
        }
        _gardenMessage.value = "${emote.symbol} ${emote.label}"
    }

    fun cookRecipe(chat: ChatRoom, recipe: KitchenRecipe, actorName: String) {
        val level = FarmLifeCatalog.levelFromXp(chat.gardenXp).first
        if (level < recipe.unlockLevel) {
            _gardenMessage.value = "Bu tarif için Çiftlik Sv. ${recipe.unlockLevel} gerekli"
            return
        }
        if (isTesterMode) {
            val pantry = chat.gardenPantry.toMutableMap()
            val missing = recipe.ingredients.entries.firstOrNull { (k, need) -> (pantry[k] ?: 0L) < need }
            if (missing != null) {
                _gardenMessage.value = "Eksik malzeme: ${FarmLifeCatalog.ingredientLabel(missing.key)}"
                return
            }
            recipe.ingredients.forEach { (k, need) ->
                pantry[k] = ((pantry[k] ?: 0L) - need).coerceAtLeast(0L)
            }
            mutateLocalChat { it.copy(gardenPantry = pantry) }
            bumpLocalReward(recipe.rewardSparkles, recipe.rewardXp, "$actorName ${recipe.name} pişirdi", questId = "cook_1")
            _gardenMessage.value = "${recipe.name} pişti! +${recipe.rewardSparkles} parıltı · +${recipe.rewardXp} XP"
            return
        }
        viewModelScope.launch {
            repository?.cookRecipe(chat, recipe, actorName)
                ?.onSuccess {
                    _gardenMessage.value = "${recipe.name} pişti! +${recipe.rewardSparkles} parıltı · +${recipe.rewardXp} XP"
                }
                ?.onFailure { err ->
                    _gardenMessage.value = err.localizedMessage ?: "Tarif pişirilemedi"
                }
        }
    }

    fun refreshWeatherFromLocation(context: Context, chat: ChatRoom, activePlots: List<GardenPlot>) {
        if (isTesterMode) {
            _gardenMessage.value = "Test modunda hava durumunu üstteki TEST çubuğundan anında değiştirebilirsin."
            return
        }
        viewModelScope.launch {
            _weatherLoading.value = true
            val coords = WeatherService.getLastCoarseCoordinates(context)
            val targetLat = coords?.first ?: 41.0082
            val targetLon = coords?.second ?: 28.9784
            val cityLabel = if (coords != null) "Konumun" else chat.gardenCity.ifBlank { "İstanbul" }
            WeatherService.fetchCurrentWeather(targetLat, targetLon, cityLabel)
                .onSuccess { snap ->
                    _weatherTempC.value = snap.temperatureC
                    _windSpeedKmh.value = snap.windSpeedKmh.toFloat()
                    repository?.updateRoomExpansionFields(chat.id, mapOf("windSpeedKmh" to snap.windSpeedKmh))
                    val watered = repository?.updateWeatherAndAutoWater(chat, snap.weather, snap.cityLabel, activePlots)?.getOrDefault(0) ?: 0
                    _gardenMessage.value = if (watered > 0) {
                        "Yağmur Bereketi! $watered ekin otomatik sulandı"
                    } else {
                        "${snap.cityLabel}: ${snap.weather.label} (${snap.temperatureC.toInt()}°C · ${snap.windSpeedKmh.toInt()} km/sa)"
                    }
                }
                .onFailure {
                    _gardenMessage.value = "Hava durumu güncellenemedi, şehir seçmeyi dene."
                }
            _weatherLoading.value = false
        }
    }

    fun refreshWeatherForCity(chat: ChatRoom, city: FarmCityOption, activePlots: List<GardenPlot>) {
        if (isTesterMode) {
            _gardenMessage.value = "Test modunda hava durumunu üstteki TEST çubuğundan anında değiştirebilirsin."
            return
        }
        viewModelScope.launch {
            _weatherLoading.value = true
            WeatherService.fetchCurrentWeather(city.lat, city.lon, city.name)
                .onSuccess { snap ->
                    _weatherTempC.value = snap.temperatureC
                    _windSpeedKmh.value = snap.windSpeedKmh.toFloat()
                    repository?.updateRoomExpansionFields(chat.id, mapOf("windSpeedKmh" to snap.windSpeedKmh))
                    val watered = repository?.updateWeatherAndAutoWater(chat, snap.weather, snap.cityLabel, activePlots)?.getOrDefault(0) ?: 0
                    _gardenMessage.value = if (watered > 0) {
                        "${city.name} yağmurlu! $watered ekin otomatik sulandı"
                    } else {
                        "${city.name}: ${snap.weather.label} (${snap.temperatureC.toInt()}°C · ${snap.windSpeedKmh.toInt()} km/sa)"
                    }
                }
                .onFailure {
                    _gardenMessage.value = "Şehir hava durumu alınamadı"
                }
            _weatherLoading.value = false
        }
    }

    fun setMood(mood: String) {
        if (isTesterMode) {
            mutateLocalChat { it.copy(gardenMood = mood) }
            return
        }
        viewModelScope.launch {
            repository?.updateGardenMood(chatId, mood)
        }
    }

    fun setRoofOpen(open: Boolean) {
        setRoofMode(if (open) "cutaway" else "closed")
    }

    fun setRoofMode(mode: String) {
        if (isTesterMode) {
            mutateLocalChat { it.copy(roofMode = mode, gardenRoofOpen = mode != "closed") }
            return
        }
        viewModelScope.launch {
            repository?.setRoofMode(chatId, mode)
        }
    }

    fun updateRoomStyle(chat: ChatRoom, roomId: String, wallColorId: String? = null, floorStyleId: String? = null) {
        val beforeWalls = FarmLifeCatalog.defaultRoomWalls + chat.roomWallColors
        val beforeFloors = FarmLifeCatalog.defaultRoomFloors + chat.roomFloorStyles
        val afterWalls = beforeWalls.toMutableMap().apply { if (wallColorId != null) this[roomId] = wallColorId }
        val afterFloors = beforeFloors.toMutableMap().apply { if (floorStyleId != null) this[roomId] = floorStyleId }
        if (isTesterMode) {
            mutateTrackedStructure(
                transform = { cur ->
                    val walls = (FarmLifeCatalog.defaultRoomWalls + cur.roomWallColors).toMutableMap()
                    val floors = (FarmLifeCatalog.defaultRoomFloors + cur.roomFloorStyles).toMutableMap()
                    if (wallColorId != null) walls[roomId] = wallColorId
                    if (floorStyleId != null) floors[roomId] = floorStyleId
                    cur.copy(roomWallColors = walls, roomFloorStyles = floors)
                },
                sparkleDeltaOnUndo = 0L
            )
            _gardenMessage.value = "Oda tasarımı güncellendi (Test modu)"
            return
        }
        val seq = beginTrackedEdit()
        viewModelScope.launch {
            try {
                repository?.updateRoomStyle(chat, roomId, wallColorId, floorStyleId)
                    ?.onSuccess {
                        val beforeMap = buildMap<String, Any> {
                            if (wallColorId != null) put("roomWallColors", beforeWalls)
                            if (floorStyleId != null) put("roomFloorStyles", beforeFloors)
                        }
                        val afterMap = buildMap<String, Any> {
                            if (wallColorId != null) put("roomWallColors", afterWalls)
                            if (floorStyleId != null) put("roomFloorStyles", afterFloors)
                        }
                        rememberStructureUndo(beforeMap, afterMap, seq, sparkleDeltaOnUndo = 0L)
                        _gardenMessage.value = "Oda tasarımı güncellendi ve arkadaşına eşitlendi!"
                    }
                    ?.onFailure {
                        _gardenMessage.value = "Oda rengi kaydedilemedi"
                    }
            } finally {
                finishTrackedEdit(seq)
            }
        }
    }

    fun upgradeDecor(chat: ChatRoom, decor: GardenDecor, actorName: String) {
        if (isTesterMode && localDecor != null) {
            if (decor.level >= 3L) {
                _gardenMessage.value = "Bu eşya en yüksek seviyede (Sv.3)"
                return
            }
            val cost = FarmLifeCatalog.upgradeCostForLevel(decor.level)
            if (chat.gardenSparkles < cost) {
                _gardenMessage.value = "Yükseltme için $cost parıltı gerekli"
                return
            }
            val newLevel = decor.level + 1L
            val upgraded = decor.copy(level = newLevel, updatedAt = nowTs())
            localDecor.value = localDecor.value.map {
                if (it.id == decor.id) upgraded else it
            }
            val prop = FarmLifeCatalog.propById(decor.accessoryId)
            bumpLocalReward(-cost.toLong(), 30L, "$actorName ${prop.name} yükseltti")
            rememberDecorUndo(decor, upgraded, sparkleDeltaOnUndo = cost.toLong(), xpDeltaOnUndo = -30L)
            _gardenMessage.value = "${prop.name} Sv.$newLevel seviyesine yükseltildi! (+30 XP)"
            return
        }
        val seq = beginTrackedEdit()
        viewModelScope.launch {
            try {
                val cost = FarmLifeCatalog.upgradeCostForLevel(decor.level).toLong()
                repository?.upgradeDecorLevel(chat, decor, actorName)
                    ?.onSuccess { newLevel ->
                        val upgraded = decor.copy(level = newLevel)
                        rememberDecorUndo(decor, upgraded, seq, sparkleDeltaOnUndo = cost, xpDeltaOnUndo = -30L)
                        val prop = FarmLifeCatalog.propById(decor.accessoryId)
                        _gardenMessage.value = "${prop.name} Sv.$newLevel seviyesine yükseltildi! (+30 XP)"
                    }
                    ?.onFailure { err ->
                        _gardenMessage.value = err.localizedMessage ?: "Yükseltilemedi"
                    }
            } finally {
                finishTrackedEdit(seq)
            }
        }
    }

    fun harvestTree(chat: ChatRoom, decor: GardenDecor, actorName: String) {
        if (isTesterMode && localDecor != null) {
            val prop = FarmLifeCatalog.propById(decor.accessoryId)
            val fruitId = prop.fruitId.orEmpty().ifBlank { "apple" }
            val fruitLabel = FarmLifeCatalog.ingredientLabel(fruitId)
            localDecor.value = localDecor.value.map {
                if (it.id == decor.id) it.copy(lastHarvestedAt = nowTs(), updatedAt = nowTs()) else it
            }
            mutateLocalChat { cur ->
                val pantry = cur.gardenPantry.toMutableMap()
                pantry[fruitId] = (pantry[fruitId] ?: 0L) + 2L
                cur.copy(gardenPantry = pantry)
            }
            bumpLocalReward(24L, 18L, "$actorName 2 $fruitLabel topladı", questId = "harvest_2")
            _gardenMessage.value = "2 $fruitLabel toplandı! Kilere eklendi (+24 parıltı)"
            return
        }
        viewModelScope.launch {
            repository?.harvestTreeDecor(chat, decor, actorName)
                ?.onSuccess { fruitLabel ->
                    _gardenMessage.value = "2 $fruitLabel toplandı! Kilere eklendi (+24 parıltı)"
                }
                ?.onFailure { err ->
                    _gardenMessage.value = err.localizedMessage ?: "Meyve henüz hazır değil"
                }
        }
    }

    fun syncAvatar(
        chat: ChatRoom,
        displayName: String,
        avatarId: String,
        offlineRoutine: String,
        posX: Double,
        posY: Double,
        facingLeft: Boolean,
        activeAction: String,
        zone: String = "garden",
        emote: String? = null,
        gardenWaterCharges: Long? = null,
        kitchenWaterCharges: Long? = null,
        outfitTop: String? = null,
        outfitBottom: String? = null,
        outfitHat: String? = null,
        outfitShoes: String? = null,
        unlockedOutfits: List<String>? = null,
        ridingHorse: Boolean? = null,
        waterBucketCharges: Long? = null
    ) {
        if (isTesterMode && localAvatars != null) {
            val now = nowTs()
            val prev = localAvatars.value.firstOrNull()
            val updated = (prev ?: GardenAvatar(id = TesterGardenSeed.TESTER_UID, memberUids = listOf(TesterGardenSeed.TESTER_UID), userId = TesterGardenSeed.TESTER_UID)).copy(
                displayName = displayName,
                avatarId = avatarId,
                offlineRoutine = offlineRoutine,
                posX = posX,
                posY = posY,
                facingLeft = facingLeft,
                activeAction = activeAction,
                emote = emote ?: prev?.emote.orEmpty(),
                emoteAt = if (emote != null) now else prev?.emoteAt,
                zone = zone,
                gardenWaterCharges = gardenWaterCharges ?: prev?.gardenWaterCharges ?: 10L,
                kitchenWaterCharges = kitchenWaterCharges ?: prev?.kitchenWaterCharges ?: 5L,
                waterBucketCharges = waterBucketCharges ?: prev?.waterBucketCharges ?: 0L,
                outfitTop = outfitTop ?: prev?.outfitTop ?: "top_casual_sage",
                outfitBottom = outfitBottom ?: prev?.outfitBottom ?: "bot_casual_jeans",
                outfitHat = outfitHat ?: prev?.outfitHat ?: "hat_none",
                outfitShoes = outfitShoes ?: prev?.outfitShoes ?: "shoe_casual_sneaker",
                unlockedOutfits = unlockedOutfits ?: prev?.unlockedOutfits ?: emptyList(),
                ridingHorse = ridingHorse ?: prev?.ridingHorse ?: false,
                lastActiveAt = now,
                createdAt = prev?.createdAt ?: now,
                updatedAt = now
            )
            localAvatars.value = listOf(updated)
            return
        }
        viewModelScope.launch {
            repository?.upsertGardenAvatar(
                chat = chat,
                displayName = displayName,
                avatarId = avatarId,
                offlineRoutine = offlineRoutine,
                posX = posX,
                posY = posY,
                facingLeft = facingLeft,
                activeAction = activeAction,
                zone = zone,
                emote = emote,
                gardenWaterCharges = gardenWaterCharges,
                kitchenWaterCharges = kitchenWaterCharges,
                outfitTop = outfitTop,
                outfitBottom = outfitBottom,
                outfitHat = outfitHat,
                outfitShoes = outfitShoes,
                unlockedOutfits = unlockedOutfits,
                ridingHorse = ridingHorse,
                waterBucketCharges = waterBucketCharges
            )
        }
    }

    fun selectAvatarAndRoutine(
        chat: ChatRoom,
        displayName: String,
        avatarId: String,
        routine: OfflineRoutine,
        previewOffline: Boolean,
        currentPosX: Double,
        currentPosY: Double
    ) {
        val targetX = if (previewOffline) routine.targetX else currentPosX
        val targetY = if (previewOffline) routine.targetY else currentPosY
        val action = if (previewOffline) routine.actionKey else "idle"
        syncAvatar(chat, displayName, avatarId, routine.id, targetX, targetY, false, action, if (previewOffline && routine == OfflineRoutine.SLEEP) "house" else "garden")
        _gardenMessage.value = "${GardenCatalog.avatarById(avatarId).name} seçildi · Çevrimdışı: ${routine.label}"
    }
}
