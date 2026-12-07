package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class HourlyForecastItem(
    val timeLabel: String,
    val tempC: Double,
    val rainProbabilityPct: Int,
    val rainMm: Double
)

data class DailyForecastItem(
    val dateLabel: String,
    val maxTempC: Double,
    val minTempC: Double,
    val rainProbabilityPct: Int,
    val estimatedRainMm: Double
)

data class WeatherSnapshot(
    val villageName: String,
    val latitude: Double,
    val longitude: Double,
    val currentTempC: Double,
    val feelsLikeC: Double,
    val minTempC: Double,
    val maxTempC: Double,
    val humidityPct: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val precipitationProbPct: Int,
    val estimatedRainMm: Double,
    val weatherConditionText: String,
    val hourlyForecast: List<HourlyForecastItem>,
    val sevenDayForecast: List<DailyForecastItem>,
    val sourceAttribution: String,
    val fetchedAtIst: String,
    val isStaleCached: Boolean = false,
    val warningBanner: String? = null
)

class WeatherRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val memoryCache = mutableMapOf<String, Pair<Long, WeatherSnapshot>>()
    private val cacheTtlMs = 15 * 60 * 1000L // 15 minutes

    suspend fun fetchVillageWeather(village: VillageLocation, forceRefresh: Boolean = false): Result<WeatherSnapshot> =
        withContext(Dispatchers.IO) {
            val cached = memoryCache[village.nameEn]
            val nowMs = System.currentTimeMillis()
            if (!forceRefresh && cached != null && (nowMs - cached.first) < cacheTtlMs) {
                return@withContext Result.success(cached.second)
            }

            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${village.latitude}&longitude=${village.longitude}" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m,wind_direction_10m" +
                "&hourly=temperature_2m,precipitation_probability,precipitation" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max" +
                "&timezone=Asia%2FKolkata"

            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SiwanConnect-Android/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Open-Meteo HTTP ${response.code}")
                    }
                    val bodyStr = response.body?.string()
                        ?: throw IllegalStateException("Empty weather response")
                    val json = JSONObject(bodyStr)
                    val current = json.getJSONObject("current")
                    val hourly = json.getJSONObject("hourly")
                    val daily = json.getJSONObject("daily")

                    val currentTemp = current.optDouble("temperature_2m", 24.0)
                    val feelsLike = current.optDouble("apparent_temperature", currentTemp)
                    val humidity = current.optInt("relative_humidity_2m", 55)
                    val windSpeed = current.optDouble("wind_speed_10m", 8.0)
                    val windDir = current.optInt("wind_direction_10m", 90)
                    val currentPrecip = current.optDouble("precipitation", 0.0)
                    val weatherCode = current.optInt("weather_code", 0)

                    val dailyMaxArr = daily.getJSONArray("temperature_2m_max")
                    val dailyMinArr = daily.getJSONArray("temperature_2m_min")
                    val dailyRainSumArr = daily.getJSONArray("precipitation_sum")
                    val dailyRainProbArr = daily.getJSONArray("precipitation_probability_max")
                    val dailyTimeArr = daily.getJSONArray("time")

                    val todayMax = if (dailyMaxArr.length() > 0) dailyMaxArr.optDouble(0, currentTemp + 3) else currentTemp + 3
                    val todayMin = if (dailyMinArr.length() > 0) dailyMinArr.optDouble(0, currentTemp - 5) else currentTemp - 5
                    val todayRainProb = if (dailyRainProbArr.length() > 0) dailyRainProbArr.optInt(0, 0) else 0

                    val hourlyTimes = hourly.getJSONArray("time")
                    val hourlyTemps = hourly.getJSONArray("temperature_2m")
                    val hourlyProbs = hourly.getJSONArray("precipitation_probability")
                    val hourlyPrecip = hourly.getJSONArray("precipitation")

                    val hourlyList = mutableListOf<HourlyForecastItem>()
                    val maxHours = minOf(12, hourlyTimes.length())
                    for (i in 0 until maxHours) {
                        val rawTime = hourlyTimes.optString(i, "")
                        val shortTime = if (rawTime.contains("T")) rawTime.substringAfter("T") else rawTime
                        hourlyList.add(
                            HourlyForecastItem(
                                timeLabel = shortTime,
                                tempC = hourlyTemps.optDouble(i, currentTemp),
                                rainProbabilityPct = hourlyProbs.optInt(i, 0),
                                rainMm = hourlyPrecip.optDouble(i, 0.0)
                            )
                        )
                    }

                    val dailyList = mutableListOf<DailyForecastItem>()
                    val maxDays = minOf(7, dailyTimeArr.length())
                    for (i in 0 until maxDays) {
                        val isoDate = dailyTimeArr.optString(i, "")
                        val formattedDate = formatIsoDateToIndian(isoDate)
                        dailyList.add(
                            DailyForecastItem(
                                dateLabel = formattedDate,
                                maxTempC = dailyMaxArr.optDouble(i, 28.0),
                                minTempC = dailyMinArr.optDouble(i, 15.0),
                                rainProbabilityPct = dailyRainProbArr.optInt(i, 0),
                                estimatedRainMm = dailyRainSumArr.optDouble(i, 0.0)
                            )
                        )
                    }

                    val warning = buildWeatherWarning(todayMax, windSpeed, todayRainProb, currentPrecip)
                    val sdf = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.forLanguageTag("en-IN")).apply {
                        timeZone = TimeZone.getTimeZone("Asia/Kolkata")
                    }

                    val snapshot = WeatherSnapshot(
                        villageName = village.nameEn,
                        latitude = village.latitude,
                        longitude = village.longitude,
                        currentTempC = currentTemp,
                        feelsLikeC = feelsLike,
                        minTempC = todayMin,
                        maxTempC = todayMax,
                        humidityPct = humidity,
                        windSpeedKmh = windSpeed,
                        windDirectionDeg = windDir,
                        precipitationProbPct = todayRainProb,
                        estimatedRainMm = currentPrecip,
                        weatherConditionText = describeWmoCode(weatherCode),
                        hourlyForecast = hourlyList,
                        sevenDayForecast = dailyList,
                        sourceAttribution = "Open-Meteo Grid Forecast (${village.latitude}, ${village.longitude}) • Model Estimate, Not Observed Village Rain Gauge",
                        fetchedAtIst = "${sdf.format(Date())} IST",
                        isStaleCached = false,
                        warningBanner = warning
                    )
                    memoryCache[village.nameEn] = nowMs to snapshot
                    Result.success(snapshot)
                }
            } catch (e: Exception) {
                if (cached != null) {
                    Result.success(cached.second.copy(isStaleCached = true))
                } else {
                    Result.failure(e)
                }
            }
        }

    private fun formatIsoDateToIndian(iso: String): String {
        val parts = iso.split("-")
        return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else iso
    }

    private fun buildWeatherWarning(maxTemp: Double, windKmh: Double, rainProb: Int, rainMm: Double): String? {
        return when {
            maxTemp >= 40.0 -> "Heatwave Advisory: High daytime temperature (${maxTemp}°C). Irrigate crops in evening and avoid afternoon fieldwork."
            rainProb >= 65 || rainMm >= 5.0 -> "Rainfall Alert: ${rainProb}% probability of rain. Protect harvested grain & postpone fertilizer spraying."
            windKmh >= 30.0 -> "Strong Wind Alert (${windKmh} km/h): Avoid tall crop irrigation to prevent lodging (फसल गिरने से बचाएं)."
            else -> null
        }
    }

    private fun describeWmoCode(code: Int): String = when (code) {
        0 -> "Clear Sky (साफ़ आसमान)"
        1, 2, 3 -> "Partly Cloudy (हल्के बादल)"
        45, 48 -> "Fog / Mist (कोहरा)"
        51, 53, 55, 61, 63, 65 -> "Rain Showers (बारिश)"
        80, 81, 82 -> "Heavy Rain Showers (तेज़ बारिश)"
        95, 96, 99 -> "Thunderstorm (मेघगर्जन / आंधी)"
        else -> "Fair Weather (सामान्य मौसम)"
    }
}
