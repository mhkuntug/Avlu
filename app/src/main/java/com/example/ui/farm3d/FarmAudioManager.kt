package com.example.ui.farm3d

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class FarmSfx {
    STEP_GRASS,
    STEP_WOOD,
    DIG,
    RAKE,
    WATER,
    PLANT,
    HARVEST,
    PET,
    INTERACT,
    REJECT,
    UI_TICK
}

enum class FarmHaptic {
    TICK,
    CONFIRM,
    REJECT
}

/**
 * Lightweight, zero-dependency, zero-extra-permission procedural audio & haptic engine.
 * Mixes soft weather/time-of-day ambience and pre-baked short foley SFX into a SINGLE
 * low-overhead 22.05 kHz AudioTrack so playback stays silky-smooth even on modest devices.
 */
class FarmAudioManager(context: Context) {

    private companion object {
        const val SAMPLE_RATE = 22_050
        const val CHUNK_SAMPLES = 1_024
        const val PREFS_NAME = "avlu_garden_prefs"
        const val KEY_SOUND_ENABLED = "sound_enabled"
    }

    private enum class AmbientMode {
        DAY, NIGHT, RAIN, STORM, SNOW
    }

    private data class ActiveVoice(
        val samples: ShortArray,
        val gain: Float,
        var pos: Int = 0
    )

    private val recorded = RecordedFarmAudio(context)
    // Legacy procedural ambient hiss stays dormant (not deleted yet) while testing recorded audio.
    @Volatile private var enableLegacyProceduralAmbience: Boolean = false
    private var lastAmbientRequest: List<Any>? = null
    private var lastActivityRequest: Pair<String,Long>? = null
    private var lastStoveRequest: Boolean? = null
    private var lastLoopRequest: Map<String, Int>? = null
    private var lastPetContext: List<Any>? = null
    private var lastBeeEligible: Pair<Boolean, Boolean>? = null

    /** Called by renderer at the actor's real position, including while stationary. */
    @Synchronized fun updateWorldAudio(frame: FarmAudioFrame) {
        if (!isSoundEnabled || !isResumed || isReleased) return
        val allowDogs = shouldPlayDistantDogs(
            weather = ambientWeatherId,
            sheltered = frame.sheltered,
            forest = frame.ambience == "amb_forest",
            wind = if (frame.ambience in setOf("amb_wind", "amb_indoor_wind") || frame.windOverlayVolume > 0f) 32f else 0f
        )
        val windStep = (frame.windOverlayVolume * 20f).toInt()
        val ambient = listOf(frame.ambience, frame.sheltered, allowDogs, frame.windOverlayKey, windStep)
        if (ambient != lastAmbientRequest) {
            lastAmbientRequest = ambient
            recorded.setAmbient(
                frame.ambience,
                frame.sheltered,
                allowDogs,
                frame.windOverlayKey,
                frame.windOverlayVolume
            )
        }
        val quantizedLoops = frame.loopTargets.mapValues { (it.value * 25f).toInt() }
        if (quantizedLoops != lastLoopRequest) {
            lastLoopRequest = quantizedLoops
            recorded.setLoopTargets(frame.loopTargets)
        }
        val distBucket = (frame.nearPetDistance * 2f).toInt().coerceAtMost(20)
        val petCtx = listOf(frame.nearPetId, frame.nearPetSpecies, frame.nearPetRoutine, distBucket, frame.hasChickenCoop, frame.isNight, frame.isDawn)
        if (petCtx != lastPetContext) {
            lastPetContext = petCtx
            recorded.setPetContext(frame.nearPetId, frame.nearPetSpecies, frame.nearPetRoutine, frame.nearPetDistance, frame.hasChickenCoop, frame.isNight, frame.isDawn)
        }
        val beeContext = frame.beeEligible to (frame.beeEligible && frame.nearFlowers)
        if (beeContext != lastBeeEligible) {
            lastBeeEligible = beeContext
            recorded.setBeeEligible(beeContext.first, beeContext.second)
        }
        val activity = (if(frame.moving || frame.riding) "idle" else frame.action) to frame.actionTick
        if (activity != lastActivityRequest) {
            lastActivityRequest = activity
            recorded.setActivity(activity.first, activity.second)
        }
        if(frame.stoveAudible != lastStoveRequest) {
            lastStoveRequest = frame.stoveAudible
            recorded.setStove(frame.stoveAudible)
        }
        if (frame.step && !frame.riding) {
            if (recorded.play(frame.surface, footstepVolume(frame.wheelbarrow)) == 0) {
                play(if(frame.surface in setOf("step_wood","step_stone","step_carpet")) FarmSfx.STEP_WOOD else FarmSfx.STEP_GRASS)
            }
        }
    }

