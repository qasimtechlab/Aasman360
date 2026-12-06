package com.example.ui.screens

import android.view.ViewGroup
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.repository.AircraftState
import com.example.domain.astro.AstronomyEngine
import com.example.domain.astro.GroundTrackPoint
import com.example.domain.astro.PropagatedSatellite
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Simplified continental outlines (lon, lat pairs) for crisp 3D globe rendering
private val ContinentalPolygons: List<List<Pair<Double, Double>>> = listOf(
    // North America
    listOf(-168.0 to 65.0, -140.0 to 70.0, -95.0 to 70.0, -78.0 to 62.0, -55.0 to 52.0, -68.0 to 44.0, -81.0 to 25.0, -97.0 to 26.0, -88.0 to 21.0, -79.0 to 9.0, -92.0 to 15.0, -106.0 to 20.0, -117.0 to 32.0, -124.0 to 48.0, -150.0 to 60.0),
    // South America
    listOf(-79.0 to 9.0, -72.0 to 12.0, -50.0 to 1.0, -35.0 to -6.0, -40.0 to -22.0, -54.0 to -34.0, -66.0 to -54.0, -74.0 to -52.0, -71.0 to -30.0, -81.0 to -5.0),
    // Africa
    listOf(-17.0 to 15.0, -6.0 to 36.0, 10.0 to 37.0, 32.0 to 31.0, 43.0 to 12.0, 51.0 to 11.0, 40.0 to -11.0, 33.0 to -26.0, 18.0 to -35.0, 12.0 to -16.0, 9.0 to 4.0, -8.0 to 5.0),
    // Europe & Asia
    listOf(-9.0 to 37.0, -9.0 to 43.0, 2.0 to 51.0, 8.0 to 58.0, 25.0 to 70.0, 60.0 to 70.0, 105.0 to 76.0, 170.0 to 66.0, 160.0 to 54.0, 141.0 to 46.0, 129.0 to 35.0, 121.0 to 31.0, 108.0 to 16.0, 103.0 to 1.0, 96.0 to 16.0, 80.0 to 8.0, 68.0 to 24.0, 56.0 to 26.0, 48.0 to 30.0, 35.0 to 31.0, 26.0 to 38.0, 14.0 to 40.0, 3.0 to 43.0),
    // Australia
    listOf(114.0 to -22.0, 130.0 to -12.0, 142.0 to -11.0, 153.0 to -27.0, 149.0 to -38.0, 136.0 to -35.0, 115.0 to -34.0)
)

/**
 * Interactive 3D Orthographic Earth Globe with real Sun terminator shadow,
 * touch rotation, ISS/satellite ground tracks, aircraft markers, and observer beacon.
 */
