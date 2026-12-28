package nl.newsfeed.app.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.data.NewsRepository
import nl.newsfeed.app.db.TerritorySnapshotMeta
import nl.newsfeed.app.intel.ActivityRadar
import nl.newsfeed.app.intel.RegionActivity
import nl.newsfeed.app.map.EventType
import nl.newsfeed.app.map.Gazetteer
import nl.newsfeed.app.map.Geodesic
import nl.newsfeed.app.map.MapBounds
import nl.newsfeed.app.map.MapEvent
import nl.newsfeed.app.map.MapRegion
import nl.newsfeed.app.map.MapRepository
import nl.newsfeed.app.map.MapStyleId
import nl.newsfeed.app.map.MapUnit
import nl.newsfeed.app.map.MapTimeWindow
import nl.newsfeed.app.map.TerritoryState
import nl.newsfeed.app.translate.DutchTranslator
import nl.newsfeed.app.translate.TranslatorState

data class MapCameraTarget(
    val lat: Double,
    val lon: Double,
    val zoom: Double,
    val token: Int,
)

data class SelectedAreaInfo(
    val name: String,
    val description: String = "",
    val source: String = "DeepStateMap",
)

data class MapUiState(
    val territory: TerritoryState? = null,
    val events: List<MapEvent> = emptyList(),
    val visibleEvents: List<MapEvent> = emptyList(),
    val feedEvents: List<MapEvent> = emptyList(),
    val regionCounts: Map<MapRegion, Int> = emptyMap(),
    val breakingAlert: MapEvent? = null,
    val eventsGeoJson: String = MapRepository.EMPTY_COLLECTION,
    val eventsRenderKey: Int = 0,
    val ringsGeoJson: String = MapRepository.EMPTY_COLLECTION,
    val ringsRenderKey: Int = 0,
    val measureGeoJson: String = MapRepository.EMPTY_COLLECTION,
    val measureRenderKey: Int = 0,
    val measureDistanceKm: Double? = null,
    val measureMode: Boolean = false,
    val measurePointCount: Int = 0,
    val snapshots: List<TerritorySnapshotMeta> = emptyList(),
    val style: MapStyleId = MapStyleId.TACTICAL_DARK,
    val region: MapRegion = MapRegion.MIDDLE_EAST,
    val showTerritory: Boolean = true,
    val showMeZones: Boolean = true,
    val showCorridors: Boolean = true,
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
    val kineticOnly: Boolean = false,
    val verifiedOnly: Boolean = false,
    val xSourcesOnly: Boolean = false,
    val hideGenericNews: Boolean = true,
    val timeWindow: MapTimeWindow = MapTimeWindow.ALL,
    val mapQuery: String = "",
    val searchOpen: Boolean = false,
    val feedInViewportOnly: Boolean = false,
    val selectedEventTypes: Set<EventType> = emptySet(),
    val activeFilterCount: Int = 0,
    val layersOpen: Boolean = false,
    val incidentFeedOpen: Boolean = false,
    val timelineIndex: Int = 0,
    val selectedEvent: MapEvent? = null,
    val translatedSelectedEvent: MapEvent? = null,
    val selectedUnit: MapUnit? = null,
    val selectedArea: SelectedAreaInfo? = null,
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
    val regionCounts: Map<MapRegion, Int> = emptyMap(),
    val breakingAlert: MapEvent? = null,
)

private data class FilterCriteria(
    val newOnly: Boolean,
    val kineticOnly: Boolean,
    val verifiedOnly: Boolean,
    val xSourcesOnly: Boolean,
    val hideGenericNews: Boolean,
    val timeWindow: MapTimeWindow,
    val query: String,
    val types: Set<EventType>,
)

