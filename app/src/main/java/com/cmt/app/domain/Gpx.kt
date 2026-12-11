package com.cmt.app.domain

import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.InputStream
import javax.xml.parsers.SAXParserFactory
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** One point of a GPX route. [ele] is in metres, null when the file has none. */
data class TrackPoint(val lat: Double, val lon: Double, val ele: Double? = null)

/**
 * A race route: its points and the distance along the route at each point.
 * Pure Kotlin, so it runs in plain JVM unit tests.
 */
class Track(val points: List<TrackPoint>) {
    /** cumulativeKm[i] = distance in km from the first point to point i. */
    val cumulativeKm: DoubleArray = DoubleArray(points.size).also { acc ->
        for (i in 1 until points.size) {
            acc[i] = acc[i - 1] + haversineKm(points[i - 1], points[i])
        }
    }

    val totalKm: Double get() = if (cumulativeKm.isEmpty()) 0.0 else cumulativeKm.last()

    val hasElevation: Boolean get() = points.any { it.ele != null }

    /** Total ascent in metres, ignoring steps smaller than [threshold] to smooth GPS noise. */
    fun ascentM(threshold: Double = 3.0): Double {
        var gain = 0.0
        var ref: Double? = null
        for (p in points) {
            val e = p.ele ?: continue
            val r = ref
            if (r == null) {
                ref = e
            } else if (e - r >= threshold) {
                gain += e - r
                ref = e
            } else if (r - e >= threshold) {
                ref = e
            }
        }
        return gain
    }

    fun isEmpty() = points.isEmpty()
}

private const val EARTH_RADIUS_KM = 6371.0088

fun haversineKm(a: TrackPoint, b: TrackPoint): Double = haversineKm(a.lat, a.lon, b.lat, b.lon)

fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val h = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_KM * asin(sqrt(h.coerceIn(0.0, 1.0)))
}

/**
 * Reads the points of a GPX file: track points (trkpt) and, when the file has
 * no track, route points (rtept). Uses SAX, which exists on Android and on the JVM.
 */
object GpxParser {
    fun parse(input: InputStream): Track {
        val trk = mutableListOf<TrackPoint>()
        val rte = mutableListOf<TrackPoint>()

        val handler = object : DefaultHandler() {
            private var current: MutableList<TrackPoint>? = null
            private var lat = 0.0
            private var lon = 0.0
            private var ele: Double? = null
            private var inEle = false
            private val text = StringBuilder()

            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes) {
                when (name(localName, qName)) {
                    "trkpt", "rtept" -> {
                        val la = attributes.getValue("lat")?.toDoubleOrNull()
                        val lo = attributes.getValue("lon")?.toDoubleOrNull()
                        if (la != null && lo != null) {
                            lat = la
                            lon = lo
                            ele = null
                            current = if (name(localName, qName) == "trkpt") trk else rte
                        }
                    }
                    "ele" -> if (current != null) {
                        inEle = true
                        text.setLength(0)
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inEle) text.appendRange(ch, start, start + length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (name(localName, qName)) {
                    "ele" -> if (inEle) {
                        ele = text.toString().trim().toDoubleOrNull()
                        inEle = false
                    }
                    "trkpt", "rtept" -> {
                        current?.add(TrackPoint(lat, lon, ele))
                        current = null
                    }
                }
            }

            private fun name(localName: String?, qName: String?): String {
                val n = if (!localName.isNullOrEmpty()) localName else qName.orEmpty()
                return n.substringAfter(':')
            }
        }

        val factory = SAXParserFactory.newInstance().apply { isNamespaceAware = true }
        // GPX never needs external entities; refusing them avoids XXE.
        runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        factory.newSAXParser().parse(input, handler)

        return Track(if (trk.isNotEmpty()) trk else rte)
    }
}
