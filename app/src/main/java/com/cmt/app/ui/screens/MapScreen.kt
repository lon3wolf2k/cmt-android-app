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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.unit.sp
import com.cmt.app.ui.components.BigNumber
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.BuildConfig
import com.cmt.app.R
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.cmt.app.domain.ElevationProfile
import com.cmt.app.domain.elevationProfile
import com.cmt.app.ui.components.LabelText
import com.cmt.app.ui.components.RidgeProgress
import com.cmt.app.ui.components.SosMapButtons
import com.cmt.app.ui.theme.PanelShape
import com.cmt.app.ui.components.AppSettingsButton
import com.cmt.app.ui.components.GpsOffCard
import com.cmt.app.ui.components.rememberLocationEnabled
import com.cmt.app.ui.components.rememberOnline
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
import com.cmt.app.domain.nextStation
import com.cmt.app.ui.AppViewModel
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
fun MapScreen(vm: AppViewModel, eventId: Long, raceId: Long, onBack: () -> Unit, onOpenSos: () -> Unit) {
    val context = LocalContext.current
    val events by vm.events.collectAsStateWithLifecycle()
    val race = events.data?.events?.firstOrNull { it.id == eventId }?.races?.firstOrNull { it.id == raceId }
    val track by produceState<Track?>(null, raceId) { value = vm.track(raceId) }
    val profile = remember(track) { track?.elevationProfile() }
    val sos by vm.sos.collectAsStateWithLifecycle()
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
    val online = rememberOnline()
    val gpsOn = rememberLocationEnabled()
    val offlineState by vm.offlineMap.collectAsStateWithLifecycle()
    val offerMap = events.data?.offlineMap

    val dark = CmtColors.isDark
    // Height of the progress panel, so the map's own logo and credits stay visible above it.
    var panelPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.getTop(density)
    // True once the runner has moved the map or centred it: then the app leaves the camera alone.
    var cameraTaken by remember { mutableStateOf(false) }
    LaunchedEffect(map, panelPx) {
        val ui = map?.uiSettings ?: return@LaunchedEffect
        val gap = with(density) { 4.dp.roundToPx() }
        ui.setLogoMargins(gap, gap, gap, panelPx + gap)
        ui.setAttributionMargins(with(density) { 92.dp.roundToPx() }, gap, gap, panelPx + gap)
    }
    // Full-bleed map: no top bar, the controls float over it.
    Scaffold { _ ->
        Box(Modifier.fillMaxSize()) {
            val t = track
            MapLibreView(Modifier.fillMaxSize()) { mapView ->
                mapView.getMapAsync { m ->
                    m.addOnCameraMoveStartedListener { reason ->
                        if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) cameraTaken = true
                    }
                    map = m
                }
            }

            // The base map follows the theme, also when the phone turns dark or light during a run.
            LaunchedEffect(map, dark) {
                val m = map ?: return@LaunchedEffect
                style = null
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
                m.setStyle(builder) { s ->
                    if (dark && !offline) MapTint.forest(s)
                    style = s
                }
            }

            // Draw the route once both the style and the GPX are ready.
            LaunchedEffect(style, t) {
                val s = style ?: return@LaunchedEffect
                if (t == null || t.points.size < 2) return@LaunchedEffect
                addRouteLayers(s, t, stations, dark)
            }

            // Show the whole route in the part of the map that nothing covers, until the runner moves the map.
            LaunchedEffect(map, t, panelPx) {
                val m = map ?: return@LaunchedEffect
                if (cameraTaken || t == null || t.points.size < 2) return@LaunchedEffect
                val bounds = LatLngBounds.Builder().includes(t.points.map { LatLng(it.lat, it.lon) }).build()
                val edge = with(density) { 24.dp.roundToPx() }
                val top = statusBar + with(density) { 92.dp.roundToPx() }
                val bottom = panelPx + with(density) { 36.dp.roundToPx() }
                val update = if (m.height - top - bottom > 4 * edge) {
                    CameraUpdateFactory.newLatLngBounds(bounds, edge, top, edge, bottom)
                } else {
                    CameraUpdateFactory.newLatLngBounds(bounds, edge)
                }
                m.moveCamera(update)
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

            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusCard(
                    onBack = onBack,
                    title = race?.title.orEmpty(),
                    granted = granted,
                    location = location,
                    progress = progress,
                    offline = offline,
                )
                if (!granted) {
                    Surface(shape = PanelShape, color = CmtColors.panel) {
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
                    Surface(shape = PanelShape, color = CmtColors.panel) {
                        Text(
                            stringResource(if (offerMap != null) R.string.map_no_basemap_download else R.string.map_no_basemap),
                            Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                val buttons: @Composable () -> Unit = {
                    SosMapButtons(showSos = sos.sosEnabled, onSos = onOpenSos)
                    Button(
                        onClick = {
                            cameraTaken = true
                            location?.let { map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15.0)) }
                        },
                        enabled = location != null,
                        shape = PanelShape,
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CmtColors.control,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            disabledContainerColor = CmtColors.control,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.size(60.dp),
                    ) { Icon(painterResource(R.drawable.ic_my_location), contentDescription = stringResource(R.string.center_on_me)) }
                }
                val place = Modifier.align(Alignment.End).padding(horizontal = 16.dp, vertical = 8.dp)
                    .then(if (progress == null) Modifier.navigationBarsPadding() else Modifier)
                // On a short screen a column would reach up to the status card, so they stand side by side.
                if (LocalConfiguration.current.screenHeightDp < 720) {
                    Row(place, horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
                } else {
                    Column(place, verticalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
                }
                Text(
                    stringResource(R.string.map_attribution),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.End)
                        .then(if (progress == null) Modifier.navigationBarsPadding() else Modifier)
                        .padding(end = 8.dp, bottom = 4.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (progress != null) {
                    ProgressPanel(progress, profile, stations, prediction, now, Modifier.onSizeChanged { panelPx = it.height })
                }
            }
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
) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onBack, shape = PanelShape, color = CmtColors.control, contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(60.dp).heightIn(min = 60.dp).fillMaxHeight(),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        }
        Surface(shape = PanelShape, color = CmtColors.control, contentColor = MaterialTheme.colorScheme.onSurface, modifier = Modifier.heightIn(min = 60.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.Center) {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val acc = location?.accuracy?.toInt() ?: 0
                val normal = MaterialTheme.colorScheme.onSurface
                val (text, color) = when {
                    !granted -> "" to normal
                    progress == null -> stringResource(R.string.map_waiting_gps) to normal
                    progress.isOffRoute() -> stringResource(R.string.map_off_route, progress.offRouteM.toInt()) to CmtColors.warn
                    else -> stringResource(R.string.map_on_route, acc) to normal
                }
                if (text.isNotEmpty()) Text(text, color = color, style = MaterialTheme.typography.labelLarge, maxLines = 2)
                if (offline) Text(stringResource(R.string.map_offline_badge), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Done, left and what comes next. Progress is drawn on the race's own mountain. */
@Composable
private fun ProgressPanel(
    p: RouteProgress,
    profile: ElevationProfile?,
    stations: List<Station>,
    prediction: FinishPredictor.Prediction?,
    now: Long,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val km = stringResource(R.string.km)
    val next = nextStation(stations, p.kmDone)
    Surface(modifier = modifier.fillMaxWidth(), color = CmtColors.panel) {
        Column(Modifier.navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    LabelText(stringResource(R.string.live_done))
                    BigNumber(formatKm(round1(p.kmDone)), km, size = 88.sp, color = CmtColors.accentText)
                }
                Column(Modifier.padding(bottom = 6.dp), horizontalAlignment = Alignment.End) {
                    LabelText(stringResource(R.string.live_left))
                    BigNumber(formatKm(round1(p.kmLeft)), km, size = 52.sp)
                }
            }
            if (profile != null) {
                RidgeProgress(profile, p.fraction, next?.first?.km)
            } else {
                LinearProgressIndicator(
                    progress = { p.fraction },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                    color = CmtColors.accentFill,
                    trackColor = CmtColors.ridge,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
            }
            if (next != null || prediction != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        if (next != null) {
                            val s = next.first
                            Text(
                                stringResource(R.string.station_in_km, s.name, formatKm(round1(next.second))),
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val eta = prediction?.toStationMs?.let {
                                stringResource(R.string.live_station_eta, FinishPredictor.formatDuration(it), clock(context, now + it))
                            }
                            val limit = s.cutoff.ifBlank { null }?.let { stringResource(R.string.limit, it) }
                            // The time to the station matters more than the words "next aid station".
                            LabelText(listOfNotNull(eta ?: stringResource(R.string.next_station_label), limit).joinToString(", "))
                        }
                    }
                    if (prediction != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            BigNumber(clock(context, now + prediction.remainingMs), size = 28.sp)
                            LabelText(stringResource(R.string.live_finish))
                        }
                    }
                }
            }
            if (prediction != null) {
                Text(stringResource(R.string.eta_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    // A casing keeps the route apart from roads of a similar colour.
    val casing = if (dark) "#0B1712" else "#14271E"
    fun line(id: String, source: String, color: String, width: Float) = style.addLayer(
        LineLayer(id, source).withProperties(
            PropertyFactory.lineColor(color),
            PropertyFactory.lineWidth(width),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        )
    )
    line("cmt-route-casing", SRC_ROUTE, casing, 9f)
    line("cmt-route-line", SRC_ROUTE, ORANGE, 5.5f)
    // The part already run: pale, so the orange shows what is still ahead.
    line("cmt-done-line", SRC_DONE, if (dark) "#E9EFE6" else "#B4CDB9", 5.5f)
    style.addLayer(
        CircleLayer("cmt-stations-dot", SRC_STATIONS).withProperties(
            PropertyFactory.circleRadius(6f),
            PropertyFactory.circleColor("#14271E"),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2.5f),
        )
    )
    style.addLayer(
        CircleLayer("cmt-me-halo", SRC_ME).withProperties(
            PropertyFactory.circleRadius(22f),
            PropertyFactory.circleColor(ORANGE),
            PropertyFactory.circleOpacity(0.28f),
        )
    )
    style.addLayer(
        CircleLayer("cmt-me-dot", SRC_ME).withProperties(
            PropertyFactory.circleRadius(9f),
            PropertyFactory.circleColor(ORANGE),
            PropertyFactory.circleStrokeColor(if (dark) "#0B1712" else "#FFFFFF"),
            PropertyFactory.circleStrokeWidth(4f),
        )
    )
}

private const val ORANGE = "#F58220"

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
