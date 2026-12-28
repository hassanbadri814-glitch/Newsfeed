package nl.newsfeed.app.map

data class TerritoryDiff(
    val added: List<GeoFeature>,
    val removed: List<GeoFeature>,
    val changed: List<GeoFeature>,
    val unchanged: List<GeoFeature>,
    val deltaOccupiedKm2: Double = 0.0,
    val deltaLiberatedKm2: Double = 0.0,
) {
    val changedIds: Set<String> = (added + changed).map { it.id }.toSet()
}

object TerritorialDiffEngine {
    fun diff(previous: List<GeoFeature>, current: List<GeoFeature>): TerritoryDiff {
        val prevByKey = previous.associateBy { fingerprint(it) }
        val currByKey = current.associateBy { fingerprint(it) }
        val added = current.filter { fingerprint(it) !in prevByKey }
        val removed = previous.filter { fingerprint(it) !in currByKey }
        val changed = current.filter { feature ->
            val old = prevByKey[fingerprint(feature)] ?: return@filter false
            old.status != feature.status || old.coordinatesJson != feature.coordinatesJson
        }
        val unchanged = current.filter { feature ->
            val old = prevByKey[fingerprint(feature)] ?: return@filter false
            old.status == feature.status && old.coordinatesJson == feature.coordinatesJson
        }

        val prevOcc = previous.filter { it.status == "occupied" }.sumOf { it.areaKm2 }
        val currOcc = current.filter { it.status == "occupied" }.sumOf { it.areaKm2 }
        val prevLib = previous.filter { it.status == "liberated" }.sumOf { it.areaKm2 }
        val currLib = current.filter { it.status == "liberated" }.sumOf { it.areaKm2 }

        return TerritoryDiff(
            added = added,
            removed = removed,
            changed = changed,
            unchanged = unchanged,
            deltaOccupiedKm2 = if (previous.isEmpty()) 0.0 else currOcc - prevOcc,
            deltaLiberatedKm2 = if (previous.isEmpty()) 0.0 else currLib - prevLib,
        )
    }

    fun fingerprint(feature: GeoFeature): String =
        "${feature.geometryType}|${feature.name}|${feature.coordinatesJson.hashCode()}"
}
