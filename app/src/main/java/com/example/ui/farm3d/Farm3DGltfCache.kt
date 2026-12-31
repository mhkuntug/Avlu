package com.example.ui.farm3d

import android.content.res.AssetManager
import android.util.Log
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future

/**
 * Thread-safe CPU LRU cache, deduplicated background preloader, and structured diagnostic
 * tracker for external glTF/GLB assets.
 *
 * Designed so:
 * - Asset parsing and texture decompression never block the OpenGL render thread.
 * - Multiple placed instances of the same modelId share a single decoded [PreparedGltfAsset].
 * - Missing or corrupt assets record clear diagnostics and fall back cleanly instead of crashing.
 */
class Farm3DGltfCache(
    val maxMemoryBytes: Int = DEFAULT_MAX_MEMORY_BYTES,
    private val externalExecutor: ExecutorService? = null
) {
    companion object {
        private const val TAG = "Farm3DGltfCache"
        const val DEFAULT_MAX_MEMORY_BYTES = 48 * 1024 * 1024 // 48 MiB mobile-safe CPU decoded asset budget
    }

    private val lock = Any()
    private val lru = object : LinkedHashMap<String, PreparedGltfAsset>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PreparedGltfAsset>?): Boolean = false
    }
    private val pinnedIds = HashSet<String>()
    private val inFlight = HashMap<String, Future<PreparedGltfAsset?>>()
    private val diagnostics = HashMap<String, GltfLoadDiagnostic>()
    private val modelGenerations = HashMap<String, Int>()
    private var ownedExecutor: ExecutorService? = null
    private var currentBytes = 0

    var cacheHits: Int = 0
        private set
    var cacheMisses: Int = 0
        private set
    var evictions: Int = 0
        private set

    fun totalCachedBytes(): Int = synchronized(lock) { currentBytes }
    fun cachedModelCount(): Int = synchronized(lock) { lru.size }

    fun pin(modelId: String) = synchronized(lock) { pinnedIds.add(modelId) }
    fun pinAll(modelIds: Collection<String>) = synchronized(lock) { pinnedIds.addAll(modelIds) }
    fun unpin(modelId: String) = synchronized(lock) { pinnedIds.remove(modelId) }
    fun setPinnedModels(modelIds: Collection<String>) = synchronized(lock) {
        pinnedIds.clear()
        pinnedIds.addAll(modelIds)
    }
    fun isPinned(modelId: String): Boolean = synchronized(lock) { modelId in pinnedIds }

    private fun executorLocked(): ExecutorService {
        externalExecutor?.let { return it }
        val existing = ownedExecutor
        if (existing != null && !existing.isShutdown) return existing
        return Executors.newSingleThreadExecutor { r ->
            Thread(r, "avlu-gltf-loader").apply { isDaemon = true }
        }.also { ownedExecutor = it }
    }

    /**
     * Returns a lightweight digest of which [specs] are currently cached as loaded without
     * mutating LRU access order or inflating [cacheHits]. Safe to call from `onDrawFrame`.
     */
    fun loadedDigest(specs: Collection<ExternalModelSpec>): Int = synchronized(lock) {
        var h = 17
        for (spec in specs) {
            h = 31 * h + (if (spec.modelId in lru) 1 else 0)
        }
        h
    }

    /**
     * Read-only cache lookup that returns a loaded [PreparedGltfAsset] immediately or `null`
     * without triggering background I/O or mutating LRU hit/miss counters.
     */
    fun get(modelId: String): PreparedGltfAsset? = synchronized(lock) {
        lru[modelId]
    }

    /**
     * Returns a cached [PreparedGltfAsset] immediately if available. If not yet cached, triggers
     * deduplicated background loading (if [assets] is provided and no failure was recorded) and
     * returns `null` so callers can render the safe fallback without stalling the GL frame.
     */
    fun getOrRequestAsync(
        spec: ExternalModelSpec,
        assets: AssetManager?,
        onLoaded: (() -> Unit)? = null
    ): PreparedGltfAsset? {
        synchronized(lock) {
            lru[spec.modelId]?.let { hit ->
                cacheHits++
                return hit
            }
            val prevDiag = diagnostics[spec.modelId]
            if (prevDiag != null && (prevDiag.status == GltfLoadStatus.ERROR || prevDiag.status == GltfLoadStatus.FALLBACK_PROCEDURAL)) {
                return null
            }
            if (assets == null) return null
            if (spec.modelId in inFlight) return null

            cacheMisses++
            val gen = modelGenerations[spec.modelId] ?: 0
            diagnostics[spec.modelId] = GltfLoadDiagnostic(
                modelId = spec.modelId,
                assetPath = spec.assetPath,
                status = GltfLoadStatus.PENDING,
                fallbackActive = spec.allowProceduralFallback
            )
            val exec = executorLocked()
            inFlight[spec.modelId] = exec.submit(Callable {
                val loaded = loadInternal(spec, expectedGen = gen) {
                    Farm3DGltfParser.parseFromAssets(assets, spec)
                }
                if (loaded != null) onLoaded?.invoke()
                loaded
            })
            return null
        }
    }

    /**
     * Preloads all cataloged models off the GL thread so first-frame pop-in is minimized.
     */
    fun preloadAll(
        specs: List<ExternalModelSpec>,
        assets: AssetManager?,
        onAnyLoaded: (() -> Unit)? = null
    ) {
        if (assets == null) return
        for (spec in specs) {
            getOrRequestAsync(spec, assets, onAnyLoaded)
        }
    }

    /**
     * Synchronous load/lookup helper (ideal for tests or tooling; calls [decode] only on cache miss).
     */
    fun getOrLoadSync(
        spec: ExternalModelSpec,
        decode: () -> PreparedGltfAsset
    ): PreparedGltfAsset? {
        val gen: Int
        synchronized(lock) {
            lru[spec.modelId]?.let { hit ->
                cacheHits++
                return hit
            }
            cacheMisses++
            gen = modelGenerations[spec.modelId] ?: 0
        }
        return loadInternal(spec, expectedGen = gen, decode = decode)
    }

    fun diagnosticFor(modelId: String): GltfLoadDiagnostic? = synchronized(lock) {
        diagnostics[modelId]
    }

    fun allDiagnostics(): List<GltfLoadDiagnostic> = synchronized(lock) {
        diagnostics.values.sortedBy { it.modelId }
    }

    fun diagnosticsSummary(): String = synchronized(lock) {
        val loaded = diagnostics.values.count { it.status == GltfLoadStatus.LOADED }
        val fallback = diagnostics.values.count { it.status == GltfLoadStatus.FALLBACK_PROCEDURAL }
        val errors = diagnostics.values.count { it.status == GltfLoadStatus.ERROR }
        val kb = currentBytes / 1024
        "glTF cache: cached=${lru.size} loaded=$loaded fallback=$fallback errors=$errors mem=${kb}KiB hits=$cacheHits misses=$cacheMisses evictions=$evictions"
    }

    fun invalidate(modelId: String) {
        synchronized(lock) {
            modelGenerations[modelId] = (modelGenerations[modelId] ?: 0) + 1
            inFlight.remove(modelId)?.cancel(false)
            lru.remove(modelId)?.let { removed ->
                currentBytes = (currentBytes - removed.cpuMemoryBytes).coerceAtLeast(0)
            }
            diagnostics.remove(modelId)
        }
    }

    fun clear() {
        synchronized(lock) {
            val allKeys = (lru.keys + inFlight.keys + diagnostics.keys).toSet()
            for (k in allKeys) {
                modelGenerations[k] = (modelGenerations[k] ?: 0) + 1
            }
            inFlight.values.forEach { it.cancel(false) }
            inFlight.clear()
            lru.clear()
            diagnostics.clear()
            currentBytes = 0
        }
    }

    /**
     * Cancels pending background loads and shuts down the owned loader thread (if any) so
     * disposing a 3D surface never leaks a live OS thread. Safe to re-use later because the
     * executor is recreated lazily if another load is requested.
     */
    fun shutdown() {
        val toShutdown: ExecutorService?
        synchronized(lock) {
            for (k in inFlight.keys) {
                modelGenerations[k] = (modelGenerations[k] ?: 0) + 1
            }
            inFlight.values.forEach { it.cancel(true) }
            inFlight.clear()
            toShutdown = ownedExecutor
            ownedExecutor = null
        }
        toShutdown?.shutdownNow()
    }

    private fun loadInternal(
        spec: ExternalModelSpec,
        expectedGen: Int,
        decode: () -> PreparedGltfAsset
    ): PreparedGltfAsset? {
        val startNs = System.nanoTime()
        return try {
            val asset = decode()
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            val accepted = synchronized(lock) {
                val curGen = modelGenerations[spec.modelId] ?: 0
                if (curGen != expectedGen) {
                    false
                } else {
                    inFlight.remove(spec.modelId)
                    putWithBudgetLocked(spec.modelId, asset)
                    diagnostics[spec.modelId] = GltfLoadDiagnostic(
                        modelId = spec.modelId,
                        assetPath = spec.assetPath,
                        status = GltfLoadStatus.LOADED,
                        message = "OK",
                        vertexCount = asset.totalVertices,
                        triangleCount = asset.totalTriangles,
                        textureCount = asset.textures.size,
                        cpuBytes = asset.cpuMemoryBytes,
                        loadTimeMs = elapsedMs,
                        fallbackActive = false
                    )
                    true
                }
            }
            if (!accepted) {
                return null
            }
            Log.i(
                TAG,
                "Loaded glTF '${spec.modelId}' (${asset.totalTriangles} tris, ${asset.textures.size} tex, ${asset.cpuMemoryBytes / 1024} KiB) in ${elapsedMs}ms"
            )
            asset
        } catch (t: Throwable) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            val status = if (spec.allowProceduralFallback) GltfLoadStatus.FALLBACK_PROCEDURAL else GltfLoadStatus.ERROR
            val reason = t.message ?: t.javaClass.simpleName
            synchronized(lock) {
                val curGen = modelGenerations[spec.modelId] ?: 0
                if (curGen == expectedGen) {
                    inFlight.remove(spec.modelId)
                    diagnostics[spec.modelId] = GltfLoadDiagnostic(
                        modelId = spec.modelId,
                        assetPath = spec.assetPath,
                        status = status,
                        message = reason,
                        loadTimeMs = elapsedMs,
                        fallbackActive = spec.allowProceduralFallback
                    )
                }
            }
            Log.w(TAG, "glTF '${spec.modelId}' unavailable ($reason); fallback=${spec.allowProceduralFallback}")
            null
        }
    }

    private fun putWithBudgetLocked(key: String, asset: PreparedGltfAsset) {
        lru.remove(key)?.let { old ->
            currentBytes = (currentBytes - old.cpuMemoryBytes).coerceAtLeast(0)
        }
        val size = asset.cpuMemoryBytes
        // Evict eldest UNPINNED entries first so active rigs, bodies, and animation libraries never thrash
        if (currentBytes + size > maxMemoryBytes) {
            val it = lru.entries.iterator()
            while (it.hasNext() && currentBytes + size > maxMemoryBytes) {
                val eldest = it.next()
                if (eldest.key in pinnedIds) continue
                it.remove()
                currentBytes = (currentBytes - eldest.value.cpuMemoryBytes).coerceAtLeast(0)
                evictions++
            }
        }
        val shouldKeep = key in pinnedIds || size <= maxMemoryBytes || lru.isEmpty() || currentBytes + size <= maxMemoryBytes
        if (shouldKeep) {
            lru[key] = asset
            currentBytes += size
        }
    }
}
