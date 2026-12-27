package com.cmt.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cmt.app.domain.ElevationProfile
import com.cmt.app.ui.theme.CmtColors

// The mountain silhouettes: each race is drawn as its own real elevation profile.
// Heights start at sea level, so silhouettes can be compared with each other.

private fun DrawScope.yOf(ele: Double, topM: Double, headroom: Float) =
    (size.height - (ele.coerceAtLeast(0.0) / topM) * (size.height - headroom)).toFloat()

private fun DrawScope.ridgeLine(p: ElevationProfile, topM: Double, headroom: Float) = Path().apply {
    val last = p.elevations.size - 1
    p.elevations.forEachIndexed { i, e ->
        val x = size.width * i / last
        val y = yOf(e, topM, headroom)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
}

private fun DrawScope.ridgeFill(line: Path) = Path().apply {
    addPath(line)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

/** A plain silhouette behind a race row. [topM] is the shared scale: the height that fills the box. */
@Composable
fun RidgeSilhouette(profile: ElevationProfile, topM: Double, modifier: Modifier = Modifier) {
    val fill = CmtColors.ridge
    Canvas(modifier) {
        drawPath(ridgeFill(ridgeLine(profile, topM.coerceAtLeast(1.0), 0f)), fill)
    }
}

/** The large profile of a race: orange crest line and a marked point for each aid station. */
@Composable
fun RidgeHero(profile: ElevationProfile, stationKm: List<Double>, modifier: Modifier = Modifier, height: Dp = 168.dp) {
    val fill = CmtColors.ridge
    val crest = CmtColors.accentFill
    val mark = MaterialTheme.colorScheme.onSurface
    val hole = CmtColors.panel
    val desc = "%.0f–%.0f m".format(profile.minM, profile.maxM)
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = desc }) {
        val top = profile.maxM.coerceAtLeast(1.0)
        val headroom = 12.dp.toPx()
        val line = ridgeLine(profile, top, headroom)
        drawPath(ridgeFill(line), fill)
        drawPath(line, crest, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
        // The finish needs no mark: it is the end of the drawing.
        stationKm.filter { it > 0.0 && it < profile.totalKm * 0.96 }.forEach { km ->
            val x = (km / profile.totalKm * size.width).toFloat()
            drawLine(
                mark, Offset(x, 4.dp.toPx()), Offset(x, size.height), 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx())),
            )
            val c = Offset(x, yOf(profile.at(km), top, headroom))
            drawCircle(hole, 5.dp.toPx(), c)
            drawCircle(mark, 5.dp.toPx(), c, style = Stroke(2.5.dp.toPx()))
        }
    }
}

/** Progress drawn on the mountain: the part already run is orange, a line marks the runner. */
@Composable
fun RidgeProgress(
    profile: ElevationProfile,
    fraction: Float,
    nextStationKm: Double?,
    modifier: Modifier = Modifier,
    height: Dp = 72.dp,
) {
    val ahead = CmtColors.ridge
    val done = CmtColors.accentFill
    val mark = MaterialTheme.colorScheme.onSurface
    val desc = "%.0f%%".format(fraction * 100)
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = desc }) {
        val fill = ridgeFill(ridgeLine(profile, profile.maxM.coerceAtLeast(1.0), 0f))
        val x = size.width * fraction
        drawPath(fill, ahead)
        clipRect(right = x) { drawPath(fill, done) }
        // Flat coastal parts have almost no height, so a thin base keeps the progress visible there.
        val base = 3.dp.toPx()
        drawRect(ahead, Offset(0f, size.height - base), Size(size.width, base))
        drawRect(done, Offset(0f, size.height - base), Size(x, base))
        nextStationKm?.takeIf { it < profile.totalKm }?.let { km ->
            val sx = (km / profile.totalKm * size.width).toFloat()
            drawLine(
                mark, Offset(sx, size.height * 0.2f), Offset(sx, size.height), 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx())),
            )
        }
        val w = 3.dp.toPx()
        val mx = x.coerceIn(w / 2, size.width - w / 2)
        drawLine(mark, Offset(mx, 0f), Offset(mx, size.height), w, cap = StrokeCap.Round)
    }
}
