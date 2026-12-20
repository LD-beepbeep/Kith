package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class WeatherForecast(
    val temperatureC: Int,
    val condition: String,
    val precipitationProb: Int,
    val isRainy: Boolean,
    val isCloudy: Boolean,
    val isClear: Boolean,
    val badgeText: String,
    val outdoorHint: String
)

object WeatherService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private data class CacheEntry(
        val forecast: WeatherForecast,
        val fetchedAtMs: Long
    )

    private const val CACHE_TTL_MS = 45 * 60 * 1000L
    private val cache = ConcurrentHashMap<String, CacheEntry>()

    suspend fun getForecast(
        latitude: Double,
        longitude: Double,
        targetEpochMs: Long
    ): WeatherForecast? = withContext(Dispatchers.IO) {
        if (latitude == 0.0 && longitude == 0.0) return@withContext null
        val latKey = String.format(Locale.US, "%.2f", latitude)
        val lngKey = String.format(Locale.US, "%.2f", longitude)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayMs = targetEpochMs.coerceAtLeast(System.currentTimeMillis())
        val dateStr = dateFormat.format(Date(dayMs))
        val cacheKey = "${latKey}_${lngKey}_$dateStr"

        val now = System.currentTimeMillis()
        cache[cacheKey]?.let { entry ->
            if (now - entry.fetchedAtMs < CACHE_TTL_MS) return@withContext entry.forecast
        }

        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latKey&longitude=$lngKey" +
            "&daily=weather_code,temperature_2m_max,precipitation_probability_max" +
            "&timezone=auto&start_date=$dateStr&end_date=$dateStr"

        runCatching {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string() ?: return@runCatching null
                val json = JSONObject(body)
                val daily = json.optJSONObject("daily") ?: return@runCatching null
                val temps = daily.optJSONArray("temperature_2m_max")
                val codes = daily.optJSONArray("weather_code")
                val precip = daily.optJSONArray("precipitation_probability_max")
                if (temps == null || temps.length() == 0) return@runCatching null

                val tempC = temps.optDouble(0, 18.0).roundToInt()
                val code = codes?.optInt(0, 0) ?: 0
                val precipProb = precip?.optInt(0, 0) ?: 0
                val mapped = mapWmoCode(code)
                val rainy = mapped.second || precipProb >= 55
                val hint = when {
                    rainy -> "Good indoor backup day"
                    tempC in 16..27 && mapped.first != "Overcast" -> "Great outdoor weather"
                    tempC < 10 -> "Bring a warm layer"
                    else -> "Mild conditions"
                }
                val forecast = WeatherForecast(
                    temperatureC = tempC,
                    condition = mapped.first,
                    precipitationProb = precipProb,
                    isRainy = rainy,
                    isCloudy = code in listOf(2, 3, 45, 48),
                    isClear = code in listOf(0, 1),
                    badgeText = "${tempC}°C · ${mapped.first}",
                    outdoorHint = hint
                )
                cache[cacheKey] = CacheEntry(forecast, now)
                forecast
            }
        }.getOrNull()
    }

    private fun mapWmoCode(code: Int): Pair<String, Boolean> = when (code) {
        0 -> "Clear" to false
        1 -> "Mostly clear" to false
        2 -> "Partly cloudy" to false
        3 -> "Overcast" to false
        45, 48 -> "Fog" to false
        51, 53, 55, 56, 57 -> "Drizzle" to true
        61, 63, 65, 66, 67 -> "Rain" to true
        71, 73, 75, 77 -> "Snow" to true
        80, 81, 82 -> "Showers" to true
        85, 86 -> "Snow showers" to true
        95, 96, 99 -> "Storm" to true
        else -> "Mild" to false
    }
}
