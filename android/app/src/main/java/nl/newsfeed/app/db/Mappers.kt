package nl.newsfeed.app.db

import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.data.SourceHealth

fun ArticleEntity.toArticle(
    bookmarked: Boolean = false,
    read: Boolean = false,
): NewsArticle = NewsArticle(
    id = id,
    title = title,
    summary = summary,
    originalTitle = originalTitle,
    originalSummary = originalSummary,
    link = link,
    source = source,
    sourceLanguage = sourceLanguage,
    category = NewsCategory.fromId(categoryId),
    publishedAtMillis = publishedAtMillis,
    imageUrl = imageUrl,
    translated = translated,
    bookmarked = bookmarked,
    read = read,
)

fun NewsArticle.toEntity(fetchedAtMillis: Long = System.currentTimeMillis()): ArticleEntity =
    ArticleEntity(
        id = id,
        categoryId = category.id,
        title = title,
        summary = summary,
        originalTitle = originalTitle,
        originalSummary = originalSummary,
        link = link,
        source = source,
        sourceLanguage = sourceLanguage,
        publishedAtMillis = publishedAtMillis,
        imageUrl = imageUrl,
        translated = translated,
        fetchedAtMillis = fetchedAtMillis,
    )

fun NewsArticle.toBookmark(savedAtMillis: Long = System.currentTimeMillis()): BookmarkEntity =
    BookmarkEntity(
        articleId = id,
        savedAtMillis = savedAtMillis,
        title = title,
        summary = summary,
        originalTitle = originalTitle,
        originalSummary = originalSummary,
        link = link,
        source = source,
        sourceLanguage = sourceLanguage,
        categoryId = category.id,
        publishedAtMillis = publishedAtMillis,
        imageUrl = imageUrl,
        translated = translated,
    )

fun BookmarkEntity.toArticle(read: Boolean = false): NewsArticle = NewsArticle(
    id = articleId,
    title = title,
    summary = summary,
    originalTitle = originalTitle,
    originalSummary = originalSummary,
    link = link,
    source = source,
    sourceLanguage = sourceLanguage,
    category = NewsCategory.fromId(categoryId),
    publishedAtMillis = publishedAtMillis,
    imageUrl = imageUrl,
    translated = translated,
    bookmarked = true,
    read = read,
)

fun SourceHealthEntity.toModel(): SourceHealth = SourceHealth(
    sourceName = sourceName,
    category = NewsCategory.fromId(categoryId),
    lastSuccessAtMillis = lastSuccessAtMillis,
    lastError = lastError,
    lastItemCount = lastItemCount,
    lastDurationMs = lastDurationMs,
    consecutiveFailures = consecutiveFailures,
    healthy = consecutiveFailures == 0 && lastError == null,
)
