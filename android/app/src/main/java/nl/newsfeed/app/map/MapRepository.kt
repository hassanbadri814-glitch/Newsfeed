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
import kotlin.math.cos
import kotlin.math.sin

data class TerritoryState(
    val snapshotId: String,
    val source: String,
    val sourceUrl: String,
    val datetimeLabel: String?,
    val fetchedAtMillis: Long,
    val geojson: String,
    val split: SplitTerritoryGeoJson,
    val units: List<MapUnit>,
    val stats: TerrainStats,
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
        val parsed = GeoJsonParser.parseFeatureCollection(raw, "Natural Earth").features.map {
            it.copy(kind = "theater-boundary", status = "theater")
        }
        cachedTheaterFeatures = parsed
        return parsed
    }

    suspend fun loadBaseline(): TerritoryState = withContext(Dispatchers.IO) {
        cachedBaseline?.let { return@withContext it }
        val ukraine = context.assets.open("geo/ukraine-baseline.geojson").bufferedReader().use { it.readText() }
        val ukraineParsed = GeoJsonParser.parseFeatureCollection(ukraine, "DeepStateMap")
        val theaterFeatures = loadTheaterFeatures()
        val features = ukraineParsed.features + theaterFeatures
        val state = buildTerritoryState(
            snapshotId = ukraineParsed.snapshotId ?: "baseline",
            source = "DeepStateMap + Natural Earth",
            datetimeLabel = ukraineParsed.datetimeLabel?.trim() ?: "meegeleverde baseline",
            fetchedAtMillis = 0L,
            features = features,
            changedIds = emptySet(),
            deltaOccupiedKm2 = 0.0,
            deltaLiberatedKm2 = 0.0,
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
                .header("User-Agent", "Mozilla/5.0 (Android) Newsfeed/2.1")
                .header("Accept", "application/json")
                .apply { previous?.etag?.let { header("If-None-Match", it) } }
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code == 304 && previous != null) {
                    return@withContext previous.toState(emptySet(), 0.0, 0.0, true)
                }
                if (!response.isSuccessful) {
                    return@withContext previous?.toState(emptySet(), 0.0, 0.0, true) ?: loadBaseline()
                }
                val body = response.body?.readTextLimited(MAX_GEOJSON_BYTES).orEmpty()
                val parsed = GeoJsonParser.parseDeepState(body)
                val theaters = loadTheaterFeatures()
                val rawFeatures = parsed.features + theaters
                val previousFeatures = previous?.let {
                    GeoJsonParser.parseFeatureCollection(it.geojson, it.source).features
                }.orEmpty()
                val diff = TerritorialDiffEngine.diff(previousFeatures, rawFeatures)

                val geojson = GeoJsonParser.toFeatureCollection(rawFeatures)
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

                buildTerritoryState(
                    snapshotId = snapshotId,
                    source = "DeepStateMap",
                    datetimeLabel = parsed.datetimeLabel,
                    fetchedAtMillis = entity.fetchedAtMillis,
                    features = rawFeatures,
                    changedIds = diff.changedIds,
                    deltaOccupiedKm2 = diff.deltaOccupiedKm2,
                    deltaLiberatedKm2 = diff.deltaLiberatedKm2,
                    fromCache = false,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            previous?.toState(emptySet(), 0.0, 0.0, true) ?: loadBaseline()
        }
    }

    suspend fun snapshotAt(id: String): TerritoryState? = withContext(Dispatchers.Default) {
        val entity = database.territorySnapshotDao().get(id) ?: return@withContext null
        entity.toState(emptySet(), 0.0, 0.0, true)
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

        val placeCounts = HashMap<String, Int>()
        val out = ArrayList<MapEvent>(articles.size / 2)
        articles.forEachIndexed { index, raw ->
            val place = places.getOrNull(index) ?: return@forEachIndexed
            val article = annotatedById[raw.id] ?: raw

            // Fan out multiple events at the same city deterministically so icons never pile on top of each other.
            val occurrence = placeCounts.getOrDefault(place.name, 0)
            placeCounts[place.name] = occurrence + 1
            val (jLat, jLon) = applyRadialJitter(place.lat, place.lon, occurrence)

            out += MapEvent(
                id = article.id,
                title = article.title,
                summary = article.summary,
                originalTitle = article.originalTitle,
                originalSummary = article.originalSummary,
                source = article.source,
                link = article.link,
                lat = jLat,
                lon = jLon,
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
        return out.sortedByDescending { it.publishedAtMillis ?: 0L }
    }

    private fun TerritorySnapshotEntity.toState(
        changedIds: Set<String>,
        deltaOccupiedKm2: Double,
        deltaLiberatedKm2: Double,
        fromCache: Boolean,
    ): TerritoryState {
        val parsed = GeoJsonParser.parseFeatureCollection(geojson, source)
        return buildTerritoryState(
            snapshotId = snapshotId,
            source = source,
            datetimeLabel = datetimeLabel,
            fetchedAtMillis = fetchedAtMillis,
            features = parsed.features,
            changedIds = changedIds,
            deltaOccupiedKm2 = deltaOccupiedKm2,
            deltaLiberatedKm2 = deltaLiberatedKm2,
            fromCache = fromCache,
        )
    }

    private fun buildTerritoryState(
        snapshotId: String,
        source: String,
        datetimeLabel: String?,
        fetchedAtMillis: Long,
        features: List<GeoFeature>,
        changedIds: Set<String>,
        deltaOccupiedKm2: Double,
        deltaLiberatedKm2: Double,
        fromCache: Boolean,
    ): TerritoryState {
        val occupied = ArrayList<GeoFeature>()
        val liberated = ArrayList<GeoFeature>()
        val contested = ArrayList<GeoFeature>()
        val attacks = ArrayList<GeoFeature>()
        val changed = ArrayList<GeoFeature>()
        val theaters = ArrayList<GeoFeature>()
        val unitFeatures = ArrayList<GeoFeature>()
        val units = ArrayList<MapUnit>()

        var occKm2 = 0.0
        var libKm2 = 0.0
        var contKm2 = 0.0

        for (f in features) {
            when {
                f.kind == "theater-boundary" || f.status == "theater" -> theaters.add(f)
                f.geometryType == "Point" || f.status == "unit" -> {
                    unitFeatures.add(f)
                    if (f.lat != null && f.lon != null) {
                        units.add(MapUnit(f.id, f.name, f.description, f.lat, f.lon, f.source))
                    }
                }
                f.status == "attack" -> {
                    attacks.add(f)
                    if (f.id in changedIds) changed.add(f)
                }
                f.status == "liberated" -> {
                    liberated.add(f)
                    libKm2 += f.areaKm2
                    if (f.id in changedIds) changed.add(f)
                }
                f.status == "unknown" -> {
                    contested.add(f)
                    contKm2 += f.areaKm2
                    if (f.id in changedIds) changed.add(f)
                }
                else -> {
                    occupied.add(f)
                    occKm2 += f.areaKm2
                    if (f.id in changedIds) changed.add(f)
                }
            }
        }

        val split = SplitTerritoryGeoJson(
            occupied = GeoJsonParser.toFeatureCollection(occupied),
            liberated = GeoJsonParser.toFeatureCollection(liberated),
            contested = GeoJsonParser.toFeatureCollection(contested),
            attacks = GeoJsonParser.toFeatureCollection(attacks),
            changed = GeoJsonParser.toFeatureCollection(changed),
            theaters = GeoJsonParser.toFeatureCollection(theaters),
            units = GeoJsonParser.toFeatureCollection(unitFeatures),
        )
        val stats = TerrainStats(
            occupiedKm2 = occKm2,
            liberatedKm2 = libKm2,
            contestedKm2 = contKm2,
            attackArrowCount = attacks.size,
            unitCount = units.size,
            deltaOccupiedKm2 = deltaOccupiedKm2,
            deltaLiberatedKm2 = deltaLiberatedKm2,
        )
        val combined = GeoJsonParser.toFeatureCollection(features)
        return TerritoryState(
            snapshotId = snapshotId,
            source = source,
            sourceUrl = "https://deepstatemap.live",
            datetimeLabel = datetimeLabel,
            fetchedAtMillis = fetchedAtMillis,
            geojson = combined,
            split = split,
            units = units,
            stats = stats,
            features = features,
            changedIds = changedIds,
            fromCache = fromCache,
        )
    }

    companion object {
        const val DEEPSTATE_LAST = "https://deepstatemap.live/api/history/last"
        const val MAX_GEOJSON_BYTES = 15 * 1024 * 1024
        const val EMPTY_COLLECTION = """{"type":"FeatureCollection","features":[]}"""

        private fun applyRadialJitter(lat: Double, lon: Double, index: Int): Pair<Double, Double> {
            if (index == 0) return lat to lon
            val ring = (index - 1) / 8 + 1
            val angleDeg = ((index - 1) * 45.0) + (ring * 15.0)
            val radiusDeg = 0.045 * ring
            val rad = Math.toRadians(angleDeg)
            val dLat = sin(rad) * radiusDeg
            val dLon = (cos(rad) * radiusDeg) / cos(Math.toRadians(lat)).coerceAtLeast(0.25)
            return (lat + dLat) to (lon + dLon)
        }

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
                                .put("icon", event.type.iconId)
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
