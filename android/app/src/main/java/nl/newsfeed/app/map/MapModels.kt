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

enum class MapStyleId(val labelNl: String, val styleUri: String) {
    TACTICAL_DARK("Tactisch Donker", "https://tiles.openfreemap.org/styles/dark"),
    TERRAIN("Terrein", "asset://geo/style-terrain.json"),
    LIGHT("Licht", "https://tiles.openfreemap.org/styles/positron"),
}

enum class MapRegion(
    val labelNl: String,
    val lat: Double,
    val lon: Double,
    val zoom: Double,
) {
    UKRAINE("Oekraïne", 48.4, 31.2, 5.4),
    MIDDLE_EAST("Midden-Oosten", 31.5, 35.0, 5.6),
    RED_SEA("Rode Zee", 20.0, 38.5, 4.8),
    NETHERLANDS("Nederland", 52.2, 5.3, 6.4),
    WORLD("Wereld", 25.0, 20.0, 1.6),
}
