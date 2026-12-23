package com.example.ui.farm3d

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream
import kotlin.random.Random

/** Recorded foley and ambient beds decoded by Android. */
internal class RecordedFarmAudio(context: Context) {
    private val app = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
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
    private var currentKey = ""
    private var currentVolume = 0f
    private var preparingKey = ""
    private var current: MediaPlayer? = null
    private var outgoing: MediaPlayer? = null
    private var outgoingStartVolume = 0f
    private var preparing: MediaPlayer? = null
    private var transition = 0
    private var activity = ""
    private var activityTick = -1L
    private var activityStream = 0
    private var activityLoopKey = ""
    private var stoveStreams = listOf<Int>()
    private var stoveWanted = false
    private var repeatTask: Runnable? = null
    private var dogTask: Runnable? = null
    private var dogsEligible = false
    private var thunderTask: Runnable? = null
    private var delayedTasks = mutableListOf<Runnable>()

    private companion object {
        const val CACHE_DIR_NAME = "avlu_recorded_farm_v1"
        const val STAMP_FILE_NAME = ".banks_stamp"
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
                val stampFile = File(dir, STAMP_FILE_NAME)
                val expectedStamp = banks.joinToString("\n") { name ->
                    val len = runCatching {
                        app.assets.openFd("farm_audio/$name").use { it.length }
                    }.getOrDefault(-1L)
                    "$name:$len"
                }
                val hasCachedOggs = dir.listFiles().orEmpty().any { it.extension == "ogg" }
                val cacheValid = hasCachedOggs && stampFile.isFile &&
                    runCatching { stampFile.readText() }.getOrNull() == expectedStamp

                if (!cacheValid && banks.isNotEmpty()) {
                    for (bank in banks) {
                        if (released) break
                        app.assets.open("farm_audio/$bank").use { input ->
                            ZipInputStream(input).use { zip ->
                                while (true) {
                                    val entry = zip.nextEntry ?: break
                                    if (entry.name.matches(OGG_ENTRY_REGEX)) {
                                        val f = File(dir, entry.name)
                                        val temp = File.createTempFile("clip", ".tmp", dir)
                                        try {
                                            temp.outputStream().use { zip.copyTo(it) }
                                            if (!temp.renameTo(f)) temp.copyTo(f, overwrite = true)
                                        } finally { temp.delete() }
                                    }
                                    zip.closeEntry()
                                }
                            }
                        }
                    }
                    if (!released) {
                        runCatching { stampFile.writeText(expectedStamp) }
                    }
                }
                val pass = dir.listFiles().orEmpty().filter { it.extension == "ogg" }
                    .groupBy { it.nameWithoutExtension.substringBeforeLast('_') }
                files.putAll(pass)
                hasAssets = pass.isNotEmpty()
                handler.post {
                    if (!released) {
                        for ((key, group) in pass) if (!key.startsWith("amb_") || key == "amb_dogs") {
                            clips[key] = group.mapNotNull { f ->
                                runCatching { pool.load(f.absolutePath, 1) }.getOrNull()?.takeIf { it > 0 }
                            }
                        }
                        refreshAmbient()
                        refreshStove()
                        refreshActivityLoop()
                        scheduleDistantDogsIfNeeded()
                    }
                }
            }
        }, "AvluRecordedAudioLoad").apply { isDaemon = true; start() }
    }

    @Synchronized fun play(key: String, volume: Float = .65f, loop: Boolean = false): Int {
        if (!enabled || released) return 0
        val ids = clips[key].orEmpty().filter { it in loaded }
        if (ids.isEmpty()) return 0
        val id = (ids.filterNot { it == last[key] }.ifEmpty { ids }).random()
        last[key] = id
        val stream = runCatching {
            pool.play(
                id,
                volume,
                volume,
                1,
                if (loop) -1 else 0,
                if (key.startsWith("step_")) Random.nextFloat() * .12f + .94f else 1f
            )
        }.getOrDefault(0)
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
                refreshStove()
                refreshActivityLoop()
                scheduleDistantDogsIfNeeded()
            } else {
                transition++
                stopActivity()
                stopStove(); stoveWanted = false
                cancelDistantDogs()
                cancelDelayedTasks()
                activity = ""; activityTick = -1
                releasePlayers()
                synchronized(this) { streamIds.forEach { runCatching { pool.stop(it) } }; streamIds.clear() }
            }
        }
    }

    fun setAmbient(key: String, sheltered: Boolean, allowDistantDogs: Boolean = false) {
        handler.post {
            dogsEligible = allowDistantDogs
            if (desiredAmbient == key && desiredShelter == sheltered) {
                scheduleDistantDogsIfNeeded()
                return@post
            }
            desiredAmbient = key
            desiredShelter = sheltered
            refreshAmbient()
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
            next.isLooping = true
            next.setVolume(0f, 0f)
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
                runCatching { outgoing?.release() }
                outgoing = current
                outgoingStartVolume = currentVolume
                current = next; currentKey = key
                if (runCatching { next.start() }.isFailure) { releasePlayers(); return@setOnPreparedListener }
                hasAmbient = true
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
            stopActivity(); activity = action; activityTick = tick
            val loopKey = desiredLoopKeyForActivity(action)
            if (loopKey.isNotEmpty()) {
                activityLoopKey = loopKey
                activityStream = play(loopKey, .53f, true)
                return@post
            }
            // If cooking next to active stove, stoveStreams already owns boil + hood
            if (action in setOf("prep_pot", "cook")) {
                activityLoopKey = "boil"
                return@post
            }
            val key = when (action) {
                "shovel" -> "shovel"
                "draw_water" -> "well"
                "pour_water", "fill_barrel", "fill_trough", "fill_corner_bowl" -> "pour"
                "harvest_tree" -> "tree_shake"
                "pull_blanket", "pull_quilt", "sleep", "get_up_bed" -> "fabric"
                "open_wardrobe" -> "cabinet_creak"
                "sip_tea" -> "sip"
                "eat_popcorn" -> "popcorn"
                "sip_eat_combo" -> "sip"
                else -> null
            }
            if (key != null) {
                play(key, .63f)
                if (action in setOf("sip_tea", "eat_popcorn", "sip_eat_combo")) {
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
                    repeatTask = task; handler.postDelayed(task, 5500L)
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

    private fun scheduleDistantDogsIfNeeded() {
        if (!enabled || released || !dogsEligible) {
            cancelDistantDogs()
            return
        }
        if (dogTask != null) return
        val delayMs = Random.nextLong(22_000L, 46_000L)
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
        if (activityStream != 0) runCatching { pool.stop(activityStream) }
        activityStream = 0
        activityLoopKey = ""
    }

    private fun releasePlayers() {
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
        released = true; enabled = false
        handler.post {
            transition++
            stopActivity()
            stopStove()
            cancelDistantDogs()
            cancelDelayedTasks()
            releasePlayers()
            pool.release()
        }
    }
}
