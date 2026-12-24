package com.sneezerray.search.data.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.sneezerray.search.data.local.WeatherCacheEntity
import com.sneezerray.search.data.local.WeatherDao
import com.sneezerray.search.data.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Local-only weather fetcher using Open-Meteo. Reads Android's last known coarse location
 * and never starts active location tracking or requests fine location.
 */
class WeatherRepository(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val weatherDao: WeatherDao
) {
    val hasCoarseLocationPermission: Boolean
        get() = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun lastCoarseLocation(): Location? {
        if (!hasCoarseLocationPermission) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        return runCatching {
            listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .mapNotNull { provider ->
                    runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
                }
                .maxByOrNull { it.accuracy }
        }.getOrNull()
    }

    suspend fun refreshWeather(force: Boolean = false): Result<WeatherSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cached = weatherDao.getWeatherOnce()
                if (!force && cached != null && System.currentTimeMillis() - cached.updatedAt < CACHE_TTL_MS) {
                    return@runCatching cached.toSnapshot()
                }
                val location = lastCoarseLocation()
                    ?: throw IllegalStateException("Coarse location is not available yet")
                // Round to ~0.1 degree (~11 km) before contacting Open-Meteo.
                val lat = (location.latitude * 10).roundToInt() / 10.0
                val lon = (location.longitude * 10).roundToInt() / 10.0
                val url = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code" +
                    "&timezone=auto"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SearchBrowser/2.0 (+https://github.com/sneezerray/search)")
                    .build()
                val body = httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IllegalStateException("Weather service unavailable")
                    response.body?.string().orEmpty()
                }
                val current = JSONObject(body).getJSONObject("current")
                val snapshot = WeatherSnapshot(
                    temperatureC = current.getDouble("temperature_2m").toFloat(),
                    apparentTemperatureC = current.getDouble("apparent_temperature").toFloat(),
                    humidityPercent = current.getInt("relative_humidity_2m"),
                    weatherCode = current.getInt("weather_code"),
                    placeLabel = "Approximate area (${lat}, ${lon})",
                    updatedAt = System.currentTimeMillis()
                )
                weatherDao.upsert(snapshot.toEntity())
                snapshot
            }
        }

    suspend fun cachedSnapshot(): WeatherSnapshot? = weatherDao.getWeatherOnce()?.toSnapshot()

    private fun WeatherCacheEntity.toSnapshot() = WeatherSnapshot(
        temperatureC = temperatureC,
        apparentTemperatureC = apparentTemperatureC,
        humidityPercent = humidityPercent,
        weatherCode = weatherCode,
        placeLabel = placeLabel,
        updatedAt = updatedAt
    )

    private fun WeatherSnapshot.toEntity() = WeatherCacheEntity(
        temperatureC = temperatureC,
        apparentTemperatureC = apparentTemperatureC,
        humidityPercent = humidityPercent,
        weatherCode = weatherCode,
        placeLabel = placeLabel,
        updatedAt = updatedAt
    )

    companion object {
        private const val CACHE_TTL_MS = 45L * 60L * 1000L
    }
}
