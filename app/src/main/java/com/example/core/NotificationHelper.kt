package com.example.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.local.SoundTone
import com.example.data.local.VibrationPattern

object NotificationHelper {
    const val CHANNEL_MESSAGES = "avlu_messages"
    const val CHANNEL_GROUPS = "avlu_groups"
    const val CHANNEL_CALLS = "avlu_calls"
    const val CHANNEL_GARDEN = "avlu_garden"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_MESSAGES,
                    "Birebir Mesajlar",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Şifreli birebir sohbet bildirimleri" },
                NotificationChannel(
                    CHANNEL_GROUPS,
                    "Grup Sohbetleri",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Grup mesajı ve tema değişikliği bildirimleri" },
                NotificationChannel(
                    CHANNEL_CALLS,
                    "Sesli ve Görüntülü Aramalar",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Gelen arama uyarıları" },
                NotificationChannel(
                    CHANNEL_GARDEN,
                    "Ortak Bahçe Hatırlatıcıları",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Sulama ve hasat bildirimleri" }
            )
            manager.createNotificationChannels(channels)
        }
    }

    fun previewTone(tone: SoundTone) {
        if (tone == SoundTone.SILENT) return
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
            val androidTone = when (tone) {
                SoundTone.CHIME -> ToneGenerator.TONE_PROP_BEEP
                SoundTone.DROPLET -> ToneGenerator.TONE_PROP_ACK
                SoundTone.WOOD -> ToneGenerator.TONE_PROP_NACK
                SoundTone.BREEZE -> ToneGenerator.TONE_PROP_BEEP2
                SoundTone.SILENT -> return
            }
            tg.startTone(androidTone, 180)
            Thread {
                try {
                    Thread.sleep(240)
                    tg.release()
                } catch (_: Exception) {
                }
            }.start()
        } catch (_: Exception) {
        }
    }

    fun triggerVibration(
        context: Context,
        pattern: VibrationPattern,
        customPulseMs: Int = 110
    ) {
        if (pattern == VibrationPattern.NONE) return
        val timings = if (pattern == VibrationPattern.CUSTOM) {
            val p = customPulseMs.coerceIn(40, 350).toLong()
            longArrayOf(0, p, 90, p)
        } else {
            pattern.timings
        }
        if (timings.isEmpty()) return

        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        } catch (_: Exception) {
        }
    }

    fun softGardenHaptic(context: Context) {
        triggerVibration(context, VibrationPattern.GENTLE, 50)
    }
}
