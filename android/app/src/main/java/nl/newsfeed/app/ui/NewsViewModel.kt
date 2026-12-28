package nl.newsfeed.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.newsfeed.app.data.ArticleDeduplicator
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.data.NewsRepository
import nl.newsfeed.app.data.NewsRouter
import nl.newsfeed.app.data.SearchFilter
import nl.newsfeed.app.data.SourceHealth
import nl.newsfeed.app.data.SportSubTopic
import nl.newsfeed.app.data.StoryCluster
import nl.newsfeed.app.intel.ActivityRadar
import nl.newsfeed.app.intel.BriefingBuilder
import nl.newsfeed.app.intel.BriefingSection
import nl.newsfeed.app.intel.RegionActivity
import nl.newsfeed.app.intel.StoryClusterer
import nl.newsfeed.app.map.Gazetteer
import nl.newsfeed.app.translate.DutchTranslator
import nl.newsfeed.app.translate.TranslatorState

data class NewsUiState(
    val categoryIndex: Int = 0,
    val category: NewsCategory = NewsCategory.DUTCH,
    val articles: List<NewsArticle> = emptyList(),
    val visibleArticles: List<NewsArticle> = emptyList(),
    val savedArticles: List<NewsArticle> = emptyList(),
    val selectedArticle: NewsArticle? = null,
    val sourceHealth: List<SourceHealth> = emptyList(),
    val query: String = "",
    val searchOpen: Boolean = false,
    val sourcesOpen: Boolean = false,
    val savedOpen: Boolean = false,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val failedSources: List<String> = emptyList(),
    val originalOverrides: Set<String> = emptySet(),
    val articlesByCategory: Map<NewsCategory, List<NewsArticle>> = emptyMap(),
    val sportSubTopic: SportSubTopic = SportSubTopic.ALL,
    val sportCounts: Map<SportSubTopic, Int> = emptyMap(),
    val clusters: List<StoryCluster> = emptyList(),
    val radar: List<RegionActivity> = emptyList(),
    val briefing: List<BriefingSection> = emptyList(),
    val briefingOpen: Boolean = false,
    val newOnly: Boolean = false,
    val tab: AppTab = AppTab.NEWS,
    val lastVisitAt: Long? = null,
    val totalNewCount: Int = 0,
)

