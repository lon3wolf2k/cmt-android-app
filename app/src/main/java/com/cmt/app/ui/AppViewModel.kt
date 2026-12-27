package com.cmt.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cmt.app.data.AppContainer
import com.cmt.app.data.EventsState
import com.cmt.app.data.Language
import com.cmt.app.data.OfflineMapState
import com.cmt.app.data.api.ApiEvent
import com.cmt.app.data.api.ApiRace
import com.cmt.app.data.api.SosConfig
import com.cmt.app.data.api.sosConfig
import com.cmt.app.domain.ElevationProfile
import com.cmt.app.domain.Track
import com.cmt.app.domain.elevationProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(private val c: AppContainer) : ViewModel() {

    private val _lang = MutableStateFlow(Language.content())
    val lang: StateFlow<String> = _lang.asStateFlow()

    val events: StateFlow<EventsState> = _lang
        .flatMapLatest { c.events.state(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, c.events.state(_lang.value).value)

    /**
     * SOS switches and organizer contact. The config endpoint wins (fresh on every
     * return to the app, one copy for all languages); older plugins fall back to
     * the events response of the current language.
     */
    val sos: StateFlow<SosConfig> = combine(c.sosConfig.state, events) { cfg, ev ->
        cfg ?: ev.data?.sosConfig ?: SosConfig()
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        c.sosConfig.state.value ?: events.value.data?.sosConfig ?: SosConfig(),
    )

    val offlineMap: StateFlow<OfflineMapState> = c.offlineMap.state

    /** Bumped after a GPX download so screens re-read the saved route. */
    private val _gpxVersion = MutableStateFlow(0)
    val gpxVersion: StateFlow<Int> = _gpxVersion.asStateFlow()

    private val _gpxLoading = MutableStateFlow<Set<Long>>(emptySet())
    val gpxLoading: StateFlow<Set<Long>> = _gpxLoading.asStateFlow()

    private var lastAutoRefresh = 0L

    /**
     * Called each time the app comes to the foreground. The SOS switches are
     * checked every time (a tiny request); the events at most once a minute.
     */
    fun refreshOnForeground() {
        viewModelScope.launch { c.sosConfig.refresh() }
        val now = System.currentTimeMillis()
        if (now - lastAutoRefresh < 60_000L) return
        lastAutoRefresh = now
        refreshEvents()
    }

    fun refresh() {
        viewModelScope.launch { c.sosConfig.refresh() }
        refreshEvents()
    }

    private fun refreshEvents() {
        viewModelScope.launch {
            c.events.refresh(_lang.value)
            syncUpcomingRoutes()
        }
    }

    /** Routes of upcoming races are small, so they are saved for offline right away. */
    private suspend fun syncUpcomingRoutes() {
        val data = events.value.data ?: return
        data.events.filter { !it.isPast }.flatMap { it.races }.forEach { race -> syncRace(race) }
    }

    private suspend fun syncRace(race: ApiRace): Boolean {
        if (race.gpx == null) return false
        if (c.gpx.isCurrent(race)) return true
        _gpxLoading.update { it + race.id }
        val ok = runCatching { c.gpx.sync(race) }.isSuccess
        _gpxLoading.update { it - race.id }
        if (ok) _gpxVersion.update { it + 1 }
        return ok
    }

    fun downloadRoute(race: ApiRace) {
        viewModelScope.launch { syncRace(race) }
    }

    fun setLanguage(lang: String) {
        Language.choose(lang)
        val content = Language.content()
        if (content != _lang.value) {
            _lang.value = content
            refresh()
        }
    }

    fun event(id: Long): ApiEvent? = events.value.data?.events?.firstOrNull { it.id == id }

    fun race(eventId: Long, raceId: Long): ApiRace? = event(eventId)?.races?.firstOrNull { it.id == raceId }

    fun isRouteSaved(race: ApiRace): Boolean = c.gpx.savedSize(race.id) != null

    fun savedRouteSize(race: ApiRace): Long? = c.gpx.savedSize(race.id)

    suspend fun track(raceId: Long): Track? = c.gpx.track(raceId)

    /** Elevation profiles of the races whose route is saved on the phone, by race id. */
    suspend fun profiles(races: List<ApiRace>): Map<Long, ElevationProfile> = withContext(Dispatchers.Default) {
        races.mapNotNull { race -> track(race.id)?.elevationProfile()?.let { race.id to it } }.toMap()
    }

    fun downloadOfflineMap() {
        val map = events.value.data?.offlineMap ?: return
        viewModelScope.launch { c.offlineMap.download(map) }
    }

    val offlineMapFile get() = c.offlineMap.file

    fun isOfflineMapReady() = c.offlineMap.isReady()

    class Factory(private val c: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(c) as T
    }
}
