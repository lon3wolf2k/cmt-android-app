package com.cmt.app.ui.screens

import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.BuildConfig
import com.cmt.app.R
import com.cmt.app.ui.components.LocationUpdates
import com.cmt.app.ui.components.hasLocationPermission
import com.cmt.app.domain.FinishPredictor
import com.cmt.app.domain.OfflineStyle
import com.cmt.app.domain.pointAtKm
import com.cmt.app.data.api.ApiRace
import kotlinx.coroutines.delay
import android.content.Context
import android.text.format.DateFormat
import java.util.Date
import com.cmt.app.domain.RouteMatcher
import com.cmt.app.domain.RouteProgress
import com.cmt.app.domain.Station
import com.cmt.app.domain.Track
import com.cmt.app.domain.TrackPoint
import com.cmt.app.domain.nextStation
import com.cmt.app.ui.AppViewModel
import com.cmt.app.ui.components.CmtTopBar
import com.cmt.app.ui.components.formatKm
import com.cmt.app.ui.theme.CmtColors
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val SRC_ROUTE = "cmt-route"
private const val SRC_DONE = "cmt-done"
private const val SRC_ME = "cmt-me"
private const val SRC_STATIONS = "cmt-stations"

@Composable
fun MapScreen(vm: AppViewModel, eventId: Long, raceId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    val events by vm.events.collectAsStateWithLifecycle()
    val race = events.data?.events?.firstOrNull { it.id == eventId }?.races?.firstOrNull { it.id == raceId }
    val track by produceState<Track?>(null, raceId) { value = vm.track(raceId) }
    val stations = remember(race) {
        race?.aidStations.orEmpty().map { Station(it.name, it.km, it.cutoff) }
    }

    // --- Location permission and updates -------------------------------------------------
    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        granted = res.values.any { it }
    }
    LaunchedEffect(Unit) {
        if (!granted) {
            launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }
    var location by remember { mutableStateOf<Location?>(null) }
    if (granted) LocationUpdates { location = it }

    val matcher = remember(track) { track?.let { RouteMatcher(it) } }
    val progress: RouteProgress? = remember(location, matcher) {
        val loc = location
        if (loc != null && matcher != null) matcher.locate(loc.latitude, loc.longitude) else null
    }

    // --- Finish estimate -------------------------------------------------------------------
    val predictor = remember(track) { track?.takeIf { it.points.size >= 2 }?.let { FinishPredictor(it) } }
    val runStart = rememberRunStart(raceId, race, progress)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    val prediction = remember(progress, runStart, now, predictor) {
        val p = progress
        val start = runStart
        if (p == null || start == null || predictor == null || p.isOffRoute()) null
        else predictor.predict(p.kmDone, now - start, nextStation(stations, p.kmDone)?.first?.km)
    }

    // --- Map -----------------------------------------------------------------------------
    var style by remember { mutableStateOf<Style?>(null) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    val offline = vm.isOfflineMapReady()
    val offlineState by vm.offlineMap.collectAsStateWithLifecycle()
    val offerMap = events.data?.offlineMap

    val dark = CmtColors.isDark
    Scaffold(topBar = { CmtTopBar(race?.title.orEmpty(), onBack) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            val t = track
            MapLibreView(Modifier.fillMaxSize()) { mapView ->
                mapView.getMapAsync { m ->
                    map = m
                    val builder = if (offline) {
                        Style.Builder().fromJson(
                            OfflineStyle.build(
                                vm.offlineMapFile.absolutePath,
                                raster = offlineState.savedTileType.lowercase() in setOf("png", "jpg", "jpeg", "webp", "avif"),
                                minZoom = offerMap?.minZoom ?: 0,
                                maxZoom = offerMap?.maxZoom ?: 14,
                                palette = if (dark) OfflineStyle.DARK else OfflineStyle.LIGHT,
                            )
                        )
                    } else {
                        Style.Builder().fromUri(if (dark) BuildConfig.ONLINE_STYLE_URL_DARK else BuildConfig.ONLINE_STYLE_URL)
                    }
                    m.setStyle(builder) { s -> style = s }
                }
            }

            // Draw the route once both the style and the GPX are ready.
            LaunchedEffect(style, t) {
                val s = style ?: return@LaunchedEffect
                if (t == null || t.points.size < 2) return@LaunchedEffect
                addRouteLayers(s, t, stations)
                val bounds = LatLngBounds.Builder().includes(t.points.map { LatLng(it.lat, it.lon) }).build()
                map?.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 80))
            }

            // Move the blue dot and the "done" part of the route on each GPS fix.
            LaunchedEffect(style, progress, location) {
                val s = style ?: return@LaunchedEffect
                val loc = location ?: return@LaunchedEffect
                s.getSourceAs<GeoJsonSource>(SRC_ME)?.setGeoJson(Point.fromLngLat(loc.longitude, loc.latitude))
                val p = progress
                if (p != null && t != null) {
                    val done = donePart(t, p)
                    if (done.size >= 2) s.getSourceAs<GeoJsonSource>(SRC_DONE)?.setGeoJson(LineString.fromLngLats(done))
                }
            }

            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusCard(
                    title = race?.title.orEmpty(),
                    granted = granted,
                    location = location,
                    progress = progress,
                    offline = offline,
                    onCenter = {
                        location?.let { map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15.0)) }
                    },
                )
                if (!granted) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.location_rationale))
                            Button(onClick = {
                                launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            }) { Text(stringResource(R.string.grant_location)) }
                        }
                    }
                }
            }

            if (progress != null) {
                ProgressCard(progress, stations, prediction, now, Modifier.align(Alignment.BottomCenter).padding(12.dp))
            }

            Text(
                stringResource(R.string.map_attribution),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 2.dp),
                color = if (CmtColors.isDark) Color(0xFFE6ECE7) else Color(0xFF17241D),
            )
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    granted: Boolean,
    location: Location?,
    progress: RouteProgress?,
    offline: Boolean,
    onCenter: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, maxLines = 1)
                val acc = location?.accuracy?.toInt() ?: 0
                val (text, color) = when {
                    !granted -> "" to Color.Unspecified
                    progress == null -> stringResource(R.string.map_waiting_gps) to MaterialTheme.colorScheme.onSurfaceVariant
                    progress.isOffRoute() -> stringResource(R.string.map_off_route, progress.offRouteM.toInt()) to CmtColors.accentText
                    else -> stringResource(R.string.map_on_route, acc) to CmtColors.ok
                }
                if (text.isNotEmpty()) Text(text, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (offline) Text(stringResource(R.string.map_offline_badge), style = MaterialTheme.typography.labelSmall, color = CmtColors.brand)
            }
            IconButton(onClick = onCenter, enabled = location != null, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.LocationOn, contentDescription = stringResource(R.string.center_on_me), tint = CmtColors.brand)
            }
        }
    }
}

