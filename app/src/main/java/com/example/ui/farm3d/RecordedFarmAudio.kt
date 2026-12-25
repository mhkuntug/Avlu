package com.example.ui.farm3d

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.HandlerThread
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream
import java.util.zip.ZipFile
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Recorded foley and ambient beds decoded by Android. */
internal class RecordedFarmAudio(context: Context) {
    private val app = context.applicationContext
    private val controlThread = HandlerThread("AvluRecordedAudio").apply {
        isDaemon = true
        start()
    }
    private val handler = Handler(controlThread.looper)
    private val pool = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()
    private val clips = ConcurrentHashMap<String, List<Int>>()
    private val files = ConcurrentHashMap<String, List<File>>()
    private val last = mutableMapOf<String, Int>()
    private val streamIds = ArrayDeque<Int>()
    @Volatile private var enabled = false
    @Volatile private var released = false
    @Volatile var hasAmbient = false
        private set
    @Volatile var hasAssets = false
        private set
    private var desiredAmbient = ""
    private var desiredShelter = false
    private var desiredWindKey = ""
    private var desiredWindVolume = 0f
    private var currentKey = ""
    private var currentVolume = 0f
    private var preparingKey = ""
    private var current: MediaPlayer? = null
    private var outgoing: MediaPlayer? = null
    private var outgoingStartVolume = 0f
    private var preparing: MediaPlayer? = null
    private var loopPreparing: MediaPlayer? = null
    private var loopCrossfading = false
    private var loopPollTask: Runnable? = null
    private var windPlayer: MediaPlayer? = null
    private var windPreparing: MediaPlayer? = null
    private var windActiveKey = ""
    private var windPreparingKey = ""
    private var windToken = 0
    private var transition = 0
    private var activity = ""
    private var activityTick = -1L
    private var activityStream = 0
    private var activityLoopKey = ""
    private var stoveStreams = listOf<Int>()
    private var stoveWanted = false
    private var repeatTask: Runnable? = null
    private var soupStirTask: Runnable? = null
    private var dogTask: Runnable? = null
    private var dogsEligible = false
    private var petAmbientTask: Runnable? = null
    private var roosterTask: Runnable? = null
    private var beeTask: Runnable? = null
    private var beePlayer: MediaPlayer? = null
    private var beeEligible = false
    private var beeNearFlowers = false
    private var nearPetId = ""
    private var nearPetSpecies = ""
    private var nearPetRoutine = ""
    private var nearPetDistance = 999f
    private var hasChickenCoop = false
    private var isNightAudio = false
    private var isDawnAudio = false
    private var wasOnToilet = false
    private val loopPlayers = HashMap<String, MediaPlayer>()
    private val loopPreparingMap = HashMap<String, MediaPlayer>()
    private val loopDesiredVolumes = HashMap<String, Float>()
    private val loopTokens = HashMap<String, Int>()
    private val loopCurrentVolumes = HashMap<String, Float>()
    private var loopFadeTask: Runnable? = null
    private var thunderTask: Runnable? = null
    private var delayedTasks = mutableListOf<Runnable>()

    private companion object {
        const val CACHE_DIR_NAME = "avlu_recorded_farm_v2"
        const val CACHE_MANIFEST = ".files_manifest"
        val cacheLock = Any()
        const val STAMP_FILE_NAME = ".banks_stamp"
        const val LOOP_POLL_MS = 250L
        const val LOOP_CROSSFADE_LEAD_MS = 1400L
        const val LOOP_CROSSFADE_STEPS = 16
        const val LOOP_CROSSFADE_STEP_MS = 75L
        const val MIN_DURATION_FOR_GAPLESS_MS = 4500
        val OGG_ENTRY_REGEX = Regex("[a-z_]+_[0-9]+\\.ogg")
    }

