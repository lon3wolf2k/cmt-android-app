package com.cmt.app.ui.screens

import com.cmt.app.ui.theme.SosRed
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cmt.app.R
import com.cmt.app.data.api.Emergency
import com.cmt.app.domain.RaceRoute
import com.cmt.app.domain.RaceSpot
import com.cmt.app.domain.Sos
import com.cmt.app.domain.Station
import com.cmt.app.domain.locateOnRoutes
import com.cmt.app.ui.components.formatKm
import com.cmt.app.ui.AppViewModel
import com.cmt.app.ui.components.CmtTopBar
import com.cmt.app.ui.components.AppSettingsButton
import com.cmt.app.ui.components.LOCATION_PERMISSIONS
import com.cmt.app.ui.components.openLocationSettings
import com.cmt.app.ui.components.rememberLocationEnabled
import com.cmt.app.ui.components.rememberOnline
import com.cmt.app.ui.components.LocationUpdates
import com.cmt.app.ui.components.hasLocationPermission
import com.cmt.app.ui.theme.CmtColors
import com.cmt.app.ui.theme.PanelShape
import kotlinx.coroutines.delay
import java.util.Date



/** A fix older than this is shown as "last known position". */
private const val STALE_MS = 2 * 60 * 1000L

/**
 * Emergency screen: the runner's coordinates in large type (to read out over the phone),
 * and buttons that hand over to the phone's own dialer, SMS or share apps. Intents only,
 * so the app needs no call or SMS permission, and nothing is sent without the runner
 * pressing send in the other app.
 */
@Composable
fun SosScreen(vm: AppViewModel, followedRaceId: Long?, onBack: () -> Unit) {
    val context = LocalContext.current
    val events by vm.events.collectAsStateWithLifecycle()
    val sos by vm.sos.collectAsStateWithLifecycle()
    val organizer = sos.emergency?.takeIf { Sos.dialable(it.phone).length >= 3 }

    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        granted = res.values.any { it }
    }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(LOCATION_PERMISSIONS) }

    var location by remember { mutableStateOf<Location?>(null) }
    if (granted) LocationUpdates { location = it }

    // Ticks so "2 minutes ago" and the stale check stay current.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000)
            now = System.currentTimeMillis()
        }
    }

    // Routes of upcoming races saved on the phone, to say where on the race the runner is.
    val routes by produceState(emptyList<RaceRoute>(), events.data) {
        value = events.data?.events.orEmpty().filter { !it.isPast }.flatMap { it.races }.mapNotNull { race ->
            vm.track(race.id)?.takeIf { it.points.size >= 2 }?.let { track ->
                RaceRoute(race.title, track, race.aidStations.map { Station(it.name, it.km, it.cutoff) }, race.id)
            }
        }
    }

    val loc = location
    val spot = remember(loc, routes) { loc?.let { locateOnRoutes(routes, it.latitude, it.longitude, followedId = followedRaceId) } }
    val spotLine = spot?.let { raceLine(it) }
    val message = if (loc != null) {
        stringResource(
            R.string.sos_message,
            Sos.mapLink(loc.latitude, loc.longitude),
            Sos.coordinates(loc.latitude, loc.longitude),
            loc.accuracy.toInt(),
            DateFormat.getTimeFormat(context).format(Date(loc.time)),
        ) + (spotLine?.let { "\n$it" } ?: "")
    } else {
        stringResource(R.string.sos_message_no_fix)
    }

    Scaffold(topBar = { CmtTopBar(stringResource(R.string.sos_title), onBack) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PositionCard(context, granted, rememberLocationEnabled(), loc, now, spotLine) { launcher.launch(LOCATION_PERMISSIONS) }
            if (!rememberOnline()) {
                Text(stringResource(R.string.sos_offline_note), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }

            // The organizer first (they know the course and have people on it), then 112.
            // The organizer can hide the 112 actions from the plugin; coordinates and share always stay.
            val show112 = sos.sos112
            if (organizer != null) {
                OrganizerSection(context, organizer, message)
                if (show112) {
                    Spacer(Modifier.height(4.dp))
                    EmergencySection(context, message)
                }
            } else {
                if (show112) {
                    EmergencySection(context, message)
                    Spacer(Modifier.height(4.dp))
                }
                Text(stringResource(R.string.sos_organizer), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.sos_no_organizer), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SosButton(Icons.Filled.Share, stringResource(R.string.sos_share), filled = false) {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message)
                context.startSafely(Intent.createChooser(send, null))
            }

            Text(stringResource(R.string.sos_disclaimer_short), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PositionCard(context: Context, granted: Boolean, gpsOn: Boolean, loc: Location?, now: Long, spotLine: String?, onGrant: () -> Unit) {
    Surface(shape = PanelShape, color = CmtColors.panel) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.sos_your_position), fontWeight = FontWeight.Bold)
            when {
                !granted -> {
                    Text(stringResource(R.string.sos_no_permission))
                    OutlinedButton(onClick = onGrant) { Text(stringResource(R.string.grant_location)) }
                    AppSettingsButton()
                }
                loc == null -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.sos_waiting_fix))
                    }
                    if (!gpsOn) {
                        Text(stringResource(R.string.sos_location_off), color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = { openLocationSettings(context) }) { Text(stringResource(R.string.gps_turn_on)) }
                    }
                }
                else -> {
                    Text(
                        Sos.coordinates(loc.latitude, loc.longitude),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                    )
                    Text(Sos.degreesMinutes(loc.latitude, loc.longitude), fontFamily = FontFamily.Monospace)
                    spotLine?.let { Text(it, fontWeight = FontWeight.SemiBold) }
                    val ago = DateUtils.getRelativeTimeSpanString(loc.time, now, DateUtils.SECOND_IN_MILLIS).toString()
                    Text(
                        stringResource(R.string.sos_accuracy, loc.accuracy.toInt(), ago),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (now - loc.time > STALE_MS) {
                        Text(stringResource(R.string.sos_old_fix, ago), color = MaterialTheme.colorScheme.error)
                    }
                    val copied = stringResource(R.string.sos_copied)
                    TextButton(onClick = {
                        val clip = context.getSystemService(ClipboardManager::class.java)
                        clip?.setPrimaryClip(ClipData.newPlainText("SOS", Sos.coordinates(loc.latitude, loc.longitude)))
                        Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                    }) { Text(stringResource(R.string.sos_copy)) }
                }
            }
        }
    }
}

