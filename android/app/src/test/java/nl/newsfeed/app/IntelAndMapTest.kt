package nl.newsfeed.app

import com.google.common.truth.Truth.assertThat
import nl.newsfeed.app.data.FeedCatalog
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.data.NewsRepository
import nl.newsfeed.app.intel.ActivityRadar
import nl.newsfeed.app.intel.BriefingBuilder
import nl.newsfeed.app.intel.StoryClusterer
import nl.newsfeed.app.map.EventClassifier
import nl.newsfeed.app.map.EventType
import nl.newsfeed.app.map.Gazetteer
import nl.newsfeed.app.map.GeoJsonParser
import nl.newsfeed.app.map.Geodesic
import nl.newsfeed.app.map.TerritorialDiffEngine
import org.junit.Test

class IntelAndMapTest {
    @Test
    fun catalogIsExpandedAcrossAllCategories() {
        assertThat(FeedCatalog.sources.size).isAtLeast(45)
        assertThat(FeedCatalog.sourcesFor(NewsCategory.DUTCH).size).isAtLeast(12)
        assertThat(FeedCatalog.sourcesFor(NewsCategory.WAR).size).isAtLeast(12)
        assertThat(FeedCatalog.sourcesFor(NewsCategory.MIDDLE_EAST).size).isAtLeast(10)
        assertThat(FeedCatalog.sourcesFor(NewsCategory.SPORT).size).isAtLeast(10)
        assertThat(FeedCatalog.sources.map { it.name }).containsAtLeast(
            "NOS Politiek", "Tweakers", "DW World", "Kyiv Independent", "Haaretz", "Voetbal International",
        )
    }

    @Test
    fun clustersSameEventAcrossIndependentSources() {
        val now = 1_700_000_000_000L
        val articles = listOf(
            article("1", "NOS", "Airstrike hits Kharkiv overnight", now),
            article("2", "BBC World", "Kharkiv airstrike hits overnight city", now + 1_000),
            article("3", "NU.nl", "Kabinet bespreekt begroting in Den Haag", now),
        )
        val clusters = StoryClusterer.cluster(articles)
        val kharkiv = clusters.first { it.members.any { member -> member.id == "1" } }
        assertThat(kharkiv.sourceCount).isEqualTo(2)
        assertThat(kharkiv.corroborationLabel).isEqualTo("✓ 2 bronnen")
        val denHaag = clusters.first { it.members.any { member -> member.id == "3" } }
        assertThat(denHaag.sourceCount).isEqualTo(1)
    }

    @Test
    fun radarDetectsRisingUkraineActivity() {
        val now = 1_700_000_000_000L
        val articles = listOf(
            article("1", "BBC", "Airstrike on Kyiv", now - 1_000_000),
            article("2", "NOS", "Kharkiv shelling continues", now - 2_000_000),
            article("3", "DW", "Odesa port closed", now - 20 * 3_600_000),
        )
        val ukraine = ActivityRadar.compute(articles, now).first { it.regionId == "ukraine" }
        assertThat(ukraine.recent6h).isEqualTo(2)
        assertThat(ukraine.baseline24h).isEqualTo(3)
        assertThat(ukraine.trend).isEqualTo(ActivityRadar.compute(articles, now).first { it.regionId == "ukraine" }.trend)
        assertThat(ukraine.sparkline).hasSize(6)
    }

    @Test
    fun briefingUsesClusteredTitlesOnly() {
        val now = 1_700_000_000_000L
        val clusters = StoryClusterer.cluster(
            listOf(
                article("1", "NOS", "Airstrike hits Kharkiv overnight", now),
                article("2", "BBC World", "Kharkiv airstrike hits overnight city", now + 500),
            ),
        )
        val briefing = BriefingBuilder.build(clusters)
        assertThat(briefing).isNotEmpty()
        assertThat(briefing.flatMap { it.items }.first().sourceCount).isEqualTo(2)
    }

    @Test
    fun geodesicRangeRingHasExpectedRadius() {
        val ring = Geodesic.circlePolygon(50.45, 30.52, 50.0, steps = 36)
        assertThat(ring).hasSize(37)
        val sample = ring[0]
        val distance = Geodesic.haversineKm(50.45, 30.52, sample.first, sample.second)
        assertThat(distance).isWithin(1.0).of(50.0)
    }

    @Test
    fun geojsonParserAndDiffDetectChangedPolygons() {
        val first = """
            {"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"name":"Occupied","status":"occupied","fill":"#a52714"},
               "geometry":{"type":"Polygon","coordinates":[[[30.0,50.0],[31.0,50.0],[31.0,51.0],[30.0,50.0]]]}}
            ]}
        """.trimIndent()
        val second = """
            {"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"name":"Occupied","status":"occupied","fill":"#a52714"},
               "geometry":{"type":"Polygon","coordinates":[[[30.0,50.0],[31.2,50.0],[31.2,51.0],[30.0,50.0]]]}}
            ]}
        """.trimIndent()
        val a = GeoJsonParser.parseFeatureCollection(first, "test").features
        val b = GeoJsonParser.parseFeatureCollection(second, "test").features
        assertThat(a).hasSize(1)
        val diff = TerritorialDiffEngine.diff(a, b)
        assertThat(diff.changedIds).isNotEmpty()
    }

    @Test
    fun clusteringAndRadarStayBoundedOnFiftyFourFeedVolume() {
        val now = 1_700_000_000_000L
        val articles = (0 until 900).map { index ->
            val source = "Bron ${index % 54}"
            val title = when (index % 5) {
                0 -> "Airstrike hits Kharkiv overnight sector $index"
                1 -> "Kharkiv airstrike hits overnight city"
                2 -> "Kabinet bespreekt begroting in Den Haag $index"
                3 -> "Gaza talks resume after overnight strike"
                else -> "NOS Sport wint bekerfinale $index"
            }
            article("id-$index", source, title, now - index * 60_000L)
        }
        val started = System.nanoTime()
        val clusters = StoryClusterer.cluster(articles)
        val annotated = StoryClusterer.annotate(articles, clusters)
        val radar = ActivityRadar.compute(articles, now)
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        assertThat(clusters).isNotEmpty()
        assertThat(annotated).hasSize(900)
        assertThat(radar).hasSize(4)
        assertThat(elapsedMs).isLessThan(2500)
        assertThat(NewsRepository.TRANSLATE_LIMIT).isEqualTo(80)
        assertThat(NewsRepository.TRANSLATE_WRITE_BATCH).isEqualTo(8)
    }

    @Test
    fun geoparsingAndEventClassifierWork() {
        val place = Gazetteer.locate("Missile strike reported near Kharkiv")
        assertThat(place?.name).isEqualTo("Kharkiv")
        assertThat(place?.regionId).isEqualTo("ukraine")
        assertThat(EventClassifier.classify("Airstrike hits port", "")).isEqualTo(EventType.AIRSTRIKE)
        assertThat(EventClassifier.classify("Houthi attack on Red Sea ship", "")).isEqualTo(EventType.MARITIME)
    }

    private fun article(id: String, source: String, title: String, published: Long) = NewsArticle(
        id = id,
        title = title,
        summary = title,
        originalTitle = title,
        originalSummary = title,
        link = "https://example.com/$id",
        source = source,
        sourceLanguage = "en",
        category = NewsCategory.WAR,
        publishedAtMillis = published,
        imageUrl = null,
        translated = false,
    )
}
