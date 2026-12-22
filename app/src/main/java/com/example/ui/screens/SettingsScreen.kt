package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.NotificationHelper
import com.example.data.local.SoundTone
import com.example.data.local.UserSettings
import com.example.data.local.VibrationPattern
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    privateInfo: UserPrivateInfo?,
    settings: UserSettings,
    savedStickersCount: Int,
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpdateSound: (channel: String, SoundTone) -> Unit,
    onUpdateVibration: (channel: String, VibrationPattern) -> Unit,
    onSetCustomPulseMs: (Int) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetQuietHours: (Boolean) -> Unit,
    onSetDefaultHighQuality: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var selectedChannel by remember { mutableStateOf("message") }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val channelLabels = listOf(
        "message" to "Mesajlar",
        "group" to "Gruplar",
        "call" to "Aramalar",
        "garden" to "Bahçe"
    )

    val activeSound = when (selectedChannel) {
        "group" -> settings.groupSound
        "call" -> settings.callSound
        "garden" -> settings.gardenSound
        else -> settings.messageSound
    }

    val activeVibration = when (selectedChannel) {
        "group" -> settings.groupVibration
        "call" -> settings.callVibration
        "garden" -> settings.gardenVibration
        else -> settings.messageVibration
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Ayarlar",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // Profile Summary Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(parseColorSafe(profile?.avatarColorHex ?: "#4F6D5A", SagePrimary)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (profile?.displayName ?: "A").take(1).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile?.displayName ?: "Avlu Kullanıcısı",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val hasPhone = !privateInfo?.phoneNumber.isNullOrBlank()
                        Icon(
                            imageVector = if (hasPhone) Icons.Rounded.Phone else Icons.Rounded.Email,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                hasPhone -> privateInfo?.phoneNumber.orEmpty()
                                !privateInfo?.email.isNullOrBlank() -> privateInfo?.email.orEmpty()
                                else -> "E-posta ile bağlı"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Kayıtlı çıkartmalar: $savedStickersCount · E2EE Aktif",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // App-wide Dark Mode
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Görünüm & Karanlık Mod", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Tüm uygulama arayüzüne ve sohbet dışı ekranlara anında uygulanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Detailed Notification Sounds & Vibration Customization
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bildirim Sesleri & Titreşim", style = MaterialTheme.typography.titleMedium)
                    }
                    Switch(
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onSetNotificationsEnabled(enabled)
                        }
                    )
                }

                // Channel selector
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(channelLabels, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = selectedChannel == key,
                            onClick = { selectedChannel = key },
                            label = { Text(label) }
                        )
                    }
                }

                // Sound Tone Selection
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bildirim Sesi", style = MaterialTheme.typography.titleSmall)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SoundTone.entries.forEach { tone ->
                        val selected = activeSound == tone
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onUpdateSound(selectedChannel, tone)
                                    NotificationHelper.previewTone(tone)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tone.label, style = MaterialTheme.typography.titleSmall)
                                    Text(tone.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { NotificationHelper.previewTone(tone) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Sesi önizle")
                                }
                            }
                        }
                    }
                }

                // Vibration Pattern Selection
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Titreşim Deseni", style = MaterialTheme.typography.titleSmall)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VibrationPattern.entries, key = { it.id }) { pattern ->
                        FilterChip(
                            selected = activeVibration == pattern,
                            onClick = {
                                onUpdateVibration(selectedChannel, pattern)
                                NotificationHelper.triggerVibration(context, pattern, settings.customPulseMs)
                            },
                            label = { Text(pattern.label) }
                        )
                    }
                }

                if (activeVibration == VibrationPattern.CUSTOM) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Özel Titreşim Süresi", style = MaterialTheme.typography.labelMedium)
                            Text("${settings.customPulseMs} ms", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = settings.customPulseMs.toFloat(),
                            onValueChange = { onSetCustomPulseMs(it.toInt()) },
                            onValueChangeFinished = {
                                NotificationHelper.triggerVibration(context, VibrationPattern.CUSTOM, settings.customPulseMs)
                            },
                            valueRange = 40f..320f
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sessiz Saatler (23:00 - 07:30)", style = MaterialTheme.typography.titleSmall)
                        Text("Gece saatlerinde ses ve titreşimi yumuşatır", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.quietHoursEnabled, onCheckedChange = onSetQuietHours)
                }
            }
        }

        // Media Quality & Security
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Hd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Varsayılan Yüksek Kalite", style = MaterialTheme.typography.titleSmall)
                            Text("Fotoğraf ve videolarda HD seçeneğini varsayılan yap", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = settings.defaultHighQualityMedia, onCheckedChange = onSetDefaultHighQuality)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Android Keystore · ECDH (P-256) + AES-256-GCM aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Sign Out
        Button(
            onClick = onSignOut,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Hesaptan Çıkış Yap")
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
