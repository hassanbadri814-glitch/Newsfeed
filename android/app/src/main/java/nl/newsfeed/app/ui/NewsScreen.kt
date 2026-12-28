package nl.newsfeed.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import nl.newsfeed.app.data.FeedCatalog
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.data.SportSubTopic
import nl.newsfeed.app.translate.ModelStatus
import nl.newsfeed.app.ui.map.MapScreen
import nl.newsfeed.app.ui.map.MapViewModel
import nl.newsfeed.app.ui.theme.GlassBottomBar
import nl.newsfeed.app.ui.theme.GlassCard
import nl.newsfeed.app.ui.theme.GlassIconButton
import nl.newsfeed.app.ui.theme.GlassPillButton
import nl.newsfeed.app.ui.theme.GlassTopBar
import nl.newsfeed.app.ui.theme.SignalAmber
import nl.newsfeed.app.ui.theme.SignalCyan
import nl.newsfeed.app.ui.theme.SignalEmerald
import nl.newsfeed.app.ui.theme.ThemeMode
import nl.newsfeed.app.ui.theme.categoryAccent

@Composable
fun NewsAppRoot(
    viewModel: NewsViewModel,
    mapViewModel: MapViewModel,
    themeMode: ThemeMode,
    onSetThemeMode: (ThemeMode) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val translatorState by viewModel.translatorState.collectAsStateWithLifecycle()
    val selected = state.selectedArticle
    var mapEverOpened by remember { mutableStateOf(false) }
    if (state.tab == AppTab.MAP) mapEverOpened = true

    val activeAccent = if (state.tab == AppTab.NEWS) {
        categoryAccent(state.category, themeMode)
    } else {
        MaterialTheme.colorScheme.primary
    }

    if (selected != null) {
        BackHandler { viewModel.onIntent(NewsIntent.CloseArticle) }
        val cluster = remember(state.clusters, selected.clusterId) {
            state.clusters.firstOrNull { it.id == selected.clusterId }
        }
        ArticleDetailScreen(
            article = selected,
            clusterMembers = cluster?.members.orEmpty(),
            hasArabicModel = "ar" in translatorState.downloadedLanguages,
            isDownloadingModel = translatorState.status == ModelStatus.DOWNLOADING,
            onDownloadArabic = { viewModel.onIntent(NewsIntent.DownloadArabicModel) },
            onBack = { viewModel.onIntent(NewsIntent.CloseArticle) },
            onToggleOriginal = { viewModel.onIntent(NewsIntent.ToggleOriginal(selected.id)) },
            onToggleBookmark = { viewModel.onIntent(NewsIntent.ToggleBookmark(selected.id)) },
        )
    } else {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                GlassBottomBar {
                    AppTab.entries.forEach { tab ->
                        val active = state.tab == tab
                        val tabColor = if (active) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (active) activeAccent.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { viewModel.onIntent(NewsIntent.SelectTab(tab)) }
                                .padding(horizontal = 18.dp, vertical = 7.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Box {
                                    Icon(
                                        when (tab) {
                                            AppTab.NEWS -> AppIcons.Newspaper
                                            AppTab.MAP -> AppIcons.Map
                                            AppTab.SAVED -> AppIcons.Bookmarks
                                        },
                                        contentDescription = tab.labelNl,
                                        tint = tabColor,
                                        modifier = Modifier.size(21.dp),
                                    )
                                    if (tab == AppTab.SAVED && state.savedArticles.isNotEmpty()) {
                                        Box(
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(SignalAmber),
                                        )
                                    }
                                }
                                Text(
                                    tab.labelNl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tabColor,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding()),
            ) {
                if (state.tab == AppTab.NEWS) {
                    NewsHomeScreen(
                        state = state,
                        viewModel = viewModel,
                        themeMode = themeMode,
                        onSetThemeMode = onSetThemeMode,
                        onIntent = viewModel::onIntent,
                        onJumpToMapRegion = { regionId ->
                            mapViewModel.jumpToRegionId(regionId)
                            viewModel.onIntent(NewsIntent.SelectTab(AppTab.MAP))
                        },
                    )
                }

                // Keep MapScreen alive once opened, while hiding its TextureView cleanly via View.GONE.
                if (mapEverOpened) {
                    MapScreen(
                        viewModel = mapViewModel,
                        isVisible = state.tab == AppTab.MAP,
                    )
                }

                if (state.tab == AppTab.SAVED) {
                    SavedTab(state = state, onIntent = viewModel::onIntent)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun NewsHomeScreen(
    state: NewsUiState,
    viewModel: NewsViewModel,
    themeMode: ThemeMode,
    onSetThemeMode: (ThemeMode) -> Unit,
    onIntent: (NewsIntent) -> Unit,
    onJumpToMapRegion: (String) -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = state.categoryIndex, pageCount = { NewsCategory.entries.size })
    val scope = rememberCoroutineScope()
    val currentCategory = NewsCategory.entries[pagerState.currentPage]
    val activeAccent = categoryAccent(currentCategory, themeMode)

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != state.categoryIndex) {
            onIntent(NewsIntent.SelectCategory(pagerState.currentPage))
        }
    }
    LaunchedEffect(state.categoryIndex) {
        if (pagerState.currentPage != state.categoryIndex) {
            pagerState.animateScrollToPage(state.categoryIndex)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        GlassTopBar(
            title = currentCategory.labelNl,
            subtitle = "${FeedCatalog.sources.size} live bronnen · slim gefilterd",
            leadingDotColor = if (state.refreshing) SignalAmber else activeAccent,
            accentBorder = activeAccent,
        ) {
            GlassIconButton(
                icon = AppIcons.Moon,
                contentDescription = "Schakel OLED / Donker / Licht (${themeMode.labelNl})",
                highlighted = themeMode == ThemeMode.OLED,
                highlightColor = SignalAmber,
                onClick = {
                    val next = when (themeMode) {
                        ThemeMode.OLED -> ThemeMode.LIGHT
                        ThemeMode.LIGHT -> ThemeMode.DARK
                        ThemeMode.DARK -> ThemeMode.OLED
                    }
                    onSetThemeMode(next)
                },
            )
            GlassIconButton(AppIcons.Search, "Zoeken", highlighted = state.searchOpen, highlightColor = activeAccent) {
                onIntent(NewsIntent.ToggleSearch)
            }
            GlassIconButton(AppIcons.Tune, "Instellingen en bronnen") {
                onIntent(NewsIntent.ToggleSources)
            }
            GlassPillButton("Briefing", accentColor = activeAccent) { onIntent(NewsIntent.ToggleBriefing) }
        }

        CategoryPagerTabs(
            selectedIndex = pagerState.currentPage,
            themeMode = themeMode,
            onSelect = { index ->
                scope.launch { pagerState.animateScrollToPage(index) }
            },
        )

        // Show Sport sub-topic chips (Darten, Voetbal, F1, etc.) on the Sport tab; show ActivityRadar elsewhere!
        if (currentCategory == NewsCategory.SPORT) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                items(SportSubTopic.entries, key = { it.name }) { topic ->
                    val count = state.sportCounts[topic] ?: 0
                    val label = if (count > 0 && topic != SportSubTopic.ALL) "${topic.labelNl} $count" else topic.labelNl
                    GlassPillButton(
                        label = label,
                        selected = state.sportSubTopic == topic,
                        accentColor = activeAccent,
                        onClick = { onIntent(NewsIntent.SelectSportSubTopic(topic)) },
                    )
                }
            }
        } else {
            ActivityRadarBar(
                radar = state.radar,
                onRegionClick = onJumpToMapRegion,
            )
        }

        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val newLabel = if (state.totalNewCount > 0) "Nieuw (${state.totalNewCount})" else "Nieuw sinds bezoek"
            GlassPillButton(
                label = newLabel,
                selected = state.newOnly,
                accentColor = activeAccent,
                onClick = { onIntent(NewsIntent.ToggleNewOnly) },
            )
            GlassPillButton(
                label = if (themeMode == ThemeMode.OLED) "OLED ●" else themeMode.labelNl,
                selected = themeMode == ThemeMode.OLED,
                accentColor = SignalAmber,
                onClick = {
                    onSetThemeMode(if (themeMode == ThemeMode.OLED) ThemeMode.DARK else ThemeMode.OLED)
                },
            )
            if (state.failedSources.isNotEmpty()) {
                Text(
                    "${state.failedSources.size} traag",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.clickable { onIntent(NewsIntent.ToggleSources) },
                )
            }
        }

        AnimatedVisibility(
            visible = state.searchOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { onIntent(NewsIntent.Search(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                placeholder = { Text("Zoek in koppen, bronnen en samenvattingen") },
            )
        }

        TranslatorBanner(viewModel = viewModel, onIntent = onIntent)

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val category = NewsCategory.entries[page]
            val articles = state.articlesByCategory[category].orEmpty()
            PullToRefreshBox(
                isRefreshing = state.refreshing && page == state.categoryIndex,
                onRefresh = { onIntent(NewsIntent.Refresh) },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    articles.isEmpty() && (state.loading || page != state.categoryIndex) -> ShimmerFeed()
                    articles.isEmpty() -> EmptyState(state, onIntent)
                    else -> CategoryFeed(
                        articles = articles,
                        onOpen = { onIntent(NewsIntent.OpenArticle(it)) },
                        onToggleBookmark = { onIntent(NewsIntent.ToggleBookmark(it)) },
                    )
                }
            }
        }
    }

    if (state.sourcesOpen) {
        val translatorState by viewModel.translatorState.collectAsStateWithLifecycle()
        val cacheCount by viewModel.translationCacheCount.collectAsStateWithLifecycle()
        SourcesStatusSheet(
            health = state.sourceHealth,
            translatorState = translatorState,
            cacheCount = cacheCount,
            themeMode = themeMode,
            onSetThemeMode = onSetThemeMode,
            onRetryModel = { onIntent(NewsIntent.RetryTranslationModel) },
            onDownloadArabic = { onIntent(NewsIntent.DownloadArabicModel) },
            onDismiss = { onIntent(NewsIntent.ToggleSources) },
        )
    }
    if (state.briefingOpen) {
        BriefingSheet(sections = state.briefing, onDismiss = { onIntent(NewsIntent.ToggleBriefing) })
    }
}

@Composable
private fun SavedTab(state: NewsUiState, onIntent: (NewsIntent) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text("Opgeslagen", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        Text(
            "${state.savedArticles.size} bewaarde artikelen",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        if (state.savedArticles.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), radius = 20.dp) {
                Text(
                    "Nog niets bewaard. Open een artikel en tik op het bladwijzer-icoon.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp),
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.savedArticles, key = { it.id }) { article ->
                    EditorialNewsCard(article = article, onClick = { onIntent(NewsIntent.OpenArticle(article.id)) })
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun CategoryPagerTabs(
    selectedIndex: Int,
    themeMode: ThemeMode,
    onSelect: (Int) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(NewsCategory.entries.size) { index ->
            val category = NewsCategory.entries[index]
            GlassPillButton(
                label = category.labelNl,
                selected = index == selectedIndex,
                accentColor = categoryAccent(category, themeMode),
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun TranslatorBanner(viewModel: NewsViewModel, onIntent: (NewsIntent) -> Unit) {
    val translator by viewModel.translatorState.collectAsStateWithLifecycle()
    if (translator.status == ModelStatus.READY && translator.pendingCount == 0) return
    if (translator.status == ModelStatus.IDLE) return

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        radius = 16.dp,
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(translator.message, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            if (translator.status == ModelStatus.DOWNLOADING || translator.pendingCount > 0) {
                Spacer(Modifier.height(6.dp))
                val total = translator.pendingCount + translator.translatedCount
                LinearProgressIndicator(
                    progress = {
                        if (total == 0) translator.progress else translator.translatedCount.toFloat() / total.toFloat()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = SignalCyan,
                )
            }
            if (translator.status == ModelStatus.ERROR) {
                TextButton(onClick = { onIntent(NewsIntent.RetryTranslationModel) }) {
                    Text("Opnieuw proberen")
                }
            }
        }
    }
}

@Composable
private fun CategoryFeed(
    articles: List<NewsArticle>,
    onOpen: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
) {
    val hero = articles.firstOrNull()
    val rest = if (hero == null) emptyList() else articles.drop(1)
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        if (hero != null) {
            item(key = "hero-${hero.id}") {
                HeroStoryCard(
                    article = hero,
                    onClick = { onOpen(hero.id) },
                    onToggleBookmark = { onToggleBookmark(hero.id) },
                )
            }
        }
        items(rest, key = { it.id }) { article ->
            EditorialNewsCard(article = article, onClick = { onOpen(article.id) })
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun EmptyState(state: NewsUiState, onIntent: (NewsIntent) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            state.error ?: if (state.query.isNotBlank()) "Geen resultaten voor deze zoekopdracht." else "Geen berichten binnen deze filter.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        GlassPillButton(label = "Opnieuw proberen", selected = true) { onIntent(NewsIntent.Refresh) }
    }
}
