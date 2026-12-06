package com.example.data.repository

import com.example.data.local.CachedSatelliteEntity
import com.example.data.local.SatelliteDao
import com.example.data.remote.CelesTrakApi
import com.example.data.remote.OmmDto
import com.example.domain.astro.OmmElements
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class SatelliteCategory(
    val displayName: String,
    val celestrakGroup: String
) {
    STATIONS("Space Stations", "stations"),
    STARLINK("Starlink", "starlink"),
    WEATHER("Weather", "weather"),
    NAVIGATION("Navigation (GNSS)", "gps-ops"),
    COMMUNICATION("Communication", "geo"),
    EARTH_OBS("Earth Observation", "resource"),
    SCIENCE("Scientific Missions", "science"),
    RESEARCH("Bright & Research", "visual"),
    DEBRIS("Debris & Rocket Bodies", "cosmos-2251-debris")
}

data class SatelliteCatalogResult(
    val items: List<OmmElements>,
    val isFromCache: Boolean,
    val lastUpdatedMillis: Long,
    val statusMessage: String? = null
)

class SatelliteRepository(
    private val celestrakApi: CelesTrakApi,
    private val satelliteDao: SatelliteDao
) {
    fun observeAllCached(): Flow<List<OmmElements>> =
        satelliteDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getSatelliteByNoradId(noradId: Int): OmmElements? {
        satelliteDao.getByNoradId(noradId)?.let { return it.toDomain() }
        return runCatching {
            val dtos = celestrakApi.fetchByCatNr(noradId)
            val mapped = dtos.mapNotNull { it.toEntity("Space Stations", System.currentTimeMillis()) }
            if (mapped.isNotEmpty()) satelliteDao.upsertAll(mapped)
            mapped.firstOrNull()?.toDomain()
        }.getOrNull()
    }

    suspend fun fetchCategory(
        category: SatelliteCategory,
        forceRefresh: Boolean = false
    ): Result<SatelliteCatalogResult> {
        val now = System.currentTimeMillis()
        val latestCache = satelliteDao.getLatestCacheTime(category.displayName) ?: 0L
        val cacheValid = !forceRefresh && (now - latestCache) < CACHE_TTL_MILLIS

        if (cacheValid && latestCache > 0L) {
            return Result.success(
                SatelliteCatalogResult(
                    items = emptyList(), // Observed reactively from Room Flow
                    isFromCache = true,
                    lastUpdatedMillis = latestCache
                )
            )
        }

        return try {
            val dtos = celestrakApi.fetchGroupOmm(category.celestrakGroup)
            val isDebris = category == SatelliteCategory.DEBRIS
            // Limit Starlink/large constellations to 150 entries per category refresh for mobile memory & battery efficiency
            val entities = dtos
                .asSequence()
                .take(150)
                .mapNotNull { it.toEntity(category.displayName, now, isDebris) }
                .toList()
            if (entities.isNotEmpty()) {
                satelliteDao.clearCategory(category.displayName)
                satelliteDao.upsertAll(entities)
            }
            Result.success(
                SatelliteCatalogResult(
                    items = entities.map { it.toDomain() },
                    isFromCache = false,
                    lastUpdatedMillis = now
                )
            )
        } catch (e: Exception) {
            if (latestCache > 0L) {
                Result.success(
                    SatelliteCatalogResult(
                        items = emptyList(),
                        isFromCache = true,
                        lastUpdatedMillis = latestCache,
                        statusMessage = "Offline/network error: showing cached orbital elements (${e.localizedMessage ?: "unreachable"})."
                    )
                )
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun fetchIssOmm(forceRefresh: Boolean = false): Result<OmmElements> {
        val cached = satelliteDao.getByNoradId(ISS_NORAD_ID)
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached != null && (now - cached.cachedAtMillis) < ISS_CACHE_TTL_MILLIS) {
            return Result.success(cached.toDomain())
        }
        return try {
            val list = celestrakApi.fetchByCatNr(ISS_NORAD_ID)
            val entity = list.firstOrNull()?.toEntity(SatelliteCategory.STATIONS.displayName, now)
                ?: return Result.failure(IllegalStateException("ISS OMM record missing from CelesTrak"))
            satelliteDao.upsertAll(listOf(entity))
            Result.success(entity.toDomain())
        } catch (e: Exception) {
            if (cached != null) Result.success(cached.toDomain())
            else Result.failure(e)
        }
    }

    private fun OmmDto.toEntity(
        category: String,
        cachedAt: Long,
        forceDebris: Boolean = false
    ): CachedSatelliteEntity? {
        val catId = noradCatId ?: return null
        val name = objectName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val mm = meanMotion ?: return null
        val inc = inclination ?: return null
        val raan = raOfAscNode ?: return null
        val argP = argOfPericenter ?: return null
        val ma = meanAnomaly ?: return null
        val ecc = eccentricity ?: return null
        val ep = epoch ?: return null

        val upperName = name.uppercase()
        val isActive = !forceDebris && !upperName.contains("DEB") && !upperName.contains("R/B")
        val resolvedCategory = when {
            upperName.contains("DEB") -> "Debris & Rocket Bodies"
            upperName.contains("R/B") -> "Debris & Rocket Bodies"
            else -> category
        }

        return CachedSatelliteEntity(
            noradCatId = catId,
            objectName = name,
            objectId = objectId ?: "UNKNOWN",
            category = resolvedCategory,
            epoch = ep,
            meanMotion = mm,
            eccentricity = ecc,
            inclination = inc,
            raOfAscNode = raan,
            argOfPericenter = argP,
            meanAnomaly = ma,
            bstar = bstar ?: 0.0,
            meanMotionDot = meanMotionDot ?: 0.0,
            meanMotionDdot = meanMotionDdot ?: 0.0,
            classificationType = classificationType ?: "U",
            revAtEpoch = revAtEpoch ?: 0,
            isActiveOperational = isActive,
            dataSource = "CelesTrak GP OMM (JSON)",
            cachedAtMillis = cachedAt
        )
    }

    private fun CachedSatelliteEntity.toDomain(): OmmElements = OmmElements(
        noradCatId = noradCatId,
        objectName = objectName,
        objectId = objectId,
        category = category,
        epochIso = epoch,
        meanMotionRevPerDay = meanMotion,
        eccentricity = eccentricity,
        inclinationDeg = inclination,
        raOfAscNodeDeg = raOfAscNode,
        argOfPericenterDeg = argOfPericenter,
        meanAnomalyDeg = meanAnomaly,
        bstar = bstar,
        meanMotionDot = meanMotionDot,
        meanMotionDdot = meanMotionDdot,
        classificationType = classificationType,
        revAtEpoch = revAtEpoch,
        isActiveOperational = isActiveOperational,
        dataSource = dataSource,
        cachedAtMillis = cachedAtMillis
    )

    companion object {
        const val ISS_NORAD_ID = 25544
        private const val CACHE_TTL_MILLIS = 6 * 3_600_000L // 6 hours
        private const val ISS_CACHE_TTL_MILLIS = 2 * 3_600_000L // 2 hours
    }
}
