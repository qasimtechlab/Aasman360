package com.example.data.repository

import com.example.data.local.CachedWeatherEntity
import com.example.data.local.WeatherDao
import com.example.data.remote.GeocodingApi
import com.example.data.remote.OpenMeteoApi
import com.example.data.remote.OpenMeteoForecastDto
import com.example.data.remote.RainViewerApi
import com.squareup.moshi.Moshi
import java.util.Locale

data class HourlyForecastPoint(
    val isoTime: String,
    val tempC: Double,
    val precipProb: Int,
    val cloudCover: Int,
    val weatherCode: Int,
    val visibilityMeters: Double?
)

data class DailyForecastPoint(
    val date: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val precipProbMax: Int,
    val sunriseIso: String?,
    val sunsetIso: String?
)

data class WeatherReport(
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val currentTempC: Double,
    val apparentTempC: Double,
    val humidityPercent: Int,
    val precipitationMm: Double,
    val cloudCoverPercent: Int,
    val pressureHpa: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val visibilityMeters: Double?,
    val weatherCode: Int,
    val isDay: Boolean,
    val sunriseIso: String?,
    val sunsetIso: String?,
    val hourly: List<HourlyForecastPoint>,
    val daily: List<DailyForecastPoint>,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean,
    val sourceLabel: String = "Open-Meteo Weather Forecast"
)

data class RadarFrame(
    val timestampSeconds: Long,
    val tileTemplateUrl: String,
    val isNowcast: Boolean
)

data class RadarTimeline(
    val frames: List<RadarFrame>,
    val generatedMillis: Long,
    val attribution: String = "RainViewer Weather Radar"
)

data class GeocodingPlace(
    val name: String,
    val admin1: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String
        get() = listOfNotNull(name, admin1?.takeIf { it.isNotBlank() }, country?.takeIf { it.isNotBlank() }).joinToString(", ")
}

