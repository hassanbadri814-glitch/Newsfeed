package nl.newsfeed.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.newsfeed.app.db.AppDatabase
import nl.newsfeed.app.db.ReadStateEntity
import nl.newsfeed.app.db.SourceHealthEntity
import nl.newsfeed.app.db.toArticle
import nl.newsfeed.app.db.toBookmark
import nl.newsfeed.app.db.toEntity
import nl.newsfeed.app.db.toModel
import nl.newsfeed.app.translate.DutchTranslator
import nl.newsfeed.app.translate.LanguageDetector
import java.security.MessageDigest

class NewsRepository(
    private val database: AppDatabase,
    private val rssClient: RssClient,
    private val translator: DutchTranslator,
) {
    private val translateMutex = Mutex()
    fun observeCategory(category: NewsCategory): Flow<List<NewsArticle>> =
        combine(
            database.articleDao().observeByCategory(category.id),
            database.bookmarkDao().observeIds(),
            database.readStateDao().observeIds(),
        ) { articles, bookmarks, readIds ->
            val bookmarkSet = bookmarks.toSet()
            val readSet = readIds.toSet()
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
            database.bookmarkDao().observeIds(),
            database.readStateDao().observeIds(),
            database.bookmarkDao().observeAll(),
        ) { entity, bookmarks, readIds, saved ->
            val read = id in readIds.toSet()
            entity?.toArticle(bookmarked = id in bookmarks.toSet(), read = read)
                ?: saved.firstOrNull { it.articleId == id }?.toArticle(read)
        }

    fun observeBookmarks(): Flow<List<NewsArticle>> =
        combine(
            database.bookmarkDao().observeAll(),
            database.readStateDao().observeIds(),
        ) { bookmarks, readIds ->
            val readSet = readIds.toSet()
            bookmarks.map { it.toArticle(read = it.articleId in readSet) }
        }

    fun observeAllArticles(): Flow<List<NewsArticle>> =
        combine(
            database.articleDao().observeAll(),
            database.bookmarkDao().observeIds(),
            database.readStateDao().observeIds(),
        ) { articles, bookmarks, readIds ->
            val bookmarkSet = bookmarks.toSet()
            val readSet = readIds.toSet()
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
            nl.newsfeed.app.db.VisitStateEntity(
                key = "main",
                lastVisitAtMillis = System.currentTimeMillis(),
                lastSnapshotId = snapshotId,
            ),
        )
    }

    fun observeSourceHealth(): Flow<List<SourceHealth>> =
        database.sourceHealthDao().observeAll().map { list -> list.map { it.toModel() } }

    fun observeTranslationCount(): Flow<Int> = database.translationDao().observeCount()

    suspend fun refresh(category: NewsCategory): List<String> = withContext(Dispatchers.IO) {
        val sources = FeedCatalog.sourcesFor(category)
        val results = rssClient.fetchAll(sources)
        val failures = mutableListOf<String>()
        val mapped = mutableListOf<NewsArticle>()

        results.forEach { result ->
            persistHealth(result)
            if (result.error != null && result.items.isEmpty()) {
                failures += "${result.source.name}: ${result.error}"
            } else if (result.error != null) {
                failures += "${result.source.name}: ${result.error} (cache gebruikt)"
            }
            result.items
                .filter { TopicFilter.matches(result.source.filter, it.title, it.summary) }
                .forEach { item -> mapped += toArticle(item, result.source) }
        }

        val unique = ArticleDeduplicator.sortNewestFirst(ArticleDeduplicator.deduplicate(mapped))
        val now = System.currentTimeMillis()
        database.articleDao().upsertAll(unique.map { it.toEntity(now) })
        database.articleDao().deleteStale(category.id, now - STALE_MS)
        failures
    }

    suspend fun refreshAll(): List<String> = withContext(Dispatchers.IO) {
        val failures = mutableListOf<String>()
        NewsCategory.entries.forEach { category ->
            failures += refresh(category)
        }
        failures
    }

    suspend fun translateRecent(
        category: NewsCategory? = null,
        limit: Int = TRANSLATE_LIMIT,
    ) = withContext(Dispatchers.Default) {
        translateMutex.withLock {
            val source = if (category == null) {
                NewsCategory.entries.flatMap { database.articleDao().getByCategory(it.id) }
            } else {
                database.articleDao().getByCategory(category.id)
            }
            val pending = source
                .map { it.toArticle() }
                .filter { !it.translated && !LanguageDetector.isDutch("${it.originalTitle} ${it.originalSummary}", it.sourceLanguage) }
                .sortedByDescending { it.publishedAtMillis ?: 0L }
                .take(limit)
            translator.markBatchProgress(0, pending.size)
            val batch = mutableListOf<NewsArticle>()
            pending.forEachIndexed { index, article ->
                batch += translateArticle(article)
                if (batch.size >= TRANSLATE_WRITE_BATCH || index == pending.lastIndex) {
                    val now = System.currentTimeMillis()
                    database.articleDao().upsertAll(batch.map { it.toEntity(now) })
                    batch.clear()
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

    private suspend fun persistHealth(result: FeedFetchResult) {
        val previous = database.sourceHealthDao().get(result.source.name)
        val success = result.error == null || result.items.isNotEmpty()
        database.sourceHealthDao().upsert(
            SourceHealthEntity(
                sourceName = result.source.name,
                categoryId = result.source.category.id,
                lastSuccessAtMillis = if (success) System.currentTimeMillis() else previous?.lastSuccessAtMillis,
                lastError = if (result.error == null) null else result.error,
                lastItemCount = result.items.size,
                lastDurationMs = result.durationMs,
                consecutiveFailures = if (result.error == null) 0 else (previous?.consecutiveFailures ?: 0) + 1,
            ),
        )
    }

    private fun toArticle(item: RawFeedItem, source: FeedSource): NewsArticle {
        val id = sha1("${source.category.id}|${ArticleDeduplicator.normalizeLink(item.link)}|${item.title}")
        return NewsArticle(
            id = id,
            title = item.title,
            summary = item.summary,
            originalTitle = item.title,
            originalSummary = item.summary,
            link = item.link,
            source = source.name,
            sourceLanguage = source.language,
            category = source.category,
            publishedAtMillis = item.publishedAtMillis,
            imageUrl = item.imageUrl,
            translated = false,
        )
    }

    private suspend fun translateArticle(article: NewsArticle): NewsArticle {
        val alreadyDutch = LanguageDetector.isDutch(
            "${article.originalTitle} ${article.originalSummary}",
            article.sourceLanguage,
        )
        if (alreadyDutch) return article

        val (title, titleTranslated) = translator.translateToDutch(
            article.originalTitle,
            article.sourceLanguage,
        )
        val (summary, summaryTranslated) = if (article.originalSummary.isBlank()) {
            "" to false
        } else {
            translator.translateToDutch(article.originalSummary, article.sourceLanguage)
        }
        return article.copy(
            title = title,
            summary = summary,
            translated = titleTranslated || summaryTranslated,
        )
    }

    private fun sha1(value: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val STALE_MS = 3L * 24 * 60 * 60 * 1000
        const val TRANSLATE_LIMIT = 80
        const val TRANSLATE_WRITE_BATCH = 8
    }
}
