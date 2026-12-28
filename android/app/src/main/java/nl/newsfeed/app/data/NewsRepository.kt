package nl.newsfeed.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.newsfeed.app.db.AppDatabase
import nl.newsfeed.app.db.ReadStateEntity
import nl.newsfeed.app.db.SourceHealthEntity
import nl.newsfeed.app.db.VisitStateEntity
import nl.newsfeed.app.db.toArticle
import nl.newsfeed.app.db.toBookmark
import nl.newsfeed.app.db.toEntity
import nl.newsfeed.app.db.toModel
import nl.newsfeed.app.translate.DutchTranslator
import nl.newsfeed.app.translate.LanguageDetector
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class NewsRepository(
    private val database: AppDatabase,
    private val rssClient: RssClient,
    private val translator: DutchTranslator,
) {
    private val translateMutex = Mutex()
    private val categoryLocks = ConcurrentHashMap<NewsCategory, Mutex>()
    private val lastRefreshByCategory = ConcurrentHashMap<NewsCategory, Long>()

    fun observeCategory(category: NewsCategory): Flow<List<NewsArticle>> =
        combine(
            database.articleDao().observeByCategory(category.id),
            database.bookmarkDao().observeIds().distinctUntilChanged(),
            database.readStateDao().observeIds().distinctUntilChanged(),
        ) { articles, bookmarks, readIds ->
            val bookmarkSet = bookmarks.toHashSet()
            val readSet = readIds.toHashSet()
            articles.map { entity ->
                entity.toArticle(
                    bookmarked = entity.id in bookmarkSet,
                    read = entity.id in readSet,
                )
            }
        }

    fun observeArticle(id: String): Flow<NewsArticle?> =
        combine(
            database.articleDao().observeById(id),
            database.bookmarkDao().observeIds().distinctUntilChanged(),
            database.readStateDao().observeIds().distinctUntilChanged(),
        ) { entity, bookmarks, readIds ->
            val read = id in readIds
            val bookmarked = id in bookmarks
            Triple(entity, bookmarked, read)
        }.flatMapLatest { (entity, bookmarked, read) ->
            if (entity != null) {
                flowOf(entity.toArticle(bookmarked = bookmarked, read = read))
            } else {
                database.bookmarkDao().observeById(id).map { it?.toArticle(read) }
            }
        }

    fun observeBookmarks(): Flow<List<NewsArticle>> =
        combine(
            database.bookmarkDao().observeAll(),
            database.readStateDao().observeIds().distinctUntilChanged(),
        ) { bookmarks, readIds ->
            val readSet = readIds.toHashSet()
            bookmarks.map { it.toArticle(read = it.articleId in readSet) }
        }

    fun observeAllArticles(): Flow<List<NewsArticle>> =
        combine(
            database.articleDao().observeAll(),
            database.bookmarkDao().observeIds().distinctUntilChanged(),
            database.readStateDao().observeIds().distinctUntilChanged(),
        ) { articles, bookmarks, readIds ->
            val bookmarkSet = bookmarks.toHashSet()
            val readSet = readIds.toHashSet()
            articles.map { entity ->
                entity.toArticle(
                    bookmarked = entity.id in bookmarkSet,
                    read = entity.id in readSet,
                )
            }
        }

    suspend fun lastVisitAt(): Long? = database.visitStateDao().get("main")?.lastVisitAtMillis

    suspend fun markVisit(snapshotId: String? = null) {
        database.visitStateDao().upsert(
            VisitStateEntity(
                key = "main",
                lastVisitAtMillis = System.currentTimeMillis(),
                lastSnapshotId = snapshotId,
            ),
        )
    }

    fun observeSourceHealth(): Flow<List<SourceHealth>> =
        database.sourceHealthDao().observeAll().map { list -> list.map { it.toModel() } }

    fun observeTranslationCount(): Flow<Int> = database.translationDao().observeCount()

    suspend fun refresh(
        category: NewsCategory,
        force: Boolean = true,
    ): List<String> = withContext(Dispatchers.IO) {
        val lock = categoryLocks.getOrPut(category) { Mutex() }
        if (!force) {
            val last = lastRefreshByCategory[category] ?: 0L
            if (System.currentTimeMillis() - last < CATEGORY_REFRESH_TTL_MS) {
                return@withContext emptyList()
            }
        }
        lock.withLock {
            if (!force) {
                val last = lastRefreshByCategory[category] ?: 0L
                if (System.currentTimeMillis() - last < CATEGORY_REFRESH_TTL_MS) {
                    return@withLock emptyList()
                }
            }
            val sources = FeedCatalog.sourcesFor(category)
            val results = rssClient.fetchAll(sources)
            val failures = mutableListOf<String>()
            val mapped = mutableListOf<NewsArticle>()

            persistHealthBatch(results)

            results.forEach { result ->
                if (result.error != null && result.items.isEmpty() && !result.notModified) {
                    failures += "${result.source.name}: ${result.error}"
                } else if (result.error != null) {
                    failures += "${result.source.name}: ${result.error} (cache gebruikt)"
                }
                if (!result.notModified && result.items.isNotEmpty()) {
                    result.items
                        .filter { TopicFilter.matches(result.source.filter, it.title, it.summary) }
                        .forEach { item ->
                            val targetCategory = NewsRouter.routeCategory(result.source.category, item.title, item.summary)
                            mapped += toArticle(item, result.source, targetCategory)
                        }
                }
            }

            val now = System.currentTimeMillis()
            if (mapped.isNotEmpty()) {
                val unique = ArticleDeduplicator.sortNewestFirst(ArticleDeduplicator.deduplicate(mapped))
                // Preserve already-translated titles/summaries instead of wiping them on refresh.
                database.articleDao().upsertPreservingTranslations(unique.map { it.toEntity(now) })
            }
            database.articleDao().deleteStale(category.id, now - STALE_MS)
            lastRefreshByCategory[category] = now
            failures
        }
    }

    suspend fun refreshAll(force: Boolean = true): List<String> = withContext(Dispatchers.IO) {
        coroutineScope {
            NewsCategory.entries.map { category ->
                async {
                    try {
                        refresh(category, force = force)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        listOf("${category.labelNl}: ${e.message ?: "fout"}")
                    }
                }
            }.awaitAll().flatten()
        }
    }

    suspend fun translateRecent(
        category: NewsCategory? = null,
        limit: Int = TRANSLATE_LIMIT,
    ) = withContext(Dispatchers.Default) {
        translateMutex.withLock {
            val source = if (category == null) {
                database.articleDao().getUntranslatedAll(limit * 2)
            } else {
                database.articleDao().getUntranslatedByCategory(category.id, limit * 2)
            }
            val pending = source
                .map { it.toArticle() }
                .filter { !LanguageDetector.isDutch("${it.originalTitle} ${it.originalSummary}", it.sourceLanguage) }
                .take(limit)

            if (pending.isEmpty()) {
                translator.markBatchProgress(0, 0)
                return@withLock
            }

            val downloaded = translator.refreshDownloadedModels()
            translator.markBatchProgress(0, pending.size)

            val batch = mutableListOf<NewsArticle>()
            pending.forEachIndexed { index, article ->
                val result = translateArticle(article, downloaded)
                if (result.translated) {
                    batch += result
                }
                if (batch.size >= TRANSLATE_WRITE_BATCH || index == pending.lastIndex) {
                    if (batch.isNotEmpty()) {
                        val now = System.currentTimeMillis()
                        database.articleDao().upsertAll(batch.map { it.toEntity(now) })
                        batch.clear()
                    }
                }
                translator.markBatchProgress(index + 1, pending.size)
            }
        }
    }

    suspend fun toggleBookmark(article: NewsArticle) {
        if (database.bookmarkDao().isBookmarked(article.id)) {
            database.bookmarkDao().delete(article.id)
        } else {
            database.bookmarkDao().upsert(article.toBookmark())
        }
    }

    suspend fun markRead(articleId: String) {
        database.readStateDao().upsert(ReadStateEntity(articleId, System.currentTimeMillis()))
    }

    private suspend fun persistHealthBatch(results: List<FeedFetchResult>) {
        if (results.isEmpty()) return
        val existingByName = database.sourceHealthDao().getAll().associateBy { it.sourceName }
        val now = System.currentTimeMillis()
        val entities = results.map { result ->
            val previous = existingByName[result.source.name]
            val success = result.error == null || result.items.isNotEmpty() || result.notModified
            SourceHealthEntity(
                sourceName = result.source.name,
                categoryId = result.source.category.id,
                lastSuccessAtMillis = if (success) now else previous?.lastSuccessAtMillis,
                lastError = result.error,
                lastItemCount = if (result.notModified) previous?.lastItemCount ?: 0 else result.items.size,
                lastDurationMs = result.durationMs,
                consecutiveFailures = if (result.error == null) 0 else (previous?.consecutiveFailures ?: 0) + 1,
            )
        }
        database.sourceHealthDao().upsertAll(entities)
    }

    private fun toArticle(
        item: RawFeedItem,
        source: FeedSource,
        targetCategory: NewsCategory = source.category,
    ): NewsArticle {
        val id = sha1Hex("${targetCategory.id}|${ArticleDeduplicator.normalizeLink(item.link)}|${item.title}")
        return NewsArticle(
            id = id,
            title = item.title,
            summary = item.summary,
            originalTitle = item.title,
            originalSummary = item.summary,
            link = item.link,
            source = source.name,
            sourceLanguage = source.language,
            category = targetCategory,
            publishedAtMillis = item.publishedAtMillis,
            imageUrl = item.imageUrl,
            translated = false,
        )
    }

    private suspend fun translateArticle(
        article: NewsArticle,
        downloadedModels: Set<String>,
    ): NewsArticle {
        val (title, titleTranslated) = translator.translateToDutch(
            text = article.originalTitle,
            sourceLanguage = article.sourceLanguage,
            precheckedDownloadedModels = downloadedModels,
        )
        val (summary, summaryTranslated) = if (article.originalSummary.isBlank()) {
            "" to false
        } else {
            translator.translateToDutch(
                text = article.originalSummary,
                sourceLanguage = article.sourceLanguage,
                precheckedDownloadedModels = downloadedModels,
            )
        }
        return article.copy(
            title = title,
            summary = summary,
            translated = titleTranslated || summaryTranslated,
        )
    }

    companion object {
        private const val STALE_MS = 3L * 24 * 60 * 60 * 1000
        const val CATEGORY_REFRESH_TTL_MS = 3L * 60 * 1000
        const val TRANSLATE_LIMIT = 80
        const val TRANSLATE_WRITE_BATCH = 8

        private val HEX_CHARS = "0123456789abcdef".toCharArray()
        private val sha1Local = ThreadLocal.withInitial { MessageDigest.getInstance("SHA-1") }

        private fun sha1Hex(value: String): String {
            val digest = sha1Local.get().apply { reset() }.digest(value.toByteArray(Charsets.UTF_8))
            val chars = CharArray(digest.size * 2)
            for (i in digest.indices) {
                val b = digest[i].toInt() and 0xFF
                chars[i * 2] = HEX_CHARS[b ushr 4]
                chars[i * 2 + 1] = HEX_CHARS[b and 0x0F]
            }
            return String(chars)
        }
    }
}
