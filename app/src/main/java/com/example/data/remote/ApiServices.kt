package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OmmDto(
    @Json(name = "OBJECT_NAME") val objectName: String? = null,
    @Json(name = "OBJECT_ID") val objectId: String? = null,
    @Json(name = "EPOCH") val epoch: String? = null,
    @Json(name = "MEAN_MOTION") val meanMotion: Double? = null,
    @Json(name = "ECCENTRICITY") val eccentricity: Double? = null,
    @Json(name = "INCLINATION") val inclination: Double? = null,
    @Json(name = "RA_OF_ASC_NODE") val raOfAscNode: Double? = null,
    @Json(name = "ARG_OF_PERICENTER") val argOfPericenter: Double? = null,
    @Json(name = "MEAN_ANOMALY") val meanAnomaly: Double? = null,
    @Json(name = "EPHEMERIS_TYPE") val ephemerisType: Int? = null,
    @Json(name = "CLASSIFICATION_TYPE") val classificationType: String? = null,
    @Json(name = "NORAD_CAT_ID") val noradCatId: Int? = null,
    @Json(name = "ELEMENT_SET_NO") val elementSetNo: Int? = null,
    @Json(name = "REV_AT_EPOCH") val revAtEpoch: Int? = null,
    @Json(name = "BSTAR") val bstar: Double? = null,
    @Json(name = "MEAN_MOTION_DOT") val meanMotionDot: Double? = null,
    @Json(name = "MEAN_MOTION_DDOT") val meanMotionDdot: Double? = null
)

interface CelesTrakApi {
    @GET("NORAD/elements/gp.php")
    suspend fun fetchGroupOmm(
        @Query("GROUP") group: String,
        @Query("FORMAT") format: String = "json"
    ): List<OmmDto>

    @GET("NORAD/elements/gp.php")
    suspend fun fetchByCatNr(
        @Query("CATNR") catNr: Int,
        @Query("FORMAT") format: String = "json"
    ): List<OmmDto>
}

@JsonClass(generateAdapter = true)
data class AdsbAircraftDto(
    @Json(name = "hex") val hex: String? = null,
    @Json(name = "flight") val flight: String? = null,
    @Json(name = "r") val registration: String? = null,
    @Json(name = "t") val aircraftType: String? = null,
    @Json(name = "desc") val description: String? = null,
    @Json(name = "lat") val lat: Double? = null,
    @Json(name = "lon") val lon: Double? = null,
    @Json(name = "alt_baro") val altBaro: Any? = null,
    @Json(name = "alt_geom") val altGeom: Int? = null,
    @Json(name = "gs") val groundSpeed: Double? = null,
    @Json(name = "track") val track: Double? = null,
    @Json(name = "baro_rate") val baroRate: Int? = null,
    @Json(name = "squawk") val squawk: String? = null,
    @Json(name = "seen") val seen: Double? = null,
    @Json(name = "seen_pos") val seenPos: Double? = null
)

@JsonClass(generateAdapter = true)
data class AdsbResponseDto(
    @Json(name = "msg") val msg: String? = null,
    @Json(name = "now") val now: Long? = null,
    @Json(name = "total") val total: Int? = null,
    @Json(name = "ac") val aircraft: List<AdsbAircraftDto>? = null
)

interface AdsbLolApi {
    @GET("v2/lat/{lat}/lon/{lon}/dist/{dist}")
    suspend fun fetchNearbyAircraft(
        @Path("lat") lat: Double,
        @Path("lon") lon: Double,
        @Path("dist") distanceNm: Int = 250
    ): AdsbResponseDto

    @GET("v2/callsign/{callsign}")
    suspend fun searchByCallsign(
        @Path("callsign") callsign: String
    ): AdsbResponseDto

    @GET("v2/icao/{hex}")
    suspend fun searchByHex(
        @Path("hex") hex: String
    ): AdsbResponseDto
}

@JsonClass(generateAdapter = true)
data class OpenMeteoCurrentDto(
    @Json(name = "time") val time: String? = null,
    @Json(name = "temperature_2m") val temperature2m: Double? = null,
    @Json(name = "apparent_temperature") val apparentTemperature: Double? = null,
    @Json(name = "relative_humidity_2m") val humidity: Int? = null,
    @Json(name = "precipitation") val precipitation: Double? = null,
    @Json(name = "cloud_cover") val cloudCover: Int? = null,
    @Json(name = "pressure_msl") val pressureMsl: Double? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double? = null,
    @Json(name = "wind_direction_10m") val windDirection10m: Int? = null,
    @Json(name = "visibility") val visibility: Double? = null,
    @Json(name = "weather_code") val weatherCode: Int? = null,
    @Json(name = "is_day") val isDay: Int? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoHourlyDto(
    @Json(name = "time") val time: List<String>? = null,
    @Json(name = "temperature_2m") val temperature2m: List<Double?>? = null,
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int?>? = null,
    @Json(name = "cloud_cover") val cloudCover: List<Int?>? = null,
    @Json(name = "weather_code") val weatherCode: List<Int?>? = null,
    @Json(name = "visibility") val visibility: List<Double?>? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoDailyDto(
    @Json(name = "time") val time: List<String>? = null,
    @Json(name = "weather_code") val weatherCode: List<Int?>? = null,
    @Json(name = "temperature_2m_max") val tempMax: List<Double?>? = null,
    @Json(name = "temperature_2m_min") val tempMin: List<Double?>? = null,
    @Json(name = "precipitation_probability_max") val precipProbMax: List<Int?>? = null,
    @Json(name = "sunrise") val sunrise: List<String?>? = null,
    @Json(name = "sunset") val sunset: List<String?>? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastDto(
    @Json(name = "latitude") val latitude: Double? = null,
    @Json(name = "longitude") val longitude: Double? = null,
    @Json(name = "timezone") val timezone: String? = null,
    @Json(name = "current") val current: OpenMeteoCurrentDto? = null,
    @Json(name = "hourly") val hourly: OpenMeteoHourlyDto? = null,
    @Json(name = "daily") val daily: OpenMeteoDailyDto? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "latitude") val latitude: Double? = null,
    @Json(name = "longitude") val longitude: Double? = null,
    @Json(name = "country") val country: String? = null,
    @Json(name = "admin1") val admin1: String? = null,
    @Json(name = "timezone") val timezone: String? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResponseDto(
    @Json(name = "results") val results: List<GeocodingResultDto>? = null
)

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun fetchForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,visibility,weather_code,is_day",
        @Query("hourly") hourly: String = "temperature_2m,precipitation_probability,cloud_cover,weather_code,visibility",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): OpenMeteoForecastDto
}

interface GeocodingApi {
    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") query: String,
        @Query("count") count: Int = 10,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponseDto
}

@JsonClass(generateAdapter = true)
data class RainViewerFrameDto(
    @Json(name = "time") val time: Long = 0L,
    @Json(name = "path") val path: String = ""
)

@JsonClass(generateAdapter = true)
data class RainViewerRadarDto(
    @Json(name = "past") val past: List<RainViewerFrameDto>? = null,
    @Json(name = "nowcast") val nowcast: List<RainViewerFrameDto>? = null
)

@JsonClass(generateAdapter = true)
data class RainViewerResponseDto(
    @Json(name = "version") val version: String? = null,
    @Json(name = "generated") val generated: Long? = null,
    @Json(name = "host") val host: String? = null,
    @Json(name = "radar") val radar: RainViewerRadarDto? = null
)

interface RainViewerApi {
    @GET("public/weather-maps.json")
    suspend fun fetchRadarMaps(): RainViewerResponseDto
}
