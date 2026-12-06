package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.FormatUtils
import com.example.data.repository.SatelliteCategory
import com.example.domain.astro.PropagatedSatellite
import com.example.ui.components.DataFreshnessBadge
import com.example.ui.components.GlassControlPanel
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OrbitalLoadingIndicator
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.TelemetryStatTile
import com.example.ui.viewmodel.MainViewModel
import java.util.Locale

@Composable
fun SatellitesScreen(
    viewModel: MainViewModel,
    initialFocusIss: Boolean = false
) {
    var mode by remember(initialFocusIss) { mutableIntStateOf(if (initialFocusIss) 1 else 0) } // 0 = Global Catalog, 1 = ISS Dedicated

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Rounded.SatelliteAlt, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("sat_mode_catalog")
                ) {
                    Text("Satellite Catalog")
                }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("sat_mode_iss")
                ) {
                    Text("ISS Tracker")
                }
            }
        }

        if (mode == 0) {
            GlobalSatelliteCatalogContent(viewModel)
        } else {
            IssDedicatedTrackerContent(viewModel)
        }
    }
}

@Composable
private fun GlobalSatelliteCatalogContent(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedSatCategory.collectAsStateWithLifecycle()
    val satellites by viewModel.propagatedSatellites.collectAsStateWithLifecycle()
    val satStatus by viewModel.satStatus.collectAsStateWithLifecycle()
    val satLoading by viewModel.satLoading.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var aboveHorizonOnly by remember { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(false) }

    val favoriteNoradKeys = remember(favorites) {
        favorites.filter { it.objectKey.startsWith("sat_") }.map { it.objectKey }.toSet()
    }

    val filtered = remember(satellites, query, aboveHorizonOnly, favoritesOnly, favoriteNoradKeys) {
        satellites.filter { sat ->
            val matchQuery = query.isBlank() ||
                sat.elements.objectName.contains(query, ignoreCase = true) ||
                sat.elements.noradCatId.toString().contains(query) ||
                sat.elements.objectId.contains(query, ignoreCase = true)
            val matchHorizon = !aboveHorizonOnly || sat.isAboveHorizon
            val matchFav = !favoritesOnly || ("sat_${sat.elements.noradCatId}" in favoriteNoradKeys)
            matchQuery && matchHorizon && matchFav
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Global Satellite Tracker",
                subtitle = "CelesTrak GP OMM • Real-time SGP4 propagation",
                trailing = {
                    IconButton(
                        onClick = { viewModel.loadSatelliteCategory(selectedCategory, forceRefresh = true) },
                        modifier = Modifier.testTag("sat_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh OMM Catalog")
                    }
                }
            )
            Spacer(Modifier.height(6.dp))
            DataFreshnessBadge(
                source = satStatus.sourceName,
                updatedLabel = satStatus.lastUpdatedMillis?.let { FormatUtils.formatTimestampDate(it, settings.timeFormat24h) } ?: "Pending",
                isFromCache = satStatus.isFromCache,
                isOffline = satStatus.isOfflineOrError
            )
            Spacer(Modifier.height(8.dp))
            NoticeBanner(
                text = "Orbital positions are propagated SGP4 estimates derived from CelesTrak OMM elements, not direct live spacecraft telemetry."
            )
        }

        // Category selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SatelliteCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { viewModel.selectSatelliteCategory(cat) },
                        label = { Text(cat.displayName) }
                    )
                }
            }
        }

        // Search & Filter toggles
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search name, NORAD ID, or designator") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sat_search_input")
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = aboveHorizonOnly,
                    onClick = { aboveHorizonOnly = !aboveHorizonOnly },
                    label = { Text("Above Horizon") },
                    leadingIcon = { Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("Favorites") },
                    leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        // Mini Interactive Map of Category
        item {
            AasmanMapLibreView(
                centerLat = settings.location.latitude,
                centerLon = settings.location.longitude,
                zoom = 1.9,
                satellites = filtered,
                showSatellites = true,
                showAircraft = false,
                showRadar = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
        }

        if (satLoading && filtered.isEmpty()) {
            item {
                OrbitalLoadingIndicator("Downloading CelesTrak OMM elements...", Modifier.fillMaxWidth())
            }
        } else if (filtered.isEmpty()) {
            item {
                NoticeBanner(
                    text = satStatus.message ?: "No satellites matched your filter in ${selectedCategory.displayName}.",
                    isWarning = satStatus.isOfflineOrError
                )
            }
        } else {
            items(filtered, key = { it.elements.noradCatId }) { sat ->
                SatelliteRowCard(
                    sat = sat,
                    isFavorite = "sat_${sat.elements.noradCatId}" in favoriteNoradKeys,
                    useMetric = settings.distanceUnit == com.example.core.preferences.DistanceUnit.METRIC,
                    onClick = { viewModel.openSatelliteDetail(sat) }
                )
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SatelliteRowCard(
    sat: PropagatedSatellite,
    isFavorite: Boolean,
    useMetric: Boolean,
    onClick: () -> Unit
) {
    val el = sat.elements
    val statusColor = when {
        sat.isOpticallyVisible -> MaterialTheme.colorScheme.secondary
        sat.isAboveHorizon -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("sat_row_${el.noradCatId}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = el.objectName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isFavorite) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.Star, contentDescription = "Favorite", tint = Color(0xFFFFD54F), modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = "NORAD ${el.noradCatId} • ${el.objectId} • ${if (el.isActiveOperational) "Active Payload" else "Debris / Rocket Body"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (el.isActiveOperational) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFFFB74D)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format(Locale.US, "El %.1f°", sat.elevationDeg),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = statusColor
                    )
                    Text(
                        text = "${FormatUtils.azimuthToCompass(sat.azimuthDeg)} ${sat.azimuthDeg.toInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "Pos %.2f°, %.2f°", sat.latitudeDeg, sat.longitudeDeg),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Alt ${FormatUtils.formatDistanceKm(sat.altitudeKm, if (useMetric) com.example.core.preferences.DistanceUnit.METRIC else com.example.core.preferences.DistanceUnit.IMPERIAL)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun IssDedicatedTrackerContent(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val iss by viewModel.issState.collectAsStateWithLifecycle()
    val track by viewModel.issGroundTrack.collectAsStateWithLifecycle()
    val passes by viewModel.issPasses.collectAsStateWithLifecycle()

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setIssPassAlerts(granted)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "International Space Station",
                subtitle = "NORAD 25544 • SGP4 Orbital Propagation",
                trailing = {
                    IconButton(onClick = { viewModel.refreshIss(forceRefresh = true) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh ISS OMM")
                    }
                }
            )
            Spacer(Modifier.height(8.dp))

            val focusLat = iss?.latitudeDeg ?: settings.location.latitude
            val focusLon = iss?.longitudeDeg ?: settings.location.longitude
            AasmanMapLibreView(
                centerLat = focusLat,
                centerLon = focusLon,
                zoom = 2.2,
                issState = iss,
                issGroundTrack = track,
                showSatellites = false,
                showAircraft = false,
                showRadar = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            )
        }

        item {
            val s = iss
            if (s == null) {
                OrbitalLoadingIndicator("Propagating ISS orbital state...", Modifier.fillMaxWidth())
            } else {
                GlassControlPanel(accentColor = MaterialTheme.colorScheme.secondary) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile(
                            label = "Calculated Lat / Lon",
                            value = String.format(Locale.US, "%.2f°, %.2f°", s.latitudeDeg, s.longitudeDeg),
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1.2f)
                        )
                        TelemetryStatTile(
                            label = "Altitude",
                            value = FormatUtils.formatDistanceKm(s.altitudeKm, settings.distanceUnit),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile(
                            label = "Orbital Speed",
                            value = FormatUtils.formatSpeedKmS(s.speedKmS, settings.distanceUnit),
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryStatTile(
                            label = "Your Elevation / Dir",
                            value = String.format(Locale.US, "%.1f° • %s (%.0f°)", s.elevationDeg, FormatUtils.azimuthToCompass(s.azimuthDeg), s.azimuthDeg),
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "OMM Epoch: ${s.elements.epochIso} • Source: ${s.elements.dataSource}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // ISS Pass Notification Toggle
        item {
            GlassControlPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Visible ISS Pass Alerts", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Notify when a sunlit ISS pass exceeds 10° elevation over ${settings.location.name}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.issPassAlertsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.setIssPassAlerts(enable)
                            }
                        },
                        modifier = Modifier.testTag("iss_alerts_switch")
                    )
                }
            }
        }

        item {
            SectionHeaderRow(
                title = "Upcoming Passes (48h)",
                subtitle = "Passes >10° max elevation over ${settings.location.name}"
            )
        }

        if (passes.isEmpty()) {
            item {
                NoticeBanner("No >10° ISS passes predicted in the next 48 hours for this location.")
            }
        } else {
            items(passes) { pass ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = FormatUtils.formatTimestampDate(pass.aosMillis, settings.timeFormat24h),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Duration ${pass.durationSeconds / 60}m ${pass.durationSeconds % 60}s • ${FormatUtils.azimuthToCompass(pass.aosAzimuthDeg)} → ${FormatUtils.azimuthToCompass(pass.losAzimuthDeg)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Max ${pass.maxElevationDeg.toInt()}°",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (pass.isOpticallyVisible) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (pass.isOpticallyVisible) "Optically Visible" else "Daylight / Shadow",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pass.isOpticallyVisible) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            iss?.let { s ->
                Spacer(Modifier.height(4.dp))
                androidx.compose.material3.Button(
                    onClick = { viewModel.openSatelliteDetail(s) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Inspect Full ISS Orbital Parameters & Ask AI")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
