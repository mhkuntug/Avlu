package com.example.core

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

enum class MediaQuality(val id: String, val label: String, val subtitle: String) {
    STANDARD("standard", "Standart Kalite", "Hızlı ve düşük veri tüketimli"),
    HIGH("high", "Yüksek Kalite", "Daha keskin ve detaylı görüntü")
}

object MediaHelper {

    private fun ensureNoMedia(dir: File): File {
        if (!dir.exists()) dir.mkdirs()
        val marker = File(dir, ".nomedia")
        if (!marker.exists()) {
            try {
                marker.createNewFile()
            } catch (_: Exception) {
            }
        }
        return dir
    }

    /**
     * Ensures app-private media caches & sticker folders contain .nomedia so media scanners
     * and file managers never index in-app chat media.
     */
    fun ensurePrivateMediaProtection(context: Context) {
        ensureNoMedia(File(context.cacheDir, "camera_media"))
        ensureNoMedia(File(context.cacheDir, "voice_notes"))
        ensureNoMedia(File(context.filesDir, "saved_stickers"))
        context.externalCacheDir?.let { ensureNoMedia(it) }
        context.getExternalFilesDir(null)?.let { ensureNoMedia(it) }
    }

    /**
     * Removes any leftover temporary camera or voice files from app cache.
     */
    fun clearTemporaryChatMedia(context: Context) {
        listOf(
            File(context.cacheDir, "camera_media"),
            File(context.cacheDir, "voice_notes")
        ).forEach { dir ->
            dir.listFiles()?.forEach { file ->
                if (file.name != ".nomedia") {
                    try {
                        file.delete()
                    } catch (_: Exception) {
                    }
                }
            }
            ensureNoMedia(dir)
        }
        context.cacheDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("play_") && file.name.endsWith(".m4a")) {
                try {
                    file.delete()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun deleteTempCameraUriIfOwned(context: Context, uri: Uri?) {
        val targetName = uri?.lastPathSegment ?: return
        val dir = File(context.cacheDir, "camera_media")
        val candidate = File(dir, targetName)
        if (candidate.exists() && candidate.canonicalPath.startsWith(dir.canonicalPath)) {
            try {
                candidate.delete()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Explicitly exports a chat image to the device Gallery (Pictures/Avlu) on Android 10+
     * with zero storage permissions using MediaStore.
     */
    fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileNamePrefix: String = "avlu_medya"
    ): Result<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return Result.failure(IllegalStateException("Bu Android sürümünde dosya seçiciyle kaydetme kullanılmalıdır."))
        }
        val cleanPrefix = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_]"), "_").take(32).ifBlank { "avlu_medya" }
        val fileName = "${cleanPrefix}_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Avlu")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return Result.failure(IllegalStateException("Galeri kaydı oluşturulamadı."))
        return try {
            val out = resolver.openOutputStream(uri)
                ?: throw IllegalStateException("Dosya yazılamadı.")
            out.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)) {
                    throw IllegalStateException("Görsel kaydedilemedi.")
                }
            }
            val doneValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
            Result.success("Galeriye kaydedildi (Resimler/Avlu)")
        } catch (e: Exception) {
            try {
                resolver.delete(uri, null, null)
            } catch (_: Exception) {
            }
            Result.failure(e)
        }
    }

    /**
     * Zero-permission Storage Access Framework writer for saving a chat image on Android 7–9.
     */
    fun writeBitmapToUri(context: Context, bitmap: Bitmap, targetUri: Uri): Result<String> {
        return try {
            val out = context.contentResolver.openOutputStream(targetUri)
                ?: return Result.failure(IllegalStateException("Konum açılamadı."))
            out.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)) {
                    return Result.failure(IllegalStateException("Görsel yazılamadı."))
                }
            }
            Result.success("Medya kaydedildi")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun createCameraPhotoUri(context: Context): Uri {
        val dir = ensureNoMedia(File(context.cacheDir, "camera_media"))
        val file = File(dir, "cam_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Compresses an image selected via Photo Picker according to Standard/High quality,
     * staying safely inside Firestore's encrypted payload cap for instant preview sync.
     */
    fun encodeImagePreview(
        context: Context,
        uri: Uri,
        quality: MediaQuality
    ): String? {
        return try {
            val stream = context.contentResolver.openInputStream(uri) ?: return null
            val original = BitmapFactory.decodeStream(stream)
            stream.close()
            original ?: return null

            val maxDim = if (quality == MediaQuality.HIGH) 960 else 480
            val jpegQuality = if (quality == MediaQuality.HIGH) 82 else 60
            val scaled = scaleDown(original, maxDim)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, baos)
            var bytes = baos.toByteArray()
            if (bytes.size > 380_000) {
                baos.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, 45, baos)
                bytes = baos.toByteArray()
            }
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Extracts a video frame thumbnail & duration in seconds via MediaMetadataRetriever.
     */
    fun encodeVideoPreview(
        context: Context,
        uri: Uri,
        quality: MediaQuality
    ): Pair<String, Int>? {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(0)
            retriever.release()
            val maxDim = if (quality == MediaQuality.HIGH) 720 else 420
            val jpegQuality = if (quality == MediaQuality.HIGH) 78 else 55
            val b64 = if (frame != null) {
                val scaled = scaleDown(frame, maxDim)
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, baos)
                Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            } else {
                ""
            }
            Pair(b64, (durationMs / 1000L).toInt().coerceAtLeast(1))
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Saves an incoming WhatsApp / gallery .webp or .png sticker cleanly into app-private storage
     * and returns its local file path + Base64 payload for sending/sharing.
     */
    fun importAndSaveSticker(
        context: Context,
        uri: Uri,
        stickerId: String
    ): Pair<String, String>? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val bitmap = BitmapFactory.decodeStream(input)
            input.close()
            bitmap ?: return null

            val scaled = scaleDown(bitmap, 320)
            val stickersDir = ensureNoMedia(File(context.filesDir, "saved_stickers"))
            val outFile = File(stickersDir, "$stickerId.webp")
            FileOutputStream(outFile).use { fos ->
                @Suppress("DEPRECATION")
                val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    Bitmap.CompressFormat.WEBP
                }
                scaled.compress(fmt, 80, fos)
            }

            val baos = ByteArrayOutputStream()
            @Suppress("DEPRECATION")
            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
            scaled.compress(fmt, 70, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            Pair(outFile.absolutePath, b64)
        } catch (_: Exception) {
            null
        }
    }

    fun saveStickerBytesToFile(context: Context, stickerId: String, b64: String): String? {
        return try {
            val bytes = Base64.decode(b64, Base64.NO_WRAP)
            val stickersDir = ensureNoMedia(File(context.filesDir, "saved_stickers"))
            val outFile = File(stickersDir, "$stickerId.webp")
            FileOutputStream(outFile).use { it.write(bytes) }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBitmapFromBase64(b64: String): Bitmap? {
        return try {
            val bytes = Base64.decode(b64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = min(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(): Boolean {
        return try {
            val dir = File(context.cacheDir, "voice_notes").apply {
                mkdirs()
                val marker = File(this, ".nomedia")
                if (!marker.exists()) try { marker.createNewFile() } catch (_: Exception) {}
            }
            val file = File(dir, "vn_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(32_000)
                setAudioSamplingRate(16_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            startTimeMs = System.currentTimeMillis()
            true
        } catch (_: Exception) {
            cancelRecording()
            false
        }
    }

    fun currentAmplitude(): Float {
        return try {
            val amp = recorder?.maxAmplitude ?: 0
            (amp / 22000f).coerceIn(0.12f, 1f)
        } catch (_: Exception) {
            0.15f
        }
    }

    fun stopAndEncode(): Pair<String, Int>? {
        val file = outputFile
        val durationSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            if (file != null && file.exists()) {
                val bytes = file.readBytes()
                if (bytes.size <= 400_000) {
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    Pair(b64, durationSec)
                } else {
                    Pair("", durationSec)
                }
            } else null
        } catch (_: Exception) {
            cancelRecording()
            null
        } finally {
            try {
                file?.delete()
            } catch (_: Exception) {
            }
            outputFile = null
        }
    }

    fun cancelRecording() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}

class VoiceNotePlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var currentKey: String? = null
    private var currentTempFile: File? = null

    fun playBase64(
        key: String,
        audioB64: String,
        speed: Float = 1f,
        onComplete: () -> Unit
    ) {
        stop()
        if (audioB64.isBlank()) {
            onComplete()
            return
        }
        try {
            val bytes = Base64.decode(audioB64, Base64.NO_WRAP)
            val dir = File(context.cacheDir, "voice_notes").apply {
                mkdirs()
                val marker = File(this, ".nomedia")
                if (!marker.exists()) try { marker.createNewFile() } catch (_: Exception) {}
            }
            val tempFile = File(dir, "play_${key.hashCode()}.m4a")
            currentTempFile = tempFile
            FileOutputStream(tempFile).use { it.write(bytes) }
            val mp = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = playbackParams.setSpeed(speed)
                }
                setOnCompletionListener {
                    stop()
                    onComplete()
                }
                start()
            }
            mediaPlayer = mp
            currentKey = key
        } catch (_: Exception) {
            stop()
            onComplete()
        }
    }

    fun updateSpeed(speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                mediaPlayer?.let {
                    it.playbackParams = it.playbackParams.setSpeed(speed)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun progressFraction(): Float {
        return try {
            val mp = mediaPlayer ?: return 0f
            if (mp.duration > 0) (mp.currentPosition.toFloat() / mp.duration).coerceIn(0f, 1f) else 0f
        } catch (_: Exception) {
            0f
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        currentKey = null
        try {
            currentTempFile?.delete()
        } catch (_: Exception) {
        }
        currentTempFile = null
    }
}
