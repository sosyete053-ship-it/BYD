package com.example.data.network

import android.util.Log
import com.example.data.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "WeatherRepository"

class WeatherRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWeatherForCity(city: String): Result<WeatherInfo> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(city.trim(), "UTF-8")
            val geoReq = Request.Builder()
                .url("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=tr&format=json")
                .build()
            val (lat, lon, resolvedName) = client.newCall(geoReq).execute().use { res ->
                if (!res.isSuccessful) throw IllegalStateException("Şehir bulunamadı (HTTP ${res.code}).")
                val arr = JSONObject(res.body?.string().orEmpty()).optJSONArray("results")
                    ?: throw IllegalStateException("$city için hava durumu konumu bulunamadı.")
                if (arr.length() == 0) throw IllegalStateException("$city bulunamadı.")
                val first = arr.getJSONObject(0)
                Triple(first.getDouble("latitude"), first.getDouble("longitude"), first.optString("name", city))
            }
            fetchWeatherForCoords(lat, lon, resolvedName)
        } catch (e: Exception) {
            Log.e(TAG, "City weather failed for $city", e)
            Result.failure(e)
        }
    }

    suspend fun fetchWeatherForCoords(
        latitude: Double,
        longitude: Double,
        label: String
    ): Result<WeatherInfo> = withContext(Dispatchers.IO) {
        try {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto",
                latitude, longitude
            )
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext Result.failure(IllegalStateException("Hava durumu servisi yanıt vermedi."))
                val cur = JSONObject(res.body?.string().orEmpty()).getJSONObject("current")
                val code = cur.optInt("weather_code", -1)
                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                Result.success(
                    WeatherInfo(
                        city = label,
                        temperatureC = cur.optDouble("temperature_2m"),
                        apparentTempC = cur.optDouble("apparent_temperature"),
                        windSpeedKmh = cur.optDouble("wind_speed_10m"),
                        conditionText = weatherCodeToTurkish(code),
                        updatedAtLabel = timeStr
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Weather fetch failed", e)
            Result.failure(e)
        }
    }

    private fun weatherCodeToTurkish(code: Int): String = when (code) {
        0 -> "Açık"
        1, 2 -> "Parçalı Bulutlu"
        3 -> "Kapalı"
        45, 48 -> "Sisli"
        51, 53, 55 -> "Çisenti"
        61, 63, 65 -> "Yağmurlu"
        71, 73, 75 -> "Karlı"
        80, 81, 82 -> "Sağanak Yağışlı"
        95, 96, 99 -> "Gökgürültülü Fırtına"
        else -> "Güncel Hava"
    }
}