@Composable
fun InteractiveEarthGlobe(
    userLat: Double,
    userLon: Double,
    issState: PropagatedSatellite?,
    issGroundTrack: List<GroundTrackPoint>,
    satellites: List<PropagatedSatellite>,
    aircraft: List<AircraftState>,
    nowMillis: Long,
    modifier: Modifier = Modifier
) {
    var centerLon by remember(userLon) { mutableFloatStateOf(userLon.toFloat()) }
    var centerLat by remember(userLat) { mutableFloatStateOf(userLat.toFloat().coerceIn(-65f, 65f)) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val sunSubPoint = remember(nowMillis / 60_000L) { AstronomyEngine.sunSubSolarLatLon(nowMillis) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(270.dp)
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF0B1C3A), Color(0xFF040814))
                )
            )
            .border(1.dp, primary.copy(alpha = 0.25f), MaterialTheme.shapes.large)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    centerLon = ((centerLon - dragAmount.x * 0.35f + 540f) % 360f) - 180f
                    centerLat = (centerLat + dragAmount.y * 0.28f).coerceIn(-75f, 75f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = (size.minDimension * 0.42f)

            fun project(latDeg: Double, lonDeg: Double): Triple<Float, Float, Boolean> {
                val phi = Math.toRadians(latDeg)
                val lam = Math.toRadians(lonDeg)
                val phi0 = Math.toRadians(centerLat.toDouble())
                val lam0 = Math.toRadians(centerLon.toDouble())

                val cosC = sin(phi0) * sin(phi) + cos(phi0) * cos(phi) * cos(lam - lam0)
                val x = radius * cos(phi) * sin(lam - lam0)
                val y = -radius * (cos(phi0) * sin(phi) - sin(phi0) * cos(phi) * cos(lam - lam0))
                return Triple(cx + x.toFloat(), cy + y.toFloat(), cosC >= 0.0)
            }

            // Outer atmospheric glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius * 1.24f
                ),
                radius = radius * 1.24f,
                center = Offset(cx, cy)
            )

            // Ocean sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0E2C56), Color(0xFF071630), Color(0xFF030A18)),
                    center = Offset(cx - radius * 0.25f, cy - radius * 0.25f),
                    radius = radius * 1.5f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )

            // Graticule grid
            for (lat in -60..60 step 30) {
                val path = Path()
                var started = false
                for (lon in -180..180 step 10) {
                    val (px, py, vis) = project(lat.toDouble(), lon.toDouble())
                    if (vis) {
                        if (!started) {
                            path.moveTo(px, py)
                            started = true
                        } else {
                            path.lineTo(px, py)
                        }
                    } else {
                        started = false
                    }
                }
                drawPath(path, color = primary.copy(alpha = 0.14f), style = Stroke(width = 1.dp.toPx()))
            }

            // Continents
            for (poly in ContinentalPolygons) {
                val path = Path()
                var started = false
                for ((lon, lat) in poly) {
                    val (px, py, vis) = project(lat, lon)
                    if (vis) {
                        if (!started) {
                            path.moveTo(px, py)
                            started = true
                        } else {
                            path.lineTo(px, py)
                        }
                    }
                }
                if (started) {
                    drawPath(path, color = Color(0xFF1F4E6E).copy(alpha = 0.55f))
                    drawPath(path, color = primary.copy(alpha = 0.45f), style = Stroke(width = 1.1.dp.toPx()))
                }
            }

            // Real solar terminator shadow sampling (points facing away from Sun)
            val sunPhi = Math.toRadians(sunSubPoint.first)
            val sunLam = Math.toRadians(sunSubPoint.second)
            for (lat in -75..75 step 15) {
                for (lon in -175..175 step 15) {
                    val pPhi = Math.toRadians(lat.toDouble())
                    val pLam = Math.toRadians(lon.toDouble())
                    val sunDot = sin(sunPhi) * sin(pPhi) + cos(sunPhi) * cos(pPhi) * cos(pLam - sunLam)
                    if (sunDot < -0.05) {
                        val (px, py, vis) = project(lat.toDouble(), lon.toDouble())
                        if (vis) {
                            drawCircle(
                                color = Color(0x5502050D),
                                radius = radius * 0.13f,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }

            // ISS Ground Track
            if (issGroundTrack.size > 1) {
                val trackPath = Path()
                var started = false
                for (pt in issGroundTrack) {
                    val (px, py, vis) = project(pt.latitudeDeg, pt.longitudeDeg)
                    if (vis) {
                        if (!started) {
                            trackPath.moveTo(px, py)
                            started = true
                        } else {
                            trackPath.lineTo(px, py)
                        }
                    } else {
                        started = false
                    }
                }
                drawPath(trackPath, color = secondary, style = Stroke(width = 2.dp.toPx()))
            }

            // Cataloged Satellites
            satellites.take(35).forEach { sat ->
                val (px, py, vis) = project(sat.latitudeDeg, sat.longitudeDeg)
                if (vis) {
                    drawCircle(color = primary.copy(alpha = 0.85f), radius = 3.dp.toPx(), center = Offset(px, py))
                }
            }

            // Nearby ADS-B Aircraft
            aircraft.take(30).forEach { ac ->
                val (px, py, vis) = project(ac.latitude, ac.longitude)
                if (vis) {
                    drawCircle(color = Color(0xFFFFB74D), radius = 2.5.dp.toPx(), center = Offset(px, py))
                }
            }

            // User location beacon
            val (ux, uy, uVis) = project(userLat, userLon)
            if (uVis) {
                drawCircle(color = tertiary.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = Offset(ux, uy))
                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = Offset(ux, uy))
            }

            // ISS live marker
            issState?.let { iss ->
                val (ix, iy, iVis) = project(iss.latitudeDeg, iss.longitudeDeg)
                if (iVis) {
                    drawCircle(color = secondary.copy(alpha = 0.35f), radius = 12.dp.toPx(), center = Offset(ix, iy))
                    drawCircle(color = secondary, radius = 5.5.dp.toPx(), center = Offset(ix, iy))
                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(ix, iy))
                }
            }

            // Limb ring
            drawCircle(
                color = primary.copy(alpha = 0.5f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Globe HUD caption
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Drag to rotate • Solar terminator live",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LegendPill("ISS", MaterialTheme.colorScheme.secondary)
                LegendPill("Sats", MaterialTheme.colorScheme.primary)
                LegendPill("Flights", Color(0xFFFFB74D))
            }
        }
    }
}

