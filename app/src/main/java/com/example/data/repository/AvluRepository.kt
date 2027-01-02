package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.CryptoEngine
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.withWheelbarrowParking
import com.example.data.model.AtomicWindowToggleResult
import com.example.data.model.BASE_WALLS_INIT_MARKER
import com.example.data.model.CallRecord
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.FarmLifeCatalog
import com.example.data.model.FarmWeather
import com.example.data.model.GardenAvatar
import com.example.data.model.GardenCatalog
import com.example.data.model.GardenClockEngine
import com.example.data.model.GardenDecor
import com.example.data.model.GardenPet
import com.example.data.model.GardenPlot
import com.example.data.model.HouseWallSegment
import com.example.data.model.isFertilized
import com.example.data.model.shouldResetSoil
import com.example.data.model.KitchenRecipe
import com.example.data.model.ModularWindowGeometry
import com.example.data.model.PhoneIndexEntry
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class FirestorePage<T>(
    val items: List<T> = emptyList(),
    val lastCursor: DocumentSnapshot? = null,
    val hasMore: Boolean = false
)

class AvluRepository(private val db: FirebaseFirestore) {

    companion object {
        const val DEFAULT_PAGE_SIZE = 50L
        const val MAX_PLOTS_LIMIT = 256L
        const val MAX_AVATARS_LIMIT = 50L
        const val MAX_DECOR_LIMIT = 500L
        const val MAX_PETS_LIMIT = 100L
        private const val DELETE_BATCH_LIMIT = 400L
    }

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    fun currentUidOrNull(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Önce Google ile giriş yapmanız gerekiyor.")
    }

    // --- Profile & Private Phone Registration ---

