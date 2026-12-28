package nl.newsfeed.app.data

object SearchFilter {
    fun apply(articles: List<NewsArticle>, query: String): List<NewsArticle> {
        val needle = query.trim().lowercase()
        if (needle.isBlank()) return articles
        return articles.filter { article ->
            article.title.contains(needle, ignoreCase = true) ||
                article.summary.contains(needle, ignoreCase = true) ||
                article.originalTitle.contains(needle, ignoreCase = true) ||
                article.originalSummary.contains(needle, ignoreCase = true) ||
                article.source.contains(needle, ignoreCase = true)
        }
    }
}
