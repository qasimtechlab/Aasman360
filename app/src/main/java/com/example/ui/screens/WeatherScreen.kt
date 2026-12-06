package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.FormatUtils
import com.example.data.repository.WeatherRepository
import com.example.ui.components.DataFreshnessBadge
import com.example.ui.components.GlassControlPanel
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OrbitalLoadingIndicator
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.TelemetryStatTile
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun WeatherScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val weather by viewModel.weatherReport.collectAsStateWithLifecycle()
    val radarTimeline by viewModel.radarTimeline.collectAsStateWithLifecycle()
    val status by viewModel.weatherStatus.collectAsStateWithLifecycle()
    val loading by viewModel.weatherLoading.collectAsStateWithLifecycle()

    val frames = radarTimeline?.frames.orEmpty()
    var frameIndex by remember(frames.size) { mutableIntStateOf((frames.size - 1).coerceAtLeast(0)) }
    var isPlaying by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying, frames.size) {
        if (isPlaying && frames.isNotEmpty()) {
            while (true) {
                delay(750L)
                frameIndex = (frameIndex + 1) % frames.size
            }
        }
    }

    val activeFrame = frames.getOrNull(frameIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Weather & Radar",
                subtitle = "${settings.location.name} • Open-Meteo & RainViewer",
                trailing = {
                    IconButton(
                        onClick = {
                            viewModel.refreshWeather(forceRefresh = true)
                            viewModel.refreshRadar()
                        },
                        modifier = Modifier.testTag("weather_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh weather & radar")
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
        }

        // Interactive Weather Radar Map + Timeline Controls
        item {
            GlassControlPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Global Precipitation Radar", style = MaterialTheme.typography.titleMedium)
                    activeFrame?.let { frame ->
                        Text(
                            text = "${if (frame.isNowcast) "Nowcast" else "Observed"} • ${FormatUtils.formatShortTime(frame.timestampSeconds * 1000L, settings.timeFormat24h)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                AasmanMapLibreView(
                    centerLat = settings.location.latitude,
                    centerLon = settings.location.longitude,
                    zoom = 5.2,
                    radarTileUrlTemplate = activeFrame?.tileTemplateUrl,
                    showSatellites = false,
                    showAircraft = false,
                    showRadar = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                )
                if (frames.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier.testTag("radar_play_pause")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause radar" else "Play radar"
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Slider(
                            value = frameIndex.toFloat(),
                            onValueChange = {
                                isPlaying = false
                                frameIndex = it.toInt().coerceIn(0, frames.lastIndex)
                            },
                            valueRange = 0f..frames.lastIndex.toFloat().coerceAtLeast(1f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "Radar imagery © RainViewer • Forecast & current analysis © Open-Meteo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Loading RainViewer radar timeline...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Current Weather Details
        item {
            val w = weather
            if (loading && w == null) {
                OrbitalLoadingIndicator("Loading Open-Meteo atmospheric data...", Modifier.fillMaxWidth())
            } else if (w == null) {
                NoticeBanner(status.message ?: "Weather forecast unavailable.", isWarning = true)
            } else {
                GlassControlPanel {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = FormatUtils.formatTemp(w.currentTempC, settings.tempUnit),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${WeatherRepository.wmoCodeDescription(w.weatherCode)} • Feels like ${FormatUtils.formatTemp(w.apparentTempC, settings.tempUnit)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = WeatherRepository.skyObservingQuality(w.cloudCoverPercent),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Current Model Analysis",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Humidity", "${w.humidityPercent}%", Modifier.weight(1f))
                        TelemetryStatTile("Wind", "${FormatUtils.formatWindKmh(w.windSpeedKmh, settings.distanceUnit)} ${FormatUtils.azimuthToCompass(w.windDirectionDeg.toDouble())}", Modifier.weight(1f))
                        TelemetryStatTile("Clouds", "${w.cloudCoverPercent}%", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Pressure", "${w.pressureHpa.toInt()} hPa", Modifier.weight(1f))
                        TelemetryStatTile("Precip", String.format(Locale.US, "%.1f mm", w.precipitationMm), Modifier.weight(1f))
                        TelemetryStatTile(
                            "Visibility",
                            w.visibilityMeters?.let { FormatUtils.formatDistanceKm(it / 1000.0, settings.distanceUnit) } ?: "N/A",
                            Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryStatTile("Sunrise", w.sunriseIso?.substringAfter("T") ?: "--", Modifier.weight(1f))
                        TelemetryStatTile("Sunset", w.sunsetIso?.substringAfter("T") ?: "--", Modifier.weight(1f))
                    }
                }
            }
        }

        // Hourly Forecast
        weather?.let { w ->
            item {
                SectionHeaderRow(
                    title = "Hourly Forecast (24h)",
                    subtitle = "Open-Meteo numerical weather model forecast"
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(w.hourly) { hr ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.width(96.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = hr.isoTime.substringAfter("T"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = FormatUtils.formatTemp(hr.tempC, settings.tempUnit),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("${hr.precipProb}%", style = MaterialTheme.typography.labelSmall)
                                }
                                Text("Cloud ${hr.cloudCover}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item {
                SectionHeaderRow(
                    title = "7-Day Forecast",
                    subtitle = "Daily temperature & precipitation outlook"
                )
            }

            items(w.daily) { day ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(day.date, style = MaterialTheme.typography.titleSmall)
                            Text(
                                WeatherRepository.wmoCodeDescription(day.weatherCode),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Rain ${day.precipProbMax}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Text(
                            text = "${FormatUtils.formatTemp(day.tempMinC, settings.tempUnit)} / ${FormatUtils.formatTemp(day.tempMaxC, settings.tempUnit)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
