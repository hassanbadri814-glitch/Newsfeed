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
        // Ukraine — frontline & key strategic cities (specific towns BEFORE broad oblast names)
        place("Pokrovsk", 48.2820, 37.1750, "ukraine", "pokrovsk", "покровськ"),
        place("Kurakhove", 47.9889, 37.2797, "ukraine", "kurakhove", "курахове"),
        place("Toretsk", 48.3975, 37.8489, "ukraine", "toretsk", "торецьк"),
        place("Chasiv Yar", 48.5906, 37.8506, "ukraine", "chasiv yar", "часов яр", "часів яр"),
        place("Vuhledar", 47.7819, 37.2489, "ukraine", "vuhledar", "ugledar", "вугледар"),
        place("Avdiivka", 48.1399, 37.7426, "ukraine", "avdiivka", "avdijivka", "авдіївка"),
        place("Bakhmut", 48.5956, 38.0000, "ukraine", "bakhmut", "бахмут"),
        place("Vovchansk", 50.2896, 36.9422, "ukraine", "vovchansk", "вовчанськ"),
        place("Kupiansk", 49.7133, 37.6164, "ukraine", "kupiansk", "kupyansk", "куп'янськ"),
        place("Lyman", 48.9854, 37.8012, "ukraine", "lyman", "лиман"),
        place("Siversk", 48.8672, 38.1066, "ukraine", "siversk", "сіверськ"),
        place("Kramatorsk", 48.7390, 37.5844, "ukraine", "kramatorsk", "краматорськ"),
        place("Sloviansk", 48.8531, 37.6064, "ukraine", "sloviansk", "slovyansk", "слов'янськ"),
        place("Robotyne", 47.4494, 35.8397, "ukraine", "robotyne", "роботине"),
        place("Tokmak", 47.2528, 35.7064, "ukraine", "tokmak", "токмак"),
        place("Melitopol", 46.8489, 35.3653, "ukraine", "melitopol", "мелітополь"),
        place("Mariupol", 47.0971, 37.5434, "ukraine", "mariupol", "маріуполь"),
        place("Berdiansk", 46.7559, 36.7987, "ukraine", "berdiansk", "berdyansk", "бердянськ"),
        place("Krynky", 46.7376, 33.0819, "ukraine", "krynky", "кринки"),
        place("Enerhodar", 47.4989, 34.6558, "ukraine", "enerhodar", "енергодар", "znpp"),
        place("Sevastopol", 44.6167, 33.5254, "ukraine", "sevastopol", "севастополь"),
        place("Kerch", 45.3573, 36.4683, "ukraine", "kerch", "керч", "kerch bridge", "crimean bridge"),
        place("Kyiv", 50.4501, 30.5234, "ukraine", "kyiv", "kiev", "київ"),
        place("Kharkiv", 49.9935, 36.2304, "ukraine", "kharkiv", "kharkov", "харків"),
        place("Odesa", 46.4825, 30.7233, "ukraine", "odesa", "odessa", "одеса"),
        place("Dnipro", 48.4647, 35.0462, "ukraine", "dnipro", "dnipropetrovsk", "дніпро"),
        place("Kryvyi Rih", 47.9105, 33.3918, "ukraine", "kryvyi rih", "krivoy rog", "кривий ріг"),
        place("Zaporizhzhia", 47.8388, 35.1396, "ukraine", "zaporizhzhia", "zaporozhye", "запоріжжя"),
        place("Mykolaiv", 46.9750, 31.9946, "ukraine", "mykolaiv", "nikolaev", "миколаїв"),
        place("Kherson", 46.6354, 32.6169, "ukraine", "kherson", "херсон"),
        place("Poltava", 49.5883, 34.5514, "ukraine", "poltava", "полтава"),
        place("Sumy", 50.9077, 34.7981, "ukraine", "sumy", "суми"),
        place("Chernihiv", 51.4982, 31.2893, "ukraine", "chernihiv", "чернігів"),
        place("Lviv", 49.8397, 24.0297, "ukraine", "lviv", "лемберг", "львів"),
        place("Vinnytsia", 49.2331, 28.4682, "ukraine", "vinnytsia", "вінниця"),
        place("Donetsk", 48.0159, 37.8028, "ukraine", "donetsk", "donbas", "donbass", "донецьк"),
        place("Luhansk", 48.5740, 39.3078, "ukraine", "luhansk", "lugansk", "луганськ"),
        place("Crimea", 45.3453, 34.4997, "ukraine", "crimea", "krim", "крим"),
        // Russia border / strategic strike targets
        place("Sudzha", 51.1903, 35.2708, "ukraine", "sudzha", "суджа"),
        place("Belgorod", 50.5957, 36.5872, "ukraine", "belgorod", "бєлгород"),
        place("Kursk", 51.7373, 36.1873, "ukraine", "kursk", "курськ"),
        place("Bryansk", 53.2436, 34.3634, "ukraine", "bryansk", "брянськ"),
        place("Voronezh", 51.6608, 39.2003, "ukraine", "voronezh", "воронеж"),
        place("Rostov", 47.2357, 39.7015, "ukraine", "rostov", "ростов"),
        place("Taganrog", 47.2362, 38.8969, "ukraine", "taganrog", "таганрог"),
        place("Novorossiysk", 44.7239, 37.7687, "ukraine", "novorossiysk", "новоросійськ"),
        place("Engels", 51.4831, 46.2089, "ukraine", "engels", "енгельс"),
        place("Kazan", 55.7963, 49.1088, "ukraine", "kazan"),
        place("Moscow", 55.7558, 37.6173, "ukraine", "moscow", "moskou", "kremlin"),
        place("Ukraine", 49.0275, 31.4828, "ukraine", "ukraine", "oekraïne", "oekraine", "ukrainian"),

        // Middle East — Gaza, Israel, Lebanon, Syria, Iran, Iraq, Sudan
        place("Rafah", 31.2969, 34.2435, "mideast", "rafah"),
        place("Khan Younis", 31.3462, 34.3063, "mideast", "khan younis", "khan yunis"),
        place("Jabalia", 31.5281, 34.4831, "mideast", "jabalia", "jabalya"),
        place("Deir al-Balah", 31.4171, 34.3518, "mideast", "deir al-balah", "nuseirat"),
        place("Gaza", 31.5017, 34.4668, "mideast", "gaza", "gaza strip", "gazastrook"),
        place("West Bank", 31.9522, 35.2332, "mideast", "west bank", "westelijke jordaanoever", "jenin", "nablus", "tulkarm"),
        place("Jerusalem", 31.7683, 35.2137, "mideast", "jerusalem", "jeruzalem"),
        place("Tel Aviv", 32.0853, 34.7818, "mideast", "tel aviv"),
        place("Haifa", 32.7940, 34.9896, "mideast", "haifa"),
        place("Beirut", 33.8938, 35.5018, "mideast", "beirut", "beiroet", "dahieh"),
        place("Tyre", 33.2704, 35.2038, "mideast", "tyre", "sour", "nabatieh"),
        place("Baalbek", 34.0058, 36.2181, "mideast", "baalbek", "bekaa"),
        place("Lebanon", 33.8547, 35.8623, "mideast", "lebanon", "libanon", "hezbollah"),
        place("Aleppo", 36.2021, 37.1343, "mideast", "aleppo"),
        place("Idlib", 35.9306, 36.6339, "mideast", "idlib"),
        place("Homs", 34.7324, 36.7137, "mideast", "homs", "hama"),
        place("Latakia", 35.5138, 35.7831, "mideast", "latakia", "tartus"),
        place("Damascus", 33.5138, 36.2765, "mideast", "damascus", "syria", "syrie", "syrië"),
        place("Isfahan", 32.6546, 51.6680, "mideast", "isfahan", "natanz"),
        place("Bandar Abbas", 27.1832, 56.2666, "mideast", "bandar abbas", "hormuz"),
        place("Tehran", 35.6892, 51.3890, "mideast", "tehran", "teheran", "iran"),
        place("Baghdad", 33.3152, 44.3661, "mideast", "baghdad", "irak", "iraq", "erbil"),
        place("Khartoum", 15.5007, 32.5599, "mideast", "khartoum", "sudan", "soedan", "el fasher", "darfur"),

        // Red Sea & Yemen
        place("Hodeidah", 14.7978, 42.9545, "redsea", "hodeidah", "hudaydah"),
        place("Sanaa", 15.3694, 44.1910, "redsea", "sanaa", "yemen", "jemen", "houthi", "houthis"),
        place("Aden", 12.7855, 45.0187, "redsea", "aden", "gulf of aden"),
        place("Bab al-Mandab", 12.5833, 43.3333, "redsea", "bab al-mandab", "bab el-mandeb"),
        place("Red Sea", 20.0, 38.5, "redsea", "red sea", "rode zee"),

        // Netherlands & World hubs
        place("Amsterdam", 52.3676, 4.9041, "nl", "amsterdam"),
        place("Den Haag", 52.0705, 4.3007, "nl", "den haag", "the hague"),
        place("Rotterdam", 51.9244, 4.4777, "nl", "rotterdam"),
        place("Utrecht", 52.0907, 5.1214, "nl", "utrecht"),
        place("Eindhoven", 51.4416, 5.4697, "nl", "eindhoven"),
        place("Brussels", 50.8503, 4.3517, "world", "brussels", "brussel", "nato", "navo"),
        place("Washington", 38.9072, -77.0369, "world", "washington", "pentagon"),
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
