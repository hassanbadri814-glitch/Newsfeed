package nl.newsfeed.app.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.newsfeed.app.data.NewsRepository
import nl.newsfeed.app.db.TerritorySnapshotMeta
import nl.newsfeed.app.intel.ActivityRadar
import nl.newsfeed.app.intel.RegionActivity
import nl.newsfeed.app.map.EventType
import nl.newsfeed.app.map.Gazetteer
import nl.newsfeed.app.map.MapEvent
import nl.newsfeed.app.map.MapRegion
import nl.newsfeed.app.map.MapRepository
import nl.newsfeed.app.map.MapStyleId
import nl.newsfeed.app.map.MapUnit
import nl.newsfeed.app.map.TerritoryState
import nl.newsfeed.app.translate.DutchTranslator

data class MapCameraTarget(
    val lat: Double,
    val lon: Double,
    val zoom: Double,
    val token: Int,
)

data class MapUiState(
    val territory: TerritoryState? = null,
    val events: List<MapEvent> = emptyList(),
    val visibleEvents: List<MapEvent> = emptyList(),
    val eventsGeoJson: String = MapRepository.EMPTY_COLLECTION,
    val eventsRenderKey: Int = 0,
    val ringsGeoJson: String = MapRepository.EMPTY_COLLECTION,
    val ringsRenderKey: Int = 0,
    val snapshots: List<TerritorySnapshotMeta> = emptyList(),
    val style: MapStyleId = MapStyleId.TACTICAL_DARK,
    val region: MapRegion = MapRegion.UKRAINE,
    val showTerritory: Boolean = true,
    val showUnits: Boolean = true,
    val showAttacks: Boolean = true,
    val showEvents: Boolean = true,
    val showHeatmap: Boolean = false,
    val clusterEnabled: Boolean = true,
    val tilt3d: Boolean = false,
    val showTimeline: Boolean = false,
    val isPlayingTimeline: Boolean = false,
    val autoRefresh: Boolean = true,
    val newOnly: Boolean = false,
    val selectedEventTypes: Set<EventType> = emptySet(),
    val layersOpen: Boolean = false,
    val incidentFeedOpen: Boolean = false,
    val timelineIndex: Int = 0,
    val selectedEvent: MapEvent? = null,
    val translatedSelectedEvent: MapEvent? = null,
    val selectedUnit: MapUnit? = null,
    val selectedTerritoryName: String? = null,
    val rangeRingsKm: List<Int> = emptyList(),
    val radar: List<RegionActivity> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val lastVisitAt: Long? = null,
    val cameraTarget: MapCameraTarget? = null,
)

