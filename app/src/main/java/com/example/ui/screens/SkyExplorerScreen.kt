package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.FormatUtils
import com.example.domain.astro.CelestialCatalog
import com.example.domain.astro.CelestialCategory
import com.example.domain.astro.ComputedCelestialBody
import com.example.ui.components.GlassControlPanel
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeaderRow
import com.example.ui.viewmodel.MainViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ExploreScreen(
    viewModel: MainViewModel,
    initialSubMode: Int = 0
) {
    var subMode by remember(initialSubMode) { mutableIntStateOf(initialSubMode) } // 0 = Sky Explorer, 1 = Interactive Earth Map

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = subMode == 0,
                    onClick = { subMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("explore_mode_sky")
                ) {
                    Text("Sky Explorer")
                }
                SegmentedButton(
                    selected = subMode == 1,
                    onClick = { subMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("explore_mode_map")
                ) {
                    Text("Earth Map")
                }
            }
        }

        if (subMode == 0) {
            SkyExplorerContent(viewModel)
        } else {
            InteractiveEarthMapContent(viewModel)
        }
    }
}

@Composable
private fun SkyExplorerContent(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bodies by viewModel.celestialBodies.collectAsStateWithLifecycle()
    val customObsMillis by viewModel.skyObservationMillis.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val activeObsMillis = customObsMillis ?: nowMillis

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<CelestialCategory?>(null) }
    var arSensorMode by remember { mutableStateOf(false) }
    var visibleOnly by remember { mutableStateOf(false) }

    val filteredBodies = remember(bodies, searchQuery, selectedCategory, visibleOnly) {
        bodies.filter { body ->
            val matchQuery = searchQuery.isBlank() ||
                body.spec.name.contains(searchQuery, ignoreCase = true) ||
                body.spec.subtitle.contains(searchQuery, ignoreCase = true) ||
                (body.spec.constellation?.contains(searchQuery, ignoreCase = true) == true)
            val matchCat = selectedCategory == null || body.spec.category == selectedCategory
            val matchVis = !visibleOnly || body.horizontal.isVisibleAboveHorizon
            matchQuery && matchCat && matchVis
        }.sortedByDescending { it.horizontal.altitudeDeg }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Sky Dome & Ephemeris",
                subtitle = "${settings.location.name} • ${FormatUtils.formatTimestampDate(activeObsMillis, settings.timeFormat24h)}",
                trailing = {
                    FilterChip(
                        selected = arSensorMode,
                        onClick = { arSensorMode = !arSensorMode },
                        label = { Text(if (arSensorMode) "AR On" else "2D/AR") },
                        leadingIcon = { Icon(Icons.Rounded.ScreenRotation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("sky_ar_toggle")
                    )
                }
            )
            if (arSensorMode) {
                Spacer(Modifier.height(6.dp))
                NoticeBanner(
                    text = "AR Compass Mode active: Point phone skyward. To calibrate sensors, move device in a figure-8 motion. Tap 2D/AR to return to touch pan."
                )
            }
            Spacer(Modifier.height(8.dp))
            SkyDomeCanvas(
                bodies = bodies,
                arModeEnabled = arSensorMode,
                onSelectBody = { viewModel.openCelestialDetail(it) }
            )
        }

        // Observation Time Controls
        item {
            GlassControlPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (customObsMillis == null) "Live Observation Time" else "Simulated Time",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    if (customObsMillis != null) {
                        TextButton(onClick = { viewModel.setSkyObservationTime(null) }) {
                            Text("Reset to Now")
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val offsets = listOf(
                        "Live" to null,
                        "-3h" to (activeObsMillis - 3 * 3_600_000L),
                        "-1h" to (activeObsMillis - 3_600_000L),
                        "+1h" to (activeObsMillis + 3_600_000L),
                        "+3h" to (activeObsMillis + 3 * 3_600_000L),
                        "+6h" to (activeObsMillis + 6 * 3_600_000L),
                        "+12h" to (activeObsMillis + 12 * 3_600_000L)
                    )
                    items(offsets) { (label, target) ->
                        FilterChip(
                            selected = (target == null && customObsMillis == null),
                            onClick = { viewModel.setSkyObservationTime(target) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Search & Filter
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search planets, stars, constellations, Messier...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sky_search_input")
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = visibleOnly,
                        onClick = { visibleOnly = !visibleOnly },
                        label = { Text("Above Horizon") },
                        leadingIcon = { Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${bodies.size})") }
                    )
                }
                val cats = listOf(
                    CelestialCategory.PLANET to "Planets",
                    CelestialCategory.STAR_SYSTEM to "Sun",
                    CelestialCategory.MOON to "Moon",
                    CelestialCategory.BRIGHT_STAR to "Stars",
                    CelestialCategory.DEEP_SKY to "Galaxies & Nebulae"
                )
                items(cats) { (cat, label) ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(label) }
                    )
                }
            }
        }

        items(filteredBodies, key = { it.spec.id }) { body ->
            CelestialObjectRow(
                body = body,
                use24h = settings.timeFormat24h,
                onClick = { viewModel.openCelestialDetail(body) }
            )
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SkyDomeCanvas(
    bodies: List<ComputedCelestialBody>,
    arModeEnabled: Boolean,
    onSelectBody: (ComputedCelestialBody) -> Unit
) {
    val context = LocalContext.current
    var azimuthOffsetDeg by remember { mutableFloatStateOf(0f) }
    var pitchTiltDeg by remember { mutableFloatStateOf(0f) }

    if (arModeEnabled) {
        DisposableEffect(context) {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val rotSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val listener = object : SensorEventListener {
                private val rotMatrix = FloatArray(9)
                private val orientation = FloatArray(3)
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    SensorManager.getOrientation(rotMatrix, orientation)
                    val azDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    val pitchDeg = Math.toDegrees(orientation[1].toDouble()).toFloat()
                    azimuthOffsetDeg = -azDeg
                    pitchTiltDeg = pitchDeg.coerceIn(-45f, 45f)
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            if (sm != null && rotSensor != null) {
                sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose { sm?.unregisterListener(listener) }
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val bodyById = remember(bodies) { bodies.associateBy { it.spec.id } }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(310.dp)
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF0A1633), Color(0xFF040814))
                )
            )
            .border(1.dp, primary.copy(alpha = 0.25f), MaterialTheme.shapes.large)
            .pointerInput(arModeEnabled) {
                if (!arModeEnabled) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        azimuthOffsetDeg = (azimuthOffsetDeg + drag.x * 0.4f) % 360f
                        pitchTiltDeg = (pitchTiltDeg + drag.y * 0.2f).coerceIn(-35f, 35f)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f + pitchTiltDeg * 1.4f
            val radius = size.minDimension * 0.43f

            fun projectSky(azDeg: Double, altDeg: Double): Offset? {
                if (altDeg < -2.0) return null
                val r = radius * ((90.0 - altDeg.coerceAtLeast(0.0)) / 90.0).toFloat()
                val angleRad = Math.toRadians(azDeg + azimuthOffsetDeg - 90.0)
                return Offset(
                    cx + r * cos(angleRad).toFloat(),
                    cy + r * sin(angleRad).toFloat()
                )
            }

            // Altitude circles (Horizon, 30°, 60°)
            drawCircle(color = primary.copy(alpha = 0.35f), radius = radius, center = Offset(cx, cy), style = Stroke(width = 1.5.dp.toPx()))
            drawCircle(color = primary.copy(alpha = 0.14f), radius = radius * 0.66f, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
            drawCircle(color = primary.copy(alpha = 0.14f), radius = radius * 0.33f, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))

            // Cardinal labels
            val cardinals = listOf(0.0 to "N", 90.0 to "E", 180.0 to "S", 270.0 to "W")
            for ((az, lbl) in cardinals) {
                val angleRad = Math.toRadians(az + azimuthOffsetDeg - 90.0)
                val lx = cx + (radius + 14.dp.toPx()) * cos(angleRad).toFloat()
                val ly = cy + (radius + 14.dp.toPx()) * sin(angleRad).toFloat()
                val measured = textMeasurer.measure(lbl, style = TextStyle(color = primary, fontSize = 11.sp))
                drawText(measured, topLeft = Offset(lx - measured.size.width / 2f, ly - measured.size.height / 2f))
            }

            // Constellation Stick Lines
            for (constellation in CelestialCatalog.constellations) {
                for ((aId, bId) in constellation.starPairs) {
                    val a = bodyById[aId] ?: continue
                    val b = bodyById[bId] ?: continue
                    val pa = projectSky(a.horizontal.azimuthDeg, a.horizontal.altitudeDeg) ?: continue
                    val pb = projectSky(b.horizontal.azimuthDeg, b.horizontal.altitudeDeg) ?: continue
                    drawLine(
                        color = primary.copy(alpha = 0.28f),
                        start = pa,
                        end = pb,
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            // Stars, Deep Sky, Planets, Sun, Moon
            for (body in bodies) {
                val pt = projectSky(body.horizontal.azimuthDeg, body.horizontal.altitudeDeg) ?: continue
                val (dotColor, dotRadius) = when (body.spec.id) {
                    "sun" -> Color(0xFFFFD54F) to 7.dp.toPx()
                    "moon" -> Color(0xFFE2E8F0) to 6.dp.toPx()
                    "mars" -> Color(0xFFFF7043) to 4.8.dp.toPx()
                    "venus" -> Color(0xFFFFF59D) to 5.dp.toPx()
                    "jupiter" -> Color(0xFFFFCC80) to 5.2.dp.toPx()
                    "saturn" -> Color(0xFFE6EE9C) to 4.8.dp.toPx()
                    else -> when (body.spec.category) {
                        CelestialCategory.DEEP_SKY -> Color(0xFFB388FF) to 3.8.dp.toPx()
                        CelestialCategory.PLANET -> secondary to 4.dp.toPx()
                        else -> {
                            val mag = body.magnitude ?: 2.0
                            val sizePx = (4.2f - mag.toFloat() * 0.6f).coerceIn(1.8f, 4.8f).dp.toPx()
                            Color.White to sizePx
                        }
                    }
                }
                drawCircle(color = dotColor, radius = dotRadius, center = pt)
                if (body.spec.category != CelestialCategory.BRIGHT_STAR || (body.magnitude ?: 3.0) < 0.9) {
                    val lbl = textMeasurer.measure(
                        body.spec.name.substringBefore(" ("),
                        style = TextStyle(color = dotColor.copy(alpha = 0.92f), fontSize = 10.sp)
                    )
                    drawText(lbl, topLeft = Offset(pt.x + 6.dp.toPx(), pt.y - 6.dp.toPx()))
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (arModeEnabled) "AR Orientation Active" else "Drag to rotate sky azimuth",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CelestialObjectRow(
    body: ComputedCelestialBody,
    use24h: Boolean,
    onClick: () -> Unit
) {
    val horiz = body.horizontal
    val visColor = if (horiz.isVisibleAboveHorizon) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("celestial_row_${body.spec.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (horiz.isVisibleAboveHorizon) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(body.spec.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${body.spec.subtitle} • Mag ${body.magnitude?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val riseStr = body.riseTimeMillis?.let { FormatUtils.formatShortTime(it, use24h) } ?: "--"
                val setStr = body.setTimeMillis?.let { FormatUtils.formatShortTime(it, use24h) } ?: "--"
                Text(
                    text = "Rise $riseStr • Set $setStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format(Locale.US, "Alt %.1f°", horiz.altitudeDeg),
                    style = MaterialTheme.typography.labelMedium,
                    color = visColor
                )
                Text(
                    text = String.format(Locale.US, "Az %.0f° %s", horiz.azimuthDeg, FormatUtils.azimuthToCompass(horiz.azimuthDeg)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InteractiveEarthMapContent(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val issState by viewModel.issState.collectAsStateWithLifecycle()
    val issGroundTrack by viewModel.issGroundTrack.collectAsStateWithLifecycle()
    val satellites by viewModel.propagatedSatellites.collectAsStateWithLifecycle()
    val aircraft by viewModel.aircraftList.collectAsStateWithLifecycle()
    val radarTimeline by viewModel.radarTimeline.collectAsStateWithLifecycle()
    val cityResults by viewModel.locationSearchResults.collectAsStateWithLifecycle()

    var showSatellites by remember { mutableStateOf(true) }
    var showAircraft by remember { mutableStateOf(true) }
    var showRadar by remember { mutableStateOf(true) }
    var mapSearchQuery by remember { mutableStateOf("") }
    var focusLat by remember(settings.location) { mutableStateOf(settings.location.latitude) }
    var focusLon by remember(settings.location) { mutableStateOf(settings.location.longitude) }

    val latestRadarUrl = radarTimeline?.frames?.lastOrNull()?.tileTemplateUrl

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = mapSearchQuery,
                onValueChange = {
                    mapSearchQuery = it
                    viewModel.searchCities(it)
                },
                label = { Text("Search location on Earth") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    focusLat = settings.location.latitude
                    focusLon = settings.location.longitude
                },
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = "Center on my location")
            }
        }

        if (cityResults.isNotEmpty() && mapSearchQuery.isNotBlank()) {
            GlassControlPanel {
                cityResults.take(4).forEach { place ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                focusLat = place.latitude
                                focusLon = place.longitude
                                mapSearchQuery = ""
                                viewModel.refreshAircraft(place.latitude, place.longitude, force = true)
                            }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(place.displayLabel, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            String.format(Locale.US, "%.2f°, %.2f°", place.latitude, place.longitude),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Layer Controls
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = showSatellites,
                    onClick = { showSatellites = !showSatellites },
                    label = { Text("Satellites (${satellites.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            item {
                FilterChip(
                    selected = showAircraft,
                    onClick = { showAircraft = !showAircraft },
                    label = { Text("Aircraft (${aircraft.size})") }
                )
            }
            item {
                FilterChip(
                    selected = showRadar,
                    onClick = { showRadar = !showRadar },
                    label = { Text("Weather Radar") }
                )
            }
        }

        AasmanMapLibreView(
            centerLat = focusLat,
            centerLon = focusLon,
            zoom = 3.6,
            issState = issState,
            issGroundTrack = issGroundTrack,
            satellites = satellites,
            aircraft = aircraft,
            radarTileUrlTemplate = latestRadarUrl,
            showSatellites = showSatellites,
            showAircraft = showAircraft,
            showRadar = showRadar,
            onMapClickLatLon = { lat, lon ->
                viewModel.refreshAircraft(lat, lon, force = true)
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Text(
            text = "Basemap: © OpenStreetMap contributors © CARTO • Radar: RainViewer • Orbits: CelesTrak SGP4 • Airspace: adsb.lol",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}
