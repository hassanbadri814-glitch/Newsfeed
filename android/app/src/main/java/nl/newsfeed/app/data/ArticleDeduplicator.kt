package nl.newsfeed.app.data

import java.net.URI
import java.util.Locale

object ArticleDeduplicator {
    private val nonWordRegex = Regex("[^\\p{L}\\p{N}]+")
    private val whitespaceRegex = Regex("\\s+")
    private val significantQueryKeys = setOf("id", "article", "p", "story", "newsid", "aid")

    fun deduplicate(articles: List<NewsArticle>): List<NewsArticle> {
        val ranked = articles.sortedWith(
            compareByDescending<NewsArticle> { it.publishedAtMillis ?: Long.MIN_VALUE }
                .thenByDescending { !it.imageUrl.isNullOrBlank() }
                .thenByDescending { it.summary.length },
        )
        val seenLinks = HashSet<String>(ranked.size)
        val seenTitles = HashSet<String>(ranked.size)
        val result = ArrayList<NewsArticle>(ranked.size)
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
            val queryPart = uri.rawQuery
                ?.split('&')
                ?.mapNotNull { pair ->
                    val key = pair.substringBefore('=').lowercase(Locale.US)
                    if (key in significantQueryKeys && '=' in pair) pair.lowercase(Locale.US) else null
                }
                ?.sorted()
                ?.joinToString("&")
                ?.takeIf { it.isNotBlank() }
                ?.let { "?$it" }
                .orEmpty()
            "$host$path$queryPart"
        } catch (_: Exception) {
            trimmed.lowercase(Locale.US).substringBefore('?').trimEnd('/')
        }
    }

    fun normalizeTitle(title: String): String =
        whitespaceRegex.replace(
            nonWordRegex.replace(title.lowercase(Locale.US), " "),
            " ",
        ).trim()
}
