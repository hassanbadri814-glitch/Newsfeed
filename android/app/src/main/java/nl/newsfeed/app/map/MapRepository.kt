package nl.newsfeed.app.map

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.RssClient.Companion.readTextLimited
import nl.newsfeed.app.data.TopicFilter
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
    private var cachedMeTacticalFeatures: List<GeoFeature>? = null

    @Volatile
    private var cachedBaseline: TerritoryState? = null

    /** Metadata-only stream so timeline scrubbing never loads 24 GeoJSON blobs into RAM. */
    fun observeSnapshotMetadata(): Flow<List<TerritorySnapshotMeta>> =
        database.territorySnapshotDao().observeMetadata()

    private fun loadTheaterFeatures(): List<GeoFeature> {
        cachedTheaterFeatures?.let { return it }
        val raw = context.assets.open("geo/theater-boundaries.geojson").bufferedReader().use { it.readText() }
        // Exclude legacy rectangular "Rode Zee theater" box; replaced by accurate sea-bounded mideast-tactical.geojson.
        val parsed = GeoJsonParser.parseFeatureCollection(raw, "Natural Earth").features
            .filterNot { it.name.equals("Rode Zee theater", ignoreCase = true) }
            .map { it.copy(kind = "theater-boundary", status = "theater") }
        cachedTheaterFeatures = parsed
        return parsed
    }

    private fun loadMiddleEastTacticalFeatures(): List<GeoFeature> {
        cachedMeTacticalFeatures?.let { return it }
        val parsed = try {
            val raw = context.assets.open("geo/mideast-tactical.geojson").bufferedReader().use { it.readText() }
            GeoJsonParser.parseFeatureCollection(raw, "OSINT-referentie").features
        } catch (_: Exception) {
            emptyList()
        }
        cachedMeTacticalFeatures = parsed
        return parsed
    }

    suspend fun loadBaseline(): TerritoryState = withContext(Dispatchers.IO) {
        cachedBaseline?.let { return@withContext it }
        val ukraine = context.assets.open("geo/ukraine-baseline.geojson").bufferedReader().use { it.readText() }
        val ukraineParsed = GeoJsonParser.parseFeatureCollection(ukraine, "DeepStateMap")
        val features = ukraineParsed.features + loadTheaterFeatures() + loadMiddleEastTacticalFeatures()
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
                .header("User-Agent", "Mozilla/5.0 (Android) Newsfeed/2.2")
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
                    features = rawFeatures + loadMiddleEastTacticalFeatures(),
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
            val combinedOriginal = "${raw.originalTitle} ${raw.originalSummary}".lowercase()
            if (TopicFilter.isNoise(combinedOriginal)) return@forEachIndexed

            val article = annotatedById[raw.id] ?: raw
            val type = EventClassifier.classify(
                "${article.originalTitle} ${article.title}",
                "${article.originalSummary} ${article.summary}",
            )
            val reliability = SourceReliability.assess(
                sourceName = article.source,
                corroborationCount = article.corroborationCount,
                precision = place.precision,
                hasExactEventType = type != EventType.NEWS,
            )

            // Fan out multiple events at the same location deterministically so icons stay clickable.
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
                subRegionId = place.subRegionId,
                precision = place.precision,
                type = type,
                publishedAtMillis = article.publishedAtMillis,
                corroborationCount = article.corroborationCount,
                translated = article.translated,
                isNewSinceVisit = lastVisitAt != null && (article.publishedAtMillis ?: 0L) > lastVisitAt,
                clusterId = article.clusterId,
                reliabilityScore = reliability.score,
                reliabilityLevel = reliability.level,
                sourceTier = reliability.tier,
                isXSource = reliability.isXSource,
                isVerified = reliability.isVerified,
                sourceLanguage = article.sourceLanguage,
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
        val combinedFeatures = parsed.features
            .filterNot { it.name.equals("Rode Zee theater", ignoreCase = true) } +
            loadMiddleEastTacticalFeatures()
        return buildTerritoryState(
            snapshotId = snapshotId,
            source = source,
            datetimeLabel = datetimeLabel,
            fetchedAtMillis = fetchedAtMillis,
            features = combinedFeatures,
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
        val meZones = ArrayList<GeoFeature>()
        val meLines = ArrayList<GeoFeature>()
        val corridors = ArrayList<GeoFeature>()
        val corridorLabels = ArrayList<GeoFeature>()

        var occKm2 = 0.0
        var libKm2 = 0.0
        var contKm2 = 0.0

        for (f in features) {
            when {
                f.kind == "me-zone" -> meZones.add(f)
                f.kind == "me-line" -> meLines.add(f)
                f.kind == "maritime-corridor" -> corridors.add(f)
                f.kind == "corridor-label" -> corridorLabels.add(f)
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
            meZones = GeoJsonParser.toFeatureCollection(meZones),
            meLines = GeoJsonParser.toFeatureCollection(meLines),
            corridors = GeoJsonParser.toFeatureCollection(corridors),
            corridorLabels = GeoJsonParser.toFeatureCollection(corridorLabels),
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
            val radiusDeg = 0.042 * ring
            val rad = Math.toRadians(angleDeg)
            val dLat = sin(rad) * radiusDeg
            val dLon = (cos(rad) * radiusDeg) / cos(Math.toRadians(lat)).coerceAtLeast(0.25)
            return (lat + dLat) to (lon + dLon)
        }

        fun buildEventsGeoJson(events: List<MapEvent>, nowMillis: Long = System.currentTimeMillis()): String {
            if (events.isEmpty()) return EMPTY_COLLECTION
            val freshThreshold = nowMillis - 6L * 60 * 60 * 1000L
            val dayThreshold = nowMillis - 24L * 60 * 60 * 1000L
            val features = JSONArray()
            for (event in events) {
                val ts = event.publishedAtMillis ?: 0L
                val fresh = if (ts > freshThreshold) 1 else 0
                val ageOpacity = when {
                    ts <= 0L -> 0.85
                    ts > freshThreshold -> 1.0
                    ts > dayThreshold -> 0.88
                    else -> 0.68
                }
                val weight = when {
                    fresh == 1 && event.isVerified -> 1.0
                    fresh == 1 -> 0.88
                    event.isVerified -> 0.78
                    else -> 0.45
                }
                val badge = buildString {
                    if (event.isXSource) append("𝕏 ")
                    if (event.corroborationCount > 1) append("✓${event.corroborationCount}")
                    else if (event.isVerified) append("✓")
                }.trim()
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
                                .put("badge", badge)
                                .put("fresh", fresh)
                                .put("verified", if (event.isVerified) 1 else 0)
                                .put("opacity", ageOpacity)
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
            if (event == null && ringsKm.isEmpty()) return EMPTY_COLLECTION
            val features = JSONArray()
            if (event != null) {
                // Honest location-precision uncertainty ring for the selected incident.
                val uKm = event.precision.uncertaintyRadiusKm
                val uPoints = Geodesic.circlePolygon(event.lat, event.lon, uKm, steps = 48)
                val uCoords = JSONArray()
                for ((lat, lon) in uPoints) uCoords.put(JSONArray().put(lon).put(lat))
                features.put(
                    JSONObject()
                        .put("type", "Feature")
                        .put(
                            "properties",
                            JSONObject()
                                .put("kind", "uncertainty")
                                .put("label", "±${uKm.toInt()} km (${event.precision.labelNl})"),
                        )
                        .put("geometry", JSONObject().put("type", "LineString").put("coordinates", uCoords)),
                )
            }
            if (event != null) {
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
            }
            return JSONObject().put("type", "FeatureCollection").put("features", features).toString()
        }

        fun buildMeasureGeoJson(points: List<Pair<Double, Double>>): String {
            if (points.isEmpty()) return EMPTY_COLLECTION
            val features = JSONArray()
            points.forEachIndexed { idx, (lat, lon) ->
                features.put(
                    JSONObject()
                        .put("type", "Feature")
                        .put("properties", JSONObject().put("kind", "measure-pt").put("idx", idx + 1))
                        .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(lon).put(lat))),
                )
            }
            if (points.size >= 2) {
                val (lat1, lon1) = points[0]
                val (lat2, lon2) = points[1]
                val km = Geodesic.haversineKm(lat1, lon1, lat2, lon2)
                val nm = km / 1.852
                val line = JSONArray()
                    .put(JSONArray().put(lon1).put(lat1))
                    .put(JSONArray().put(lon2).put(lat2))
                features.put(
                    JSONObject()
                        .put("type", "Feature")
                        .put("properties", JSONObject().put("kind", "measure-line"))
                        .put("geometry", JSONObject().put("type", "LineString").put("coordinates", line)),
                )
                val midLat = (lat1 + lat2) / 2.0
                val midLon = (lon1 + lon2) / 2.0
                features.put(
                    JSONObject()
                        .put("type", "Feature")
                        .put(
                            "properties",
                            JSONObject()
                                .put("kind", "measure-label")
                                .put("measureLabel", String.format(java.util.Locale.US, "%.0f km · %.0f nm", km, nm)),
                        )
                        .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(midLon).put(midLat))),
                )
            }
            return JSONObject().put("type", "FeatureCollection").put("features", features).toString()
        }
    }
}