@Composable
private fun LegendPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color, RoundedCornerShape(50))
            )
            Spacer(Modifier.size(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}

/**
 * Interactive MapLibre Earth Map supporting Carto Dark Matter basemap,
 * live RainViewer weather radar raster layer, ISS ground track, satellites, and aircraft markers.
 */
@Composable
fun AasmanMapLibreView(
    centerLat: Double,
    centerLon: Double,
    zoom: Double = 3.5,
    issState: PropagatedSatellite? = null,
    issGroundTrack: List<GroundTrackPoint> = emptyList(),
    satellites: List<PropagatedSatellite> = emptyList(),
    aircraft: List<AircraftState> = emptyList(),
    radarTileUrlTemplate: String? = null,
    showSatellites: Boolean = true,
    showAircraft: Boolean = true,
    showRadar: Boolean = true,
    onMapClickLatLon: ((Double, Double) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapInitFailed by remember { mutableStateOf(false) }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }

    val mapView = remember {
        runCatching {
            MapView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        }.getOrElse {
            mapInitFailed = true
            null
        }
    }

    if (mapView == null || mapInitFailed) {
        // Fallback tactical radar grid if OpenGL MapView cannot initialize (e.g., headless test runner)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(Color(0xFF071124)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("MapLibre Interactive Canvas", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Center: %.2f°, %.2f° • Sats: %d • Flights: %d".format(centerLat, centerLon, satellites.size, aircraft.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onDestroy() }
        }
    }

    // Build Carto Dark Matter raster style JSON (attribution-compliant, HTTPS, zero key needed)
    val baseStyleJson = remember {
        """
        {
          "version": 8,
          "name": "Aasman360 Dark Earth",
          "sources": {
            "carto-dark": {
              "type": "raster",
              "tiles": ["https://a.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}.png"],
              "tileSize": 256,
              "attribution": "© OpenStreetMap contributors © CARTO"
            }
          },
          "layers": [
            {
              "id": "carto-dark-layer",
              "type": "raster",
              "source": "carto-dark",
              "minzoom": 0,
              "maxzoom": 19
            }
          ]
        }
        """.trimIndent()
    }

    LaunchedEffect(mapLibreMap, centerLat, centerLon, zoom) {
        mapLibreMap?.cameraPosition = CameraPosition.Builder()
            .target(LatLng(centerLat, centerLon))
            .zoom(zoom)
            .build()
    }

    LaunchedEffect(
        mapLibreMap,
        radarTileUrlTemplate,
        showRadar,
        issState,
        issGroundTrack,
        satellites,
        aircraft,
        showSatellites,
        showAircraft,
        centerLat,
        centerLon
    ) {
        val map = mapLibreMap ?: return@LaunchedEffect
        map.getStyle { style ->
            updateMapOverlays(
                style = style,
                userLat = centerLat,
                userLon = centerLon,
                issState = issState,
                issGroundTrack = issGroundTrack,
                satellites = if (showSatellites) satellites else emptyList(),
                aircraft = if (showAircraft) aircraft else emptyList(),
                radarUrl = if (showRadar) radarTileUrlTemplate else null
            )
        }
    }

    Box(modifier = modifier.clip(MaterialTheme.shapes.medium)) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        mapLibreMap = map
                        map.uiSettings.isRotateGesturesEnabled = true
                        map.uiSettings.isTiltGesturesEnabled = true
                        map.uiSettings.isAttributionEnabled = true
                        map.setStyle(Style.Builder().fromJson(baseStyleJson)) { style ->
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(centerLat, centerLon))
                                .zoom(zoom)
                                .build()
                            updateMapOverlays(
                                style = style,
                                userLat = centerLat,
                                userLon = centerLon,
                                issState = issState,
                                issGroundTrack = issGroundTrack,
                                satellites = if (showSatellites) satellites else emptyList(),
                                aircraft = if (showAircraft) aircraft else emptyList(),
                                radarUrl = if (showRadar) radarTileUrlTemplate else null
                            )
                        }
                        if (onMapClickLatLon != null) {
                            map.addOnMapClickListener { latLng ->
                                onMapClickLatLon(latLng.latitude, latLng.longitude)
                                true
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun updateMapOverlays(
    style: Style,
    userLat: Double,
    userLon: Double,
    issState: PropagatedSatellite?,
    issGroundTrack: List<GroundTrackPoint>,
    satellites: List<PropagatedSatellite>,
    aircraft: List<AircraftState>,
    radarUrl: String?
) {
    // 1. RainViewer Radar Raster Layer
    runCatching {
        style.removeLayer("rainviewer-layer")
        style.removeSource("rainviewer-source")
        if (!radarUrl.isNullOrBlank()) {
            val tileSet = TileSet("2.2.0", radarUrl)
            tileSet.minZoom = 0f
            tileSet.maxZoom = 7f
            style.addSource(RasterSource("rainviewer-source", tileSet, 256))
            style.addLayer(
                RasterLayer("rainviewer-layer", "rainviewer-source").withProperties(
                    PropertyFactory.rasterOpacity(0.72f)
                )
            )
        }
    }

    // 2. ISS Ground Track Line
    runCatching {
        val trackFeatures = mutableListOf<Feature>()
        if (issGroundTrack.size > 1) {
            var segment = mutableListOf<Point>()
            var prevLon = issGroundTrack.first().longitudeDeg
            for (pt in issGroundTrack) {
                if (kotlin.math.abs(pt.longitudeDeg - prevLon) > 180.0 && segment.size > 1) {
                    trackFeatures.add(Feature.fromGeometry(LineString.fromLngLats(segment)))
                    segment = mutableListOf()
                }
                segment.add(Point.fromLngLat(pt.longitudeDeg, pt.latitudeDeg))
                prevLon = pt.longitudeDeg
            }
            if (segment.size > 1) {
                trackFeatures.add(Feature.fromGeometry(LineString.fromLngLats(segment)))
            }
        }
        val fc = FeatureCollection.fromFeatures(trackFeatures)
        val existing = style.getSourceAs<GeoJsonSource>("iss-track-source")
        if (existing != null) {
            existing.setGeoJson(fc)
        } else {
            style.addSource(GeoJsonSource("iss-track-source", fc))
            style.addLayer(
                LineLayer("iss-track-layer", "iss-track-source").withProperties(
                    PropertyFactory.lineColor("#1DE9B6"),
                    PropertyFactory.lineWidth(2.4f),
                    PropertyFactory.lineOpacity(0.85f)
                )
            )
        }
    }

    // 3. Satellites Markers
    runCatching {
        val satFeatures = satellites.take(120).map {
            Feature.fromGeometry(Point.fromLngLat(it.longitudeDeg, it.latitudeDeg))
        }
        val fc = FeatureCollection.fromFeatures(satFeatures)
        val existing = style.getSourceAs<GeoJsonSource>("sat-source")
        if (existing != null) {
            existing.setGeoJson(fc)
        } else {
            style.addSource(GeoJsonSource("sat-source", fc))
            style.addLayer(
                CircleLayer("sat-layer", "sat-source").withProperties(
                    PropertyFactory.circleColor("#00E5FF"),
                    PropertyFactory.circleRadius(4.2f),
                    PropertyFactory.circleStrokeWidth(1f),
                    PropertyFactory.circleStrokeColor("#040814")
                )
            )
        }
    }

    // 4. Aircraft Markers
    runCatching {
        val acFeatures = aircraft.take(150).map {
            Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude))
        }
        val fc = FeatureCollection.fromFeatures(acFeatures)
        val existing = style.getSourceAs<GeoJsonSource>("ac-source")
        if (existing != null) {
            existing.setGeoJson(fc)
        } else {
            style.addSource(GeoJsonSource("ac-source", fc))
            style.addLayer(
                CircleLayer("ac-layer", "ac-source").withProperties(
                    PropertyFactory.circleColor("#FFB74D"),
                    PropertyFactory.circleRadius(4.5f),
                    PropertyFactory.circleStrokeWidth(1f),
                    PropertyFactory.circleStrokeColor("#040814")
                )
            )
        }
    }

    // 5. ISS & User Marker
    runCatching {
        val markerFeatures = buildList {
            add(Feature.fromGeometry(Point.fromLngLat(userLon, userLat)).apply { addStringProperty("kind", "user") })
            issState?.let {
                add(Feature.fromGeometry(Point.fromLngLat(it.longitudeDeg, it.latitudeDeg)).apply { addStringProperty("kind", "iss") })
            }
        }
        val fc = FeatureCollection.fromFeatures(markerFeatures)
        val existing = style.getSourceAs<GeoJsonSource>("hero-markers-source")
        if (existing != null) {
            existing.setGeoJson(fc)
        } else {
            style.addSource(GeoJsonSource("hero-markers-source", fc))
            style.addLayer(
                CircleLayer("hero-markers-layer", "hero-markers-source").withProperties(
                    PropertyFactory.circleColor("#1DE9B6"),
                    PropertyFactory.circleRadius(7.0f),
                    PropertyFactory.circleStrokeWidth(2.0f),
                    PropertyFactory.circleStrokeColor("#FFFFFF")
                )
            )
        }
    }
}
