package nl.newsfeed.app.intel

import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.StoryCluster
import nl.newsfeed.app.map.Gazetteer

object StoryClusterer {
    private val stopwords = setOf(
        "the", "and", "for", "with", "from", "that", "this", "after", "over", "into",
        "een", "van", "het", "de", "voor", "met", "naar", "over", "niet",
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
        val buckets = HashMap<Long, MutableList<Int>>()
        articles.forEachIndexed { index, article ->
            val bucket = (article.publishedAtMillis ?: 0L) / windowMs
            buckets.getOrPut(bucket) { mutableListOf() }.add(index)
            buckets.getOrPut(bucket - 1) { mutableListOf() }
        }

        articles.indices.forEach { i ->
            val bucket = (articles[i].publishedAtMillis ?: 0L) / windowMs
            val candidates = LinkedHashSet<Int>()
            buckets[bucket]?.let(candidates::addAll)
            buckets[bucket - 1]?.let(candidates::addAll)
            buckets[bucket + 1]?.let(candidates::addAll)
            candidates.forEach { j ->
                if (j <= i) return@forEach
                if (!withinWindow(articles[i], articles[j], windowMs)) return@forEach
                val sim = jaccard(tokens[i], tokens[j])
                val samePlace = places[i] != null && places[i]?.name == places[j]?.name
                if (sim >= 0.34 || (sim >= 0.22 && samePlace)) union(i, j)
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

    fun annotate(articles: List<NewsArticle>, clusters: List<StoryCluster> = cluster(articles)): List<NewsArticle> {
        val byId = HashMap<String, StoryCluster>(articles.size)
        clusters.forEach { cluster ->
            cluster.members.forEach { member -> byId[member.id] = cluster }
        }
        return articles.map { article ->
            val cluster = byId[article.id]
            if (cluster == null) article else article.copy(
                clusterId = cluster.id,
                corroborationCount = cluster.sourceCount,
            )
        }
    }
}
