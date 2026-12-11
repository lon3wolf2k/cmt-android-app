package com.cmt.app.domain

import kotlin.math.cos

/** Where the runner is relative to the route. */
data class RouteProgress(
    /** Distance along the route to the nearest point on it, in km. */
    val kmDone: Double,
    val kmTotal: Double,
    /** Straight-line distance from the runner to the route, in metres. */
    val offRouteM: Double,
    /** The nearest point on the route. */
    val snapped: TrackPoint,
) {
    val kmLeft: Double get() = (kmTotal - kmDone).coerceAtLeast(0.0)
    val fraction: Float get() = if (kmTotal <= 0.0) 0f else (kmDone / kmTotal).toFloat().coerceIn(0f, 1f)
    fun isOffRoute(limitM: Double = OFF_ROUTE_LIMIT_M) = offRouteM > limitM

    companion object {
        const val OFF_ROUTE_LIMIT_M = 50.0
    }
}

/** An aid station on the route, as the API gives it (km may be missing). */
data class Station(val name: String, val km: Double?, val cutoff: String)

/**
 * Snaps a GPS position to the nearest segment of the route.
 *
 * Routes that pass the same place twice (loops, out-and-back) are handled by
 * preferring the match closest to the last known progress when two segments
 * are about equally near, so the km do not jump back and forth.
 */
class RouteMatcher(private val track: Track) {
    private var lastKm: Double? = null

    fun locate(lat: Double, lon: Double): RouteProgress? {
        val pts = track.points
        if (pts.isEmpty()) return null
        if (pts.size == 1) {
            val d = haversineKm(lat, lon, pts[0].lat, pts[0].lon) * 1000
            return RouteProgress(0.0, 0.0, d, pts[0])
        }

        data class Candidate(val distM: Double, val km: Double, val point: TrackPoint)

        val cands = ArrayList<Candidate>(pts.size - 1)
        for (i in 0 until pts.size - 1) {
            val a = pts[i]
            val b = pts[i + 1]
            // Local flat projection around the runner: precise enough for a few km.
            val kx = 111.320 * cos(Math.toRadians(lat))
            val ky = 110.574
            val ax = (a.lon - lon) * kx
            val ay = (a.lat - lat) * ky
            val bx = (b.lon - lon) * kx
            val by = (b.lat - lat) * ky
            val dx = bx - ax
            val dy = by - ay
            val len2 = dx * dx + dy * dy
            val t = if (len2 == 0.0) 0.0 else (-(ax * dx + ay * dy) / len2).coerceIn(0.0, 1.0)
            val px = ax + t * dx
            val py = ay + t * dy
            val distKm = kotlin.math.sqrt(px * px + py * py)
            val segKm = track.cumulativeKm[i + 1] - track.cumulativeKm[i]
            val km = track.cumulativeKm[i] + t * segKm
            val ele = if (a.ele != null && b.ele != null) a.ele + t * (b.ele - a.ele) else a.ele ?: b.ele
            val point = TrackPoint(a.lat + t * (b.lat - a.lat), a.lon + t * (b.lon - a.lon), ele)
            cands += Candidate(distKm * 1000, km, point)
        }

        val best = cands.minBy { it.distM }
        val previous = lastKm
        val chosen = if (previous == null) {
            best
        } else {
            // Among candidates within 30 m of the best, take the one nearest the last progress.
            cands.filter { it.distM <= best.distM + 30.0 }.minBy { kotlin.math.abs(it.km - previous) }
        }
        lastKm = chosen.km
        return RouteProgress(chosen.km, track.totalKm, chosen.distM, chosen.point)
    }

    fun reset() {
        lastKm = null
    }
}

/** The first station still ahead of [kmDone], with its distance in km. */
fun nextStation(stations: List<Station>, kmDone: Double): Pair<Station, Double>? =
    stations
        .filter { it.km != null && it.km > kmDone + 0.05 }
        .minByOrNull { it.km!! }
        ?.let { it to (it.km!! - kmDone) }

/** The aid station closest along the route, with the km to it (negative: already passed). */
fun nearestStation(stations: List<Station>, kmDone: Double): Pair<Station, Double>? =
    stations
        .filter { it.km != null }
        .minByOrNull { kotlin.math.abs(it.km!! - kmDone) }
        ?.let { it to (it.km!! - kmDone) }

/** A race route the SOS screen can place the runner on. */
data class RaceRoute(val title: String, val track: Track, val stations: List<Station>)

/** Where the runner is on a race: km along the route and the nearest aid station. */
data class RaceSpot(val title: String, val kmDone: Double, val station: Station?, val toStationKm: Double?)

/** The route the runner is on (the closest one within [maxOffM] metres), or null. */
fun locateOnRoutes(routes: List<RaceRoute>, lat: Double, lon: Double, maxOffM: Double = 500.0): RaceSpot? {
    var best: Pair<RaceRoute, RouteProgress>? = null
    for (r in routes) {
        val p = RouteMatcher(r.track).locate(lat, lon) ?: continue
        if (p.offRouteM <= maxOffM && (best == null || p.offRouteM < best.second.offRouteM)) best = r to p
    }
    val (route, p) = best ?: return null
    val near = nearestStation(route.stations, p.kmDone)
    return RaceSpot(route.title, p.kmDone, near?.first, near?.second)
}

/** The point at a given distance along the route (aid-station markers, fly-along camera). */
fun Track.pointAtKm(km: Double): TrackPoint? {
    val pts = points
    if (pts.isEmpty()) return null
    val c = cumulativeKm
    if (km <= 0.0) return pts.first()
    for (i in 1 until pts.size) {
        if (c[i] >= km) {
            val seg = c[i] - c[i - 1]
            val t = if (seg <= 0.0) 0.0 else (km - c[i - 1]) / seg
            val a = pts[i - 1]
            val b = pts[i]
            val ele = if (a.ele != null && b.ele != null) a.ele + t * (b.ele - a.ele) else a.ele ?: b.ele
            return TrackPoint(a.lat + t * (b.lat - a.lat), a.lon + t * (b.lon - a.lon), ele)
        }
    }
    return pts.last()
}

/** Compass bearing in degrees (0 = north, 90 = east) from [a] to [b]. */
fun bearingDeg(a: TrackPoint, b: TrackPoint): Double {
    val la1 = Math.toRadians(a.lat)
    val la2 = Math.toRadians(b.lat)
    val dLon = Math.toRadians(b.lon - a.lon)
    val y = kotlin.math.sin(dLon) * kotlin.math.cos(la2)
    val x = kotlin.math.cos(la1) * kotlin.math.sin(la2) - kotlin.math.sin(la1) * kotlin.math.cos(la2) * kotlin.math.cos(dLon)
    return (Math.toDegrees(kotlin.math.atan2(y, x)) + 360.0) % 360.0
}

/** Turns from [from] towards [to] by [fraction] along the shorter way round. */
fun lerpBearing(from: Double, to: Double, fraction: Double): Double {
    val diff = ((to - from + 540.0) % 360.0) - 180.0
    return (from + diff * fraction + 360.0) % 360.0
}
