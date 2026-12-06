package com.example.data.repository

import com.example.data.remote.AdsbAircraftDto
import com.example.data.remote.AdsbLolApi
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import kotlin.math.abs

data class AircraftState(
    val hex: String,
    val callsign: String?,
    val registration: String?,
    val aircraftType: String?,
    val description: String?,
    val latitude: Double,
    val longitude: Double,
    val altitudeFeet: Int?,
    val isOnGround: Boolean,
    val groundSpeedKnots: Double?,
    val trackDeg: Double?,
    val verticalRateFpm: Int?,
    val squawk: String?,
    val seenSecondsAgo: Double?,
    val snapshotTimestampMillis: Long,
    val dataSource: String = "adsb.lol v2 Open Data"
)

data class AircraftFeedResult(
    val aircraft: List<AircraftState>,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean,
    val statusNote: String? = null
)

/**
 * Integrates api.adsb.lol v2 with rate-limit protection, 15s throttling, and zero invented fields.
 */
class AircraftRepository(private val adsbApi: AdsbLolApi) {
    private val mutex = Mutex()
    private var lastFetchMillis = 0L
    private var lastLat = Double.NaN
    private var lastLon = Double.NaN
    private var lastDist = 0
    private var lastFeed: List<AircraftState> = emptyList()
    private var backoffUntilMillis = 0L

    // Track observed in-session positions only when genuinely received from the feed
    private val positionHistory = mutableMapOf<String, MutableList<Pair<Double, Double>>>()

    fun getObservedTrackHistory(hex: String): List<Pair<Double, Double>> =
        positionHistory[hex.lowercase()]?.toList().orEmpty()

    suspend fun fetchNearby(
        lat: Double,
        lon: Double,
        radiusNm: Int = 200,
        forceRefresh: Boolean = false
    ): Result<AircraftFeedResult> = mutex.withLock {
        val now = System.currentTimeMillis()
        if (now < backoffUntilMillis && lastFeed.isNotEmpty()) {
            return Result.success(
                AircraftFeedResult(
                    aircraft = lastFeed,
                    fetchedAtMillis = lastFetchMillis,
                    isFromCache = true,
                    statusNote = "Rate limit cooldown active. Showing recent cached aircraft."
                )
            )
        }

        val sameArea = !lastLat.isNaN() && abs(lastLat - lat) < 0.25 && abs(lastLon - lon) < 0.25 && lastDist == radiusNm
        if (!forceRefresh && sameArea && (now - lastFetchMillis) < MIN_REFRESH_INTERVAL_MS && lastFeed.isNotEmpty()) {
            return Result.success(
                AircraftFeedResult(
                    aircraft = lastFeed,
                    fetchedAtMillis = lastFetchMillis,
                    isFromCache = true
                )
            )
        }

        return try {
            val response = adsbApi.fetchNearbyAircraft(lat, lon, radiusNm.coerceIn(10, 250))
            val ts = response.now ?: now
            val mapped = response.aircraft.orEmpty().mapNotNull { it.toDomain(ts) }
            mapped.forEach { ac ->
                val list = positionHistory.getOrPut(ac.hex.lowercase()) { mutableListOf() }
                val pt = ac.latitude to ac.longitude
                if (list.lastOrNull() != pt) {
                    list.add(pt)
                    if (list.size > 40) list.removeAt(0)
                }
            }
            lastFetchMillis = now
            lastLat = lat
            lastLon = lon
            lastDist = radiusNm
            lastFeed = mapped
            Result.success(
                AircraftFeedResult(
                    aircraft = mapped,
                    fetchedAtMillis = now,
                    isFromCache = false
                )
            )
        } catch (e: HttpException) {
            if (e.code() == 429) {
                backoffUntilMillis = now + 45_000L
            }
            if (lastFeed.isNotEmpty()) {
                Result.success(
                    AircraftFeedResult(
                        aircraft = lastFeed,
                        fetchedAtMillis = lastFetchMillis,
                        isFromCache = true,
                        statusNote = "HTTP ${e.code()} from ADS-B feed; showing recent cached aircraft."
                    )
                )
            } else {
                Result.failure(e)
            }
        } catch (e: Exception) {
            if (lastFeed.isNotEmpty()) {
                Result.success(
                    AircraftFeedResult(
                        aircraft = lastFeed,
                        fetchedAtMillis = lastFetchMillis,
                        isFromCache = true,
                        statusNote = "Network unavailable; showing cached ADS-B positions."
                    )
                )
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun searchAircraft(query: String): Result<List<AircraftState>> {
        val clean = query.trim().uppercase()
        if (clean.isEmpty()) return Result.success(lastFeed)
        return try {
            val resp = if (clean.length == 6 && clean.all { it in '0'..'9' || it in 'A'..'F' }) {
                adsbApi.searchByHex(clean.lowercase())
            } else {
                adsbApi.searchByCallsign(clean)
            }
            val now = resp.now ?: System.currentTimeMillis()
            Result.success(resp.aircraft.orEmpty().mapNotNull { it.toDomain(now) })
        } catch (e: Exception) {
            val localMatches = lastFeed.filter {
                it.hex.equals(clean, ignoreCase = true) ||
                    (it.callsign?.contains(clean, ignoreCase = true) == true) ||
                    (it.registration?.contains(clean, ignoreCase = true) == true)
            }
            if (localMatches.isNotEmpty()) Result.success(localMatches) else Result.failure(e)
        }
    }

    private fun AdsbAircraftDto.toDomain(ts: Long): AircraftState? {
        val icao = hex?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val latVal = lat ?: return null
        val lonVal = lon ?: return null

        val isGround = altBaro is String && altBaro.equals("ground", ignoreCase = true)
        val altFt = when (altBaro) {
            is Number -> altBaro.toInt()
            is String -> altBaro.toDoubleOrNull()?.toInt()
            else -> altGeom
        }

        return AircraftState(
            hex = icao.uppercase(),
            callsign = flight?.trim()?.takeIf { it.isNotEmpty() },
            registration = registration?.trim()?.takeIf { it.isNotEmpty() },
            aircraftType = aircraftType?.trim()?.takeIf { it.isNotEmpty() },
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            latitude = latVal,
            longitude = lonVal,
            altitudeFeet = altFt,
            isOnGround = isGround,
            groundSpeedKnots = groundSpeed,
            trackDeg = track,
            verticalRateFpm = baroRate,
            squawk = squawk?.trim()?.takeIf { it.isNotEmpty() },
            seenSecondsAgo = seenPos ?: seen,
            snapshotTimestampMillis = ts
        )
    }

    companion object {
        private const val MIN_REFRESH_INTERVAL_MS = 15_000L
    }
}
