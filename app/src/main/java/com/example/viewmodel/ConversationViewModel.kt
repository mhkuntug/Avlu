package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CryptoEngine
import com.example.core.MediaHelper
import com.example.core.MediaQuality
import com.example.data.local.AvluLocalDatabase
import com.example.data.local.SavedStickerEntity
import com.example.data.model.BuiltInSticker
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.UiState
import com.example.data.repository.AvluRepository
import com.example.data.repository.FirestorePage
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

class ConversationViewModel(
    private val appContext: Context,
    private val chatId: String,
    private val repository: AvluRepository,
    private val localDb: AvluLocalDatabase
) : ViewModel() {

    val chatState: StateFlow<UiState<ChatRoom?>> = repository.observeChat(chatId)
        .map<ChatRoom?, UiState<ChatRoom?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Sohbet yüklenemedi"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _olderMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private var messagesCursor: DocumentSnapshot? = null
    private var messagesPaginated = false
    private val _hasMoreMessages = MutableStateFlow(false)
    val hasMoreMessages: StateFlow<Boolean> = _hasMoreMessages.asStateFlow()
    private val _isLoadingMoreMessages = MutableStateFlow(false)
    val isLoadingMoreMessages: StateFlow<Boolean> = _isLoadingMoreMessages.asStateFlow()

    private val liveMessagesState: StateFlow<UiState<FirestorePage<ChatMessage>>> =
        repository.observeMessagesPage(chatId, AvluRepository.DEFAULT_PAGE_SIZE)
            .onEach { page ->
                if (!messagesPaginated) {
                    messagesCursor = page.lastCursor
                    _hasMoreMessages.value = page.hasMore
                }
            }
            .map<FirestorePage<ChatMessage>, UiState<FirestorePage<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Mesajlar yüklenemedi"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = combine(
        liveMessagesState,
        _olderMessages
    ) { liveState, older ->
        when (liveState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(liveState.message)
            is UiState.Success -> {
                val liveIds = liveState.data.items.mapTo(HashSet()) { it.id }
                UiState.Success(older.filterNot { it.id in liveIds } + liveState.data.items)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val savedStickers: StateFlow<List<SavedStickerEntity>> = localDb.savedStickerDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
    }

    fun loadOlderMessages() {
        val cursor = messagesCursor ?: return
        if (_isLoadingMoreMessages.value || !_hasMoreMessages.value) return
        viewModelScope.launch {
            _isLoadingMoreMessages.value = true
            repository.fetchOlderMessages(chatId, cursor, AvluRepository.DEFAULT_PAGE_SIZE)
                .onSuccess { page ->
                    messagesPaginated = true
                    messagesCursor = page.lastCursor
                    _hasMoreMessages.value = page.hasMore
                    val existingIds = _olderMessages.value.mapTo(HashSet()) { it.id }
                    val prepended = page.items.filterNot { it.id in existingIds }
                    _olderMessages.value = prepended + _olderMessages.value
                }
                .onFailure {
                    _feedback.value = "Eski mesajlar yüklenemedi"
                }
            _isLoadingMoreMessages.value = false
        }
    }

    fun decryptMessagePayload(msg: ChatMessage, keyHint: String): String {
        if (msg.type == "system" || msg.type == "garden_invite" || msg.iv.isBlank()) {
            return msg.ciphertext
        }
        val key = CryptoEngine.deriveChatKey(chatId, keyHint)
        return CryptoEngine.decrypt(msg.ciphertext, msg.iv, key)
    }

    fun sendText(chat: ChatRoom, senderName: String, text: String, replyTo: String = "") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _isSending.value = true
            repository.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = senderName,
                type = "text",
                payloadPlaintext = clean,
                keyHint = chat.encryptionKeyHint,
                previewLabel = clean,
                replyToText = replyTo
            ).onFailure {
                _feedback.value = "Mesaj gönderilemedi"
            }
            _isSending.value = false
        }
    }

    fun sendImage(
        chat: ChatRoom,
        senderName: String,
        uri: Uri,
        quality: MediaQuality,
        caption: String
    ) {
        viewModelScope.launch {
            _isSending.value = true
            val encoded = MediaHelper.encodeImagePreview(appContext, uri, quality)
            MediaHelper.deleteTempCameraUriIfOwned(appContext, uri)
            if (encoded != null) {
                repository.sendMessage(
                    chatId = chat.id,
                    memberUids = chat.memberUids,
                    senderName = senderName,
                    type = "image",
                    payloadPlaintext = encoded,
                    keyHint = chat.encryptionKeyHint,
                    previewLabel = if (quality == MediaQuality.HIGH) "📷 Yüksek kaliteli fotoğraf" else "📷 Fotoğraf",
                    quality = quality.id,
                    caption = caption
                ).onFailure { _feedback.value = "Fotoğraf gönderilemedi" }
            } else {
                _feedback.value = "Fotoğraf işlenemedi"
            }
            _isSending.value = false
        }
    }

    fun sendVideo(
        chat: ChatRoom,
        senderName: String,
        uri: Uri,
        quality: MediaQuality,
        caption: String
    ) {
        viewModelScope.launch {
            _isSending.value = true
            val encoded = MediaHelper.encodeVideoPreview(appContext, uri, quality)
            if (encoded != null) {
                repository.sendMessage(
                    chatId = chat.id,
                    memberUids = chat.memberUids,
                    senderName = senderName,
                    type = "video",
                    payloadPlaintext = encoded.first,
                    keyHint = chat.encryptionKeyHint,
                    previewLabel = if (quality == MediaQuality.HIGH) "🎬 Yüksek kaliteli video" else "🎬 Video",
                    quality = quality.id,
                    caption = caption,
                    durationSec = encoded.second
                ).onFailure { _feedback.value = "Video gönderilemedi" }
            } else {
                _feedback.value = "Video işlenemedi"
            }
            _isSending.value = false
        }
    }

    fun sendVoiceNote(chat: ChatRoom, senderName: String, audioB64: String, durationSec: Int) {
        viewModelScope.launch {
            _isSending.value = true
            repository.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = senderName,
                type = "voice",
                payloadPlaintext = audioB64,
                keyHint = chat.encryptionKeyHint,
                previewLabel = "🎤 Sesli mesaj (${durationSec} sn)",
                durationSec = durationSec
            ).onFailure {
                _feedback.value = "Sesli mesaj gönderilemedi"
            }
            _isSending.value = false
        }
    }

    fun sendBuiltInSticker(chat: ChatRoom, senderName: String, sticker: BuiltInSticker) {
        viewModelScope.launch {
            repository.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = senderName,
                type = "sticker",
                payloadPlaintext = sticker.label,
                keyHint = chat.encryptionKeyHint,
                previewLabel = "${sticker.emoji} ${sticker.label}",
                stickerId = sticker.id,
                caption = sticker.caption
            )
        }
    }

    fun sendSavedSticker(chat: ChatRoom, senderName: String, sticker: SavedStickerEntity) {
        viewModelScope.launch {
            val payload = sticker.base64Preview.ifEmpty { sticker.label }
            repository.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = senderName,
                type = "sticker",
                payloadPlaintext = payload,
                keyHint = chat.encryptionKeyHint,
                previewLabel = "🌟 Çıkartma",
                stickerId = sticker.builtInKey.ifEmpty { sticker.id },
                caption = sticker.label
            )
        }
    }

    fun saveReceivedSticker(
        stickerId: String,
        label: String,
        b64Data: String,
        isBuiltIn: Boolean
    ) {
        viewModelScope.launch {
            val id = if (stickerId.isNotBlank()) stickerId else "stk_${UUID.randomUUID().toString().take(8)}"
            val path = if (!isBuiltIn && b64Data.length > 40) {
                MediaHelper.saveStickerBytesToFile(appContext, id, b64Data).orEmpty()
            } else ""
            localDb.savedStickerDao().insert(
                SavedStickerEntity(
                    id = id,
                    label = label.ifBlank { "Kaydedilen Çıkartma" },
                    packName = if (isBuiltIn) "Avlu Koleksiyonu" else "WhatsApp & Sohbet",
                    imagePath = path,
                    base64Preview = if (!isBuiltIn) b64Data else "",
                    builtInKey = if (isBuiltIn) stickerId else ""
                )
            )
            _feedback.value = "Çıkartma kaydedildi ⭐"
        }
    }

    fun importAndSendSticker(chat: ChatRoom, senderName: String, uri: Uri) {
        viewModelScope.launch {
            val id = "stk_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val imported = MediaHelper.importAndSaveSticker(appContext, uri, id)
            if (imported != null) {
                localDb.savedStickerDao().insert(
                    SavedStickerEntity(
                        id = id,
                        label = "Çıkartma",
                        packName = "İçe Aktarılanlar",
                        imagePath = imported.first,
                        base64Preview = imported.second
                    )
                )
                repository.sendMessage(
                    chatId = chat.id,
                    memberUids = chat.memberUids,
                    senderName = senderName,
                    type = "sticker",
                    payloadPlaintext = imported.second,
                    keyHint = chat.encryptionKeyHint,
                    previewLabel = "🌟 Çıkartma",
                    stickerId = id,
                    caption = "Çıkartma"
                )
                _feedback.value = "Çıkartma kaydedildi ve gönderildi!"
            } else {
                _feedback.value = "Bu dosya çıkartma olarak okunamadı"
            }
        }
    }

    fun sendGardenInvite(chat: ChatRoom, senderName: String) {
        viewModelScope.launch {
            repository.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = senderName,
                type = "garden_invite",
                payloadPlaintext = "$senderName seni ortak bahçeyi sulamaya ve dekore etmeye davet etti!",
                keyHint = chat.encryptionKeyHint,
                previewLabel = "🌱 Ortak Bahçe daveti"
            )
        }
    }

    fun updateSharedTheme(
        chat: ChatRoom,
        themeId: String,
        themeLabel: String,
        bubbleStyle: String,
        pattern: String,
        cornerRadius: Int,
        updaterName: String
    ) {
        viewModelScope.launch {
            repository.updateSharedChatTheme(
                chatId = chat.id,
                memberUids = chat.memberUids,
                themeId = themeId,
                themeLabel = themeLabel,
                bubbleStyle = bubbleStyle,
                pattern = pattern,
                cornerRadius = cornerRadius,
                updaterName = updaterName
            ).onSuccess {
                _feedback.value = "Ortak tema iki taraf için güncellendi 🎨"
            }.onFailure {
                _feedback.value = "Tema güncellenemedi"
            }
        }
    }

    fun toggleReaction(chatId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            val result = repository.toggleReaction(chatId, message.id, message.reactions, emoji)
            val uid = repository.currentUidOrNull()
            if (result.isSuccess && uid != null && _olderMessages.value.any { it.id == message.id }) {
                _olderMessages.value = _olderMessages.value.map { existing ->
                    if (existing.id != message.id) existing
                    else {
                        val updated = existing.reactions.toMutableMap()
                        if (updated[uid] == emoji) updated.remove(uid) else updated[uid] = emoji
                        existing.copy(reactions = updated)
                    }
                }
            }
        }
    }

    fun deleteMessageForEveryone(
        chat: ChatRoom,
        target: ChatMessage,
        allMessages: List<ChatMessage>
    ) {
        viewModelScope.launch {
            val isLatest = allMessages.lastOrNull()?.id == target.id
            val previous = allMessages.filter { it.id != target.id }.lastOrNull()
            val preview = when (previous?.type) {
                null -> "Henüz mesaj yok"
                "text" -> decryptMessagePayload(previous, chat.encryptionKeyHint).ifBlank { "Mesaj" }
                "image" -> if (previous.quality == "high") "📷 Yüksek kaliteli fotoğraf" else "📷 Fotoğraf"
                "video" -> if (previous.quality == "high") "🎬 Yüksek kaliteli video" else "🎬 Video"
                "voice" -> "🎤 Sesli mesaj (${previous.durationSec} sn)"
                "sticker" -> "🌟 ${previous.caption.ifBlank { "Çıkartma" }}"
                "garden_invite" -> "🌱 Ortak Bahçe daveti"
                "system" -> previous.ciphertext.ifBlank { "Sistem bildirimi" }
                else -> "Mesaj"
            }
            repository.deleteMessage(
                chatId = chat.id,
                messageId = target.id,
                updateChatPreview = isLatest,
                fallbackPreview = preview,
                fallbackSenderId = previous?.senderId.orEmpty(),
                fallbackType = previous?.type ?: "system"
            ).onSuccess {
                _olderMessages.value = _olderMessages.value.filterNot { it.id == target.id }
                _feedback.value = "Mesaj herkesten silindi"
            }.onFailure {
                _feedback.value = "Mesaj silinemedi"
            }
        }
    }

    fun saveMediaToGallery(bitmap: Bitmap, labelPrefix: String = "avlu_medya") {
        viewModelScope.launch {
            MediaHelper.saveBitmapToGallery(appContext, bitmap, labelPrefix)
                .onSuccess { msg -> _feedback.value = msg }
                .onFailure { e -> _feedback.value = e.localizedMessage ?: "Galeriye kaydedilemedi" }
        }
    }

    fun saveMediaToUri(bitmap: Bitmap, targetUri: Uri) {
        viewModelScope.launch {
            MediaHelper.writeBitmapToUri(appContext, bitmap, targetUri)
                .onSuccess { msg -> _feedback.value = msg }
                .onFailure { e -> _feedback.value = e.localizedMessage ?: "Kaydedilemedi" }
        }
    }

    fun resetChat(chat: ChatRoom, actorName: String) {
        viewModelScope.launch {
            repository.resetChatMessages(chat.id, actorName)
                .onSuccess {
                    _olderMessages.value = emptyList()
                    messagesPaginated = false
                    messagesCursor = null
                    _hasMoreMessages.value = false
                    MediaHelper.clearTemporaryChatMedia(appContext)
                    _feedback.value = "Sohbet mesajları sıfırlandı"
                }
                .onFailure { e ->
                    _feedback.value = "Sohbet sıfırlanamadı: ${e.localizedMessage}"
                }
        }
    }

    fun deleteChat(chat: ChatRoom, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteChat(chat)
                .onSuccess {
                    MediaHelper.clearTemporaryChatMedia(appContext)
                    onDeleted()
                }
                .onFailure { e ->
                    _feedback.value = "Sohbet silinemedi: ${e.localizedMessage}"
                }
        }
    }
}
