package com.cmt.app.data

import com.cmt.app.data.api.ApiJson
import com.cmt.app.data.api.EventsResponse
import com.cmt.app.data.api.SosConfig
import com.cmt.app.data.api.sosConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiModelsTest {

    @Test
    fun parsesEventsResponse() {
        val json = javaClass.getResource("/events_el.json")!!.readText()
        val r = ApiJson.decodeFromString(EventsResponse.serializer(), json)

        assertEquals("el", r.lang)
        assertEquals(1, r.events.size)
        val e = r.events.first()
        assertEquals("Corfu Mountain Trail", e.title)
        assertEquals(6230L, e.translations["en"])
        assertEquals("2027-05-08", e.startDate)
        assertTrue(e.sections.schedule.contains("<p>"))

        val race = e.races.first()
        assertEquals(103.0, race.distanceKm!!, 0.0)
        assertEquals(4200.0, race.elevationGainM!!, 0.0)
        assertEquals("scheduled", race.status)
        assertEquals(2, race.aidStations.size)
        assertNull(race.aidStations[0].dplus)
        assertTrue(race.gpx!!.url.endsWith(".gpx"))

        val map = r.offlineMap!!
        assertEquals("mvt", map.tileType)
        assertEquals(4, map.bounds.size)
    }

    @Test
    fun emptyTranslationsObjectAndUnknownFields() {
        val r = ApiJson.decodeFromString(
            EventsResponse.serializer(),
            """{"lang":"en","events":[{"id":1,"translations":{},"new_field":true,"races":[]}],"offline_map":null}"""
        )
        assertTrue(r.events[0].translations.isEmpty())
        assertNull(r.offlineMap)
        assertNull(r.emergency)
        assertTrue(r.sosEnabled) // older plugin: SOS stays on
        assertTrue(r.sos112) // older plugin: 112 stays on
    }

    @Test
    fun parsesEmergencyContact() {
        val r = ApiJson.decodeFromString(
            EventsResponse.serializer(),
            """{"events":[],"emergency":{"phone":"+30 694 000 0000","name":"Race office"},"sos_enabled":false,"sos_112":false}"""
        )
        assertEquals("+30 694 000 0000", r.emergency!!.phone)
        assertEquals("Race office", r.emergency!!.name)
        assertEquals(false, r.sosEnabled)
        assertEquals(false, r.sos112)
    }

    @Test
    fun parsesSosConfigEndpoint() {
        val c = ApiJson.decodeFromString(
            SosConfig.serializer(),
            """{"emergency":{"phone":"+30 694","name":"Office"},"sos_enabled":false,"sos_112":true,"generated":"2026-12-11T18:57:59Z"}""",
        )
        assertEquals(false, c.sosEnabled)
        assertEquals(true, c.sos112)
        assertEquals("Office", c.emergency!!.name)
        val off = ApiJson.decodeFromString(SosConfig.serializer(), """{"emergency":null,"sos_enabled":true,"sos_112":false}""")
        assertNull(off.emergency)
        assertEquals(false, off.sos112)
    }

    @Test
    fun eventsResponseFallsBackToSameSwitches() {
        val r = ApiJson.decodeFromString(EventsResponse.serializer(), """{"events":[],"sos_enabled":false,"sos_112":false}""")
        assertEquals(SosConfig(null, false, false), r.sosConfig)
    }
}