    fun playRecorded(key: String, volume: Float = .65f) {
        if (isSoundEnabled && isResumed && !isReleased) {
            if (recorded.play(key,volume) == 0 && key in setOf("axe","hoe")) play(FarmSfx.DIG)
        }
    }

    fun playPetVoice(species: String, volume: Float = .46f) {
        if (isSoundEnabled && isResumed && !isReleased) {
            recorded.play(petVoiceClip(species), volume)
        }
    }

    fun onThunderStrike(weatherId: String) {
        if (isSoundEnabled && isResumed && !isReleased) {
            recorded.playThunder(weatherId, lastAmbientRequest?.getOrNull(1) == true)
        }
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    var isSoundEnabled: Boolean = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        private set

    @Volatile
    private var ambientMode: AmbientMode = AmbientMode.DAY

    @Volatile
    private var ambientWeatherId: String = "sunny"

    @Volatile
    private var isResumed: Boolean = false

    @Volatile
    private var isReleased: Boolean = false

    private val activeVoices = CopyOnWriteArrayList<ActiveVoice>()
    private val lastPlayMs = HashMap<FarmSfx, Long>()
    private val throttleLock = Any()

    // Pre-synthesized compact PCM foley clips (zero GC churn on tap!)
    private val sfxBank: Map<FarmSfx, ShortArray> by lazy { synthesizeSfxBank() }

    @Volatile private var audioThread: Thread? = null
    @Volatile
    private var stopRequested: Boolean = false

    fun setSoundEnabled(enabled: Boolean) {
        if (isSoundEnabled == enabled) return
        isSoundEnabled = enabled
        recorded.setEnabled(enabled && isResumed)
        lastAmbientRequest = null; lastActivityRequest = null; lastStoveRequest = null
        lastLoopRequest = null; lastPetContext = null; lastBeeEligible = null
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
        if (enabled && isResumed && !isReleased) {
            startLoopIfNeeded()
        } else {
            activeVoices.clear()
            stopLoop()
        }
    }

    fun toggleSound(): Boolean {
        setSoundEnabled(!isSoundEnabled)
        return isSoundEnabled
    }

    fun updateAtmosphere(weatherId: String, isNight: Boolean) {
        ambientWeatherId = weatherId
        ambientMode = when (weatherId) {
            "storm" -> AmbientMode.STORM
            "rain", "heavy_rain" -> AmbientMode.RAIN
            "snow" -> AmbientMode.SNOW
            else -> if (isNight) AmbientMode.NIGHT else AmbientMode.DAY
        }
    }

    fun onResume() {
        isResumed = true
        recorded.setEnabled(isSoundEnabled)
        lastAmbientRequest = null; lastActivityRequest = null; lastStoveRequest = null
        lastLoopRequest = null; lastPetContext = null; lastBeeEligible = null
        if (isSoundEnabled && !isReleased) {
            startLoopIfNeeded()
        }
    }

    fun onPause() {
        isResumed = false
        recorded.setEnabled(false)
        activeVoices.clear()
        stopLoop()
    }

    fun release() {
        isReleased = true
        recorded.release()
        isResumed = false
        activeVoices.clear()
        stopLoop()
    }

    fun play(sfx: FarmSfx, view: View? = null, haptic: FarmHaptic? = null) {
        if (haptic != null && view != null) {
            performHaptic(view, haptic)
        }
        if (!isSoundEnabled || !isResumed || isReleased) return

        val now = System.currentTimeMillis()
        val minGapMs = when (sfx) {
            FarmSfx.STEP_GRASS, FarmSfx.STEP_WOOD -> 240L
            FarmSfx.UI_TICK -> 70L
            FarmSfx.DIG, FarmSfx.RAKE, FarmSfx.WATER -> 140L
            else -> 110L
        }
        synchronized(throttleLock) {
            val prev = lastPlayMs[sfx] ?: 0L
            if (now - prev < minGapMs) return
            lastPlayMs[sfx] = now
        }

        val clip = runCatching { sfxBank[sfx] }.getOrNull() ?: return
        val gain = when (sfx) {
            FarmSfx.STEP_GRASS -> 0.42f
            FarmSfx.STEP_WOOD -> 0.40f
            FarmSfx.UI_TICK -> 0.30f
            FarmSfx.DIG -> 0.62f
            FarmSfx.RAKE -> 0.48f
            FarmSfx.WATER -> 0.56f
            FarmSfx.PLANT -> 0.52f
            FarmSfx.HARVEST -> 0.68f
            FarmSfx.PET -> 0.58f
            FarmSfx.INTERACT -> 0.46f
            FarmSfx.REJECT -> 0.44f
        }
        if (activeVoices.size > 6) {
            activeVoices.removeAt(0)
        }
        activeVoices.add(ActiveVoice(clip, gain))
    }

    fun performHaptic(view: View?, kind: FarmHaptic) {
        view ?: return
        val code = when (kind) {
            FarmHaptic.TICK -> HapticFeedbackConstants.CLOCK_TICK
            FarmHaptic.CONFIRM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            FarmHaptic.REJECT -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
        }
        runCatching { view.performHapticFeedback(code) }
    }

    @Synchronized
    private fun startLoopIfNeeded() {
        if (audioThread?.isAlive == true) return
        stopRequested = false
        val t = Thread({ runAudioLoop() }, "AvluFarmAudio")
        t.isDaemon = true
        t.priority = Thread.MIN_PRIORITY + 1
        audioThread = t
        t.start()
    }

    @Synchronized
    private fun stopLoop() {
        stopRequested = true
        audioThread = null
    }

    private fun runAudioLoop() {
        val minBufBytes = runCatching {
            AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
        }.getOrDefault(0)
        if (minBufBytes <= 0) return

        val bufBytes = (minBufBytes * 2).coerceAtLeast(CHUNK_SAMPLES * 4)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        try {
            // Warm up SFX clips on audio thread before first tap
            sfxBank
            track.play()

            val outBuf = ShortArray(CHUNK_SAMPLES)
            var b0 = 0f; var b1 = 0f; var b2 = 0f
            var lp = 0f
            var sampleClock = 0L
            var rainGain = 0f
            var breezeGain = 0f
            var snowGain = 0f
            var nightGain = 0f
            var proceduralGain = 1f
            var thunderEnv = 0f
            var thunderNextSample = SAMPLE_RATE * 9L
            var chirpRemain = 0
            var chirpPhase = 0.0
            var chirpBaseFreq = 2600.0
            var chirpNextSample = SAMPLE_RATE * 4L
            var cricketNextSample = SAMPLE_RATE * 2L
            var cricketRemain = 0
            val rng = Random(42)

            while (!stopRequested && Thread.currentThread() === audioThread && isSoundEnabled && isResumed && !isReleased) {
                val mode = ambientMode
                val tRain = when (mode) {
                    AmbientMode.STORM -> 0.145f
                    AmbientMode.RAIN -> 0.095f
                    else -> 0f
                }
                val tBreeze = if (mode == AmbientMode.DAY) 0.032f else 0f
                val tSnow = if (mode == AmbientMode.SNOW) 0.048f else 0f
                val tNight = if (mode == AmbientMode.NIGHT) 0.025f else 0f

                for (i in 0 until CHUNK_SAMPLES) {
                    sampleClock++
                    // Smooth slow crossfade between weather/time ambience
                    rainGain += (tRain - rainGain) * 0.0005f
                    breezeGain += (tBreeze - breezeGain) * 0.0005f
                    snowGain += (tSnow - snowGain) * 0.0005f
                    nightGain += (tNight - nightGain) * 0.0005f

                    val white = rng.nextFloat() * 2f - 1f
                    // Simple 3-tap pink noise filter for warm non-harsh rainfall/wind
                    b0 = 0.997f * b0 + white * 0.029f
                    b1 = 0.985f * b1 + white * 0.032f
                    b2 = 0.950f * b2 + white * 0.048f
                    val pink = (b0 + b1 + b2 + white * 0.18f) * 0.45f
                    lp += (white - lp) * 0.08f

                    var sample = 0f
                    if (enableLegacyProceduralAmbience) {
                        if (rainGain > 0.001f) {
                            val pat = 0.85f + 0.15f * sin(sampleClock * 0.0003f).toFloat()
                            sample += (pink * 0.72f + white * 0.28f * pat) * rainGain
                        }
                        if (mode == AmbientMode.STORM) {
                            if (sampleClock >= thunderNextSample) {
                                thunderEnv = 1f
                                thunderNextSample = sampleClock + SAMPLE_RATE * (10 + rng.nextInt(10)).toLong()
                            }
                            if (thunderEnv > 0.001f) {
                                thunderEnv *= 0.99991f
                                val rumble = lp * thunderEnv * 0.34f * (0.65f + 0.35f * sin(sampleClock * 0.011).toFloat())
                                sample += rumble
                            }
                        }
                        if (breezeGain > 0.001f) {
                            val gust = 0.55f + 0.45f * sin(sampleClock * 0.00018f).toFloat()
                            sample += pink * breezeGain * gust
                            // Occasional soft daytime birdsong chirp
                            if (sampleClock >= chirpNextSample) {
                                chirpRemain = (SAMPLE_RATE * 0.16f).toInt()
                                chirpBaseFreq = 2200.0 + rng.nextDouble() * 900.0
                                chirpPhase = 0.0
                                chirpNextSample = sampleClock + SAMPLE_RATE * (5 + rng.nextInt(7)).toLong()
                            }
                            if (chirpRemain > 0) {
                                val total = SAMPLE_RATE * 0.16f
                                val u = 1f - chirpRemain / total
                                val env = sin(u * PI).toFloat()
                                val freq = chirpBaseFreq + sin(u * PI * 2.0) * 420.0
                                chirpPhase += 2.0 * PI * freq / SAMPLE_RATE
                                sample += sin(chirpPhase).toFloat() * env * 0.028f
                                chirpRemain--
                            }
                        }
                        if (snowGain > 0.001f) {
                            val gust = 0.6f + 0.4f * cos(sampleClock * 0.00012f).toFloat()
                            sample += pink * snowGain * gust
                        }
                        if (nightGain > 0.001f) {
                            sample += pink * nightGain * 0.55f
                            if (sampleClock >= cricketNextSample) {
                                cricketRemain = (SAMPLE_RATE * 0.36f).toInt()
                                cricketNextSample = sampleClock + SAMPLE_RATE * (2 + rng.nextInt(3)).toLong()
                            }
                            if (cricketRemain > 0) {
                                val total = SAMPLE_RATE * 0.36f
                                val u = 1f - cricketRemain / total
                                val pulse = if (sin(u * PI * 14.0) > 0.0) 1f else 0.15f
                                val env = sin(u * PI).toFloat() * pulse
                                sample += sin(sampleClock * 2.0 * PI * 3650.0 / SAMPLE_RATE).toFloat() * env * 0.012f
                                cricketRemain--
                            }
                        }

                        proceduralGain += ((if (recorded.hasAmbient) 0f else 1f) - proceduralGain) * 0.0007f
                        sample *= proceduralGain
                    }

                    // Mix active one-shot foley voices
                    if (activeVoices.isNotEmpty()) {
                        for (v in activeVoices) {
                            val p = v.pos
                            if (p < v.samples.size) {
                                sample += (v.samples[p] / 32768f) * v.gain
                                v.pos = p + 1
                            } else {
                                activeVoices.remove(v)
                            }
                        }
                    }

                    outBuf[i] = (sample * 30_000f).toInt().coerceIn(-32_767, 32_767).toShort()
                }
                track.write(outBuf, 0, CHUNK_SAMPLES)
            }
        } catch (_: Throwable) {
            // Audio device unavailable or torn down — stay silently safe
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun synthesizeSfxBank(): Map<FarmSfx, ShortArray> {
        val rng = Random(1337)
        fun clip(ms: Int, gen: (i: Int, t: Float, u: Float) -> Float): ShortArray {
            val len = (SAMPLE_RATE * ms / 1000f).toInt().coerceAtLeast(1)
            return ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val u = i.toFloat() / len
                (gen(i, t, u).coerceIn(-1f, 1f) * 30_000f).toInt().toShort()
            }
        }

        // Soft grass footstep
        val stepGrass = clip(90) { _, t, u ->
            val env = exp(-u * 6.5f) * sin((u * PI).coerceAtMost(PI)).toFloat()
            val thud = sin(2.0 * PI * (95.0 - u * 30.0) * t).toFloat() * 0.35f
            val brush = (rng.nextFloat() * 2f - 1f) * 0.40f
            (thud + brush) * env
        }

        // Soft indoor wooden floor tap
        val stepWood = clip(70) { _, t, u ->
            val env = exp(-u * 9.5f)
            sin(2.0 * PI * (210.0 - u * 70.0) * t).toFloat() * env * 0.55f
        }

        // Pickaxe / digging earthy crunch
        val dig = clip(155) { _, t, u ->
            val env = exp(-u * 5.8f)
            val impact = sin(2.0 * PI * (128.0 - u * 62.0) * t).toFloat() * 0.65f
            val grit = (rng.nextFloat() * 2f - 1f) * 0.55f * exp(-u * 3.5f)
            (impact + grit) * env
        }

        // Rake soil brush swish
        val rake = clip(175) { _, _, u ->
            val env = sin(u * PI).toFloat() * (0.7f + 0.3f * sin(u * 20f))
            (rng.nextFloat() * 2f - 1f) * env * 0.42f
        }

        // Bubbly water pour / splash
        val water = clip(230) { _, t, u ->
            val env = sin(u * PI).toFloat()
            val freq = 420.0 + sin(t * 42.0) * 180.0 + u * 300.0
            val bubble = sin(2.0 * PI * freq * t).toFloat() * 0.38f
            val hiss = (rng.nextFloat() * 2f - 1f) * 0.25f * env
            (bubble + hiss) * env
        }

        // Gentle wooden pop for planting seed
        val plant = clip(120) { _, t, u ->
            val env = exp(-u * 7.2f)
            val freq = 320.0 + u * 260.0
            sin(2.0 * PI * freq * t).toFloat() * env * 0.62f
        }

        // Warm ascending marimba-like chime for harvest
        val harvest = clip(340) { _, t, _ ->
            val n1 = if (t < 0.14f) sin(2.0 * PI * 523.25 * t).toFloat() * exp(-t * 14f) else 0f
            val n2 = if (t >= 0.08f) sin(2.0 * PI * 659.25 * (t - 0.08f)).toFloat() * exp(-(t - 0.08f) * 12f) else 0f
            val n3 = if (t >= 0.16f) sin(2.0 * PI * 783.99 * (t - 0.16f)).toFloat() * exp(-(t - 0.16f) * 9.5f) else 0f
            (n1 + n2 + n3) * 0.52f
        }

        // Sweet gentle double chime for petting animals
        val pet = clip(240) { _, t, _ ->
            val n1 = if (t < 0.14f) sin(2.0 * PI * 587.33 * t).toFloat() * exp(-t * 15f) else 0f
            val n2 = if (t >= 0.09f) sin(2.0 * PI * 880.0 * (t - 0.09f)).toFloat() * exp(-(t - 0.09f) * 12f) else 0f
            (n1 + n2) * 0.45f
        }

        // Soft warm wood/ceramic click for prop interactions
        val interact = clip(130) { _, t, u ->
            val env = exp(-u * 8.0f)
            (sin(2.0 * PI * 440.0 * t).toFloat() * 0.5f + sin(2.0 * PI * 660.0 * t).toFloat() * 0.25f) * env
        }

        // Soft low two-step wooden tone when a zone lock blocks placement
        val reject = clip(190) { _, t, _ ->
            val a = if (t < 0.09f) sin(2.0 * PI * 210.0 * t).toFloat() * exp(-t * 18f) else 0f
            val b = if (t >= 0.08f) sin(2.0 * PI * 165.0 * (t - 0.08f)).toFloat() * exp(-(t - 0.08f) * 16f) else 0f
            (a + b) * 0.55f
        }

        // Subtle crisp UI tick on tool switching
        val uiTick = clip(42) { _, t, u ->
            sin(2.0 * PI * 760.0 * t).toFloat() * exp(-u * 12f) * 0.42f
        }

        return mapOf(
            FarmSfx.STEP_GRASS to stepGrass,
            FarmSfx.STEP_WOOD to stepWood,
            FarmSfx.DIG to dig,
            FarmSfx.RAKE to rake,
            FarmSfx.WATER to water,
            FarmSfx.PLANT to plant,
            FarmSfx.HARVEST to harvest,
            FarmSfx.PET to pet,
            FarmSfx.INTERACT to interact,
            FarmSfx.REJECT to reject,
            FarmSfx.UI_TICK to uiTick
        )
    }
}
