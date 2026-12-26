package nl.newsfeed.app.intel

import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.map.Gazetteer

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
    ): List<RegionActivity> {
        val located = articles.map { article ->
            article to Gazetteer.locate("${article.originalTitle} ${article.originalSummary} ${article.title}")
        }
        return regions.map { (id, label) ->
            val relevant = located.mapNotNull { (article, place) ->
                if (place?.regionId == id || (id == "nl" && article.category.id == "nl")) article else null
            }
            val recent = relevant.count { ageHours(it, nowMillis) <= 6.0 }
            val baseline = relevant.count { ageHours(it, nowMillis) <= 24.0 }
            val hourlyRecent = recent / 6.0
            val older = (baseline - recent).coerceAtLeast(0)
            val hourlyBaseline = older / 18.0
            val trend = when {
                hourlyRecent > hourlyBaseline * 1.35 && recent >= 2 -> RegionActivity.Trend.RISING
                hourlyBaseline > 0 && hourlyRecent < hourlyBaseline * 0.65 -> RegionActivity.Trend.FALLING
                else -> RegionActivity.Trend.STABLE
            }
            val spark = (5 downTo 0).map { bucket ->
                val end = nowMillis - bucket * 4 * 60 * 60 * 1000L
                val start = end - 4 * 60 * 60 * 1000L
                relevant.count { article ->
                    val t = article.publishedAtMillis ?: return@count false
                    t in start until end
                }
            }
            RegionActivity(
                regionId = id,
                labelNl = label,
                recent6h = recent,
                baseline24h = baseline,
                hourlyRecent = hourlyRecent,
                hourlyBaseline = hourlyBaseline,
                trend = trend,
                sparkline = spark,
            )
        }
    }

    private fun ageHours(article: NewsArticle, now: Long): Double {
        val t = article.publishedAtMillis ?: return 999.0
        return ((now - t).coerceAtLeast(0L)) / 3_600_000.0
    }
}
