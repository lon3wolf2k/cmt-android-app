package com.cmt.app.ui.screens

import androidx.compose.ui.semantics.selected

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.produceState
import androidx.compose.ui.semantics.Role
import com.cmt.app.domain.ElevationProfile
import com.cmt.app.ui.components.LabelText
import com.cmt.app.ui.components.RaceRow
import com.cmt.app.ui.components.SosBar
import com.cmt.app.ui.components.shortRaceTitle
import com.cmt.app.data.SyncError
import com.cmt.app.data.api.ApiEvent
import com.cmt.app.ui.AppViewModel
import com.cmt.app.ui.components.CmtTopBar
import com.cmt.app.ui.components.daysUntil
import com.cmt.app.ui.components.formatDateRange
import com.cmt.app.ui.theme.CmtColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    vm: AppViewModel,
    onOpenEvent: (Long) -> Unit,
    onOpenRace: (Long, Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSos: () -> Unit,
) {
    val state by vm.events.collectAsStateWithLifecycle()
    val sos by vm.sos.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val all = state.data?.events.orEmpty()
    val shown = if (tab == 0) all.filter { !it.isPast } else all.filter { it.isPast }
    val gpxVersion by vm.gpxVersion.collectAsStateWithLifecycle()
    // One scale for the whole app, not per event, so every mountain can be compared.
    val profiles by produceState(emptyMap<Long, ElevationProfile>(), all, gpxVersion) { value = vm.profiles(all.flatMap { it.races }) }
    val topM = profiles.values.maxOfOrNull { it.maxM } ?: 1.0

    Scaffold(
        topBar = {
            CmtTopBar(stringResource(R.string.races_title), style = MaterialTheme.typography.displaySmall, actions = {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
                }
            })
        },
        bottomBar = { SosBar(showSos = sos.sosEnabled, onClick = onOpenSos) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            UnderlineTabs(
                options = listOf(stringResource(R.string.tab_upcoming), stringResource(R.string.tab_past)),
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            PullToRefreshBox(
                isRefreshing = state.loading,
                onRefresh = { vm.refresh() },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    state.error?.let { err ->
                        item { ErrorBanner(err) }
                    }
                    if (shown.isEmpty() && !state.loading && state.error == null) {
                        item { Text(stringResource(R.string.no_events), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(shown, key = { it.id }) { event ->
                        EventBlock(event, profiles, topM, onOpen = { onOpenEvent(event.id) }, onOpenRace = { onOpenRace(event.id, it) })
                    }
                    item { SyncLine(state.lastSync) }
                }
            }
        }
    }
}

@Composable
fun ErrorBanner(err: SyncError) {
    val text = when (err) {
        SyncError.Offline -> stringResource(R.string.error_offline)
        SyncError.NoData -> stringResource(R.string.error_no_data)
        SyncError.OldPlugin -> stringResource(R.string.error_old_plugin)
    }
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
        Text(text, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
    }
}

@Composable
private fun SyncLine(lastSync: Long) {
    val text = if (lastSync == 0L) {
        stringResource(R.string.never_synced)
    } else {
        stringResource(
            R.string.last_sync,
            DateUtils.getRelativeTimeSpanString(lastSync, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
        )
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** An event and its races. The heading opens the event (schedule, rules, links), a row opens the race. */
@Composable
private fun EventBlock(event: ApiEvent, profiles: Map<Long, ElevationProfile>, topM: Double, onOpen: () -> Unit, onOpenRace: (Long) -> Unit) {
    Column {
        val date = event.dateLabel.ifBlank { formatDateRange(event.startDate, event.endDate) }
        val days = daysUntil(event.startDate)
        val whenText = when {
            event.isPast || days == null -> ""
            days == 0L -> stringResource(R.string.today)
            days > 0 -> stringResource(R.string.in_days, days.toInt())
            else -> ""
        }
        Column(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(event.title, Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabelText(date, Modifier.weight(1f))
                if (whenText.isNotBlank()) LabelText(whenText, color = CmtColors.accentText)
            }
        }
        event.races.forEach { race ->
            RaceRow(race, profiles[race.id], topM, onClick = { onOpenRace(race.id) }, title = shortRaceTitle(event.title, race.title))
        }
    }
}

/** Two plain tabs; the chosen one is underlined in orange. */
@Composable
private fun UnderlineTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Column(
                Modifier.width(IntrinsicSize.Max).selectable(selected = on, onClick = { onSelect(i) }, role = Role.Tab),
            ) {
                Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Box(Modifier.fillMaxWidth().height(4.dp).background(if (on) CmtColors.accentFill else Color.Transparent))
            }
        }
    }
}
