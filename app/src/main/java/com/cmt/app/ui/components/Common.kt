package com.cmt.app.ui.components

import android.text.method.LinkMovementMethod
import android.widget.TextView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import com.cmt.app.R
import com.cmt.app.data.api.AidStation
import com.cmt.app.domain.Track
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cmt.app.ui.theme.CmtColors
import com.cmt.app.ui.theme.Eyebrow
import com.cmt.app.ui.theme.Numeral
import com.cmt.app.ui.theme.PanelShape
import com.cmt.app.ui.theme.TileShape
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CmtTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground,
        ),
    )
}

/** HTML from the site (schedule, rules...), with working links. */
@Composable
fun HtmlText(html: String, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurface.toArgb()
    val link = MaterialTheme.colorScheme.primary.toArgb()
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextView(ctx).apply {
                movementMethod = LinkMovementMethod.getInstance()
                textSize = 15f
                setLineSpacing(0f, 1.2f)
            }
        },
        update = { tv ->
            tv.setTextColor(color)
            tv.setLinkTextColor(link)
            tv.text = HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT).trim()
        },
    )
}

/** A borderless tonal panel, the building block of the bento layout. */
@Composable
fun BentoPanel(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier, color = CmtColors.panel, shape = PanelShape) {
        Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

/** Small spaced capitals above a value. */
@Composable
fun EyebrowText(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text.uppercase(Locale.getDefault()), modifier, style = Eyebrow, color = color, maxLines = 1)
}

/** A big condensed number with a smaller unit after it ("107 km"). */
@Composable
fun BigNumber(
    value: String,
    unit: String = "",
    size: TextUnit = 34.sp,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    val unitColor = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = color)) { append(value) }
            if (unit.isNotBlank()) {
                withStyle(SpanStyle(fontSize = size * 0.45f, color = unitColor, fontWeight = FontWeight.Bold)) { append(" $unit") }
            }
        },
        modifier,
        style = Numeral.copy(fontSize = size, lineHeight = size * 1.05f),
        maxLines = 1,
    )
}

/** Label on top, big number under it, inside a panel. */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, unit: String = "", size: TextUnit = 34.sp) {
    BentoPanel(modifier) {
        EyebrowText(label)
        BigNumber(value, unit, size)
    }
}

/** A small rounded chip on a panel. */
@Composable
fun Chip(text: String, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    Surface(
        modifier = modifier,
        color = if (highlighted) MaterialTheme.colorScheme.inverseSurface else CmtColors.tile,
        contentColor = if (highlighted) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(12.dp),
    ) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun StatusBadge(status: String) {
    val inverse = MaterialTheme.colorScheme.inverseSurface
    val onInverse = MaterialTheme.colorScheme.inverseOnSurface
    val (label, pair) = when (status) {
        "postponed" -> stringResource(R.string.status_postponed) to (CmtColors.warn to Color.Black)
        "cancelled" -> stringResource(R.string.status_cancelled) to (Color(0xFFB3261E) to Color.White)
        "sold_out" -> stringResource(R.string.status_sold_out) to (inverse to onInverse)
        else -> stringResource(R.string.status_scheduled) to (CmtColors.tile to MaterialTheme.colorScheme.onSurface)
    }
    val (color, textColor) = pair
    Surface(color = color, shape = RoundedCornerShape(8.dp)) {
        Text(
            label.uppercase(Locale.getDefault()),
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/** Elevation profile drawn from the GPX, with ▼ marks at aid stations. */
@Composable
fun ElevationProfile(track: Track, stations: List<AidStation>, modifier: Modifier = Modifier) {
    val pts = track.points
    val eles = pts.mapNotNull { it.ele }
    if (eles.size < 2) return
    val minE = eles.min()
    val maxE = eles.max().coerceAtLeast(minE + 1.0)
    val total = track.totalKm.coerceAtLeast(0.001)
    val desc = "%.0f–%.0f m".format(minE, maxE)
    val lineColor = MaterialTheme.colorScheme.onSurface
    val fillColor = CmtColors.tile
    val markColor = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(
        modifier
            .fillMaxWidth()
            .height(96.dp)
            .semantics { contentDescription = desc }
    ) {
        val w = size.width
        val h = size.height
        val top = 14f
        fun x(km: Double) = (km / total * w).toFloat()
        fun y(e: Double) = (top + (1 - (e - minE) / (maxE - minE)) * (h - top)).toFloat()
        val step = (pts.size / 400).coerceAtLeast(1)
        val line = Path()
        var started = false
        for (i in pts.indices step step) {
            val e = pts[i].ele ?: continue
            val px = x(track.cumulativeKm[i])
            val py = y(e)
            if (!started) {
                line.moveTo(px, py); started = true
            } else line.lineTo(px, py)
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(fill, fillColor)
        drawPath(line, lineColor, style = Stroke(width = 3f))
        stations.mapNotNull { it.km }.forEach { km ->
            val cx = x(km)
            val tri = Path().apply {
                moveTo(cx - 7f, 0f); lineTo(cx + 7f, 0f); lineTo(cx, 11f); close()
            }
            drawPath(tri, markColor)
        }
    }
}

@Composable
fun AidStationsTable(stations: List<AidStation>) {
    BentoPanel(padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.padding(vertical = 4.dp)) {
            EyebrowText(stringResource(R.string.station), Modifier.weight(2f))
            EyebrowText(stringResource(R.string.km), Modifier.weight(1f))
            EyebrowText(stringResource(R.string.cutoff), Modifier.weight(1f))
        }
        val num = Numeral.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold)
        stations.forEach { s ->
            Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s.name, Modifier.weight(2f), style = MaterialTheme.typography.bodyMedium)
                Text(s.km?.let { formatKm(it) } ?: "–", Modifier.weight(1f), style = num)
                Text(s.cutoff.ifBlank { "–" }, Modifier.weight(1f), style = num)
            }
        }
    }
}

fun formatKm(km: Double): String = if (km % 1.0 == 0.0) "%.0f".format(km) else "%.1f".format(km)

fun formatMb(bytes: Long): String = "%.1f MB".format(bytes / 1_048_576.0)

fun parseDate(s: String): LocalDate? = runCatching { LocalDate.parse(s) }.getOrNull()

/** "8 May 2027" or "8 – 9 May 2027" in the app's language, when the site gives no label. */
fun formatDateRange(start: String, end: String): String {
    val a = parseDate(start) ?: return ""
    val b = parseDate(end)
    val f = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
    return if (b == null || b == a) a.format(f) else "${a.format(f)} – ${b.format(f)}"
}

fun daysUntil(start: String): Long? = parseDate(start)?.let { ChronoUnit.DAYS.between(LocalDate.now(), it) }
