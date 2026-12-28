package nl.newsfeed.app

import com.google.common.truth.Truth.assertThat
import nl.newsfeed.app.data.FeedCatalog
import nl.newsfeed.app.data.FeedFilter
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.data.TopicFilter
import nl.newsfeed.app.map.EventClassifier
import nl.newsfeed.app.map.EventType
import nl.newsfeed.app.map.Gazetteer
import nl.newsfeed.app.map.LocationPrecision
import nl.newsfeed.app.map.MapEvent
import nl.newsfeed.app.map.MapRegion
import nl.newsfeed.app.map.MapRepository
import nl.newsfeed.app.map.ReliabilityLevel
import nl.newsfeed.app.map.SourceReliability
import nl.newsfeed.app.map.SourceTier
import org.json.JSONObject
import org.junit.Test

class MiddleEastAndYemenMapTest {
    @Test
    fun catalogIncludesVerifiedArabicXAndYemenFeeds() {
        val meNames = FeedCatalog.sourcesFor(NewsCategory.MIDDLE_EAST).map { it.name }
        assertThat(meNames).containsAtLeast(
            "Al Jazeera Arabic",
            "Sky News Arabia",
            "Asharq News",
            "BBC Arabic",
            "France 24 Arabic",
            "DW Arabic",
            "X · Al Jazeera Breaking",
            "X · Al Hadath / Al Arabiya",
            "X · Jemen Frontlinie (AR)",
            "X · Yemen OSINT (EN)",
            "Jemen Oorlogswire (AR)",
            "UKMTO Red Sea Alerts",
            "CENTCOM Wire",
        )
    }

    @Test
    fun arabicYemenAndMiddleEastGeocodingEnforcesSpecificPrecedence() {
        val jabal = Gazetteer.locate("القوات الحكومية تتصدى لمحاولة الحوثي اقتحام تعز من اتجاه جبل صبر")
        assertThat(jabal?.name).isEqualTo("Jabal Sabr")
        assertThat(jabal?.subRegionId).isEqualTo("yemen")
        assertThat(jabal?.precision).isEqualTo(LocationPrecision.EXACT)

        val port = Gazetteer.locate("غارات تستهدف ميناء الحديدة في اليمن")
        assertThat(port?.name).isEqualTo("Hodeidah Port")
        assertThat(port?.precision).isEqualTo(LocationPrecision.EXACT)

        val bab = Gazetteer.locate("الحوثيون يقصفون باب المندب بـ5 صواريخ باليستية")
        assertThat(bab?.name).isEqualTo("Bab al-Mandab")
        assertThat(bab?.regionId).isEqualTo("redsea")
        assertThat(bab?.precision).isEqualTo(LocationPrecision.EXACT)

        val quneitra = Gazetteer.locate("التلفزيون السوري: قصف مدفعي إسرائيلي في ريف القنيطرة")
        assertThat(quneitra?.name).isEqualTo("Quneitra")
        assertThat(quneitra?.subRegionId).isEqualTo("syria")

        val dahieh = Gazetteer.locate("غارة إسرائيلية تستهدف الضاحية الجنوبية في بيروت")
        assertThat(dahieh?.name).isEqualTo("Dahieh")
        assertThat(dahieh?.subRegionId).isEqualTo("lebanon")

        val riyadh = Gazetteer.locate("Houthi Attack Kills Two in Saudi Capital")
        assertThat(riyadh?.name).isEqualTo("Riyadh")
        assertThat(riyadh?.subRegionId).isEqualTo("yemen")
    }

    @Test
    fun egyptianRedSeaTourismDoesNotPolluteConflictMap() {
        val hurghada = "محافظ البحر الأحمر يسلم 28 عقدًا جديدا لتقنين أراضي بالغردقة"
        assertThat(TopicFilter.matches(FeedFilter.MIDDLE_EAST, hurghada, "")).isFalse()
        assertThat(Gazetteer.locate(hurghada)).isNull()
        assertThat(TopicFilter.matches(FeedFilter.WAR, "احذر من أحدث طرق التسول (فيديو صادم)", "")).isFalse()
    }

    @Test
    fun arabicAndEnglishEventClassifierHandlesYemenAndMiddleEast() {
        assertThat(
            EventClassifier.classify("الحوثيون يقصفون باب المندب بـ5 صواريخ باليستية", ""),
        ).isEqualTo(EventType.AIRSTRIKE)

        assertThat(
            EventClassifier.classify("Seven killed in Houthi drone strike on school in Yemen's Taiz", ""),
        ).isEqualTo(EventType.DRONE)

        assertThat(
            EventClassifier.classify("مصادر العربية: القوات الحكومية تتصدى لمحاولة الحوثي اقتحام تعز", ""),
        ).isEqualTo(EventType.DEFENSE)

        assertThat(
            EventClassifier.classify("مقتل 4 فلسطينيين في قصف وإطلاق نار إسرائيلي بقطاع غزة", ""),
        ).isEqualTo(EventType.SHELLING)

        assertThat(
            EventClassifier.classify("Four Intruders Board Bulk Carrier off Yemen, UKMTO Says", ""),
        ).isEqualTo(EventType.MARITIME)
    }

    @Test
    fun reliabilityScoringDistinguishesVerifiedFromSingleRumor() {
        val verified = SourceReliability.assess(
            sourceName = "BBC Arabic",
            corroborationCount = 3,
            precision = LocationPrecision.EXACT,
            hasExactEventType = true,
        )
        assertThat(verified.isVerified).isTrue()
        assertThat(verified.level).isEqualTo(ReliabilityLevel.VERIFIED)
        assertThat(verified.tier).isEqualTo(SourceTier.OFFICIAL)

        val xBreaking = SourceReliability.assess(
            sourceName = "X · Al Jazeera Breaking",
            corroborationCount = 1,
            precision = LocationPrecision.COUNTRY,
            hasExactEventType = false,
        )
        assertThat(xBreaking.isXSource).isTrue()
        assertThat(xBreaking.isVerified).isFalse()
        assertThat(xBreaking.score).isLessThan(verified.score)
    }

    @Test
    fun regionMatchingAndMeasureGeoJsonWorkAccurately() {
        val yemenEvent = MapEvent(
            id = "y1",
            title = "Aanval bij Taiz",
            summary = "",
            originalTitle = "Drone strike in Taiz",
            originalSummary = "",
            source = "X · Al Jazeera Breaking",
            link = "https://x.com/example",
            lat = 13.5789,
            lon = 44.0178,
            placeName = "Taiz",
            regionId = "redsea",
            subRegionId = "yemen",
            precision = LocationPrecision.CITY,
            type = EventType.DRONE,
            publishedAtMillis = System.currentTimeMillis(),
            corroborationCount = 2,
            translated = false,
            isNewSinceVisit = true,
            clusterId = "cy1",
            isXSource = true,
            isVerified = true,
        )
        assertThat(MapRegion.YEMEN.matches(yemenEvent)).isTrue()
        assertThat(MapRegion.RED_SEA.matches(yemenEvent)).isTrue()
        assertThat(MapRegion.MIDDLE_EAST.matches(yemenEvent)).isTrue()
        assertThat(MapRegion.GAZA.matches(yemenEvent)).isFalse()

        val measure = JSONObject(MapRepository.buildMeasureGeoJson(listOf(15.3694 to 44.1910, 24.7136 to 46.6753)))
        assertThat(measure.getJSONArray("features").length()).isEqualTo(4)
        val label = measure.getJSONArray("features").getJSONObject(3).getJSONObject("properties").getString("measureLabel")
        assertThat(label).contains("km")
        assertThat(label).contains("nm")
    }
}
