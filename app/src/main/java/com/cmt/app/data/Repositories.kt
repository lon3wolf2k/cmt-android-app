package com.cmt.app.data

import android.content.Context
import com.cmt.app.data.api.ApiException
import com.cmt.app.data.api.ApiJson
import com.cmt.app.data.api.ApiRace
import com.cmt.app.data.api.CmtApi
import com.cmt.app.data.api.EventsResponse
import com.cmt.app.data.api.Fetch
import com.cmt.app.data.api.OfflineMap
import com.cmt.app.data.api.SosConfig
import com.cmt.app.domain.GpxParser
import com.cmt.app.domain.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

enum class SyncError { Offline, NoData, OldPlugin }

data class EventsState(
    val data: EventsResponse? = null,
    val loading: Boolean = false,
    val error: SyncError? = null,
    /** Epoch millis of the last answer from the site (200 or 304), 0 = never. */
    val lastSync: Long = 0L,
)

/**
 * Events of one language, offline first: the saved copy shows at once and a
 * sync with the site replaces it when the site has something newer (ETag).
 */
class EventsRepository(context: Context, private val api: CmtApi) {
    private val dir = File(context.filesDir, "events").apply { mkdirs() }
    private val mutex = Mutex()
    private val states = mutableMapOf<String, MutableStateFlow<EventsState>>()

    fun state(lang: String): StateFlow<EventsState> = flow(lang).asStateFlow()

    private fun flow(lang: String) = synchronized(states) {
        states.getOrPut(lang) { MutableStateFlow(loadSaved(lang)) }
    }

    private fun bodyFile(lang: String) = File(dir, "events_$lang.json")
    private fun etagFile(lang: String) = File(dir, "events_$lang.etag")

    private fun loadSaved(lang: String): EventsState {
        val f = bodyFile(lang)
        if (!f.exists()) return EventsState()
        val data = runCatching { ApiJson.decodeFromString(EventsResponse.serializer(), f.readText()) }.getOrNull()
        return EventsState(data = data, lastSync = f.lastModified())
    }

    suspend fun refresh(lang: String) = mutex.withLock {
        val flow = flow(lang)
        flow.update { it.copy(loading = true, error = null) }
        try {
            val etag = etagFile(lang).takeIf { it.exists() && bodyFile(lang).exists() }?.readText()
            when (val r = api.events(lang, etag)) {
                is Fetch.NotModified -> {
                    bodyFile(lang).setLastModified(System.currentTimeMillis())
                    flow.update { it.copy(loading = false, lastSync = System.currentTimeMillis()) }
                }
                is Fetch.Fresh -> {
                    val data = withContext(Dispatchers.Default) {
                        ApiJson.decodeFromString(EventsResponse.serializer(), r.body)
                    }
                    withContext(Dispatchers.IO) {
                        bodyFile(lang).writeText(r.body)
                        if (r.etag != null) etagFile(lang).writeText(r.etag) else etagFile(lang).delete()
                    }
                    flow.update { EventsState(data = data, lastSync = System.currentTimeMillis()) }
                }
            }
        } catch (e: ApiException) {
            // 404 = no rsm/v1 route: the plugin on the site is older than 1.31.
            val err = if (e.code == 404) SyncError.OldPlugin else SyncError.Offline
            flow.update { it.copy(loading = false, error = if (it.data == null && err == SyncError.Offline) SyncError.NoData else err) }
        } catch (e: Exception) {
            flow.update { it.copy(loading = false, error = if (it.data == null) SyncError.NoData else SyncError.Offline) }
        }
    }
}

/** Saved GPX files, one per race, refreshed when the site's gpx.modified changes. */
class GpxStore(context: Context, private val api: CmtApi) {
    private val dir = File(context.filesDir, "gpx").apply { mkdirs() }
    private val cache = mutableMapOf<Long, Pair<String, Track>>()

    private fun file(raceId: Long) = File(dir, "$raceId.gpx")
    private fun stamp(raceId: Long) = File(dir, "$raceId.modified")

    fun savedSize(raceId: Long): Long? = file(raceId).takeIf { it.exists() }?.length()

