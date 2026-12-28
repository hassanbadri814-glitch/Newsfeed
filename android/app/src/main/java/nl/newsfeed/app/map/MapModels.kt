package nl.newsfeed.app.map

data class MapEvent(
    val id: String,
    val title: String,
    val summary: String,
    val originalTitle: String,
    val originalSummary: String,
    val source: String,
    val link: String,
    val lat: Double,
    val lon: Double,
    val placeName: String,
    val regionId: String,
    val type: EventType,
    val publishedAtMillis: Long?,
    val corroborationCount: Int,
    val translated: Boolean,
    val isNewSinceVisit: Boolean,
    val clusterId: String?,
    val subRegionId: String = regionId,
    val precision: LocationPrecision = LocationPrecision.CITY,
    val reliabilityScore: Int = 55,
    val reliabilityLevel: ReliabilityLevel = ReliabilityLevel.MEDIUM,
    val sourceTier: SourceTier = SourceTier.MAJOR,
    val isXSource: Boolean = false,
    val isVerified: Boolean = corroborationCount > 1,
    val sourceLanguage: String = "en",
)

data class MapUnit(
    val id: String,
    val name: String,
    val description: String,
    val lat: Double,
    val lon: Double,
    val source: String,
)

data class MapBounds(
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
) {
    fun contains(lat: Double, lon: Double): Boolean =
        lat in south..north && (if (west <= east) lon in west..east else lon >= west || lon <= east)
}

enum class MapTimeWindow(val labelNl: String, val hours: Int?) {
    H6("6u", 6),
    H24("24u", 24),
    H72("72u", 72),
    ALL("Alles", null),
}

data class TerrainStats(
    val occupiedKm2: Double = 0.0,
    val liberatedKm2: Double = 0.0,
    val contestedKm2: Double = 0.0,
    val attackArrowCount: Int = 0,
    val unitCount: Int = 0,
    val deltaOccupiedKm2: Double = 0.0,
    val deltaLiberatedKm2: Double = 0.0,
)

data class SplitTerritoryGeoJson(
    val occupied: String = MapRepository.EMPTY_COLLECTION,
    val liberated: String = MapRepository.EMPTY_COLLECTION,
    val contested: String = MapRepository.EMPTY_COLLECTION,
    val attacks: String = MapRepository.EMPTY_COLLECTION,
    val changed: String = MapRepository.EMPTY_COLLECTION,
    val theaters: String = MapRepository.EMPTY_COLLECTION,
    val units: String = MapRepository.EMPTY_COLLECTION,
    val meZones: String = MapRepository.EMPTY_COLLECTION,
    val meLines: String = MapRepository.EMPTY_COLLECTION,
    val corridors: String = MapRepository.EMPTY_COLLECTION,
    val corridorLabels: String = MapRepository.EMPTY_COLLECTION,
)

enum class MapStyleId(val labelNl: String, val styleUri: String) {
    TACTICAL_DARK("Donker", "https://tiles.openfreemap.org/styles/dark"),
    TERRAIN("Terrein", "asset://geo/style-terrain.json"),
    LIGHT("Licht", "https://tiles.openfreemap.org/styles/positron"),
}

enum class MapRegion(
    val labelNl: String,
    val lat: Double,
    val lon: Double,
    val zoom: Double,
    val filterRegionId: String? = null,
    val filterSubRegionId: String? = null,
) {
    YEMEN("Jemen", 15.1, 44.3, 6.2, filterSubRegionId = "yemen"),
    RED_SEA("Rode Zee", 15.8, 42.2, 5.1, filterRegionId = "redsea"),
    GAZA("Gaza", 31.42, 34.38, 10.0, filterSubRegionId = "gaza"),
    LEBANON("Libanon", 33.65, 35.65, 8.2, filterSubRegionId = "lebanon"),
    SYRIA("Syrië", 34.7, 38.2, 6.3, filterSubRegionId = "syria"),
    IRAN("Iran", 32.5, 52.8, 5.0, filterSubRegionId = "iran"),
    MIDDLE_EAST("Midden-Oosten", 27.5, 42.0, 4.1, filterRegionId = "mideast"),
    UKRAINE("Oekraïne", 48.5, 34.0, 5.5, filterRegionId = "ukraine"),
    DONBAS("Donbas", 48.35, 37.55, 7.6, filterSubRegionId = "donbas"),
    KURSK("Koersk", 51.25, 35.35, 7.8, filterSubRegionId = "kursk"),
    NETHERLANDS("Nederland", 52.2, 5.3, 6.4, filterRegionId = "nl"),
    WORLD("Wereld", 26.0, 32.0, 1.8),
    ;

    fun matches(event: MapEvent): Boolean = when {
        filterSubRegionId != null -> event.subRegionId == filterSubRegionId
        filterRegionId == "mideast" -> event.regionId == "mideast" || event.regionId == "redsea"
        filterRegionId != null -> event.regionId == filterRegionId
        else -> true
    }
}
