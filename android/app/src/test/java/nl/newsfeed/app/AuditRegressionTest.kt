package nl.newsfeed.app

import com.google.common.truth.Truth.assertThat
import nl.newsfeed.app.data.ArticleDeduplicator
import nl.newsfeed.app.data.FeedParser
import nl.newsfeed.app.data.HtmlText
import nl.newsfeed.app.intel.StoryClusterer
import nl.newsfeed.app.map.EventClassifier
import nl.newsfeed.app.map.EventType
import nl.newsfeed.app.map.Gazetteer
import nl.newsfeed.app.map.GeoJsonParser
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
    fun gazetteerAvoidsSubstringFalsePositivesAndCoversFrontline() {
        assertThat(Gazetteer.locate("Een waar mirakel in de sport")).isNull()
        assertThat(Gazetteer.locate("Overleg over situatie in Irak")?.name).isEqualTo("Baghdad")
        assertThat(Gazetteer.locate("Heavy shelling near Pokrovsk")?.name).isEqualTo("Pokrovsk")
        assertThat(Gazetteer.locate("Fighting reported in Sudzha")?.name).isEqualTo("Sudzha")
    }

    @Test
    fun zeroAllocJaccardMatchesExpectedScore() {
        val score = StoryClusterer.jaccard(setOf("kyiv", "drone", "strike"), setOf("kyiv", "strike", "night"))
        assertThat(score).isWithin(0.001).of(0.5)
    }

    @Test
    fun tacticalEventClassifierDistinguishesDroneDefenseOffensive() {
        assertThat(EventClassifier.classify("Shahed drone attack hits Odesa", "")).isEqualTo(EventType.DRONE)
        assertThat(EventClassifier.classify("Air defense shot down 12 missiles", "")).isEqualTo(EventType.DEFENSE)
        assertThat(EventClassifier.classify("Ukrainian offensive advances near Kursk", "")).isEqualTo(EventType.OFFENSIVE)
        assertThat(EventClassifier.classify("Artillery shelling reported near Kurakhove", "")).isEqualTo(EventType.SHELLING)
    }

    @Test
    fun deepStateStatusesLabelsAndAreaAreParsedAccurately() {
        val sample = """
            {"id":1,"datetime":"28.12 o 22:00","map":{"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"name":"ОРДЛО /// CADR and CALR /// geoJSON.territories.ordlo"},
               "geometry":{"type":"Polygon","coordinates":[[[37.0,48.0,0],[38.0,48.0,0],[38.0,49.0,0],[37.0,49.0,0],[37.0,48.0,0]]]}},
              {"type":"Feature","properties":{"name":"Напрямок удару /// Direction of attack /// geoJSON.status.attack_direction"},
               "geometry":{"type":"Polygon","coordinates":[[[37.1,48.1,0],[37.2,48.1,0],[37.2,48.2,0],[37.1,48.1,0]]]}},
              {"type":"Feature","properties":{"name":"Звільнено /// Liberated /// geoJSON.status.dismissed"},
               "geometry":{"type":"Polygon","coordinates":[[[36.0,49.0,0],[36.1,49.0,0],[36.1,49.1,0],[36.0,49.0,0]]]}},
              {"type":"Feature","properties":{"name":"Крейсер Москва /// Russian cruiser Moskva /// geoJSON.moskow_cruiser"},
               "geometry":{"type":"Point","coordinates":[30.92,45.18,0]}}
            ]}}
        """.trimIndent()
        val parsed = GeoJsonParser.parseDeepState(sample)
        assertThat(parsed.features).hasSize(4)
        assertThat(parsed.features[0].status).isEqualTo("occupied")
        assertThat(parsed.features[0].name).isEqualTo("ORDLO (bezet sinds 2014)")
        assertThat(parsed.features[0].areaKm2).isGreaterThan(5000.0)
        assertThat(parsed.features[0].coordinatesJson).doesNotContain(",0]")
        assertThat(parsed.features[1].status).isEqualTo("attack")
        assertThat(parsed.features[2].status).isEqualTo("liberated")
        assertThat(parsed.features[3].status).isEqualTo("unit")
        assertThat(parsed.features[3].lat).isWithin(0.01).of(45.18)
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
        val props = eventsJson.getJSONArray("features").getJSONObject(0).getJSONObject("properties")
        assertThat(props.getString("badge")).isEqualTo("✓3")
        assertThat(props.getString("icon")).isEqualTo("icon-airstrike")

        val ringsJson = JSONObject(MapRepository.buildRingsGeoJson(event, listOf(50, 150)))
        assertThat(ringsJson.getJSONArray("features").length()).isEqualTo(5)
    }
}
