package com.cmt.app.ui.screens

import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.sp
import com.cmt.app.ui.components.BigNumber
import com.cmt.app.ui.components.EyebrowText
import com.cmt.app.ui.theme.SosRed
import com.cmt.app.ui.theme.TileShape

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.R
import com.cmt.app.data.SyncError
import com.cmt.app.data.api.ApiEvent
import com.cmt.app.ui.AppViewModel
import com.cmt.app.ui.components.CmtTopBar
import com.cmt.app.ui.components.daysUntil
import com.cmt.app.ui.components.formatDateRange
import com.cmt.app.ui.components.formatKm
import com.cmt.app.ui.theme.CmtColors
import com.cmt.app.ui.theme.Ink
import com.cmt.app.ui.components.TorchMode
import com.cmt.app.ui.components.rememberTorch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(vm: AppViewModel, onOpenEvent: (Long) -> Unit, onOpenSettings: () -> Unit, onOpenSos: () -> Unit) {
    val state by vm.events.collectAsStateWithLifecycle()
    val sos by vm.sos.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val all = state.data?.events.orEmpty()
    val shown = if (tab == 0) all.filter { !it.isPast } else all.filter { it.isPast }

    Scaffold(
        topBar = {
            CmtTopBar(stringResource(R.string.races_title)) {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
                }
            }
        },
        bottomBar = { SosBar(showSos = sos.sosEnabled, onClick = onOpenSos) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Segmented(
                options = listOf(stringResource(R.string.tab_upcoming), stringResource(R.string.tab_past)),
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            PullToRefreshBox(
                isRefreshing = state.loading,
                onRefresh = { vm.refresh() },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    state.error?.let { err ->
                        item { ErrorBanner(err) }
                    }
                    if (shown.isEmpty() && !state.loading && state.error == null) {
                        item { Text(stringResource(R.string.no_events), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(shown, key = { it.id }) { event ->
                        EventCard(event) { onOpenEvent(event.id) }
                    }
                    item { SyncLine(state.lastSync) }
                }
            }
        }
    }
}

/** Always visible under the list, so it is one tap away. */
@Composable
private fun SosBar(showSos: Boolean, onClick: () -> Unit) {
    val torch = rememberTorch()
    if (!showSos && !torch.available) return
    // A floating capsule dock, clear of the screen edges.
    Surface(
        modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        color = CmtColors.tile,
        shape = RoundedCornerShape(36.dp),
        shadowElevation = 8.dp,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showSos) {
                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(containerColor = SosRed, contentColor = Color.White),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.sos_button), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (torch.available) {
                TorchButtons(torch.mode, torch.set)
            }
        }
    }
}

/**
 * Tap: steady light on or off (any light off). The arrow beside it offers the
 * flashing distress signals, which keep going on every screen of the app.
 */
@Composable
private fun TorchButtons(mode: TorchMode, set: (TorchMode) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val on = mode != TorchMode.OFF
    val colors = if (on) {
        ButtonDefaults.buttonColors(containerColor = TorchYellow, contentColor = Ink)
    } else {
        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface)
    }
    val label = stringResource(
        when (mode) {
            TorchMode.OFF -> R.string.flashlight_state_off
            TorchMode.STEADY -> R.string.flashlight_state_on
            TorchMode.SOS -> R.string.flashlight_sos
            TorchMode.MOUNTAIN -> R.string.flashlight_mountain
        },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(
            onClick = { set(if (on) TorchMode.OFF else TorchMode.STEADY) },
            colors = colors,
            shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 6.dp, bottomEnd = 6.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.height(56.dp).semantics { stateDescription = label },
        ) {
            Icon(painterResource(R.drawable.ic_flashlight), contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(
                when (mode) {
                    TorchMode.SOS -> "SOS"
                    TorchMode.MOUNTAIN -> stringResource(R.string.flashlight_mountain_short)
                    else -> stringResource(R.string.flashlight)
                },
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        Box {
            Button(
                onClick = { menu = true },
                colors = colors,
                shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 28.dp, bottomEnd = 28.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.height(56.dp).width(40.dp),
            ) {
                Icon(Icons.Filled.ArrowDropDown, contentDescription = stringResource(R.string.flashlight_modes))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                listOf(
                    TorchMode.STEADY to R.string.flashlight_steady,
                    TorchMode.SOS to R.string.flashlight_sos,
                    TorchMode.MOUNTAIN to R.string.flashlight_mountain,
                ).forEach { (m, text) ->
                    DropdownMenuItem(
                        text = {
                            Text(stringResource(text), fontWeight = if (m == mode) FontWeight.Bold else FontWeight.Normal)
                        },
                        onClick = {
                            menu = false
                            set(m)
                        },
                    )
                }
                if (on) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.flashlight_turn_off)) },
                        onClick = {
                            menu = false
                            set(TorchMode.OFF)
                        },
                    )
                }
            }
        }
    }
}

private val TorchYellow = Color(0xFFFFD54F)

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventCard(event: ApiEvent, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CmtColors.panel,
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val date = event.dateLabel.ifBlank { formatDateRange(event.startDate, event.endDate) }
            val days = daysUntil(event.startDate)
            val whenText = when {
                event.isPast || days == null -> ""
                days == 0L -> stringResource(R.string.today)
                days > 0 -> stringResource(R.string.in_days, days.toInt())
                else -> ""
            }
            if (date.isNotBlank() || whenText.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EyebrowText(date, Modifier.weight(1f))
                    if (whenText.isNotBlank()) EyebrowText(whenText, color = CmtColors.accentText)
                }
            }
            Text(event.title, style = MaterialTheme.typography.headlineMedium)
            val places = event.races.map { it.startLocation.name }.filter { it.isNotBlank() }.distinct()
            if (places.isNotEmpty()) {
                Text(places.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (event.races.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    event.races.forEach { race ->
                        Surface(color = CmtColors.tile, shape = TileShape) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                val km = race.distanceKm
                                if (km != null) {
                                    BigNumber(formatKm(km), stringResource(R.string.km), size = 28.sp)
                                    Text(race.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                } else {
                                    Text(race.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Two-way switch drawn as a pill with a sliding light segment. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxWidth(), color = CmtColors.panel, shape = RoundedCornerShape(24.dp)) {
        Row(Modifier.padding(4.dp)) {
            options.forEachIndexed { i, label ->
                val on = i == selected
                Surface(
                    onClick = { onSelect(i) },
                    modifier = Modifier.weight(1f).height(40.dp).semantics { this.selected = on },
                    shape = RoundedCornerShape(20.dp),
                    color = if (on) MaterialTheme.colorScheme.inverseSurface else Color.Transparent,
                    contentColor = if (on) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
