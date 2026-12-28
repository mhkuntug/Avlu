package com.example.ui.farm3d

import android.opengl.GLES20
import com.example.data.model.FarmSeason
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * World-space 3D particle system covering the ENTIRE farm/house volume evenly:
 * - Snowflakes (fills full 30m x 16m x 28m volume with wind drift — never flat filter!)
 * - Rain streaks (angled 3D lines across entire world)
 * - Rising chimney smoke puffs drifting with breeze
 * - Spinning sprinkler water spray arcs
 * - Avatar action bursts (droplets, soil, leaves, steam, hearts, sparkles, Zzz, anger)
 */
class Farm3DParticles {
    companion object {
        private const val SNOW_COUNT = 420
        private const val RAIN_COUNT = 300
        private const val MAX_FX = 240
        private const val FLOATS_PER_PARTICLE = 8 // x, y, z, r, g, b, a, size
    }

    private data class FxParticle(
        var x: Float, var y: Float, var z: Float,
        var vx: Float, var vy: Float, var vz: Float,
        var r: Float, var g: Float, var b: Float, var a: Float,
        var size: Float,
        var life: Float,
        var maxLife: Float
    )

    private val rng = Random(42)
    private val snowPos = FloatArray(SNOW_COUNT * 3)
    private val snowVel = FloatArray(SNOW_COUNT * 3)
    private val rainPos = FloatArray(RAIN_COUNT * 3)
    private val fx = ArrayList<FxParticle>(MAX_FX)
    private var smokeTimer = 0f
    private var sprinklerTimer = 0f
    private var seasonalTimer = 0f
    private var thunderCooldown = 7.5f
    var thunderFlash: Float = 0f
        private set
    private var lastWindDriftX = 2.2f

