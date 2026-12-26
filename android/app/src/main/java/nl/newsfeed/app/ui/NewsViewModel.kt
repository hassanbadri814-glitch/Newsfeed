package nl.newsfeed.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.data.NewsRepository
import nl.newsfeed.app.data.SearchFilter
import nl.newsfeed.app.data.SourceHealth
import nl.newsfeed.app.data.StoryCluster
import nl.newsfeed.app.intel.ActivityRadar
import nl.newsfeed.app.intel.BriefingBuilder
import nl.newsfeed.app.intel.BriefingSection
import nl.newsfeed.app.intel.RegionActivity
import nl.newsfeed.app.intel.StoryClusterer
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
    val translatorState: TranslatorState = TranslatorState(),
    val translationCacheCount: Int = 0,
    val originalOverrides: Set<String> = emptySet(),
    val articlesByCategory: Map<NewsCategory, List<NewsArticle>> = emptyMap(),
    val clusters: List<StoryCluster> = emptyList(),
    val radar: List<RegionActivity> = emptyList(),
    val briefing: List<BriefingSection> = emptyList(),
    val briefingOpen: Boolean = false,
    val newOnly: Boolean = false,
    val tab: AppTab = AppTab.NEWS,
    val lastVisitAt: Long? = null,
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
    private val tab = MutableStateFlow(AppTab.NEWS)
    private val lastVisitAt = MutableStateFlow<Long?>(null)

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
    }.debounce(180).flowOn(Dispatchers.Default)

    private val selectedArticle = selectedId.flatMapLatest { id ->
        if (id == null) kotlinx.coroutines.flow.flowOf(null) else repository.observeArticle(id)
    }

    private val contentState: StateFlow<NewsUiState> = combine(
        combine(categoryIndex, allCategoryArticles, query, originalOverrides) { index, byCategory, q, originals ->
            Quad(index, byCategory[NewsCategory.entries[index]].orEmpty(), q, originals, byCategory)
        },
        combine(searchOpen, sourcesOpen, savedOpen, selectedArticle) { search, sources, saved, selected ->
            Flags(search, sources, saved, selected)
        },
        combine(loading, refreshing, error, failedSources) { load, refresh, err, fails ->
            LoadBits(load, refresh, err, fails)
        },
        combine(repository.observeBookmarks(), repository.observeSourceHealth()) { saved, health ->
            Extra(saved, health, TranslatorState(), 0)
        },
        combine(briefingOpen, newOnly, tab, lastVisitAt) { briefing, fresh, currentTab, visit ->
            UiBits(briefing, fresh, currentTab, visit)
        },
    ) { quad, flags, load, extra, ui ->
        val category = NewsCategory.entries[quad.index]
        val decorated = quad.articles.map { article ->
            article.copy(showingOriginal = article.id in quad.originals)
        }
        val visible = SearchFilter.apply(decorated, quad.query)
        val allArticles = quad.byCategory.values.flatten()
        val clusters = StoryClusterer.cluster(allArticles)
        val annotated = StoryClusterer.annotate(allArticles, clusters).associateBy { it.id }
        val decoratedByCategory = quad.byCategory.mapValues { (_, list) ->
            SearchFilter.apply(
                list.map { article ->
                    val clustered = annotated[article.id] ?: article
                    clustered.copy(
                        showingOriginal = article.id in quad.originals,
                        isNewSinceVisit = ui.visit != null && (article.publishedAtMillis ?: 0L) > ui.visit,
                    )
                }.let { items -> if (ui.newOnly) items.filter { it.isNewSinceVisit } else items },
                quad.query,
            )
        }
        val selected = flags.selected?.let { article ->
            val clustered = annotated[article.id] ?: article
            clustered.copy(showingOriginal = article.id in quad.originals)
        }
        NewsUiState(
            categoryIndex = quad.index,
            category = category,
            articles = decorated,
            visibleArticles = visible,
            articlesByCategory = decoratedByCategory,
            savedArticles = extra.saved,
            selectedArticle = selected,
            sourceHealth = extra.health,
            query = quad.query,
            searchOpen = flags.search,
            sourcesOpen = flags.sources,
            savedOpen = flags.savedOpen,
            loading = load.loading && decorated.isEmpty(),
            refreshing = load.refreshing,
            error = load.error,
            failedSources = load.failed,
            translatorState = TranslatorState(),
            translationCacheCount = 0,
            originalOverrides = quad.originals,
            clusters = clusters,
            radar = ActivityRadar.compute(allArticles),
            briefing = BriefingBuilder.build(clusters),
            briefingOpen = ui.briefing,
            newOnly = ui.newOnly,
            tab = ui.tab,
            lastVisitAt = ui.visit,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NewsUiState())

    val state: StateFlow<NewsUiState> = combine(
        contentState,
        translator.state,
        repository.observeTranslationCount(),
    ) { content, translatorState, cacheCount ->
        content.copy(
            translatorState = translatorState,
            translationCacheCount = cacheCount,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NewsUiState())

    init {
        viewModelScope.launch {
            lastVisitAt.value = repository.lastVisitAt()
            translator.ensureDutchModel()
            refreshCurrent(initial = true)
            runCatching { repository.refreshAll() }
            runCatching { repository.translateRecent() }
            repository.markVisit()
        }
    }

    fun onIntent(intent: NewsIntent) {
        when (intent) {
            is NewsIntent.SelectCategory -> {
                if (intent.index != categoryIndex.value) {
                    categoryIndex.value = intent.index
                    query.value = ""
                    refreshCurrent(initial = false)
                }
            }
            is NewsIntent.Search -> query.value = intent.query
            NewsIntent.Refresh -> refreshCurrent(initial = false, pull = true)
            is NewsIntent.OpenArticle -> {
                selectedId.value = intent.id
                viewModelScope.launch { repository.markRead(intent.id) }
            }
            NewsIntent.CloseArticle -> selectedId.value = null
            is NewsIntent.ToggleOriginal -> originalOverrides.update { current ->
                if (intent.id in current) current - intent.id else current + intent.id
            }
            is NewsIntent.ToggleBookmark -> viewModelScope.launch {
                val article = state.value.visibleArticles.find { it.id == intent.id }
                    ?: state.value.savedArticles.find { it.id == intent.id }
                    ?: state.value.selectedArticle
                    ?: return@launch
                repository.toggleBookmark(article)
            }
            NewsIntent.ToggleSearch -> searchOpen.update { !it }
            NewsIntent.ToggleSources -> sourcesOpen.update { !it }
            NewsIntent.ToggleSaved -> savedOpen.update { !it }
            NewsIntent.RetryTranslationModel -> viewModelScope.launch { translator.ensureDutchModel() }
            NewsIntent.ToggleBriefing -> briefingOpen.update { !it }
            NewsIntent.ToggleNewOnly -> newOnly.update { !it }
            is NewsIntent.SelectTab -> tab.value = intent.tab
        }
    }

    private fun refreshCurrent(initial: Boolean, pull: Boolean = false) {
        viewModelScope.launch {
            if (initial) loading.value = true else if (pull) refreshing.value = true else loading.value = true
            error.value = null
            try {
                val category = NewsCategory.entries[categoryIndex.value]
                val failures = repository.refresh(category)
                failedSources.value = failures
                if (state.value.articles.isEmpty() && failures.isNotEmpty()) {
                    error.value = "Geen berichten geladen. Controleer je internetverbinding."
                }
                viewModelScope.launch(Dispatchers.Default) {
                    runCatching { repository.translateRecent(category) }
                }
            } catch (e: Exception) {
                error.value = e.message ?: "Laden mislukt"
            } finally {
                loading.value = false
                refreshing.value = false
            }
        }
    }

    private data class Quad(
        val index: Int,
        val articles: List<NewsArticle>,
        val query: String,
        val originals: Set<String>,
        val byCategory: Map<NewsCategory, List<NewsArticle>>,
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
        val translator: TranslatorState,
        val cacheCount: Int,
    )

    private data class UiBits(
        val briefing: Boolean,
        val newOnly: Boolean,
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