class WeatherRepository(
    private val openMeteoApi: OpenMeteoApi,
    private val geocodingApi: GeocodingApi,
    private val rainViewerApi: RainViewerApi,
    private val weatherDao: WeatherDao,
    moshi: Moshi
) {
    private val forecastAdapter = moshi.adapter(OpenMeteoForecastDto::class.java)

    suspend fun fetchWeather(
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false
    ): Result<WeatherReport> {
        val key = String.format(Locale.US, "%.2f,%.2f", latitude, longitude)
        val cached = weatherDao.getByLocationKey(key)
        val now = System.currentTimeMillis()

        if (!forceRefresh && cached != null && (now - cached.cachedAtMillis) < WEATHER_TTL_MS) {
            val dto = runCatching { forecastAdapter.fromJson(cached.payloadJson) }.getOrNull()
            if (dto != null) {
                dto.toDomain(cached.cachedAtMillis, isFromCache = true)?.let { return Result.success(it) }
            }
        }

        return try {
            val dto = openMeteoApi.fetchForecast(latitude, longitude)
            val json = forecastAdapter.toJson(dto)
            weatherDao.upsert(CachedWeatherEntity(key, json, now))
            val report = dto.toDomain(now, isFromCache = false)
                ?: return Result.failure(IllegalStateException("Incomplete weather response"))
            Result.success(report)
        } catch (e: Exception) {
            val dto = cached?.let { runCatching { forecastAdapter.fromJson(it.payloadJson) }.getOrNull() }
            val fallback = dto?.toDomain(cached?.cachedAtMillis ?: now, isFromCache = true)
            if (fallback != null) Result.success(fallback) else Result.failure(e)
        }
    }

    suspend fun fetchRadarTimeline(): Result<RadarTimeline> {
        return try {
            val resp = rainViewerApi.fetchRadarMaps()
            val host = resp.host?.trimEnd('/') ?: "https://tilecache.rainviewer.com"
            val past = resp.radar?.past.orEmpty().map {
                RadarFrame(
                    timestampSeconds = it.time,
                    tileTemplateUrl = "$host${it.path}/256/{z}/{x}/{y}/2/1_1.png",
                    isNowcast = false
                )
            }
            val nowcast = resp.radar?.nowcast.orEmpty().map {
                RadarFrame(
                    timestampSeconds = it.time,
                    tileTemplateUrl = "$host${it.path}/256/{z}/{x}/{y}/2/1_1.png",
                    isNowcast = true
                )
            }
            Result.success(
                RadarTimeline(
                    frames = past + nowcast,
                    generatedMillis = (resp.generated ?: (System.currentTimeMillis() / 1000L)) * 1000L
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchLocations(query: String): Result<List<GeocodingPlace>> {
        val q = query.trim()
        if (q.length < 2) return Result.success(emptyList())
        return try {
            val resp = geocodingApi.searchCity(q)
            val places = resp.results.orEmpty().mapNotNull { item ->
                val name = item.name ?: return@mapNotNull null
                val lat = item.latitude ?: return@mapNotNull null
                val lon = item.longitude ?: return@mapNotNull null
                GeocodingPlace(name, item.admin1, item.country, lat, lon)
            }
            Result.success(places)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun OpenMeteoForecastDto.toDomain(fetchedAt: Long, isFromCache: Boolean): WeatherReport? {
        val c = current ?: return null
        val h = hourly
        val d = daily

        val hourlyList = mutableListOf<HourlyForecastPoint>()
        val times = h?.time.orEmpty()
        for (i in times.indices.take(24)) {
            hourlyList.add(
                HourlyForecastPoint(
                    isoTime = times[i],
                    tempC = h?.temperature2m?.getOrNull(i) ?: c.temperature2m ?: 0.0,
                    precipProb = h?.precipitationProbability?.getOrNull(i) ?: 0,
                    cloudCover = h?.cloudCover?.getOrNull(i) ?: 0,
                    weatherCode = h?.weatherCode?.getOrNull(i) ?: (c.weatherCode ?: 0),
                    visibilityMeters = h?.visibility?.getOrNull(i)
                )
            )
        }

        val dailyList = mutableListOf<DailyForecastPoint>()
        val dates = d?.time.orEmpty()
        for (i in dates.indices) {
            dailyList.add(
                DailyForecastPoint(
                    date = dates[i],
                    weatherCode = d?.weatherCode?.getOrNull(i) ?: 0,
                    tempMaxC = d?.tempMax?.getOrNull(i) ?: 0.0,
                    tempMinC = d?.tempMin?.getOrNull(i) ?: 0.0,
                    precipProbMax = d?.precipProbMax?.getOrNull(i) ?: 0,
                    sunriseIso = d?.sunrise?.getOrNull(i),
                    sunsetIso = d?.sunset?.getOrNull(i)
                )
            )
        }

        return WeatherReport(
            latitude = latitude ?: 0.0,
            longitude = longitude ?: 0.0,
            timezone = timezone ?: "UTC",
            currentTempC = c.temperature2m ?: 0.0,
            apparentTempC = c.apparentTemperature ?: (c.temperature2m ?: 0.0),
            humidityPercent = c.humidity ?: 0,
            precipitationMm = c.precipitation ?: 0.0,
            cloudCoverPercent = c.cloudCover ?: 0,
            pressureHpa = c.pressureMsl ?: 1013.25,
            windSpeedKmh = c.windSpeed10m ?: 0.0,
            windDirectionDeg = c.windDirection10m ?: 0,
            visibilityMeters = c.visibility,
            weatherCode = c.weatherCode ?: 0,
            isDay = (c.isDay ?: 1) == 1,
            sunriseIso = dailyList.firstOrNull()?.sunriseIso,
            sunsetIso = dailyList.firstOrNull()?.sunsetIso,
            hourly = hourlyList,
            daily = dailyList,
            fetchedAtMillis = fetchedAt,
            isFromCache = isFromCache
        )
    }

    companion object {
        private const val WEATHER_TTL_MS = 15 * 60_000L

        fun wmoCodeDescription(code: Int): String = when (code) {
            0 -> "Clear Sky"
            1 -> "Mainly Clear"
            2 -> "Partly Cloudy"
            3 -> "Overcast"
            45, 48 -> "Fog"
            51, 53, 55 -> "Drizzle"
            61, 63, 65 -> "Rain"
            66, 67 -> "Freezing Rain"
            71, 73, 75 -> "Snowfall"
            77 -> "Snow Grains"
            80, 81, 82 -> "Rain Showers"
            85, 86 -> "Snow Showers"
            95 -> "Thunderstorm"
            96, 99 -> "Severe Thunderstorm"
            else -> "Variable Sky"
        }

        fun skyObservingQuality(cloudCoverPercent: Int): String = when {
            cloudCoverPercent <= 15 -> "Excellent Observing"
            cloudCoverPercent <= 35 -> "Good Observing"
            cloudCoverPercent <= 65 -> "Partial Cloud Obstruction"
            else -> "Cloudy / Poor Visibility"
        }
    }
}
