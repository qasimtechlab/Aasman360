package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.FormatUtils
import com.example.data.repository.AircraftState
import com.example.ui.components.DataFreshnessBadge
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OrbitalLoadingIndicator
import com.example.ui.components.SectionHeaderRow
import com.example.ui.viewmodel.MainViewModel
import java.util.Locale

@Composable
fun FlightsScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val nearbyAircraft by viewModel.aircraftList.collectAsStateWithLifecycle()
    val searchResults by viewModel.aircraftSearchResults.collectAsStateWithLifecycle()
    val status by viewModel.aircraftStatus.collectAsStateWithLifecycle()
    val loading by viewModel.aircraftLoading.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var mapCenterLat by remember(settings.location) { mutableStateOf(settings.location.latitude) }
    var mapCenterLon by remember(settings.location) { mutableStateOf(settings.location.longitude) }

    val displayed = searchResults ?: nearbyAircraft

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Live Flight Radar",
                subtitle = "adsb.lol v2 Open Data • Tap map to scan airspace",
                trailing = {
                    IconButton(
                        onClick = { viewModel.refreshAircraft(mapCenterLat, mapCenterLon, force = true) },
                        modifier = Modifier.testTag("flights_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh ADS-B aircraft")
                    }
                }
            )
            Spacer(Modifier.height(6.dp))
            DataFreshnessBadge(
                source = status.sourceName,
                updatedLabel = status.lastUpdatedMillis?.let { FormatUtils.formatTimestampDate(it, settings.timeFormat24h) } ?: "Pending",
                isFromCache = status.isFromCache,
                isOffline = status.isOfflineOrError
            )
            Spacer(Modifier.height(8.dp))
            NoticeBanner(
                text = "ADS-B coverage is community-sourced and varies geographically. Not every aircraft broadcasts ADS-B or appears in every region. Missing fields are never invented."
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.searchAircraft(it)
                },
                label = { Text("Search callsign or 6-char ICAO24 hex") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            viewModel.searchAircraft("")
                        }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("flights_search_input")
            )
        }

        item {
            AasmanMapLibreView(
                centerLat = mapCenterLat,
                centerLon = mapCenterLon,
                zoom = 5.5,
                aircraft = displayed,
                showSatellites = false,
                showAircraft = true,
                showRadar = false,
                onMapClickLatLon = { lat, lon ->
                    mapCenterLat = lat
                    mapCenterLon = lon
                    viewModel.refreshAircraft(lat, lon, force = true)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }

        if (loading && displayed.isEmpty()) {
            item {
                OrbitalLoadingIndicator("Scanning ADS-B transponders...", Modifier.fillMaxWidth())
            }
        } else if (displayed.isEmpty()) {
            item {
                NoticeBanner(
                    text = status.message ?: "No ADS-B aircraft currently reported within 200 NM of this coordinate.",
                    isWarning = true
                )
            }
        } else {
            item {
                Text(
                    text = "Showing ${displayed.size} available aircraft",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(displayed, key = { it.hex }) { ac ->
                AircraftRowCard(
                    ac = ac,
                    distanceUnit = settings.distanceUnit,
                    onClick = { viewModel.openAircraftDetail(ac) }
                )
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun AircraftRowCard(
    ac: AircraftState,
    distanceUnit: com.example.core.preferences.DistanceUnit,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("flight_row_${ac.hex}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.AirplanemodeActive,
                contentDescription = null,
                tint = Color(0xFFFFB74D),
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ac.callsign ?: "ICAO ${ac.hex}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                val regPart = ac.registration?.let { "Reg: $it" } ?: "Reg: Unavailable"
                val typePart = ac.aircraftType?.let { "Type: $it" } ?: "Type: Unavailable"
                Text(
                    text = "Hex ${ac.hex} • $regPart • $typePart",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Seen ${ac.seenSecondsAgo?.let { String.format(Locale.US, "%.0fs ago", it) } ?: "recently"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FormatUtils.formatAircraftAltitude(ac.altitudeFeet, ac.isOnGround, distanceUnit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${FormatUtils.formatAircraftSpeed(ac.groundSpeedKnots, distanceUnit)} • ${ac.trackDeg?.let { "${it.toInt()}°" } ?: "--"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
