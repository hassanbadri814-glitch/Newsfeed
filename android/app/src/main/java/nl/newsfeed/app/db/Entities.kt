package nl.newsfeed.app.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "articles",
    indices = [
        Index("categoryId"),
        Index("publishedAtMillis"),
        Index("link"),
        Index(value = ["categoryId", "fetchedAtMillis"]),
        Index("translated"),
    ],
)
data class ArticleEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val title: String,
    val summary: String,
    val originalTitle: String,
    val originalSummary: String,
    val link: String,
    val source: String,
    val sourceLanguage: String,
    val publishedAtMillis: Long?,
    val imageUrl: String?,
    val translated: Boolean,
    val fetchedAtMillis: Long,
)

@Entity(tableName = "translations")
data class TranslationEntity(
    @PrimaryKey val cacheKey: String,
    val sourceLanguage: String,
    val original: String,
    val translated: String,
    val updatedAtMillis: Long,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val articleId: String,
    val savedAtMillis: Long,
    val title: String,
    val summary: String,
    val originalTitle: String,
    val originalSummary: String,
    val link: String,
    val source: String,
    val sourceLanguage: String,
    val categoryId: String,
    val publishedAtMillis: Long?,
    val imageUrl: String?,
    val translated: Boolean,
)

@Entity(tableName = "read_state")
data class ReadStateEntity(
    @PrimaryKey val articleId: String,
    val readAtMillis: Long,
)

@Entity(tableName = "source_health")
data class SourceHealthEntity(
    @PrimaryKey val sourceName: String,
    val categoryId: String,
    val lastSuccessAtMillis: Long?,
    val lastError: String?,
    val lastItemCount: Int,
    val lastDurationMs: Long,
    val consecutiveFailures: Int,
)

@Entity(tableName = "feed_cache")
data class FeedCacheEntity(
    @PrimaryKey val sourceName: String,
    val etag: String?,
    val lastModified: String?,
    val body: String,
    val storedAtMillis: Long,
)

@Entity(
    tableName = "territory_snapshots",
    indices = [Index("fetchedAtMillis")],
)
data class TerritorySnapshotEntity(
    @PrimaryKey val snapshotId: String,
    val source: String,
    val datetimeLabel: String?,
    val fetchedAtMillis: Long,
    val etag: String?,
    val geojson: String,
)

/**
 * Lightweight projection omitting the large GeoJSON blob so timeline observation
 * never loads all 24 snapshots into memory at once.
 */
data class TerritorySnapshotMeta(
    val snapshotId: String,
    val source: String,
    val datetimeLabel: String?,
    val fetchedAtMillis: Long,
)

@Entity(tableName = "visit_state")
data class VisitStateEntity(
    @PrimaryKey val key: String,
    val lastVisitAtMillis: Long,
    val lastSnapshotId: String?,
)
