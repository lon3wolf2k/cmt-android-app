package com.cmt.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SosTest {
    @Test
    fun coordinatesUseDotAndFiveDecimals() {
        assertEquals("39.62345, 19.91234", Sos.coordinates(39.623449, 19.912341))
    }

    @Test
    fun degreesMinutes() {
        assertEquals("39°37.407'N 19°54.740'E", Sos.degreesMinutes(39.62345, 19.91234))
        assertEquals("33°51.900'S 151°12.600'W", Sos.degreesMinutes(-33.865, -151.21))
        assertEquals("40°00.000'N 20°00.000'E", Sos.degreesMinutes(39.9999999, 19.9999999))
    }

    @Test
    fun mapLink() {
        assertEquals(
            "https://www.openstreetmap.org/?mlat=39.62345&mlon=19.91234#map=16/39.62345/19.91234",
            Sos.mapLink(39.62345, 19.91234),
        )
    }

    @Test
    fun dialable() {
        assertEquals("+306941234567", Sos.dialable(" +30 694 123 4567 "))
        assertEquals("2661012345", Sos.dialable("26610 12345"))
    }
}