private data class IntelSnapshot(
    val byCategory: Map<NewsCategory, List<NewsArticle>> = emptyMap(),
    val sportCounts: Map<SportSubTopic, Int> = emptyMap(),
    val annotatedById: Map<String, NewsArticle> = emptyMap(),
    val clusters: List<StoryCluster> = emptyList(),
    val radar: List<RegionActivity> = emptyList(),
    val briefing: List<BriefingSection> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class NewsViewModel(
    private val repository: NewsRepository,
    private val translator: DutchTranslator,
) : ViewModel() {
    private val categoryIndex = MutableStateFlow(0)
    private val query = MutableStateFlow("")
    private val searchOpen = MutableStateFlow(false)
    private val sourcesOpen = MutableStateFlow(false)
    private val savedOpen = MutableStateFlow(false)
    private val selectedId = MutableStateFlow<String?>(null)
    private val loading = MutableStateFlow(true)
    private val refreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val failedSources = MutableStateFlow<List<String>>(emptyList())
    private val originalOverrides = MutableStateFlow<Set<String>>(emptySet())
    private val briefingOpen = MutableStateFlow(false)
    private val newOnly = MutableStateFlow(false)
    private val sportSubTopic = MutableStateFlow(SportSubTopic.ALL)
    private val tab = MutableStateFlow(AppTab.NEWS)
    private val lastVisitAt = MutableStateFlow<Long?>(null)

    val translatorState: StateFlow<TranslatorState> = translator.state
    val translationCacheCount: StateFlow<Int> = repository.observeTranslationCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val allCategoryArticles = combine(
        repository.observeCategory(NewsCategory.DUTCH),
        repository.observeCategory(NewsCategory.WAR),
        repository.observeCategory(NewsCategory.MIDDLE_EAST),
        repository.observeCategory(NewsCategory.SPORT),
    ) { dutch, war, mideast, sport ->
        mapOf(
            NewsCategory.DUTCH to dutch,
            NewsCategory.WAR to war,
            NewsCategory.MIDDLE_EAST to mideast,
            NewsCategory.SPORT to sport,
        )
    }.debounce(160).distinctUntilChanged().flowOn(Dispatchers.Default)

    /**
     * Applies live NewsRouter re-routing across ALL cached DB rows as well, so even
     * previously cached darts/football articles disappear from "Nederlands nieuws" immediately.
     */
    private val intelSnapshot: StateFlow<IntelSnapshot> = allCategoryArticles
        .map { rawByCategory ->
            val reroutedDutch = ArrayList<NewsArticle>()
            val reroutedWar = ArrayList<NewsArticle>()
            val reroutedMe = ArrayList<NewsArticle>()
            val reroutedSport = ArrayList<NewsArticle>(rawByCategory[NewsCategory.SPORT].orEmpty())

            rawByCategory[NewsCategory.DUTCH].orEmpty().forEach { article ->
                val target = NewsRouter.routeCategory(NewsCategory.DUTCH, article.originalTitle, article.originalSummary)
                if (target == NewsCategory.SPORT) {
                    reroutedSport += article.copy(category = NewsCategory.SPORT)
                } else {
                    reroutedDutch += article
                }
            }
            rawByCategory[NewsCategory.WAR].orEmpty().forEach { article ->
                val target = NewsRouter.routeCategory(NewsCategory.WAR, article.originalTitle, article.originalSummary)
                if (target == NewsCategory.SPORT) {
                    reroutedSport += article.copy(category = NewsCategory.SPORT)
                } else {
                    reroutedWar += article
                }
            }
            rawByCategory[NewsCategory.MIDDLE_EAST].orEmpty().forEach { article ->
                val target = NewsRouter.routeCategory(NewsCategory.MIDDLE_EAST, article.originalTitle, article.originalSummary)
                if (target == NewsCategory.SPORT) {
                    reroutedSport += article.copy(category = NewsCategory.SPORT)
                } else {
                    reroutedMe += article
                }
            }

            val cleanSport = ArticleDeduplicator.sortNewestFirst(ArticleDeduplicator.deduplicate(reroutedSport))
            val byCategory = mapOf(
                NewsCategory.DUTCH to reroutedDutch,
                NewsCategory.WAR to reroutedWar,
                NewsCategory.MIDDLE_EAST to reroutedMe,
                NewsCategory.SPORT to cleanSport,
            )

            val counts = HashMap<SportSubTopic, Int>(SportSubTopic.entries.size)
            counts[SportSubTopic.ALL] = cleanSport.size
            cleanSport.forEach { a ->
                val st = NewsRouter.detectSportSubTopic(a.originalTitle, a.originalSummary)
                counts[st] = (counts[st] ?: 0) + 1
            }

            val allArticles = byCategory.values.flatten()
            if (allArticles.isEmpty()) {
                return@map IntelSnapshot(byCategory = byCategory, sportCounts = counts)
            }
            val places = allArticles.map {
                Gazetteer.locate("${it.originalTitle} ${it.originalSummary}")
            }
            val clusters = StoryClusterer.cluster(allArticles, precomputedPlaces = places)
            val annotatedById = StoryClusterer.annotate(allArticles, clusters).associateBy { it.id }
            val radar = ActivityRadar.compute(allArticles, precomputedPlaces = places)
            val briefing = BriefingBuilder.build(clusters)
            IntelSnapshot(
                byCategory = byCategory,
                sportCounts = counts,
                annotatedById = annotatedById,
                clusters = clusters,
                radar = radar,
                briefing = briefing,
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IntelSnapshot())

    private val selectedArticle = selectedId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeArticle(id)
    }

    val state: StateFlow<NewsUiState> = combine(
        combine(categoryIndex, intelSnapshot, query, originalOverrides) { index, intel, q, originals ->
            CoreInputs(index, intel, q, originals)
        },
        combine(searchOpen, sourcesOpen, savedOpen, selectedArticle) { search, sources, saved, selected ->
            Flags(search, sources, saved, selected)
        },
        combine(loading, refreshing, error, failedSources) { load, refresh, err, fails ->
            LoadBits(load, refresh, err, fails)
        },
        combine(repository.observeBookmarks(), repository.observeSourceHealth()) { saved, health ->
            Extra(saved, health)
        },
        combine(briefingOpen, newOnly, sportSubTopic, tab, lastVisitAt) { briefing, fresh, subTopic, currentTab, visit ->
            UiBits(briefing, fresh, subTopic, currentTab, visit)
        },
    ) { core, flags, load, extra, ui ->
        val intel = core.intel
        val category = NewsCategory.entries[core.index]
        val visit = ui.visit
        var newCount = 0

        val decoratedByCategory = intel.byCategory.mapValues { (cat, list) ->
            val mapped = list.map { article ->
                val clustered = intel.annotatedById[article.id] ?: article
                val isNew = visit != null && (article.publishedAtMillis ?: 0L) > visit
                if (isNew) newCount++
                clustered.copy(
                    category = cat,
                    showingOriginal = article.id in core.originals,
                    isNewSinceVisit = isNew,
                )
            }
            val filteredFresh = if (ui.newOnly) mapped.filter { it.isNewSinceVisit } else mapped
            val filteredSubTopic = if (cat == NewsCategory.SPORT && ui.sportSubTopic != SportSubTopic.ALL) {
                filteredFresh.filter {
                    NewsRouter.detectSportSubTopic(it.originalTitle, it.originalSummary) == ui.sportSubTopic
                }
            } else {
                filteredFresh
            }
            SearchFilter.apply(filteredSubTopic, core.query)
        }

        val currentArticles = decoratedByCategory[category].orEmpty()
        val selected = flags.selected?.let { article ->
            val clustered = intel.annotatedById[article.id] ?: article
            clustered.copy(showingOriginal = article.id in core.originals)
        }

        NewsUiState(
            categoryIndex = core.index,
            category = category,
            articles = currentArticles,
            visibleArticles = currentArticles,
            articlesByCategory = decoratedByCategory,
            sportSubTopic = ui.sportSubTopic,
            sportCounts = intel.sportCounts,
            savedArticles = extra.saved,
            selectedArticle = selected,
            sourceHealth = extra.health,
            query = core.query,
            searchOpen = flags.search,
            sourcesOpen = flags.sources,
            savedOpen = flags.savedOpen,
            loading = load.loading && currentArticles.isEmpty(),
            refreshing = load.refreshing,
            error = load.error,
            failedSources = load.failed,
            originalOverrides = core.originals,
            clusters = intel.clusters,
            radar = intel.radar,
            briefing = intel.briefing,
            briefingOpen = ui.briefing,
            newOnly = ui.newOnly,
            tab = ui.tab,
            lastVisitAt = visit,
            totalNewCount = newCount,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NewsUiState())

    init {
        viewModelScope.launch {
            lastVisitAt.value = repository.lastVisitAt()
            launch(Dispatchers.IO) {
                runCatching { translator.ensureDutchModel() }
            }
            val initialCategory = NewsCategory.entries[categoryIndex.value]
            refreshCurrent(initial = true, force = true)
            launch(Dispatchers.IO) {
                NewsCategory.entries
                    .filter { it != initialCategory }
                    .forEach { cat ->
                        launch {
                            try {
                                repository.refresh(cat, force = false)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                            }
                        }
                    }
            }
            launch(Dispatchers.Default) {
                try {
                    repository.translateRecent()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            repository.markVisit()
        }
    }

    fun onIntent(intent: NewsIntent) {
        when (intent) {
            is NewsIntent.SelectCategory -> {
                if (intent.index != categoryIndex.value) {
                    categoryIndex.value = intent.index
                    query.value = ""
                    refreshCurrent(initial = false, force = false)
                }
            }
            is NewsIntent.Search -> query.value = intent.query
            NewsIntent.Refresh -> refreshCurrent(initial = false, pull = true, force = true)
            is NewsIntent.OpenArticle -> {
                selectedId.value = intent.id
                viewModelScope.launch { repository.markRead(intent.id) }
            }
            NewsIntent.CloseArticle -> selectedId.value = null
            is NewsIntent.ToggleOriginal -> originalOverrides.update { current ->
                if (intent.id in current) current - intent.id else current + intent.id
            }
            is NewsIntent.ToggleBookmark -> viewModelScope.launch {
                val article = state.value.articlesByCategory.values.asSequence().flatten().find { it.id == intent.id }
                    ?: state.value.savedArticles.find { it.id == intent.id }
                    ?: state.value.selectedArticle
                    ?: return@launch
                repository.toggleBookmark(article)
            }
            NewsIntent.ToggleSearch -> searchOpen.update { !it }
            NewsIntent.ToggleSources -> sourcesOpen.update { !it }
            NewsIntent.ToggleSaved -> savedOpen.update { !it }
            NewsIntent.RetryTranslationModel -> viewModelScope.launch {
                translator.ensureDutchModel()
                repository.translateRecent()
            }
            NewsIntent.DownloadArabicModel -> viewModelScope.launch {
                translator.ensureArabicModel()
                repository.translateRecent(NewsCategory.MIDDLE_EAST, limit = 60)
            }
            NewsIntent.ToggleBriefing -> briefingOpen.update { !it }
            NewsIntent.ToggleNewOnly -> newOnly.update { !it }
            is NewsIntent.SelectSportSubTopic -> sportSubTopic.value = intent.topic
            is NewsIntent.SelectTab -> tab.value = intent.tab
        }
    }

    private fun refreshCurrent(initial: Boolean, pull: Boolean = false, force: Boolean = true) {
        viewModelScope.launch {
            if (initial) loading.value = true else if (pull) refreshing.value = true
            error.value = null
            try {
                val category = NewsCategory.entries[categoryIndex.value]
                val failures = repository.refresh(category, force = force)
                if (force || failures.isNotEmpty()) {
                    failedSources.value = failures
                }
                if (state.value.articles.isEmpty() && failures.isNotEmpty()) {
                    error.value = "Geen berichten geladen. Controleer je internetverbinding."
                }
                launch(Dispatchers.Default) {
                    try {
                        repository.translateRecent(category)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = e.message ?: "Laden mislukt"
            } finally {
                loading.value = false
                refreshing.value = false
            }
        }
    }

    private data class CoreInputs(
        val index: Int,
        val intel: IntelSnapshot,
        val query: String,
        val originals: Set<String>,
    )

    private data class Flags(
        val search: Boolean,
        val sources: Boolean,
        val savedOpen: Boolean,
        val selected: NewsArticle?,
    )

    private data class LoadBits(
        val loading: Boolean,
        val refreshing: Boolean,
        val error: String?,
        val failed: List<String>,
    )

    private data class Extra(
        val saved: List<NewsArticle>,
        val health: List<SourceHealth>,
    )

    private data class UiBits(
        val briefing: Boolean,
        val newOnly: Boolean,
        val sportSubTopic: SportSubTopic,
        val tab: AppTab,
        val visit: Long?,
    )

    companion object {
        fun factory(
            repository: NewsRepository,
            translator: DutchTranslator,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NewsViewModel(repository, translator) as T
            }
        }
    }
}
