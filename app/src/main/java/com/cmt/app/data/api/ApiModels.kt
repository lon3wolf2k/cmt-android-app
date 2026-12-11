package com.cmt.app.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Response of GET /wp-json/rsm/v1/app/events (Race Series Manager 1.31+).
 * Every field has a default, so a field the plugin adds or leaves out later
 * does not break the app.
 */
@Serializable
data class EventsResponse(
    @SerialName("api_version") val apiVersion: Int = 0,
    val lang: String = "",
    val languages: List<String> = emptyList(),
    val `when`: String = "",
    val timezone: String = "",
    val modified: String = "",
    val count: Int = 0,
    val events: List<ApiEvent> = emptyList(),
    @SerialName("offline_map") val offlineMap: OfflineMap? = null,
    /** Organizer emergency contact for the SOS screen (plugin 1.32+); null when not set. */
    val emergency: Emergency? = null,
    /** Organizer switch for the SOS button (plugin 1.33+). Missing means on. */
    @SerialName("sos_enabled") val sosEnabled: Boolean = true,
    /** Organizer switch for the 112 actions on the SOS screen (plugin 1.34+). Missing means on. */
    @SerialName("sos_112") val sos112: Boolean = true,
    val generated: String = "",
)

/**
 * GET rsm/v1/app/config (plugin 1.35+): only the SOS switches and the organizer
 * contact. Small and never cached, so the app reads it each time it opens.
 */
@Serializable
data class SosConfig(
    val emergency: Emergency? = null,
    @SerialName("sos_enabled") val sosEnabled: Boolean = true,
    @SerialName("sos_112") val sos112: Boolean = true,
)

/** The same switches as carried in the events response (older plugins). */
val EventsResponse.sosConfig: SosConfig get() = SosConfig(emergency, sosEnabled, sos112)

@Serializable
data class Emergency(
    val phone: String = "",
    val name: String = "",
)

@Serializable
data class ApiEvent(
    val id: Long,
    val lang: String = "",
    val translations: Map<String, Long> = emptyMap(),
    val title: String = "",
    val slug: String = "",
    val url: String = "",
    val excerpt: String = "",
    @SerialName("start_date") val startDate: String = "",
    @SerialName("end_date") val endDate: String = "",
    val time: String = "",
    @SerialName("date_label") val dateLabel: String = "",
    @SerialName("is_past") val isPast: Boolean = false,
    val image: String = "",
    val logo: String = "",
    val links: EventLinks = EventLinks(),
    val sections: EventSections = EventSections(),
    val races: List<ApiRace> = emptyList(),
    val modified: String = "",
)

@Serializable
data class EventLinks(
    val registration: String = "",
    val participants: String = "",
    val live: String = "",
    val gallery: String = "",
    val results: String = "",
)

/** HTML of each section of the event page. Empty string = no section. */
@Serializable
data class EventSections(
    val info: String = "",
    val announcement: String = "",
    val rules: String = "",
    val schedule: String = "",
    val access: String = "",
    val travel: String = "",
    val contact: String = "",
)

@Serializable
data class ApiRace(
    val id: Long,
    val lang: String = "",
    val translations: Map<String, Long> = emptyMap(),
    val title: String = "",
    val slug: String = "",
    val url: String = "",
    val excerpt: String = "",
    /** scheduled, postponed, cancelled or sold_out. */
    val status: String = "scheduled",
    val date: String = "",
    @SerialName("start_time") val startTime: String = "",
    /** ISO 8601 with the site's offset, or "". */
    val start: String = "",
    @SerialName("distance_km") val distanceKm: Double? = null,
    @SerialName("elevation_gain_m") val elevationGainM: Double? = null,
    @SerialName("cutoff_hours") val cutoffHours: Double? = null,
    @SerialName("start_location") val startLocation: Place = Place(),
    @SerialName("finish_location") val finishLocation: Place = Place(),
    @SerialName("registration_url") val registrationUrl: String = "",
    @SerialName("itra_url") val itraUrl: String = "",
    val image: String = "",
    @SerialName("aid_stations") val aidStations: List<AidStation> = emptyList(),
    val gpx: GpxInfo? = null,
    val modified: String = "",
)

@Serializable
data class Place(val name: String = "", val link: String = "")

@Serializable
data class AidStation(
    val name: String = "",
    val km: Double? = null,
    val dplus: Double? = null,
    val dminus: Double? = null,
    val cutoff: String = "",
)

@Serializable
data class GpxInfo(val url: String, val modified: String = "", val size: Long? = null)

@Serializable
data class OfflineMap(
    val url: String,
    val version: Int = 0,
    val size: Long = 0,
    val sha256: String = "",
    val uploaded: String = "",
    val format: String = "pmtiles",
    /** mvt for vector tiles, or png / jpg / webp / avif for raster tiles. */
    @SerialName("tile_type") val tileType: String = "",
    @SerialName("min_zoom") val minZoom: Int = 0,
    @SerialName("max_zoom") val maxZoom: Int = 14,
    /** [west, south, east, north]. */
    val bounds: List<Double> = emptyList(),
) {
    val isRaster: Boolean get() = tileType.lowercase() in setOf("png", "jpg", "jpeg", "webp", "avif")
}

val ApiJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}
