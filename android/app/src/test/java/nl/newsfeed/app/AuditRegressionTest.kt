package nl.newsfeed.app

import com.google.common.truth.Truth.assertThat
import nl.newsfeed.app.data.ArticleDeduplicator
import nl.newsfeed.app.data.FeedParser
import nl.newsfeed.app.data.HtmlText
import nl.newsfeed.app.intel.StoryClusterer
import nl.newsfeed.app.map.EventType
import nl.newsfeed.app.map.Gazetteer
import nl.newsfeed.app.map.MapEvent
import nl.newsfeed.app.map.MapRepository
import org.json.JSONObject
import org.junit.Test

class AuditRegressionTest {
    @Test
    fun feedParserExtractsMediaContentImage() {
        val xml = """
            <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
              <channel>
                <item>
                  <title>Testbericht</title>
                  <link>https://example.com/item1</link>
                  <description>Korte samenvatting</description>
                  <media:content url="https://cdn.example.com/photo.jpg" type="image/jpeg" />
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val items = FeedParser.parse(xml)
        assertThat(items).hasSize(1)
        assertThat(items.first().imageUrl).isEqualTo("https://cdn.example.com/photo.jpg")
    }

    @Test
    fun feedParserIgnoresXmlComments() {
        val xml = """
            <rss version="2.0">
              <channel>
                <item>
                  <title>Kop<!-- geheim commentaar --></title>
                  <link>https://example.com/item2</link>
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val items = FeedParser.parse(xml)
        assertThat(items.first().title).isEqualTo("Kop")
    }

    @Test
    fun htmlTextDecodesSurrogatePairEmoji() {
        val result = HtmlText.strip("Nieuws &#x1F6A8; update &amp; meer")
        assertThat(result).contains("🚨")
        assertThat(result).contains("&")
    }

    @Test
    fun deduplicatorPreservesSignificantQueryParamsButStripsTracking() {
        val a = ArticleDeduplicator.normalizeLink("https://example.com/news?id=101&utm_source=rss")
        val b = ArticleDeduplicator.normalizeLink("https://example.com/news?id=202&utm_source=rss")
        val c = ArticleDeduplicator.normalizeLink("https://example.com/news?id=101&fbclid=abc")
        assertThat(a).isNotEqualTo(b)
        assertThat(a).isEqualTo(c)
    }

    @Test
    fun gazetteerAvoidsSubstringFalsePositives() {
        assertThat(Gazetteer.locate("Een waar mirakel in de sport")).isNull()
        assertThat(Gazetteer.locate("Overleg over situatie in Irak")).isNotNull()
        assertThat(Gazetteer.locate("Overleg over situatie in Irak")?.name).isEqualTo("Baghdad")
    }

    @Test
    fun zeroAllocJaccardMatchesExpectedScore() {
        val score = StoryClusterer.jaccard(setOf("kyiv", "drone", "strike"), setOf("kyiv", "strike", "night"))
        assertThat(score).isWithin(0.001).of(0.5)
    }

    @Test
    fun mapGeoJsonBuildersEmitValidFeatureCollections() {
        val event = MapEvent(
            id = "e1",
            title = "Melding bij Kyiv",
            summary = "Test",
            originalTitle = "Report near Kyiv",
            originalSummary = "Test",
            source = "Reuters",
            link = "https://example.com/1",
            lat = 50.45,
            lon = 30.52,
            placeName = "Kyiv",
            regionId = "ukraine",
            type = EventType.AIRSTRIKE,
            publishedAtMillis = System.currentTimeMillis(),
            corroborationCount = 3,
            translated = true,
            isNewSinceVisit = true,
            clusterId = "c1",
        )
        val eventsJson = JSONObject(MapRepository.buildEventsGeoJson(listOf(event)))
        assertThat(eventsJson.getJSONArray("features").length()).isEqualTo(1)
        assertThat(
            eventsJson.getJSONArray("features").getJSONObject(0).getJSONObject("properties").getString("badge"),
        ).isEqualTo("✓3")

        val ringsJson = JSONObject(MapRepository.buildRingsGeoJson(event, listOf(50, 150)))
        // 2 rings * (1 LineString + 1 north label Point) = 4 features
        assertThat(ringsJson.getJSONArray("features").length()).isEqualTo(4)
    }
}