@Composable
private fun OrganizerSection(context: Context, organizer: Emergency, message: String) {
    Text(stringResource(R.string.sos_organizer), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    val who = organizer.name.ifBlank { organizer.phone }
    SosButton(Icons.Filled.Call, stringResource(R.string.sos_call_organizer, who), filled = true) {
        context.startSafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Sos.dialable(organizer.phone))))
    }
    if (organizer.name.isNotBlank()) {
        Text(organizer.phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    SosButton(Icons.Filled.Email, stringResource(R.string.sos_sms_organizer), filled = false) {
        context.sms(Sos.dialable(organizer.phone), message)
    }
}

@Composable
private fun EmergencySection(context: Context, message: String) {
    Text(stringResource(R.string.sos_emergency_112), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    SosButton(Icons.Filled.Call, stringResource(R.string.sos_call_112), filled = true) {
        context.startSafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Sos.EMERGENCY_NUMBER)))
    }
    SosButton(Icons.Filled.Email, stringResource(R.string.sos_sms_112), filled = false) {
        context.sms(Sos.EMERGENCY_NUMBER, message)
    }
    Text(stringResource(R.string.sos_112_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** "Race CMT Ultra, km 23.4. Station «X»: 1.2 km ahead." */
@Composable
private fun raceLine(spot: RaceSpot): String {
    val km = formatKm(Math.round(spot.kmDone * 10) / 10.0)
    val st = spot.station
    val d = spot.toStationKm
    return if (st == null || d == null) {
        stringResource(R.string.sos_race_km, spot.title, km)
    } else {
        val dist = formatKm(Math.round(kotlin.math.abs(d) * 10) / 10.0)
        when {
            kotlin.math.abs(d) < 0.1 -> stringResource(R.string.sos_race_at_station, spot.title, km, st.name)
            d > 0 -> stringResource(R.string.sos_race_station_ahead, spot.title, km, st.name, dist)
            else -> stringResource(R.string.sos_race_station_behind, spot.title, km, st.name, dist)
        }
    }
}

@Composable
private fun SosButton(icon: ImageVector, label: String, filled: Boolean, onClick: () -> Unit) {
    val mod = Modifier.fillMaxWidth().height(56.dp)
    if (filled) {
        Button(
            onClick = onClick,
            modifier = mod,
            shape = PanelShape,
            colors = ButtonDefaults.buttonColors(containerColor = SosRed, contentColor = Color.White),
        ) { ButtonContent(icon, label) }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = mod,
            shape = PanelShape,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CmtColors.sosOutline),
        ) { ButtonContent(icon, label) }
    }
}

@Composable
private fun ButtonContent(icon: ImageVector, label: String) {
    Icon(icon, contentDescription = null)
    Spacer(Modifier.width(10.dp))
    Text(label, fontWeight = FontWeight.Bold, maxLines = 2)
}

private fun Context.sms(number: String, body: String) {
    startSafely(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).putExtra("sms_body", body))
}

private fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No dialer or SMS app (a tablet, for example): nothing to hand over to.
        Toast.makeText(this, getString(R.string.sos_no_app), Toast.LENGTH_LONG).show()
    }
}
