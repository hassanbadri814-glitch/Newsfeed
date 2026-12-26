package nl.newsfeed.app.data

enum class NewsCategory(
    val id: String,
    val labelNl: String,
) {
    DUTCH("nl", "Nederlands nieuws"),
    WAR("war", "Oorlog nieuws"),
    MIDDLE_EAST("mideast", "Midden-Oosten"),
    SPORT("sport", "Sport"),
    ;

    companion object {
        fun fromId(id: String): NewsCategory =
            entries.firstOrNull { it.id == id } ?: DUTCH
    }
}

data class FeedSource(
    val name: String,
    val url: String,
    val language: String,
    val category: NewsCategory,
    val filter: FeedFilter = FeedFilter.NONE,
    val fallbackUrl: String? = null,
)

enum class FeedFilter {
    NONE,
    WAR,
    MIDDLE_EAST,
}

data class RawFeedItem(
    val title: String,
    val summary: String,
    val link: String,
    val publishedAtMillis: Long?,
    val imageUrl: String?,
    val guid: String?,
)

data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val originalTitle: String,
    val originalSummary: String,
    val link: String,
    val source: String,
    val sourceLanguage: String,
    val category: NewsCategory,
    val publishedAtMillis: Long?,
    val imageUrl: String?,
    val translated: Boolean,
    val bookmarked: Boolean = false,
    val read: Boolean = false,
    val showingOriginal: Boolean = false,
)

data class FeedFetchResult(
    val source: FeedSource,
    val items: List<RawFeedItem>,
    val error: String? = null,
    val durationMs: Long = 0L,
    val fromCache: Boolean = false,
    val httpCode: Int? = null,
)

data class SourceHealth(
    val sourceName: String,
    val category: NewsCategory,
    val lastSuccessAtMillis: Long?,
    val lastError: String?,
    val lastItemCount: Int,
    val lastDurationMs: Long,
    val consecutiveFailures: Int,
    val healthy: Boolean,
)
