package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.DistanceUnit
import com.example.core.preferences.TempUnit
import com.example.core.preferences.ThemeMode
import com.example.core.util.FormatUtils
import com.example.data.repository.AiVerificationResult
import com.example.ui.components.GlassControlPanel
import com.example.ui.components.NoticeBanner
import com.example.ui.components.TelemetryStatTile
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SelectedDetailObject
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObjectDetailBottomSheet(
    detail: SelectedDetailObject,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onAskAi: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()

    val (favKey, favTitle, favCat, favSub) = when (detail) {
        is SelectedDetailObject.Celestial -> listOf(
            "cel_${detail.body.spec.id}",
            detail.body.spec.name,
            detail.body.spec.category.name,
            detail.body.spec.subtitle
        )
        is SelectedDetailObject.Satellite -> listOf(
            "sat_${detail.propagated.elements.noradCatId}",
            detail.propagated.elements.objectName,
            detail.propagated.elements.category,
            "NORAD ${detail.propagated.elements.noradCatId}"
        )
        is SelectedDetailObject.Aircraft -> listOf(
            "ac_${detail.aircraft.hex}",
            detail.aircraft.callsign ?: "ICAO ${detail.aircraft.hex}",
            "ADS-B Aircraft",
            detail.aircraft.aircraftType ?: detail.aircraft.hex
        )
    }
    val isFav = favorites.any { it.objectKey == favKey }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(favTitle, style = MaterialTheme.typography.headlineSmall)
                    Text(favSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(
                    onClick = { viewModel.toggleFavorite(favKey, favTitle, favCat, favSub) },
                    modifier = Modifier.testTag("detail_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Add to Favorites",
                        tint = if (isFav) Color(0xFFFFD54F) else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            when (detail) {
                is SelectedDetailObject.Celestial -> {
                    val b = detail.body
                    Text(b.spec.description, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Altitude", String.format(Locale.US, "%.1f°", b.horizontal.altitudeDeg), modifier = Modifier.weight(1f))
                        TelemetryStatTile("Azimuth", "${b.horizontal.azimuthDeg.toInt()}° ${FormatUtils.azimuthToCompass(b.horizontal.azimuthDeg)}", modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Magnitude", b.magnitude?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A", modifier = Modifier.weight(1f))
                        TelemetryStatTile("Distance", b.spec.distanceLabel, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Rise", b.riseTimeMillis?.let { FormatUtils.formatShortTime(it, settings.timeFormat24h) } ?: "--", modifier = Modifier.weight(1f))
                        TelemetryStatTile("Set", b.setTimeMillis?.let { FormatUtils.formatShortTime(it, settings.timeFormat24h) } ?: "--", modifier = Modifier.weight(1f))
                    }
                    b.moonPhaseInfo?.let { mp ->
                        TelemetryStatTile("Moon Phase", "${mp.phaseName} (${mp.illuminationPercent.toInt()}% lit • Age ${String.format(Locale.US, "%.1f d", mp.ageDays)})")
                    }
                    Text(
                        "Source: Aasman360 Astronomical Ephemeris (Calculated) • Type: ${b.spec.spectralOrType}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is SelectedDetailObject.Satellite -> {
                    val s = detail.propagated
                    val el = s.elements
                    NoticeBanner("Values below are SGP4 propagated estimates from OMM epoch ${el.epochIso}.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("NORAD ID", el.noradCatId.toString(), modifier = Modifier.weight(1f))
                        TelemetryStatTile("Intl Designator", el.objectId, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Lat / Lon", String.format(Locale.US, "%.2f°, %.2f°", s.latitudeDeg, s.longitudeDeg), modifier = Modifier.weight(1f))
                        TelemetryStatTile("Altitude", FormatUtils.formatDistanceKm(s.altitudeKm, settings.distanceUnit), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Speed", FormatUtils.formatSpeedKmS(s.speedKmS, settings.distanceUnit), modifier = Modifier.weight(1f))
                        TelemetryStatTile("Inclination / Period", String.format(Locale.US, "%.1f° • %.1f min", el.inclinationDeg, s.orbitalPeriodMinutes), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Observer El / Az", String.format(Locale.US, "%.1f° / %.0f° %s", s.elevationDeg, s.azimuthDeg, FormatUtils.azimuthToCompass(s.azimuthDeg)), modifier = Modifier.weight(1f))
                        TelemetryStatTile("Next Pass", detail.passes.firstOrNull()?.let { "${FormatUtils.formatShortTime(it.aosMillis, settings.timeFormat24h)} (${it.maxElevationDeg.toInt()}°)" } ?: "None in 36h", modifier = Modifier.weight(1f))
                    }
                    Text(
                        "Source: ${el.dataSource} • Updated ${FormatUtils.formatTimestampDate(el.cachedAtMillis, settings.timeFormat24h)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is SelectedDetailObject.Aircraft -> {
                    val a = detail.aircraft
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("ICAO24 Hex", a.hex, modifier = Modifier.weight(1f))
                        TelemetryStatTile("Registration", a.registration ?: "Unavailable", modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Aircraft Type", a.aircraftType ?: "Unavailable", modifier = Modifier.weight(1f))
                        TelemetryStatTile("Squawk", a.squawk ?: "Unavailable", modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Altitude", FormatUtils.formatAircraftAltitude(a.altitudeFeet, a.isOnGround, settings.distanceUnit), modifier = Modifier.weight(1f))
                        TelemetryStatTile("Speed / Track", "${FormatUtils.formatAircraftSpeed(a.groundSpeedKnots, settings.distanceUnit)} / ${a.trackDeg?.let { "${it.toInt()}°" } ?: "--"}", modifier = Modifier.weight(1f))
                    }
                    Text(
                        text = if (detail.observedTrack.size > 1) "Observed position samples in session: ${detail.observedTrack.size}" else "No historical trajectory cached prior to this session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Source: ${a.dataSource} • Snapshot ${FormatUtils.formatUtcTime(a.snapshotTimestampMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    val ctx = viewModel.buildContextForDetail(detail)
                    viewModel.setAiObjectContext(ctx)
                    onDismiss()
                    onAskAi()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("detail_ask_ai_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Ask Aasman AI About This Object")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun NotificationsDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mission Alerts") },
        text = {
            if (notifications.isEmpty()) {
                Text("No alerts yet. Enable visible ISS pass alerts in ISS Tracker or Settings.")
            } else {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(notifications, key = { it.id }) { n ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall)
                                Text(n.body, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    FormatUtils.formatTimestampDate(n.timestampMillis, settings.timeFormat24h),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                viewModel.markNotificationsRead()
                onDismiss()
            }) {
                Text("Close")
            }
        },
        dismissButton = {
            if (notifications.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearNotifications() }) {
                    Text("Clear All")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasToken by viewModel.hasAiToken.collectAsStateWithLifecycle()
    val verifying by viewModel.tokenVerifying.collectAsStateWithLifecycle()
    val verificationResult by viewModel.tokenVerificationResult.collectAsStateWithLifecycle()
    val cityResults by viewModel.locationSearchResults.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()

    var cityQuery by remember { mutableStateOf("") }
    var newTokenInput by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }

    val gpsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            viewModel.detectGpsLocation()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Aasman360 Settings") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Location Settings
            item {
                GlassControlPanel {
                    Text("Observation Location", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${settings.location.name} (${String.format(Locale.US, "%.3f°, %.3f°", settings.location.latitude, settings.location.longitude)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            gpsLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.GpsFixed, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Update via Device GPS")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cityQuery,
                        onValueChange = {
                            cityQuery = it
                            viewModel.searchCities(it)
                        },
                        label = { Text("Change Manual City") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    cityResults.take(4).forEach { place ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectManualLocation(place.latitude, place.longitude, place.displayLabel)
                                    cityQuery = ""
                                }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(place.displayLabel, style = MaterialTheme.typography.bodySmall)
                            Text("Select", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Units, Time, Theme, Language
            item {
                GlassControlPanel {
                    Text("Display & Units", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Text("Theme", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Temperature & Distance", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = settings.tempUnit == TempUnit.CELSIUS, onClick = { viewModel.setTempUnit(TempUnit.CELSIUS) }, label = { Text("°C Celsius") })
                        FilterChip(selected = settings.tempUnit == TempUnit.FAHRENHEIT, onClick = { viewModel.setTempUnit(TempUnit.FAHRENHEIT) }, label = { Text("°F Fahrenheit") })
                        FilterChip(selected = settings.distanceUnit == DistanceUnit.METRIC, onClick = { viewModel.setDistanceUnit(DistanceUnit.METRIC) }, label = { Text("Metric (km/m)") })
                        FilterChip(selected = settings.distanceUnit == DistanceUnit.IMPERIAL, onClick = { viewModel.setDistanceUnit(DistanceUnit.IMPERIAL) }, label = { Text("Imperial (mi/ft)") })
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Time Format & AI Language", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = settings.timeFormat24h, onClick = { viewModel.setTimeFormat24h(true) }, label = { Text("24-Hour") })
                        FilterChip(selected = !settings.timeFormat24h, onClick = { viewModel.setTimeFormat24h(false) }, label = { Text("12-Hour") })
                        FilterChip(selected = settings.language == AppLanguage.ENGLISH, onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) }, label = { Text("English") })
                        FilterChip(selected = settings.language == AppLanguage.URDU, onClick = { viewModel.setLanguage(AppLanguage.URDU) }, label = { Text("اردو (Urdu)") })
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Visible ISS Pass Alerts", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.issPassAlertsEnabled, onCheckedChange = { viewModel.setIssPassAlerts(it) })
                    }
                }
            }

            // AI Token Management
            item {
                GlassControlPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Token Management", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (hasToken) "Status: Token stored securely in Android Keystore." else "Status: No AI Token configured.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasToken) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/apikey"))) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("GET AI TOKEN")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newTokenInput,
                        onValueChange = { newTokenInput = it },
                        label = { Text("Paste Your Token") },
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle token visibility")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_token_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.testAiToken(newTokenInput) },
                            enabled = !verifying && newTokenInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (verifying) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            else Text("Test Token")
                        }
                        Button(
                            onClick = {
                                if (viewModel.saveAiToken(newTokenInput)) newTokenInput = ""
                            },
                            enabled = newTokenInput.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Token")
                        }
                    }
                    if (hasToken) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = { viewModel.deleteAiToken() },
                            modifier = Modifier.testTag("settings_delete_token")
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text("Delete Token", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    when (verificationResult) {
                        is AiVerificationResult.Success -> {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(6.dp))
                                Text("AI CONNECTION SUCCESSFUL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        is AiVerificationResult.Failure -> {
                            Spacer(Modifier.height(8.dp))
                            NoticeBanner(verificationResult!!.let { (it as AiVerificationResult.Failure).message }, isWarning = true)
                        }
                        null -> {}
                    }
                }
            }

            // Saved Favorites
            item {
                GlassControlPanel {
                    Text("Saved Favorites (${favorites.size})", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    if (favorites.isEmpty()) {
                        Text("No favorites saved yet. Tap the star on any star, planet, satellite, or aircraft.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        favorites.forEach { fav ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.title, style = MaterialTheme.typography.bodyMedium)
                                    Text("${fav.category} • ${fav.subtitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.toggleFavorite(fav.objectKey, fav.title, fav.category, fav.subtitle) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove favorite")
                                }
                            }
                        }
                    }
                }
            }

            // Privacy & Data Source Attribution & About
            item {
                GlassControlPanel {
                    Text("Privacy & Data Sources", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Privacy: Your AI Token is encrypted locally via Android Keystore (AES-256-GCM) and never logged or shared. Your location stays on your device and is used solely for astronomical horizon math, pass predictions, local weather, and ADS-B queries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Attributions:\n• Satellite Orbital Elements: CelesTrak GP OMM (celestrak.org)\n• ADS-B Aircraft Data: adsb.lol Open Data API (api.adsb.lol)\n• Weather & Geocoding: Open-Meteo (open-meteo.com)\n• Weather Radar Tiles: RainViewer (rainviewer.com)\n• Map Basemap: © OpenStreetMap contributors © CARTO\n• Celestial Catalog & Ephemeris: Meeus / Standish JPL Elements & Hipparcos/Messier public catalogs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Aasman360 (آسمان 360) v1.0 • Explore Everything Above You.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
