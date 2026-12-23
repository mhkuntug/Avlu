package com.example.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.data.model.FarmWeather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WeatherSnapshot(
    val weather: FarmWeather,
    val temperatureC: Double,
    val cityLabel: String,
    val windSpeedKmh: Double = 8.0
)

object WeatherService {
    suspend fun fetchCurrentWeather(
        lat: Double,
        lon: Double,
        cityLabel: String
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        try {
            val urlStr = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=weather_code,temperature_2m,wind_speed_10m&timezone=auto"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Hava durumu alınamadı ($code)"))
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val current = json.getJSONObject("current")
                val wmoCode = current.optInt("weather_code", 0)
                val tempC = current.optDouble("temperature_2m", 18.0)
                val windKmh = current.optDouble("wind_speed_10m", 8.0)
                val effectiveWeather = resolveWeatherFromWmo(wmoCode, windKmh)
                Result.success(
                    WeatherSnapshot(
                        weather = effectiveWeather,
                        temperatureC = tempC,
                        cityLabel = cityLabel,
                        windSpeedKmh = windKmh
                    )
                )
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getLastCoarseCoordinates(context: Context): Pair<Double, Double>? {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        return try {
            val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            loc?.let { Pair(it.latitude, it.longitude) }
        } catch (_: SecurityException) {
            null
        }
    }

    internal fun resolveWeatherFromWmo(code: Int, windKmh: Double): FarmWeather {
        val baseWeather = mapWmoCode(code)
        return when {
            windKmh >= FarmWeather.STRONG_WIND_KMH &&
                (baseWeather == FarmWeather.SUNNY || baseWeather == FarmWeather.CLOUDY) -> FarmWeather.WINDY
            else -> baseWeather
        }
    }

    internal fun mapWmoCode(code: Int): FarmWeather = when (code) {
        0, 1 -> FarmWeather.SUNNY
        2, 3, 45, 48 -> FarmWeather.CLOUDY
        51, 53, 55, 56, 57, 61, 66, 80 -> FarmWeather.RAIN
        63, 65, 67, 81, 82 -> FarmWeather.HEAVY_RAIN
        71, 73, 75, 77, 85, 86 -> FarmWeather.SNOW
        95, 96, 99 -> FarmWeather.STORM
        else -> FarmWeather.SUNNY
    }
}
