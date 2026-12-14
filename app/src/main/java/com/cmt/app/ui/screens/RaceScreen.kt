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
import com.cmt.app.ui.components.BentoPanel
import com.cmt.app.ui.components.BigNumber
import com.cmt.app.ui.components.EyebrowText
import com.cmt.app.ui.theme.Ink
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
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
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (race.status != "scheduled") StatusBadge(race.status)
                val date = formatDateRange(race.date, "")
                if (date.isNotBlank()) {
                    EyebrowText(date + (race.startTime.ifBlank { null }?.let { " · $it" } ?: ""))
                }
            }

            // Bento: distance large on the left, ascent and cut-off stacked on the right.
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val km = race.distanceKm ?: track?.totalKm
                BentoPanel(Modifier.weight(1f).fillMaxHeight()) {
                    EyebrowText(stringResource(R.string.label_distance))
                    Spacer(Modifier.weight(1f))
                    BigNumber(km?.let { formatKm(it) } ?: "–", stringResource(R.string.km), size = 64.sp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(
                        race.elevationGainM?.let { "%,.0f".format(it) } ?: "–",
                        stringResource(R.string.label_ascent),
                        Modifier.fillMaxWidth(),
                        unit = "m",
                        size = 30.sp,
                    )
                    StatTile(
                        race.cutoffHours?.let { formatKm(it) } ?: "–",
                        stringResource(R.string.label_cutoff),
                        Modifier.fillMaxWidth(),
                        unit = stringResource(R.string.unit_hours),
                        size = 30.sp,
                    )
                }
            }

            track?.let {
                if (it.hasElevation) {
                    BentoPanel {
                        EyebrowText(stringResource(R.string.label_elevation))
                        ElevationProfile(it, race.aidStations)
                    }
                }
            }

            if (race.aidStations.isNotEmpty()) AidStationsTable(race.aidStations)

            val hasPlaces = race.startLocation.name.isNotBlank() || race.finishLocation.name.isNotBlank() || race.excerpt.isNotBlank()
            if (hasPlaces) {
                BentoPanel(Modifier.fillMaxWidth()) {
                    if (race.startLocation.name.isNotBlank()) {
                        EyebrowText(stringResource(R.string.start))
                        Text(race.startLocation.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    }
                    if (race.finishLocation.name.isNotBlank()) {
                        EyebrowText(stringResource(R.string.finish))
                        Text(race.finishLocation.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    }
                    if (race.excerpt.isNotBlank()) Text(race.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // GPX status.
            BentoPanel(Modifier.fillMaxWidth()) {
                val saved = vm.savedRouteSize(race)
                EyebrowText(stringResource(R.string.route_gpx))
                val status = when {
                    race.gpx == null -> stringResource(R.string.gpx_missing)
                    saved != null -> stringResource(R.string.gpx_saved, formatMb(saved))
                    else -> stringResource(R.string.gpx_not_saved)
                }
                Text(status, color = if (saved != null) CmtColors.ok else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                if (race.gpx != null && saved == null) {
                    OutlinedButton(onClick = { vm.downloadRoute(race) }, enabled = race.id !in loading) {
                        Text(if (race.id in loading) stringResource(R.string.loading) else stringResource(R.string.download_gpx))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (race.url.isNotBlank()) {
                    OutlinedButton(onClick = { uri.openUri(race.url) }) { Text(stringResource(R.string.open_website)) }
                }
                if (race.registrationUrl.isNotBlank()) {
                    OutlinedButton(onClick = { uri.openUri(race.registrationUrl) }) { Text(stringResource(R.string.registration)) }
                }
            }

            // The main action: lime, full width, pill shaped.
            Button(
                onClick = onOpenMap,
                enabled = track != null,
                shape = RoundedCornerShape(30.dp),
                modifier = Modifier.fillMaxWidth().height(60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CmtColors.accentFill, contentColor = Ink),
            ) { Text(stringResource(R.string.show_live_position), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium) }
            Spacer(Modifier.height(8.dp))
        }
    }
}
