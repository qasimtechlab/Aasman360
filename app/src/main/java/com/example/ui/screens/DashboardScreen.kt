package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.FormatUtils
import com.example.data.repository.WeatherRepository
import com.example.domain.astro.CelestialCategory
import com.example.ui.components.AasmanLogoMark
import com.example.ui.components.DataFreshnessBadge
import com.example.ui.components.GlassControlPanel
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.TelemetryStatTile
import com.example.ui.viewmodel.MainViewModel
import java.util.Locale

private data class QuickAccessItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    onOpenExploreSky: () -> Unit,
    onOpenEarthMap: () -> Unit,
    onOpenSatellites: () -> Unit,
    onOpenIssTracker: () -> Unit,
    onOpenFlights: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val weather by viewModel.weatherReport.collectAsStateWithLifecycle()
    val weatherStatus by viewModel.weatherStatus.collectAsStateWithLifecycle()
    val celestial by viewModel.celestialBodies.collectAsStateWithLifecycle()
    val issState by viewModel.issState.collectAsStateWithLifecycle()
    val issGroundTrack by viewModel.issGroundTrack.collectAsStateWithLifecycle()
    val issPasses by viewModel.issPasses.collectAsStateWithLifecycle()
    val satellites by viewModel.propagatedSatellites.collectAsStateWithLifecycle()
    val satStatus by viewModel.satStatus.collectAsStateWithLifecycle()
    val aircraft by viewModel.aircraftList.collectAsStateWithLifecycle()
    val aircraftStatus by viewModel.aircraftStatus.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    val unreadCount = notifications.count { !it.isRead }
    val moon = celestial.firstOrNull { it.spec.id == "moon" }
    val visiblePlanets = celestial.filter {
        it.spec.category == CelestialCategory.PLANET && it.spec.id != "earth" && it.horizontal.isVisibleAboveHorizon
    }

    val quickItems = listOf(
        QuickAccessItem("Sky Explorer", "Stars & Planets", Icons.Rounded.Explore, "qa_sky", onOpenExploreSky),
        QuickAccessItem("Satellite Tracker", "SGP4 OMM Catalog", Icons.Rounded.SatelliteAlt, "qa_sat", onOpenSatellites),
        QuickAccessItem("ISS Tracker", "Orbit & Passes", Icons.Rounded.Public, "qa_iss", onOpenIssTracker),
        QuickAccessItem("Flight Radar", "Live ADS-B", Icons.Rounded.AirplanemodeActive, "qa_flights", onOpenFlights),
        QuickAccessItem("Weather Radar", "Forecast & Rain", Icons.Rounded.Radar, "qa_weather", onOpenWeather),
        QuickAccessItem("Aasman AI", "Science Assistant", Icons.Rounded.AutoAwesome, "qa_ai", onOpenAi)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // A. TOP BAR
        item {
            GlassControlPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        AasmanLogoMark(size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Aasman360", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.width(6.dp))
                                Text("آسمان 360", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable(onClick = onOpenSettings)
                            ) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    contentDescription = "Location",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = settings.location.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.refreshAllInitialData(force = true) },
                            modifier = Modifier.testTag("dashboard_refresh_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh telemetry")
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("dashboard_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text(unreadCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("dashboard_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatTile(
                        label = "Local Time",
                        value = FormatUtils.formatLocalTime(nowMillis, settings.timeFormat24h),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatTile(
                        label = "Universal Time",
                        value = FormatUtils.formatUtcTime(nowMillis),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // B. EARTH OVERVIEW
        item {
            SectionHeaderRow(
                title = "Earth Overview",
                subtitle = "Real-time orbital projection & solar terminator",
                trailing = {
                    FilledTonalButton(
                        onClick = onOpenEarthMap,
                        modifier = Modifier.testTag("open_earth_map_button")
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Global Map")
                    }
                }
            )
            Spacer(Modifier.height(10.dp))
            InteractiveEarthGlobe(
                userLat = settings.location.latitude,
                userLon = settings.location.longitude,
                issState = issState,
                issGroundTrack = issGroundTrack,
                satellites = satellites,
                aircraft = aircraft,
                nowMillis = nowMillis
            )
        }

        // C. LIVE INFORMATION
        item {
            SectionHeaderRow(
                title = "Live Telemetry",
                subtitle = "Verified calculations & active observations"
            )
            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Weather & Sky Row
                GlassControlPanel(
                    modifier = Modifier.clickable(onClick = onOpenWeather)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Weather & Sky Conditions", style = MaterialTheme.typography.titleMedium)
                        }
                        weather?.let {
                            Text(
                                text = FormatUtils.formatTemp(it.currentTempC, settings.tempUnit),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (weather != null) {
                        val w = weather!!
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TelemetryStatTile(
                                label = "Condition",
                                value = WeatherRepository.wmoCodeDescription(w.weatherCode),
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                label = "Cloud Cover",
                                value = "${w.cloudCoverPercent}% • ${WeatherRepository.skyObservingQuality(w.cloudCoverPercent).substringBefore(" ")}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Text(
                            text = weatherStatus.message ?: "Fetching Open-Meteo atmospheric conditions...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Moon & Visible Planets Row
                GlassControlPanel(
                    modifier = Modifier.clickable(onClick = onOpenExploreSky)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Celestial Sky", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "${visiblePlanets.size} Planets Above Horizon",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile(
                            label = "Moon Phase",
                            value = moon?.moonPhaseInfo?.let {
                                "${it.phaseName} (${it.illuminationPercent.toInt()}%)"
                            } ?: "Computing...",
                            modifier = Modifier.weight(1.2f)
                        )
                        TelemetryStatTile(
                            label = "Visible Planets",
                            value = if (visiblePlanets.isEmpty()) "None above horizon" else visiblePlanets.joinToString(", ") { it.spec.name },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // ISS & Satellites + Nearby Aircraft
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassControlPanel(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenIssTracker),
                        accentColor = MaterialTheme.colorScheme.secondary
                    ) {
                        Text("ISS STATUS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(4.dp))
                        val iss = issState
                        if (iss != null) {
                            Text(
                                text = String.format(Locale.US, "%.1f°, %.1f°", iss.latitudeDeg, iss.longitudeDeg),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Alt ${iss.altitudeKm.toInt()} km • El ${iss.elevationDeg.toInt()}°",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val nextPass = issPasses.firstOrNull()
                            Text(
                                text = nextPass?.let {
                                    "Next pass: ${FormatUtils.formatShortTime(it.aosMillis, settings.timeFormat24h)} (${it.maxElevationDeg.toInt()}°)"
                                } ?: "Computing passes...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text("Syncing OMM...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    GlassControlPanel(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenFlights)
                    ) {
                        Text("AIRSPACE & ORBIT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${aircraft.size} Aircraft",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "ADS-B within 200 NM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${satellites.size} tracked in ${viewModel.selectedSatCategory.collectAsStateWithLifecycle().value.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // D. QUICK ACCESS
        item {
            SectionHeaderRow(
                title = "Quick Access",
                subtitle = "Jump directly to any mission module"
            )
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.height(236.dp)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    userScrollEnabled = false
                ) {
                    items(quickItems, key = { it.title }) { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clickable(onClick = item.onClick)
                                .testTag(item.tag),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // E. DATA STATUS
        item {
            SectionHeaderRow(
                title = "Data & Provider Status",
                subtitle = "Live vs cached telemetry freshness"
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(weatherStatus, satStatus, aircraftStatus).forEach { st ->
                    val updated = st.lastUpdatedMillis?.let {
                        FormatUtils.formatTimestampDate(it, settings.timeFormat24h)
                    } ?: "Pending"
                    DataFreshnessBadge(
                        source = st.sourceName,
                        updatedLabel = updated,
                        isFromCache = st.isFromCache,
                        isOffline = st.isOfflineOrError,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
