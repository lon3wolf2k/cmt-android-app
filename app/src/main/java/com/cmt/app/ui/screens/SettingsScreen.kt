package com.cmt.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.BuildConfig
import com.cmt.app.R
import com.cmt.app.data.Language
import com.cmt.app.data.ThemeMode
import com.cmt.app.ui.AppViewModel
import com.cmt.app.ui.components.CmtTopBar
import com.cmt.app.ui.components.formatMb
import com.cmt.app.ui.theme.Ink
import com.cmt.app.ui.theme.CmtColors
import com.cmt.app.ui.theme.PanelShape

@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val events by vm.events.collectAsStateWithLifecycle()
    val map by vm.offlineMap.collectAsStateWithLifecycle()
    val chosen = remember { Language.chosen() }
    val context = LocalContext.current
    var theme by remember { mutableStateOf(ThemeMode.chosen(context)) }

    Scaffold(topBar = { CmtTopBar(stringResource(R.string.settings), onBack) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card {
                Text(stringResource(R.string.language), fontWeight = FontWeight.Bold)
                listOf(
                    "" to stringResource(R.string.lang_system),
                    "el" to "Ελληνικά",
                    "en" to "English",
                ).forEach { (tag, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = chosen == tag, onClick = { vm.setLanguage(tag) }, role = Role.RadioButton)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = chosen == tag, onClick = null)
                        Text(label, Modifier.padding(start = 8.dp))
                    }
                }
                Text(stringResource(R.string.language_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Card {
                Text(stringResource(R.string.theme), fontWeight = FontWeight.Bold)
                listOf(
                    ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                    ThemeMode.LIGHT to stringResource(R.string.theme_light),
                    ThemeMode.DARK to stringResource(R.string.theme_dark),
                ).forEach { (mode, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = theme == mode,
                                onClick = {
                                    theme = mode
                                    ThemeMode.choose(context, mode)
                                },
                                role = Role.RadioButton,
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = theme == mode, onClick = null)
                        Text(label, Modifier.padding(start = 8.dp))
                    }
                }
            }

            Card {
                Text(stringResource(R.string.offline), fontWeight = FontWeight.Bold)
                val offer = events.data?.offlineMap
                Row(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.offline_map), Modifier.weight(1f))
                    val status = when {
                        offer == null && map.savedVersion == null -> stringResource(R.string.offline_map_none)
                        map.progress != null -> stringResource(R.string.downloading, ((map.progress ?: 0f) * 100).toInt())
                        offer != null && map.savedVersion != null && map.savedVersion != offer.version ->
                            stringResource(R.string.offline_map_update, formatMb(offer.size))
                        map.savedVersion != null -> stringResource(R.string.offline_map_ready, map.savedVersion ?: 0)
                        else -> ""
                    }
                    Text(status, color = if (map.savedVersion != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                }
                map.progress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
                if (map.failed) Text(stringResource(R.string.offline_map_failed), color = MaterialTheme.colorScheme.error)
                if (offer != null && map.progress == null && map.savedVersion != offer.version) {
                    OutlinedButton(onClick = { vm.downloadOfflineMap() }) {
                        Text(stringResource(R.string.offline_map_download, formatMb(offer.size)))
                    }
                }
                Button(
                    onClick = { vm.refresh() },
                    enabled = !events.loading,
                    colors = ButtonDefaults.buttonColors(containerColor = CmtColors.accentFill, contentColor = Ink),
                    shape = PanelShape,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text(if (events.loading) stringResource(R.string.loading) else stringResource(R.string.sync_now), fontWeight = FontWeight.Bold) }
            }

            Card {
                Text(stringResource(R.string.location_disclaimer_title), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.location_disclaimer), style = MaterialTheme.typography.bodyMedium)
            }

            Card {
                Text(stringResource(R.string.location), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.location_privacy))
                val browser = LocalUriHandler.current
                OutlinedButton(onClick = { runCatching { browser.openUri(BuildConfig.PRIVACY_URL) } }) {
                    Text(stringResource(R.string.privacy_policy))
                }
            }

            Text(stringResource(R.string.about), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(R.string.version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val uriHandler = LocalUriHandler.current
            Text(
                stringResource(R.string.design_credit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable { runCatching { uriHandler.openUri("mailto:lon3wolf2k@gmail.com") } },
            )
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(shape = PanelShape, color = CmtColors.panel) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}
