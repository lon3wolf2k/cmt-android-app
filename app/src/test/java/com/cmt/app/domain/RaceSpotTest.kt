package com.cmt.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RaceSpotTest {
    /** 10 km going north from 39.0, 19.9. */
    private val north = Track((0..100).map { TrackPoint(39.0 + (it / 10.0) / 111.195, 19.9) })
    /** 10 km going east, far away. */
    private val east = Track((0..100).map { TrackPoint(39.5, 20.0 + (it / 10.0) / 85.8) })
    private val stations = listOf(Station("A", 3.0, ""), Station("B", 8.0, ""))
    private val routes = listOf(RaceRoute("East", east, emptyList()), RaceRoute("North", north, stations))

    @Test
    fun findsRouteKmAndNearestStation() {
        val spot = locateOnRoutes(routes, 39.0 + 7.0 / 111.195, 19.9)!!
        assertEquals("North", spot.title)
        assertEquals(7.0, spot.kmDone, 0.05)
        assertEquals("B", spot.station!!.name)
        assertEquals(1.0, spot.toStationKm!!, 0.05) // 1 km ahead
    }

    @Test
    fun stationBehind() {
        val spot = locateOnRoutes(routes, 39.0 + 4.0 / 111.195, 19.9)!!
        assertEquals("A", spot.station!!.name)
        assertEquals(-1.0, spot.toStationKm!!, 0.05)
    }

    @Test
    fun farFromEveryRoute() {
        assertNull(locateOnRoutes(routes, 38.0, 19.0))
    }
}