    init {
        pool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) {
                loaded.add(id)
                handler.post {
                    if (!released && enabled) {
                        refreshStove()
                        refreshActivityLoop()
                    }
                }
            }
        }
        Thread({
            runCatching {
                val dir = File(app.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
                val banks = app.assets.list("farm_audio").orEmpty()
                    .filter { it.endsWith(".zip") }
                    .sorted()
                val pass = synchronized(cacheLock) {
                    val stampFile = File(dir, STAMP_FILE_NAME)
                    val manifest = File(dir, CACHE_MANIFEST)
                    // APK ZIP CRC changes even when a replacement bank has the same byte length.
                    val expectedStamp = runCatching {
                        ZipFile(app.applicationInfo.sourceDir).use { apk ->
                            banks.joinToString("\n") { name ->
                                val entry = apk.getEntry("assets/farm_audio/$name")
                                    ?: error("Audio bank in split APK")
                                "$name:${entry.size}:${entry.crc}"
                            }
                        }
                    }.getOrElse {
                        banks.joinToString("\n") { name ->
                            val digest = MessageDigest.getInstance("SHA-256")
                            app.assets.open("farm_audio/$name").use { input ->
                                val buffer = ByteArray(32 * 1024)
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    digest.update(buffer, 0, count)
                                }
                            }
                            "$name:" + digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
                        }
                    }
                    val cached = dir.listFiles().orEmpty().filter { it.extension == "ogg" && it.length() > 0L }
                    val expectedNames = runCatching { manifest.readLines().filter { it.isNotBlank() }.toSet() }.getOrDefault(emptySet())
                    val cacheValid = banks.isNotEmpty() && expectedNames.isNotEmpty() &&
                        cached.map { "${it.name}:${it.length()}" }.toSet() == expectedNames &&
                        runCatching { stampFile.readText() }.getOrNull() == expectedStamp
                    if (!cacheValid) {
                        stampFile.delete()
                        manifest.delete()
                        dir.listFiles().orEmpty().filter { it.extension in setOf("ogg", "tmp") }.forEach { it.delete() }
                        for (bank in banks) {
                            app.assets.open("farm_audio/$bank").use { input ->
                                ZipInputStream(input).use { zip ->
                                    while (true) {
                                        val entry = zip.nextEntry ?: break
                                        if (entry.name.matches(OGG_ENTRY_REGEX)) {
                                            val file = File(dir, entry.name)
                                            val temp = File.createTempFile("clip", ".tmp", dir)
                                            try {
                                                temp.outputStream().use { zip.copyTo(it) }
                                                check(temp.length() > 0L)
                                                if (!temp.renameTo(file)) temp.copyTo(file, overwrite = true)
                                            } finally { temp.delete() }
                                        }
                                        zip.closeEntry()
                                    }
                                }
                            }
                        }
                        val names = dir.listFiles().orEmpty().filter { it.extension == "ogg" }.map { "${it.name}:${it.length()}" }.sorted()
                        if (names.isNotEmpty()) {
                            manifest.writeText(names.joinToString("\n"))
                            stampFile.writeText(expectedStamp)
                        }
                    }
                    dir.listFiles().orEmpty().filter { it.extension == "ogg" && it.length() > 0L }
                        .groupBy { it.nameWithoutExtension.substringBeforeLast('_') }
                }
                if (released) return@Thread
                files.putAll(pass)
                hasAssets = pass.isNotEmpty()
                for ((key, group) in pass) {
                    if (released) return@Thread
                    val skipPool = (key.startsWith("amb_") && key != "amb_dogs") ||
                        key.startsWith("loop_") || key == "idle_bee"
                    if (!skipPool) {
                        val ids = group.mapNotNull { f ->
                            if (released) null
                            else runCatching { pool.load(f.absolutePath, 1) }.getOrNull()?.takeIf { it > 0 }
                        }
                        if (ids.isNotEmpty()) clips[key] = ids
                    }
                }
                if (!released) {
                    handler.post {
                        if (!released) {
                            refreshAmbient()
                            refreshWindOverlay()
                            refreshLoops()
                            refreshStove()
                            refreshActivityLoop()
                            scheduleDistantDogsIfNeeded()
                            schedulePetAmbientIfNeeded()
                            scheduleRoosterIfNeeded()
                            scheduleBeeIfNeeded()
                        }
                    }
                }
            }
        }, "AvluRecordedAudioLoad").apply { isDaemon = true; start() }
    }

    private var stepFootParity = false
    private var lastStepRate = 1.0f

    @Synchronized fun play(key: String, volume: Float = .65f, loop: Boolean = false): Int {
        if (!enabled || released) return 0
        val ids = clips[key].orEmpty().filter { it in loaded }
        if (ids.isEmpty()) return 0
        val id = (ids.filterNot { it == last[key] }.ifEmpty { ids }).random()
        last[key] = id
        val isGrass = key == "step_grass"
        val isStep = key.startsWith("step_")
        val rate = when {
            isGrass -> {
                stepFootParity = !stepFootParity
                val base = if (stepFootParity) 0.95f else 1.05f
                var next = (base + (Random.nextFloat() - 0.5f) * 0.24f).coerceIn(0.82f, 1.20f)
                if (kotlin.math.abs(next - lastStepRate) < 0.05f) {
                    next = (next + if (stepFootParity) -0.07f else 0.07f).coerceIn(0.82f, 1.20f)
                }
                lastStepRate = next
                next
            }
            isStep -> {
                stepFootParity = !stepFootParity
                val base = if (stepFootParity) 0.96f else 1.04f
                (base + (Random.nextFloat() - 0.5f) * 0.16f).coerceIn(0.88f, 1.14f)
            }
            else -> 1f
        }
        val playVol = when {
            isGrass -> (volume * (if (stepFootParity) 0.90f else 1.08f) * (0.88f + Random.nextFloat() * 0.24f)).coerceIn(0.08f, 1f)
            isStep -> (volume * (0.92f + Random.nextFloat() * 0.16f)).coerceIn(0.08f, 1f)
            else -> volume
        }
        val stream = runCatching {
            pool.play(
                id,
                playVol * if (stepFootParity && isGrass) 1.04f else 0.96f,
                playVol * if (stepFootParity && isGrass) 0.94f else 1.04f,
                1,
                if (loop) -1 else 0,
                rate
            )
        }.getOrDefault(0)
        if (isGrass && !loop && ids.size > 1 && Random.nextFloat() < 0.78f) {
            val brushId = ids.filterNot { it == id }.random()
            val delayMs = Random.nextLong(38L, 76L)
            val brushVol = (playVol * (0.28f + Random.nextFloat() * 0.20f)).coerceIn(0.04f, 0.42f)
            val brushRate = (rate * (1.14f + Random.nextFloat() * 0.20f)).coerceIn(0.95f, 1.48f)
            handler.postDelayed({
                if (enabled && !released && brushId in loaded) {
                    runCatching { pool.play(brushId, brushVol, brushVol, 0, 0, brushRate) }
                }
            }, delayMs)
        }
        if (stream != 0) {
            streamIds.addLast(stream)
            if (streamIds.size > 64) streamIds.removeFirst()
        }
        return stream
    }

    fun setEnabled(value: Boolean) {
        enabled = value && !released
        handler.post {
            if (enabled) {
                refreshAmbient()
                refreshWindOverlay()
                refreshLoops()
                refreshStove()
                refreshActivityLoop()
                scheduleDistantDogsIfNeeded()
                schedulePetAmbientIfNeeded()
                scheduleRoosterIfNeeded()
                scheduleBeeIfNeeded()
            } else {
                transition++
                windToken++
                stopActivity()
                stopStove(); stoveWanted = false
                cancelDistantDogs()
                cancelPetAmbient()
                cancelRooster()
                cancelBee()
                cancelDelayedTasks()
                activity = ""; activityTick = -1; wasOnToilet = false
                releasePlayers()
                releaseAllLoopPlayers()
                loopDesiredVolumes.clear()
                synchronized(this) { streamIds.forEach { runCatching { pool.stop(it) } }; streamIds.clear() }
            }
        }
    }

    fun setAmbient(
        key: String,
        sheltered: Boolean,
        allowDistantDogs: Boolean = false,
        windOverlayKey: String = "",
        windOverlayVolume: Float = 0f
    ) {
        handler.post {
            dogsEligible = allowDistantDogs
            val ambientChanged = desiredAmbient != key || desiredShelter != sheltered
            val windChanged = desiredWindKey != windOverlayKey ||
                kotlin.math.abs(desiredWindVolume - windOverlayVolume) > 0.01f
            if (!ambientChanged && !windChanged) {
                scheduleDistantDogsIfNeeded()
                return@post
            }
            desiredAmbient = key
            desiredShelter = sheltered
            desiredWindKey = windOverlayKey
            desiredWindVolume = windOverlayVolume
            if (ambientChanged) refreshAmbient()
            if (windChanged) refreshWindOverlay()
            scheduleDistantDogsIfNeeded()
        }
    }

    fun playThunder(weatherId: String, sheltered: Boolean) {
        val candidates = thunderClipCandidates(weatherId)
        if (candidates.isEmpty()) return
        handler.post {
            if (!enabled || released) return@post
            thunderTask?.let { handler.removeCallbacks(it) }
            val chosen = candidates.random()
            val delayMs = when (weatherId) {
                "storm" -> if (chosen == "thunder_near") Random.nextLong(90L, 420L) else Random.nextLong(350L, 950L)
                else -> Random.nextLong(650L, 1450L)
            }
            val baseVol = when {
                chosen == "thunder_far" -> if (sheltered) 0.28f else 0.46f
                chosen == "thunder_near" -> if (sheltered) 0.40f else 0.66f
                else -> if (sheltered) 0.34f else 0.56f
            }
            val task = Runnable {
                thunderTask = null
                if (enabled && !released) play(chosen, baseVol)
            }
            thunderTask = task
            handler.postDelayed(task, delayMs)
        }
    }

    private fun refreshAmbient() {
        if (!enabled || released || desiredAmbient.isEmpty()) return
        val key = desiredAmbient
        if (currentKey == key && current != null) {
            if (preparing != null) {
                transition++
                runCatching { preparing?.release() }; preparing = null; preparingKey = ""
                runCatching { outgoing?.release() }; outgoing = null; outgoingStartVolume = 0f
            }
            val v = ambientClipVolume(key, desiredShelter)
            currentVolume = v
            runCatching { current?.setVolume(v, v) }
            return
        }
        if (preparingKey == key && preparing != null) return
        val file = files[key]?.firstOrNull() ?: return
        transition++
        val token = transition
        runCatching { preparing?.release() }; preparing = null; preparingKey = ""
        val next = MediaPlayer()
        preparing = next; preparingKey = key
        try {
            next.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
            next.setDataSource(file.absolutePath)
            next.isLooping = false
            next.setVolume(0f, 0f)
            next.setOnCompletionListener { player ->
                if (current === player && !loopCrossfading && enabled && !released && currentKey == key) {
                    runCatching { player.seekTo(0); player.start() }
                }
            }
            next.setOnErrorListener { player, _, _ ->
                if (preparing === player) { preparing = null; preparingKey = "" }
                if (current === player) { current = null; currentKey = ""; currentVolume = 0f; hasAmbient = false }
                runCatching { player.release() }; true
            }
            next.setOnPreparedListener {
                if (token != transition || !enabled || released) {
                    if (preparing === next) { preparing = null; preparingKey = "" }
                    runCatching { next.release() }
                    return@setOnPreparedListener
                }
                preparing = null; preparingKey = ""
                cancelLoopMonitor()
                runCatching { outgoing?.release() }
                outgoing = current
                outgoingStartVolume = currentVolume
                current = next; currentKey = key
                val dur = runCatching { next.duration }.getOrDefault(0)
                if (dur <= MIN_DURATION_FOR_GAPLESS_MS) next.isLooping = true
                if (runCatching { next.start() }.isFailure) { releasePlayers(); return@setOnPreparedListener }
                hasAmbient = true
                if (dur > MIN_DURATION_FOR_GAPLESS_MS) scheduleLoopMonitor(key, file, token)
                val old = outgoing
                val oldStart = outgoingStartVolume
                val targetVol = ambientClipVolume(key, desiredShelter)
                currentVolume = 0f
                for (i in 1..16) handler.postDelayed({
                    if (token == transition && current === next) {
                        val t = i / 16f
                        val newVol = targetVol * t
                        currentVolume = newVol
                        runCatching { next.setVolume(newVol, newVol) }
                        if (old != null) {
                            val fadeOut = oldStart * (1f - t)
                            runCatching { old.setVolume(fadeOut, fadeOut) }
                        }
                        if (i == 16) {
                            runCatching { old?.release() }
                            outgoing = null
                            outgoingStartVolume = 0f
                        }
                    }
                }, i * 75L)
            }
            next.prepareAsync()
        } catch (_: Exception) {
            runCatching { next.release() }
            if (preparing === next) { preparing = null; preparingKey = "" }
        }
    }

    private fun scheduleLoopMonitor(key: String, file: File, token: Int) {
        cancelLoopMonitor()
        val task = object : Runnable {
            override fun run() {
                if (token != transition || !enabled || released || currentKey != key) return
                val active = current ?: return
                if (!loopCrossfading && loopPreparing == null) {
                    val dur = runCatching { active.duration }.getOrDefault(0)
                    val pos = runCatching { active.currentPosition }.getOrDefault(0)
                    if (dur > MIN_DURATION_FOR_GAPLESS_MS && dur - pos <= LOOP_CROSSFADE_LEAD_MS) {
                        startGaplessLoopCrossfade(key, file, token)
                    }
                }
                handler.postDelayed(this, LOOP_POLL_MS)
            }
        }
        loopPollTask = task
        handler.postDelayed(task, LOOP_POLL_MS)
    }

    private fun startGaplessLoopCrossfade(key: String, file: File, token: Int) {
        val next = MediaPlayer()
        loopPreparing = next
        try {
            next.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
            next.setDataSource(file.absolutePath)
            next.isLooping = false
            next.setVolume(0f, 0f)
            next.setOnCompletionListener { player ->
                if (current === player && !loopCrossfading && enabled && !released && currentKey == key) {
                    runCatching { player.seekTo(0); player.start() }
                }
            }
            next.setOnErrorListener { player, _, _ ->
                if (loopPreparing === player) loopPreparing = null
                if (current === player) { current = null; currentKey = ""; currentVolume = 0f; hasAmbient = false }
                loopCrossfading = false
                runCatching { player.release() }; true
            }
            next.setOnPreparedListener {
                if (token != transition || !enabled || released || currentKey != key) {
                    if (loopPreparing === next) loopPreparing = null
                    runCatching { next.release() }
                    return@setOnPreparedListener
                }
                loopPreparing = null
                val old = current
                if (old == null) {
                    runCatching { next.release() }
                    return@setOnPreparedListener
                }
                loopCrossfading = true
                if (runCatching { next.start() }.isFailure) {
                    loopCrossfading = false
                    runCatching { next.release() }
                    return@setOnPreparedListener
                }
                val startVol = ambientClipVolume(key, desiredShelter)
                current = next
                for (i in 1..LOOP_CROSSFADE_STEPS) handler.postDelayed({
                    if (token == transition && current === next) {
                        val t = i / LOOP_CROSSFADE_STEPS.toFloat()
                        val targetVol = ambientClipVolume(key, desiredShelter)
                        val fadeIn = targetVol * sin(t * PI * 0.5).toFloat()
                        val fadeOut = startVol * cos(t * PI * 0.5).toFloat()
                        currentVolume = fadeIn
                        runCatching { next.setVolume(fadeIn, fadeIn) }
                        runCatching { old.setVolume(fadeOut, fadeOut) }
                        if (i == LOOP_CROSSFADE_STEPS) {
                            runCatching { old.release() }
                            loopCrossfading = false
                        }
                    } else if (i == LOOP_CROSSFADE_STEPS) {
                        runCatching { old.release() }
                        loopCrossfading = false
                    }
                }, i * LOOP_CROSSFADE_STEP_MS)
            }
            next.prepareAsync()
        } catch (_: Exception) {
            runCatching { next.release() }
            if (loopPreparing === next) loopPreparing = null
            loopCrossfading = false
        }
    }

    private fun cancelLoopMonitor() {
        loopPollTask?.let { handler.removeCallbacks(it) }
        loopPollTask = null
        runCatching { loopPreparing?.release() }
        loopPreparing = null
        loopCrossfading = false
    }

    private fun refreshWindOverlay() {
        if (!enabled || released) return
        val key = desiredWindKey
        val targetVol = desiredWindVolume
        if (key.isEmpty() || targetVol <= 0.01f) {
            releaseWindPlayer()
            return
        }
        if (windActiveKey == key && windPlayer != null) {
            runCatching { windPlayer?.setVolume(targetVol, targetVol) }
            return
        }
        if (windPreparingKey == key && windPreparing != null) return
        val file = files[key]?.firstOrNull() ?: return
        windToken++
        val token = windToken
        runCatching { windPreparing?.release() }; windPreparing = null; windPreparingKey = ""
        val next = MediaPlayer()
        windPreparing = next; windPreparingKey = key
        try {
            next.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
            next.setDataSource(file.absolutePath)
            next.isLooping = true
            next.setVolume(targetVol, targetVol)
            next.setOnErrorListener { player, _, _ ->
                if (windPreparing === player) { windPreparing = null; windPreparingKey = "" }
                if (windPlayer === player) { windPlayer = null; windActiveKey = "" }
                runCatching { player.release() }; true
            }
            next.setOnPreparedListener {
                if (token != windToken || !enabled || released || desiredWindVolume <= 0.01f) {
                    if (windPreparing === next) { windPreparing = null; windPreparingKey = "" }
                    runCatching { next.release() }
                    return@setOnPreparedListener
                }
                windPreparing = null; windPreparingKey = ""
                runCatching { windPlayer?.release() }
                windPlayer = next; windActiveKey = key
                val v = desiredWindVolume
                runCatching { next.setVolume(v, v); next.start() }
            }
            next.prepareAsync()
        } catch (_: Exception) {
            runCatching { next.release() }
            if (windPreparing === next) { windPreparing = null; windPreparingKey = "" }
        }
    }

    private fun releaseWindPlayer() {
        windToken++
        listOf(windPlayer, windPreparing).distinct().forEach { runCatching { it?.release() } }
        windPlayer = null
        windPreparing = null
        windActiveKey = ""
        windPreparingKey = ""
    }

    fun setStove(audible: Boolean) {
        handler.post {
            if (stoveWanted == audible) {
                if (audible) refreshStove()
                return@post
            }
            stoveWanted = audible
            if (!audible) {
                stopStove()
                // Resume cook/prep_pot boil loop if player is still cooking after leaving stove range
                refreshActivityLoop()
            } else {
                // Avoid double boil loops when stove mix already provides boiling + range hood
                if (activityLoopKey == "boil" && activityStream != 0) {
                    runCatching { pool.stop(activityStream) }
                    activityStream = 0
                }
                refreshStove()
            }
        }
    }

    private fun refreshStove() {
        if (!enabled || released || !stoveWanted || stoveStreams.isNotEmpty()) return
        if (clips["boil"].orEmpty().none { it in loaded } || clips["hood"].orEmpty().none { it in loaded }) return
        stoveStreams = listOf(play("boil", .22f, true), play("hood", .14f, true)).filter { it != 0 }
    }

    private fun stopStove() {
        stoveStreams.forEach { runCatching { pool.stop(it) } }; stoveStreams = emptyList()
    }

    private fun desiredLoopKeyForActivity(action: String): String = when {
        action == "prep_chop" -> "chop_food"
        shouldPlayActivityBoil(action, stoveWanted) -> "boil"
        else -> ""
    }

    private fun refreshActivityLoop() {
        if (!enabled || released || activity.isEmpty()) return
        val wanted = desiredLoopKeyForActivity(activity)
        if (wanted.isEmpty()) {
            if (activityStream != 0) {
                runCatching { pool.stop(activityStream) }
                activityStream = 0
            }
            activityLoopKey = ""
            return
        }
        if (activityLoopKey == wanted && activityStream != 0) return
        if (activityStream != 0) {
            runCatching { pool.stop(activityStream) }
            activityStream = 0
        }
        activityLoopKey = wanted
        activityStream = play(wanted, .53f, true)
    }

    fun setActivity(action: String, tick: Long) {
        handler.post {
            if (!enabled || released || (activity == action && activityTick == tick)) return@post
            val wasToilet = wasOnToilet
            wasOnToilet = (action == "sit_toilet")
            if (wasToilet && action != "sit_toilet") {
                play("toilet_flush", 0.36f)
            }
            stopActivity(); activity = action; activityTick = tick
            val loopKey = desiredLoopKeyForActivity(action)
            if (loopKey.isNotEmpty()) {
                activityLoopKey = loopKey
                activityStream = play(loopKey, .53f, true)
                if (action in setOf("prep_pot", "cook")) scheduleSoupStir(action, tick)
                return@post
            }
            // If cooking next to active stove, stoveStreams already owns boil + hood
            if (action in setOf("prep_pot", "cook")) {
                activityLoopKey = "boil"
                scheduleSoupStir(action, tick)
                return@post
            }
            val key = when (action) {
                "shovel" -> "shovel"
                "rake", "clean_mess" -> "rake"
                "plant" -> "seed_plant"
                "water" -> "water_can"
                "harvest" -> "harvest_pull"
                "wash" -> "wash_hands"
                "sit_sofa", "cozy_tv", "sit_patio" -> "sofa_sit"
                "stir_pot" -> "soup_stir"
                "hammer_wall" -> "hammer"
                "bath" -> "bath_enter"
                "step_out_tub" -> "bath_exit"
                "fill_corner_bowl" -> "feed_pour"
                "restock_hay" -> "hay_spread"
                "fertilize" -> "idle_fertilizer"
                "fill_barrel" -> "water_barrel"
                "harvest_tree" -> "tree_shake"
                "pull_blanket", "pull_quilt", "sleep", "get_up_bed" -> "fabric"
                "open_wardrobe" -> "cabinet_creak"
                "tea" -> "pour"
                "sip_tea" -> "sip"
                "eat_popcorn" -> "popcorn"
                "sip_eat_combo" -> "sip"
                "feed_animal" -> "feed_pour"
                else -> null
            }
            if (key != null) {
                val vol = when (key) {
                    "bath_enter", "bath_exit" -> 0.52f
                    "sofa_sit", "wash_hands" -> 0.48f
                    "water_barrel", "pour" -> 0.50f
                    else -> 0.60f
                }
                play(key, vol)
                if (action in setOf("tea", "sip_tea", "eat_popcorn", "sip_eat_combo")) {
                    var stepIndex = 0
                    val task = object : Runnable {
                        override fun run() {
                            if (!enabled || activity != action || activityTick != tick) return
                            stepIndex++
                            val nextKey = when (action) {
                                "eat_popcorn" -> if (stepIndex % 2 == 1) "chew" else "popcorn"
                                "sip_eat_combo" -> when (stepIndex % 3) {
                                    1 -> "popcorn"
                                    2 -> "chew"
                                    else -> "sip"
                                }
                                else -> "sip"
                            }
                            play(nextKey, .48f)
                            handler.postDelayed(this, 5500L)
                        }
                    }
                    repeatTask = task
                    handler.postDelayed(task, if (action == "tea") 2600L else 5500L)
                }
                if (action == "harvest_tree") {
                    postCancellable(1100L) {
                        if (enabled && activity == action && activityTick == tick) play("apple_drop", .6f)
                    }
                }
                if (action == "get_up_bed") {
                    postCancellable(450L) {
                        if (enabled && activity == action && activityTick == tick) play("curtain", .42f)
                    }
                }
            }
        }
    }

    private fun scheduleSoupStir(action: String, tick: Long) {
        soupStirTask?.let { handler.removeCallbacks(it) }
        val task = object : Runnable {
            override fun run() {
                if (!enabled || released || activity != action || activityTick != tick) return
                play("soup_stir", 0.36f)
                handler.postDelayed(this, Random.nextLong(5500L, 8000L))
            }
        }
        soupStirTask = task
        handler.postDelayed(task, 2200L)
    }

    fun setLoopTargets(targets: Map<String, Float>) {
        handler.post {
            loopDesiredVolumes.clear()
            loopDesiredVolumes.putAll(targets)
            refreshLoops()
        }
    }

    private fun refreshLoops() {
        if (!enabled || released) return
        for (key in loopPreparingMap.keys.toList()) {
            if ((loopDesiredVolumes[key] ?: 0f) <= 0.01f) releaseLoopPlayer(key)
        }
        scheduleLoopFade()
        for ((key, vol) in loopDesiredVolumes) {
            if (vol <= 0.01f) continue
            if (loopPlayers.containsKey(key) || loopPreparingMap.containsKey(key)) continue
            val file = files[key]?.randomOrNull() ?: continue
            val token = (loopTokens[key] ?: 0) + 1
            loopTokens[key] = token
            val player = MediaPlayer()
            loopPreparingMap[key] = player
            try {
                player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
                player.setDataSource(file.absolutePath)
                player.isLooping = true
                player.setVolume(0f, 0f)
                player.setOnErrorListener { p, _, _ ->
                    if (loopPreparingMap[key] === p) loopPreparingMap.remove(key)
                    if (loopPlayers[key] === p) { loopPlayers.remove(key); loopCurrentVolumes.remove(key) }
                    runCatching { p.release() }; true
                }
                player.setOnPreparedListener {
                    if (loopTokens[key] != token || !enabled || released || (loopDesiredVolumes[key] ?: 0f) <= 0.01f) {
                        if (loopPreparingMap[key] === player) loopPreparingMap.remove(key)
                        runCatching { player.release() }
                        return@setOnPreparedListener
                    }
                    loopPreparingMap.remove(key)
                    loopPlayers.remove(key)?.let { runCatching { it.release() } }
                    loopPlayers[key] = player
                    loopCurrentVolumes[key] = 0f
                    if (runCatching { player.setVolume(0f, 0f); player.start() }.isFailure) {
                        releaseLoopPlayer(key)
                    } else scheduleLoopFade()
                }
                player.prepareAsync()
            } catch (_: Exception) {
                loopPreparingMap.remove(key)
                runCatching { player.release() }
            }
        }
    }

    private fun scheduleLoopFade() {
        if (!enabled || released || loopFadeTask != null || loopPlayers.isEmpty()) return
        val task = object : Runnable {
            override fun run() {
                loopFadeTask = null
                if (!enabled || released) return
                var pending = false
                for (key in loopPlayers.keys.toList()) {
                    val player = loopPlayers[key] ?: continue
                    val target = (loopDesiredVolumes[key] ?: 0f).let { if (it <= 0.01f) 0f else it }
                    val current = loopCurrentVolumes[key] ?: 0f
                    val next = loopVolumeStep(current, target)
                    if (target == 0f && next == 0f) {
                        releaseLoopPlayer(key)
                    } else {
                        loopCurrentVolumes[key] = next
                        runCatching { player.setVolume(next, next) }
                        if (next != target) pending = true
                    }
                }
                if (pending) {
                    loopFadeTask = this
                    handler.postDelayed(this, 50L)
                }
            }
        }
        loopFadeTask = task
        handler.post(task)
    }

    private fun releaseLoopPlayer(key: String) {
        loopTokens[key] = (loopTokens[key] ?: 0) + 1
        loopPreparingMap.remove(key)?.let { runCatching { it.release() } }
        loopPlayers.remove(key)?.let { runCatching { it.release() } }
        loopCurrentVolumes.remove(key)
    }

    private fun releaseAllLoopPlayers() {
        loopFadeTask?.let { handler.removeCallbacks(it) }
        loopFadeTask = null
        val keys = (loopPlayers.keys + loopPreparingMap.keys).toList()
        for (k in keys) releaseLoopPlayer(k)
    }

    fun setPetContext(id: String, species: String, routine: String, distance: Float, hasChicken: Boolean, isNight: Boolean, isDawn: Boolean) {
        handler.post {
            val routineChanged = id != nearPetId || routine != nearPetRoutine
            nearPetId = id
            nearPetSpecies = species
            nearPetRoutine = routine
            nearPetDistance = distance
            if (routineChanged && enabled && !released && distance <= 5.5f && routine in setOf("drink", "eat")) {
                cancelPetAmbient()
                play(if (routine == "drink") "pet_drink" else "pet_chew", proximityGain(distance, 6f, 0.28f))
            }
            hasChickenCoop = hasChicken
            if (isDawnAudio != isDawn || isNightAudio != isNight) cancelRooster()
            isDawnAudio = isDawn
            isNightAudio = isNight
            schedulePetAmbientIfNeeded()
            scheduleRoosterIfNeeded()
        }
    }

    private fun schedulePetAmbientIfNeeded() {
        if (!enabled || released || nearPetSpecies.isEmpty() || nearPetDistance > 5.5f) {
            cancelPetAmbient()
            return
        }
        if (petAmbientTask != null) return
        val delayMs = Random.nextLong(10_000L, 22_000L)
        val task = object : Runnable {
            override fun run() {
                petAmbientTask = null
                if (!enabled || released || nearPetSpecies.isEmpty() || nearPetDistance > 5.5f) return
                val atten = (1f - nearPetDistance / 6.0f).coerceIn(0.25f, 1f)
                val clip = when {
                    nearPetRoutine == "drink" -> "pet_drink"
                    nearPetRoutine == "eat" -> "pet_chew"
                    nearPetRoutine == "sleep" -> ""
                    nearPetDistance <= 3.0f && petSoftLoopClip(nearPetSpecies).isNotEmpty() && Random.nextBoolean() ->
                        petSoftLoopClip(nearPetSpecies)
                    else -> petVoiceClip(nearPetSpecies)
                }
                if (clip.isNotEmpty()) play(clip, 0.28f * atten)
                schedulePetAmbientIfNeeded()
            }
        }
        petAmbientTask = task
        handler.postDelayed(task, delayMs)
    }

    private fun cancelPetAmbient() {
        petAmbientTask?.let { handler.removeCallbacks(it) }
        petAmbientTask = null
    }

    private fun scheduleRoosterIfNeeded() {
        if (!enabled || released || !hasChickenCoop || (isNightAudio && !isDawnAudio)) {
            cancelRooster()
            return
        }
        if (roosterTask != null) return
        val delayMs = roosterIntervalMs(isDawnAudio).random()
        val task = object : Runnable {
            override fun run() {
                roosterTask = null
                if (!enabled || released || !hasChickenCoop || (isNightAudio && !isDawnAudio)) return
                val vol = if (desiredShelter) 0.10f else 0.22f
                play("pet_rooster", vol)
                scheduleRoosterIfNeeded()
            }
        }
        roosterTask = task
        handler.postDelayed(task, delayMs)
    }

    private fun cancelRooster() {
        roosterTask?.let { handler.removeCallbacks(it) }
        roosterTask = null
    }

    fun setBeeEligible(eligible: Boolean, nearFlowers: Boolean) {
        handler.post {
            if (beeNearFlowers != nearFlowers) {
                beeTask?.let { handler.removeCallbacks(it) }
                beeTask = null
            }
            beeEligible = eligible
            beeNearFlowers = nearFlowers
            scheduleBeeIfNeeded()
        }
    }

    private fun scheduleBeeIfNeeded() {
        if (!enabled || released || !beeEligible) {
            cancelBee()
            return
        }
        if (beeTask != null || beePlayer != null) return
        val delayMs = beeIntervalMs(beeNearFlowers).random()
        val task = object : Runnable {
            override fun run() {
                beeTask = null
                if (!enabled || released || !beeEligible) return
                val file = files["idle_bee"]?.randomOrNull() ?: return
                runCatching { beePlayer?.release() }
                val player = MediaPlayer()
                beePlayer = player
                try {
                    player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
                    player.setDataSource(file.absolutePath)
                    val vol = if (beeNearFlowers) 0.18f else 0.10f
                    player.setVolume(vol, vol)
                    player.setOnCompletionListener { p ->
                        if (beePlayer === p) beePlayer = null
                        runCatching { p.release() }
                        scheduleBeeIfNeeded()
                    }
                    player.setOnErrorListener { p, _, _ ->
                        if (beePlayer === p) beePlayer = null
                        runCatching { p.release() }
                        scheduleBeeIfNeeded()
                        true
                    }
                    player.setOnPreparedListener { p ->
                        if (!enabled || released || !beeEligible || beePlayer !== p) {
                            if (beePlayer === p) beePlayer = null
                            runCatching { p.release() }
                            return@setOnPreparedListener
                        }
                        runCatching { p.start() }
                    }
                    player.prepareAsync()
                } catch (_: Exception) {
                    if (beePlayer === player) beePlayer = null
                    runCatching { player.release() }
                    scheduleBeeIfNeeded()
                }
            }
        }
        beeTask = task
        handler.postDelayed(task, delayMs)
    }

    private fun cancelBee() {
        beeTask?.let { handler.removeCallbacks(it) }
        beeTask = null
        runCatching { beePlayer?.release() }
        beePlayer = null
    }

    private fun scheduleDistantDogsIfNeeded() {
        if (!enabled || released || !dogsEligible) {
            cancelDistantDogs()
            return
        }
        if (dogTask != null) return
        val delayMs = Random.nextLong(26_000L, 54_000L)
        val task = object : Runnable {
            override fun run() {
                dogTask = null
                if (!enabled || released || !dogsEligible) return
                play("amb_dogs", 0.18f)
                scheduleDistantDogsIfNeeded()
            }
        }
        dogTask = task
        handler.postDelayed(task, delayMs)
    }

    private fun cancelDistantDogs() {
        dogTask?.let { handler.removeCallbacks(it) }
        dogTask = null
    }

    private fun postCancellable(delayMs: Long, block: () -> Unit) {
        lateinit var task: Runnable
        task = Runnable {
            delayedTasks.remove(task)
            block()
        }
        delayedTasks.add(task)
        handler.postDelayed(task, delayMs)
    }

    private fun cancelDelayedTasks() {
        thunderTask?.let { handler.removeCallbacks(it) }; thunderTask = null
        delayedTasks.forEach { handler.removeCallbacks(it) }
        delayedTasks.clear()
    }

    private fun stopActivity() {
        repeatTask?.let { handler.removeCallbacks(it) }; repeatTask = null
        soupStirTask?.let { handler.removeCallbacks(it) }; soupStirTask = null
        if (activityStream != 0) runCatching { pool.stop(activityStream) }
        activityStream = 0
        activityLoopKey = ""
    }

    private fun releasePlayers() {
        cancelLoopMonitor()
        releaseWindPlayer()
        listOf(current, outgoing, preparing).distinct().forEach { runCatching { it?.release() } }
        current = null
        outgoing = null
        preparing = null
        currentKey = ""
        preparingKey = ""
        currentVolume = 0f
        outgoingStartVolume = 0f
        hasAmbient = false
    }

    fun release() {
        synchronized(this) {
            released = true
            enabled = false
        }
        handler.removeCallbacksAndMessages(null)
        val posted = handler.post {
            transition++
            stopActivity()
            stopStove()
            cancelDistantDogs()
            cancelPetAmbient()
            cancelRooster()
            cancelBee()
            cancelDelayedTasks()
            releasePlayers()
            releaseAllLoopPlayers()
            synchronized(this@RecordedFarmAudio) {
                runCatching { pool.release() }
            }
            controlThread.quitSafely()
        }
        if (!posted) {
            synchronized(this) {
                runCatching { pool.release() }
            }
            controlThread.quitSafely()
        }
    }
}