    // Buffers for points and rain lines
    private val ptFloats = FloatArray((SNOW_COUNT + MAX_FX) * FLOATS_PER_PARTICLE)
    private val ptBuf: FloatBuffer = ByteBuffer.allocateDirect(ptFloats.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val lineFloats = FloatArray(RAIN_COUNT * 2 * FLOATS_PER_PARTICLE)
    private val lineBuf: FloatBuffer = ByteBuffer.allocateDirect(lineFloats.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    init {
        for (i in 0 until SNOW_COUNT) {
            snowPos[i * 3] = (rng.nextFloat() - 0.5f) * 34f
            snowPos[i * 3 + 1] = rng.nextFloat() * 16f
            snowPos[i * 3 + 2] = (rng.nextFloat() - 0.5f) * 30f
            snowVel[i * 3] = (rng.nextFloat() - 0.5f) * 0.9f
            snowVel[i * 3 + 1] = -(0.85f + rng.nextFloat() * 0.95f)
            snowVel[i * 3 + 2] = (rng.nextFloat() - 0.5f) * 0.7f
        }
        for (i in 0 until RAIN_COUNT) {
            rainPos[i * 3] = (rng.nextFloat() - 0.5f) * 34f
            rainPos[i * 3 + 1] = rng.nextFloat() * 16f
            rainPos[i * 3 + 2] = (rng.nextFloat() - 0.5f) * 30f
        }
    }

    fun emitBurst(wx: Float, wy: Float, wz: Float, type: String) {
        val count = when (type) {
            "heart", "kiss", "sparkle", "dance" -> 6
            "steam", "cook", "tea", "bath" -> 2
            "smoke" -> 1
            else -> 5
        }
        repeat(count) {
            if (fx.size >= MAX_FX) fx.removeAt(0)
            val p = when (type) {
                "water" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.35f, wy + 0.65f, wz + (rng.nextFloat() - 0.5f) * 0.35f,
                    (rng.nextFloat() - 0.5f) * 1.1f, -0.4f - rng.nextFloat() * 0.8f, (rng.nextFloat() - 0.5f) * 1.1f,
                    0.40f, 0.76f, 0.96f, 0.95f, 10f, 0f, 0.55f
                )
                "soil", "dig", "rake" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.45f, wy + 0.25f, wz + (rng.nextFloat() - 0.5f) * 0.45f,
                    (rng.nextFloat() - 0.5f) * 1.6f, 1.4f + rng.nextFloat() * 1.1f, (rng.nextFloat() - 0.5f) * 1.6f,
                    0.46f, 0.30f, 0.18f, 0.95f, 9f, 0f, 0.55f
                )
                "sweep" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.55f, wy + 0.18f, wz + (rng.nextFloat() - 0.5f) * 0.55f,
                    (rng.nextFloat() - 0.5f) * 1.8f, 0.8f + rng.nextFloat() * 0.7f, (rng.nextFloat() - 0.5f) * 1.8f,
                    0.82f, 0.50f, 0.22f, 0.92f, 12f, 0f, 0.8f
                )
                "heart", "kiss", "pet_animal" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.5f, wy + 1.5f, wz + (rng.nextFloat() - 0.5f) * 0.5f,
                    (rng.nextFloat() - 0.5f) * 0.4f, 0.95f + rng.nextFloat() * 0.5f, (rng.nextFloat() - 0.5f) * 0.4f,
                    0.95f, 0.36f, 0.52f, 0.98f, 18f, 0f, 1.35f
                )
                "angry" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.35f, wy + 1.65f, wz + (rng.nextFloat() - 0.5f) * 0.35f,
                    (rng.nextFloat() - 0.5f) * 0.6f, 1.1f, (rng.nextFloat() - 0.5f) * 0.6f,
                    0.92f, 0.24f, 0.22f, 0.95f, 15f, 0f, 0.8f
                )
                "sleep" -> FxParticle(
                    wx + 0.2f, wy + 1.1f, wz + (rng.nextFloat() - 0.5f) * 0.2f,
                    0.22f, 0.65f, 0f,
                    0.78f, 0.88f, 1.0f, 0.92f, 16f, 0f, 1.6f
                )
                "steam", "cook", "tea" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.3f, wy + 1.25f, wz + (rng.nextFloat() - 0.5f) * 0.3f,
                    (rng.nextFloat() - 0.5f) * 0.2f, 0.72f, (rng.nextFloat() - 0.5f) * 0.2f,
                    0.96f, 0.96f, 0.98f, 0.58f, 20f, 0f, 1.3f
                )
                "bath" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.68f, wy + 0.04f, wz + (rng.nextFloat() - 0.5f) * 0.34f,
                    (rng.nextFloat() - 0.5f) * 0.16f, 0.34f + rng.nextFloat() * 0.16f, (rng.nextFloat() - 0.5f) * 0.14f,
                    0.96f, 0.99f, 1.0f, 0.72f, 12f, 0f, 0.85f
                )
                "smoke" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.22f, wy, wz + (rng.nextFloat() - 0.5f) * 0.22f,
                    0.45f + rng.nextFloat() * 0.25f, 0.85f + rng.nextFloat() * 0.3f, -0.15f,
                    0.82f, 0.84f, 0.88f, 0.52f, 34f, 0f, 3.8f
                )
                "fertilize" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.55f, wy + 0.82f, wz + (rng.nextFloat() - 0.5f) * 0.55f,
                    (rng.nextFloat() - 0.5f) * 1.4f, 0.6f + rng.nextFloat() * 0.8f, (rng.nextFloat() - 0.5f) * 1.4f,
                    0.76f, 0.64f, 0.28f, 0.96f, 9f, 0f, 0.72f
                )
                "paint_drip" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.45f, wy + 1.0f + rng.nextFloat() * 0.6f, wz + (rng.nextFloat() - 0.5f) * 0.35f,
                    (rng.nextFloat() - 0.5f) * 0.5f, 0.2f + rng.nextFloat() * 0.35f, (rng.nextFloat() - 0.5f) * 0.5f,
                    0.96f, 0.93f, 0.86f, 0.82f, 10f, 0f, 0.60f
                )
                "hammer_dust" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.38f, wy + 0.95f + rng.nextFloat() * 0.5f, wz + (rng.nextFloat() - 0.5f) * 0.38f,
                    (rng.nextFloat() - 0.5f) * 1.2f, 0.65f + rng.nextFloat() * 0.5f, (rng.nextFloat() - 0.5f) * 1.2f,
                    0.82f, 0.66f, 0.42f, 0.92f, 8f, 0f, 0.52f
                )
                "ready_meal" -> FxParticle(
                    wx + (rng.nextFloat() - 0.5f) * 0.45f, wy + 1.35f, wz + (rng.nextFloat() - 0.5f) * 0.45f,
                    (rng.nextFloat() - 0.5f) * 0.25f, 0.88f + rng.nextFloat() * 0.35f, (rng.nextFloat() - 0.5f) * 0.25f,
                    1.0f, 0.82f, 0.36f, 0.98f, 14f, 0f, 1.05f
                )
                else -> FxParticle( // sparkle / dance / harvest
                    wx + (rng.nextFloat() - 0.5f) * 0.6f, wy + 1.3f, wz + (rng.nextFloat() - 0.5f) * 0.6f,
                    (rng.nextFloat() - 0.5f) * 0.9f, 1.25f + rng.nextFloat() * 0.5f, (rng.nextFloat() - 0.5f) * 0.9f,
                    1.0f, 0.85f, 0.32f, 0.98f, 15f, 0f, 1.0f
                )
            }
            fx.add(p)
        }
    }

    fun update(
        dt: Float,
        time: Float,
        weatherId: String,
        chimneyTop: Vec3?,
        sprinklerPositions: List<Vec3>,
        windSpeedKmh: Float = 8f,
        season: FarmSeason = FarmSeason.SPRING
    ) {
        val windMul = (windSpeedKmh / 14f).coerceIn(0.4f, 3.8f)
        lastWindDriftX = 1.6f * windMul

        // Thunder / lightning strikes strictly during thunderstorms (NOT rain or heavy_rain)
        if (weatherId == "storm") {
            thunderFlash = (thunderFlash - dt * 3.8f).coerceAtLeast(0f)
            thunderCooldown -= dt
            if (thunderCooldown <= 0f) {
                thunderFlash = 0.95f
                thunderCooldown = 3.2f + rng.nextFloat() * 3.5f
            }
        } else {
            thunderFlash = 0f
        }

        // World-space snow movement (wraps uniformly across the entire world!)
        if (weatherId == "snow") {
            for (i in 0 until SNOW_COUNT) {
                val base = i * 3
                val flutter = sin(time * 1.8f + i * 0.5f) * 0.45f * windMul
                snowPos[base] += (snowVel[base] + flutter - 0.5f * windMul) * dt
                snowPos[base + 1] += snowVel[base + 1] * dt
                snowPos[base + 2] += snowVel[base + 2] * dt
                if (snowPos[base + 1] < 0f) snowPos[base + 1] += 16f
                if (snowPos[base] < -17f) snowPos[base] += 34f
                if (snowPos[base] > 17f) snowPos[base] -= 34f
                if (snowPos[base + 2] < -15f) snowPos[base + 2] += 30f
                if (snowPos[base + 2] > 15f) snowPos[base + 2] -= 30f
            }
        }
        // World-space wind-angled rain streaks
        val isRainy = weatherId in setOf("rain", "heavy_rain", "storm")
        if (isRainy) {
            val speed = when (weatherId) {
                "storm" -> 22f
                "heavy_rain" -> 20f
                else -> 14f
            }
            for (i in 0 until RAIN_COUNT) {
                val base = i * 3
                rainPos[base] -= lastWindDriftX * dt
                rainPos[base + 1] -= speed * dt
                if (rainPos[base + 1] < 0f) rainPos[base + 1] += 16f
                if (rainPos[base] < -17f) rainPos[base] += 34f
            }
        }
        // Subtle drifting wind leaves/dust wisps when strong wind blows
        if (windSpeedKmh >= 28f && rng.nextFloat() < dt * 7f) {
            if (fx.size >= MAX_FX) fx.removeAt(0)
            fx.add(
                FxParticle(
                    16f, 0.8f + rng.nextFloat() * 4.5f, (rng.nextFloat() - 0.5f) * 24f,
                    -(5.5f + windMul * 1.4f), (rng.nextFloat() - 0.5f) * 0.7f, (rng.nextFloat() - 0.5f) * 0.6f,
                    0.82f, 0.80f, 0.72f, 0.34f, 6f + rng.nextFloat() * 4f, 0f, 2.2f
                )
            )
        }
        // G10 seasonal drifting leaves (Autumn) & blossom petals (Spring)
        if (!isRainy && weatherId != "snow" && (season == FarmSeason.AUTUMN || season == FarmSeason.SPRING)) {
            seasonalTimer += dt
            val interval = if (season == FarmSeason.AUTUMN) 0.36f else 0.52f
            if (seasonalTimer >= interval && fx.size < MAX_FX - 12) {
                seasonalTimer = 0f
                val drift = -0.45f * windMul
                val spawnX = (rng.nextFloat() - 0.5f) * 24f + if (windMul > 1.2f) 4f else 0f
                val spawnZ = (rng.nextFloat() - 0.5f) * 20f
                val spawnY = 4.2f + rng.nextFloat() * 4.8f
                if (season == FarmSeason.AUTUMN) {
                    val tone = rng.nextInt(3)
                    val r = if (tone == 0) 0.88f else if (tone == 1) 0.78f else 0.92f
                    val g = if (tone == 0) 0.44f else if (tone == 1) 0.30f else 0.68f
                    val b = if (tone == 0) 0.18f else if (tone == 1) 0.14f else 0.22f
                    fx.add(
                        FxParticle(
                            spawnX, spawnY, spawnZ,
                            drift - 0.25f, -(0.65f + rng.nextFloat() * 0.35f), (rng.nextFloat() - 0.5f) * 0.35f,
                            r, g, b, 0.88f, 9f + rng.nextFloat() * 3.5f, 0f, 6.2f
                        )
                    )
                } else {
                    val isPink = rng.nextFloat() > 0.32f
                    fx.add(
                        FxParticle(
                            spawnX, spawnY, spawnZ,
                            drift * 0.8f, -(0.42f + rng.nextFloat() * 0.25f), (rng.nextFloat() - 0.5f) * 0.3f,
                            if (isPink) 0.98f else 1.0f, if (isPink) 0.78f else 0.96f, if (isPink) 0.86f else 0.94f,
                            0.84f, 6.5f + rng.nextFloat() * 2.5f, 0f, 6.8f
                        )
                    )
                }
            }
        }

        // Continuous chimney smoke puffs following the live movable fireplace!
        if (chimneyTop != null) {
            smokeTimer += dt
            if (smokeTimer > 0.34f) {
                smokeTimer = 0f
                emitBurst(chimneyTop.x, chimneyTop.y, chimneyTop.z, "smoke")
            }
        }

        // Continuous spinning sprinkler water spray arcs!
        if (sprinklerPositions.isNotEmpty()) {
            sprinklerTimer += dt
            if (sprinklerTimer > 0.08f) {
                sprinklerTimer = 0f
                val ang = time * 2.4f
                sprinklerPositions.forEach { sp ->
                    if (fx.size >= MAX_FX) fx.removeAt(0)
                    fx.add(
                        FxParticle(
                            sp.x, sp.y + 0.72f, sp.z,
                            cos(ang) * 2.6f, 2.2f, sin(ang) * 2.6f,
                            0.46f, 0.82f, 0.98f, 0.90f, 8f, 0f, 0.72f
                        )
                    )
                    if (fx.size >= MAX_FX) fx.removeAt(0)
                    fx.add(
                        FxParticle(
                            sp.x, sp.y + 0.72f, sp.z,
                            -cos(ang) * 2.6f, 2.2f, -sin(ang) * 2.6f,
                            0.46f, 0.82f, 0.98f, 0.90f, 8f, 0f, 0.72f
                        )
                    )
                }
            }
        }

        // Update active FX particles
        var idx = fx.size - 1
        while (idx >= 0) {
            val p = fx[idx]
            p.life += dt
            if (p.life >= p.maxLife || p.y < -0.1f) {
                fx.removeAt(idx)
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
                if (p.size < 11f && p.vy < 2.5f && p.b > 0.7f && p.r < 0.6f) {
                    p.vy -= 5.8f * dt // gravity on water droplets
                } else if (p.r > 0.4f && p.r < 0.55f && p.b < 0.25f) {
                    p.vy -= 6.5f * dt // gravity on soil flecks
                }
            }
            idx--
        }
    }

    fun draw(
        weatherId: String,
        aPos: Int,
        aColor: Int,
        aPointSize: Int,
        uIsPoint: Int,
        densityScale: Float = 1.0f
    ) {
        GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val effSnow = (SNOW_COUNT * densityScale).toInt().coerceAtLeast(100)
        val effRain = (RAIN_COUNT * densityScale).toInt().coerceAtLeast(80)

        // 1. Points (snow + fx puffs/hearts/droplets/smoke)
        var ptCount = 0
        if (weatherId == "snow") {
            for (i in 0 until effSnow) {
                val base = ptCount * FLOATS_PER_PARTICLE
                ptFloats[base] = snowPos[i * 3]
                ptFloats[base + 1] = snowPos[i * 3 + 1]
                ptFloats[base + 2] = snowPos[i * 3 + 2]
                ptFloats[base + 3] = 0.96f
                ptFloats[base + 4] = 0.98f
                ptFloats[base + 5] = 1.0f
                ptFloats[base + 6] = 0.90f
                ptFloats[base + 7] = 6f + (i % 5) * 1.8f
                ptCount++
            }
        }
        for (p in fx) {
            val fade = (1f - (p.life / p.maxLife)).coerceIn(0f, 1f)
            val base = ptCount * FLOATS_PER_PARTICLE
            ptFloats[base] = p.x
            ptFloats[base + 1] = p.y
            ptFloats[base + 2] = p.z
            ptFloats[base + 3] = p.r
            ptFloats[base + 4] = p.g
            ptFloats[base + 5] = p.b
            ptFloats[base + 6] = p.a * fade
            ptFloats[base + 7] = p.size * (if (p.size > 24f) 1f + p.life * 0.25f else 1f)
            ptCount++
        }

        if (ptCount > 0) {
            GLES20.glUniform1f(uIsPoint, 1f)
            ptBuf.position(0)
            ptBuf.put(ptFloats, 0, ptCount * FLOATS_PER_PARTICLE)
            ptBuf.position(0)
            bindAndDraw(ptBuf, aPos, aColor, aPointSize, GLES20.GL_POINTS, ptCount)
        }

        // 2. Wind-angled 3D rain streaks
        if (weatherId in setOf("rain", "heavy_rain", "storm")) {
            GLES20.glUniform1f(uIsPoint, 0f)
            GLES20.glLineWidth(2.4f)
            val streakLen = when (weatherId) {
                "storm" -> 1.30f
                "heavy_rain" -> 1.20f
                else -> 0.80f
            }
            val drawRainCount = if (weatherId == "rain") (effRain * 0.72f).toInt().coerceAtLeast(60) else effRain
            val slantX = -(lastWindDriftX * 0.08f).coerceIn(0.10f, 0.56f)
            var vCount = 0
            for (i in 0 until drawRainCount) {
                val x = rainPos[i * 3]
                val y = rainPos[i * 3 + 1]
                val z = rainPos[i * 3 + 2]
                val b0 = vCount * FLOATS_PER_PARTICLE
                lineFloats[b0] = x; lineFloats[b0 + 1] = y; lineFloats[b0 + 2] = z
                lineFloats[b0 + 3] = 0.76f; lineFloats[b0 + 4] = 0.88f; lineFloats[b0 + 5] = 1.0f; lineFloats[b0 + 6] = 0.65f; lineFloats[b0 + 7] = 1f
                val b1 = (vCount + 1) * FLOATS_PER_PARTICLE
                lineFloats[b1] = x + slantX; lineFloats[b1 + 1] = y - streakLen; lineFloats[b1 + 2] = z
                lineFloats[b1 + 3] = 0.76f; lineFloats[b1 + 4] = 0.88f; lineFloats[b1 + 5] = 1.0f; lineFloats[b1 + 6] = 0.14f; lineFloats[b1 + 7] = 1f
                vCount += 2
            }
            lineBuf.position(0)
            lineBuf.put(lineFloats, 0, vCount * FLOATS_PER_PARTICLE)
            lineBuf.position(0)
            bindAndDraw(lineBuf, aPos, aColor, aPointSize, GLES20.GL_LINES, vCount)
        }

        GLES20.glDepthMask(true)
    }

    private fun bindAndDraw(
        buf: FloatBuffer,
        aPos: Int,
        aColor: Int,
        aPointSize: Int,
        mode: Int,
        count: Int
    ) {
        val stride = FLOATS_PER_PARTICLE * 4
        buf.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buf)
        GLES20.glEnableVertexAttribArray(aPos)
        buf.position(3)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, buf)
        GLES20.glEnableVertexAttribArray(aColor)
        buf.position(7)
        GLES20.glVertexAttribPointer(aPointSize, 1, GLES20.GL_FLOAT, false, stride, buf)
        GLES20.glEnableVertexAttribArray(aPointSize)
        GLES20.glDrawArrays(mode, 0, count)
    }
}
