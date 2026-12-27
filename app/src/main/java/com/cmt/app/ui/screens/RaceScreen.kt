package com.cmt.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.R
import com.cmt.app.data.api.ApiRace
import com.cmt.app.domain.ElevationProfile
import com.cmt.app.domain.Track
import com.cmt.app.domain.elevationProfile
import com.cmt.app.ui.AppViewModel
import com.cmt.app.ui.components.AidStationRows
import com.cmt.app.ui.components.BigNumber
import com.cmt.app.ui.components.CmtTopBar
import com.cmt.app.ui.components.LabelText
import com.cmt.app.ui.components.RidgeHero
import com.cmt.app.ui.components.StatusBadge
import com.cmt.app.ui.components.formatDateRange
import com.cmt.app.ui.components.formatKm
import com.cmt.app.ui.components.formatMb
import com.cmt.app.ui.theme.CmtColors
import com.cmt.app.ui.theme.Ink
import com.cmt.app.ui.theme.PanelShape

@Composable
fun RaceScreen(vm: AppViewModel, eventId: Long, raceId: Long, onBack: () -> Unit, onOpenMap: () -> Unit) {
    val state by vm.events.collectAsStateWithLifecycle()
    val gpxVersion by vm.gpxVersion.collectAsStateWithLifecycle()
    val loading by vm.gpxLoading.collectAsStateWithLifecycle()
    val race = state.data?.events?.firstOrNull { it.id == eventId }?.races?.firstOrNull { it.id == raceId }
    if (race == null) {
        Scaffold(topBar = { CmtTopBar("", onBack) }) { p -> Column(Modifier.padding(p)) {} }
        return
    }
    val track by produceState<Track?>(null, raceId, gpxVersion) { value = vm.track(raceId) }
    val profile = remember(track) { track?.elevationProfile() }
    val uri = LocalUriHandler.current

    Scaffold(
        // The header colour runs up behind the status bar, so the header adds that space itself.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            // The main action, always in reach of the thumb.
            Column(Modifier.background(MaterialTheme.colorScheme.background).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = onOpenMap,
                    enabled = track != null,
                    shape = PanelShape,
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CmtColors.accentFill, contentColor = Ink),
                ) { Text(stringResource(R.string.show_live_position), style = MaterialTheme.typography.titleMedium, maxLines = 1) }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // Keeps scrolled content out from under the clock.
            Spacer(Modifier.fillMaxWidth().background(CmtColors.panel).statusBarsPadding())
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                RaceHeader(race, race.distanceKm ?: track?.totalKm, profile, onBack)

                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (race.aidStations.isNotEmpty()) {
                        Column {
                            Text(stringResource(R.string.aid_stations), style = MaterialTheme.typography.headlineSmall)
                            AidStationRows(race.aidStations)
                        }
                    }

                    if (race.finishLocation.name.isNotBlank()) {
                        Column {
                            LabelText(stringResource(R.string.finish))
                            Text(race.finishLocation.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (race.excerpt.isNotBlank()) Text(race.excerpt, style = MaterialTheme.typography.bodyLarge)

                    // Is the route on the phone?
                    val saved = vm.savedRouteSize(race)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (saved != null) {
                            Text("${stringResource(R.string.route_saved)} (${formatMb(saved)})", fontWeight = FontWeight.Bold)
                        } else {
                            LabelText(stringResource(if (race.gpx == null) R.string.gpx_missing else R.string.gpx_not_saved))
                        }
                        if (race.gpx != null && saved == null) {
                            OutlinedButton(onClick = { vm.downloadRoute(race) }, enabled = race.id !in loading, shape = PanelShape) {
                                Text(if (race.id in loading) stringResource(R.string.loading) else stringResource(R.string.download_gpx))
                            }
                        }
                    }

                    Links(race) { uri.openUri(it) }
                }
            }
        }
    }
}

/** Name, the three numbers that describe the race, and its mountain. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RaceHeader(race: ApiRace, km: Double?, profile: ElevationProfile?, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(CmtColors.panel)) {
        Row(
            Modifier.padding(start = 16.dp, end = 20.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(onClick = onBack, shape = CircleShape, color = CmtColors.tile, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), modifier = Modifier.padding(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(race.title, style = MaterialTheme.typography.headlineLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val facts = listOf(formatDateRange(race.date, ""), race.startTime, race.startLocation.name).filter { it.isNotBlank() }
                if (facts.isNotEmpty()) {
                    Text(
                        facts.joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (race.status != "scheduled") StatusBadge(race.status)
            }
        }
        // Wraps on narrow phones and with large system fonts.
        FlowRow(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BigNumber(km?.let { formatKm(it) } ?: "–", stringResource(R.string.km), size = 80.sp, modifier = Modifier.align(Alignment.Bottom))
            race.elevationGainM?.let {
                Fact("%,.0f m".format(it), stringResource(R.string.climb), Modifier.align(Alignment.Bottom))
            }
            race.cutoffHours?.let {
                Fact("${formatKm(it)} ${stringResource(R.string.unit_hours)}", stringResource(R.string.time_limit), Modifier.align(Alignment.Bottom))
            }
        }
        if (profile != null) RidgeHero(profile, race.aidStations.mapNotNull { it.km }) else Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Fact(value: String, label: String, modifier: Modifier) {
    Column(modifier.padding(bottom = 6.dp)) {
        BigNumber(value, size = 34.sp)
        LabelText(label)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Links(race: ApiRace, open: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (race.url.isNotBlank()) {
            OutlinedButton(onClick = { open(race.url) }, shape = PanelShape) { Text(stringResource(R.string.open_website)) }
        }
        if (race.registrationUrl.isNotBlank()) {
            OutlinedButton(onClick = { open(race.registrationUrl) }, shape = PanelShape) { Text(stringResource(R.string.registration)) }
        }
    }
}
