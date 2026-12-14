package com.cmt.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.R
import com.cmt.app.data.api.ApiEvent
import com.cmt.app.data.api.ApiRace
import com.cmt.app.ui.AppViewModel
import com.cmt.app.ui.components.CmtTopBar
import com.cmt.app.ui.components.HtmlText
import com.cmt.app.ui.components.StatusBadge
import com.cmt.app.ui.components.formatDateRange
import com.cmt.app.ui.components.formatKm
import com.cmt.app.ui.theme.Ink
import com.cmt.app.ui.theme.Lime

private data class Section(val title: Int, val html: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventScreen(vm: AppViewModel, eventId: Long, onBack: () -> Unit, onOpenRace: (Long) -> Unit) {
    val state by vm.events.collectAsStateWithLifecycle()
    val event = state.data?.events?.firstOrNull { it.id == eventId }
    if (event == null) {
        Scaffold(topBar = { CmtTopBar("", onBack) }) { p -> Column(Modifier.padding(p)) {} }
        return
    }

    val s = event.sections
    val sections = listOf(
        Section(R.string.section_info, s.info),
        Section(R.string.section_schedule, s.schedule),
        Section(R.string.section_announcement, s.announcement),
        Section(R.string.section_rules, s.rules),
        Section(R.string.section_access, s.access),
        Section(R.string.section_travel, s.travel),
        Section(R.string.section_contact, s.contact),
    ).filter { it.html.isNotBlank() }
    var tab by rememberSaveable(eventId) { mutableIntStateOf(0) }

    Scaffold(topBar = { CmtTopBar(event.title, onBack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            ScrollableTabRow(
                selectedTabIndex = tab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.background,
                divider = {},
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.section_races)) })
                sections.forEachIndexed { i, sec ->
                    Tab(selected = tab == i + 1, onClick = { tab = i + 1 }, text = { Text(stringResource(sec.title)) })
                }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val date = event.dateLabel.ifBlank { formatDateRange(event.startDate, event.endDate) }
                if (date.isNotBlank()) com.cmt.app.ui.components.EyebrowText(date)
                LinkButtons(event)
                if (tab == 0) {
                    event.races.forEach { race -> RaceRow(race) { onOpenRace(race.id) } }
                } else {
                    sections.getOrNull(tab - 1)?.let { HtmlText(it.html, Modifier.fillMaxWidth()) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkButtons(event: ApiEvent) {
    val uri = LocalUriHandler.current
    val l = event.links
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (l.registration.isNotBlank()) {
            Button(
                onClick = { uri.openUri(l.registration) },
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink),
            ) { Text(stringResource(R.string.registration) + " ›", fontWeight = FontWeight.Bold) }
        }
        listOf(
            R.string.live_timing to l.live,
            R.string.participants to l.participants,
            R.string.results to l.results,
            R.string.gallery to l.gallery,
        ).filter { it.second.isNotBlank() }.forEach { (label, url) ->
            OutlinedButton(onClick = { uri.openUri(url) }) { Text(stringResource(label)) }
        }
    }
}

@Composable
private fun RaceRow(race: ApiRace, onClick: () -> Unit) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = com.cmt.app.ui.theme.PanelShape,
        color = com.cmt.app.ui.theme.CmtColors.panel,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            race.distanceKm?.let {
                com.cmt.app.ui.components.BigNumber(formatKm(it), stringResource(R.string.km), size = 34.sp, modifier = Modifier.padding(end = 14.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(race.title, style = MaterialTheme.typography.titleLarge)
                val facts = listOfNotNull(
                    race.elevationGainM?.let { "%.0f m D+".format(it) },
                    race.date.ifBlank { null }?.let { formatDateRange(it, "") + (race.startTime.ifBlank { null }?.let { t -> " · $t" } ?: "") },
                )
                if (facts.isNotEmpty()) {
                    Text(facts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (race.status != "scheduled") StatusBadge(race.status)
        }
    }
}
