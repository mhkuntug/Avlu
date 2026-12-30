package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.avluDataStore by preferencesDataStore(name = "avlu_settings")

enum class SoundTone(val id: String, val label: String, val description: String) {
    CHIME("chime", "Yumuşak Çan", "Sakin ve sıcak tek nota"),
    DROPLET("droplet", "Su Damlası", "Berrak bahçe damlası"),
    WOOD("wood", "Ahşap Tık", "Doğal ve hafif vuruş"),
    BREEZE("breeze", "Avlu Esintisi", "İki notalı huzurlu melodi"),
    SILENT("silent", "Sessiz", "Ses çalmadan bildir")
}

enum class VibrationPattern(
    val id: String,
    val label: String,
    val timings: LongArray
) {
    NONE("none", "Yok", longArrayOf()),
    GENTLE("gentle", "Hafif Dokunuş", longArrayOf(0, 60)),
    DOUBLE("double", "Çift Nabız", longArrayOf(0, 70, 90, 70)),
    WAVE("wave", "Uzun Dalga", longArrayOf(0, 220, 120, 140)),
    RHYTHM("rhythm", "Sakin Ritim", longArrayOf(0, 60, 70, 120, 70, 60)),
    CUSTOM("custom", "Özel Desen", longArrayOf(0, 100, 100, 100))
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val messageSound: SoundTone = SoundTone.CHIME,
    val groupSound: SoundTone = SoundTone.BREEZE,
    val callSound: SoundTone = SoundTone.CHIME,
    val gardenSound: SoundTone = SoundTone.DROPLET,
    val messageVibration: VibrationPattern = VibrationPattern.GENTLE,
    val groupVibration: VibrationPattern = VibrationPattern.DOUBLE,
    val callVibration: VibrationPattern = VibrationPattern.WAVE,
    val gardenVibration: VibrationPattern = VibrationPattern.RHYTHM,
    val customPulseMs: Int = 110,
    val notificationsEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val defaultHighQualityMedia: Boolean = false,
    val graphicsQuality: com.example.data.model.GraphicsQuality = com.example.data.model.GraphicsQuality.AUTO,
    val graphicsFpsCap: Int = 0,
    val avatarHairOverride: String = "",
    val avatarBeardEnabled: Boolean = false,
    val avatarBodySize: Float = 0f
)

class AvluPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MSG_SOUND = stringPreferencesKey("msg_sound")
        val GROUP_SOUND = stringPreferencesKey("group_sound")
        val CALL_SOUND = stringPreferencesKey("call_sound")
        val GARDEN_SOUND = stringPreferencesKey("garden_sound")
        val MSG_VIB = stringPreferencesKey("msg_vib")
        val GROUP_VIB = stringPreferencesKey("group_vib")
        val CALL_VIB = stringPreferencesKey("call_vib")
        val GARDEN_VIB = stringPreferencesKey("garden_vib")
        val CUSTOM_PULSE = intPreferencesKey("custom_pulse")
        val NOTIFS_ENABLED = booleanPreferencesKey("notifs_enabled")
        val QUIET_HOURS = booleanPreferencesKey("quiet_hours")
        val HIGH_QUALITY = booleanPreferencesKey("high_quality_media")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val GRAPHICS_FPS_CAP = intPreferencesKey("graphics_fps_cap")
        val AVATAR_HAIR_OVERRIDE = stringPreferencesKey("avatar_hair_override")
        val AVATAR_BEARD_ENABLED = booleanPreferencesKey("avatar_beard_enabled")
        val AVATAR_BODY_SIZE = floatPreferencesKey("avatar_body_size")
    }

    val settings: Flow<UserSettings> = context.avluDataStore.data.map { prefs ->
        UserSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            messageSound = SoundTone.entries.firstOrNull { it.id == prefs[Keys.MSG_SOUND] } ?: SoundTone.CHIME,
            groupSound = SoundTone.entries.firstOrNull { it.id == prefs[Keys.GROUP_SOUND] } ?: SoundTone.BREEZE,
            callSound = SoundTone.entries.firstOrNull { it.id == prefs[Keys.CALL_SOUND] } ?: SoundTone.CHIME,
            gardenSound = SoundTone.entries.firstOrNull { it.id == prefs[Keys.GARDEN_SOUND] } ?: SoundTone.DROPLET,
            messageVibration = VibrationPattern.entries.firstOrNull { it.id == prefs[Keys.MSG_VIB] } ?: VibrationPattern.GENTLE,
            groupVibration = VibrationPattern.entries.firstOrNull { it.id == prefs[Keys.GROUP_VIB] } ?: VibrationPattern.DOUBLE,
            callVibration = VibrationPattern.entries.firstOrNull { it.id == prefs[Keys.CALL_VIB] } ?: VibrationPattern.WAVE,
            gardenVibration = VibrationPattern.entries.firstOrNull { it.id == prefs[Keys.GARDEN_VIB] } ?: VibrationPattern.RHYTHM,
            customPulseMs = prefs[Keys.CUSTOM_PULSE] ?: 110,
            notificationsEnabled = prefs[Keys.NOTIFS_ENABLED] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS] ?: false,
            defaultHighQualityMedia = prefs[Keys.HIGH_QUALITY] ?: false,
            graphicsQuality = com.example.data.model.GraphicsQuality.byId(prefs[Keys.GRAPHICS_QUALITY]),
            graphicsFpsCap = com.example.ui.farm3d.Farm3DQualityProfile.normalizeFpsCap(prefs[Keys.GRAPHICS_FPS_CAP] ?: 0),
            avatarHairOverride = prefs[Keys.AVATAR_HAIR_OVERRIDE].orEmpty(),
            avatarBeardEnabled = prefs[Keys.AVATAR_BEARD_ENABLED] ?: false,
            avatarBodySize = (prefs[Keys.AVATAR_BODY_SIZE] ?: 0f).coerceIn(0f, 1f)
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.avluDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateSound(channel: String, tone: SoundTone) {
        context.avluDataStore.edit {
            when (channel) {
                "message" -> it[Keys.MSG_SOUND] = tone.id
                "group" -> it[Keys.GROUP_SOUND] = tone.id
                "call" -> it[Keys.CALL_SOUND] = tone.id
                "garden" -> it[Keys.GARDEN_SOUND] = tone.id
            }
        }
    }

    suspend fun updateVibration(channel: String, pattern: VibrationPattern) {
        context.avluDataStore.edit {
            when (channel) {
                "message" -> it[Keys.MSG_VIB] = pattern.id
                "group" -> it[Keys.GROUP_VIB] = pattern.id
                "call" -> it[Keys.CALL_VIB] = pattern.id
                "garden" -> it[Keys.GARDEN_VIB] = pattern.id
            }
        }
    }

    suspend fun setCustomPulseMs(ms: Int) {
        context.avluDataStore.edit { it[Keys.CUSTOM_PULSE] = ms.coerceIn(40, 350) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.avluDataStore.edit { it[Keys.NOTIFS_ENABLED] = enabled }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.avluDataStore.edit { it[Keys.QUIET_HOURS] = enabled }
    }

    suspend fun setDefaultHighQualityMedia(enabled: Boolean) {
        context.avluDataStore.edit { it[Keys.HIGH_QUALITY] = enabled }
    }

    suspend fun setGraphicsQuality(quality: com.example.data.model.GraphicsQuality) {
        context.avluDataStore.edit { it[Keys.GRAPHICS_QUALITY] = quality.id }
    }

    suspend fun setGraphicsFpsCap(fpsCap: Int) {
        context.avluDataStore.edit {
            it[Keys.GRAPHICS_FPS_CAP] = com.example.ui.farm3d.Farm3DQualityProfile.normalizeFpsCap(fpsCap)
        }
    }

    suspend fun setAvatarHairOverride(modelId: String) {
        context.avluDataStore.edit { it[Keys.AVATAR_HAIR_OVERRIDE] = modelId }
    }

    suspend fun setAvatarBeardEnabled(enabled: Boolean) {
        context.avluDataStore.edit { it[Keys.AVATAR_BEARD_ENABLED] = enabled }
    }

    suspend fun setAvatarBodySize(size01: Float) {
        context.avluDataStore.edit { it[Keys.AVATAR_BODY_SIZE] = size01.coerceIn(0f, 1f) }
    }
}
