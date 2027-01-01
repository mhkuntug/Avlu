package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.MediaHelper
import com.example.core.MediaQuality
import com.example.core.VoiceNotePlayer
import com.example.core.VoiceNoteRecorder
import com.example.data.model.BuiltInStickers
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.UiState
import com.example.ui.theme.BubbleStyle
import com.example.ui.theme.ChatPattern
import com.example.ui.theme.SharedChatThemes
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.ConversationViewModel
import kotlinx.coroutines.delay

@Composable
fun ConversationScreen(
    viewModel: ConversationViewModel,
    currentUserId: String,
    currentUserName: String,
    appThemeMode: ThemeMode,
    defaultHighQuality: Boolean,
    onBack: () -> Unit,
    onOpenGarden: (ChatRoom) -> Unit,
    onStartCall: (ChatRoom, String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val hasMoreMessages by viewModel.hasMoreMessages.collectAsStateWithLifecycle()
    val isLoadingMoreMessages by viewModel.isLoadingMoreMessages.collectAsStateWithLifecycle()
    val savedStickers by viewModel.savedStickers.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    val chat = (chatState as? UiState.Success)?.data
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    val isDark = when (appThemeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = SharedChatThemes.byId(chat?.themeId ?: "sage")
    val bgTop = if (isDark) palette.darkBgTop else palette.lightBgTop
    val bgBottom = if (isDark) palette.darkBgBottom else palette.lightBgBottom
    val accent = if (isDark) palette.darkAccent else palette.lightAccent
    val headerContentColor = if (isDark) Color(0xFFF3F6F2) else Color(0xFF1C231E)
    val headerMutedColor = headerContentColor.copy(alpha = 0.72f)

    var inputText by remember { mutableStateOf("") }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showEncryptionSheet by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var showResetChatConfirm by remember { mutableStateOf(false) }
    var showDeleteChatConfirm by remember { mutableStateOf(false) }
    var showStickerTray by remember { mutableStateOf(false) }
    var pendingStickerToSave by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var previewMedia by remember { mutableStateOf<Triple<ChatMessage, Bitmap, String>?>(null) }
    var pendingLegacySaveBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var replyText by remember { mutableStateOf("") }
    var reactionTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var deleteTarget by remember { mutableStateOf<ChatMessage?>(null) }

    // Pending photo/video for quality selection
    var pendingMedia by remember { mutableStateOf<Pair<Uri, Boolean>?>(null) } // uri, isVideo
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Voice recorder & player
    val recorder = remember { VoiceNoteRecorder(context) }
    val player = remember { VoiceNotePlayer(context) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSec by remember { mutableIntStateOf(0) }
    var recordAmp by remember { mutableFloatStateOf(0.2f) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var playSpeed by remember { mutableFloatStateOf(1f) }
    var playProgress by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        onDispose {
            recorder.cancelRecording()
            player.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSec = 0
            while (isRecording) {
                recordAmp = recorder.currentAmplitude()
                delay(200)
                if (System.currentTimeMillis() % 1000 < 220) recordingSec++
            }
        }
    }

    LaunchedEffect(playingMessageId) {
        while (playingMessageId != null) {
            playProgress = player.progressFraction()
            delay(150)
        }
        playProgress = 0f
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            pendingMedia = Pair(uri, mime.startsWith("video/"))
        }
    }

    val stickerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && chat != null) {
            viewModel.importAndSendSticker(chat, currentUserName, uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            pendingMedia = Pair(uri, false)
        }
        pendingCameraUri = null
    }

    val launchCamera = {
        try {
            val uri = MediaHelper.createCameraPhotoUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            pendingCameraUri = null
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isRecording = recorder.startRecording()
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val bmp = pendingLegacySaveBitmap
        pendingLegacySaveBitmap = null
        if (uri != null && bmp != null) {
            viewModel.saveMediaToUri(bmp, uri)
        }
    }

    val requestSaveBitmapToGallery: (Bitmap, String) -> Unit = { bitmap, prefix ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            viewModel.saveMediaToGallery(bitmap, prefix)
        } else {
            pendingLegacySaveBitmap = bitmap
            createDocumentLauncher.launch("${prefix}_${System.currentTimeMillis()}.jpg")
        }
    }

    val listState = rememberLazyListState()
    val latestMessageId = messages.lastOrNull()?.id
    LaunchedEffect(latestMessageId) {
        if (messages.isNotEmpty()) {
            val offset = if (hasMoreMessages) 1 else 0
            listState.animateScrollToItem(messages.lastIndex + offset)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
    ) {
        // Subtle Shared Chat Pattern Canvas
        ChatBackgroundPatternCanvas(
            patternId = chat?.pattern ?: "arches",
            tint = accent.copy(alpha = if (isDark) 0.11f else 0.09f),
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Top Bar
            Surface(
                color = bgTop.copy(alpha = 0.94f),
                contentColor = headerContentColor,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri",
                            tint = headerContentColor
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showEncryptionSheet = true }
                    ) {
                        Text(
                            text = chat?.title ?: "Sohbet",
                            style = MaterialTheme.typography.titleMedium,
                            color = headerContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Şifreli · ${palette.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = headerMutedColor
                            )
                        }
                    }
                    IconButton(
                        onClick = { chat?.let { onOpenGarden(it) } },
                        modifier = Modifier.testTag("chat_open_garden_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Spa,
                            contentDescription = "Ortak bahçeye git",
                            tint = accent
                        )
                    }
                    IconButton(
                        onClick = { chat?.let { onStartCall(it, "voice") } },
                        modifier = Modifier.testTag("chat_voice_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Sesli arama",
                            tint = headerContentColor
                        )
                    }
                    IconButton(
                        onClick = { chat?.let { onStartCall(it, "video") } },
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Görüntülü arama",
                            tint = headerContentColor
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showTopMenu = true },
                            modifier = Modifier.testTag("chat_more_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Sohbet menüsü",
                                tint = headerContentColor
                            )
                        }
                        DropdownMenu(
                            expanded = showTopMenu,
                            onDismissRequest = { showTopMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Ortak Tema") },
                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                onClick = {
                                    showTopMenu = false
                                    showThemeSheet = true
                                },
                                modifier = Modifier.testTag("chat_theme_button")
                            )
                            DropdownMenuItem(
                                text = { Text("Şifreleme Bilgisi") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                onClick = {
                                    showTopMenu = false
                                    showEncryptionSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Sohbeti Sıfırla") },
                                leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
                                onClick = {
                                    showTopMenu = false
                                    showResetChatConfirm = true
                                },
                                modifier = Modifier.testTag("conv_reset_chat_menu_item")
                            )
                            DropdownMenuItem(
                                text = { Text("Sohbeti Sil", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showTopMenu = false
                                    showDeleteChatConfirm = true
                                },
                                modifier = Modifier.testTag("conv_delete_chat_menu_item")
                            )
                        }
                    }
                }
            }

            // Feedback Banner
            AnimatedVisibility(visible = feedback != null) {
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = feedback.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = { viewModel.clearFeedback() }) {
                            Text("Tamam")
                        }
                    }
                }
            }

            // Messages list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasMoreMessages) {
                    item(key = "load_more_messages") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoadingMoreMessages) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            } else {
                                TextButton(
                                    onClick = { viewModel.loadOlderMessages() },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("load_more_messages_button")
                                ) {
                                    Text("Daha fazla yükle")
                                }
                            }
                        }
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    val decrypted = remember(msg.id, msg.ciphertext, msg.iv, chat?.encryptionKeyHint) {
                        viewModel.decryptMessagePayload(msg, chat?.encryptionKeyHint.orEmpty())
                    }
                    MessageItemRow(
                        message = msg,
                        decryptedPayload = decrypted,
                        isMine = isMine,
                        palette = palette,
                        isDark = isDark,
                        bubbleStyle = chat?.bubbleStyle ?: BubbleStyle.SOFT.id,
                        cornerRadius = (chat?.cornerRadius ?: 20L).toFloat().coerceIn(10f, 28f),
                        isPlaying = playingMessageId == msg.id,
                        playProgress = if (playingMessageId == msg.id) playProgress else 0f,
                        playSpeed = playSpeed,
                        onTogglePlayVoice = {
                            if (playingMessageId == msg.id) {
                                player.stop()
                                playingMessageId = null
                            } else {
                                playingMessageId = msg.id
                                player.playBase64(msg.id, decrypted, playSpeed) {
                                    playingMessageId = null
                                }
                            }
                        },
                        onCycleSpeed = {
                            val next = when {
                                playSpeed < 1.2f -> 1.5f
                                playSpeed < 1.8f -> 2f
                                else -> 1f
                            }
                            playSpeed = next
                            player.updateSpeed(next)
                        },
                        onStickerTap = {
                            pendingStickerToSave = Triple(msg.stickerId, msg.caption, decrypted)
                        },
                        onMediaTap = { bmp ->
                            previewMedia = Triple(msg, bmp, msg.caption)
                        },
                        onOpenGarden = { chat?.let(onOpenGarden) },
                        onLongPress = { reactionTarget = msg }
                    )
                }
            }

            // Reply bar
            AnimatedVisibility(visible = replyText.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Yanıtlanan: $replyText",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { replyText = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Yanıtı iptal et", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Quick Garden invite pill row
            if (!showStickerTray && !isRecording) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .clickable {
                                chat?.let { viewModel.sendGardenInvite(it, currentUserName) }
                            }
                            .testTag("send_garden_invite_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Spa, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bahçeye Davet Et", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }
            }

            // Bottom Composer
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column {
                    if (isRecording) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                recorder.cancelRecording()
                                isRecording = false
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Kaydı sil", tint = MaterialTheme.colorScheme.error)
                            }
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent)
                            Spacer(modifier = Modifier.width(8.dp))
                            LinearProgressIndicator(
                                progress = { recordAmp },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = accent
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "%d:%02d".format(recordingSec / 60, recordingSec % 60),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    val result = recorder.stopAndEncode()
                                    isRecording = false
                                    if (result != null && chat != null) {
                                        viewModel.sendVoiceNote(chat, currentUserName, result.first, result.second)
                                    }
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(accent)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Sesli mesaj gönder", tint = Color.White)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { showStickerTray = !showStickerTray },
                                modifier = Modifier.testTag("toggle_sticker_tray_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEmotions,
                                    contentDescription = "Çıkartmalar",
                                    tint = if (showStickerTray) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = { Text("Mesaj yaz...") },
                                maxLines = 4,
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accent,
                                    cursorColor = accent
                                ),
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (inputText.isBlank()) {
                                            IconButton(
                                                onClick = {
                                                    mediaPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                                    )
                                                },
                                                modifier = Modifier.testTag("pick_media_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Image,
                                                    contentDescription = "Fotoğraf veya video seç",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context, Manifest.permission.CAMERA
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    launchCamera()
                                                } else {
                                                    cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                                }
                                            },
                                            modifier = Modifier.testTag("open_camera_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoCamera,
                                                contentDescription = "Kamera ile fotoğraf çek",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("message_input")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            if (inputText.isBlank()) {
                                IconButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            isRecording = recorder.startRecording()
                                        } else {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f))
                                        .testTag("record_voice_button")
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = "Sesli mesaj kaydet", tint = accent)
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        chat?.let {
                                            viewModel.sendText(it, currentUserName, inputText, replyText)
                                            inputText = ""
                                            replyText = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(accent)
                                        .testTag("send_message_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gönder", tint = Color.White)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showStickerTray) {
                        StickerTrayPanel(
                            savedStickers = savedStickers,
                            onSendBuiltIn = { stk ->
                                chat?.let { viewModel.sendBuiltInSticker(it, currentUserName, stk) }
                            },
                            onSendSaved = { saved ->
                                chat?.let { viewModel.sendSavedSticker(it, currentUserName, saved) }
                            },
                            onImportWhatsAppSticker = {
                                stickerPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onDeleteSaved = { /* handled in settings or saved tray */ }
                        )
                    }
                }
            }
        }
    }

    if (showThemeSheet && chat != null) {
        SharedThemeCustomizerSheet(
            chat = chat,
            appThemeMode = appThemeMode,
            onApply = { themeId, themeLabel, bubbleStyle, pattern, cornerRadius ->
                viewModel.updateSharedTheme(chat, themeId, themeLabel, bubbleStyle, pattern, cornerRadius, currentUserName)
            },
            onDismiss = { showThemeSheet = false }
        )
    }

    if (showEncryptionSheet && chat != null) {
        EncryptionInfoSheet(chat = chat, onDismiss = { showEncryptionSheet = false })
    }

    pendingStickerToSave?.let { (stkId, label, data) ->
        StickerSaveSheet(
            label = label,
            stickerId = stkId,
            base64Data = data,
            onSave = {
                viewModel.saveReceivedSticker(
                    stickerId = stkId,
                    label = label,
                    b64Data = data,
                    isBuiltIn = BuiltInStickers.byId(stkId) != null
                )
            },
            onDismiss = { pendingStickerToSave = null }
        )
    }

    pendingMedia?.let { (uri, isVideo) ->
        MediaQualityDialog(
            isVideo = isVideo,
            defaultHigh = defaultHighQuality,
            onSend = { quality, caption ->
                chat?.let {
                    if (isVideo) viewModel.sendVideo(it, currentUserName, uri, quality, caption)
                    else viewModel.sendImage(it, currentUserName, uri, quality, caption)
                }
                pendingMedia = null
            },
            onDismiss = {
                MediaHelper.deleteTempCameraUriIfOwned(context, uri)
                pendingMedia = null
            }
        )
    }

    previewMedia?.let { (msg, bmp, caption) ->
        AlertDialog(
            onDismissRequest = { previewMedia = null },
            title = { Text(if (msg.type == "video") "Video Önizleme" else "Fotoğraf Önizleme") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = caption.ifBlank { "Sohbet medyası" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.08f))
                    )
                    if (caption.isNotBlank()) {
                        Text(caption, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        text = "Bu medya yalnızca Avlu içinde saklanır; \"Galeriye Kaydet\" seçeneğine basmadığınız sürece dosyalarda veya galeride görünmez.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        requestSaveBitmapToGallery(bmp, if (msg.type == "video") "avlu_video_kapak" else "avlu_foto")
                        previewMedia = null
                    },
                    modifier = Modifier.testTag("save_media_to_gallery_btn")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Galeriye Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewMedia = null }) { Text("Kapat") }
            }
        )
    }

    if (showResetChatConfirm && chat != null) {
        AlertDialog(
            onDismissRequest = { showResetChatConfirm = false },
            title = { Text("Sohbeti Sıfırla") },
            text = {
                Text("\"${chat.title}\" sohbetindeki tüm mesajlar kalıcı olarak silinecek. Ortak bahçe ve tema ayarları korunacaktır.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetChat(chat, currentUserName)
                        showResetChatConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("conv_confirm_reset_chat_btn")
                ) {
                    Text("Sıfırla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetChatConfirm = false }) { Text("Vazgeç") }
            }
        )
    }

    if (showDeleteChatConfirm && chat != null) {
        AlertDialog(
            onDismissRequest = { showDeleteChatConfirm = false },
            title = { Text("Sohbeti Sil") },
            text = {
                Text("\"${chat.title}\" sohbeti ve mesajlar kalıcı olarak silinecek. Bu işlem geri alınamaz.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteChat(chat) {
                            showDeleteChatConfirm = false
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("conv_confirm_delete_chat_btn")
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteChatConfirm = false }) { Text("Vazgeç") }
            }
        )
    }

    reactionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { reactionTarget = null },
            title = { Text("Mesaj Seçenekleri") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("❤️", "🌿", "😊", "💧", "✨").forEach { emoji ->
                            Text(
                                text = emoji,
                                fontSize = 26.sp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        chat?.let { viewModel.toggleReaction(it.id, target, emoji) }
                                        reactionTarget = null
                                    }
                                    .padding(8.dp)
                            )
                        }
                    }
                    if (target.type == "image" || target.type == "video") {
                        val decodedForSave = remember(target.id, target.ciphertext, target.iv) {
                            val dec = viewModel.decryptMessagePayload(target, chat?.encryptionKeyHint.orEmpty())
                            if (dec.length > 40) MediaHelper.decodeBitmapFromBase64(dec) else null
                        }
                        if (decodedForSave != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        requestSaveBitmapToGallery(
                                            decodedForSave,
                                            if (target.type == "video") "avlu_video_kapak" else "avlu_foto"
                                        )
                                        reactionTarget = null
                                    }
                                    .testTag("message_save_to_gallery_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SaveAlt,
                                        contentDescription = "Galeriye Kaydet",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Galeriye Kaydet",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                deleteTarget = target
                                reactionTarget = null
                            }
                            .testTag("message_delete_for_everyone_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Herkesten Sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Herkesten Sil",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    replyText = target.caption.ifBlank { if (target.type == "text") "Mesaj" else target.type }
                    reactionTarget = null
                }) {
                    Text("Yanıtla")
                }
            },
            dismissButton = {
                TextButton(onClick = { reactionTarget = null }) {
                    Text("Kapat")
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Mesajı Herkesten Sil") },
            text = {
                Text("Bu mesaj sohbetten kalıcı olarak silinecek ve hiçbir katılımcıda görünmeyecek.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        chat?.let { viewModel.deleteMessageForEveryone(it, target, messages) }
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("confirm_delete_for_everyone_btn")
                ) {
                    Text("Herkesten Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun MediaQualityDialog(
    isVideo: Boolean,
    defaultHigh: Boolean,
    onSend: (MediaQuality, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedQuality by remember {
        mutableStateOf(if (defaultHigh) MediaQuality.HIGH else MediaQuality.STANDARD)
    }
    var caption by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isVideo) "Video Kalitesi Seç" else "Fotoğraf Kalitesi Seç") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MediaQuality.entries.forEach { q ->
                    Surface(
                        color = if (selectedQuality == q) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedQuality = q }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(q.label, style = MaterialTheme.typography.titleSmall)
                            Text(q.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(180) },
                    label = { Text("Açıklama (isteğe bağlı)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Medya galeride veya dosyalarda görünmez; yalnızca sohbet içinde şifreli saklanır.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSend(selectedQuality, caption) }) {
                Text("Şifreli Gönder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
private fun MessageItemRow(
    message: ChatMessage,
    decryptedPayload: String,
    isMine: Boolean,
    palette: com.example.ui.theme.ChatThemePalette,
    isDark: Boolean,
    bubbleStyle: String,
    cornerRadius: Float,
    isPlaying: Boolean,
    playProgress: Float,
    playSpeed: Float,
    onTogglePlayVoice: () -> Unit,
    onCycleSpeed: () -> Unit,
    onStickerTap: () -> Unit,
    onMediaTap: (Bitmap) -> Unit,
    onOpenGarden: () -> Unit,
    onLongPress: () -> Unit
) {
    if (message.type == "system") {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = decryptedPayload,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        return
    }

    val bubbleBg = if (isMine) {
        if (isDark) palette.darkOutgoing else palette.lightOutgoing
    } else {
        if (isDark) palette.darkIncoming else palette.lightIncoming
    }
    val bubbleTxt = if (isMine) {
        if (isDark) palette.darkOutgoingText else palette.lightOutgoingText
    } else {
        if (isDark) palette.darkIncomingText else palette.lightIncomingText
    }
    val shape = RoundedCornerShape(cornerRadius.dp)
    val isOutlined = bubbleStyle == BubbleStyle.OUTLINED.id

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        if (message.type == "sticker") {
            val builtIn = BuiltInStickers.byId(message.stickerId)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .combinedClickable(onClick = onStickerTap, onLongClick = onLongPress)
            ) {
                if (builtIn != null) {
                    BuiltInStickerVisual(sticker = builtIn, modifier = Modifier.size(136.dp))
                } else {
                    val bmp = remember(decryptedPayload) {
                        if (decryptedPayload.length > 40) MediaHelper.decodeBitmapFromBase64(decryptedPayload) else null
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = message.caption.ifBlank { "Çıkartma" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(136.dp)
                        )
                    } else {
                        Text(text = "🌟", fontSize = 56.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }
            Text(
                text = "Kaydetmek için dokun",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        } else if (message.type == "garden_invite") {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .combinedClickable(onClick = onOpenGarden, onLongClick = onLongPress)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ortak Bahçe Daveti", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(decryptedPayload, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenGarden,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bahçeye Gir 🌱")
                    }
                }
            }
        } else {
            Surface(
                color = if (isOutlined) Color.Transparent else bubbleBg,
                shape = shape,
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .then(
                        if (isOutlined) Modifier.border(1.5.dp, bubbleBg, shape) else Modifier
                    )
                    .clip(shape)
                    .combinedClickable(onClick = {}, onLongClick = onLongPress)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    if (message.replyToText.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = message.replyToText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOutlined) bubbleBg else bubbleTxt.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    when (message.type) {
                        "image", "video" -> {
                            val bmp = remember(decryptedPayload) {
                                if (decryptedPayload.length > 40) MediaHelper.decodeBitmapFromBase64(decryptedPayload) else null
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black.copy(alpha = 0.1f))
                                    .combinedClickable(
                                        onClick = { bmp?.let(onMediaTap) },
                                        onLongClick = onLongPress
                                    )
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = message.caption.ifBlank { "Medya (önizlemek için dokun)" },
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Surface(
                                    color = Color.Black.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(50.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = if (message.quality == "high") "Yüksek Kalite" else "Standart",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (message.type == "video") {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Video",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .align(Alignment.Center)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.5f))
                                            .padding(6.dp)
                                    )
                                }
                            }
                            if (message.caption.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = message.caption,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isOutlined) MaterialTheme.colorScheme.onSurface else bubbleTxt
                                )
                            }
                        }

                        "voice" -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = onTogglePlayVoice,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f))
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Durdur" else "Oynat",
                                        tint = if (isOutlined) bubbleBg else bubbleTxt
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    LinearProgressIndicator(
                                        progress = { if (isPlaying) playProgress else 0.15f },
                                        color = if (isOutlined) bubbleBg else bubbleTxt,
                                        trackColor = (if (isOutlined) bubbleBg else bubbleTxt).copy(alpha = 0.25f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${message.durationSec} sn sesli mesaj",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = (if (isOutlined) MaterialTheme.colorScheme.onSurface else bubbleTxt).copy(alpha = 0.8f)
                                    )
                                }
                                FilterChip(
                                    selected = isPlaying,
                                    onClick = onCycleSpeed,
                                    label = { Text("${playSpeed}x", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        else -> {
                            Text(
                                text = decryptedPayload,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isOutlined) MaterialTheme.colorScheme.onSurface else bubbleTxt
                            )
                        }
                    }
                }
            }
        }

        if (message.reactions.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp)
            ) {
                Text(
                    text = message.reactions.values.distinct().joinToString(" "),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatBackgroundPatternCanvas(
    patternId: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    if (patternId == ChatPattern.NONE.id) return
    Canvas(modifier = modifier) {
        val step = 76.dp.toPx()
        var y = 30f
        while (y < size.height) {
            var x = 26f
            while (x < size.width) {
                when (patternId) {
                    ChatPattern.DOTS.id -> drawCircle(color = tint, radius = 3.5.dp.toPx(), center = Offset(x, y))
                    ChatPattern.ARCHES.id -> {
                        val path = Path().apply {
                            moveTo(x - 12f, y + 12f)
                            lineTo(x - 12f, y)
                            quadraticTo(x, y - 16f, x + 12f, y)
                            lineTo(x + 12f, y + 12f)
                        }
                        drawPath(path, color = tint, style = Stroke(width = 2.dp.toPx()))
                    }
                    ChatPattern.LEAVES.id -> {
                        val path = Path().apply {
                            moveTo(x, y + 12f)
                            quadraticTo(x - 12f, y, x, y - 12f)
                            quadraticTo(x + 12f, y, x, y + 12f)
                        }
                        drawPath(path, color = tint, style = Stroke(width = 1.8.dp.toPx()))
                    }
                }
                x += step
            }
            y += step
        }
    }
}
