package com.cmt.app.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineStyleTest {
    @Test
    fun vectorStyleIsValidJsonPointingAtTheFile() {
        val s = Json.parseToJsonElement(OfflineStyle.build("/data/x/maps/offline.pmtiles", raster = false, 0, 14)).jsonObject
        assertEquals("pmtiles://file:///data/x/maps/offline.pmtiles", s["sources"]!!.jsonObject["o"]!!.jsonObject["url"]!!.jsonPrimitive.content)
        assertTrue(s["layers"]!!.jsonArray.size > 5)
        // No text layers, so no glyphs are needed offline.
        assertTrue(s["glyphs"] == null)
    }

    @Test
    fun rasterStyleIsValidJson() {
        val s = Json.parseToJsonElement(OfflineStyle.build("/p.pmtiles", raster = true, 5, 15)).jsonObject
        val src = s["sources"]!!.jsonObject["offline"]!!.jsonObject
        assertEquals("raster", src["type"]!!.jsonPrimitive.content)
        assertEquals("15", src["maxzoom"]!!.jsonPrimitive.content)
    }
}
