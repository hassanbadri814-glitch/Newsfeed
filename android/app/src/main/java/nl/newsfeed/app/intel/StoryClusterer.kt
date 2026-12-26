package nl.newsfeed.app.intel

import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.StoryCluster
import nl.newsfeed.app.map.Gazetteer
import kotlin.math.max

object StoryClusterer {
    private val stopwords = setOf(
        "the", "and", "for", "with", "from", "that", "this", "after", "over", "into",
        "een", "van", "het", "de", "een", "voor", "met", "naar", "over", "niet",
        "says", "said", "news", "live", "update",
    )

    fun cluster(articles: List<NewsArticle>, windowMs: Long = 18 * 60 * 60 * 1000L): List<StoryCluster> {
        if (articles.isEmpty()) return emptyList()
        val parent = IntArray(articles.size) { it }
        fun find(i: Int): Int {
            var x = i
            while (parent[x] != x) {
                parent[x] = parent[parent[x]]
                x = parent[x]
            }
            return x
        }
        fun union(a: Int, b: Int) {
            val pa = find(a)
            val pb = find(b)
            if (pa != pb) parent[pb] = pa
        }

        val tokens = articles.map { tokenize("${it.originalTitle} ${it.originalSummary}") }
        val places = articles.map { Gazetteer.locate("${it.originalTitle} ${it.originalSummary}") }

        for (i in articles.indices) {
            for (j in i + 1 until articles.size) {
                if (!withinWindow(articles[i], articles[j], windowMs)) continue
                val sim = jaccard(tokens[i], tokens[j])
                val samePlace = places[i] != null && places[i]?.name == places[j]?.name
                val related = sim >= 0.34 || (sim >= 0.22 && samePlace)
                if (related) union(i, j)
            }
        }

        return articles.indices
            .groupBy { find(it) }
            .values
            .map { indexes ->
                val members = indexes.map { articles[it] }
                    .sortedByDescending { it.publishedAtMillis ?: 0L }
                val lead = members.maxWith(
                    compareBy<NewsArticle> { it.corroborationCount }
                        .thenBy { it.publishedAtMillis ?: 0L },
                )
                val sources = members.map { it.source }.toSet()
                val place = members.firstNotNullOfOrNull {
                    Gazetteer.locate("${it.originalTitle} ${it.originalSummary}")
                }
                val clusterId = "c-" + members.map { it.id }.sorted().joinToString("|").hashCode().toUInt().toString(16)
                StoryCluster(
                    id = clusterId,
                    lead = lead.copy(clusterId = clusterId, corroborationCount = sources.size),
                    members = members.map { it.copy(clusterId = clusterId, corroborationCount = sources.size) },
                    sourceCount = sources.size,
                    locationName = place?.name,
                    regionId = place?.regionId,
                )
            }
            .sortedWith(
                compareByDescending<StoryCluster> { it.sourceCount }
                    .thenByDescending { it.lead.publishedAtMillis ?: 0L },
            )
    }

    fun tokenize(text: String): Set<String> =
        text.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 4 && it !in stopwords }
            .toSet()

    fun jaccard(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val inter = a.intersect(b).size.toDouble()
        val union = a.union(b).size.toDouble()
        return if (union == 0.0) 0.0 else inter / union
    }

    private fun withinWindow(a: NewsArticle, b: NewsArticle, windowMs: Long): Boolean {
        val ta = a.publishedAtMillis ?: return true
        val tb = b.publishedAtMillis ?: return true
        return kotlin.math.abs(ta - tb) <= windowMs
    }

    fun annotate(articles: List<NewsArticle>): List<NewsArticle> {
        val clusters = cluster(articles)
        val byId = clusters.flatMap { cluster ->
            cluster.members.map { it.id to cluster }
        }.toMap()
        return articles.map { article ->
            val cluster = byId[article.id]
            if (cluster == null) article else article.copy(
                clusterId = cluster.id,
                corroborationCount = cluster.sourceCount,
            )
        }
    }

    fun leadStories(articles: List<NewsArticle>): List<NewsArticle> {
        val clusters = cluster(articles)
        val seen = mutableSetOf<String>()
        val leads = mutableListOf<NewsArticle>()
        clusters.sortedByDescending { it.lead.publishedAtMillis ?: 0L }.forEach { cluster ->
            if (seen.add(cluster.id)) leads += cluster.lead
        }
        articles.forEach { article ->
            if (article.clusterId == null && seen.add(article.id)) leads += article
        }
        return leads.sortedByDescending { it.publishedAtMillis ?: 0L }
    }
}
