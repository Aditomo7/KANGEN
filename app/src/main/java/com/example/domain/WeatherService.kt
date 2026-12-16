package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class WeatherConditionKind {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    STORM
}

data class LocalWeatherInfo(
    val temperatureC: Int,
    val labelId: String,
    val kind: WeatherConditionKind,
    val isDay: Boolean,
    val fetchedAtMs: Long = System.currentTimeMillis()
)

/**
 * Fetches live local weather conditions using Open-Meteo (free, zero API key required)
 * with a lightweight 10-minute spatial cache (~2 km grid) so the map HUD stays snappy.
 */
object WeatherService {

    private const val CACHE_TTL_MS = 10 * 60 * 1000L

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_1_1))
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val cache = ConcurrentHashMap<String, LocalWeatherInfo>()

    suspend fun fetchWeather(lat: Double, lon: Double): LocalWeatherInfo? =
        withContext(Dispatchers.IO) {
            val gridKey = String.format(Locale.US, "%.2f,%.2f", lat, lon)
            val now = System.currentTimeMillis()
            cache[gridKey]?.let { cached ->
                if (now - cached.fetchedAtMs < CACHE_TTL_MS) {
                    return@withContext cached
                }
            }

            try {
                val url = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day&timezone=auto",
                    lat,
                    lon
                )
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "KANGEN-Android/1.0")
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext cache[gridKey]
                    val body = resp.body?.string() ?: return@withContext cache[gridKey]
                    val current = JSONObject(body).optJSONObject("current") ?: return@withContext cache[gridKey]
                    val temp = current.optDouble("temperature_2m", Double.NaN)
                    if (temp.isNaN()) return@withContext cache[gridKey]
                    val code = current.optInt("weather_code", 0)
                    val isDay = current.optInt("is_day", 1) == 1
                    val (label, kind) = mapWmoCode(code, isDay)
                    val info = LocalWeatherInfo(
                        temperatureC = temp.roundToInt(),
                        labelId = label,
                        kind = kind,
                        isDay = isDay,
                        fetchedAtMs = now
                    )
                    cache[gridKey] = info
                    info
                }
            } catch (_: Exception) {
                cache[gridKey]
            }
        }

    private fun mapWmoCode(code: Int, isDay: Boolean): Pair<String, WeatherConditionKind> = when (code) {
        0 -> if (isDay) "Cerah" to WeatherConditionKind.CLEAR_DAY else "Cerah" to WeatherConditionKind.CLEAR_NIGHT
        1, 2 -> "Cerah berawan" to WeatherConditionKind.PARTLY_CLOUDY
        3 -> "Berawan" to WeatherConditionKind.CLOUDY
        45, 48 -> "Berkabut" to WeatherConditionKind.FOG
        51, 53, 55, 56, 57 -> "Gerimis" to WeatherConditionKind.RAIN
        61, 63, 80, 81 -> "Hujan" to WeatherConditionKind.RAIN
        65, 66, 67, 82 -> "Hujan deras" to WeatherConditionKind.RAIN
        71, 73, 75, 77, 85, 86 -> "Salju" to WeatherConditionKind.CLOUDY
        95, 96, 99 -> "Badai petir" to WeatherConditionKind.STORM
        else -> "Berawan" to WeatherConditionKind.CLOUDY
    }
}
