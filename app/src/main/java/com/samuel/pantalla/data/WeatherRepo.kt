package com.samuel.pantalla.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.samuel.pantalla.ui.components.Es
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

data class DayForecast(val date: LocalDate, val max: Double, val min: Double, val code: Int, val rainChance: Int)
data class HourForecast(val hour: Int, val temp: Double, val code: Int)

data class Weather(
    val city: String,
    val temp: Double,
    val feelsLike: Double,
    val humidity: Int,
    val wind: Double,
    val code: Int,
    val isDay: Boolean,
    val days: List<DayForecast>,
    val hours: List<HourForecast>,
    val updatedAt: Long,
)

/** Clima con Open-Meteo (gratis, sin clave). Usa la ubicación del teléfono; Bogotá si no hay ubicación. */
object WeatherRepo {
    private val _weather = MutableStateFlow<Weather?>(null)
    val weather: StateFlow<Weather?> = _weather
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private const val BOGOTA_LAT = 4.7110
    private const val BOGOTA_LON = -74.0721

    suspend fun refreshIfStale(ctx: Context, maxAgeMs: Long = 20 * 60_000L) {
        val w = _weather.value
        if (w != null && System.currentTimeMillis() - w.updatedAt < maxAgeMs) return
        refresh(ctx)
    }

    @SuppressLint("MissingPermission")
    private fun lastLocation(ctx: Context): Location? {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val lm = ctx.getSystemService(LocationManager::class.java)
        return listOf(LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time }
    }

    suspend fun refresh(ctx: Context): Unit = withContext(Dispatchers.IO) {
        try {
            val loc = lastLocation(ctx)
            val lat = loc?.latitude ?: BOGOTA_LAT
            val lon = loc?.longitude ?: BOGOTA_LON
            val city = if (loc == null) "Bogotá" else runCatching {
                @Suppress("DEPRECATION")
                Geocoder(ctx, Es).getFromLocation(lat, lon, 1)?.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
            }.getOrNull() ?: "Tu ubicación"

            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code,is_day" +
                    "&hourly=temperature_2m,weather_code&forecast_hours=24" +
                    "&daily=temperature_2m_max,temperature_2m_min,weather_code,precipitation_probability_max" +
                    "&timezone=auto&forecast_days=5"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000; readTimeout = 10_000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val j = JSONObject(body)
            val cur = j.getJSONObject("current")
            val daily = j.getJSONObject("daily")
            val hourly = j.getJSONObject("hourly")
            val days = (0 until daily.getJSONArray("time").length()).map { i ->
                DayForecast(
                    date = LocalDate.parse(daily.getJSONArray("time").getString(i)),
                    max = daily.getJSONArray("temperature_2m_max").getDouble(i),
                    min = daily.getJSONArray("temperature_2m_min").getDouble(i),
                    code = daily.getJSONArray("weather_code").getInt(i),
                    rainChance = daily.getJSONArray("precipitation_probability_max").optInt(i, 0),
                )
            }
            val hours = (0 until hourly.getJSONArray("time").length()).map { i ->
                HourForecast(
                    hour = hourly.getJSONArray("time").getString(i).substringAfter('T').substringBefore(':').toInt(),
                    temp = hourly.getJSONArray("temperature_2m").getDouble(i),
                    code = hourly.getJSONArray("weather_code").getInt(i),
                )
            }
            _weather.value = Weather(
                city = city,
                temp = cur.getDouble("temperature_2m"),
                feelsLike = cur.getDouble("apparent_temperature"),
                humidity = cur.getInt("relative_humidity_2m"),
                wind = cur.getDouble("wind_speed_10m"),
                code = cur.getInt("weather_code"),
                isDay = cur.optInt("is_day", 1) == 1,
                days = days,
                hours = hours,
                updatedAt = System.currentTimeMillis(),
            )
            _error.value = null
        } catch (e: Exception) {
            _error.value = "Sin conexión para actualizar el clima"
        }
        Unit
    }

    /** Descripción en español de los códigos WMO que usa Open-Meteo. */
    fun describe(code: Int): String = when (code) {
        0 -> "Despejado"
        1 -> "Mayormente despejado"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55 -> "Llovizna"
        56, 57 -> "Llovizna helada"
        61, 63 -> "Lluvia"
        65 -> "Lluvia fuerte"
        66, 67 -> "Lluvia helada"
        71, 73, 75, 77 -> "Nieve"
        80, 81 -> "Chubascos"
        82 -> "Chubascos fuertes"
        85, 86 -> "Nevadas"
        95 -> "Tormenta"
        96, 99 -> "Tormenta con granizo"
        else -> "—"
    }
}
