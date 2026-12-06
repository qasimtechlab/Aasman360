package com.example

import android.app.Application
import com.example.core.preferences.UserPreferencesRepository
import com.example.core.security.SecureTokenManager
import com.example.core.system.LocationHelper
import com.example.core.system.PassNotificationHelper
import com.example.data.local.AasmanDatabase
import com.example.data.remote.NetworkModule
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.AircraftRepository
import com.example.data.repository.SatelliteRepository
import com.example.data.repository.WeatherRepository
import org.maplibre.android.MapLibre

class AppContainer(application: Application) {
    val database: AasmanDatabase by lazy { AasmanDatabase.build(application) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(application) }
    val tokenManager: SecureTokenManager by lazy { SecureTokenManager(application) }
    val locationHelper: LocationHelper by lazy { LocationHelper(application) }
    val notificationHelper: PassNotificationHelper by lazy { PassNotificationHelper(application) }

    val satelliteRepository: SatelliteRepository by lazy {
        SatelliteRepository(NetworkModule.celestrakApi, database.satelliteDao())
    }
    val aircraftRepository: AircraftRepository by lazy {
        AircraftRepository(NetworkModule.adsbLolApi)
    }
    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(
            NetworkModule.openMeteoApi,
            NetworkModule.geocodingApi,
            NetworkModule.rainViewerApi,
            database.weatherDao(),
            NetworkModule.moshi
        )
    }
    val aiAssistantRepository: AiAssistantRepository by lazy {
        AiAssistantRepository(NetworkModule.standardOkHttpClient, tokenManager)
    }
}

class AasmanApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching { MapLibre.getInstance(this) }
        container = AppContainer(this)
    }
}
