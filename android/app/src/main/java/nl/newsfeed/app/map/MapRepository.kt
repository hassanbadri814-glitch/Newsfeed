package nl.newsfeed.app.map

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.RssClient.Companion.readTextLimited
import nl.newsfeed.app.db.AppDatabase
import nl.newsfeed.app.db.TerritorySnapshotEntity
import nl.newsfeed.app.db.TerritorySnapshotMeta
import nl.newsfeed.app.intel.StoryClusterer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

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
    private val client: OkHttpClient,
) {
    @Volatile
    private var cachedTheaterFeatures: List<GeoFeature>? = null

    @Volatile
    private var cachedBaseline: TerritoryState? = null

    /** Metadata-only stream so timeline scrubbing never loads 24 GeoJSON blobs into RAM. */
    fun observeSnapshotMetadata(): Flow<List<TerritorySnapshotMeta>> =
        database.territorySnapshotDao().observeMetadata()

    private fun loadTheaterFeatures(): List<GeoFeature> {
        cachedTheaterFeatures?.let { return it }
        val raw = context.assets.open("geo/theater-boundaries.geojson").bufferedReader().use { it.readText() }
        val parsed = GeoJsonParser.parseFeatureCollection(raw, "Natural Earth").features
        cachedTheaterFeatures = parsed
        return parsed
    }

    suspend fun loadBaseline(): TerritoryState = withContext(Dispatchers.IO) {
        cachedBaseline?.let { return@withContext it }
        val ukraine = context.assets.open("geo/ukraine-baseline.geojson").bufferedReader().use { it.readText() }
        val ukraineParsed = GeoJsonParser.parseFeatureCollection(ukraine, "DeepStateMap")
        val theaterFeatures = loadTheaterFeatures()
        val features = ukraineParsed.features + theaterFeatures
        val state = TerritoryState(
            snapshotId = ukraineParsed.snapshotId ?: "baseline",
            source = "DeepStateMap + Natural Earth",
            sourceUrl = "https://deepstatemap.live",
            datetimeLabel = ukraineParsed.datetimeLabel?.trim() ?: "meegeleverde baseline",
            fetchedAtMillis = 0L,
            geojson = GeoJsonParser.toFeatureCollection(features),
            features = features,
            changedIds = emptySet(),
            fromCache = true,
        )
        cachedBaseline = state
        state
    }

    suspend fun refreshTerritory(): TerritoryState = withContext(Dispatchers.IO) {
        val previous = database.territorySnapshotDao().latest()
        try {
            val request = Request.Builder()
                .url(DEEPSTATE_LAST)
                .header("User-Agent", "NewsfeedAndroid/2.0")
                .header("Accept", "application/json")
                .apply { previous?.etag?.let { header("If-None-Match", it) } }
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code == 304 && previous != null) {
                    return@withContext previous.toState(changedIds = emptySet(), fromCache = true)
                }
                if (!response.isSuccessful) {
                    return@withContext previous?.toState(emptySet(), true) ?: loadBaseline()
                }
                val body = response.body?.readTextLimited(MAX_GEOJSON_BYTES).orEmpty()
                val parsed = GeoJsonParser.parseDeepState(body)
                val theaters = loadTheaterFeatures()
                val rawFeatures = parsed.features + theaters
                val previousFeatures = previous?.let {
                    GeoJsonParser.parseFeatureCollection(it.geojson, it.source).features
                }.orEmpty()
                val diff = TerritorialDiffEngine.diff(previousFeatures, rawFeatures)

                // Mark changed polygons so MapLibre can highlight territorial shifts in amber.
                val features = if (diff.changedIds.isEmpty()) {
                    rawFeatures
                } else {
                    rawFeatures.map { f ->
                        if (f.id in diff.changedIds) f.copy(status = "changed") else f
                    }
                }
                val geojson = GeoJsonParser.toFeatureCollection(features)
                val snapshotId = parsed.snapshotId ?: System.currentTimeMillis().toString()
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
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            previous?.toState(emptySet(), true) ?: loadBaseline()
        }
    }

    suspend fun snapshotAt(id: String): TerritoryState? = withContext(Dispatchers.Default) {
        val entity = database.territorySnapshotDao().get(id) ?: return@withContext null
        entity.toState(emptySet(), true)
    }

    fun eventsFromArticles(
        articles: List<NewsArticle>,
        lastVisitAt: Long?,
        precomputedPlaces: List<GeoPlace?>? = null,
    ): List<MapEvent> {
        val places = precomputedPlaces ?: articles.map {
            Gazetteer.locate("${it.originalTitle} ${it.originalSummary} ${it.title}")
        }
        val clusters = StoryClusterer.cluster(articles, precomputedPlaces = places)
        val annotatedById = StoryClusterer.annotate(articles, clusters).associateBy { it.id }

        val out = ArrayList<MapEvent>(articles.size / 2)
        articles.forEachIndexed { index, raw ->
            val place = places.getOrNull(index) ?: return@forEachIndexed
            val article = annotatedById[raw.id] ?: raw
            out += MapEvent(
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
        return out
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
        const val MAX_GEOJSON_BYTES = 15 * 1024 * 1024
        const val EMPTY_COLLECTION = """{"type":"FeatureCollection","features":[]}"""

        fun buildEventsGeoJson(events: List<MapEvent>, nowMillis: Long = System.currentTimeMillis()): String {
            if (events.isEmpty()) return EMPTY_COLLECTION
            val freshThreshold = nowMillis - 2L * 60 * 60 * 1000L
            val features = JSONArray()
            for (event in events) {
                val fresh = if ((event.publishedAtMillis ?: 0L) > freshThreshold) 1 else 0
                val weight = when {
                    fresh == 1 && event.corroborationCount > 1 -> 1.0
                    fresh == 1 -> 0.85
                    event.corroborationCount > 1 -> 0.75
                    else -> 0.45
                }
                features.put(
                    JSONObject()
                        .put("type", "Feature")
                        .put(
                            "properties",
                            JSONObject()
                                .put("eventId", event.id)
                                .put("name", event.title)
                                .put("place", event.placeName)
                                .put("type", event.type.name)
                                .put("badge", if (event.corroborationCount > 1) "✓${event.corroborationCount}" else "")
                                .put("fresh", fresh)
                                .put("weight", weight)
                                .put("color", event.type.hexColor),
                        )
                        .put(
                            "geometry",
                            JSONObject()
                                .put("type", "Point")
                                .put("coordinates", JSONArray().put(event.lon).put(event.lat)),
                        ),
                )
            }
            return JSONObject().put("type", "FeatureCollection").put("features", features).toString()
        }

        fun buildRingsGeoJson(event: MapEvent?, ringsKm: List<Int>): String {
            if (event == null || ringsKm.isEmpty()) return EMPTY_COLLECTION
            val features = JSONArray()
            for (km in ringsKm.sorted()) {
                val circlePoints = Geodesic.circlePolygon(event.lat, event.lon, km.toDouble(), steps = 72)
                val coords = JSONArray()
                for ((lat, lon) in circlePoints) {
                    coords.put(JSONArray().put(lon).put(lat))
                }
                features.put(
                    JSONObject()
                        .put("type", "Feature")
                        .put("properties", JSONObject().put("km", km).put("label", "$km km"))
                        .put("geometry", JSONObject().put("type", "LineString").put("coordinates", coords)),
                )
                // Add north label anchor point for crisp ring distance annotation.
                val (nLat, nLon) = Geodesic.destination(event.lat, event.lon, 0.0, km.toDouble())
                features.put(
                    JSONObject()
                        .put("type", "Feature")
                        .put("properties", JSONObject().put("km", km).put("ringLabel", "$km km"))
                        .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(nLon).put(nLat))),
                )
            }
            return JSONObject().put("type", "FeatureCollection").put("features", features).toString()
        }
    }
}