    fun isCurrent(race: ApiRace): Boolean {
        val gpx = race.gpx ?: return false
        val f = file(race.id)
        return f.exists() && stamp(race.id).takeIf { it.exists() }?.readText() == gpx.modified + "|" + gpx.url
    }

    /** Downloads the route when missing or changed on the site. */
    suspend fun sync(race: ApiRace) {
        val gpx = race.gpx ?: return
        if (isCurrent(race)) return
        api.download(gpx.url, file(race.id))
        withContext(Dispatchers.IO) { stamp(race.id).writeText(gpx.modified + "|" + gpx.url) }
        synchronized(cache) { cache.remove(race.id) }
    }

    /** The saved route, or null when there is none. */
    suspend fun track(raceId: Long): Track? = withContext(Dispatchers.IO) {
        val f = file(raceId)
        if (!f.exists()) return@withContext null
        val key = f.lastModified().toString() + ":" + f.length()
        synchronized(cache) { cache[raceId]?.takeIf { it.first == key }?.second }
            ?: runCatching { f.inputStream().use { GpxParser.parse(it) } }.getOrNull()?.also { t ->
                synchronized(cache) { cache[raceId] = key to t }
            }
    }
}

data class OfflineMapState(
    val savedVersion: Int? = null,
    val savedTileType: String = "",
    val progress: Float? = null,
    val failed: Boolean = false,
)

/** The Corfu .pmtiles file that the site offers at rsm/v1/app/offline-map. */
class OfflineMapStore(context: Context, private val api: CmtApi) {
    private val dir = File(context.filesDir, "maps").apply { mkdirs() }
    val file: File = File(dir, "offline.pmtiles")
    private val meta = File(dir, "offline.meta")

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<OfflineMapState> = _state.asStateFlow()

    private fun readState(): OfflineMapState {
        if (!file.exists() || !meta.exists()) return OfflineMapState()
        val parts = meta.readText().split('|')
        return OfflineMapState(savedVersion = parts.getOrNull(0)?.toIntOrNull(), savedTileType = parts.getOrNull(1).orEmpty())
    }

    fun isReady(): Boolean = state.value.savedVersion != null && file.exists()

    suspend fun download(map: OfflineMap) {
        _state.update { it.copy(progress = 0f, failed = false) }
        try {
            api.download(map.url, file, map.sha256.ifBlank { null }) { p -> _state.update { s -> s.copy(progress = p) } }
            withContext(Dispatchers.IO) { meta.writeText("${map.version}|${map.tileType}") }
            _state.value = readState()
        } catch (e: Exception) {
            _state.update { it.copy(progress = null, failed = true) }
        }
    }
}

/** Single place that builds the app's long-lived objects. */
/**
 * The SOS switches from rsm/v1/app/config, saved so they hold offline too.
 * One copy for all languages. Null until the site has answered once with a
 * plugin that has the endpoint; then the events response is used instead.
 */
class SosConfigStore(context: Context, private val api: CmtApi) {
    private val file = File(context.filesDir, "sos_config.json")
    private val _state = MutableStateFlow(load())
    val state: StateFlow<SosConfig?> = _state.asStateFlow()

    private fun load(): SosConfig? = file.takeIf { it.exists() }?.let { f ->
        runCatching { ApiJson.decodeFromString(SosConfig.serializer(), f.readText()) }.getOrNull()
    }

    suspend fun refresh() {
        try {
            val body = api.config()
            if (body == null) {
                // Older plugin: forget any saved copy so the events response decides.
                withContext(Dispatchers.IO) { file.delete() }
                _state.value = null
                return
            }
            val cfg = withContext(Dispatchers.Default) { ApiJson.decodeFromString(SosConfig.serializer(), body) }
            withContext(Dispatchers.IO) { file.writeText(body) }
            _state.value = cfg
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline or a bad answer: keep the last known switches.
        }
    }
}

class AppContainer(context: Context) {
    val api = CmtApi()
    val events = EventsRepository(context, api)
    val sosConfig = SosConfigStore(context, api)
    val gpx = GpxStore(context, api)
    val offlineMap = OfflineMapStore(context, api)
}
