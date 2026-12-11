package com.cmt.app.domain

import java.util.Locale

/** Text helpers for the SOS screen. Pure Kotlin, so they are unit tested. */
object Sos {
    const val EMERGENCY_NUMBER = "112"

    /** "39.62345, 19.91234": five decimals is about 1 m, as precise as a phone GPS gets. */
    fun coordinates(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.5f, %.5f", lat, lon)

    /** Degrees and minutes, the format mountain rescue often reads out: 39°37.407'N 19°54.740'E. */
    fun degreesMinutes(lat: Double, lon: Double): String =
        dm(lat, 'N', 'S') + " " + dm(lon, 'E', 'W')

    private fun dm(value: Double, pos: Char, neg: Char): String {
        val abs = kotlin.math.abs(value)
        var deg = abs.toInt()
        var min = (abs - deg) * 60.0
        if (String.format(Locale.US, "%.3f", min) == "60.000") { deg += 1; min = 0.0 }
        return String.format(Locale.US, "%d°%06.3f'%c", deg, min, if (value >= 0) pos else neg)
    }

    /**
     * Google Maps link (documented "Maps URLs" format: no API key, no cost). Opens the
     * Google Maps app on the receiver's phone, or the browser.
     */
    fun mapLink(lat: Double, lon: Double): String =
        String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.5f,%.5f", lat, lon)

    /** Keeps digits and a leading +, so "+30 694 123 4567" dials as "+306941234567". */
    fun dialable(phone: String): String {
        val trimmed = phone.trim()
        val digits = trimmed.filter { it.isDigit() }
        return if (trimmed.startsWith("+")) "+$digits" else digits
    }
}
