package nl.newsfeed.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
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

    suspend fun refresh(category: NewsCategory): List<String> {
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
        val translated = translateBatch(unique)
        val now = System.currentTimeMillis()
        database.articleDao().upsertAll(translated.map { it.toEntity(now) })
        database.articleDao().deleteStale(category.id, now - STALE_MS)
        return failures
    }

    suspend fun refreshAll(): List<String> {
        val failures = mutableListOf<String>()
        NewsCategory.entries.forEach { category ->
            failures += refresh(category)
        }
        return failures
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

    private suspend fun translateBatch(articles: List<NewsArticle>): List<NewsArticle> {
        translator.markBatchProgress(0, articles.size)
        return articles.mapIndexed { index, article ->
            val translated = translateArticle(article)
            translator.markBatchProgress(index + 1, articles.size)
            translated
        }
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
    }
}
