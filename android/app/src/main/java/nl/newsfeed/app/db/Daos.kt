package nl.newsfeed.app.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles WHERE categoryId = :categoryId ORDER BY publishedAtMillis DESC")
    fun observeByCategory(categoryId: String): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles ORDER BY publishedAtMillis DESC")
    fun observeAll(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE categoryId = :categoryId ORDER BY publishedAtMillis DESC")
    suspend fun getByCategory(categoryId: String): List<ArticleEntity>

    @Query("SELECT * FROM articles WHERE translated = 0 AND categoryId = :categoryId ORDER BY publishedAtMillis DESC LIMIT :limit")
    suspend fun getUntranslatedByCategory(categoryId: String, limit: Int): List<ArticleEntity>

    @Query("SELECT * FROM articles WHERE translated = 0 ORDER BY publishedAtMillis DESC LIMIT :limit")
    suspend fun getUntranslatedAll(limit: Int): List<ArticleEntity>

    @Query("SELECT * FROM articles WHERE id IN (:ids) AND translated = 1")
    suspend fun getTranslatedByIds(ids: List<String>): List<ArticleEntity>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ArticleEntity?

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ArticleEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ArticleEntity>)

    /**
     * Inserts fresh feed rows while preserving already-translated title/summary fields
     * so RSS refreshes never wipe translations or trigger infinite re-translation loops.
     */
    @Transaction
    suspend fun upsertPreservingTranslations(items: List<ArticleEntity>) {
        if (items.isEmpty()) return
        val existingTranslated = items.chunked(500).flatMap { chunk ->
            getTranslatedByIds(chunk.map { it.id })
        }.associateBy { it.id }

        val merged = items.map { incoming ->
            val prev = existingTranslated[incoming.id]
            if (prev != null && prev.originalTitle == incoming.originalTitle) {
                incoming.copy(
                    title = prev.title,
                    summary = prev.summary,
                    translated = true,
                )
            } else {
                incoming
            }
        }
        upsertAll(merged)
    }

    @Query("DELETE FROM articles WHERE categoryId = :categoryId AND fetchedAtMillis < :olderThan")
    suspend fun deleteStale(categoryId: String, olderThan: Long)

    @Query("SELECT COUNT(*) FROM articles")
    suspend fun count(): Int
}

@Dao
interface TranslationDao {
    @Query("SELECT translated FROM translations WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getTranslated(cacheKey: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TranslationEntity)

    @Query("SELECT COUNT(*) FROM translations")
    fun observeCount(): Flow<Int>
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY savedAtMillis DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE articleId = :articleId LIMIT 1")
    fun observeById(articleId: String): Flow<BookmarkEntity?>

    @Query("SELECT articleId FROM bookmarks")
    fun observeIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE articleId = :articleId)")
    suspend fun isBookmarked(articleId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE articleId = :articleId")
    suspend fun delete(articleId: String)
}

@Dao
interface ReadStateDao {
    @Query("SELECT articleId FROM read_state")
    fun observeIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReadStateEntity)
}

@Dao
interface SourceHealthDao {
    @Query("SELECT * FROM source_health ORDER BY sourceName ASC")
    fun observeAll(): Flow<List<SourceHealthEntity>>

    @Query("SELECT * FROM source_health WHERE sourceName = :sourceName LIMIT 1")
    suspend fun get(sourceName: String): SourceHealthEntity?

    @Query("SELECT * FROM source_health")
    suspend fun getAll(): List<SourceHealthEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SourceHealthEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SourceHealthEntity>)
}

@Dao
interface FeedCacheDao {
    @Query("SELECT * FROM feed_cache WHERE sourceName = :sourceName LIMIT 1")
    suspend fun get(sourceName: String): FeedCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FeedCacheEntity)
}

@Dao
interface TerritorySnapshotDao {
    @Query("SELECT snapshotId, source, datetimeLabel, fetchedAtMillis FROM territory_snapshots ORDER BY fetchedAtMillis DESC")
    fun observeMetadata(): Flow<List<TerritorySnapshotMeta>>

    @Query("SELECT * FROM territory_snapshots ORDER BY fetchedAtMillis DESC LIMIT 1")
    suspend fun latest(): TerritorySnapshotEntity?

    @Query("SELECT * FROM territory_snapshots WHERE snapshotId = :id LIMIT 1")
    suspend fun get(id: String): TerritorySnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TerritorySnapshotEntity)

    @Query("DELETE FROM territory_snapshots WHERE snapshotId NOT IN (SELECT snapshotId FROM territory_snapshots ORDER BY fetchedAtMillis DESC LIMIT 24)")
    suspend fun trim()
}

@Dao
interface VisitStateDao {
    @Query("SELECT * FROM visit_state WHERE key = :key LIMIT 1")
    suspend fun get(key: String): VisitStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VisitStateEntity)
}
