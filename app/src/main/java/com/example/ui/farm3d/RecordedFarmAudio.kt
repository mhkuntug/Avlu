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

/** Recorded foley, decoded by Android, independent of the procedural fallback. */
internal class RecordedFarmAudio(context: Context) {
    private val app = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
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
    private var desiredAmbient = ""
    private var desiredShelter = false
    private var currentKey = ""
    private var preparingKey = ""
    private var current: MediaPlayer? = null
    private var outgoing: MediaPlayer? = null
    private var preparing: MediaPlayer? = null
    private var transition = 0
    private var activity = ""
    private var activityTick = -1L
    private var activityStream = 0
    private var stoveStreams = listOf<Int>()
    private var stoveWanted = false
    private var repeatTask: Runnable? = null

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) { loaded.add(id); handler.post { refreshStove() } } }
        Thread({
            runCatching {
                val dir = File(app.cacheDir, "avlu_recorded_farm_v1").apply { mkdirs() }
                val banks = app.assets.list("farm_audio").orEmpty().filter { it.endsWith(".zip") }
                for (bank in banks) {
                    if (released) break
                    app.assets.open("farm_audio/$bank").use { input ->
                        ZipInputStream(input).use { zip ->
                            while (true) {
                                val entry = zip.nextEntry ?: break
                                if (entry.name.matches(Regex("[a-z_]+_[0-9]+\\.ogg"))) {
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
                val pass = dir.listFiles().orEmpty().filter { it.extension == "ogg" }
                    .groupBy { it.nameWithoutExtension.substringBeforeLast('_') }
                files.putAll(pass)
                handler.post {
                    if (!released) {
                        for ((key, group) in pass) if (!key.startsWith("amb_")) {
                            clips[key] = group.mapNotNull { f -> runCatching { pool.load(f.absolutePath, 1) }.getOrNull()?.takeIf { it > 0 } }
                        }
                        refreshAmbient()
                        refreshStove()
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
        val stream = runCatching { pool.play(id,volume,volume,1,if(loop) -1 else 0,
            if(key.startsWith("step_")) Random.nextFloat()*.12f+.94f else 1f) }.getOrDefault(0)
        if (stream != 0) {
            streamIds.addLast(stream)
            if (streamIds.size > 64) streamIds.removeFirst()
        }
        return stream
    }

    fun setEnabled(value: Boolean) {
        enabled = value && !released
        handler.post {
            if (enabled) refreshAmbient()
            else {
                transition++
                stopActivity()
                stopStove(); stoveWanted = false
                activity = ""; activityTick = -1
                releasePlayers()
                synchronized(this) { streamIds.forEach { runCatching { pool.stop(it) } }; streamIds.clear() }
            }
        }
    }

    fun setAmbient(key: String, sheltered: Boolean) {
        handler.post {
            if (desiredAmbient == key && desiredShelter == sheltered) return@post
            desiredAmbient = key
            desiredShelter = sheltered
            refreshAmbient()
        }
    }

    private fun volume(key: String): Float =
        if (desiredShelter) (if (key.contains("indoor")) .32f else .10f) else .34f

    private fun refreshAmbient() {
        if (!enabled || released || desiredAmbient.isEmpty()) return
        val key = desiredAmbient
        if (currentKey == key && current != null) {
            if (preparing != null) {
                transition++; runCatching { preparing?.release() }; preparing = null
                runCatching { outgoing?.release() }; outgoing = null
            }
            val v = volume(key)
            runCatching { current?.setVolume(v,v) }
            return
        }
        if (preparingKey == key && preparing != null) return
        val file = files[key]?.firstOrNull() ?: return
        transition++
        val token = transition
        runCatching { preparing?.release() }; preparing = null
        val next = MediaPlayer()
        preparing = next; preparingKey = key
        try {
            next.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
            next.setDataSource(file.absolutePath)
            next.isLooping = true
            next.setVolume(0f,0f)
            next.setOnErrorListener { player, _, _ ->
                if (preparing === player) preparing = null
                if (current === player) { current = null; currentKey = ""; hasAmbient = false }
                runCatching { player.release() }; true
            }
            next.setOnPreparedListener {
                if (token != transition || !enabled || released) { runCatching { next.release() }; return@setOnPreparedListener }
                preparing = null
                runCatching { outgoing?.release() }
                outgoing = current
                current = next; currentKey = key
                if (runCatching { next.start() }.isFailure) { releasePlayers(); return@setOnPreparedListener }
                hasAmbient = true
                val old = outgoing
                val v = volume(key)
                for (i in 1..16) handler.postDelayed({
                    if (token == transition && current === next) {
                        val t = i/16f
                        runCatching { next.setVolume(v*t,v*t) }
                        runCatching { old?.setVolume(.32f*(1-t),.32f*(1-t)) }
                        if (i == 16) { runCatching { old?.release() }; outgoing = null }
                    }
                }, i*75L)
            }
            next.prepareAsync()
        } catch (_: Exception) { runCatching { next.release() }; preparing = null }
    }

    fun setStove(audible: Boolean) {
        handler.post { stoveWanted = audible; if (!audible) stopStove() else refreshStove() }
    }

    private fun refreshStove() {
        if (!enabled || released || !stoveWanted || stoveStreams.isNotEmpty()) return
        if (clips["boil"].orEmpty().none { it in loaded } || clips["hood"].orEmpty().none { it in loaded }) return
        stoveStreams = listOf(play("boil",.22f,true),play("hood",.14f,true)).filter { it != 0 }
    }

    private fun stopStove() {
        stoveStreams.forEach { runCatching { pool.stop(it) } }; stoveStreams = emptyList()
    }

    fun setActivity(action: String, tick: Long) {
        handler.post {
            if (!enabled || released || (activity == action && activityTick == tick)) return@post
            stopActivity(); activity = action; activityTick = tick
            val loopKey = when (action) {
                "prep_chop" -> "chop_food"
                "prep_pot", "cook" -> "boil"
                else -> null
            }
            if (loopKey != null) {
                activityStream = play(loopKey,.53f,true)
                return@post
            }
            val key = when(action) {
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
                play(key,.63f)
                if (action in setOf("sip_tea","eat_popcorn","sip_eat_combo")) {
                    val task = object : Runnable {
                        override fun run() {
                            if (!enabled || activity != action || activityTick != tick) return
                            play(if(action == "sip_eat_combo" && Random.nextBoolean()) "popcorn" else key,.5f)
                            handler.postDelayed(this, 6000L)
                        }
                    }
                    repeatTask = task; handler.postDelayed(task,6000L)
                }
                if(action == "harvest_tree") handler.postDelayed({
                    if(enabled && activity == action && activityTick == tick) play("apple_drop",.6f)
                },1100L)
            }
        }
    }

    private fun stopActivity() {
        repeatTask?.let { handler.removeCallbacks(it) }; repeatTask = null
        if (activityStream != 0) runCatching { pool.stop(activityStream) }
        activityStream = 0
    }

    private fun releasePlayers() {
        listOf(current,outgoing,preparing).distinct().forEach { runCatching { it?.release() } }
        current = null; outgoing = null; preparing = null; currentKey = ""; hasAmbient = false
    }

    fun release() {
        released = true; enabled = false
        handler.post { transition++; stopActivity(); stopStove(); releasePlayers(); pool.release() }
    }
}
