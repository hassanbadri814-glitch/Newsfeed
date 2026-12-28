package nl.newsfeed.app.map

data class GeoPlace(
    val name: String,
    val lat: Double,
    val lon: Double,
    val regionId: String,
    val aliases: List<String>,
)

object Gazetteer {
    val places: List<GeoPlace> = listOf(
        place("Kyiv", 50.4501, 30.5234, "ukraine", "kyiv", "kiev", "київ"),
        place("Kharkiv", 49.9935, 36.2304, "ukraine", "kharkiv", "kharkov", "харків"),
        place("Odesa", 46.4825, 30.7233, "ukraine", "odesa", "odessa"),
        place("Dnipro", 48.4647, 35.0462, "ukraine", "dnipro", "dnipropetrovsk"),
        place("Zaporizhzhia", 47.8388, 35.1396, "ukraine", "zaporizhzhia", "zaporozhye"),
        place("Donetsk", 48.0159, 37.8028, "ukraine", "donetsk", "donbas", "donbass"),
        place("Luhansk", 48.5740, 39.3078, "ukraine", "luhansk", "lugansk"),
        place("Kherson", 46.6354, 32.6169, "ukraine", "kherson"),
        place("Mykolaiv", 46.9750, 31.9946, "ukraine", "mykolaiv", "nikolaev"),
        place("Sumy", 50.9077, 34.7981, "ukraine", "sumy"),
        place("Kursk", 51.7373, 36.1873, "ukraine", "kursk"),
        place("Crimea", 45.3453, 34.4997, "ukraine", "crimea", "krim"),
        place("Bakhmut", 48.5956, 38.0000, "ukraine", "bakhmut"),
        place("Avdiivka", 48.1399, 37.7426, "ukraine", "avdiivka", "avdijivka"),
        place("Pokrovsk", 48.2820, 37.1750, "ukraine", "pokrovsk"),
        place("Moscow", 55.7558, 37.6173, "ukraine", "moscow", "moskou", "kremlin"),
        place("Gaza", 31.5017, 34.4668, "mideast", "gaza", "rafah", "khan younis"),
        place("Jerusalem", 31.7683, 35.2137, "mideast", "jerusalem", "jeruzalem"),
        place("Tel Aviv", 32.0853, 34.7818, "mideast", "tel aviv"),
        place("Beirut", 33.8938, 35.5018, "mideast", "beirut", "beiroet", "lebanon", "libanon"),
        place("Damascus", 33.5138, 36.2765, "mideast", "damascus", "syria", "syrie", "syrië"),
        place("Aleppo", 36.2021, 37.1343, "mideast", "aleppo"),
        place("Tehran", 35.6892, 51.3890, "mideast", "tehran", "teheran", "iran"),
        place("Baghdad", 33.3152, 44.3661, "mideast", "baghdad", "irak", "iraq"),
        place("Sanaa", 15.3694, 44.1910, "redsea", "sanaa", "yemen", "jemen", "houthi"),
        place("Hodeidah", 14.7978, 42.9545, "redsea", "hodeidah", "hudaydah"),
        place("Red Sea", 20.0, 38.5, "redsea", "red sea", "rode zee", "bab el-mandeb", "bab al-mandab"),
        place("Khartoum", 15.5007, 32.5599, "mideast", "khartoum", "sudan"),
        place("Amsterdam", 52.3676, 4.9041, "nl", "amsterdam"),
        place("Den Haag", 52.0705, 4.3007, "nl", "den haag", "the hague"),
        place("Rotterdam", 51.9244, 4.4777, "nl", "rotterdam"),
        place("Utrecht", 52.0907, 5.1214, "nl", "utrecht"),
        place("Eindhoven", 51.4416, 5.4697, "nl", "eindhoven"),
        place("Brussels", 50.8503, 4.3517, "world", "brussels", "brussel"),
        place("Washington", 38.9072, -77.0369, "world", "washington"),
        place("London", 51.5074, -0.1278, "world", "london", "londen"),
        place("Paris", 48.8566, 2.3522, "world", "paris", "parijs"),
        place("Berlin", 52.5200, 13.4050, "world", "berlin", "berlijn"),
    )

    private data class CompiledPlace(val place: GeoPlace, val regex: Regex)

    private val compiled: List<CompiledPlace> = places.map { p ->
        val terms = (p.aliases + p.name.lowercase())
            .map { it.trim().lowercase() }
            .distinct()
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
        CompiledPlace(p, Regex("""(?<![\p{L}\p{N}])(?:$terms)(?![\p{L}\p{N}])"""))
    }

    fun locate(text: String): GeoPlace? {
        if (text.isBlank()) return null
        val hay = text.lowercase()
        for (entry in compiled) {
            if (entry.regex.containsMatchIn(hay)) return entry.place
        }
        return null
    }

    private fun place(
        name: String,
        lat: Double,
        lon: Double,
        regionId: String,
        vararg aliases: String,
    ) = GeoPlace(name, lat, lon, regionId, aliases.toList())
}
