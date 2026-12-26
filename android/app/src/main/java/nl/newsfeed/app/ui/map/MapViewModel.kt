package nl.newsfeed.app.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nl.newsfeed.app.data.NewsRepository
import nl.newsfeed.app.db.TerritorySnapshotEntity
import nl.newsfeed.app.intel.ActivityRadar
import nl.newsfeed.app.intel.RegionActivity
import nl.newsfeed.app.map.MapEvent
import nl.newsfeed.app.map.MapRegion
import nl.newsfeed.app.map.MapRepository
import nl.newsfeed.app.map.MapStyleId
import nl.newsfeed.app.map.TerritoryState
import nl.newsfeed.app.translate.DutchTranslator

data class MapUiState(
    val territory: TerritoryState? = null,
    val events: List<MapEvent> = emptyList(),
    val visibleEvents: List<MapEvent> = emptyList(),
    val snapshots: List<TerritorySnapshotEntity> = emptyList(),
    val style: MapStyleId = MapStyleId.TACTICAL_DARK,
    val region: MapRegion = MapRegion.UKRAINE,
    val showTerritory: Boolean = true,
    val showEvents: Boolean = true,
    val showTimeline: Boolean = false,
    val autoRefresh: Boolean = true,
    val newOnly: Boolean = false,
    val timelineIndex: Int = 0,
    val selectedEvent: MapEvent? = null,
    val selectedTerritoryName: String? = null,
    val rangeRingsKm: List<Int> = emptyList(),
    val radar: List<RegionActivity> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val lastVisitAt: Long? = null,
)

@OptIn(FlowPreview::class)
class MapViewModel(
    private val newsRepository: NewsRepository,
    private val mapRepository: MapRepository,
    private val translator: DutchTranslator,
) : ViewModel() {
    private val style = MutableStateFlow(MapStyleId.TACTICAL_DARK)
    private val region = MutableStateFlow(MapRegion.UKRAINE)
    private val showTerritory = MutableStateFlow(true)
    private val showEvents = MutableStateFlow(true)
    private val showTimeline = MutableStateFlow(false)
    private val autoRefresh = MutableStateFlow(true)
    private val newOnly = MutableStateFlow(false)
    private val timelineIndex = MutableStateFlow(0)
    private val selectedEvent = MutableStateFlow<MapEvent?>(null)
    private val selectedTerritoryName = MutableStateFlow<String?>(null)
    private val rangeRingsKm = MutableStateFlow<List<Int>>(emptyList())
    private val territory = MutableStateFlow<TerritoryState?>(null)
    private val loading = MutableStateFlow(true)
    private val refreshing = MutableStateFlow(false)
    private val lastVisitAt = MutableStateFlow<Long?>(null)

    val state: StateFlow<MapUiState> = combine(
        combine(
            territory,
            newsRepository.observeAllArticles().debounce(180),
            mapRepository.observeSnapshots(),
            lastVisitAt,
        ) { terr, articles, snaps, visit ->
            Quad(terr, articles, snaps, visit)
        },
        combine(style, region, showTerritory, showEvents) { s, r, t, e -> StyleBits(s, r, t, e) },
        combine(showTimeline, autoRefresh, newOnly, timelineIndex) { tl, ar, no, idx -> TimeBits(tl, ar, no, idx) },
        combine(selectedEvent, selectedTerritoryName, rangeRingsKm, loading, refreshing) { ev, name, rings, load, refresh ->
            SelectBits(ev, name, rings, load, refresh)
        },
    ) { quad, styles, time, select ->
        val events = mapRepository.eventsFromArticles(quad.articles, quad.visit)
        val visible = if (time.newOnly) events.filter { it.isNewSinceVisit } else events
        MapUiState(
            territory = quad.territory,
            events = events,
            visibleEvents = visible,
            snapshots = quad.snapshots,
            style = styles.style,
            region = styles.region,
            showTerritory = styles.territory,
            showEvents = styles.events,
            showTimeline = time.timeline,
            autoRefresh = time.auto,
            newOnly = time.newOnly,
            timelineIndex = time.index.coerceIn(0, (quad.snapshots.size - 1).coerceAtLeast(0)),
            selectedEvent = select.event,
            selectedTerritoryName = select.territoryName,
            rangeRingsKm = select.rings,
            radar = ActivityRadar.compute(quad.articles),
            loading = select.loading,
            refreshing = select.refreshing,
            lastVisitAt = quad.visit,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MapUiState())

    init {
        viewModelScope.launch {
            lastVisitAt.value = newsRepository.lastVisitAt()
            territory.value = mapRepository.loadBaseline()
            loading.value = false
            refresh()
            newsRepository.markVisit(territory.value?.snapshotId)
            while (true) {
                delay(5 * 60 * 1000L)
                if (autoRefresh.value) refresh()
            }
        }
    }

    fun setStyle(value: MapStyleId) { style.value = value }
    fun setRegion(value: MapRegion) { region.value = value }
    fun toggleTerritory() { showTerritory.value = !showTerritory.value }
    fun toggleEvents() { showEvents.value = !showEvents.value }
    fun toggleTimeline() { showTimeline.value = !showTimeline.value }
    fun toggleAutoRefresh() { autoRefresh.value = !autoRefresh.value }
    fun toggleNewOnly() { newOnly.value = !newOnly.value }
    fun selectEvent(event: MapEvent?) {
        selectedEvent.value = event
        selectedTerritoryName.value = null
        if (event == null) rangeRingsKm.value = emptyList()
    }
    fun selectTerritory(name: String?) {
        selectedTerritoryName.value = name
        selectedEvent.value = null
    }
    fun toggleRangeRing(km: Int) {
        rangeRingsKm.value = if (km in rangeRingsKm.value) rangeRingsKm.value - km else rangeRingsKm.value + km
    }

    fun scrubTimeline(index: Int) {
        timelineIndex.value = index
        val snapshot = state.value.snapshots.getOrNull(index) ?: return
        viewModelScope.launch {
            mapRepository.snapshotAt(snapshot.snapshotId)?.let { territory.value = it }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            refreshing.value = true
            territory.value = mapRepository.refreshTerritory()
            refreshing.value = false
        }
    }

    suspend fun translateEvent(event: MapEvent): MapEvent {
        val (title, t1) = translator.translateToDutch(event.originalTitle, null)
        val (summary, t2) = translator.translateToDutch(event.originalSummary, null)
        return event.copy(title = title, summary = summary, translated = t1 || t2 || event.translated)
    }

    private data class Quad(
        val territory: TerritoryState?,
        val articles: List<nl.newsfeed.app.data.NewsArticle>,
        val snapshots: List<TerritorySnapshotEntity>,
        val visit: Long?,
    )
    private data class StyleBits(val style: MapStyleId, val region: MapRegion, val territory: Boolean, val events: Boolean)
    private data class TimeBits(val timeline: Boolean, val auto: Boolean, val newOnly: Boolean, val index: Int)
    private data class SelectBits(
        val event: MapEvent?,
        val territoryName: String?,
        val rings: List<Int>,
        val loading: Boolean,
        val refreshing: Boolean,
    )

    companion object {
        fun factory(
            newsRepository: NewsRepository,
            mapRepository: MapRepository,
            translator: DutchTranslator,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                MapViewModel(newsRepository, mapRepository, translator) as T
        }
    }
}
