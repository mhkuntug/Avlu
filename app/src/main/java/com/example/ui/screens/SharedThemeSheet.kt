package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.CryptoEngine
import com.example.data.model.ChatRoom
import com.example.ui.theme.BubbleStyle
import com.example.ui.theme.ChatPattern
import com.example.ui.theme.SharedChatThemes
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedThemeCustomizerSheet(
    chat: ChatRoom,
    appThemeMode: ThemeMode,
    onApply: (themeId: String, themeLabel: String, bubbleStyle: String, pattern: String, cornerRadius: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = when (appThemeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var selectedThemeId by remember { mutableStateOf(chat.themeId) }
    var selectedBubble by remember { mutableStateOf(chat.bubbleStyle) }
    var selectedPattern by remember { mutableStateOf(chat.pattern) }
    var cornerRadius by remember { mutableFloatStateOf(chat.cornerRadius.toFloat().coerceIn(10f, 28f)) }
    val previewPalette = SharedChatThemes.byId(selectedThemeId)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ortak Sohbet Teması",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Yaptığın değişiklik iki tarafa da anında uygulanır",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live mini preview
            val bgTop = if (isDark) previewPalette.darkBgTop else previewPalette.lightBgTop
            val bgBottom = if (isDark) previewPalette.darkBgBottom else previewPalette.lightBgBottom
            val incomingBg = if (isDark) previewPalette.darkIncoming else previewPalette.lightIncoming
            val incomingTxt = if (isDark) previewPalette.darkIncomingText else previewPalette.lightIncomingText
            val outgoingBg = if (isDark) previewPalette.darkOutgoing else previewPalette.lightOutgoing
            val outgoingTxt = if (isDark) previewPalette.darkOutgoingText else previewPalette.lightOutgoingText

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (selectedBubble == BubbleStyle.OUTLINED.id) Color.Transparent else incomingBg,
                        shape = RoundedCornerShape(cornerRadius.dp),
                        modifier = if (selectedBubble == BubbleStyle.OUTLINED.id) {
                            Modifier.border(1.5.dp, incomingTxt.copy(alpha = 0.35f), RoundedCornerShape(cornerRadius.dp))
                        } else Modifier
                    ) {
                        Text(
                            text = "Bahçedeki lavantalar harika büyüyor!",
                            style = MaterialTheme.typography.bodySmall,
                            color = incomingTxt,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(
                            color = if (selectedBubble == BubbleStyle.OUTLINED.id) Color.Transparent else outgoingBg,
                            shape = RoundedCornerShape(cornerRadius.dp),
                            modifier = if (selectedBubble == BubbleStyle.OUTLINED.id) {
                                Modifier.border(1.5.dp, outgoingBg, RoundedCornerShape(cornerRadius.dp))
                            } else Modifier
                        ) {
                            Text(
                                text = "Bu tema ikimize de çok yakıştı 🌿",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedBubble == BubbleStyle.OUTLINED.id) outgoingBg else outgoingTxt,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "Renk Paleti",
                style = MaterialTheme.typography.titleSmall
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(SharedChatThemes.all, key = { it.id }) { p ->
                    val isSelected = selectedThemeId == p.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedThemeId = p.id }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            if (isDark) p.darkOutgoing else p.lightOutgoing,
                                            if (isDark) p.darkBgBottom else p.lightBgBottom
                                        )
                                    )
                                )
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Seçili",
                                    tint = Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = p.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Text(text = "Balon Stili", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BubbleStyle.entries.forEach { style ->
                    FilterChip(
                        selected = selectedBubble == style.id,
                        onClick = {
                            selectedBubble = style.id
                            if (style == BubbleStyle.PILL) cornerRadius = 26f
                        },
                        label = { Text(style.label) }
                    )
                }
            }

            Text(text = "Arka Plan Dokusu", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChatPattern.entries.forEach { pat ->
                    FilterChip(
                        selected = selectedPattern == pat.id,
                        onClick = { selectedPattern = pat.id },
                        label = { Text(pat.label) }
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Köşe Yumuşaklığı", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${cornerRadius.toInt()} dp",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Slider(
                    value = cornerRadius,
                    onValueChange = { cornerRadius = it },
                    valueRange = 10f..28f
                )
            }

            Button(
                onClick = {
                    onApply(
                        previewPalette.id,
                        previewPalette.displayName,
                        selectedBubble,
                        selectedPattern,
                        cornerRadius.toInt()
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("apply_shared_theme_button")
            ) {
                Text("İki Taraf İçin de Uygula")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EncryptionInfoSheet(
    chat: ChatRoom,
    onDismiss: () -> Unit
) {
    val fingerprint = remember(chat.id, chat.encryptionKeyHint) {
        CryptoEngine.formatSafetyFingerprint(chat.id, chat.encryptionKeyHint)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Uçtan Uca Şifreli",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Bu sohbetteki metinler, sesli mesajlar ve medya önizlemeleri cihazda AES-256-GCM ile şifrelenir; özel anahtarın yalnızca Android Keystore üzerinde saklanır.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Güvenlik Parmak İzi",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = fingerprint,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}
