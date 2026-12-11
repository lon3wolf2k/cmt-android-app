package com.cmt.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GpxTest {

    private fun gpx(body: String) = """<?xml version="1.0" encoding="UTF-8"?>
        <gpx version="1.1" creator="test" xmlns="http://www.topografix.com/GPX/1/1">$body</gpx>""".byteInputStream()

    // Three points about 1.11 km apart going north from Ipsos.
    private val straight = gpx(
        """<trk><trkseg>
            <trkpt lat="39.700" lon="19.830"><ele>10</ele></trkpt>
            <trkpt lat="39.710" lon="19.830"><ele>60</ele></trkpt>
            <trkpt lat="39.720" lon="19.830"><ele>40</ele></trkpt>
        </trkseg></trk>"""
    )

    @Test
    fun parsesTrackPointsWithElevation() {
        val track = GpxParser.parse(straight)
        assertEquals(3, track.points.size)
        assertEquals(60.0, track.points[1].ele!!, 0.0)
        assertTrue(track.hasElevation)
        assertEquals(2.22, track.totalKm, 0.01)
        assertEquals(50.0, track.ascentM(), 0.01)
    }

    @Test
    fun fallsBackToRoutePoints() {
        val track = GpxParser.parse(
            gpx("""<rte><rtept lat="39.7" lon="19.8"/><rtept lat="39.8" lon="19.8"/></rte>""")
        )
        assertEquals(2, track.points.size)
        assertFalse(track.hasElevation)
    }

    @Test
    fun snapsPositionToRoute() {
        val track = GpxParser.parse(straight)
        val matcher = RouteMatcher(track)
        // Halfway along the first segment, ~85 m east of the line.
        val p = matcher.locate(39.705, 19.831)
        assertNotNull(p)
        p!!
        assertEquals(0.556, p.kmDone, 0.01)
        assertEquals(85.7, p.offRouteM, 3.0)
        assertTrue(p.isOffRoute())
        assertEquals(2.22 - 0.556, p.kmLeft, 0.02)

        val onLine = matcher.locate(39.715, 19.830)!!
        assertEquals(1.668, onLine.kmDone, 0.01)
        assertFalse(onLine.isOffRoute())
    }

    @Test
    fun outAndBackKeepsProgressMonotonic() {
        // Out 1.11 km north and back to the start on the same line.
        val track = GpxParser.parse(
            gpx(
                """<trk><trkseg>
                <trkpt lat="39.700" lon="19.830"/>
                <trkpt lat="39.710" lon="19.830"/>
                <trkpt lat="39.700" lon="19.830"/>
                </trkseg></trk>"""
            )
        )
        val m = RouteMatcher(track)
        m.locate(39.709, 19.830) // near the turn, on the way out
        m.locate(39.7099, 19.830)
        val back = m.locate(39.708, 19.830)!! // after turning
        // Either leg is equally near; it must not jump back to the start of the outward leg far away.
        assertTrue(back.kmDone > 0.8)
    }

    @Test
    fun nextStationIsFirstAhead() {
        val stations = listOf(
            Station("Start", 0.0, ""),
            Station("A", 10.0, "10:00"),
            Station("No km", null, ""),
            Station("B", 22.5, "13:00"),
        )
        val (s, d) = nextStation(stations, 12.0)!!
        assertEquals("B", s.name)
        assertEquals(10.5, d, 0.001)
        assertNull(nextStation(stations, 30.0))
    }
}
