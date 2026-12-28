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
)

data class MapUnit(
    val id: String,
    val name: String,
    val description: String,
    val lat: Double,
    val lon: Double,
    val source: String,
)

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
) {
    UKRAINE("Oekraïne", 48.5, 34.0, 5.5),
    DONBAS("Donbas", 48.35, 37.55, 7.6),
    KURSK("Koersk", 51.25, 35.35, 7.8),
    MIDDLE_EAST("Midden-Oosten", 31.8, 35.2, 5.7),
    RED_SEA("Rode Zee", 16.5, 41.5, 5.0),
    NETHERLANDS("Nederland", 52.2, 5.3, 6.4),
    WORLD("Wereld", 28.0, 22.0, 1.8),
}
