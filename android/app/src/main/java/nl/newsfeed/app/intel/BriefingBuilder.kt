package nl.newsfeed.app.intel

import nl.newsfeed.app.data.StoryCluster

data class BriefingSection(
    val regionLabel: String,
    val items: List<BriefingItem>,
)

data class BriefingItem(
    val title: String,
    val sourceCount: Int,
    val sources: List<String>,
    val clusterId: String,
)

object BriefingBuilder {
    fun build(clusters: List<StoryCluster>, maxPerRegion: Int = 3): List<BriefingSection> {
        val grouped = linkedMapOf(
            "Oekraïne" to mutableListOf<StoryCluster>(),
            "Midden-Oosten" to mutableListOf(),
            "Rode Zee" to mutableListOf(),
            "Nederland" to mutableListOf(),
            "Wereld" to mutableListOf(),
        )
        clusters.sortedByDescending { it.sourceCount }.forEach { cluster ->
            val key = when (cluster.regionId) {
                "ukraine" -> "Oekraïne"
                "mideast" -> "Midden-Oosten"
                "redsea" -> "Rode Zee"
                "nl" -> "Nederland"
                else -> "Wereld"
            }
            grouped.getValue(key) += cluster
        }
        return grouped.mapNotNull { (label, items) ->
            val top = items.take(maxPerRegion)
            if (top.isEmpty()) null else BriefingSection(
                regionLabel = label,
                items = top.map { cluster ->
                    BriefingItem(
                        title = cluster.lead.title,
                        sourceCount = cluster.sourceCount,
                        sources = cluster.members.map { it.source }.distinct(),
                        clusterId = cluster.id,
                    )
                },
            )
        }
    }
}