@OptIn(FlowPreview::class)
class MapViewModel(
    private val newsRepository: NewsRepository,
    private val mapRepository: MapRepository,
    private val translator: DutchTranslator,
) : ViewModel() {
    val translatorState: StateFlow<TranslatorState> = translator.state

    private val style = MutableStateFlow(MapStyleId.TACTICAL_DARK)
    private val region = MutableStateFlow(MapRegion.YEMEN)
    private val showTerritory = MutableStateFlow(true)
    private val showMeZones = MutableStateFlow(true)
    private val showCorridors = MutableStateFlow(true)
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
    private val kineticOnly = MutableStateFlow(false)
    private val verifiedOnly = MutableStateFlow(false)
    private val xSourcesOnly = MutableStateFlow(false)
    private val hideGenericNews = MutableStateFlow(true)
    private val timeWindow = MutableStateFlow(MapTimeWindow.ALL)
    private val mapQuery = MutableStateFlow("")
    private val searchOpen = MutableStateFlow(false)
    private val selectedEventTypes = MutableStateFlow<Set<EventType>>(emptySet())

    private val layersOpen = MutableStateFlow(false)
    private val incidentFeedOpen = MutableStateFlow(false)
    private val feedInViewportOnly = MutableStateFlow(false)
    private val cameraBounds = MutableStateFlow<MapBounds?>(null)

    private val measureMode = MutableStateFlow(false)
    private val measurePoints = MutableStateFlow<List<Pair<Double, Double>>>(emptyList())

    private val timelineIndex = MutableStateFlow(0)
    private val selectedEvent = MutableStateFlow<MapEvent?>(null)
    private val translatedSelectedEvent = MutableStateFlow<MapEvent?>(null)
    private val selectedUnit = MutableStateFlow<MapUnit?>(null)
    private val selectedArea = MutableStateFlow<SelectedAreaInfo?>(null)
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
        val events = mapRepository.eventsFromArticles(articles, visit, precomputedPlaces = places)
        val counts = HashMap<MapRegion, Int>(MapRegion.entries.size)
        val tacticalEvents = events.filter { it.type != EventType.NEWS }
        for (r in MapRegion.entries) {
            counts[r] = tacticalEvents.count { r.matches(it) }
        }
        val freshCutoff = System.currentTimeMillis() - 12L * 60 * 60 * 1000L
        val breaking = events.firstOrNull {
            (it.type == EventType.AIRSTRIKE || it.type == EventType.DRONE || it.type == EventType.MARITIME || it.type == EventType.SHELLING) &&
                (it.publishedAtMillis ?: 0L) >= freshCutoff &&
                (it.regionId == "redsea" || it.regionId == "mideast" || it.regionId == "ukraine")
        }
        BaseMapIntel(
            events = events,
            radar = ActivityRadar.compute(articles, precomputedPlaces = places),
            regionCounts = counts,
            breakingAlert = breaking,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BaseMapIntel())

    private val filterCriteria = combine(
        combine(newOnly, kineticOnly, verifiedOnly, xSourcesOnly, hideGenericNews) { n, k, v, x, hg ->
            boolBundle(n, k, v, x, hg)
        },
        combine(timeWindow, mapQuery.debounce(150), selectedEventTypes) { tw, q, types ->
            Triple(tw, q.trim().lowercase(), types)
        },
    ) { b, (tw, q, types) ->
        FilterCriteria(b.n, b.k, b.v, b.x, b.hg, tw, q, types)
    }

    private val filteredEventsFlow = combine(
        baseIntel,
        filterCriteria,
    ) { intel, f ->
        val now = System.currentTimeMillis()
        val cutoff = f.timeWindow.hours?.let { now - it * 3_600_000L }
        val filtered = intel.events.filter { event ->
            if (f.newOnly && !event.isNewSinceVisit) return@filter false
            if (f.kineticOnly && !event.type.isKinetic) return@filter false
            if (f.verifiedOnly && !event.isVerified) return@filter false
            if (f.xSourcesOnly && !event.isXSource) return@filter false
            if (f.hideGenericNews && f.types.isEmpty() && event.type == EventType.NEWS) return@filter false
            if (cutoff != null && (event.publishedAtMillis ?: 0L) < cutoff) return@filter false
            if (f.types.isNotEmpty() && event.type !in f.types) return@filter false
            if (f.query.isNotEmpty()) {
                val hay = "${event.title} ${event.originalTitle} ${event.placeName} ${event.source}".lowercase()
                if (f.query !in hay) return@filter false
            }
            true
        }
        val activeCount = listOf(
            f.newOnly,
            f.kineticOnly,
            f.verifiedOnly,
            f.xSourcesOnly,
            !f.hideGenericNews,
            f.timeWindow != MapTimeWindow.ALL,
            f.query.isNotEmpty(),
            f.types.isNotEmpty(),
        ).count { it }
        val geoJson = MapRepository.buildEventsGeoJson(filtered, now)
        FilteredBundle(filtered, geoJson, geoJson.hashCode(), activeCount)
    }.flowOn(Dispatchers.Default)

    private val feedEventsFlow = combine(
        filteredEventsFlow,
        feedInViewportOnly,
        cameraBounds,
    ) { filtered, inViewport, bounds ->
        if (!inViewport || bounds == null) {
            filtered.events
        } else {
            filtered.events.filter { bounds.contains(it.lat, it.lon) }
        }
    }.flowOn(Dispatchers.Default)

    private val ringsFlow = combine(
        selectedEvent,
        rangeRingsKm,
    ) { event, rings ->
        val geoJson = MapRepository.buildRingsGeoJson(event, rings)
        geoJson to geoJson.hashCode()
    }.flowOn(Dispatchers.Default)

    private val measureFlow = measurePoints.combine(measureMode) { pts, _ ->
        val geoJson = MapRepository.buildMeasureGeoJson(pts)
        val dist = if (pts.size >= 2) {
            Geodesic.haversineKm(pts[0].first, pts[0].second, pts[1].first, pts[1].second)
        } else null
        Triple(geoJson, geoJson.hashCode(), dist)
    }.flowOn(Dispatchers.Default)

    val state: StateFlow<MapUiState> = combine(
        combine(
            territory,
            baseIntel,
            filteredEventsFlow,
            feedEventsFlow,
            mapRepository.observeSnapshotMetadata(),
        ) { terr, intel, filtered, feedEvents, snaps ->
            DataBundle(terr, intel, filtered, feedEvents, snaps)
        },
        combine(style, region, showTerritory, showMeZones, showCorridors) { s, r, t, me, cor ->
            LayerBits(s, r, t, me, cor)
        },
        combine(showUnits, showAttacks, showEvents, showHeatmap, clusterEnabled) { u, a, ev, hm, cl ->
            RenderBits(u, a, ev, hm, cl)
        },
        combine(
            combine(tilt3d, showTimeline, newOnly, kineticOnly, verifiedOnly) { tilt, tl, no, ko, vo ->
                ToggleBits(tilt, tl, no, ko, vo)
            },
            combine(xSourcesOnly, hideGenericNews, timeWindow, searchOpen, feedInViewportOnly) { x, hg, tw, so, vp ->
                ExtraFilterBits(x, hg, tw, so, vp)
            },
            combine(layersOpen, incidentFeedOpen, selectedEventTypes, cameraTarget, measureFlow) { lo, feed, types, cam, meas ->
                UiActionBits(lo, feed, types, cam, meas)
            },
        ) { toggles, extra, actions ->
            CombinedUiBits(toggles, extra, actions)
        },
        combine(selectedEvent, translatedSelectedEvent, selectedUnit, selectedArea, ringsFlow) { ev, tr, unit, area, rings ->
            SelectBits(ev, tr, unit, area, rings.first, rings.second)
        },
    ) { data, layers, render, ui, select ->
        MapUiState(
            territory = data.territory,
            events = data.intel.events,
            visibleEvents = data.filtered.events,
            feedEvents = data.feedEvents,
            regionCounts = data.intel.regionCounts,
            breakingAlert = data.intel.breakingAlert,
            eventsGeoJson = data.filtered.geoJson,
            eventsRenderKey = data.filtered.renderKey,
            ringsGeoJson = select.ringsGeoJson,
            ringsRenderKey = select.ringsRenderKey,
            measureGeoJson = ui.actions.measure.first,
            measureRenderKey = ui.actions.measure.second,
            measureDistanceKm = ui.actions.measure.third,
            measureMode = measureMode.value,
            measurePointCount = measurePoints.value.size,
            snapshots = data.snapshots,
            style = layers.style,
            region = layers.region,
            showTerritory = layers.showTerritory,
            showMeZones = layers.showMeZones,
            showCorridors = layers.showCorridors,
            showUnits = render.showUnits,
            showAttacks = render.showAttacks,
            showEvents = render.showEvents,
            showHeatmap = render.showHeatmap,
            clusterEnabled = render.clusterEnabled,
            tilt3d = ui.toggles.tilt3d,
            showTimeline = ui.toggles.showTimeline,
            isPlayingTimeline = isPlayingTimeline.value,
            autoRefresh = autoRefresh.value,
            newOnly = ui.toggles.newOnly,
            kineticOnly = ui.toggles.kineticOnly,
            verifiedOnly = ui.toggles.verifiedOnly,
            xSourcesOnly = ui.extra.xSourcesOnly,
            hideGenericNews = ui.extra.hideGenericNews,
            timeWindow = ui.extra.timeWindow,
            mapQuery = mapQuery.value,
            searchOpen = ui.extra.searchOpen,
            feedInViewportOnly = ui.extra.feedInViewportOnly,
            selectedEventTypes = ui.actions.selectedTypes,
            activeFilterCount = data.filtered.activeFilterCount,
            layersOpen = ui.actions.layersOpen,
            incidentFeedOpen = ui.actions.incidentFeedOpen,
            timelineIndex = timelineIndex.value.coerceIn(0, (data.snapshots.size - 1).coerceAtLeast(0)),
            selectedEvent = select.selectedEvent,
            translatedSelectedEvent = select.translatedEvent,
            selectedUnit = select.selectedUnit,
            selectedArea = select.selectedArea,
            rangeRingsKm = rangeRingsKm.value,
            radar = data.intel.radar,
            loading = loading.value,
            refreshing = refreshing.value,
            lastVisitAt = lastVisitAt.value,
            cameraTarget = ui.actions.cameraTarget,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MapUiState())

    init {
        viewModelScope.launch {
            while (true) {
                delay(3 * 60 * 1000L)
                if (mapVisible.value && autoRefresh.value) {
                    refresh(forceNews = false)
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
                refresh(forceNews = false)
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
            "donbas" -> MapRegion.DONBAS
            "kursk" -> MapRegion.KURSK
            "yemen" -> MapRegion.YEMEN
            "gaza" -> MapRegion.GAZA
            "lebanon" -> MapRegion.LEBANON
            "syria" -> MapRegion.SYRIA
            "iran" -> MapRegion.IRAN
            "mideast" -> MapRegion.MIDDLE_EAST
            "redsea" -> MapRegion.RED_SEA
            "nl" -> MapRegion.NETHERLANDS
            else -> MapRegion.WORLD
        }
        setRegion(target)
    }

    fun flyToEvent(event: MapEvent) {
        incidentFeedOpen.value = false
        measureMode.value = false
        val zoom = when (event.precision) {
            nl.newsfeed.app.map.LocationPrecision.EXACT -> 10.5
            nl.newsfeed.app.map.LocationPrecision.CITY -> 8.8
            nl.newsfeed.app.map.LocationPrecision.REGION -> 6.8
            nl.newsfeed.app.map.LocationPrecision.COUNTRY -> 5.6
        }
        cameraTarget.value = MapCameraTarget(event.lat, event.lon, zoom, ++tokenSeq)
        selectEvent(event)
    }

    fun resetCamera() {
        val r = region.value
        cameraTarget.value = MapCameraTarget(r.lat, r.lon, r.zoom, ++tokenSeq)
    }

    fun updateCameraBounds(bounds: MapBounds) {
        cameraBounds.value = bounds
    }

    fun toggleTerritory() { showTerritory.update { !it } }
    fun toggleMeZones() { showMeZones.update { !it } }
    fun toggleCorridors() { showCorridors.update { !it } }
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
    fun toggleKineticOnly() { kineticOnly.update { !it } }
    fun toggleVerifiedOnly() { verifiedOnly.update { !it } }
    fun toggleXSourcesOnly() { xSourcesOnly.update { !it } }
    fun toggleHideGenericNews() { hideGenericNews.update { !it } }
    fun setTimeWindow(window: MapTimeWindow) { timeWindow.value = window }
    fun setMapQuery(value: String) { mapQuery.value = value }
    fun toggleSearchOpen() {
        val next = !searchOpen.value
        searchOpen.value = next
        if (!next) mapQuery.value = ""
    }
    fun toggleFeedInViewport() { feedInViewportOnly.update { !it } }
    fun toggleLayersSheet() { layersOpen.update { !it } }
    fun toggleIncidentFeed() { incidentFeedOpen.update { !it } }

    fun toggleMeasureMode() {
        val next = !measureMode.value
        measureMode.value = next
        if (!next) measurePoints.value = emptyList()
    }

    fun addMeasurePoint(lat: Double, lon: Double) {
        measurePoints.update { pts ->
            if (pts.size >= 2) listOf(lat to lon) else pts + (lat to lon)
        }
    }

    fun clearMeasurePoints() {
        measurePoints.value = emptyList()
    }

    fun resetFilters() {
        newOnly.value = false
        kineticOnly.value = false
        verifiedOnly.value = false
        xSourcesOnly.value = false
        hideGenericNews.value = true
        timeWindow.value = MapTimeWindow.ALL
        mapQuery.value = ""
        selectedEventTypes.value = emptySet()
    }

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
        selectedArea.value = null
        if (event == null) {
            rangeRingsKm.value = emptyList()
            return
        }
        translateEventIfPossible(event)
    }

    fun downloadArabicAndTranslateSelected() {
        val current = selectedEvent.value
        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            translator.ensureArabicModel()
            if (current != null) {
                translateEventIfPossible(current)
            }
            newsRepository.translateRecent(NewsCategory.MIDDLE_EAST, limit = 40)
        }
    }

    private fun translateEventIfPossible(event: MapEvent) {
        translateJob = viewModelScope.launch {
            try {
                val (title, t1) = translator.translateToDutch(event.originalTitle, event.sourceLanguage)
                val (summary, t2) = translator.translateToDutch(event.originalSummary, event.sourceLanguage)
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
        selectedArea.value = null
    }

    fun selectArea(area: SelectedAreaInfo?) {
        translateJob?.cancel()
        selectedArea.value = area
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

    fun refresh(forceNews: Boolean = true) {
        viewModelScope.launch {
            refreshing.value = true
            try {
                coroutineScope {
                    val terrJob = async { mapRepository.refreshTerritory() }
                    val meJob = async { runCatching { newsRepository.refresh(NewsCategory.MIDDLE_EAST, force = forceNews) } }
                    val warJob = async { runCatching { newsRepository.refresh(NewsCategory.WAR, force = forceNews) } }
                    territory.value = terrJob.await()
                    awaitAll(meJob, warJob)
                }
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

    private data class boolBundle(val n: Boolean, val k: Boolean, val v: Boolean, val x: Boolean, val hg: Boolean)
    private data class FilteredBundle(val events: List<MapEvent>, val geoJson: String, val renderKey: Int, val activeFilterCount: Int)
    private data class DataBundle(
        val territory: TerritoryState?,
        val intel: BaseMapIntel,
        val filtered: FilteredBundle,
        val feedEvents: List<MapEvent>,
        val snapshots: List<TerritorySnapshotMeta>,
    )
    private data class LayerBits(
        val style: MapStyleId,
        val region: MapRegion,
        val showTerritory: Boolean,
        val showMeZones: Boolean,
        val showCorridors: Boolean,
    )
    private data class RenderBits(
        val showUnits: Boolean,
        val showAttacks: Boolean,
        val showEvents: Boolean,
        val showHeatmap: Boolean,
        val clusterEnabled: Boolean,
    )
    private data class ToggleBits(
        val tilt3d: Boolean,
        val showTimeline: Boolean,
        val newOnly: Boolean,
        val kineticOnly: Boolean,
        val verifiedOnly: Boolean,
    )
    private data class ExtraFilterBits(
        val xSourcesOnly: Boolean,
        val hideGenericNews: Boolean,
        val timeWindow: MapTimeWindow,
        val searchOpen: Boolean,
        val feedInViewportOnly: Boolean,
    )
    private data class UiActionBits(
        val layersOpen: Boolean,
        val incidentFeedOpen: Boolean,
        val selectedTypes: Set<EventType>,
        val cameraTarget: MapCameraTarget?,
        val measure: Triple<String, Int, Double?>,
    )
    private data class CombinedUiBits(
        val toggles: ToggleBits,
        val extra: ExtraFilterBits,
        val actions: UiActionBits,
    )
    private data class SelectBits(
        val selectedEvent: MapEvent?,
        val translatedEvent: MapEvent?,
        val selectedUnit: MapUnit?,
        val selectedArea: SelectedAreaInfo?,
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
