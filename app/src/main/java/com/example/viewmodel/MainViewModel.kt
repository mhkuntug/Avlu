package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CryptoEngine
import com.example.core.MediaHelper
import com.example.data.local.AvluLocalDatabase
import com.example.data.local.AvluPreferences
import com.example.data.local.SavedStickerEntity
import com.example.data.local.SoundTone
import com.example.data.local.UserSettings
import com.example.data.local.VibrationPattern
import com.example.data.model.CallRecord
import com.example.data.model.ChatRoom
import com.example.data.model.PhoneIndexEntry
import com.example.data.model.UiState
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.data.repository.AvluRepository
import com.example.data.repository.FirestorePage
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(
    private val appContext: Context,
    private val repository: AvluRepository,
    private val preferences: AvluPreferences,
    private val localDb: AvluLocalDatabase
) : ViewModel() {

    val userSettings: StateFlow<UserSettings> = preferences.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        UserSettings()
    )

    val savedStickers: StateFlow<List<SavedStickerEntity>> = localDb.savedStickerDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeMyProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Profil yüklenemedi"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val privateInfo: StateFlow<UserPrivateInfo?> = repository.observeMyPrivateInfo()
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _olderChats = MutableStateFlow<List<ChatRoom>>(emptyList())
    private var chatsCursor: DocumentSnapshot? = null
    private var chatsPaginated = false
    private val _hasMoreChats = MutableStateFlow(false)
    val hasMoreChats: StateFlow<Boolean> = _hasMoreChats.asStateFlow()
    private val _isLoadingMoreChats = MutableStateFlow(false)
    val isLoadingMoreChats: StateFlow<Boolean> = _isLoadingMoreChats.asStateFlow()

    private val liveChatsState: StateFlow<UiState<FirestorePage<ChatRoom>>> =
        repository.observeChatsPage(AvluRepository.DEFAULT_PAGE_SIZE)
            .onEach { page ->
                if (!chatsPaginated) {
                    chatsCursor = page.lastCursor
                    _hasMoreChats.value = page.hasMore
                }
            }
            .map<FirestorePage<ChatRoom>, UiState<FirestorePage<ChatRoom>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Sohbetler yüklenemedi"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chatsState: StateFlow<UiState<List<ChatRoom>>> = combine(
        liveChatsState,
        _olderChats
    ) { liveState, older ->
        when (liveState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(liveState.message)
            is UiState.Success -> {
                val liveIds = liveState.data.items.mapTo(HashSet()) { it.id }
                UiState.Success(liveState.data.items + older.filterNot { it.id in liveIds })
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _olderCalls = MutableStateFlow<List<CallRecord>>(emptyList())
    private var callsCursor: DocumentSnapshot? = null
    private var callsPaginated = false
    private val _hasMoreCalls = MutableStateFlow(false)
    val hasMoreCalls: StateFlow<Boolean> = _hasMoreCalls.asStateFlow()
    private val _isLoadingMoreCalls = MutableStateFlow(false)
    val isLoadingMoreCalls: StateFlow<Boolean> = _isLoadingMoreCalls.asStateFlow()

    private val liveCallsState: StateFlow<UiState<FirestorePage<CallRecord>>> =
        repository.observeCallsPage(AvluRepository.DEFAULT_PAGE_SIZE)
            .onEach { page ->
                if (!callsPaginated) {
                    callsCursor = page.lastCursor
                    _hasMoreCalls.value = page.hasMore
                }
            }
            .map<FirestorePage<CallRecord>, UiState<FirestorePage<CallRecord>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Arama geçmişi yüklenemedi"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val callsState: StateFlow<UiState<List<CallRecord>>> = combine(
        liveCallsState,
        _olderCalls
    ) { liveState, older ->
        when (liveState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(liveState.message)
            is UiState.Success -> {
                val liveIds = liveState.data.items.mapTo(HashSet()) { it.id }
                UiState.Success(liveState.data.items + older.filterNot { it.id in liveIds })
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _activeCall = MutableStateFlow<CallRecord?>(null)
    val activeCall: StateFlow<CallRecord?> = _activeCall.asStateFlow()

    private val _phoneSearchResult = MutableStateFlow<PhoneIndexEntry?>(null)
    val phoneSearchResult: StateFlow<PhoneIndexEntry?> = _phoneSearchResult.asStateFlow()

    private val _phoneSearchStatus = MutableStateFlow<String?>(null)
    val phoneSearchStatus: StateFlow<String?> = _phoneSearchStatus.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    fun loadMoreChats() {
        val cursor = chatsCursor ?: return
        if (_isLoadingMoreChats.value || !_hasMoreChats.value) return
        viewModelScope.launch {
            _isLoadingMoreChats.value = true
            repository.fetchOlderChats(cursor, AvluRepository.DEFAULT_PAGE_SIZE)
                .onSuccess { page ->
                    chatsPaginated = true
                    chatsCursor = page.lastCursor
                    _hasMoreChats.value = page.hasMore
                    val existingIds = _olderChats.value.mapTo(HashSet()) { it.id }
                    _olderChats.value = _olderChats.value + page.items.filterNot { it.id in existingIds }
                }
                .onFailure { e ->
                    _toastMessage.value = "Eski sohbetler yüklenemedi: ${e.localizedMessage}"
                }
            _isLoadingMoreChats.value = false
        }
    }

    fun loadMoreCalls() {
        val cursor = callsCursor ?: return
        if (_isLoadingMoreCalls.value || !_hasMoreCalls.value) return
        viewModelScope.launch {
            _isLoadingMoreCalls.value = true
            repository.fetchOlderCalls(cursor, AvluRepository.DEFAULT_PAGE_SIZE)
                .onSuccess { page ->
                    callsPaginated = true
                    callsCursor = page.lastCursor
                    _hasMoreCalls.value = page.hasMore
                    val existingIds = _olderCalls.value.mapTo(HashSet()) { it.id }
                    _olderCalls.value = _olderCalls.value + page.items.filterNot { it.id in existingIds }
                }
                .onFailure { e ->
                    _toastMessage.value = "Eski aramalar yüklenemedi: ${e.localizedMessage}"
                }
            _isLoadingMoreCalls.value = false
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun saveProfile(
        displayName: String,
        phone: String,
        bio: String,
        colorHex: String,
        email: String = ""
    ) {
        val uid = repository.currentUidOrNull() ?: return
        viewModelScope.launch {
            _isSavingProfile.value = true
            val pubKey = CryptoEngine.ensureIdentityKeyPair(appContext, uid)
            val result = repository.saveProfileAndPhone(
                displayName = displayName,
                rawPhone = phone,
                bio = bio,
                publicKeyB64 = pubKey,
                avatarColorHex = colorHex,
                contactEmail = email
            )
            result.onSuccess {
                val starterResult = repository.ensureStarterCourtyardChat(displayName.trim().ifEmpty { "Ben" })
                _toastMessage.value = if (starterResult.isSuccess) {
                    "Profilin ve şifreleme anahtarın hazır 🌿"
                } else {
                    "Profilin kaydedildi; ortak avlu açılamadı: ${starterResult.exceptionOrNull()?.localizedMessage}"
                }
            }.onFailure { e ->
                _toastMessage.value = "Kaydedilemedi: ${e.localizedMessage}"
            }
            _isSavingProfile.value = false
        }
    }

    fun ensureStarterCourtyard(displayName: String) {
        if (repository.currentUidOrNull() == null) return
        viewModelScope.launch {
            repository.ensureStarterCourtyardChat(displayName.trim().ifEmpty { "Ben" })
                .onFailure { e ->
                    _toastMessage.value = "Ortak avlu hazırlanamadı: ${e.localizedMessage}"
                }
        }
    }

    fun searchPhone(rawQuery: String) {
        val trimmed = rawQuery.trim()
        val isEmail = trimmed.contains("@") && trimmed.contains(".")
        val isPhone = trimmed.filter { it.isDigit() }.length >= 7
        if (!isEmail && !isPhone) {
            _phoneSearchStatus.value = "Geçerli bir e-posta veya telefon numarası girin"
            _phoneSearchResult.value = null
            return
        }
        viewModelScope.launch {
            _phoneSearchStatus.value = "Aranıyor..."
            repository.findUserByPhone(trimmed)
                .onSuccess { found ->
                    _phoneSearchResult.value = found
                    _phoneSearchStatus.value = if (found == null) {
                        if (isEmail) "Bu e-posta ile kayıtlı kullanıcı henüz bulunamadı."
                        else "Bu numarayla kayıtlı kullanıcı henüz bulunamadı."
                    } else null
                }
                .onFailure {
                    _phoneSearchStatus.value = "Arama yapılamadı"
                    _phoneSearchResult.value = null
                }
        }
    }

    fun clearPhoneSearch() {
        _phoneSearchResult.value = null
        _phoneSearchStatus.value = null
    }

    fun createChat(
        title: String,
        kind: String,
        peerUids: List<String>,
        avatarColorHex: String,
        creatorName: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.createChat(title, kind, peerUids, avatarColorHex, creatorName)
                .onSuccess { id ->
                    _toastMessage.value = if (kind == "group") "Grup sohbeti oluşturuldu" else "Sohbet başlatıldı"
                    onCreated(id)
                }
                .onFailure { e ->
                    _toastMessage.value = "Sohbet oluşturulamadı: ${e.localizedMessage}"
                }
        }
    }

    fun resetChat(chat: ChatRoom, actorName: String) {
        viewModelScope.launch {
            repository.resetChatMessages(chat.id, actorName)
                .onSuccess {
                    MediaHelper.clearTemporaryChatMedia(appContext)
                    _toastMessage.value = "\"${chat.title}\" sıfırlandı"
                }
                .onFailure { e ->
                    _toastMessage.value = "Sohbet sıfırlanamadı: ${e.localizedMessage}"
                }
        }
    }

    fun resetAllChats(chats: List<ChatRoom>, actorName: String) {
        if (chats.isEmpty()) return
        viewModelScope.launch {
            var okCount = 0
            var failCount = 0
            for (chat in chats) {
                repository.resetChatMessages(chat.id, actorName)
                    .onSuccess { okCount++ }
                    .onFailure { failCount++ }
            }
            MediaHelper.clearTemporaryChatMedia(appContext)
            _toastMessage.value = when {
                failCount == 0 -> "$okCount sohbet sıfırlandı"
                okCount == 0 -> "Sohbetler sıfırlanamadı"
                else -> "$okCount sohbet sıfırlandı, $failCount başarısız oldu"
            }
        }
    }

    fun deleteChat(chat: ChatRoom, onDeleted: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteChat(chat)
                .onSuccess { deletedCompletely ->
                    _olderChats.value = _olderChats.value.filterNot { it.id == chat.id }
                    MediaHelper.clearTemporaryChatMedia(appContext)
                    _toastMessage.value = if (deletedCompletely) {
                        "\"${chat.title}\" silindi"
                    } else {
                        "\"${chat.title}\" sohbetinden ayrıldınız"
                    }
                    onDeleted(chat.id)
                }
                .onFailure { e ->
                    _toastMessage.value = "Sohbet silinemedi: ${e.localizedMessage}"
                }
        }
    }

    fun startCall(chat: ChatRoom, callerName: String, callType: String) {
        val uid = repository.currentUidOrNull() ?: return
        viewModelScope.launch {
            repository.startCall(chat, callerName, callType, "hd")
                .onSuccess { callId ->
                    _activeCall.value = CallRecord(
                        id = callId,
                        chatId = chat.id,
                        chatTitle = chat.title,
                        memberUids = chat.memberUids,
                        callerId = uid,
                        callerName = callerName,
                        callType = callType,
                        quality = "hd",
                        status = "ringing"
                    )
                }
                .onFailure {
                    _toastMessage.value = "Arama başlatılamadı"
                }
        }
    }

    fun acceptActiveCall() {
        val call = _activeCall.value ?: return
        _activeCall.value = call.copy(status = "active")
        viewModelScope.launch {
            repository.updateCallStatus(call.id, "active", 0)
        }
    }

    fun endActiveCall(durationSec: Int, declined: Boolean = false) {
        val call = _activeCall.value ?: return
        _activeCall.value = null
        viewModelScope.launch {
            val nextStatus = if (declined) "declined" else "ended"
            repository.updateCallStatus(call.id, nextStatus, durationSec)
        }
    }

    fun setActiveCallFromHistory(call: CallRecord) {
        _activeCall.value = call
    }

    fun importExternalSticker(uri: Uri, label: String = "WhatsApp Çıkartması") {
        viewModelScope.launch {
            val id = "stk_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val saved = MediaHelper.importAndSaveSticker(appContext, uri, id)
            if (saved != null) {
                localDb.savedStickerDao().insert(
                    SavedStickerEntity(
                        id = id,
                        label = label,
                        packName = "İçe Aktarılanlar",
                        imagePath = saved.first,
                        base64Preview = saved.second
                    )
                )
                _toastMessage.value = "Çıkartma kaydedildi!"
            } else {
                _toastMessage.value = "Çıkartma dosyası okunamadı"
            }
        }
    }

    fun deleteSavedSticker(sticker: SavedStickerEntity) {
        viewModelScope.launch {
            localDb.savedStickerDao().delete(sticker)
            _toastMessage.value = "Çıkartma kaldırıldı"
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun updateSound(channel: String, tone: SoundTone) {
        viewModelScope.launch { preferences.updateSound(channel, tone) }
    }

    fun updateVibration(channel: String, pattern: VibrationPattern) {
        viewModelScope.launch { preferences.updateVibration(channel, pattern) }
    }

    fun setCustomPulseMs(ms: Int) {
        viewModelScope.launch { preferences.setCustomPulseMs(ms) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotificationsEnabled(enabled) }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setQuietHoursEnabled(enabled) }
    }

    fun setDefaultHighQualityMedia(enabled: Boolean) {
        viewModelScope.launch { preferences.setDefaultHighQualityMedia(enabled) }
    }
}
