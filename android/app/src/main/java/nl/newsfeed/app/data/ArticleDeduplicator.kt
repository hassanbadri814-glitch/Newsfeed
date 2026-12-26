package nl.newsfeed.app.data

import java.net.URI
import java.util.Locale

object ArticleDeduplicator {
    fun deduplicate(articles: List<NewsArticle>): List<NewsArticle> {
        val ranked = articles.sortedWith(
            compareByDescending<NewsArticle> { it.publishedAtMillis ?: Long.MIN_VALUE }
                .thenByDescending { !it.imageUrl.isNullOrBlank() }
                .thenByDescending { it.summary.length },
        )
        val seenLinks = LinkedHashSet<String>()
        val seenTitles = LinkedHashSet<String>()
        val result = mutableListOf<NewsArticle>()
        for (article in ranked) {
            val linkKey = normalizeLink(article.link)
            val titleKey = normalizeTitle(article.originalTitle.ifBlank { article.title })
            val linkDup = linkKey.isNotBlank() && !seenLinks.add(linkKey)
            val titleDup = titleKey.length >= 18 && titleKey in seenTitles
            if (!linkDup && !titleDup) {
                if (titleKey.length >= 18) seenTitles += titleKey
                result += article
            }
        }
        return result
    }

    fun sortNewestFirst(articles: List<NewsArticle>): List<NewsArticle> =
        articles.sortedWith(
            compareByDescending<NewsArticle> { it.publishedAtMillis ?: Long.MIN_VALUE }
                .thenBy { it.originalTitle },
        )

    fun normalizeLink(link: String): String {
        val trimmed = link.trim()
        if (trimmed.isBlank()) return ""
        return try {
            val uri = URI(trimmed)
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            val path = uri.path.orEmpty().trimEnd('/').lowercase(Locale.US)
            "$host$path"
        } catch (_: Exception) {
            trimmed.lowercase(Locale.US).substringBefore('?').trimEnd('/')
        }
    }

    fun normalizeTitle(title: String): String =
        title.lowercase(Locale.US)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