@Composable
private fun ProgressCard(
    p: RouteProgress,
    stations: List<Station>,
    prediction: FinishPredictor.Prediction?,
    now: Long,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val next = nextStation(stations, p.kmDone)
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Metric(formatKm(round1(p.kmDone)), stringResource(R.string.km_done), Modifier.weight(1f))
                Metric(formatKm(round1(p.kmLeft)), stringResource(R.string.km_left), Modifier.weight(1f))
                Metric(next?.let { formatKm(round1(it.second)) } ?: "–", stringResource(R.string.km_to_station), Modifier.weight(1f))
            }
            LinearProgressIndicator(progress = { p.fraction }, modifier = Modifier.fillMaxWidth().height(8.dp), color = CmtColors.brand)
            if (next != null) {
                val s = next.first
                Text(
                    if (s.cutoff.isNotBlank()) stringResource(R.string.next_station_cutoff, s.name, s.cutoff)
                    else stringResource(R.string.next_station, s.name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                prediction?.toStationMs?.let { ms ->
                    Text(
                        stringResource(R.string.eta_station, FinishPredictor.formatDuration(ms), clock(context, now + ms)),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (prediction != null) {
                Text(
                    stringResource(
                        R.string.eta_finish,
                        clock(context, now + prediction.remainingMs),
                        FinishPredictor.formatDuration(prediction.totalMs),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = CmtColors.accentText,
                )
                Text(stringResource(R.string.eta_note), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun clock(context: Context, ms: Long): String = DateFormat.getTimeFormat(context).format(Date(ms))

/**
 * When the runner started: the race start from the site when it has a time and was
 * within 48 h, otherwise the first on-route fix near the start (saved on the phone).
 */
@Composable
private fun rememberRunStart(raceId: Long, race: ApiRace?, progress: RouteProgress?): Long? {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("runs", Context.MODE_PRIVATE) }
    val key = "start_$raceId"
    var saved by remember {
        val v = prefs.getLong(key, 0L)
        mutableStateOf(v.takeIf { it > 0 && System.currentTimeMillis() - it < 48 * 3600 * 1000L })
    }
    val fromSite = race?.let { FinishPredictor.raceStartMs(it.start, it.startTime, System.currentTimeMillis()) }
    LaunchedEffect(progress, fromSite) {
        val p = progress ?: return@LaunchedEffect
        if (fromSite == null && saved == null && !p.isOffRoute() && p.kmDone < 0.5) {
            val t = System.currentTimeMillis()
            prefs.edit().putLong(key, t).apply()
            saved = t
        }
    }
    return fromSite ?: saved
}



@Composable
private fun Metric(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

private fun round1(v: Double) = Math.round(v * 10) / 10.0

/** A MapView tied to the screen's lifecycle; destroyed when the screen leaves. */
@Composable
private fun MapLibreView(modifier: Modifier, onReady: (MapView) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
            keepScreenOn = true // the screen stays on while following the route
            onReady(this)
        }
    }
    DisposableEffect(lifecycle, mapView) {
        var destroyed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> if (!destroyed) {
                    destroyed = true
                    mapView.onDestroy()
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (!destroyed) {
                destroyed = true
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun addRouteLayers(style: Style, track: Track, stations: List<Station>) {
    if (style.getSource(SRC_ROUTE) != null) return
    val line = LineString.fromLngLats(track.points.map { Point.fromLngLat(it.lon, it.lat) })
    style.addSource(GeoJsonSource(SRC_ROUTE, line))
    style.addSource(GeoJsonSource(SRC_DONE, FeatureCollection.fromFeatures(emptyList<Feature>())))
    style.addSource(GeoJsonSource(SRC_ME, FeatureCollection.fromFeatures(emptyList<Feature>())))
    val stationPoints = stations.mapNotNull { s -> s.km?.let { track.pointAtKm(it) } }
        .map { Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat)) }
    style.addSource(GeoJsonSource(SRC_STATIONS, FeatureCollection.fromFeatures(stationPoints)))

    style.addLayer(
        LineLayer("cmt-route-line", SRC_ROUTE).withProperties(
            PropertyFactory.lineColor("#E8742A"),
            PropertyFactory.lineWidth(5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
    )
    style.addLayer(
        LineLayer("cmt-done-line", SRC_DONE).withProperties(
            PropertyFactory.lineColor("#1F3A2E"),
            PropertyFactory.lineWidth(6f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
    )
    style.addLayer(
        CircleLayer("cmt-stations-dot", SRC_STATIONS).withProperties(
            PropertyFactory.circleRadius(6f),
            PropertyFactory.circleColor("#17241D"),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2f),
        )
    )
    style.addLayer(
        CircleLayer("cmt-me-dot", SRC_ME).withProperties(
            PropertyFactory.circleRadius(9f),
            PropertyFactory.circleColor("#1A73E8"),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(3f),
        )
    )
}

/** Route points from the start up to the runner's snapped position. */
private fun donePart(track: Track, p: RouteProgress): List<Point> {
    val out = ArrayList<Point>()
    for (i in track.points.indices) {
        if (track.cumulativeKm[i] > p.kmDone) break
        out += Point.fromLngLat(track.points[i].lon, track.points[i].lat)
    }
    out += Point.fromLngLat(p.snapped.lon, p.snapped.lat)
    return out
}
