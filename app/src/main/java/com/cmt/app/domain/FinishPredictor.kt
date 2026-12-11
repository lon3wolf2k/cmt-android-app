package com.cmt.app.domain

import java.time.OffsetDateTime

/**
 * Live finish estimate. The route is measured in "effort km": every 100 m of
 * climb counts as one extra flat km (the usual trail-running rule of thumb).
 * The runner's pace so far, per effort km, is applied to what is left, so a
 * steep climb ahead costs more time than the same distance downhill.
 *
 * It is only an estimate: it assumes the runner keeps the same effort, and
 * ignores fatigue, night, weather and stops at aid stations.
 */
class FinishPredictor(private val track: Track) {

    /** Cumulative effort km at every track point. */
    private val effort: DoubleArray = DoubleArray(track.points.size).also { acc ->
        var gain = 0.0
        var ref: Double? = null
        for (i in track.points.indices) {
            val e = track.points[i].ele
            if (e != null) {
                val r = ref
                if (r == null) ref = e
                else if (e - r >= ASCENT_THRESHOLD_M) { gain += e - r; ref = e }
                else if (r - e >= ASCENT_THRESHOLD_M) ref = e
            }
            acc[i] = track.cumulativeKm[i] + gain / CLIMB_M_PER_KM
        }
    }

    val totalEffortKm: Double get() = if (effort.isEmpty()) 0.0 else effort.last()

    /** Effort km from the start to [km] along the route. */
    fun effortAt(km: Double): Double {
        val c = track.cumulativeKm
        if (c.isEmpty()) return 0.0
        if (km <= 0.0) return 0.0
        if (km >= c.last()) return effort.last()
        var lo = 0
        var hi = c.size - 1
        while (hi - lo > 1) {
            val mid = (lo + hi) / 2
            if (c[mid] <= km) lo = mid else hi = mid
        }
        val seg = c[hi] - c[lo]
        val t = if (seg <= 0.0) 0.0 else (km - c[lo]) / seg
        return effort[lo] + t * (effort[hi] - effort[lo])
    }

    /**
     * @param kmDone where the runner is on the route.
     * @param elapsedMs time since the start.
     * @param stationKm km of the next aid station, if any.
     * @return null until there is enough data (at least [MIN_EFFORT_KM] and [MIN_ELAPSED_MS]).
     */
    fun predict(kmDone: Double, elapsedMs: Long, stationKm: Double? = null): Prediction? {
        val done = effortAt(kmDone)
        if (done < MIN_EFFORT_KM || elapsedMs < MIN_ELAPSED_MS) return null
        val msPerEffortKm = elapsedMs / done
        val left = (totalEffortKm - done).coerceAtLeast(0.0)
        val toStation = stationKm?.let { (effortAt(it) - done).coerceAtLeast(0.0) * msPerEffortKm }
        return Prediction(
            remainingMs = (left * msPerEffortKm).toLong(),
            totalMs = elapsedMs + (left * msPerEffortKm).toLong(),
            toStationMs = toStation?.toLong(),
        )
    }

    data class Prediction(val remainingMs: Long, val totalMs: Long, val toStationMs: Long?)

    companion object {
        const val CLIMB_M_PER_KM = 100.0
        const val ASCENT_THRESHOLD_M = 3.0
        const val MIN_EFFORT_KM = 2.0
        const val MIN_ELAPSED_MS = 10 * 60 * 1000L

        /** A race start that counts: it has a time (not only a date), and was 0–48 h ago. */
        fun raceStartMs(iso: String, startTime: String, nowMs: Long): Long? {
            if (iso.isBlank() || startTime.isBlank()) return null
            val ms = runCatching { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }.getOrNull() ?: return null
            return if (nowMs >= ms && nowMs - ms < 48 * 3600 * 1000L) ms else null
        }

        /** "9:05" for 9 h 5 min; "0:48" for 48 min. */
        fun formatDuration(ms: Long): String {
            val min = (ms / 60_000L).coerceAtLeast(0)
            return String.format(java.util.Locale.US, "%d:%02d", min / 60, min % 60)
        }
    }
}
