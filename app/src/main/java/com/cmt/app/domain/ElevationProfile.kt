package com.cmt.app.domain

/**
 * The elevation of a route at equal steps along it, small enough to draw many at once.
 * [elevations] holds metres at km 0, step, 2*step ... [totalKm].
 */
class ElevationProfile(val totalKm: Double, val elevations: DoubleArray) {
    val minM: Double = elevations.min()
    val maxM: Double = elevations.max()

    /** Metres at [km], between the two nearest samples. */
    fun at(km: Double): Double {
        if (totalKm <= 0.0) return elevations.first()
        val x = (km / totalKm).coerceIn(0.0, 1.0) * (elevations.size - 1)
        val i = x.toInt().coerceAtMost(elevations.size - 2)
        return elevations[i] + (elevations[i + 1] - elevations[i]) * (x - i)
    }
}

/** Null when the route is too short or its GPX has no elevation. */
fun Track.elevationProfile(samples: Int = 240): ElevationProfile? {
    require(samples >= 2)
    val known = points.indices.filter { points[it].ele != null }
    if (known.size < 2 || totalKm <= 0.0) return null
    val out = DoubleArray(samples)
    var k = 0
    for (s in 0 until samples) {
        val km = totalKm * s / (samples - 1)
        while (k < known.size - 2 && cumulativeKm[known[k + 1]] < km) k++
        val a = known[k]
        val b = known[k + 1]
        val ea = points[a].ele ?: 0.0
        val eb = points[b].ele ?: 0.0
        val span = cumulativeKm[b] - cumulativeKm[a]
        val f = if (span <= 0.0) 0.0 else ((km - cumulativeKm[a]) / span).coerceIn(0.0, 1.0)
        out[s] = ea + (eb - ea) * f
    }
    return ElevationProfile(totalKm, out)
}
