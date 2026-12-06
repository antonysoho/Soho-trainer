package com.example.services

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.data.model.WeatherCondition
import com.example.data.model.WeatherSnapshot
import java.net.URLEncoder
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class WeatherService(private val context: Context) {

  private val client = OkHttpClient()

  fun hasCoarseLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED

  fun defaultCityFromTimezone(): Triple<String, Double, Double> {
    val tz = TimeZone.getDefault().id
    return when {
      tz.contains("Moscow", ignoreCase = true) -> Triple("Москва", 55.7558, 37.6173)
      tz.contains("London", ignoreCase = true) -> Triple("Soho · London", 51.5136, -0.1365)
      tz.contains("New_York", ignoreCase = true) -> Triple("SoHo · NYC", 40.7233, -74.0030)
      tz.contains("Tokyo", ignoreCase = true) -> Triple("Tokyo", 35.6762, 139.6503)
      tz.contains("Paris", ignoreCase = true) -> Triple("Paris", 48.8566, 2.3522)
      tz.contains("Berlin", ignoreCase = true) -> Triple("Berlin", 52.5200, 13.4050)
      tz.contains("Los_Angeles", ignoreCase = true) -> Triple("Los Angeles", 34.0522, -118.2437)
      else -> Triple("Soho · London", 51.5136, -0.1365)
    }
  }

  suspend fun fetchWeatherForCoordinates(
    lat: Double,
    lon: Double,
    cityLabel: String,
    isCustomLocation: Boolean,
  ): Result<WeatherSnapshot> =
    withContext(Dispatchers.IO) {
      runCatching {
        val url =
          "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto"
        val req = Request.Builder().url(url).header("User-Agent", "SohoPokemonTrainer/1.0").build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) error("Ошибка сервиса погоды (${resp.code})")
          val body = resp.body?.string() ?: error("Пустой ответ погоды")
          val root = JSONObject(body)
          val current = root.getJSONObject("current")
          val temp = current.getDouble("temperature_2m").toFloat()
          val code = current.getInt("weather_code")
          WeatherSnapshot(
            cityName = cityLabel,
            latitude = lat,
            longitude = lon,
            tempCelsius = temp,
            condition = mapWmoCode(code),
            weatherCode = code,
            updatedAtMillis = System.currentTimeMillis(),
            isCustomLocation = isCustomLocation,
          )
        }
      }
    }

  suspend fun searchCityAndFetchWeather(cityQuery: String): Result<WeatherSnapshot> =
    withContext(Dispatchers.IO) {
      val trimmed = cityQuery.trim()
      if (trimmed.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Введите название города"))
      runCatching {
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=ru&format=json"
        val req = Request.Builder().url(geoUrl).header("User-Agent", "SohoPokemonTrainer/1.0").build()
        val (name, lat, lon) =
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Не удалось найти город (${resp.code})")
            val body = resp.body?.string() ?: error("Город не найден")
            val json = JSONObject(body)
            val results = json.optJSONArray("results")
            if (results == null || results.length() == 0) error("Город «$trimmed» не найден")
            val first = results.getJSONObject(0)
            val label = first.optString("name", trimmed)
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            Triple(label, lat, lon)
          }
        fetchWeatherForCoordinates(lat, lon, name, isCustomLocation = true).getOrThrow()
      }
    }

  @SuppressLint("MissingPermission")
  suspend fun fetchWeatherByDeviceLocation(): Result<WeatherSnapshot> {
    if (!hasCoarseLocationPermission()) {
      return Result.failure(SecurityException("Нет разрешения на геолокацию"))
    }
    return withContext(Dispatchers.IO) {
      runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
          ?: error("Служба геолокации недоступна")
        val loc =
          lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            ?: error("Координаты пока не определены, введите город вручную")
        fetchWeatherForCoordinates(
          lat = loc.latitude,
          lon = loc.longitude,
          cityLabel = "Моё место",
          isCustomLocation = true,
        ).getOrThrow()
      }
    }
  }

  suspend fun refreshWeather(current: WeatherSnapshot): WeatherSnapshot {
    val (lat, lon, name) =
      if (current.isCustomLocation) {
        Triple(current.latitude, current.longitude, current.cityName)
      } else {
        val def = defaultCityFromTimezone()
        Triple(def.second, def.third, def.first)
      }
    return fetchWeatherForCoordinates(lat, lon, name, current.isCustomLocation).getOrElse { current }
  }

  companion object {
    fun mapWmoCode(code: Int): WeatherCondition =
      when (code) {
        0, 1 -> WeatherCondition.CLEAR
        2, 3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.STORM
        else -> WeatherCondition.CLOUDY
      }
  }
}
