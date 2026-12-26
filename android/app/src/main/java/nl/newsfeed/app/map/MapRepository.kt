package nl.newsfeed.app.map

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.db.AppDatabase
import nl.newsfeed.app.db.TerritorySnapshotEntity
import nl.newsfeed.app.intel.StoryClusterer
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class TerritoryState(
    val snapshotId: String,
    val source: String,
    val sourceUrl: String,
    val datetimeLabel: String?,
    val fetchedAtMillis: Long,
    val geojson: String,
    val features: List<GeoFeature>,
    val changedIds: Set<String>,
    val fromCache: Boolean,
)

class MapRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    fun observeSnapshots(): Flow<List<TerritorySnapshotEntity>> =
        database.territorySnapshotDao().observeAll()

    suspend fun loadBaseline(): TerritoryState = withContext(Dispatchers.IO) {
        val ukraine = context.assets.open("geo/ukraine-baseline.geojson").bufferedReader().use { it.readText() }
        val theaters = context.assets.open("geo/theater-boundaries.geojson").bufferedReader().use { it.readText() }
        val ukraineParsed = GeoJsonParser.parseFeatureCollection(ukraine, "DeepStateMap")
        val theaterParsed = GeoJsonParser.parseFeatureCollection(theaters, "Natural Earth")
        val features = ukraineParsed.features + theaterParsed.features
        TerritoryState(
            snapshotId = ukraineParsed.snapshotId ?: "baseline",
            source = "DeepStateMap + Natural Earth",
            sourceUrl = "https://deepstatemap.live",
            datetimeLabel = ukraineParsed.datetimeLabel ?: " meegeleverde baseline",
            fetchedAtMillis = 0L,
            geojson = GeoJsonParser.toFeatureCollection(features),
            features = features,
            changedIds = emptySet(),
            fromCache = true,
        )
    }

    suspend fun refreshTerritory(): TerritoryState = withContext(Dispatchers.IO) {
        val previous = database.territorySnapshotDao().latest()
        val baseline = loadBaseline()
        try {
            val request = Request.Builder()
                .url(DEEPSTATE_LAST)
                .header("User-Agent", "NewsfeedAndroid/1.0")
                .header("Accept", "application/json")
                .apply { previous?.etag?.let { header("If-None-Match", it) } }
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code == 304 && previous != null) {
                    return@withContext previous.toState(changedIds = emptySet(), fromCache = true)
                }
                if (!response.isSuccessful) {
                    return@withContext previous?.toState(emptySet(), true) ?: baseline
                }
                val body = response.body?.string().orEmpty()
                val parsed = GeoJsonParser.parseDeepState(body)
                val theaters = GeoJsonParser.parseFeatureCollection(
                    context.assets.open("geo/theater-boundaries.geojson").bufferedReader().use { it.readText() },
                    "Natural Earth",
                )
                val features = parsed.features + theaters.features
                val geojson = GeoJsonParser.toFeatureCollection(features)
                val snapshotId = parsed.snapshotId ?: System.currentTimeMillis().toString()
                val previousFeatures = previous?.let {
                    GeoJsonParser.parseFeatureCollection(it.geojson, it.source).features
                }.orEmpty()
                val diff = TerritorialDiffEngine.diff(previousFeatures, features)
                val entity = TerritorySnapshotEntity(
                    snapshotId = snapshotId,
                    source = "DeepStateMap",
                    datetimeLabel = parsed.datetimeLabel,
                    fetchedAtMillis = System.currentTimeMillis(),
                    etag = response.header("ETag"),
                    geojson = geojson,
                )
                database.territorySnapshotDao().upsert(entity)
                database.territorySnapshotDao().trim()
                TerritoryState(
                    snapshotId = snapshotId,
                    source = "DeepStateMap",
                    sourceUrl = "https://deepstatemap.live",
                    datetimeLabel = parsed.datetimeLabel,
                    fetchedAtMillis = entity.fetchedAtMillis,
                    geojson = geojson,
                    features = features,
                    changedIds = diff.changedIds,
                    fromCache = false,
                )
            }
        } catch (_: Exception) {
            previous?.toState(emptySet(), true) ?: baseline
        }
    }

    suspend fun snapshotAt(id: String): TerritoryState? = withContext(Dispatchers.Default) {
        val entity = database.territorySnapshotDao().get(id) ?: return@withContext null
        entity.toState(emptySet(), true)
    }

    fun eventsFromArticles(
        articles: List<NewsArticle>,
        lastVisitAt: Long?,
    ): List<MapEvent> {
        val clusters = StoryClusterer.cluster(articles)
        val annotated = StoryClusterer.annotate(articles, clusters)
        return annotated.mapNotNull { article ->
            val place = Gazetteer.locate("${article.originalTitle} ${article.originalSummary} ${article.title}")
                ?: return@mapNotNull null
            MapEvent(
                id = article.id,
                title = article.title,
                summary = article.summary,
                originalTitle = article.originalTitle,
                originalSummary = article.originalSummary,
                source = article.source,
                link = article.link,
                lat = place.lat,
                lon = place.lon,
                placeName = place.name,
                regionId = place.regionId,
                type = EventClassifier.classify(article.originalTitle, article.originalSummary),
                publishedAtMillis = article.publishedAtMillis,
                corroborationCount = article.corroborationCount,
                translated = article.translated,
                isNewSinceVisit = lastVisitAt != null && (article.publishedAtMillis ?: 0L) > lastVisitAt,
                clusterId = article.clusterId,
            )
        }
    }

    private fun TerritorySnapshotEntity.toState(changedIds: Set<String>, fromCache: Boolean): TerritoryState {
        val parsed = GeoJsonParser.parseFeatureCollection(geojson, source)
        return TerritoryState(
            snapshotId = snapshotId,
            source = source,
            sourceUrl = "https://deepstatemap.live",
            datetimeLabel = datetimeLabel,
            fetchedAtMillis = fetchedAtMillis,
            geojson = geojson,
            features = parsed.features,
            changedIds = changedIds,
            fromCache = fromCache,
        )
    }

    companion object {
        const val DEEPSTATE_LAST = "https://deepstatemap.live/api/history/last"
    }
}
