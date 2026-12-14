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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.unit.sp
import com.cmt.app.ui.components.BigNumber
import com.cmt.app.ui.components.Chip
import com.cmt.app.ui.components.EyebrowText
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.painterResource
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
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
import com.cmt.app.ui.components.AppSettingsButton
import com.cmt.app.ui.components.GpsOffCard
import com.cmt.app.ui.components.rememberLocationEnabled
import com.cmt.app.ui.components.rememberOnline
import com.cmt.app.ui.components.LocationUpdates
import com.cmt.app.ui.components.hasLocationPermission
import com.cmt.app.domain.FinishPredictor
import com.cmt.app.domain.OfflineStyle
import com.cmt.app.domain.bearingDeg
import com.cmt.app.domain.lerpBearing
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
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.HillshadeLayer
import org.maplibre.android.style.sources.RasterDemSource
import org.maplibre.android.style.sources.TileSet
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
private const val SRC_DEM = "cmt-dem"
private const val LAYER_HILLSHADE = "cmt-hillshade"

/** Free elevation tiles (AWS Open Data "Terrain Tiles", terrarium encoding, no key). */
private const val DEM_TILES = "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png"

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

    // --- Fly-along preview --------------------------------------------------------------
    var flyMode by remember { mutableStateOf(false) }
    var flying by remember { mutableStateOf(false) }
    var flyKm by remember { mutableDoubleStateOf(0.0) }

    // --- Map -----------------------------------------------------------------------------
    var style by remember { mutableStateOf<Style?>(null) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    val offline = vm.isOfflineMapReady()
    val online = rememberOnline()
    val gpsOn = rememberLocationEnabled()
    val offlineState by vm.offlineMap.collectAsStateWithLifecycle()
    val offerMap = events.data?.offlineMap

    val dark = CmtColors.isDark
    // Full-bleed map: no top bar, the controls float over it.
    Scaffold { _ ->
        Box(Modifier.fillMaxSize()) {
            val t = track
            MapLibreView(Modifier.fillMaxSize()) { mapView ->
                mapView.getMapAsync { m ->
                    map = m
                    // Touching the map pauses the fly-along.
                    m.addOnCameraMoveStartedListener { reason ->
                        if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) flying = false
                    }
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
                addRouteLayers(s, t, stations, dark)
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

            // Fly-along: the camera follows the route, tilted, over shaded relief.
            LaunchedEffect(flyMode, style) {
                val s = style ?: return@LaunchedEffect
                if (flyMode && !offline) addHillshade(s, dark)
                s.getLayer(LAYER_HILLSHADE)?.setProperties(
                    PropertyFactory.visibility(if (flyMode) Property.VISIBLE else Property.NONE)
                )
            }
            LaunchedEffect(flying, style, t) {
                val m = map ?: return@LaunchedEffect
                if (!flying || style == null || t == null || t.points.size < 2) return@LaunchedEffect
                val total = t.totalKm
                // About 1.2 s per km, between 40 s and 2.5 min for the whole route.
                val kmPerMs = total / (total * 1200.0).coerceIn(40_000.0, 150_000.0)
                if (flyKm >= total) flyKm = 0.0
                var bearing = m.cameraPosition.bearing
                var last = 0L
                while (flyKm < total) {
                    withFrameNanos { ns ->
                        val dt = if (last == 0L) 0L else (ns - last) / 1_000_000L
                        last = ns
                        flyKm = (flyKm + dt * kmPerMs).coerceAtMost(total)
                    }
                    bearing = flyCamera(m, t, flyKm, bearing, 0.05)
                }
                flying = false
            }

            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusCard(
                    onBack = onBack,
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
                            AppSettingsButton()
                        }
                    }
                } else if (!gpsOn) {
                    GpsOffCard()
                }
                if (!online && !offline) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                        Text(
                            stringResource(if (offerMap != null) R.string.map_no_basemap_download else R.string.map_no_basemap),
                            Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            if (t != null && t.points.size >= 2 && !flyMode) {
                OutlinedButton(
                    onClick = {
                        flyMode = true
                        flying = true
                    },
                    modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 92.dp, end = 12.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = CmtColors.panel),
                    border = null,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.fly_start))
                }
            }

            if (flyMode && t != null) {
                FlyCard(
                    track = t,
                    km = flyKm,
                    playing = flying,
                    online = !offline,
                    onPlayPause = { flying = !flying },
                    onSeek = { km ->
                        flying = false
                        flyKm = km
                        map?.let { flyCamera(it, t, km, it.cameraPosition.bearing, 1.0) }
                    },
                    onClose = {
                        flying = false
                        flyMode = false
                        map?.let { m ->
                            val bounds = LatLngBounds.Builder().includes(t.points.map { LatLng(it.lat, it.lon) }).build()
                            m.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 80))
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp),
                )
            } else if (progress != null) {
                ProgressCard(progress, stations, prediction, now, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp))
            }

            Text(
                stringResource(R.string.map_attribution),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 6.dp, bottom = 2.dp),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun StatusCard(
    onBack: () -> Unit,
    title: String,
    granted: Boolean,
    location: Location?,
    progress: RouteProgress?,
    offline: Boolean,
    onCenter: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(onClick = onBack, shape = CircleShape, color = CmtColors.panel, modifier = Modifier.size(48.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        }
        Surface(shape = RoundedCornerShape(24.dp), color = CmtColors.panel, modifier = Modifier.weight(1f)) {
            Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                    val acc = location?.accuracy?.toInt() ?: 0
                    val (text, color) = when {
                        !granted -> "" to Color.Unspecified
                        progress == null -> stringResource(R.string.map_waiting_gps) to MaterialTheme.colorScheme.onSurfaceVariant
                        progress.isOffRoute() -> stringResource(R.string.map_off_route, progress.offRouteM.toInt()) to CmtColors.warn
                        else -> stringResource(R.string.map_on_route, acc) to CmtColors.ok
                    }
                    if (text.isNotEmpty()) Text(text, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (offline) Text(stringResource(R.string.map_offline_badge), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onCenter, enabled = location != null, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Filled.LocationOn, contentDescription = stringResource(R.string.center_on_me), tint = CmtColors.brand)
                }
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
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = CmtColors.panel, shadowElevation = 6.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    EyebrowText(stringResource(R.string.live_done))
                    BigNumber(formatKm(round1(p.kmDone)), stringResource(R.string.km), size = 64.sp, color = CmtColors.accentText)
                }
                if (prediction != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        EyebrowText(stringResource(R.string.live_finish))
                        BigNumber(clock(context, now + prediction.remainingMs), size = 32.sp)
                        Text(
                            stringResource(R.string.live_total, FinishPredictor.formatDuration(prediction.totalMs)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { p.fraction },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = CmtColors.accentFill,
                trackColor = CmtColors.tile,
                drawStopIndicator = {},
                gapSize = 0.dp,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile(formatKm(round1(p.kmLeft)), stringResource(R.string.km_left), Modifier.weight(1f))
                Tile(next?.let { formatKm(round1(it.second)) } ?: "–", stringResource(R.string.km_to_station), Modifier.weight(1f))
            }
            if (next != null) {
                val s = next.first
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val label = listOfNotNull(s.name, s.km?.let { formatKm(it) }, s.cutoff.ifBlank { null }?.let { "cut-off $it" })
                        .joinToString(" · ")
                    Chip(label, highlighted = true)
                    prediction?.toStationMs?.let { ms ->
                        Chip(stringResource(R.string.live_station_eta, FinishPredictor.formatDuration(ms), clock(context, now + ms)))
                    }
                }
            }
            if (prediction != null) {
                Text(stringResource(R.string.eta_note), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Tile(value: String, label: String, modifier: Modifier) {
    Surface(modifier, color = CmtColors.tile, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            EyebrowText(label)
            BigNumber(value, size = 28.sp)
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
private fun FlyCard(
    track: Track,
    km: Double,
    playing: Boolean,
    online: Boolean,
    onPlayPause: () -> Unit,
    onSeek: (Double) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val total = track.totalKm
    val here = track.pointAtKm(km)
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = CmtColors.panel, shadowElevation = 6.dp) {
        Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPlayPause) {
                    if (playing) Icon(painterResource(R.drawable.ic_pause), contentDescription = stringResource(R.string.fly_pause))
                    else Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.fly_play))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.fly_position, formatKm(round1(km)), formatKm(round1(total))),
                        fontWeight = FontWeight.Bold,
                    )
                    here?.ele?.let {
                        Text(stringResource(R.string.fly_elevation, it.toInt()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.fly_close)) }
            }
            Slider(
                value = if (total > 0) (km / total).toFloat() else 0f,
                onValueChange = { onSeek(it * total) },
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            if (online) {
                Text(
                    stringResource(R.string.fly_terrain_credit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

/** Puts the tilted camera at [km], turning towards the route ahead. Returns the new bearing. */
private fun flyCamera(map: MapLibreMap, track: Track, km: Double, bearing: Double, turn: Double): Double {
    val here = track.pointAtKm(km) ?: return bearing
    val ahead = track.pointAtKm((km + 0.4).coerceAtMost(track.totalKm)) ?: here
    val b = if (ahead.lat == here.lat && ahead.lon == here.lon) bearing else lerpBearing(bearing, bearingDeg(here, ahead), turn)
    map.moveCamera(
        CameraUpdateFactory.newCameraPosition(
            CameraPosition.Builder().target(LatLng(here.lat, here.lon)).zoom(14.0).tilt(60.0).bearing(b).build()
        )
    )
    return b
}

/** Shaded relief under the route, from free elevation tiles. Added once, hidden when not flying. */
private fun addHillshade(style: Style, dark: Boolean) {
    if (style.getSource(SRC_DEM) != null) return
    val tiles = TileSet("2.1.0", DEM_TILES).apply {
        encoding = "terrarium"
        setMaxZoom(14f)
        attribution = "Terrain Tiles: Mapzen, AWS Open Data"
    }
    style.addSource(RasterDemSource(SRC_DEM, tiles, 256))
    val layer = HillshadeLayer(LAYER_HILLSHADE, SRC_DEM).withProperties(
        PropertyFactory.hillshadeExaggeration(if (dark) 0.6f else 0.5f),
        PropertyFactory.hillshadeShadowColor(arrayOf(if (dark) "#000000" else "#3B4A3F")),
        PropertyFactory.hillshadeHighlightColor(arrayOf(if (dark) "#5A6B60" else "#FFFFFF")),
    )
    if (style.getLayer("cmt-route-glow") != null) style.addLayerBelow(layer, "cmt-route-glow") else style.addLayer(layer)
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

private fun addRouteLayers(style: Style, track: Track, stations: List<Station>, dark: Boolean) {
    if (style.getSource(SRC_ROUTE) != null) return
    val line = LineString.fromLngLats(track.points.map { Point.fromLngLat(it.lon, it.lat) })
    style.addSource(GeoJsonSource(SRC_ROUTE, line))
    style.addSource(GeoJsonSource(SRC_DONE, FeatureCollection.fromFeatures(emptyList<Feature>())))
    style.addSource(GeoJsonSource(SRC_ME, FeatureCollection.fromFeatures(emptyList<Feature>())))
    val stationPoints = stations.mapNotNull { s -> s.km?.let { track.pointAtKm(it) } }
        .map { Feature.fromGeometry(Point.fromLngLat(it.lon, it.lat)) }
    style.addSource(GeoJsonSource(SRC_STATIONS, FeatureCollection.fromFeatures(stationPoints)))

    // Dark map: a soft lime glow under the route. Light map: a dark casing, since lime
    // alone is too faint on a pale background.
    style.addLayer(
        LineLayer("cmt-route-glow", SRC_ROUTE).withProperties(
            PropertyFactory.lineColor(if (dark) LIME else "#111413"),
            PropertyFactory.lineWidth(if (dark) 14f else 8f),
            PropertyFactory.lineOpacity(if (dark) 0.35f else 0.9f),
            PropertyFactory.lineBlur(if (dark) 6f else 0f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
    )
    style.addLayer(
        LineLayer("cmt-route-line", SRC_ROUTE).withProperties(
            PropertyFactory.lineColor(LIME),
            PropertyFactory.lineWidth(5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
    )
    // The part already run: muted, so the lime shows what is still ahead.
    style.addLayer(
        LineLayer("cmt-done-line", SRC_DONE).withProperties(
            PropertyFactory.lineColor(if (dark) "#EDEBE4" else "#5B615D"),
            PropertyFactory.lineOpacity(if (dark) 0.6f else 1f),
            PropertyFactory.lineWidth(6f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
    )
    style.addLayer(
        CircleLayer("cmt-stations-dot", SRC_STATIONS).withProperties(
            PropertyFactory.circleRadius(6f),
            PropertyFactory.circleColor("#0B0D0C"),
            PropertyFactory.circleStrokeColor("#EDEBE4"),
            PropertyFactory.circleStrokeWidth(2f),
        )
    )
    style.addLayer(
        CircleLayer("cmt-me-halo", SRC_ME).withProperties(
            PropertyFactory.circleRadius(18f),
            PropertyFactory.circleColor(LIME),
            PropertyFactory.circleOpacity(0.25f),
        )
    )
    style.addLayer(
        CircleLayer("cmt-me-dot", SRC_ME).withProperties(
            PropertyFactory.circleRadius(9f),
            PropertyFactory.circleColor(LIME),
            PropertyFactory.circleStrokeColor("#0B0D0C"),
            PropertyFactory.circleStrokeWidth(3f),
        )
    )
}

private const val LIME = "#C6F24E"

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
