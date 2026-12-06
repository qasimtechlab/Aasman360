package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.DistanceUnit
import com.example.core.preferences.TempUnit
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UserPreferencesRepository
import com.example.core.preferences.UserSettings
import com.example.core.security.SecureTokenManager
import com.example.core.system.LocationHelper
import com.example.core.system.PassNotificationHelper
import com.example.core.util.FormatUtils
import com.example.data.local.AiChatDao
import com.example.data.local.AiMessageEntity
import com.example.data.local.FavoriteObjectEntity
import com.example.data.local.FavoritesDao
import com.example.data.local.NotificationDao
import com.example.data.local.NotificationEntity
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.AiObjectContext
import com.example.data.repository.AiReplyResult
import com.example.data.repository.AiVerificationResult
import com.example.data.repository.AircraftFeedResult
import com.example.data.repository.AircraftRepository
import com.example.data.repository.AircraftState
import com.example.data.repository.GeocodingPlace
import com.example.data.repository.RadarTimeline
import com.example.data.repository.SatelliteCategory
import com.example.data.repository.SatelliteRepository
import com.example.data.repository.WeatherReport
import com.example.data.repository.WeatherRepository
import com.example.domain.astro.AstronomyEngine
import com.example.domain.astro.ComputedCelestialBody
import com.example.domain.astro.GroundTrackPoint
import com.example.domain.astro.OmmElements
import com.example.domain.astro.PropagatedSatellite
import com.example.domain.astro.SatellitePass
import com.example.domain.astro.Sgp4Propagator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

sealed class SelectedDetailObject {
    data class Celestial(val body: ComputedCelestialBody) : SelectedDetailObject()
    data class Satellite(
        val propagated: PropagatedSatellite,
        val groundTrack: List<GroundTrackPoint>,
        val passes: List<SatellitePass>
    ) : SelectedDetailObject()
    data class Aircraft(
        val aircraft: AircraftState,
        val observedTrack: List<Pair<Double, Double>>
    ) : SelectedDetailObject()
}

data class ProviderStatus(
    val sourceName: String,
    val lastUpdatedMillis: Long? = null,
    val isFromCache: Boolean = false,
    val isOfflineOrError: Boolean = false,
    val message: String? = null
)

class MainViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val tokenManager: SecureTokenManager,
    private val locationHelper: LocationHelper,
    private val notificationHelper: PassNotificationHelper,
    private val satelliteRepository: SatelliteRepository,
    private val aircraftRepository: AircraftRepository,
    private val weatherRepository: WeatherRepository,
    private val aiRepository: AiAssistantRepository,
    private val favoritesDao: FavoritesDao,
    private val aiChatDao: AiChatDao,
    private val notificationDao: NotificationDao
) : ViewModel() {

    val settings: StateFlow<UserSettings> = preferencesRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val hasAiToken: StateFlow<Boolean> = tokenManager.hasTokenFlow
    val activeAiModel: StateFlow<String?> = tokenManager.selectedModelFlow

    val favorites: StateFlow<List<FavoriteObjectEntity>> = favoritesDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiMessages: StateFlow<List<AiMessageEntity>> = aiChatDao.observeMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = notificationDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    // Sky Explorer state
    private val _skyObservationMillis = MutableStateFlow<Long?>(null) // null = real-time
    val skyObservationMillis: StateFlow<Long?> = _skyObservationMillis.asStateFlow()

    private val _celestialBodies = MutableStateFlow<List<ComputedCelestialBody>>(emptyList())
    val celestialBodies: StateFlow<List<ComputedCelestialBody>> = _celestialBodies.asStateFlow()

    // Satellites & ISS state
    private val _selectedSatCategory = MutableStateFlow(SatelliteCategory.STATIONS)
    val selectedSatCategory: StateFlow<SatelliteCategory> = _selectedSatCategory.asStateFlow()

    private val _cachedCatalog = satelliteRepository.observeAllCached()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _propagatedSatellites = MutableStateFlow<List<PropagatedSatellite>>(emptyList())
    val propagatedSatellites: StateFlow<List<PropagatedSatellite>> = _propagatedSatellites.asStateFlow()

    private val _issState = MutableStateFlow<PropagatedSatellite?>(null)
    val issState: StateFlow<PropagatedSatellite?> = _issState.asStateFlow()

    private val _issGroundTrack = MutableStateFlow<List<GroundTrackPoint>>(emptyList())
    val issGroundTrack: StateFlow<List<GroundTrackPoint>> = _issGroundTrack.asStateFlow()

    private val _issPasses = MutableStateFlow<List<SatellitePass>>(emptyList())
    val issPasses: StateFlow<List<SatellitePass>> = _issPasses.asStateFlow()

    private val _satStatus = MutableStateFlow(ProviderStatus("CelesTrak OMM"))
    val satStatus: StateFlow<ProviderStatus> = _satStatus.asStateFlow()

    private val _satLoading = MutableStateFlow(false)
    val satLoading: StateFlow<Boolean> = _satLoading.asStateFlow()

    // Aircraft state
    private val _aircraftList = MutableStateFlow<List<AircraftState>>(emptyList())
    val aircraftList: StateFlow<List<AircraftState>> = _aircraftList.asStateFlow()

    private val _aircraftSearchResults = MutableStateFlow<List<AircraftState>?>(null)
    val aircraftSearchResults: StateFlow<List<AircraftState>?> = _aircraftSearchResults.asStateFlow()

    private val _aircraftStatus = MutableStateFlow(ProviderStatus("adsb.lol v2"))
    val aircraftStatus: StateFlow<ProviderStatus> = _aircraftStatus.asStateFlow()

    private val _aircraftLoading = MutableStateFlow(false)
    val aircraftLoading: StateFlow<Boolean> = _aircraftLoading.asStateFlow()

    // Weather & Radar state
    private val _weatherReport = MutableStateFlow<WeatherReport?>(null)
    val weatherReport: StateFlow<WeatherReport?> = _weatherReport.asStateFlow()

    private val _radarTimeline = MutableStateFlow<RadarTimeline?>(null)
    val radarTimeline: StateFlow<RadarTimeline?> = _radarTimeline.asStateFlow()

    private val _weatherStatus = MutableStateFlow(ProviderStatus("Open-Meteo"))
    val weatherStatus: StateFlow<ProviderStatus> = _weatherStatus.asStateFlow()

    private val _weatherLoading = MutableStateFlow(false)
    val weatherLoading: StateFlow<Boolean> = _weatherLoading.asStateFlow()

    // Geocoding search results
    private val _locationSearchResults = MutableStateFlow<List<GeocodingPlace>>(emptyList())
    val locationSearchResults: StateFlow<List<GeocodingPlace>> = _locationSearchResults.asStateFlow()

    private val _locationFeedback = MutableStateFlow<String?>(null)
    val locationFeedback: StateFlow<String?> = _locationFeedback.asStateFlow()

    // AI Token verification & chat state
    private val _tokenVerificationResult = MutableStateFlow<AiVerificationResult?>(null)
    val tokenVerificationResult: StateFlow<AiVerificationResult?> = _tokenVerificationResult.asStateFlow()

    private val _tokenVerifying = MutableStateFlow(false)
    val tokenVerifying: StateFlow<Boolean> = _tokenVerifying.asStateFlow()

    private val _aiGenerating = MutableStateFlow(false)
    val aiGenerating: StateFlow<Boolean> = _aiGenerating.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _selectedAiContext = MutableStateFlow<AiObjectContext?>(null)
    val selectedAiContext: StateFlow<AiObjectContext?> = _selectedAiContext.asStateFlow()

    private val _selectedDetail = MutableStateFlow<SelectedDetailObject?>(null)
    val selectedDetail: StateFlow<SelectedDetailObject?> = _selectedDetail.asStateFlow()

    private var issOmmElements: OmmElements? = null
    private var locationJob: Job? = null

    init {
        startTelemetryHeartbeat()
        observeCatalogAndPropagate()
        viewModelScope.launch {
            val initialSettings = preferencesRepository.settingsFlow.first()
            recomputeAstronomy(System.currentTimeMillis(), initialSettings.location.latitude, initialSettings.location.longitude)
            if (initialSettings.onboardingCompleted) {
                refreshAllInitialData(force = false)
            }
        }
    }

    private fun startTelemetryHeartbeat() {
        viewModelScope.launch {
            var tickCount = 0
            while (isActive) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                val currentLoc = settings.value.location

                // Propagate ISS and loaded satellites every 3 seconds
                if (tickCount % 3 == 0) {
                    propagateCurrentCatalog(now, currentLoc.latitude, currentLoc.longitude)
                }
                // Recompute real-time sky ephemeris every 15 seconds when in live mode
                if (tickCount % 15 == 0 && _skyObservationMillis.value == null) {
                    recomputeAstronomy(now, currentLoc.latitude, currentLoc.longitude)
                }
                tickCount++
                delay(1000L)
            }
        }
    }

    private fun observeCatalogAndPropagate() {
        viewModelScope.launch {
            _cachedCatalog.collect { list ->
                val loc = settings.value.location
                val now = System.currentTimeMillis()
                list.firstOrNull { it.noradCatId == SatelliteRepository.ISS_NORAD_ID }?.let { iss ->
                    issOmmElements = iss
                    updateIssTelemetry(iss, now, loc.latitude, loc.longitude)
                }
                propagateList(list, now, loc.latitude, loc.longitude)
            }
        }
    }

    fun refreshAllInitialData(force: Boolean = false) {
        viewModelScope.launch {
            refreshWeather(force)
            refreshRadar()
            loadSatelliteCategory(_selectedSatCategory.value, force)
            refreshIss(force)
            refreshAircraft(force = force)
        }
    }

    fun recomputeAstronomy(millis: Long, lat: Double, lon: Double) {
        viewModelScope.launch(Dispatchers.Default) {
            val bodies = AstronomyEngine.computeAllCelestialBodies(millis, lat, lon)
            _celestialBodies.value = bodies
        }
    }

    fun setSkyObservationTime(millis: Long?) {
        _skyObservationMillis.value = millis
        val loc = settings.value.location
        recomputeAstronomy(millis ?: System.currentTimeMillis(), loc.latitude, loc.longitude)
    }

    private fun propagateCurrentCatalog(now: Long, lat: Double, lon: Double) {
        val list = _cachedCatalog.value
        if (list.isNotEmpty()) {
            propagateList(list, now, lat, lon)
        }
        issOmmElements?.let { iss ->
            viewModelScope.launch(Dispatchers.Default) {
                _issState.value = Sgp4Propagator.propagate(iss, now, lat, lon)
            }
        }
    }

    private fun propagateList(list: List<OmmElements>, now: Long, lat: Double, lon: Double) {
        val cat = _selectedSatCategory.value.displayName
        val filtered = list.filter { it.category == cat }
        viewModelScope.launch(Dispatchers.Default) {
            val prop = filtered.map { Sgp4Propagator.propagate(it, now, lat, lon) }
                .sortedByDescending { it.elevationDeg }
            _propagatedSatellites.value = prop
        }
    }

    fun selectSatelliteCategory(category: SatelliteCategory) {
        _selectedSatCategory.value = category
        loadSatelliteCategory(category, forceRefresh = false)
    }

    fun loadSatelliteCategory(category: SatelliteCategory, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _satLoading.value = true
            val res = satelliteRepository.fetchCategory(category, forceRefresh)
            res.onSuccess { catResult ->
                _satStatus.value = ProviderStatus(
                    sourceName = "CelesTrak GP OMM",
                    lastUpdatedMillis = catResult.lastUpdatedMillis,
                    isFromCache = catResult.isFromCache,
                    isOfflineOrError = catResult.statusMessage != null,
                    message = catResult.statusMessage
                )
                val loc = settings.value.location
                propagateList(_cachedCatalog.value, System.currentTimeMillis(), loc.latitude, loc.longitude)
            }.onFailure { err ->
                _satStatus.value = ProviderStatus(
                    sourceName = "CelesTrak GP OMM",
                    lastUpdatedMillis = _satStatus.value.lastUpdatedMillis,
                    isFromCache = true,
                    isOfflineOrError = true,
                    message = "Unable to fetch CelesTrak orbital data (${err.localizedMessage ?: "network error"})."
                )
            }
            _satLoading.value = false
        }
    }

    fun refreshIss(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val res = satelliteRepository.fetchIssOmm(forceRefresh)
            res.onSuccess { iss ->
                issOmmElements = iss
                val loc = settings.value.location
                updateIssTelemetry(iss, System.currentTimeMillis(), loc.latitude, loc.longitude)
            }
        }
    }

    private fun updateIssTelemetry(iss: OmmElements, now: Long, lat: Double, lon: Double) {
        viewModelScope.launch(Dispatchers.Default) {
            val state = Sgp4Propagator.propagate(iss, now, lat, lon)
            val track = Sgp4Propagator.predictGroundTrack(iss, now)
            val passes = Sgp4Propagator.predictPasses(iss, lat, lon, now, hoursAhead = 48, minMaxElevationDeg = 10.0)
            _issState.value = state
            _issGroundTrack.value = track
            _issPasses.value = passes

            val firstVisible = passes.firstOrNull { it.isOpticallyVisible }
            if (settings.value.issPassAlertsEnabled && firstVisible != null) {
                val passTime = FormatUtils.formatTimestampDate(firstVisible.aosMillis, settings.value.timeFormat24h)
                val body = "Visible ISS pass at $passTime • Max El ${firstVisible.maxElevationDeg.toInt()}°"
                notificationHelper.sendIssPassNotification("Upcoming ISS Pass", body)
                notificationDao.insert(
                    NotificationEntity(
                        title = "Upcoming Visible ISS Pass",
                        body = body,
                        category = "ISS",
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun refreshAircraft(
        centerLat: Double = settings.value.location.latitude,
        centerLon: Double = settings.value.location.longitude,
        radiusNm: Int = 200,
        force: Boolean = false
    ) {
        viewModelScope.launch {
            _aircraftLoading.value = true
            val res = aircraftRepository.fetchNearby(centerLat, centerLon, radiusNm, force)
            res.onSuccess { feed: AircraftFeedResult ->
                _aircraftList.value = feed.aircraft
                _aircraftStatus.value = ProviderStatus(
                    sourceName = "adsb.lol Open Data",
                    lastUpdatedMillis = feed.fetchedAtMillis,
                    isFromCache = feed.isFromCache,
                    isOfflineOrError = feed.statusNote != null,
                    message = feed.statusNote
                )
            }.onFailure { err ->
                _aircraftStatus.value = ProviderStatus(
                    sourceName = "adsb.lol Open Data",
                    isFromCache = true,
                    isOfflineOrError = true,
                    message = "ADS-B feed unavailable (${err.localizedMessage ?: "connection error"})."
                )
            }
            _aircraftLoading.value = false
        }
    }

    fun searchAircraft(query: String) {
        if (query.isBlank()) {
            _aircraftSearchResults.value = null
            return
        }
        viewModelScope.launch {
            _aircraftLoading.value = true
            val res = aircraftRepository.searchAircraft(query)
            _aircraftSearchResults.value = res.getOrElse { emptyList() }
            _aircraftLoading.value = false
        }
    }

    fun refreshWeather(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _weatherLoading.value = true
            val loc = settings.value.location
            val res = weatherRepository.fetchWeather(loc.latitude, loc.longitude, forceRefresh)
            res.onSuccess { report ->
                _weatherReport.value = report
                _weatherStatus.value = ProviderStatus(
                    sourceName = "Open-Meteo",
                    lastUpdatedMillis = report.fetchedAtMillis,
                    isFromCache = report.isFromCache,
                    isOfflineOrError = false
                )
            }.onFailure { err ->
                _weatherStatus.value = ProviderStatus(
                    sourceName = "Open-Meteo",
                    isFromCache = _weatherReport.value != null,
                    isOfflineOrError = true,
                    message = "Weather provider unavailable (${err.localizedMessage ?: "network error"})."
                )
            }
            _weatherLoading.value = false
        }
    }

    fun refreshRadar() {
        viewModelScope.launch {
            weatherRepository.fetchRadarTimeline().onSuccess {
                _radarTimeline.value = it
            }
        }
    }

    fun searchCities(query: String) {
        locationJob?.cancel()
        if (query.trim().length < 2) {
            _locationSearchResults.value = emptyList()
            return
        }
        locationJob = viewModelScope.launch {
            delay(300L)
            weatherRepository.searchLocations(query).onSuccess {
                _locationSearchResults.value = it
            }
        }
    }

    fun selectManualLocation(lat: Double, lon: Double, name: String) {
        viewModelScope.launch {
            preferencesRepository.updateLocation(lat, lon, name, isManual = true)
            _locationSearchResults.value = emptyList()
            _locationFeedback.value = "Location set to $name"
            recomputeAstronomy(_skyObservationMillis.value ?: System.currentTimeMillis(), lat, lon)
            issOmmElements?.let { updateIssTelemetry(it, System.currentTimeMillis(), lat, lon) }
            refreshWeather(forceRefresh = true)
            refreshAircraft(centerLat = lat, centerLon = lon, force = true)
        }
    }

    fun detectGpsLocation() {
        viewModelScope.launch {
            _locationFeedback.value = "Requesting GPS coordinates..."
            val res = locationHelper.fetchCurrentLocation()
            res.onSuccess { resolved ->
                preferencesRepository.updateLocation(resolved.latitude, resolved.longitude, resolved.displayName, isManual = false)
                _locationFeedback.value = "GPS locked: ${resolved.displayName}"
                recomputeAstronomy(_skyObservationMillis.value ?: System.currentTimeMillis(), resolved.latitude, resolved.longitude)
                issOmmElements?.let { updateIssTelemetry(it, System.currentTimeMillis(), resolved.latitude, resolved.longitude) }
                refreshWeather(forceRefresh = true)
                refreshAircraft(centerLat = resolved.latitude, centerLon = resolved.longitude, force = true)
            }.onFailure { err ->
                _locationFeedback.value = err.message ?: "GPS location unavailable. Use manual city search."
            }
        }
    }

    fun clearLocationFeedback() {
        _locationFeedback.value = null
    }

    // AI Token Management
    fun testAiToken(rawToken: String) {
        viewModelScope.launch {
            _tokenVerifying.value = true
            _tokenVerificationResult.value = null
            _tokenVerificationResult.value = aiRepository.verifyToken(rawToken)
            _tokenVerifying.value = false
        }
    }

    fun saveAiToken(rawToken: String): Boolean {
        val ok = tokenManager.saveToken(rawToken)
        if (!ok) {
            _tokenVerificationResult.value = AiVerificationResult.Failure(
                com.example.data.repository.AiErrorKind.MISSING_TOKEN,
                "Please enter a non-empty AI Token."
            )
        }
        return ok
    }

    fun deleteAiToken() {
        tokenManager.deleteToken()
        _tokenVerificationResult.value = null
    }

    fun resetTokenVerificationState() {
        _tokenVerificationResult.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
            refreshAllInitialData(force = false)
        }
    }

    // Object Selection & Detail Inspection
    fun openCelestialDetail(body: ComputedCelestialBody) {
        _selectedDetail.value = SelectedDetailObject.Celestial(body)
    }

    fun openSatelliteDetail(sat: PropagatedSatellite) {
        viewModelScope.launch(Dispatchers.Default) {
            val now = System.currentTimeMillis()
            val loc = settings.value.location
            val track = Sgp4Propagator.predictGroundTrack(sat.elements, now)
            val passes = Sgp4Propagator.predictPasses(sat.elements, loc.latitude, loc.longitude, now, 36, 10.0)
            _selectedDetail.value = SelectedDetailObject.Satellite(sat, track, passes)
        }
    }

    fun openAircraftDetail(ac: AircraftState) {
        val history = aircraftRepository.getObservedTrackHistory(ac.hex)
        _selectedDetail.value = SelectedDetailObject.Aircraft(ac, history)
    }

    fun closeDetail() {
        _selectedDetail.value = null
    }

    // Favorites
    fun toggleFavorite(key: String, title: String, category: String, subtitle: String) {
        viewModelScope.launch {
            val exists = favorites.value.any { it.objectKey == key }
            if (exists) {
                favoritesDao.deleteByKey(key)
            } else {
                favoritesDao.insert(
                    FavoriteObjectEntity(
                        objectKey = key,
                        title = title,
                        category = category,
                        subtitle = subtitle,
                        addedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    // AI Assistant Chat & Context Handoff
    fun setAiObjectContext(context: AiObjectContext?) {
        _selectedAiContext.value = context
    }

    fun sendAiQuestion(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _aiError.value = null
            _aiGenerating.value = true
            val ctx = _selectedAiContext.value
            val currentSettings = settings.value
            val historySnapshot = aiMessages.value.map { it.role to it.content }

            aiChatDao.insert(
                AiMessageEntity(
                    role = "user",
                    content = trimmed,
                    contextLabel = ctx?.title,
                    timestampMillis = System.currentTimeMillis()
                )
            )

            val reply = aiRepository.askAasmanAi(
                question = trimmed,
                objectContext = ctx,
                conversationHistory = historySnapshot,
                language = currentSettings.language,
                simpleMode = currentSettings.simpleAiMode
            )

            when (reply) {
                is AiReplyResult.Success -> {
                    aiChatDao.insert(
                        AiMessageEntity(
                            role = "assistant",
                            content = reply.text,
                            contextLabel = ctx?.title,
                            timestampMillis = System.currentTimeMillis()
                        )
                    )
                }
                is AiReplyResult.Failure -> {
                    _aiError.value = reply.message
                }
            }
            _aiGenerating.value = false
        }
    }

    fun clearAiHistory() {
        viewModelScope.launch {
            aiChatDao.clearAll()
            _aiError.value = null
        }
    }

    // Settings updates
    fun setTempUnit(unit: TempUnit) = viewModelScope.launch { preferencesRepository.setTempUnit(unit) }
    fun setDistanceUnit(unit: DistanceUnit) = viewModelScope.launch { preferencesRepository.setDistanceUnit(unit) }
    fun setTimeFormat24h(use24h: Boolean) = viewModelScope.launch { preferencesRepository.setTimeFormat24h(use24h) }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { preferencesRepository.setLanguage(lang) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    fun setRefreshInterval(min: Int) = viewModelScope.launch { preferencesRepository.setRefreshIntervalMinutes(min) }
    fun setIssPassAlerts(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setIssPassAlertsEnabled(enabled)
        if (enabled) notificationHelper.ensureChannel()
    }
    fun setSimpleAiMode(simple: Boolean) = viewModelScope.launch { preferencesRepository.setSimpleAiMode(simple) }
    fun markNotificationsRead() = viewModelScope.launch { notificationDao.markAllRead() }
    fun clearNotifications() = viewModelScope.launch { notificationDao.clearAll() }

    fun buildContextForDetail(detail: SelectedDetailObject): AiObjectContext {
        val use24 = settings.value.timeFormat24h
        return when (detail) {
            is SelectedDetailObject.Celestial -> {
                val b = detail.body
                val horiz = b.horizontal
                val magStr = b.magnitude?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"
                val moonStr = b.moonPhaseInfo?.let {
                    "Phase: ${it.phaseName}, Illumination: ${String.format(Locale.US, "%.1f%%", it.illuminationPercent)}, Age: ${String.format(Locale.US, "%.1f", it.ageDays)} days."
                }.orEmpty()
                AiObjectContext(
                    title = b.spec.name,
                    category = b.spec.category.name,
                    summary = "Type: ${b.spec.spectralOrType}. Distance: ${b.spec.distanceLabel}. Magnitude: $magStr. Computed Horizontal Azimuth: ${String.format(Locale.US, "%.1f°", horiz.azimuthDeg)} (${FormatUtils.azimuthToCompass(horiz.azimuthDeg)}), Altitude: ${String.format(Locale.US, "%.1f°", horiz.altitudeDeg)} (${if (horiz.isVisibleAboveHorizon) "above horizon" else "below horizon"}). $moonStr",
                    dataTimestamp = FormatUtils.formatUtcTime(_skyObservationMillis.value ?: System.currentTimeMillis()),
                    source = "Aasman360 Astronomical Ephemeris (Calculated)"
                )
            }
            is SelectedDetailObject.Satellite -> {
                val s = detail.propagated
                val el = s.elements
                val nextPass = detail.passes.firstOrNull()?.let {
                    "Next pass max elevation ${String.format(Locale.US, "%.0f°", it.maxElevationDeg)} at ${FormatUtils.formatTimestampDate(it.tcaMillis, use24)} (${if (it.isOpticallyVisible) "optically sunlit" else "not optically illuminated"})."
                } ?: "No >10° pass in next 36 hours."
                AiObjectContext(
                    title = el.objectName,
                    category = el.category,
                    summary = "NORAD ID: ${el.noradCatId}, Intl Designator: ${el.objectId}. Propagated Lat/Lon: ${String.format(Locale.US, "%.2f°, %.2f°", s.latitudeDeg, s.longitudeDeg)}, Altitude: ${String.format(Locale.US, "%.1f km", s.altitudeKm)}, Speed: ${String.format(Locale.US, "%.2f km/s", s.speedKmS)}, Inclination: ${String.format(Locale.US, "%.2f°", el.inclinationDeg)}, Period: ${String.format(Locale.US, "%.1f min", s.orbitalPeriodMinutes)}. Observer Elevation: ${String.format(Locale.US, "%.1f°", s.elevationDeg)}, Azimuth: ${String.format(Locale.US, "%.1f°", s.azimuthDeg)}. $nextPass (Note: SGP4 propagated estimate from OMM epoch ${el.epochIso}).",
                    dataTimestamp = FormatUtils.formatUtcTime(s.propagatedAtMillis),
                    source = el.dataSource
                )
            }
            is SelectedDetailObject.Aircraft -> {
                val a = detail.aircraft
                AiObjectContext(
                    title = a.callsign ?: "ICAO ${a.hex}",
                    category = "Live ADS-B Aircraft",
                    summary = "ICAO24: ${a.hex}. Callsign: ${a.callsign ?: "Unknown"}. Registration: ${a.registration ?: "Unavailable"}. Type: ${a.aircraftType ?: "Unavailable"}. Lat/Lon: ${String.format(Locale.US, "%.3f°, %.3f°", a.latitude, a.longitude)}. Barometric Altitude: ${if (a.isOnGround) "On Ground" else a.altitudeFeet?.let { "$it ft" } ?: "Unavailable"}. Ground Speed: ${a.groundSpeedKnots?.let { "${it.toInt()} kt" } ?: "Unavailable"}. Track: ${a.trackDeg?.let { "${it.toInt()}°" } ?: "Unavailable"}.",
                    dataTimestamp = FormatUtils.formatUtcTime(a.snapshotTimestampMillis),
                    source = a.dataSource
                )
            }
        }
    }

    class Factory(private val container: com.example.AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                preferencesRepository = container.preferencesRepository,
                tokenManager = container.tokenManager,
                locationHelper = container.locationHelper,
                notificationHelper = container.notificationHelper,
                satelliteRepository = container.satelliteRepository,
                aircraftRepository = container.aircraftRepository,
                weatherRepository = container.weatherRepository,
                aiRepository = container.aiAssistantRepository,
                favoritesDao = container.database.favoritesDao(),
                aiChatDao = container.database.aiChatDao(),
                notificationDao = container.database.notificationDao()
            ) as T
        }
    }
}
