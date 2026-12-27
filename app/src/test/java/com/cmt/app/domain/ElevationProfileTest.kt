package com.cmt.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ElevationProfileTest {
    private fun p(lat: Double, ele: Double?) = TrackPoint(lat, 19.9, ele)

    @Test
    fun `samples are spread evenly by distance, not by point`() {
        // Three points close together, then one far away.
        val t = Track(listOf(p(39.500, 0.0), p(39.501, 10.0), p(39.502, 20.0), p(39.510, 100.0)))
        val e = t.elevationProfile(samples = 11)!!
        assertEquals(11, e.elevations.size)
        assertEquals(0.0, e.elevations.first(), 1e-6)
        assertEquals(100.0, e.elevations.last(), 1e-6)
        // Every point lies on one straight slope, so half way is half the height.
        assertEquals(50.0, e.elevations[5], 0.01)
        assertEquals(50.0, e.at(t.totalKm / 2), 0.01)
    }

    @Test
    fun `points without elevation are bridged`() {
        val t = Track(listOf(p(39.50, 100.0), p(39.51, null), p(39.52, 300.0)))
        assertEquals(200.0, t.elevationProfile(3)!!.elevations[1], 0.5)
    }

    @Test
    fun `at stays inside the route`() {
        val e = Track(listOf(p(39.50, 5.0), p(39.52, 50.0))).elevationProfile()
        assertNotNull(e)
        assertEquals(5.0, e!!.at(-3.0), 1e-6)
        assertEquals(50.0, e.at(999.0), 1e-6)
        assertEquals(50.0, e.maxM, 1e-6)
    }

    @Test
    fun `no profile without elevation or length`() {
        assertNull(Track(listOf(p(39.50, null), p(39.52, null))).elevationProfile())
        assertNull(Track(listOf(p(39.50, 5.0))).elevationProfile())
        assertNull(Track(listOf(p(39.50, 5.0), p(39.50, 9.0))).elevationProfile())
        assertNull(Track(emptyList()).elevationProfile())
    }
}
