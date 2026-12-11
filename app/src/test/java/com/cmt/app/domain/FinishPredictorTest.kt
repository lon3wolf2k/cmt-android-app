package com.cmt.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FinishPredictorTest {
    /** 10 km going north; the first 5 km climb 500 m, the last 5 km are flat. */
    private val track = Track(
        (0..100).map { i ->
            val km = i / 10.0
            TrackPoint(39.0 + km / 111.195, 19.9, if (km <= 5.0) km * 100.0 else 500.0)
        }
    )
    private val p = FinishPredictor(track)

    @Test
    fun effortCountsClimb() {
        assertEquals(15.0, p.totalEffortKm, 0.1) // 10 km + 500 m / 100
        assertEquals(10.0, p.effortAt(5.0), 0.1) // 5 km + 5
        assertEquals(12.5, p.effortAt(7.5), 0.1)
    }

    @Test
    fun predictsFromPaceSoFar() {
        // 10 effort km (the climb) in 100 min: 10 min per effort km, 5 left -> 50 min.
        val r = p.predict(kmDone = 5.0, elapsedMs = 100 * 60_000L, stationKm = 7.5)!!
        assertEquals(50.0, r.remainingMs / 60_000.0, 1.0)
        assertEquals(150.0, r.totalMs / 60_000.0, 1.0)
        assertEquals(25.0, r.toStationMs!! / 60_000.0, 1.0)
    }

    @Test
    fun noPredictionTooEarly() {
        assertNull(p.predict(kmDone = 0.5, elapsedMs = 60 * 60_000L))
        assertNull(p.predict(kmDone = 5.0, elapsedMs = 5 * 60_000L))
    }

    @Test
    fun raceStart() {
        val start = "2027-05-08T06:00:00+03:00"
        val startMs = java.time.OffsetDateTime.parse(start).toInstant().toEpochMilli()
        assertEquals(startMs, FinishPredictor.raceStartMs(start, "06:00", startMs + 3_600_000L))
        assertNull(FinishPredictor.raceStartMs(start, "", startMs + 3_600_000L)) // date only
        assertNull(FinishPredictor.raceStartMs(start, "06:00", startMs - 1))       // not started
        assertNull(FinishPredictor.raceStartMs(start, "06:00", startMs + 49 * 3_600_000L))
        assertNotNull(FinishPredictor.raceStartMs(start, "06:00", startMs))
    }

    @Test
    fun duration() {
        assertEquals("9:05", FinishPredictor.formatDuration((9 * 60 + 5) * 60_000L))
        assertEquals("0:48", FinishPredictor.formatDuration(48 * 60_000L))
    }
}

class FlyAlongTest {
    @Test
    fun bearings() {
        val a = TrackPoint(39.0, 19.9)
        assertEquals(0.0, bearingDeg(a, TrackPoint(39.1, 19.9)), 0.5)
        assertEquals(90.0, bearingDeg(a, TrackPoint(39.0, 20.0)), 0.5)
        assertEquals(180.0, bearingDeg(a, TrackPoint(38.9, 19.9)), 0.5)
        assertEquals(270.0, bearingDeg(a, TrackPoint(39.0, 19.8)), 0.5)
    }

    @Test
    fun lerpTakesShortWay() {
        assertEquals(0.0, lerpBearing(350.0, 10.0, 0.5), 1e-9)
        assertEquals(355.0, lerpBearing(10.0, 340.0, 0.5), 1e-9)
    }

    @Test
    fun pointAtKmInterpolatesElevation() {
        val t = Track(listOf(TrackPoint(39.0, 19.9, 100.0), TrackPoint(39.0 + 1 / 111.195, 19.9, 200.0)))
        val mid = t.pointAtKm(0.5)!!
        assertEquals(150.0, mid.ele!!, 1.0)
    }
}
