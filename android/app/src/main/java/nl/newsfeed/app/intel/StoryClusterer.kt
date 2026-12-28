package nl.newsfeed.app.intel

import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.StoryCluster
import nl.newsfeed.app.map.Gazetteer
import nl.newsfeed.app.map.GeoPlace
import kotlin.math.abs

object StoryClusterer {
    private val nonWordRegex = Regex("[^\\p{L}\\p{N}]+")
    private val whitespaceRegex = Regex("\\s+")

    private val stopwords = setOf(
        "the", "and", "for", "with", "from", "that", "this", "after", "over", "into",
        "een", "van", "het", "de", "voor", "met", "naar", "niet",
        "says", "said", "news", "live", "update",
    )

    fun cluster(
        articles: List<NewsArticle>,
        windowMs: Long = 18 * 60 * 60 * 1000L,
        precomputedPlaces: List<GeoPlace?>? = null,
    ): List<StoryCluster> {
        if (articles.isEmpty()) return emptyList()
        val n = articles.size
        val parent = IntArray(n) { it }
        val rank = IntArray(n)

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
            if (pa == pb) return
            when {
                rank[pa] < rank[pb] -> parent[pa] = pb
                rank[pa] > rank[pb] -> parent[pb] = pa
                else -> {
                    parent[pb] = pa
                    rank[pa]++
                }
            }
        }

        val tokens = Array(n) { idx ->
            val a = articles[idx]
            tokenize("${a.originalTitle} ${a.originalSummary}")
        }
        val places = Array(n) { idx ->
            if (precomputedPlaces != null && idx < precomputedPlaces.size) {
                precomputedPlaces[idx]
            } else {
                val a = articles[idx]
                Gazetteer.locate("${a.originalTitle} ${a.originalSummary}")
            }
        }

        // Inverted token index shrinks candidate pairs dramatically compared to full O(N^2) scans.
        val tokenIndex = HashMap<String, MutableList<Int>>(n * 4)
        for (i in 0 until n) {
            for (token in tokens[i]) {
                tokenIndex.getOrPut(token) { ArrayList(4) }.add(i)
            }
        }

        val seenPairs = HashSet<Long>()
        val neighborCount = IntArray(n)
        for (i in 0 until n) {
            val ti = tokens[i]
            if (ti.isEmpty()) continue
            val placeI = places[i]?.name
            for (token in ti) {
                val postings = tokenIndex[token] ?: continue
                // Skip overly common tokens that appear in >25% of articles.
                if (postings.size > maxOf(24, n / 4)) continue
                for (j in postings) {
                    if (j <= i) continue
                    val pairKey = (i.toLong() shl 32) or (j.toLong() and 0xFFFFFFFFL)
                    if (!seenPairs.add(pairKey)) continue
                    if (!withinWindow(articles[i], articles[j], windowMs)) continue
                    val sim = jaccard(ti, tokens[j])
                    val samePlace = placeI != null && placeI == places[j]?.name
                    if (sim >= 0.34 || (sim >= 0.22 && samePlace)) {
                        union(i, j)
                        neighborCount[i]++
                        neighborCount[j]++
                    }
                }
            }
        }

        val grouped = HashMap<Int, MutableList<Int>>()
        for (i in 0 until n) {
            grouped.getOrPut(find(i)) { ArrayList(2) }.add(i)
        }

        return grouped.values.map { indexes ->
            val members = indexes
                .map { articles[it] }
                .sortedByDescending { it.publishedAtMillis ?: 0L }
            val leadIndex = indexes.maxWith(
                compareBy<Int> { neighborCount[it] }
                    .thenBy { if (!articles[it].imageUrl.isNullOrBlank()) 1 else 0 }
                    .thenBy { articles[it].publishedAtMillis ?: 0L },
            )
            val lead = articles[leadIndex]
            val sourcesCount = members.mapTo(HashSet()) { it.source }.size
            val place = indexes.firstNotNullOfOrNull { places[it] }
            val idSeed = members.map { it.id }.sorted().joinToString("|")
            val clusterId = "c-" + idSeed.hashCode().toUInt().toString(16)
            StoryCluster(
                id = clusterId,
                lead = lead.copy(clusterId = clusterId, corroborationCount = sourcesCount),
                members = members.map { it.copy(clusterId = clusterId, corroborationCount = sourcesCount) },
                sourceCount = sourcesCount,
                locationName = place?.name,
                regionId = place?.regionId,
            )
        }.sortedWith(
            compareByDescending<StoryCluster> { it.sourceCount }
                .thenByDescending { it.lead.publishedAtMillis ?: 0L },
        )
    }

    fun tokenize(text: String): Set<String> {
        if (text.isBlank()) return emptySet()
        val normalized = nonWordRegex.replace(text.lowercase(), " ")
        val parts = whitespaceRegex.split(normalized)
        val result = HashSet<String>(parts.size)
        for (part in parts) {
            if (part.length >= 4 && part !in stopwords) {
                result.add(part)
            }
        }
        return result
    }

    /** Zero-allocation Jaccard similarity over two token sets. */
    fun jaccard(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val small = if (a.size <= b.size) a else b
        val large = if (a.size <= b.size) b else a
        var intersection = 0
        for (item in small) {
            if (item in large) intersection++
        }
        val union = a.size + b.size - intersection
        return if (union == 0) 0.0 else intersection.toDouble() / union.toDouble()
    }

    private fun withinWindow(a: NewsArticle, b: NewsArticle, windowMs: Long): Boolean {
        val ta = a.publishedAtMillis ?: return true
        val tb = b.publishedAtMillis ?: return true
        return abs(ta - tb) <= windowMs
    }

    fun annotate(
        articles: List<NewsArticle>,
        clusters: List<StoryCluster> = cluster(articles),
    ): List<NewsArticle> {
        val byId = HashMap<String, StoryCluster>(articles.size)
        for (cluster in clusters) {
            for (member in cluster.members) {
                byId[member.id] = cluster
            }
        }
        return articles.map { article ->
            val cluster = byId[article.id]
            if (cluster == null) {
                article
            } else {
                article.copy(
                    clusterId = cluster.id,
                    corroborationCount = cluster.sourceCount,
                )
            }
        }
    }
}
