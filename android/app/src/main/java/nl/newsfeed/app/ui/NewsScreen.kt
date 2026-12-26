package nl.newsfeed.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.translate.ModelStatus

@Composable
fun NewsAppRoot(
    viewModel: NewsViewModel,
    mapViewModel: nl.newsfeed.app.ui.map.MapViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selected = state.selectedArticle
    if (selected != null) {
        BackHandler { viewModel.onIntent(NewsIntent.CloseArticle) }
        val cluster = state.clusters.firstOrNull { it.id == selected.clusterId }
        ArticleDetailScreen(
            article = selected,
            clusterMembers = cluster?.members.orEmpty(),
            onBack = { viewModel.onIntent(NewsIntent.CloseArticle) },
            onToggleOriginal = { viewModel.onIntent(NewsIntent.ToggleOriginal(selected.id)) },
            onToggleBookmark = { viewModel.onIntent(NewsIntent.ToggleBookmark(selected.id)) },
        )
    } else {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            bottomBar = {
                nl.newsfeed.app.ui.theme.GlassBottomBar {
                    AppTab.entries.forEach { tab ->
                        val selected = state.tab == tab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                                .clickable { viewModel.onIntent(NewsIntent.SelectTab(tab)) }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                when (tab) {
                                    AppTab.NEWS -> Icons.Outlined.Newspaper
                                    AppTab.MAP -> Icons.Outlined.Map
                                    AppTab.SAVED -> Icons.Outlined.Bookmarks
                                },
                                contentDescription = tab.labelNl,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                tab.labelNl,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                when (state.tab) {
                    AppTab.NEWS -> NewsHomeScreen(state = state, onIntent = viewModel::onIntent)
                    AppTab.MAP -> nl.newsfeed.app.ui.map.MapScreen(mapViewModel)
                    AppTab.SAVED -> SavedTab(state = state, onIntent = viewModel::onIntent)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun NewsHomeScreen(
    state: NewsUiState,
    onIntent: (NewsIntent) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { NewsCategory.entries.size })
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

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

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            nl.newsfeed.app.ui.theme.GlassTopBar(
                title = "Nieuws",
                subtitle = "Betrouwbare bronnen · automatisch Nederlands",
            ) {
                nl.newsfeed.app.ui.theme.GlassIconButton(Icons.Outlined.Search, "Zoeken") {
                    onIntent(NewsIntent.ToggleSearch)
                }
                nl.newsfeed.app.ui.theme.GlassIconButton(Icons.Outlined.Tune, "Bronnen en vertaling") {
                    onIntent(NewsIntent.ToggleSources)
                }
                nl.newsfeed.app.ui.theme.GlassPillButton("Briefing") { onIntent(NewsIntent.ToggleBriefing) }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            CategoryPagerTabs(
                selectedIndex = pagerState.currentPage,
                onSelect = { index ->
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
            )
            ActivityRadarBar(state.radar)
            Row(
                Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                nl.newsfeed.app.ui.theme.GlassPillButton(
                    label = "Nieuw sinds laatste bezoek",
                    selected = state.newOnly,
                    onClick = { onIntent(NewsIntent.ToggleNewOnly) },
                )
            }
            if (state.searchOpen) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = { onIntent(NewsIntent.Search(it)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    singleLine = true,
                    placeholder = { Text("Zoek in koppen, bronnen en samenvattingen") },
                )
            }
            TranslatorBanner(state, onIntent)
            if (state.failedSources.isNotEmpty()) {
                Text(
                    text = "Sommige bronnen lukten niet: ${state.failedSources.joinToString()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            HorizontalPager(
                state = pagerState,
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
                        )
                    }
                }
            }
        }
    }

    if (state.sourcesOpen) {
        SourcesStatusSheet(
            health = state.sourceHealth,
            translatorState = state.translatorState,
            cacheCount = state.translationCacheCount,
            onRetryModel = { onIntent(NewsIntent.RetryTranslationModel) },
            onDismiss = { onIntent(NewsIntent.ToggleSources) },
        )
    }
    if (state.savedOpen) {
        SavedSheet(
            articles = state.savedArticles,
            onOpen = {
                onIntent(NewsIntent.ToggleSaved)
                onIntent(NewsIntent.OpenArticle(it))
            },
            onDismiss = { onIntent(NewsIntent.ToggleSaved) },
        )
    }
    if (state.briefingOpen) {
        BriefingSheet(sections = state.briefing, onDismiss = { onIntent(NewsIntent.ToggleBriefing) })
    }
}

@Composable
private fun SavedTab(state: NewsUiState, onIntent: (NewsIntent) -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Opgeslagen", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        if (state.savedArticles.isEmpty()) {
            Text("Nog niets bewaard.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.savedArticles, key = { it.id }) { article ->
                    EditorialNewsCard(article = article, onClick = { onIntent(NewsIntent.OpenArticle(article.id)) })
                }
            }
        }
    }
}

@Composable
private fun CategoryPagerTabs(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(NewsCategory.entries.size) { index ->
            val category = NewsCategory.entries[index]
            val selected = index == selectedIndex
            val container by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                label = "chipColor",
            )
            nl.newsfeed.app.ui.theme.GlassPillButton(
                label = category.labelNl,
                selected = selected,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun TranslatorBanner(state: NewsUiState, onIntent: (NewsIntent) -> Unit) {
    val translator = state.translatorState
    if (translator.status == ModelStatus.READY && translator.pendingCount == 0) return
    if (translator.status == ModelStatus.IDLE) return
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(translator.message, style = MaterialTheme.typography.bodySmall)
            if (translator.status == ModelStatus.DOWNLOADING || translator.pendingCount > 0) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = {
                        if (translator.pendingCount + translator.translatedCount == 0) {
                            translator.progress
                        } else {
                            translator.translatedCount.toFloat() /
                                (translator.translatedCount + translator.pendingCount).toFloat()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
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
    articles: List<nl.newsfeed.app.data.NewsArticle>,
    onOpen: (String) -> Unit,
) {
    val hero = articles.firstOrNull()
    val rest = if (hero == null) emptyList() else articles.drop(1)
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (hero != null) {
            item(key = "hero-${hero.id}") {
                HeroStoryCard(article = hero, onClick = { onOpen(hero.id) })
            }
        }
        items(rest, key = { it.id }) { article ->
            EditorialNewsCard(article = article, onClick = { onOpen(article.id) })
        }
        item { Spacer(Modifier.height(24.dp)) }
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
        Text(state.error ?: if (state.query.isNotBlank()) "Geen resultaten voor deze zoekopdracht." else "Geen berichten beschikbaar.")
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { onIntent(NewsIntent.Refresh) }) { Text("Opnieuw proberen") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedSheet(
    articles: List<nl.newsfeed.app.data.NewsArticle>,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Bewaarde artikelen", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            if (articles.isEmpty()) {
                Text("Nog niets bewaard. Open een artikel en tik op het bladwijzer-icoon.")
                Spacer(Modifier.height(24.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(articles, key = { it.id }) { article ->
                        EditorialNewsCard(article = article, onClick = { onOpen(article.id) })
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}
