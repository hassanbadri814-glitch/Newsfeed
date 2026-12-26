package nl.newsfeed.app.data

object SearchFilter {
    fun apply(articles: List<NewsArticle>, query: String): List<NewsArticle> {
        val needle = query.trim().lowercase()
        if (needle.isBlank()) return articles
        return articles.filter { article ->
            listOf(
                article.title,
                article.summary,
                article.originalTitle,
                article.originalSummary,
                article.source,
            ).any { it.lowercase().contains(needle) }
        }
    }
}
