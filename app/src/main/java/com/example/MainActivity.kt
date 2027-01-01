package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.MediaHelper
import com.example.core.NotificationHelper
import com.example.core.signOutUser
import com.example.data.local.AvluLocalDatabase
import com.example.data.local.AvluPreferences
import com.example.data.model.ChatRoom
import com.example.data.model.TesterGardenSeed
import com.example.data.model.UiState
import com.example.data.repository.AvluRepository
import com.example.ui.screens.ActiveCallScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.GardenScreen
import com.example.ui.screens.PhoneProfileSetupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AvluTheme
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.ConversationViewModel
import com.example.viewmodel.GardenViewModel
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val incomingStickerUris = MutableStateFlow<List<Uri>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)
        MediaHelper.ensurePrivateMediaProtection(this)
        handleIncomingStickerIntent(intent)

        val preferences = AvluPreferences(applicationContext)

        setContent {
            val userSettings by preferences.settings.collectAsState(
                initial = com.example.data.local.UserSettings()
            )
            AvluTheme(themeMode = userSettings.themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    AvluRoot(
                        preferences = preferences,
                        themeMode = userSettings.themeMode,
                        incomingStickerUris = incomingStickerUris,
                        onConsumeStickerUris = { incomingStickerUris.value = emptyList() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingStickerIntent(intent)
    }

    private fun handleIncomingStickerIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        val mime = intent.type.orEmpty()
        if (!mime.startsWith("image/webp") && !mime.startsWith("image/png")) return

        val uris = mutableListOf<Uri>()
        if (action == Intent.ACTION_SEND) {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (uri != null) uris.add(uri)
        } else if (action == Intent.ACTION_SEND_MULTIPLE) {
            val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
            }
            if (list != null) uris.addAll(list)
        }
        if (uris.isNotEmpty()) {
            incomingStickerUris.value = uris
        }
    }
}

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    NavTab("Sohbetler", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    NavTab("Bahçe", Icons.Rounded.Spa, Icons.Outlined.Spa),
    NavTab("Aramalar", Icons.Rounded.Call, Icons.Outlined.Call),
    NavTab("Ayarlar", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

// Temporary offline Test Bahçesi auto-open flag. Set to false to require Google Sign-In on launch.
private const val TESTER_MODE_AUTO_OPEN = true

private fun isMhkuntugAccount(email: String, displayName: String): Boolean {
    if (email.trim().equals("mhkuntug@gmail.com", ignoreCase = true)) return true
    val norm = displayName.trim().lowercase().replace(".", "").replace(" ", "")
    return norm.contains("mhküntuğ") || norm.contains("mhkuntug")
}

@Composable
private fun AvluRoot(
    preferences: AvluPreferences,
    themeMode: ThemeMode,
    incomingStickerUris: MutableStateFlow<List<Uri>>,
    onConsumeStickerUris: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var testerModeActive by remember { mutableStateOf(TESTER_MODE_AUTO_OPEN && currentUser == null) }
    DisposableEffect(Unit) {
        var lastUid = Firebase.auth.currentUser?.uid
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val nextUid = auth.currentUser?.uid
            currentUser = auth.currentUser
            if (nextUid != lastUid) {
                lastUid = nextUid
                testerModeActive = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (testerModeActive) {
        val testerGardenVm: GardenViewModel = viewModel(
            key = "garden_tester_sandbox",
            factory = viewModelFactory {
                addInitializer(GardenViewModel::class) {
                    GardenViewModel(
                        chatId = TesterGardenSeed.TESTER_CHAT_ID,
                        repository = null,
                        isTesterMode = true
                    )
                }
            }
        )
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                GardenScreen(
                    viewModel = testerGardenVm,
                    availableChats = emptyList(),
                    onSelectChatId = {},
                    currentUserName = TesterGardenSeed.TESTER_DISPLAY_NAME,
                    appThemeMode = themeMode,
                    showBackButton = false,
                    onBack = {},
                    onExitTesterMode = { testerModeActive = false }
                )
            }
        }
    } else if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val email = currentUser?.email.orEmpty()
        val display = currentUser?.displayName.orEmpty().ifBlank { "Avlu Kullanıcısı" }
        key(uid) {
            AuthenticatedAvluApp(
                currentUserId = uid,
                defaultDisplayName = display,
                defaultEmail = email,
                preferences = preferences,
                incomingStickerUris = incomingStickerUris,
                onConsumeStickerUris = onConsumeStickerUris,
                onEnterTesterMode = { testerModeActive = true }
            )
        }
    }
}

@Composable
private fun AuthenticatedAvluApp(
    currentUserId: String,
    defaultDisplayName: String,
    defaultEmail: String,
    preferences: AvluPreferences,
    incomingStickerUris: MutableStateFlow<List<Uri>>,
    onConsumeStickerUris: () -> Unit,
    onEnterTesterMode: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val repository = remember(currentUserId) { AvluRepository(appContext) }
    val localDb = remember { AvluLocalDatabase.getInstance(appContext) }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_$currentUserId",
        factory = viewModelFactory {
            addInitializer(MainViewModel::class) {
                MainViewModel(appContext, repository, preferences, localDb)
            }
        }
    )

    val profileState by mainViewModel.profileState.collectAsStateWithLifecycle()
    val privateInfo by mainViewModel.privateInfo.collectAsStateWithLifecycle()
    val chatsState by mainViewModel.chatsState.collectAsStateWithLifecycle()
    val hasMoreChats by mainViewModel.hasMoreChats.collectAsStateWithLifecycle()
    val isLoadingMoreChats by mainViewModel.isLoadingMoreChats.collectAsStateWithLifecycle()
    val callsState by mainViewModel.callsState.collectAsStateWithLifecycle()
    val hasMoreCalls by mainViewModel.hasMoreCalls.collectAsStateWithLifecycle()
    val isLoadingMoreCalls by mainViewModel.isLoadingMoreCalls.collectAsStateWithLifecycle()
    val settings by mainViewModel.userSettings.collectAsStateWithLifecycle()
    val savedStickers by mainViewModel.savedStickers.collectAsStateWithLifecycle()
    val activeCall by mainViewModel.activeCall.collectAsStateWithLifecycle()
    val phoneResult by mainViewModel.phoneSearchResult.collectAsStateWithLifecycle()
    val phoneStatus by mainViewModel.phoneSearchStatus.collectAsStateWithLifecycle()
    val isSavingProfile by mainViewModel.isSavingProfile.collectAsStateWithLifecycle()
    val toastMessage by mainViewModel.toastMessage.collectAsStateWithLifecycle()
    val sharedUris by incomingStickerUris.collectAsStateWithLifecycle()

    LaunchedEffect(sharedUris) {
        if (sharedUris.isNotEmpty()) {
            sharedUris.forEach { uri -> mainViewModel.importExternalSticker(uri) }
            onConsumeStickerUris()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearToast()
        }
    }

    // Active sub-screen navigation state
    var selectedTab by remember { mutableIntStateOf(0) }
    var openChatId by remember { mutableStateOf<String?>(null) }
    var openGardenChatId by remember { mutableStateOf<String?>(null) }
    var selectedGardenTabChatId by remember { mutableStateOf<String?>(null) }

    // Gate on profile completion (Phone number registration profile)
    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Success -> {
            if (pState.data == null) {
                PhoneProfileSetupScreen(
                    initialName = defaultDisplayName,
                    initialEmail = defaultEmail,
                    isSaving = isSavingProfile,
                    onSave = { name, phone, bio, colorHex, email ->
                        mainViewModel.saveProfile(name, phone, bio, colorHex, email)
                    }
                )
                return
            }
        }
        is UiState.Error -> {
            // Allow graceful continuation into setup if transient read error occurred
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val currentUserName = profile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName
    val chats: List<ChatRoom> = (chatsState as? UiState.Success)?.data.orEmpty()

    var starterChatAttempted by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(profile?.userId, chatsState) {
        val loadedProfile = profile
        if (
            loadedProfile != null &&
            !starterChatAttempted &&
            chatsState is UiState.Success &&
            chats.isEmpty()
        ) {
            starterChatAttempted = true
            mainViewModel.ensureStarterCourtyard(loadedProfile.displayName.ifBlank { defaultDisplayName })
        }
    }

    // Full-screen Active Call Overlay
    activeCall?.let { call ->
        ActiveCallScreen(
            call = call,
            onAccept = { mainViewModel.acceptActiveCall() },
            onHangUp = { dur, declined -> mainViewModel.endActiveCall(dur, declined) }
        )
        return
    }

    // Full-screen Conversation Route
    openChatId?.let { chatId ->
        val convVm: ConversationViewModel = viewModel(
            key = "conv_${currentUserId}_$chatId",
            factory = viewModelFactory {
                addInitializer(ConversationViewModel::class) {
                    ConversationViewModel(appContext, chatId, repository, localDb)
                }
            }
        )
        ConversationScreen(
            viewModel = convVm,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            appThemeMode = settings.themeMode,
            defaultHighQuality = settings.defaultHighQualityMedia,
            onBack = { openChatId = null },
            onOpenGarden = { room ->
                openGardenChatId = room.id
                openChatId = null
            },
            onStartCall = { room, type -> mainViewModel.startCall(room, currentUserName, type) }
        )
        return
    }

    // Full-screen Garden Route opened directly from a chat
    openGardenChatId?.let { chatId ->
        val gardenVm: GardenViewModel = viewModel(
            key = "garden_sub_${currentUserId}_$chatId",
            factory = viewModelFactory {
                addInitializer(GardenViewModel::class) {
                    GardenViewModel(chatId, repository)
                }
            }
        )
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                GardenScreen(
                    viewModel = gardenVm,
                    availableChats = chats,
                    onSelectChatId = { openGardenChatId = it },
                    currentUserName = currentUserName,
                    appThemeMode = settings.themeMode,
                    showBackButton = true,
                    onBack = { openGardenChatId = null },
                    onEnterTesterMode = if (isMhkuntugAccount(defaultEmail, currentUserName)) onEnterTesterMode else null
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        mainTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        mainTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Crossfade(targetState = selectedTab, label = "tabCrossfade") { tab ->
                        when (tab) {
                            0 -> ChatsListScreen(
                                chatsState = chatsState,
                                currentUserName = currentUserName,
                                phoneSearchResult = phoneResult,
                                phoneSearchStatus = phoneStatus,
                                onSearchPhone = { mainViewModel.searchPhone(it) },
                                onClearPhoneSearch = { mainViewModel.clearPhoneSearch() },
                                onOpenChat = { room -> openChatId = room.id },
                                onOpenGarden = { room -> openGardenChatId = room.id },
                                onCreateChat = { title, kind, peerUids, colorHex ->
                                    mainViewModel.createChat(title, kind, peerUids, colorHex, currentUserName) { newId ->
                                        openChatId = newId
                                    }
                                },
                                onResetChat = { room -> mainViewModel.resetChat(room, currentUserName) },
                                onDeleteChat = { room ->
                                    mainViewModel.deleteChat(room) { deletedId ->
                                        if (openChatId == deletedId) openChatId = null
                                        if (openGardenChatId == deletedId) openGardenChatId = null
                                        if (selectedGardenTabChatId == deletedId) selectedGardenTabChatId = null
                                    }
                                },
                                onResetAllChats = { rooms -> mainViewModel.resetAllChats(rooms, currentUserName) },
                                hasMoreChats = hasMoreChats,
                                isLoadingMoreChats = isLoadingMoreChats,
                                onLoadMoreChats = { mainViewModel.loadMoreChats() }
                            )
                            1 -> {
                                val targetChatId = selectedGardenTabChatId?.takeIf { id ->
                                    chats.any { it.id == id }
                                } ?: chats.firstOrNull()?.id
                                if (targetChatId == null) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Önce bir sohbet oluşturarak ortak bahçeni aç 🌱",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                } else {
                                    val gardenVm: GardenViewModel = viewModel(
                                        key = "garden_tab_${currentUserId}_$targetChatId",
                                        factory = viewModelFactory {
                                            addInitializer(GardenViewModel::class) {
                                                GardenViewModel(targetChatId, repository)
                                            }
                                        }
                                    )
                                    GardenScreen(
                                        viewModel = gardenVm,
                                        availableChats = chats,
                                        onSelectChatId = { selectedGardenTabChatId = it },
                                        currentUserName = currentUserName,
                                        appThemeMode = settings.themeMode,
                                        showBackButton = false,
                                        onBack = {},
                                        onEnterTesterMode = if (isMhkuntugAccount(defaultEmail, currentUserName)) onEnterTesterMode else null
                                    )
                                }
                            }
                            2 -> CallsScreen(
                                callsState = callsState,
                                chats = chats,
                                onStartCall = { room, type -> mainViewModel.startCall(room, currentUserName, type) },
                                hasMoreCalls = hasMoreCalls,
                                isLoadingMoreCalls = isLoadingMoreCalls,
                                onLoadMoreCalls = { mainViewModel.loadMoreCalls() }
                            )
                            3 -> SettingsScreen(
                                profile = profile,
                                privateInfo = privateInfo,
                                settings = settings,
                                savedStickersCount = savedStickers.size,
                                onSetThemeMode = { mode: ThemeMode -> mainViewModel.setThemeMode(mode) },
                                onUpdateSound = { ch, tone -> mainViewModel.updateSound(ch, tone) },
                                onUpdateVibration = { ch, vib -> mainViewModel.updateVibration(ch, vib) },
                                onSetCustomPulseMs = { mainViewModel.setCustomPulseMs(it) },
                                onSetNotificationsEnabled = { mainViewModel.setNotificationsEnabled(it) },
                                onSetQuietHours = { mainViewModel.setQuietHoursEnabled(it) },
                                onSetDefaultHighQuality = { mainViewModel.setDefaultHighQualityMedia(it) },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
