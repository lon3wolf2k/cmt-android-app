package com.cmt.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.R
import com.cmt.app.domain.Track
import com.cmt.app.ui.AppViewModel
import com.cmt.app.ui.components.AidStationsTable
import com.cmt.app.ui.components.CmtTopBar
import com.cmt.app.ui.components.ElevationProfile
import com.cmt.app.ui.components.StatTile
import com.cmt.app.ui.components.StatusBadge
import com.cmt.app.ui.components.formatDateRange
import com.cmt.app.ui.components.formatKm
import com.cmt.app.ui.components.formatMb
import com.cmt.app.ui.theme.CmtColors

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
    val uri = LocalUriHandler.current

    Scaffold(topBar = { CmtTopBar(race.title, onBack) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(race.status)
                val date = formatDateRange(race.date, "")
                if (date.isNotBlank()) {
                    Text(date + (race.startTime.ifBlank { null }?.let { " · $it" } ?: ""), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val km = race.distanceKm ?: track?.totalKm
                StatTile(km?.let { formatKm(it) } ?: "–", stringResource(R.string.km), Modifier.weight(1f))
                StatTile(race.elevationGainM?.let { "%.0f".format(it) } ?: "–", stringResource(R.string.m_ascent), Modifier.weight(1f))
                StatTile(race.cutoffHours?.let { formatKm(it) } ?: "–", stringResource(R.string.cutoff_hours), Modifier.weight(1f))
            }

            track?.let { if (it.hasElevation) ElevationProfile(it, race.aidStations) }

            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (race.startLocation.name.isNotBlank()) Text(stringResource(R.string.start) + ": " + race.startLocation.name)
                    if (race.finishLocation.name.isNotBlank()) Text(stringResource(R.string.finish) + ": " + race.finishLocation.name)
                    if (race.excerpt.isNotBlank()) Text(race.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (race.url.isNotBlank()) {
                OutlinedButton(onClick = { uri.openUri(race.url) }) { Text(stringResource(R.string.open_website)) }
            }

            if (race.aidStations.isNotEmpty()) {
                Text(stringResource(R.string.aid_stations).uppercase(), fontWeight = FontWeight.ExtraBold, color = CmtColors.brand)
                AidStationsTable(race.aidStations)
            }

            // GPX card and the live map button.
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val saved = vm.savedRouteSize(race)
                    Row(Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.route_gpx), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        val status = when {
                            race.gpx == null -> stringResource(R.string.gpx_missing)
                            saved != null -> stringResource(R.string.gpx_saved, formatMb(saved))
                            else -> stringResource(R.string.gpx_not_saved)
                        }
                        Text(status, color = if (saved != null) CmtColors.ok else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                    }
                    if (race.gpx != null && saved == null) {
                        OutlinedButton(onClick = { vm.downloadRoute(race) }, enabled = race.id !in loading) {
                            Text(if (race.id in loading) stringResource(R.string.loading) else stringResource(R.string.download_gpx))
                        }
                    }
                    Button(
                        onClick = onOpenMap,
                        enabled = track != null,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    ) { Text(stringResource(R.string.show_live_position), fontWeight = FontWeight.ExtraBold) }
                }
            }
            if (race.registrationUrl.isNotBlank()) {
                OutlinedButton(onClick = { uri.openUri(race.registrationUrl) }) { Text(stringResource(R.string.registration)) }
            }
        }
    }
}
