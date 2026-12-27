package com.cmt.app.ui.components

import android.text.method.LinkMovementMethod
import android.widget.TextView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import androidx.core.text.HtmlCompat
import com.cmt.app.R
import com.cmt.app.data.api.AidStation
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cmt.app.ui.theme.CmtColors
import com.cmt.app.ui.theme.Body
import com.cmt.app.ui.theme.Ink
import com.cmt.app.ui.theme.TorchYellow
import com.cmt.app.ui.theme.Numeral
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
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(
                title,
                style = style,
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
                textSize = 16f
                typeface = ResourcesCompat.getFont(ctx, R.font.sofia_sans_regular)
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

/** Small quiet label above or under a value. */
@Composable
fun LabelText(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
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
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = color)) { append(value) }
            if (unit.isNotBlank()) {
                withStyle(SpanStyle(color = color, fontSize = maxOf(size.value * 0.24f, 16f).sp, fontFamily = Body, fontWeight = FontWeight.Bold)) { append(" $unit") }
            }
        },
        modifier,
        style = Numeral.copy(fontSize = size, lineHeight = size),
        maxLines = 1,
    )
}

@Composable
fun StatusBadge(status: String) {
    val inverse = MaterialTheme.colorScheme.inverseSurface
    val onInverse = MaterialTheme.colorScheme.inverseOnSurface
    val (label, pair) = when (status) {
        "postponed" -> stringResource(R.string.status_postponed) to (TorchYellow to Ink)
        "cancelled" -> stringResource(R.string.status_cancelled) to (Color(0xFFB3261E) to Color.White)
        "sold_out" -> stringResource(R.string.status_sold_out) to (inverse to onInverse)
        else -> stringResource(R.string.status_scheduled) to (CmtColors.tile to MaterialTheme.colorScheme.onSurface)
    }
    val (color, textColor) = pair
    Surface(color = color, shape = RoundedCornerShape(6.dp)) {
        Text(
            label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** The aid stations in order: km, name and time limit. */
@Composable
fun AidStationRows(stations: List<AidStation>) {
    Column {
        stations.forEach { s ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s.km?.let { formatKm(it) } ?: "–", Modifier.widthIn(min = 64.dp), style = Numeral.copy(fontSize = 30.sp, lineHeight = 32.sp))
                Text(s.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                if (s.cutoff.isNotBlank()) LabelText(stringResource(R.string.limit, s.cutoff), Modifier.padding(start = 8.dp))
            }
            HorizontalDivider(thickness = 2.dp, color = CmtColors.tile)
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
