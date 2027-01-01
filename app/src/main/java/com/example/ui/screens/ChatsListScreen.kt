package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.PhoneIndexEntry
import com.example.data.model.UiState
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SharedChatThemes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatsListScreen(
    chatsState: UiState<List<ChatRoom>>,
    currentUserName: String,
    phoneSearchResult: PhoneIndexEntry?,
    phoneSearchStatus: String?,
    onSearchPhone: (String) -> Unit,
    onClearPhoneSearch: () -> Unit,
    onOpenChat: (ChatRoom) -> Unit,
    onOpenGarden: (ChatRoom) -> Unit,
    onCreateChat: (title: String, kind: String, peerUids: List<String>, colorHex: String) -> Unit,
    onResetChat: (ChatRoom) -> Unit = {},
    onDeleteChat: (ChatRoom) -> Unit = {},
    onResetAllChats: (List<ChatRoom>) -> Unit = {},
    hasMoreChats: Boolean = false,
    isLoadingMoreChats: Boolean = false,
    onLoadMoreChats: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var showNewDialog by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var resetTarget by remember { mutableStateOf<ChatRoom?>(null) }
    var deleteTarget by remember { mutableStateOf<ChatRoom?>(null) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    val allChats = (chatsState as? UiState.Success)?.data.orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Avlu",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Uçtan uca şifreli sohbetler",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        IconButton(
                            onClick = { showNewDialog = true },
                            modifier = Modifier.testTag("new_chat_header_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonSearch,
                                contentDescription = "Telefon numarasıyla kişi bul",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    if (allChats.isNotEmpty()) {
                        Box {
                            IconButton(
                                onClick = { showHeaderMenu = true },
                                modifier = Modifier.testTag("chats_header_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Sohbet seçenekleri",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            DropdownMenu(
                                expanded = showHeaderMenu,
                                onDismissRequest = { showHeaderMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Tüm Sohbetleri Sıfırla") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                                    },
                                    onClick = {
                                        showHeaderMenu = false
                                        showResetAllConfirm = true
                                    },
                                    modifier = Modifier.testTag("reset_all_chats_menu_item")
                                )
                            }
                        }
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Sohbet veya grup ara") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("chats_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (chatsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chatsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    val filtered = remember(chatsState.data, searchQuery) {
                        if (searchQuery.isBlank()) chatsState.data
                        else chatsState.data.filter {
                            it.title.contains(searchQuery, ignoreCase = true) ||
                                it.lastMessagePreview.contains(searchQuery, ignoreCase = true)
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.Spa,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Henüz sohbet yok",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Telefon numarasıyla arkadaşını ekle ya da yeni bir grup sohbeti kur.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { chat ->
                                ChatRowCard(
                                    chat = chat,
                                    onClick = { onOpenChat(chat) },
                                    onGardenClick = { onOpenGarden(chat) },
                                    onResetClick = { resetTarget = chat },
                                    onDeleteClick = { deleteTarget = chat }
                                )
                            }
                            if (hasMoreChats && searchQuery.isBlank()) {
                                item(key = "load_more_chats") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isLoadingMoreChats) {
                                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                        } else {
                                            TextButton(
                                                onClick = onLoadMoreChats,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("load_more_chats_button")
                                            ) {
                                                Text("Daha fazla yükle")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showNewDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 16.dp)
                .testTag("new_chat_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Yeni sohbet veya grup oluştur"
            )
        }
    }

    if (showNewDialog) {
        NewChatDialog(
            currentUserName = currentUserName,
            phoneSearchResult = phoneSearchResult,
            phoneSearchStatus = phoneSearchStatus,
            onSearchPhone = onSearchPhone,
            onDismiss = {
                onClearPhoneSearch()
                showNewDialog = false
            },
            onCreate = { title, kind, peerUids, colorHex ->
                onCreateChat(title, kind, peerUids, colorHex)
                onClearPhoneSearch()
                showNewDialog = false
            }
        )
    }
    if (showResetAllConfirm) {
        AlertDialog(
            onDismissRequest = { showResetAllConfirm = false },
            title = { Text("Tüm Sohbetleri Sıfırla") },
            text = {
                Text("Tüm sohbetlerdeki mesajlar ve geçici sohbet medyaları kalıcı olarak silinecek. Sohbet odaları, temalar ve ortak bahçeler korunacaktır.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllChats(allChats)
                        showResetAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_reset_all_chats_btn")
                ) {
                    Text("Tümünü Sıfırla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllConfirm = false }) { Text("İptal") }
            }
        )
    }

    resetTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { resetTarget = null },
            title = { Text("Sohbeti Sıfırla") },
            text = {
                Text("\"${target.title}\" sohbetindeki tüm mesajlar kalıcı olarak silinecek. Ortak bahçe ve tema ayarları korunacaktır.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetChat(target)
                        resetTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_reset_chat_btn")
                ) {
                    Text("Sıfırla")
                }
            },
            dismissButton = {
                TextButton(onClick = { resetTarget = null }) { Text("Vazgeç") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Sohbeti Sil") },
            text = {
                Text("\"${target.title}\" sohbeti ve ilişkili mesajlar kalıcı olarak silinecek. Bu işlem geri alınamaz.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteChat(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_chat_btn")
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
private fun ChatRowCard(
    chat: ChatRoom,
    onClick: () -> Unit,
    onGardenClick: () -> Unit,
    onResetClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val palette = SharedChatThemes.byId(chat.themeId)
    val avatarColor = parseColorSafe(chat.avatarColorHex, SagePrimary)
    val timeText = remember(chat.updatedAt) {
        chat.updatedAt?.toDate()?.let { formatChatTime(it) } ?: "Şimdi"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("chat_card_${chat.id}"),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (chat.kind == "group") {
                        Icon(
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Text(
                            text = chat.title.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                }
                // Shared theme color dot indicator
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(palette.lightAccent)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chat.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = chat.lastMessagePreview.ifEmpty { "Uçtan uca şifreli sohbet" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tema: ${palette.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "· ✨ ${chat.gardenSparkles}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            IconButton(
                onClick = onGardenClick,
                modifier = Modifier.testTag("chat_garden_shortcut_${chat.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = "Ortak bahçeyi aç",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("chat_menu_${chat.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Sohbeti sıfırla veya sil",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Sohbeti Sıfırla") },
                        leadingIcon = {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onResetClick()
                        },
                        modifier = Modifier.testTag("chat_reset_option_${chat.id}")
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
                            menuExpanded = false
                            onDeleteClick()
                        },
                        modifier = Modifier.testTag("chat_delete_option_${chat.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun NewChatDialog(
    currentUserName: String,
    phoneSearchResult: PhoneIndexEntry?,
    phoneSearchStatus: String?,
    onSearchPhone: (String) -> Unit,
    onDismiss: () -> Unit,
    onCreate: (title: String, kind: String, peerUids: List<String>, colorHex: String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var phoneInput by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    val colors = listOf("#4F6D5A", "#C4714F", "#3E6F7A", "#9F5B5D", "#7D7B52", "#364964")
    var selectedColor by remember { mutableStateOf(colors[1]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Yeni Sohbet",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TabRow(selectedTabIndex = tab) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        text = { Text("1:1 Kişi") }
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        text = { Text("Grup") }
                    )
                }

                if (tab == 0) {
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it.take(80) },
                        label = { Text("E-posta veya Telefon Numarası") },
                        placeholder = { Text("ornek@mail.com veya +90 5XX...") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = { onSearchPhone(phoneInput) }) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kişiyi Bul")
                    }
                    phoneSearchStatus?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    phoneSearchResult?.let { user ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                TextButton(
                                    onClick = {
                                        onCreate(user.displayName, "direct", listOf(user.userId), user.avatarColorHex)
                                    }
                                ) {
                                    Text("Başlat")
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it.take(40) },
                        label = { Text("Veya doğrudan sohbet adı") },
                        placeholder = { Text("Örn. Deniz") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it.take(60) },
                        label = { Text("Grup Adı") },
                        placeholder = { Text("Örn. Hafta Sonu Avlusu") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Renk seç",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseColorSafe(hex, SagePrimary))
                                    .clickable { selectedColor = hex }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (tab == 0) {
                        val found = phoneSearchResult
                        if (found != null) {
                            onCreate(found.displayName, "direct", listOf(found.userId), found.avatarColorHex)
                        } else {
                            val title = contactName.trim().ifEmpty { phoneInput.trim().ifEmpty { "$currentUserName Sohbeti" } }
                            onCreate(title, "direct", emptyList(), selectedColor)
                        }
                    } else {
                        val title = groupName.trim().ifEmpty { "Ortak Grup" }
                        onCreate(title, "group", emptyList(), selectedColor)
                    }
                }
            ) {
                Text("Oluştur")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

private fun formatChatTime(date: Date): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
}
