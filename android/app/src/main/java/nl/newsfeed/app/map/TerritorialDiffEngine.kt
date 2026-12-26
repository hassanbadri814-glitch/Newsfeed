package nl.newsfeed.app.map

data class TerritoryDiff(
    val added: List<GeoFeature>,
    val removed: List<GeoFeature>,
    val changed: List<GeoFeature>,
    val unchanged: List<GeoFeature>,
) {
    val changedIds: Set<String> = (added + changed).map { it.id }.toSet()
}

object TerritorialDiffEngine {
    fun diff(previous: List<GeoFeature>, current: List<GeoFeature>): TerritoryDiff {
        val prevById = previous.associateBy { fingerprint(it) }
        val currById = current.associateBy { fingerprint(it) }
        val added = current.filter { fingerprint(it) !in prevById }
        val removed = previous.filter { fingerprint(it) !in currById }
        val changed = current.filter { feature ->
            val old = prevById[fingerprint(feature)] ?: return@filter false
            old.status != feature.status || old.coordinatesJson != feature.coordinatesJson
        }
        val unchanged = current.filter { feature ->
            val old = prevById[fingerprint(feature)] ?: return@filter false
            old.status == feature.status && old.coordinatesJson == feature.coordinatesJson
        }
        return TerritoryDiff(added, removed, changed, unchanged)
    }

    fun fingerprint(feature: GeoFeature): String =
        "${feature.geometryType}|${feature.name}|${feature.coordinatesJson.hashCode()}"
}
