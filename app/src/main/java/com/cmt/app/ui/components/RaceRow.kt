package com.cmt.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cmt.app.R
import com.cmt.app.data.api.ApiRace
import com.cmt.app.domain.ElevationProfile
import com.cmt.app.ui.theme.CmtColors
import com.cmt.app.ui.theme.Numeral

/**
 * One race: its distance, its name and, once the route is saved on the phone, its real
 * elevation profile. [topM] is the highest point among the races listed together, so
 * the mountains are drawn to one scale.
 */
@Composable
fun RaceRow(
    race: ApiRace,
    profile: ElevationProfile?,
    topM: Double,
    onClick: () -> Unit,
    title: String = race.title,
    whenText: String = "",
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 88.dp)) {
            if (profile != null) {
                RidgeSilhouette(profile, topM, Modifier.align(Alignment.BottomEnd).fillMaxWidth(0.56f).height(64.dp))
            }
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(top = 10.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    race.distanceKm?.let { formatKm(it) } ?: "–",
                    Modifier.widthIn(min = 78.dp),
                    style = Numeral.copy(fontSize = 58.sp, lineHeight = 58.sp),
                    maxLines = 1,
                )
                Column(Modifier.weight(1f).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (race.status != "scheduled") StatusBadge(race.status)
                    Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    race.elevationGainM?.let {
                        Text(
                            stringResource(R.string.ascent_m, "%,.0f".format(it)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (whenText.isNotBlank()) Text(whenText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        HorizontalDivider(thickness = 2.dp, color = CmtColors.tile)
    }
}

/** "Corfu Odyssey – Stage 1" under the heading "Corfu Odyssey" is just "Stage 1". */
fun shortRaceTitle(eventTitle: String, raceTitle: String): String {
    if (eventTitle.isBlank() || !raceTitle.startsWith(eventTitle, ignoreCase = true)) return raceTitle
    val rest = raceTitle.drop(eventTitle.length)
    // Cut only at a separator, so "Trail" never shortens "Trailblazer".
    if (rest.firstOrNull()?.isLetterOrDigit() == true) return raceTitle
    return rest.trim { it.isWhitespace() || it in "–—-:|·" }.ifBlank { raceTitle }
}