private data class BaseMapIntel(
    val events: List<MapEvent> = emptyList(),
    val radar: List<RegionActivity> = emptyList(),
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
    private val showUnits = MutableStateFlow(true)
    private val showAttacks = MutableStateFlow(true)
    private val showEvents = MutableStateFlow(true)
    private val showHeatmap = MutableStateFlow(false)
    private val clusterEnabled = MutableStateFlow(true)
    private val tilt3d = MutableStateFlow(false)
    private val showTimeline = MutableStateFlow(false)
    private val isPlayingTimeline = MutableStateFlow(false)
    private val autoRefresh = MutableStateFlow(true)
    private val newOnly = MutableStateFlow(false)
    private val selectedEventTypes = MutableStateFlow<Set<EventType>>(emptySet())
    private val layersOpen = MutableStateFlow(false)
    private val incidentFeedOpen = MutableStateFlow(false)
    private val timelineIndex = MutableStateFlow(0)
    private val selectedEvent = MutableStateFlow<MapEvent?>(null)
    private val translatedSelectedEvent = MutableStateFlow<MapEvent?>(null)
    private val selectedUnit = MutableStateFlow<MapUnit?>(null)
    private val selectedTerritoryName = MutableStateFlow<String?>(null)
    private val rangeRingsKm = MutableStateFlow<List<Int>>(emptyList())
    private val territory = MutableStateFlow<TerritoryState?>(null)
    private val loading = MutableStateFlow(true)
    private val refreshing = MutableStateFlow(false)
    private val lastVisitAt = MutableStateFlow<Long?>(null)
    private val cameraTarget = MutableStateFlow<MapCameraTarget?>(null)
    private val mapVisible = MutableStateFlow(false)

    private var tokenSeq = 0
    private var scrubJob: Job? = null
    private var playbackJob: Job? = null
    private var translateJob: Job? = null
    private var initializedData = false

    private val baseIntel: StateFlow<BaseMapIntel> = combine(
        newsRepository.observeAllArticles().debounce(220).distinctUntilChanged(),
        lastVisitAt,
    ) { articles, visit ->
        if (articles.isEmpty()) return@combine BaseMapIntel()
        val places = articles.map {
            Gazetteer.locate("${it.originalTitle} ${it.originalSummary} ${it.title}")
        }
        BaseMapIntel(
            events = mapRepository.eventsFromArticles(articles, visit, precomputedPlaces = places),
            radar = ActivityRadar.compute(articles, precomputedPlaces = places),
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BaseMapIntel())

    private val filteredEventsFlow = combine(
        baseIntel,
        newOnly,
        selectedEventTypes,
    ) { intel, freshOnly, types ->
        val filtered = intel.events.filter { event ->
            (!freshOnly || event.isNewSinceVisit) && (types.isEmpty() || event.type in types)
        }
        val geoJson = MapRepository.buildEventsGeoJson(filtered)
        Triple(filtered, geoJson, geoJson.hashCode())
    }.flowOn(Dispatchers.Default)

    private val ringsFlow = combine(
        selectedEvent,
        rangeRingsKm,
    ) { event, rings ->
        val geoJson = MapRepository.buildRingsGeoJson(event, rings)
        geoJson to geoJson.hashCode()
    }.flowOn(Dispatchers.Default)

    val state: StateFlow<MapUiState> = combine(
        combine(
            territory,
            baseIntel,
            filteredEventsFlow,
            mapRepository.observeSnapshotMetadata(),
            lastVisitAt,
        ) { terr, intel, filteredTriple, snaps, visit ->
            DataBundle(terr, intel, filteredTriple.first, filteredTriple.second, filteredTriple.third, snaps, visit)
        },
        combine(style, region, showTerritory, showUnits, showAttacks) { s, r, t, u, a ->
            LayerBits(s, r, t, u, a)
        },
        combine(showEvents, showHeatmap, clusterEnabled, tilt3d, showTimeline) { ev, hm, cl, tilt, tl ->
            RenderBits(ev, hm, cl, tilt, tl)
        },
        combine(newOnly, selectedEventTypes, layersOpen, incidentFeedOpen, cameraTarget) { no, types, lo, feed, cam ->
            FilterBits(no, types, lo, feed, cam)
        },
        combine(selectedEvent, translatedSelectedEvent, selectedUnit, selectedTerritoryName, ringsFlow) { ev, tr, unit, tName, rings ->
            SelectBits(ev, tr, unit, tName, rings.first, rings.second)
        },
    ) { data, layers, render, filters, select ->
        MapUiState(
            territory = data.territory,
            events = data.intel.events,
            visibleEvents = data.visibleEvents,
            eventsGeoJson = data.eventsGeoJson,
            eventsRenderKey = data.eventsRenderKey,
            ringsGeoJson = select.ringsGeoJson,
            ringsRenderKey = select.ringsRenderKey,
            snapshots = data.snapshots,
            style = layers.style,
            region = layers.region,
            showTerritory = layers.showTerritory,
            showUnits = layers.showUnits,
            showAttacks = layers.showAttacks,
            showEvents = render.showEvents,
            showHeatmap = render.showHeatmap,
            clusterEnabled = render.clusterEnabled,
            tilt3d = render.tilt3d,
            showTimeline = render.showTimeline,
            isPlayingTimeline = isPlayingTimeline.value,
            autoRefresh = autoRefresh.value,
            newOnly = filters.newOnly,
            selectedEventTypes = filters.selectedTypes,
            layersOpen = filters.layersOpen,
            incidentFeedOpen = filters.incidentFeedOpen,
            timelineIndex = timelineIndex.value.coerceIn(0, (data.snapshots.size - 1).coerceAtLeast(0)),
            selectedEvent = select.selectedEvent,
            translatedSelectedEvent = select.translatedEvent,
            selectedUnit = select.selectedUnit,
            selectedTerritoryName = select.selectedTerritoryName,
            rangeRingsKm = rangeRingsKm.value,
            radar = data.intel.radar,
            loading = loading.value,
            refreshing = refreshing.value,
            lastVisitAt = data.visit,
            cameraTarget = filters.cameraTarget,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MapUiState())

    init {
        viewModelScope.launch {
            while (true) {
                delay(5 * 60 * 1000L)
                if (mapVisible.value && autoRefresh.value) {
                    refresh()
                }
            }
        }
    }

    fun setMapVisible(visible: Boolean) {
        mapVisible.value = visible
        if (visible && !initializedData) {
            initializedData = true
            viewModelScope.launch {
                lastVisitAt.value = newsRepository.lastVisitAt()
                territory.value = mapRepository.loadBaseline()
                loading.value = false
                refresh()
                newsRepository.markVisit(territory.value?.snapshotId)
            }
        }
        if (!visible) stopTimelinePlayback()
    }

    fun setStyle(value: MapStyleId) { style.value = value }

    fun setRegion(value: MapRegion) {
        region.value = value
        cameraTarget.value = MapCameraTarget(value.lat, value.lon, value.zoom, ++tokenSeq)
    }

    fun jumpToRegionId(regionId: String) {
        val target = when (regionId) {
            "ukraine" -> MapRegion.UKRAINE
            "mideast" -> MapRegion.MIDDLE_EAST
            "redsea" -> MapRegion.RED_SEA
            "nl" -> MapRegion.NETHERLANDS
            else -> MapRegion.WORLD
        }
        setRegion(target)
    }

    fun flyToEvent(event: MapEvent) {
        incidentFeedOpen.value = false
        cameraTarget.value = MapCameraTarget(event.lat, event.lon, 9.2, ++tokenSeq)
        selectEvent(event)
    }

    fun resetCamera() {
        val r = region.value
        cameraTarget.value = MapCameraTarget(r.lat, r.lon, r.zoom, ++tokenSeq)
    }

    fun toggleTerritory() { showTerritory.update { !it } }
    fun toggleUnits() { showUnits.update { !it } }
    fun toggleAttacks() { showAttacks.update { !it } }
    fun toggleEvents() { showEvents.update { !it } }
    fun toggleHeatmap() { showHeatmap.update { !it } }
    fun toggleClustering() { clusterEnabled.update { !it } }
    fun toggleTilt3d() { tilt3d.update { !it } }
    fun toggleTimeline() {
        val next = !showTimeline.value
        showTimeline.value = next
        if (!next) stopTimelinePlayback()
    }
    fun toggleAutoRefresh() { autoRefresh.update { !it } }
    fun toggleNewOnly() { newOnly.update { !it } }
    fun toggleLayersSheet() { layersOpen.update { !it } }
    fun toggleIncidentFeed() { incidentFeedOpen.update { !it } }

    fun toggleEventType(type: EventType?) {
        if (type == null) {
            selectedEventTypes.value = emptySet()
        } else {
            selectedEventTypes.update { current ->
                if (type in current) current - type else current + type
            }
        }
    }

    fun selectEvent(event: MapEvent?) {
        translateJob?.cancel()
        selectedEvent.value = event
        translatedSelectedEvent.value = null
        selectedUnit.value = null
        selectedTerritoryName.value = null
        if (event == null) {
            rangeRingsKm.value = emptyList()
            return
        }
        translateJob = viewModelScope.launch {
            try {
                val (title, t1) = translator.translateToDutch(event.originalTitle, null)
                val (summary, t2) = translator.translateToDutch(event.originalSummary, null)
                if (selectedEvent.value?.id == event.id) {
                    translatedSelectedEvent.value = event.copy(
                        title = title,
                        summary = summary,
                        translated = t1 || t2 || event.translated,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    fun selectUnit(unit: MapUnit?) {
        translateJob?.cancel()
        selectedUnit.value = unit
        selectedEvent.value = null
        translatedSelectedEvent.value = null
        selectedTerritoryName.value = null
    }

    fun selectTerritory(name: String?) {
        translateJob?.cancel()
        selectedTerritoryName.value = name
        selectedEvent.value = null
        translatedSelectedEvent.value = null
        selectedUnit.value = null
    }

    fun toggleRangeRing(km: Int) {
        rangeRingsKm.update { current ->
            if (km in current) current - km else current + km
        }
    }

    fun scrubTimeline(index: Int) {
        val snaps = state.value.snapshots
        if (snaps.isEmpty()) return
        val clamped = index.coerceIn(0, snaps.lastIndex)
        timelineIndex.value = clamped
        val snapshot = snaps.getOrNull(clamped) ?: return
        scrubJob?.cancel()
        scrubJob = viewModelScope.launch {
            delay(80)
            mapRepository.snapshotAt(snapshot.snapshotId)?.let { territory.value = it }
        }
    }

    fun toggleTimelinePlayback() {
        if (isPlayingTimeline.value) {
            stopTimelinePlayback()
            return
        }
        val snaps = state.value.snapshots
        if (snaps.size < 2) return
        isPlayingTimeline.value = true
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            try {
                var idx = timelineIndex.value
                while (isPlayingTimeline.value) {
                    idx = if (idx <= 0) snaps.lastIndex else idx - 1
                    timelineIndex.value = idx
                    val meta = snaps.getOrNull(idx)
                    if (meta != null) {
                        mapRepository.snapshotAt(meta.snapshotId)?.let { territory.value = it }
                    }
                    delay(1_200L)
                }
            } finally {
                isPlayingTimeline.value = false
            }
        }
    }

    private fun stopTimelinePlayback() {
        playbackJob?.cancel()
        playbackJob = null
        isPlayingTimeline.value = false
    }

    fun refresh() {
        viewModelScope.launch {
            refreshing.value = true
            try {
                territory.value = mapRepository.refreshTerritory()
            } catch (e: CancellationException) {
                throw e
            } finally {
                refreshing.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        scrubJob?.cancel()
        playbackJob?.cancel()
        translateJob?.cancel()
    }

    private data class DataBundle(
        val territory: TerritoryState?,
        val intel: BaseMapIntel,
        val visibleEvents: List<MapEvent>,
        val eventsGeoJson: String,
        val eventsRenderKey: Int,
        val snapshots: List<TerritorySnapshotMeta>,
        val visit: Long?,
    )
    private data class LayerBits(
        val style: MapStyleId,
        val region: MapRegion,
        val showTerritory: Boolean,
        val showUnits: Boolean,
        val showAttacks: Boolean,
    )
    private data class RenderBits(
        val showEvents: Boolean,
        val showHeatmap: Boolean,
        val clusterEnabled: Boolean,
        val tilt3d: Boolean,
        val showTimeline: Boolean,
    )
    private data class FilterBits(
        val newOnly: Boolean,
        val selectedTypes: Set<EventType>,
        val layersOpen: Boolean,
        val incidentFeedOpen: Boolean,
        val cameraTarget: MapCameraTarget?,
    )
    private data class SelectBits(
        val selectedEvent: MapEvent?,
        val translatedEvent: MapEvent?,
        val selectedUnit: MapUnit?,
        val selectedTerritoryName: String?,
        val ringsGeoJson: String,
        val ringsRenderKey: Int,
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