    fun observeMyProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyPrivateInfo(): Flow<UserPrivateInfo?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/private/info"
        emitAll(
            db.collection("users").document(uid).collection("private").document("info")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfileAndPhone(
        displayName: String,
        rawPhone: String,
        bio: String,
        publicKeyB64: String,
        avatarColorHex: String = "#4F6D5A",
        contactEmail: String = ""
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = displayName.trim().take(60).ifEmpty { "Avlu Kullanıcısı" }
        val cleanBio = bio.trim().take(160)
        val email = contactEmail.trim().lowercase().ifBlank { auth.currentUser?.email.orEmpty().lowercase() }.take(200)
        val hasPhone = rawPhone.filter { it.isDigit() }.length >= 7
        val normalizedPhone = if (hasPhone) CryptoEngine.normalizePhoneNumber(rawPhone) else ""
        val lookupIdentifier = if (hasPhone) normalizedPhone else email
        val primaryHash = if (lookupIdentifier.isNotBlank()) CryptoEngine.hashPhoneNumber(lookupIdentifier) else ""

        return try {
            val userRef = db.collection("users").document(uid)
            val privRef = userRef.collection("private").document("info")
            val hashesToIndex = buildList {
                if (normalizedPhone.isNotBlank()) add(CryptoEngine.hashPhoneNumber(normalizedPhone))
                if (email.contains("@")) add(CryptoEngine.hashPhoneNumber(email))
            }.distinct()

            val existingUser = userRef.get().await()
            val existingPriv = privRef.get().await()
            val existingIndices = hashesToIndex.associateWith { hash ->
                db.collection("phoneIndex").document(hash).get().await()
            }

            val batch = db.batch()
            if (existingUser.exists()) {
                batch.update(
                    userRef,
                    mapOf(
                        "displayName" to cleanName,
                        "bio" to cleanBio,
                        "publicKeyB64" to publicKeyB64.take(500),
                        "avatarColorHex" to avatarColorHex.take(16),
                        "online" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "bio" to cleanBio,
                        "publicKeyB64" to publicKeyB64.take(500),
                        "avatarColorHex" to avatarColorHex.take(16),
                        "statusText" to "Avlu'da çevrimiçi",
                        "online" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (existingPriv.exists()) {
                batch.update(
                    privRef,
                    mapOf(
                        "email" to email,
                        "phoneNumber" to normalizedPhone.take(32),
                        "phoneHash" to primaryHash.take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    privRef,
                    mapOf(
                        "userId" to uid,
                        "email" to email,
                        "phoneNumber" to normalizedPhone.take(32),
                        "phoneHash" to primaryHash.take(128),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Index both phone (if provided) and email (if provided) using SHA-256 hex hashes only
            for (hash in hashesToIndex) {
                val indexRef = db.collection("phoneIndex").document(hash)
                val existingIdx = existingIndices[hash]
                if (existingIdx != null && existingIdx.exists() && existingIdx.getString("userId") == uid) {
                    batch.update(
                        indexRef,
                        mapOf(
                            "displayName" to cleanName,
                            "avatarColorHex" to avatarColorHex.take(16),
                            "publicKeyB64" to publicKeyB64.take(500),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        indexRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "avatarColorHex" to avatarColorHex.take(16),
                            "publicKeyB64" to publicKeyB64.take(500),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun findUserByPhone(rawQuery: String): Result<PhoneIndexEntry?> {
        val normalized = CryptoEngine.normalizeContactIdentifier(rawQuery)
        val hash = CryptoEngine.hashPhoneNumber(normalized)
        val path = "phoneIndex/$hash"
        return try {
            requireUserId()
            val snap = db.collection("phoneIndex").document(hash).get().await()
            if (snap.exists()) {
                Result.success(snap.toObject(PhoneIndexEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    // --- Chats (1:1 and Groups) ---

    fun observeChatsPage(pageSize: Long = DEFAULT_PAGE_SIZE): Flow<FirestorePage<ChatRoom>> = flow {
        val uid = requireUserId()
        val path = "chats"
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(pageSize)
                .snapshots()
                .map { snap ->
                    FirestorePage(
                        items = snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        lastCursor = snap.documents.lastOrNull(),
                        hasMore = snap.documents.size >= pageSize.toInt()
                    )
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchOlderChats(
        after: DocumentSnapshot,
        pageSize: Long = DEFAULT_PAGE_SIZE
    ): Result<FirestorePage<ChatRoom>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val snap = db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(pageSize)
                .get()
                .await()
            Result.success(
                FirestorePage(
                    items = snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                    lastCursor = snap.documents.lastOrNull(),
                    hasMore = snap.documents.size >= pageSize.toInt()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "chats")
            Result.failure(e)
        }
    }

    fun observeChats(pageSize: Long = DEFAULT_PAGE_SIZE): Flow<List<ChatRoom>> =
        observeChatsPage(pageSize).map { it.items }

    fun observeChat(chatId: String): Flow<ChatRoom?> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId"
        emitAll(
            db.collection("chats").document(chatId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureStarterCourtyardChat(displayName: String): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val starterId = "avlu_home_${uid.take(24)}"
        var currentOp = OperationType.GET
        var currentPath = "chats/$starterId"
        return try {
            val chatRef = db.collection("chats").document(starterId)
            val snap = chatRef.get().await()
            if (!snap.exists()) {
                currentOp = OperationType.CREATE
                val keyHint = UUID.randomUUID().toString().replace("-", "").take(24)
                val payload = mapOf(
                    "memberUids" to listOf(uid),
                    "title" to "Ortak Avlu",
                    "kind" to "group",
                    "createdBy" to uid,
                    "lastMessagePreview" to "İlk tohumunu ek veya ortak temanı özelleştir 🌿",
                    "lastMessageSenderId" to uid,
                    "lastMessageType" to "system",
                    "themeId" to "sage",
                    "bubbleStyle" to "soft",
                    "pattern" to "arches",
                    "cornerRadius" to 20L,
                    "themeUpdatedBy" to displayName.take(80),
                    "avatarColorHex" to "#4F6D5A",
                    "encryptionKeyHint" to keyHint,
                    "gardenSparkles" to 60L,
                    "gardenMood" to "auto",
                    "gardenLastAction" to "$displayName bahçeyi açtı",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val batch = db.batch()
                batch.set(chatRef, payload)

                val secret = CryptoEngine.deriveChatKey(starterId, keyHint)
                val welcomeEnc = CryptoEngine.encrypt(
                    "Avlu'na hoş geldin! Bu oda uçtan uca şifrelidir. Üstteki palet simgesiyle ortak temayı değiştirebilir, çıkartma ve sesli mesaj gönderebilir veya birlikte büyüteceğin bahçene geçebilirsin.",
                    secret
                )
                batch.set(
                    chatRef.collection("messages").document("welcome_1"),
                    mapOf(
                        "memberUids" to listOf(uid),
                        "senderId" to uid,
                        "senderName" to "Avlu",
                        "type" to "text",
                        "ciphertext" to welcomeEnc.ciphertextB64,
                        "iv" to welcomeEnc.ivB64,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                // Seed 2 starter plants (fertile + tilled) and cozy starter decor around the cottage
                batch.set(
                    chatRef.collection("gardenPlots").document("plot_7"),
                    mapOf(
                        "memberUids" to listOf(uid),
                        "slotIndex" to 7L,
                        "soilState" to "fertile",
                        "species" to "lavender",
                        "stage" to 2L,
                        "hydration" to 80L,
                        "waterCount" to 3L,
                        "plantedBy" to displayName.take(80),
                        "lastWateredBy" to displayName.take(80),
                        "lastWateredAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    chatRef.collection("gardenPlots").document("plot_8"),
                    mapOf(
                        "memberUids" to listOf(uid),
                        "slotIndex" to 8L,
                        "soilState" to "tilled",
                        "species" to "daisy",
                        "stage" to 3L,
                        "hydration" to 86L,
                        "waterCount" to 5L,
                        "plantedBy" to displayName.take(80),
                        "lastWateredBy" to displayName.take(80),
                        "lastWateredAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    chatRef.collection("gardenDecor").document("decor_starter_1"),
                    mapOf(
                        "memberUids" to listOf(uid),
                        "accessoryId" to "lantern",
                        "posX" to 0.34,
                        "posY" to 0.31,
                        "placedBy" to displayName.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(starterId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun createChat(
        title: String,
        kind: String,
        peerUids: List<String>,
        avatarColorHex: String = "#C4714F",
        creatorName: String = "Ben"
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val members = (peerUids + uid).distinct().take(50)
        val chatId = "c_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val keyHint = UUID.randomUUID().toString().replace("-", "").take(24)
        return try {
            val payload = mapOf(
                "memberUids" to members,
                "title" to title.trim().take(80).ifEmpty { if (kind == "group") "Yeni Grup" else "Sohbet" },
                "kind" to if (kind == "group") "group" else "direct",
                "createdBy" to uid,
                "lastMessagePreview" to "Uçtan uca şifreli sohbet başlatıldı",
                "lastMessageSenderId" to uid,
                "lastMessageType" to "system",
                "themeId" to "sage",
                "bubbleStyle" to "soft",
                "pattern" to "arches",
                "cornerRadius" to 20L,
                "themeUpdatedBy" to creatorName.take(80),
                "avatarColorHex" to avatarColorHex.take(16),
                "encryptionKeyHint" to keyHint,
                "gardenSparkles" to 40L,
                "gardenMood" to "auto",
                "gardenLastAction" to "$creatorName sohbeti ve bahçeyi açtı",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("chats").document(chatId).set(payload).await()
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    // --- Shared Bidirectional Chat Theme ---

    suspend fun updateSharedChatTheme(
        chatId: String,
        memberUids: List<String>,
        themeId: String,
        themeLabel: String,
        bubbleStyle: String,
        pattern: String,
        cornerRadius: Int,
        updaterName: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document()
            val batch = db.batch()
            batch.update(
                chatRef,
                mapOf(
                    "themeId" to themeId.take(40),
                    "bubbleStyle" to bubbleStyle.take(30),
                    "pattern" to pattern.take(30),
                    "cornerRadius" to cornerRadius.coerceIn(8, 32).toLong(),
                    "themeUpdatedBy" to updaterName.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                msgRef,
                mapOf(
                    "memberUids" to memberUids,
                    "senderId" to uid,
                    "senderName" to updaterName.take(80),
                    "type" to "system",
                    "ciphertext" to "$updaterName ortak sohbet temasını \"$themeLabel\" olarak güncelledi",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    // --- Encrypted Messages ---

    fun observeMessagesPage(
        chatId: String,
        pageSize: Long = DEFAULT_PAGE_SIZE
    ): Flow<FirestorePage<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize)
                .snapshots()
                .map { snap ->
                    val items = snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .asReversed()
                    FirestorePage(
                        items = items,
                        lastCursor = snap.documents.lastOrNull(),
                        hasMore = snap.documents.size >= pageSize.toInt()
                    )
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchOlderMessages(
        chatId: String,
        after: DocumentSnapshot,
        pageSize: Long = DEFAULT_PAGE_SIZE
    ): Result<FirestorePage<ChatMessage>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "chats/$chatId/messages"
        return try {
            val snap = db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(pageSize)
                .get()
                .await()
            val items = snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .asReversed()
            Result.success(
                FirestorePage(
                    items = items,
                    lastCursor = snap.documents.lastOrNull(),
                    hasMore = snap.documents.size >= pageSize.toInt()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeMessages(
        chatId: String,
        pageSize: Long = DEFAULT_PAGE_SIZE
    ): Flow<List<ChatMessage>> = observeMessagesPage(chatId, pageSize).map { it.items }

    suspend fun sendMessage(
        chatId: String,
        memberUids: List<String>,
        senderName: String,
        type: String,
        payloadPlaintext: String,
        keyHint: String,
        previewLabel: String,
        quality: String = "",
        caption: String = "",
        durationSec: Int = 0,
        stickerId: String = "",
        replyToText: String = ""
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document()
            val secret = CryptoEngine.deriveChatKey(chatId, keyHint)
            val enc = if (type == "system" || type == "garden_invite") {
                com.example.core.EncryptedPayload(payloadPlaintext, "")
            } else {
                CryptoEngine.encrypt(payloadPlaintext, secret)
            }

            val map = mutableMapOf<String, Any?>(
                "memberUids" to memberUids,
                "senderId" to uid,
                "senderName" to senderName.take(80),
                "type" to type,
                "ciphertext" to enc.ciphertextB64.take(599_000),
                "iv" to enc.ivB64.take(128).ifEmpty { null },
                "quality" to quality.take(24).ifEmpty { null },
                "caption" to caption.take(300).ifEmpty { null },
                "durationSec" to if (durationSec > 0) durationSec.coerceIn(0, 600).toLong() else null,
                "stickerId" to stickerId.take(128).ifEmpty { null },
                "replyToText" to replyToText.take(200).ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(msgRef, map)
            batch.update(
                chatRef,
                mapOf(
                    "lastMessagePreview" to previewLabel.take(240),
                    "lastMessageSenderId" to uid,
                    "lastMessageType" to type.take(32),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/$chatId/messages")
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(
        chatId: String,
        messageId: String,
        currentReactions: Map<String, String>,
        emoji: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val value: Any = if (currentReactions[uid] == emoji) {
                FieldValue.delete()
            } else {
                emoji.take(16)
            }
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update("reactions.$uid", value).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(
        chatId: String,
        messageId: String,
        updateChatPreview: Boolean,
        fallbackPreview: String,
        fallbackSenderId: String,
        fallbackType: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val chatRef = db.collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document(messageId)
            if (updateChatPreview) {
                val batch = db.batch()
                batch.delete(msgRef)
                batch.update(
                    chatRef,
                    mapOf(
                        "lastMessagePreview" to fallbackPreview.take(240),
                        "lastMessageSenderId" to fallbackSenderId.ifBlank { uid }.take(128),
                        "lastMessageType" to fallbackType.ifBlank { "system" }.take(32),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                msgRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId/messages/$messageId")
            Result.failure(e)
        }
    }

    private suspend fun deleteQueryInBatches(
        query: Query,
        predicate: (DocumentSnapshot) -> Boolean = { true },
        onFinalBatch: ((com.google.firebase.firestore.WriteBatch) -> Unit)? = null
    ) {
        var cursor: DocumentSnapshot? = null
        while (true) {
            val pageQuery = if (cursor == null) {
                query.limit(DELETE_BATCH_LIMIT)
            } else {
                query.startAfter(cursor).limit(DELETE_BATCH_LIMIT)
            }
            val snap = pageQuery.get().await()
            val docs = snap.documents
            if (docs.isEmpty()) {
                if (onFinalBatch != null) {
                    val finalBatch = db.batch()
                    onFinalBatch(finalBatch)
                    finalBatch.commit().await()
                }
                break
            }
            val toDelete = docs.filter(predicate)
            val isLastPage = docs.size < DELETE_BATCH_LIMIT.toInt()
            if (toDelete.isNotEmpty() || (isLastPage && onFinalBatch != null)) {
                val batch = db.batch()
                toDelete.forEach { batch.delete(it.reference) }
                if (isLastPage && onFinalBatch != null) {
                    onFinalBatch(batch)
                }
                batch.commit().await()
            }
            if (isLastPage) break
            // When all docs on the page were deleted, restart from the head; otherwise advance cursor.
            cursor = if (toDelete.size == docs.size) null else docs.last()
        }
    }

    /**
     * Clears all messages inside a chat while preserving the chat room, shared theme, and garden.
     */
    suspend fun resetChatMessages(chatId: String, actorName: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "chats/$chatId/messages"
        return try {
            val chatRef = db.collection("chats").document(chatId)
            val msgsQuery = chatRef.collection("messages")
                .whereArrayContains("memberUids", uid)
            deleteQueryInBatches(
                query = msgsQuery,
                onFinalBatch = { batch ->
                    batch.update(
                        chatRef,
                        mapOf(
                            "lastMessagePreview" to "Sohbet sıfırlandı",
                            "lastMessageSenderId" to uid,
                            "lastMessageType" to "system",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes the chat and owned subcollection records if current user is creator.
     * For non-creator members in multi-member chats, removes the current user from memberUids.
     * Returns true if the chat document was permanently deleted, false if the user left the chat.
     */
    suspend fun deleteChat(chat: ChatRoom): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val chatId = chat.id
        return try {
            val chatRef = db.collection("chats").document(chatId)
            if (chat.createdBy == uid) {
                deleteQueryInBatches(
                    chatRef.collection("messages").whereArrayContains("memberUids", uid)
                )
                deleteQueryInBatches(
                    chatRef.collection("gardenPlots").whereArrayContains("memberUids", uid)
                )
                deleteQueryInBatches(
                    chatRef.collection("gardenDecor").whereArrayContains("memberUids", uid)
                )
                deleteQueryInBatches(
                    query = chatRef.collection("gardenPets").whereArrayContains("memberUids", uid),
                    predicate = { it.getString("ownerUid") == uid }
                )
                deleteQueryInBatches(
                    query = db.collection("calls")
                        .whereArrayContains("memberUids", uid)
                        .whereEqualTo("chatId", chatId),
                    predicate = { it.getString("callerId") == uid }
                )

                val avatarRef = chatRef.collection("gardenAvatars").document(uid)
                val avatarExists = avatarRef.get().await().exists()
                val finalBatch = db.batch()
                if (avatarExists) finalBatch.delete(avatarRef)
                finalBatch.delete(chatRef)
                finalBatch.commit().await()
                Result.success(true)
            } else {
                val remaining = chat.memberUids.filter { it != uid }
                if (remaining.isEmpty()) {
                    return Result.failure(IllegalStateException("Bu sohbeti yalnızca oluşturan kişi silebilir."))
                }
                val avatarRef = chatRef.collection("gardenAvatars").document(uid)
                val avatarExists = avatarRef.get().await().exists()
                val batch = db.batch()
                if (avatarExists) batch.delete(avatarRef)
                batch.update(
                    chatRef,
                    mapOf(
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId")
            Result.failure(e)
        }
    }

    // --- Shared Living Garden ---

    fun observeGardenPlots(chatId: String): Flow<List<GardenPlot>> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId/gardenPlots"
        emitAll(
            db.collection("chats").document(chatId).collection("gardenPlots")
                .whereArrayContains("memberUids", uid)
                .orderBy("slotIndex", Query.Direction.ASCENDING)
                .limit(MAX_PLOTS_LIMIT)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GardenPlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGardenDecor(chatId: String): Flow<List<GardenDecor>> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId/gardenDecor"
        emitAll(
            db.collection("chats").document(chatId).collection("gardenDecor")
                .whereArrayContains("memberUids", uid)
                .limit(MAX_DECOR_LIMIT)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GardenDecor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGardenAvatars(chatId: String): Flow<List<GardenAvatar>> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId/gardenAvatars"
        emitAll(
            db.collection("chats").document(chatId).collection("gardenAvatars")
                .whereArrayContains("memberUids", uid)
                .limit(MAX_AVATARS_LIMIT)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GardenAvatar::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGardenPets(chatId: String): Flow<List<GardenPet>> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId/gardenPets"
        emitAll(
            db.collection("chats").document(chatId).collection("gardenPets")
                .whereArrayContains("memberUids", uid)
                .limit(MAX_PETS_LIMIT)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GardenPet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertGardenAvatar(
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
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "chats/${chat.id}/gardenAvatars/$uid"
        return try {
            val ref = db.collection("chats").document(chat.id).collection("gardenAvatars").document(uid)
            val existing = ref.get().await()
            val safeX = posX.coerceIn(0.01, 0.99)
            val safeY = posY.coerceIn(0.01, 0.99)
            val safeZone = if (zone in listOf("garden", "house", "barn")) zone else "garden"
            val cleanName = displayName.trim().take(80).ifEmpty { "Çiftçi" }
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "avatarId" to avatarId,
                    "offlineRoutine" to offlineRoutine,
                    "posX" to safeX,
                    "posY" to safeY,
                    "facingLeft" to facingLeft,
                    "activeAction" to activeAction,
                    "zone" to safeZone,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (emote != null) {
                    updates["emote"] = emote
                    updates["emoteAt"] = FieldValue.serverTimestamp()
                }
                if (gardenWaterCharges != null) updates["gardenWaterCharges"] = gardenWaterCharges.coerceIn(0L, 10L)
                if (kitchenWaterCharges != null) updates["kitchenWaterCharges"] = kitchenWaterCharges.coerceIn(0L, 5L)
                if (waterBucketCharges != null) updates["waterBucketCharges"] = waterBucketCharges.coerceIn(0L, 10L)
                if (outfitTop != null) updates["outfitTop"] = outfitTop
                if (outfitBottom != null) updates["outfitBottom"] = outfitBottom
                if (outfitHat != null) updates["outfitHat"] = outfitHat
                if (outfitShoes != null) updates["outfitShoes"] = outfitShoes
                if (unlockedOutfits != null) updates["unlockedOutfits"] = unlockedOutfits.distinct().take(64)
                if (ridingHorse != null) updates["ridingHorse"] = ridingHorse
                ref.update(updates).await()
            } else {
                val liveMembers = (db.collection("chats").document(chat.id).get().await()
                    .get("memberUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.takeIf { it.isNotEmpty() }
                    ?: chat.memberUids
                val createMap = mutableMapOf<String, Any>(
                    "memberUids" to liveMembers,
                    "userId" to uid,
                    "displayName" to cleanName,
                    "avatarId" to avatarId,
                    "offlineRoutine" to offlineRoutine,
                    "posX" to safeX,
                    "posY" to safeY,
                    "facingLeft" to facingLeft,
                    "activeAction" to activeAction,
                    "zone" to safeZone,
                    "emote" to (emote ?: ""),
                    "emoteAt" to FieldValue.serverTimestamp(),
                    "gardenWaterCharges" to (gardenWaterCharges ?: 10L).coerceIn(0L, 10L),
                    "kitchenWaterCharges" to (kitchenWaterCharges ?: 5L).coerceIn(0L, 5L),
                    "waterBucketCharges" to (waterBucketCharges ?: 0L).coerceIn(0L, 10L),
                    "outfitTop" to (outfitTop ?: "top_casual_sage"),
                    "outfitBottom" to (outfitBottom ?: "bot_casual_jeans"),
                    "outfitHat" to (outfitHat ?: "hat_none"),
                    "outfitShoes" to (outfitShoes ?: "shoe_casual_sneaker"),
                    "unlockedOutfits" to (unlockedOutfits ?: com.example.data.model.WardrobeCatalog.defaultUnlockedIds.toList()),
                    "ridingHorse" to (ridingHorse ?: false),
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addPet(
        chat: ChatRoom,
        species: String,
        colorVariant: String,
        name: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "chats/${chat.id}/gardenPets"
        return try {
            val sp = FarmLifeCatalog.petSpeciesById(species)
            val color = FarmLifeCatalog.petColorById(sp.id, colorVariant)
            val petId = "pet_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            val cleanName = name.trim().take(40).ifEmpty { sp.label }
            val roomRef = db.collection("chats").document(chat.id)
            val petRef = roomRef.collection("gardenPets").document(petId)
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val live = roomSnap.toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                tx.set(
                    petRef,
                    mapOf(
                        "memberUids" to live.memberUids,
                        "ownerUid" to uid,
                        "species" to sp.id,
                        "colorVariant" to color.id,
                        "name" to cleanName,
                        "zone" to sp.defaultZone,
                        "posX" to sp.homeX,
                        "posY" to sp.homeY,
                        "facingLeft" to false,
                        "mood" to "happy",
                        "level" to 1L,
                        "energy" to 85L,
                        "thirst" to 80L,
                        "hygiene" to 90L,
                        "routineState" to "wander",
                        "needsClean" to false,
                        "messPosX" to 0.0,
                        "messPosY" to 0.0,
                        "lastPettedAt" to FieldValue.serverTimestamp(),
                        "lastCaredAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = 10L,
                    xpDelta = 25L,
                    lastAction = "$cleanName (${color.label} ${sp.label}) çiftliğe katıldı",
                    unlockBadge = "pet_friend"
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun petAnimal(chat: ChatRoom, pet: GardenPet, actorName: String): Result<Unit> {
        return try {
            requireUserId()
            val roomRef = db.collection("chats").document(chat.id)
            val petRef = roomRef.collection("gardenPets").document(pet.id)
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                tx.update(
                    petRef,
                    mapOf(
                        "mood" to "playful",
                        "lastPettedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = 6L,
                    xpDelta = 12L,
                    lastAction = "$actorName ${pet.name} adlı dostunu sevdi",
                    questId = "pet_2",
                    unlockBadge = "pet_friend"
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPets/${pet.id}")
            Result.failure(e)
        }
    }

    suspend fun refillWaterTrough(chat: ChatRoom, actorName: String): Result<Unit> {
        return try {
            requireUserId()
            applyProgressDelta(
                chat = chat,
                sparkleDelta = 4L,
                xpDelta = 10L,
                lastAction = "$actorName hayvan suluğunu taze suyla doldurdu",
                extraChatUpdates = mapOf("waterTroughLevel" to 1.0)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
            Result.failure(e)
        }
    }

    suspend fun cleanPetMess(chat: ChatRoom, pet: GardenPet, actorName: String): Result<Unit> {
        return try {
            requireUserId()
            val roomRef = db.collection("chats").document(chat.id)
            val petRef = roomRef.collection("gardenPets").document(pet.id)
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                tx.update(
                    petRef,
                    mapOf(
                        "needsClean" to false,
                        "hygiene" to 100L,
                        "routineState" to "wander",
                        "lastCleanedAt" to FieldValue.serverTimestamp(),
                        "lastCaredAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = 8L,
                    xpDelta = 16L,
                    lastAction = "$actorName ${pet.name} dostunun alanını temizledi",
                    unlockBadge = "tidy_yard"
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPets/${pet.id}")
            Result.failure(e)
        }
    }

    suspend fun feedPet(chat: ChatRoom, pet: GardenPet, actorName: String): Result<Unit> {
        return try {
            requireUserId()
            val roomRef = db.collection("chats").document(chat.id)
            val petRef = roomRef.collection("gardenPets").document(pet.id)
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                tx.update(
                    petRef,
                    mapOf(
                        "energy" to 100L,
                        "mood" to "happy",
                        "routineState" to "wander",
                        "lastFedAt" to FieldValue.serverTimestamp(),
                        "lastCaredAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = 5L,
                    xpDelta = 10L,
                    lastAction = "$actorName ${pet.name} dostunu besledi (24 sa tok)"
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPets/${pet.id}")
            Result.failure(e)
        }
    }

    suspend fun waterPet(chat: ChatRoom, pet: GardenPet, actorName: String): Result<Unit> {
        return try {
            requireUserId()
            val roomRef = db.collection("chats").document(chat.id)
            val petRef = roomRef.collection("gardenPets").document(pet.id)
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                tx.update(
                    petRef,
                    mapOf(
                        "thirst" to 100L,
                        "mood" to "happy",
                        "routineState" to "wander",
                        "lastWateredAt" to FieldValue.serverTimestamp(),
                        "lastCaredAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = 5L,
                    xpDelta = 10L,
                    lastAction = "$actorName ${pet.name} dostuna taze su verdi (24 sa)"
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPets/${pet.id}")
            Result.failure(e)
        }
    }

    private fun sameFirestoreValue(actual: Any?, expected: Any): Boolean {
        if (actual == expected) return true
        if (actual is Number && expected is Number) {
            return kotlin.math.abs(actual.toDouble() - expected.toDouble()) < 1e-6
        }
        return false
    }

    private fun decorTransform(d: GardenDecor): Map<String, Any> = mapOf(
        "posX" to d.posX, "posY" to d.posY, "rotationDeg" to d.rotationDeg,
        "scale" to d.scale, "zone" to d.zone, "flipX" to d.flipX,
        "layerOrder" to d.layerOrder, "level" to d.level
    ) +
        (if (d.wallMount.isNotEmpty()) mapOf("wallMount" to d.wallMount) else emptyMap()) +
        (if (d.customSpec.isNotEmpty()) mapOf("customSpec" to d.customSpec) else emptyMap())

    private fun matchesDecor(actual: GardenDecor, expected: GardenDecor): Boolean =
        actual.accessoryId == expected.accessoryId && actual.variant == expected.variant &&
            actual.wallMount == expected.wallMount && actual.customSpec == expected.customSpec &&
            decorTransform(expected).all { (k, v) -> sameFirestoreValue(decorTransform(actual)[k], v) }

    private fun roomValue(doc: DocumentSnapshot, key: String): Any? {
        val raw = doc.get(key)
        return when (key) {
            "houseWallsData", "houseRoofsData", "openWindowKeys" -> raw ?: emptyList<String>()
            "houseFloorsData", "forestCutData" -> raw ?: emptyMap<String, Any>()
            "houseOffsetX", "houseOffsetZ", "barnOffsetX", "barnOffsetZ" -> raw ?: 0.0
            "roomWallColors" -> FarmLifeCatalog.defaultRoomWalls +
                (raw as? Map<*, *>)?.entries
                    ?.mapNotNull { (k, v) -> (k as? String)?.let { ks -> (v as? String)?.let { ks to it } } }
                    .orEmpty().toMap()
            "roomFloorStyles" -> FarmLifeCatalog.defaultRoomFloors +
                (raw as? Map<*, *>)?.entries
                    ?.mapNotNull { (k, v) -> (k as? String)?.let { ks -> (v as? String)?.let { ks to it } } }
                    .orEmpty().toMap()
            else -> raw
        }
    }

    private fun progressUpdates(doc: DocumentSnapshot, sparkleDelta: Long, xpDelta: Long): Map<String, Any> {
        val sparkles = (doc.getLong("gardenSparkles") ?: ChatRoom().gardenSparkles) + sparkleDelta
        val xp = (doc.getLong("gardenXp") ?: 0L) + xpDelta
        check(sparkles >= 0L && xp >= 0L) { "Yetersiz parıltı veya XP" }
        return mapOf("gardenSparkles" to sparkles, "gardenXp" to xp,
            "gardenLevel" to FarmLifeCatalog.levelFromXp(xp).first,
            "updatedAt" to FieldValue.serverTimestamp())
    }

    private fun decorDocument(d: GardenDecor, members: List<String>): Map<String, Any> =
        (decorTransform(d) + mapOf(
            "memberUids" to members, "accessoryId" to d.accessoryId,
            "placedBy" to d.placedBy, "variant" to d.variant,
            "createdAt" to (d.createdAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )).toMutableMap().apply {
            d.plantedAt?.let { put("plantedAt", it) }
            d.lastHarvestedAt?.let { put("lastHarvestedAt", it) }
        }

    /** Compare all persisted state before writing. Used in both directions for composite moves. */
    suspend fun restoreExpansionIfUnchanged(
        chatId: String,
        expected: Map<String, Any>,
        restore: Map<String, Any>,
        sparkleDelta: Long = 0L,
        decorPairs: List<Pair<GardenDecor, GardenDecor>> = emptyList(),
        createMissingStarters: Boolean = false
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("chats").document(chatId)
            db.runTransaction { tx ->
                val doc = tx.get(ref)
                check(expected.all { (key, value) -> sameFirestoreValue(roomValue(doc, key), value) }) { "Yapı değişmiş" }
                val members = (doc.toObject(ChatRoom::class.java)?.memberUids.orEmpty() + uid).distinct()
                val entries = decorPairs.map { (desired, before) ->
                    val dRef = ref.collection("gardenDecor").document(before.id)
                    val current = tx.get(dRef).toObject(GardenDecor::class.java)
                    check(if (current == null) createMissingStarters && before.id.startsWith("std_")
                        else matchesDecor(current, before)) { "Eşya değişmiş" }
                    Triple(dRef, desired, current?.let { it.wallMount to it.customSpec })
                }
                val finalRestore = restore.toMutableMap()
                if (sparkleDelta != 0L) finalRestore.putAll(progressUpdates(doc, sparkleDelta, 0L))
                finalRestore["updatedAt"] = FieldValue.serverTimestamp()
                tx.update(ref, finalRestore)
                for ((dRef, desired, previousMeta) in entries) {
                    if (previousMeta == null) tx.set(dRef, decorDocument(desired, members))
                    else tx.update(dRef, decorTransform(desired) +
                        (if (desired.wallMount.isEmpty() && previousMeta.first.isNotEmpty()) mapOf("wallMount" to "") else emptyMap()) +
                        (if (desired.customSpec.isEmpty() && previousMeta.second.isNotEmpty()) mapOf("customSpec" to "") else emptyMap()) +
                        ("updatedAt" to FieldValue.serverTimestamp()))
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun restoreDecorIfUnchanged(
        chatId: String,
        expected: GardenDecor,
        restore: GardenDecor,
        sparkleDelta: Long = 0L,
        xpDelta: Long = 0L
    ): Result<Unit> {
        return try {
            requireUserId()
            val chatRef = db.collection("chats").document(chatId)
            val ref = chatRef.collection("gardenDecor").document(expected.id)
            db.runTransaction { tx ->
                val current = tx.get(ref).toObject(GardenDecor::class.java) ?: error("Eşya yok")
                check(matchesDecor(current, expected)) { "Eşya değişmiş" }
                val progress = if (sparkleDelta != 0L || xpDelta != 0L)
                    progressUpdates(tx.get(chatRef), sparkleDelta, xpDelta) else null
                tx.update(ref, decorTransform(restore) +
                    (if (expected.wallMount.isNotEmpty() && restore.wallMount.isEmpty()) mapOf("wallMount" to "") else emptyMap()) +
                    (if (expected.customSpec.isNotEmpty() && restore.customSpec.isEmpty()) mapOf("customSpec" to "") else emptyMap()) +
                    ("updatedAt" to FieldValue.serverTimestamp()))
                if (progress != null) tx.update(chatRef, progress)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) }
    }

    /** Delete only an unchanged object and refund in the same commit, never as two writes. */
    suspend fun removeDecorIfUnchanged(chatId: String, expected: GardenDecor, refund: Long = 0L): Result<GardenDecor> {
        return try {
            requireUserId()
            val room = db.collection("chats").document(chatId)
            val ref = room.collection("gardenDecor").document(expected.id)
            val removed = db.runTransaction { tx ->
                val current = tx.get(ref).toObject(GardenDecor::class.java) ?: error("Eşya yok")
                check(matchesDecor(current, expected) && current.lastHarvestedAt == expected.lastHarvestedAt &&
                    (expected.createdAt == null || current.createdAt == expected.createdAt)) { "Eşya değişmiş" }
                val progress = if (refund != 0L) progressUpdates(tx.get(room), refund, 0L) else null
                tx.delete(ref)
                if (progress != null) tx.update(room, progress)
                current
            }.await()
            Result.success(removed)
        } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun updateRoomExpansionFields(
        chatId: String,
        fields: Map<String, Any>
    ): Result<Unit> {
        return try {
            requireUserId()
            val payload = fields.toMutableMap()
            val lastAction = payload["gardenLastAction"]
            if (lastAction is String && lastAction.length > 160) {
                payload["gardenLastAction"] = lastAction.take(160)
            }
            payload["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("chats").document(chatId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    /**
     * Atomically reads latest server walls & openWindowKeys in a Firestore transaction,
     * toggles only the targeted modular window group (coordinating 2-panel sliders & pruning deleted windows),
     * and commits without overwriting concurrent actions on other windows.
     */
    suspend fun toggleModularWindowGroupAtomic(
        chatId: String,
        wallId: String,
        windowIndex: Int,
        groupIndex: Int,
        actorName: String,
        defaultWallsFallback: List<HouseWallSegment> = emptyList()
    ): Result<AtomicWindowToggleResult> {
        return try {
            requireUserId()
            val ref = db.collection("chats").document(chatId)
            val outcome = db.runTransaction { tx ->
                val doc = tx.get(ref)
                val rawWalls = (doc.get("houseWallsData") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val rawOpen = (doc.get("openWindowKeys") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val decoded = rawWalls
                    .filterNot { it == BASE_WALLS_INIT_MARKER }
                    .mapNotNull { HouseWallSegment.decode(it) }
                val effectiveWalls = if (BASE_WALLS_INIT_MARKER in rawWalls) {
                    decoded
                } else {
                    defaultWallsFallback + decoded
                }
                val result = ModularWindowGeometry.computeAtomicWindowToggle(
                    walls = effectiveWalls,
                    currentOpenKeys = rawOpen,
                    wallId = wallId,
                    windowIndex = windowIndex,
                    groupIndex = groupIndex
                ) ?: throw IllegalStateException("Bu pencere artık mevcut değil.")
                tx.update(
                    ref,
                    mapOf(
                        "openWindowKeys" to result.nextKeys,
                        "gardenLastAction" to "$actorName: ${result.actionMessage}".take(160),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                result
            }.await()
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun toggleWindowOpenAtomic(
        chatId: String,
        windowKey: String,
        actorName: String
    ): Result<Boolean> {
        return try {
            requireUserId()
            val ref = db.collection("chats").document(chatId)
            val nowOpen = db.runTransaction { tx ->
                val doc = tx.get(ref)
                val current = (doc.get("openWindowKeys") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val next = current.toMutableList()
                val opened = if (windowKey in next) {
                    next.removeAll { it == windowKey }
                    false
                } else {
                    next.add(windowKey)
                    true
                }
                val bounded = if (next.size > ModularWindowGeometry.MAX_OPEN_WINDOW_KEYS) {
                    next.takeLast(ModularWindowGeometry.MAX_OPEN_WINDOW_KEYS)
                } else {
                    next
                }
                val msg = if (opened) "Pencere açıldı." else "Pencere kapatıldı."
                tx.update(
                    ref,
                    mapOf(
                        "openWindowKeys" to bounded,
                        "gardenLastAction" to "$actorName: $msg".take(160),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                opened
            }.await()
            Result.success(nowOpen)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun spendSparkles(
        chat: ChatRoom,
        cost: Long,
        label: String,
        extraFields: Map<String, Any> = emptyMap()
    ): Result<Unit> {
        return try {
            requireUserId()
            if (chat.gardenSparkles < cost) {
                return Result.failure(IllegalStateException("Yeterli Parıltı yok (gerekli: $cost)."))
            }
            val payload = extraFields.toMutableMap()
            payload["gardenSparkles"] = (chat.gardenSparkles - cost).coerceAtLeast(0L)
            payload["gardenLastAction"] = label
            payload["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("chats").document(chat.id).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
            Result.failure(e)
        }
    }

    suspend fun syncPetRoutine(
        chat: ChatRoom,
        pet: GardenPet,
        step: FarmLifeCatalog.PetRoutineStep
    ): Result<Unit> {
        return try {
            requireUserId()
            val roomRef = db.collection("chats").document(chat.id)
            val petRef = roomRef.collection("gardenPets").document(pet.id)
            val batch = db.batch()
            batch.update(
                petRef,
                mapOf(
                    "energy" to step.energy,
                    "thirst" to step.thirst,
                    "hygiene" to step.hygiene,
                    "routineState" to step.routineState,
                    "needsClean" to step.needsClean,
                    "messPosX" to step.messPosX,
                    "messPosY" to step.messPosY,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (step.waterConsumed > 0.0) {
                val nextLevel = (chat.waterTroughLevel - step.waterConsumed).coerceIn(0.0, 1.0)
                batch.update(
                    roomRef,
                    mapOf(
                        "waterTroughLevel" to nextLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPets/${pet.id}")
            Result.failure(e)
        }
    }

    suspend fun removePet(chatId: String, petId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("chats").document(chatId).collection("gardenPets").document(petId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId/gardenPets/$petId")
            Result.failure(e)
        }
    }

    suspend fun recordSharedActivity(
        chat: ChatRoom,
        actorName: String,
        label: String,
        questId: String? = null,
        badgeId: String? = null,
        sparkleBonus: Long = 5L,
        xpBonus: Long = 10L
    ): Result<Unit> {
        return try {
            requireUserId()
            applyProgressDelta(
                chat = chat,
                sparkleDelta = sparkleBonus,
                xpDelta = xpBonus,
                lastAction = "$actorName $label",
                questId = questId,
                unlockBadge = badgeId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
            Result.failure(e)
        }
    }

    suspend fun cookRecipe(
        chat: ChatRoom,
        recipe: KitchenRecipe,
        actorName: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val updatedPantry = chat.gardenPantry.toMutableMap()
            recipe.ingredients.forEach { (itemId, count) ->
                val cur = updatedPantry[itemId] ?: 0L
                if (cur < count) {
                    return Result.failure(IllegalStateException("Kilerde yeterli ${FarmLifeCatalog.ingredientLabel(itemId)} yok."))
                }
                val rem = cur - count
                if (rem <= 0L) updatedPantry.remove(itemId) else updatedPantry[itemId] = rem
            }
            applyProgressDelta(
                chat = chat,
                sparkleDelta = recipe.rewardSparkles,
                xpDelta = recipe.rewardXp,
                lastAction = "$actorName mutfakta ${recipe.name} pişirdi (+${recipe.rewardSparkles} parıltı)",
                questId = "cook_1",
                unlockBadge = "master_chef",
                pantryOverride = updatedPantry
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
            Result.failure(e)
        }
    }

    suspend fun updateWeatherAndAutoWater(
        chat: ChatRoom,
        weather: FarmWeather,
        cityLabel: String,
        activePlots: List<GardenPlot>
    ): Result<Int> {
        return try {
            requireUserId()
            val roomRef = db.collection("chats").document(chat.id)
            val plotsToWater = if (weather.isRainy) {
                activePlots.filter { it.species.isNotBlank() && GardenClockEngine.evaluatePlotHealth(it).state.canWater }
            } else {
                emptyList()
            }
            val wateredCount = plotsToWater.size
            val msg = if (wateredCount > 0) {
                "$cityLabel yağmurlu · $wateredCount ekin otomatik sulandı"
            } else {
                "$cityLabel hava durumu güncellendi: ${weather.label}"
            }
            val updates = mutableMapOf<String, Any>(
                "gardenWeather" to weather.id,
                "gardenCity" to cityLabel.take(60),
                "gardenWeatherUpdatedAt" to FieldValue.serverTimestamp(),
                "gardenLastAction" to msg,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (weather.isRainy && !chat.gardenBadges.contains("rain_blessing")) {
                updates["gardenBadges"] = (chat.gardenBadges + "rain_blessing").distinct().take(40)
            }

            if (plotsToWater.isEmpty()) {
                roomRef.update(updates).await()
            } else {
                val chunks = plotsToWater.chunked(DELETE_BATCH_LIMIT.toInt())
                chunks.forEachIndexed { idx, chunk ->
                    val batch = db.batch()
                    chunk.forEach { plot ->
                        batch.update(
                            roomRef.collection("gardenPlots").document(plot.id),
                            mapOf(
                                "hydration" to 100L,
                                "lastWateredBy" to "Yağmur",
                                "lastWateredAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (idx == chunks.lastIndex) {
                        batch.update(roomRef, updates)
                    }
                    batch.commit().await()
                }
            }
            Result.success(wateredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
            Result.failure(e)
        }
    }

    suspend fun setRoofOpen(chatId: String, open: Boolean): Result<Unit> {
        return setRoofMode(chatId, if (open) "cutaway" else "closed")
    }

    suspend fun setRoofMode(chatId: String, mode: String): Result<Unit> {
        return try {
            requireUserId()
            val safe = if (mode in listOf("closed", "cutaway", "open", "full_cutaway")) mode else "cutaway"
            db.collection("chats").document(chatId).update(
                mapOf(
                    "roofMode" to safe,
                    "gardenRoofOpen" to (safe != "closed"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    suspend fun updateRoomStyle(
        chat: ChatRoom,
        roomId: String,
        wallColorId: String?,
        floorStyleId: String?
    ): Result<Unit> {
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (wallColorId != null) {
                val map = (FarmLifeCatalog.defaultRoomWalls + chat.roomWallColors).toMutableMap()
                map[roomId] = wallColorId
                updates["roomWallColors"] = map
            }
            if (floorStyleId != null) {
                val map = (FarmLifeCatalog.defaultRoomFloors + chat.roomFloorStyles).toMutableMap()
                map[roomId] = floorStyleId
                updates["roomFloorStyles"] = map
            }
            db.collection("chats").document(chat.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}")
            Result.failure(e)
        }
    }

    suspend fun upgradeDecorLevel(
        chat: ChatRoom,
        decor: GardenDecor,
        actorName: String
    ): Result<Long> {
        return try {
            requireUserId()
            val room = db.collection("chats").document(chat.id)
            val ref = room.collection("gardenDecor").document(decor.id)
            val nextLevel = db.runTransaction { tx ->
                val live = tx.get(ref).toObject(GardenDecor::class.java) ?: error("Eşya yok")
                check(matchesDecor(live, decor) && live.level < 3L) { "Eşya seviyesi değişmiş" }
                val cost = FarmLifeCatalog.upgradeCostForLevel(live.level).toLong()
                val progress = progressUpdates(tx.get(room), -cost, 30L)
                val next = live.level + 1L
                tx.update(ref, mapOf("level" to next, "updatedAt" to FieldValue.serverTimestamp()))
                tx.update(room, progress + ("gardenLastAction" to "$actorName eşyayı yükseltti".take(160)))
                next
            }.await()
            Result.success(nextLevel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenDecor/${decor.id}")
            Result.failure(e)
        }
    }

    suspend fun harvestTreeDecor(
        chat: ChatRoom,
        decor: GardenDecor,
        actorName: String
    ): Result<String> {
        return try {
            requireUserId()
            val prop = FarmLifeCatalog.propById(decor.accessoryId)
            val fruitId = prop.fruitId ?: return Result.failure(IllegalStateException("Bu ağaç meyve vermez."))
            val fruitLabel = FarmLifeCatalog.ingredientLabel(fruitId)
            val roomRef = db.collection("chats").document(chat.id)
            val decorRef = roomRef.collection("gardenDecor").document(decor.id)
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                val updatedPantry = live.gardenPantry.toMutableMap()
                updatedPantry[fruitId] = (updatedPantry[fruitId] ?: 0L) + 2L
                tx.update(
                    decorRef,
                    mapOf(
                        "lastHarvestedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = 24L,
                    xpDelta = 26L,
                    lastAction = "$actorName ${prop.name} ağacından 2 $fruitLabel topladı",
                    questId = "harvest_2",
                    unlockBadge = "first_harvest",
                    pantryOverride = updatedPantry
                )
            }.await()
            Result.success(fruitLabel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenDecor/${decor.id}")
            Result.failure(e)
        }
    }

    private fun applyProgressInTransaction(
        tx: Transaction,
        roomRef: com.google.firebase.firestore.DocumentReference,
        live: ChatRoom,
        sparkleDelta: Long,
        xpDelta: Long,
        lastAction: String,
        questId: String? = null,
        unlockBadge: String? = null,
        pantryOverride: Map<String, Long>? = null,
        extraChatUpdates: Map<String, Any>? = null
    ) {
        val todayKey = FarmLifeCatalog.todayQuestKey()
        val progress = if (live.dailyQuestKey == todayKey) {
            live.dailyQuestProgress.toMutableMap()
        } else {
            mutableMapOf()
        }
        var bonusSparkles = 0L
        var bonusXp = 0L
        if (questId != null) {
            val def = FarmLifeCatalog.todaysQuests().firstOrNull { it.id == questId }
            if (def != null) {
                val prev = progress[questId] ?: 0L
                val next = (prev + 1L).coerceAtMost(def.target)
                progress[questId] = next
                if (prev < def.target && next >= def.target) {
                    bonusSparkles += def.rewardSparkles
                    bonusXp += def.rewardXp
                }
            }
        }
        val newSparkles = (live.gardenSparkles + sparkleDelta + bonusSparkles).coerceAtLeast(0L)
        val newXp = (live.gardenXp + xpDelta + bonusXp).coerceAtLeast(0L)
        val (newLevel, _) = FarmLifeCatalog.levelFromXp(newXp)
        val updates = mutableMapOf<String, Any>(
            "gardenSparkles" to newSparkles,
            "gardenXp" to newXp,
            "gardenLevel" to newLevel,
            "dailyQuestKey" to todayKey,
            "dailyQuestProgress" to progress,
            "gardenLastAction" to lastAction.take(160),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (pantryOverride != null) {
            updates["gardenPantry"] = pantryOverride
        }
        if (unlockBadge != null && !live.gardenBadges.contains(unlockBadge)) {
            updates["gardenBadges"] = (live.gardenBadges + unlockBadge).distinct().take(40)
        }
        if (extraChatUpdates != null) {
            updates.putAll(extraChatUpdates)
        }
        tx.update(roomRef, updates)
    }

    private suspend fun applyProgressDelta(
        chat: ChatRoom,
        sparkleDelta: Long,
        xpDelta: Long,
        lastAction: String,
        questId: String? = null,
        unlockBadge: String? = null,
        pantryOverride: Map<String, Long>? = null,
        extraChatUpdates: Map<String, Any>? = null
    ) {
        val room = db.collection("chats").document(chat.id)
        db.runTransaction { tx ->
            val live = tx.get(room).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
            applyProgressInTransaction(
                tx = tx,
                roomRef = room,
                live = live,
                sparkleDelta = sparkleDelta,
                xpDelta = xpDelta,
                lastAction = lastAction,
                questId = questId,
                unlockBadge = unlockBadge,
                pantryOverride = pantryOverride,
                extraChatUpdates = extraChatUpdates
            )
        }.await()
    }

    /** Recheck the latest document inside a transaction so a newly planted crop is never reset. */
    suspend fun resetExpiredSoil(chatId: String, plotId: String, nowMs: Long): Result<Unit> {
        return try {
            requireUserId()
            val ref = db.collection("chats").document(chatId).collection("gardenPlots").document(plotId)
            db.runTransaction { tx ->
                val latest = tx.get(ref).toObject(GardenPlot::class.java)
                if (latest?.shouldResetSoil(nowMs) == true) {
                    tx.update(ref, mapOf("soilState" to "grass", "hydration" to 0L,
                        "waterCount" to 0L, "stage" to 0L, "updatedAt" to FieldValue.serverTimestamp()))
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { Result.failure(e) }
    }

    suspend fun tillPlot(
        chat: ChatRoom,
        slotIndex: Int,
        existingPlot: GardenPlot?,
        actorName: String,
        clearedWithered: Boolean = false
    ): Result<Unit> {
        return try {
            requireUserId()
            val safeSlot = slotIndex.toLong().coerceIn(0L, 255L)
            val plotId = existingPlot?.id?.ifBlank { "plot_$safeSlot" } ?: "plot_$safeSlot"
            val roomRef = db.collection("chats").document(chat.id)
            val plotRef = roomRef.collection("gardenPlots").document(plotId)
            db.runTransaction { tx ->
                val liveRoom = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                val existingSnap = tx.get(plotRef)
                if (existingSnap.exists()) {
                    tx.update(
                        plotRef,
                        mapOf(
                            "soilState" to "tilled",
                            "species" to "",
                            "stage" to 0L,
                            "hydration" to 0L,
                            "waterCount" to 0L,
                            "bitten" to false,
                            "bittenAt" to null,
                            "plantedBy" to actorName.take(80),
                            "lastWateredBy" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        plotRef,
                        mapOf(
                            "memberUids" to liveRoom.memberUids,
                            "slotIndex" to safeSlot,
                            "soilState" to "tilled",
                            "species" to "",
                            "stage" to 0L,
                            "hydration" to 0L,
                            "waterCount" to 0L,
                            "plantedBy" to actorName.take(80),
                            "lastWateredBy" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    roomRef,
                    mapOf(
                        "gardenLastAction" to when {
                            existingPlot?.bitten == true -> "$actorName yenmiş ekini kazmayla temizledi".take(160)
                            clearedWithered -> "$actorName kurumuş ekini kazmayla temizledi".take(160)
                            else -> "$actorName yeni bir toprak karesi kazdı".take(160)
                        },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats/${chat.id}/gardenPlots/plot_$slotIndex")
            Result.failure(e)
        }
    }

    suspend fun rakePlot(
        chat: ChatRoom,
        plot: GardenPlot,
        actorName: String
    ): Result<Unit> {
        val safeSlot = plot.slotIndex.coerceIn(0L, 255L)
        val plotId = plot.id.ifBlank { "plot_$safeSlot" }
        return try {
            requireUserId()
            val roomRef = db.collection("chats").document(chat.id)
            val plotRef = roomRef.collection("gardenPlots").document(plotId)
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                val existingSnap = tx.get(plotRef)
                if (existingSnap.exists()) {
                    tx.update(
                        plotRef,
                        mapOf(
                            "soilState" to "fertile",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        plotRef,
                        mapOf(
                            "memberUids" to live.memberUids,
                            "slotIndex" to safeSlot,
                            "soilState" to "fertile",
                            "species" to plot.species.take(40),
                            "stage" to plot.stage.coerceIn(0L, 3L),
                            "hydration" to plot.hydration.coerceIn(0L, 100L),
                            "waterCount" to plot.waterCount.coerceIn(0L, 10_000L),
                            "plantedBy" to plot.plantedBy.ifBlank { actorName }.take(80),
                            "lastWateredBy" to plot.lastWateredBy.take(80),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = 2L,
                    xpDelta = 0L,
                    lastAction = "$actorName toprağı tırmıkla verimli hale getirdi"
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPlots/$plotId")
            Result.failure(e)
        }
    }

    suspend fun fertilizePlot(
        chat: ChatRoom,
        plot: GardenPlot,
        actorName: String
    ): Result<Unit> {
        val safeSlot = plot.slotIndex.coerceIn(0L, 255L)
        val plotId = plot.id.ifBlank { "plot_$safeSlot" }
        return try {
            requireUserId()
            val roomRef = db.collection("chats").document(chat.id)
            val plotRef = roomRef.collection("gardenPlots").document(plotId)
            val nextHydration = (plot.hydration + 15L).coerceIn(0L, 100L)
            val nextStage = if (plot.species.isNotBlank() && plot.stage < 3L) {
                (plot.stage + 1L).coerceAtMost(3L)
            } else {
                plot.stage.coerceIn(0L, 3L)
            }
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                val existingSnap = tx.get(plotRef)
                if (existingSnap.exists()) {
                    tx.update(
                        plotRef,
                        mapOf(
                            "soilState" to "fertile",
                            "fertilizedAt" to FieldValue.serverTimestamp(),
                            "hydration" to nextHydration,
                            "stage" to nextStage,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        plotRef,
                        mapOf(
                            "memberUids" to live.memberUids,
                            "slotIndex" to safeSlot,
                            "soilState" to "fertile",
                            "fertilizedAt" to FieldValue.serverTimestamp(),
                            "species" to plot.species.take(40),
                            "stage" to nextStage,
                            "hydration" to nextHydration,
                            "waterCount" to plot.waterCount.coerceIn(0L, 10_000L),
                            "plantedBy" to plot.plantedBy.ifBlank { actorName }.take(80),
                            "lastWateredBy" to plot.lastWateredBy.take(80),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = 3L,
                    xpDelta = 10L,
                    lastAction = "$actorName toprağı gübreledi"
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPlots/$plotId")
            Result.failure(e)
        }
    }

    suspend fun plantSeed(
        chat: ChatRoom,
        slotIndex: Int,
        speciesId: String,
        actorName: String,
        existingPlot: GardenPlot? = null
    ): Result<Unit> {
        return try {
            requireUserId()
            val safeSlot = slotIndex.toLong().coerceIn(0L, 255L)
            val species = GardenCatalog.plantById(speciesId)
            val plotId = existingPlot?.id?.ifBlank { "plot_$safeSlot" } ?: "plot_$safeSlot"
            val roomRef = db.collection("chats").document(chat.id)
            val plotRef = roomRef.collection("gardenPlots").document(plotId)
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                check(live.gardenSparkles >= species.seedCost) {
                    "Yeterli Parıltı yok (gerekli: ${species.seedCost})."
                }
                val existingSnap = tx.get(plotRef)
                val currentSoil = existingSnap.getString("soilState") ?: existingPlot?.soilState
                val soilState = if (currentSoil == "fertile") "fertile" else "tilled"
                if (existingSnap.exists()) {
                    tx.update(
                        plotRef,
                        mapOf(
                            "soilState" to soilState,
                            "species" to species.id,
                            "stage" to 0L,
                            "hydration" to 78L,
                            "waterCount" to 1L,
                            "bitten" to false,
                            "bittenAt" to null,
                            "plantedBy" to actorName.take(80),
                            "lastWateredBy" to actorName.take(80),
                            "lastWateredAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        plotRef,
                        mapOf(
                            "memberUids" to live.memberUids,
                            "slotIndex" to safeSlot,
                            "soilState" to soilState,
                            "species" to species.id,
                            "stage" to 0L,
                            "hydration" to 78L,
                            "waterCount" to 1L,
                            "plantedBy" to actorName.take(80),
                            "lastWateredBy" to actorName.take(80),
                            "lastWateredAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    roomRef,
                    mapOf(
                        "gardenSparkles" to (live.gardenSparkles - species.seedCost).coerceAtLeast(0L),
                        "gardenLastAction" to "$actorName ${species.name} ekti ${species.emoji}".take(160),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats/${chat.id}/gardenPlots/plot_$slotIndex")
            Result.failure(e)
        }
    }

    suspend fun waterPlot(
        chat: ChatRoom,
        plot: GardenPlot,
        actorName: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val health = GardenClockEngine.evaluatePlotHealth(plot)
            if (!health.state.canWater) {
                return Result.failure(IllegalStateException("Bu ekin tamamen kurumuş; kazmayla temizleyip yeniden ek."))
            }
            val species = GardenCatalog.plantById(plot.species)
            val growthBoost = when {
                plot.isFertilized() -> 3L
                plot.soilState == "fertile" -> 2L
                else -> 1L
            }
            val newWaterCount = (plot.waterCount + growthBoost).coerceAtMost(10_000L)
            val newHydration = 100L
            val newStage = when {
                !health.state.canGrow && health.state != com.example.data.model.CropHealthState.PAUSED -> plot.stage
                newWaterCount >= 5L -> 3L
                newWaterCount >= 3L -> 2L
                newWaterCount >= 2L -> 1L
                else -> 0L
            }
            val roomRef = db.collection("chats").document(chat.id)
            val plotRef = roomRef.collection("gardenPlots").document(plot.id)
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                tx.update(
                    plotRef,
                    mapOf(
                        "hydration" to newHydration,
                        "waterCount" to newWaterCount,
                        "stage" to newStage,
                        "lastWateredBy" to actorName.take(80),
                        "lastWateredAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = 5L,
                    xpDelta = 12L,
                    lastAction = "$actorName ${species.name} bitkisini ibrikle suladı",
                    questId = "water_3"
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPlots/${plot.id}")
            Result.failure(e)
        }
    }

    suspend fun markPlotBitten(
        chat: ChatRoom,
        plot: GardenPlot,
        petName: String
    ): Result<Unit> {
        val plotId = plot.id.ifBlank { "plot_${plot.slotIndex}" }
        val species = GardenCatalog.plantById(plot.species)
        val eatenName = GardenCatalog.plotDisplayName(species.id, bitten = true)
        return try {
            requireUserId()
            val roomRef = db.collection("chats").document(chat.id)
            val plotRef = roomRef.collection("gardenPlots").document(plotId)
            db.runTransaction { tx ->
                val snap = tx.get(plotRef)
                if (!snap.exists()) return@runTransaction
                val currentSpecies = snap.getString("species").orEmpty()
                val alreadyBitten = snap.getBoolean("bitten") == true
                if (currentSpecies.isBlank() || alreadyBitten) return@runTransaction
                tx.update(
                    plotRef,
                    mapOf(
                        "bitten" to true,
                        "bittenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    roomRef,
                    mapOf(
                        "gardenLastAction" to "$petName bahçeden yedi: $eatenName".take(160),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPlots/$plotId")
            Result.failure(e)
        }
    }

    suspend fun harvestPlot(
        chat: ChatRoom,
        plot: GardenPlot,
        actorName: String
    ): Result<Int> {
        return try {
            requireUserId()
            val species = GardenCatalog.plantById(plot.species)
            val fertilityBonus = (if (plot.soilState == "fertile") 15 else 0) + (if (plot.isFertilized()) 10 else 0)
            val reward = species.harvestReward + fertilityBonus
            val roomRef = db.collection("chats").document(chat.id)
            val plotRef = roomRef.collection("gardenPlots").document(plot.id)
            db.runTransaction { tx ->
                val live = tx.get(roomRef).toObject(ChatRoom::class.java) ?: error("Bahçe bulunamadı")
                val updatedPantry = live.gardenPantry.toMutableMap()
                updatedPantry[species.id] = (updatedPantry[species.id] ?: 0L) + 1L
                tx.update(
                    plotRef,
                    mapOf(
                        "soilState" to "tilled",
                        "species" to "",
                        "stage" to 0L,
                        "hydration" to 0L,
                        "waterCount" to 0L,
                        "lastWateredBy" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                applyProgressInTransaction(
                    tx = tx,
                    roomRef = roomRef,
                    live = live,
                    sparkleDelta = reward.toLong(),
                    xpDelta = 28L,
                    lastAction = "$actorName ${species.name} hasat etti (+$reward parıltı, kilere eklendi)",
                    questId = "harvest_2",
                    unlockBadge = "first_harvest",
                    pantryOverride = updatedPantry
                )
            }.await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/${chat.id}/gardenPlots/${plot.id}")
            Result.failure(e)
        }
    }

    suspend fun placeDecor(
        chat: ChatRoom,
        accessoryId: String,
        posX: Double,
        posY: Double,
        actorName: String,
        zone: String = "garden",
        decorIdOverride: String? = null,
        wallMount: String = "", rotationDeg: Double = 0.0,
        customSpec: String = ""
    ): Result<GardenDecor> {
        return try {
            requireUserId()
            val prop = FarmLifeCatalog.propById(accessoryId)
            val safeZone = if (zone in listOf("garden", "house", "barn")) zone else "garden"
            val decorId = decorIdOverride?.takeIf { it.isNotBlank() }
                ?: "d_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val createMap = mutableMapOf<String, Any>(
                "memberUids" to chat.memberUids,
                "accessoryId" to prop.id,
                "posX" to posX.coerceIn(0.05, 0.95),
                "posY" to posY.coerceIn(0.10, 0.94),
                "placedBy" to actorName.take(80),
                "zone" to safeZone,
                "rotationDeg" to rotationDeg,
                "scale" to 1.0,
                "flipX" to false,
                "layerOrder" to 0L,
                "level" to 1L,
                "variant" to "standard",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (wallMount.isNotEmpty()) createMap["wallMount"] = wallMount
            if (customSpec.isNotBlank()) createMap["customSpec"] = customSpec.take(240)
            if (prop.isTree) {
                createMap["plantedAt"] = FieldValue.serverTimestamp()
            }
            val room = db.collection("chats").document(chat.id)
            val ref = room.collection("gardenDecor").document(decorId)
            val placedMembers = db.runTransaction { tx ->
                val live = tx.get(room)
                check(!tx.get(ref).exists()) { "Eşya zaten var" }
                check(FarmLifeCatalog.levelFromXp(live.getLong("gardenXp") ?: 0L).first >= prop.unlockLevel) { "Seviye yetersiz" }
                val liveMembers = (live.get("memberUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.takeIf { it.isNotEmpty() }
                    ?: chat.memberUids
                createMap["memberUids"] = liveMembers
                val progress = progressUpdates(live, -prop.cost.toLong(), 0L)
                tx.set(ref, createMap)
                tx.update(room, progress + ("gardenLastAction" to "$actorName ${prop.name} yerleştirdi".take(160)))
                liveMembers
            }.await()
            Result.success(GardenDecor(id = decorId, memberUids = placedMembers,
                accessoryId = prop.id, posX = posX.coerceIn(0.05, 0.95),
                posY = posY.coerceIn(0.10, 0.94), placedBy = actorName.take(80), zone = safeZone,
                wallMount = wallMount, rotationDeg = rotationDeg, customSpec = customSpec.take(240)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/gardenDecor")
            Result.failure(e)
        }
    }

    suspend fun updateDecorTransform(
        chatId: String,
        decorId: String,
        posX: Double,
        posY: Double,
        rotationDeg: Double,
        scale: Double,
        flipX: Boolean,
        layerOrder: Long,
        zone: String,
        wallMount: String = "",
        customSpec: String = "",
        accessoryId: String = ""
    ): Result<Unit> {
        return try {
            requireUserId()
            val safeZone = if (zone in listOf("garden", "house", "barn")) zone else "garden"
            val minPosX = if (accessoryId == "wheelbarrow") -0.36 else 0.04
            val updates = mutableMapOf<String, Any>(
                "posX" to posX.coerceIn(minPosX, 0.96),
                "posY" to posY.coerceIn(0.08, 0.96),
                "rotationDeg" to rotationDeg.coerceIn(-180.0, 180.0),
                "scale" to scale.coerceIn(0.5, 2.0),
                "flipX" to flipX,
                "layerOrder" to layerOrder.coerceIn(-5L, 5L),
                "zone" to safeZone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (wallMount.isNotEmpty()) updates["wallMount"] = wallMount
            if (customSpec.isNotEmpty()) updates["customSpec"] = customSpec.take(240)
            else if (customSpec.isEmpty()) updates["customSpec"] = ""
            db.collection("chats").document(chatId)
                .collection("gardenDecor").document(decorId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/gardenDecor/$decorId")
            Result.failure(e)
        }
    }

    suspend fun removeDecor(chatId: String, decorId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("chats").document(chatId)
                .collection("gardenDecor").document(decorId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "chats/$chatId/gardenDecor/$decorId")
            Result.failure(e)
        }
    }

    suspend fun restoreDecorDocument(
        chatId: String,
        memberUids: List<String>,
        decor: GardenDecor
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docId = decor.id.takeIf { it.isNotBlank() } ?: error("Geçersiz eşya kimliği")
            val room = db.collection("chats").document(chatId)
            val ref = room.collection("gardenDecor").document(docId)
            db.runTransaction { tx ->
                val members = (tx.get(room).toObject(ChatRoom::class.java)?.memberUids.orEmpty() + uid).distinct()
                check(!tx.get(ref).exists()) { "Eşya zaten geri yüklenmiş" }
                tx.set(ref, decorDocument(decor, members))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/$chatId/gardenDecor/${decor.id}")
            Result.failure(e)
        }
    }

    /** Discard the carried water; no ground object or room write is needed. */
    suspend fun discardWaterBucket(chat: ChatRoom): Result<Unit> {
        return try {
            val uid = requireUserId()
            val avatar = db.collection("chats").document(chat.id)
                .collection("gardenAvatars").document(uid)
            avatar.update(mapOf("waterBucketCharges" to 0L,
                "activeAction" to "idle", "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch(e: CancellationException) { throw e } catch(e: Exception) { Result.failure(e) }
    }

    /** One room update saves location and cargo, including negative forest coordinates.
     * Does not read or create a missing starter furniture document. */
    suspend fun parkWheelbarrow(chat: ChatRoom, decor: GardenDecor, count: Int): Result<GardenDecor> {
        val data = com.example.data.model.wheelbarrowParkingData(decor, count)
        val fields = data.mapKeys { "forestCutData.${it.key}" }
        return updateRoomExpansionFields(chat.id, fields).map {
            decor.withWheelbarrowParking(data)
        }
    }

    suspend fun persistStarterDecor(
        chat: ChatRoom,
        decor: GardenDecor,
        actorName: String
    ): Result<GardenDecor> {
        return try {
            requireUserId()
            val prop = FarmLifeCatalog.propById(decor.accessoryId)
            val safeZone = if (decor.zone in listOf("garden", "house", "barn")) decor.zone else "garden"
            val docId = decor.id.ifBlank { "std_${decor.accessoryId}" }
            val createMap = mutableMapOf<String, Any>(
                "memberUids" to (chat.memberUids + requireUserId()).distinct().take(50),
                "accessoryId" to prop.id,
                "posX" to decor.posX.coerceIn(0.04, 0.96),
                "posY" to decor.posY.coerceIn(0.08, 0.96),
                "placedBy" to actorName.take(80),
                "zone" to safeZone,
                "rotationDeg" to decor.rotationDeg.coerceIn(-180.0, 180.0),
                "scale" to decor.scale.coerceIn(0.5, 2.0),
                "flipX" to decor.flipX,
                "layerOrder" to decor.layerOrder.coerceIn(-5L, 5L),
                "level" to decor.level.coerceIn(1L, 3L),
                "variant" to decor.variant.ifBlank { "standard" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (decor.wallMount.isNotEmpty()) createMap["wallMount"] = decor.wallMount
            if (decor.customSpec.isNotEmpty()) createMap["customSpec"] = decor.customSpec.take(240)
            if (prop.isTree && decor.plantedAt != null) {
                createMap["plantedAt"] = decor.plantedAt
            }
            val roomRef = db.collection("chats").document(chat.id)
            val ref = roomRef.collection("gardenDecor").document(docId)
            db.runTransaction { tx ->
                val liveRoom = tx.get(roomRef)
                val liveMembers = (liveRoom.get("memberUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.takeIf { it.isNotEmpty() }
                    ?: chat.memberUids
                if (tx.get(ref).exists()) {
                    val changes = createMap.toMutableMap().apply {
                        remove("createdAt"); remove("memberUids"); remove("plantedAt")
                    }
                    tx.update(ref, changes)
                } else {
                    createMap["memberUids"] = liveMembers
                    tx.set(ref, createMap)
                }
            }.await()
            Result.success(decor.copy(id = docId, zone = safeZone))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/${chat.id}/gardenDecor/std_${decor.accessoryId}")
            Result.failure(e)
        }
    }

    suspend fun updateGardenMood(chatId: String, mood: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "gardenMood" to mood,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId")
            Result.failure(e)
        }
    }

    // --- Calls (Firebase-synced signaling & history) ---

    fun observeCallsPage(pageSize: Long = DEFAULT_PAGE_SIZE): Flow<FirestorePage<CallRecord>> = flow {
        val uid = requireUserId()
        val path = "calls"
        emitAll(
            db.collection("calls")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(pageSize)
                .snapshots()
                .map { snap ->
                    FirestorePage(
                        items = snap.toObjects(CallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        lastCursor = snap.documents.lastOrNull(),
                        hasMore = snap.documents.size >= pageSize.toInt()
                    )
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchOlderCalls(
        after: DocumentSnapshot,
        pageSize: Long = DEFAULT_PAGE_SIZE
    ): Result<FirestorePage<CallRecord>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val snap = db.collection("calls")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(after)
                .limit(pageSize)
                .get()
                .await()
            Result.success(
                FirestorePage(
                    items = snap.toObjects(CallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                    lastCursor = snap.documents.lastOrNull(),
                    hasMore = snap.documents.size >= pageSize.toInt()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "calls")
            Result.failure(e)
        }
    }

    fun observeCalls(pageSize: Long = DEFAULT_PAGE_SIZE): Flow<List<CallRecord>> =
        observeCallsPage(pageSize).map { it.items }

    suspend fun startCall(
        chat: ChatRoom,
        callerName: String,
        callType: String,
        quality: String = "hd"
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        return try {
            db.collection("calls").document(callId).set(
                mapOf(
                    "chatId" to chat.id,
                    "chatTitle" to chat.title.take(80),
                    "memberUids" to chat.memberUids,
                    "callerId" to uid,
                    "callerName" to callerName.take(80),
                    "callType" to if (callType == "video") "video" else "voice",
                    "quality" to if (quality == "standard") "standard" else "hd",
                    "status" to "ringing",
                    "durationSec" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(callId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "calls/$callId")
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(callId: String, status: String, durationSec: Int = 0): Result<Unit> {
        return try {
            requireUserId()
            db.collection("calls").document(callId).update(
                mapOf(
                    "status" to status,
                    "durationSec" to durationSec.coerceIn(0, 86400).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "calls/$callId")
            Result.failure(e)
        }
    }

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }
}
