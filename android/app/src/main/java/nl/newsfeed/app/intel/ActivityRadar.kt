package nl.newsfeed.app.intel

import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.map.Gazetteer
import nl.newsfeed.app.map.GeoPlace

data class RegionActivity(
    val regionId: String,
    val labelNl: String,
    val recent6h: Int,
    val baseline24h: Int,
    val hourlyRecent: Double,
    val hourlyBaseline: Double,
    val trend: Trend,
    val sparkline: List<Int>,
) {
    enum class Trend { RISING, STABLE, FALLING }
}

object ActivityRadar {
    val regions = listOf(
        "ukraine" to "Oekraïne",
        "mideast" to "Midden-Oosten",
        "redsea" to "Rode Zee",
        "nl" to "Nederland",
    )

    fun compute(
        articles: List<NewsArticle>,
        nowMillis: Long = System.currentTimeMillis(),
        precomputedPlaces: List<GeoPlace?>? = null,
    ): List<RegionActivity> {
        val located = articles.mapIndexed { index, article ->
            val place = if (precomputedPlaces != null && index < precomputedPlaces.size) {
                precomputedPlaces[index]
            } else {
                Gazetteer.locate("${article.originalTitle} ${article.originalSummary} ${article.title}")
            }
            article to place
        }
        return regions.map { (id, label) ->
            val spark = IntArray(6)
            var recent = 0
            var baseline = 0
            for ((article, place) in located) {
                val matches = place?.regionId == id || (id == "nl" && article.category.id == "nl")
                if (!matches) continue
                val t = article.publishedAtMillis ?: continue
                val ageMs = (nowMillis - t).coerceAtLeast(0L)
                val hours = ageMs / 3_600_000.0
                if (hours <= 6.0) recent++
                if (hours <= 24.0) {
                    baseline++
                    val bucketFromEnd = (ageMs / (4L * 3_600_000L)).toInt()
                    if (bucketFromEnd in 0..5) {
                        spark[5 - bucketFromEnd]++
                    }
                }
            }
            val hourlyRecent = recent / 6.0
            val older = (baseline - recent).coerceAtLeast(0)
            val hourlyBaseline = older / 18.0
            val trend = when {
                hourlyRecent > hourlyBaseline * 1.35 && recent >= 2 -> RegionActivity.Trend.RISING
                hourlyBaseline > 0 && hourlyRecent < hourlyBaseline * 0.65 -> RegionActivity.Trend.FALLING
                else -> RegionActivity.Trend.STABLE
            }
            RegionActivity(
                regionId = id,
                labelNl = label,
                recent6h = recent,
                baseline24h = baseline,
                hourlyRecent = hourlyRecent,
                hourlyBaseline = hourlyBaseline,
                trend = trend,
                sparkline = spark.toList(),
            )
        }
    }
}
