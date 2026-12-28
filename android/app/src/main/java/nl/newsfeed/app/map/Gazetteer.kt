package nl.newsfeed.app.map

/**
 * Spatial precision classification for every geolocated incident.
 * Shown directly on map sheets and optionally as subtle uncertainty rings.
 */
enum class LocationPrecision(
    val labelNl: String,
    val uncertaintyRadiusKm: Double,
    val scoreBonus: Int,
) {
    EXACT("Exact / wijk", 12.0, 22),
    CITY("Stad", 22.0, 15),
    REGION("Regio / zee", 65.0, 6),
    COUNTRY("Land (globaal)", 130.0, 0),
}

data class GeoPlace(
    val name: String,
    val lat: Double,
    val lon: Double,
    val regionId: String,
    val aliases: List<String>,
    val precision: LocationPrecision = LocationPrecision.CITY,
    val subRegionId: String = regionId,
)

object Gazetteer {
    private val egyptRedSeaResortNoise = arrayOf(
        "الغردقة", "hurghada", "مرسى علم", "marsa alam", "شرم الشيخ", "sharm el-sheikh",
        "محافظ البحر الأحمر", "تقنين أراضي",
    )

    val places: List<GeoPlace> = listOf(
        // ============================================================
        // UKRAINE — frontline & key strategic cities (specific BEFORE broad)
        // ============================================================
        place("Pokrovsk", 48.2820, 37.1750, "ukraine", LocationPrecision.EXACT, "donbas", "pokrovsk", "покровськ"),
        place("Kurakhove", 47.9889, 37.2797, "ukraine", LocationPrecision.EXACT, "donbas", "kurakhove", "курахове"),
        place("Toretsk", 48.3975, 37.8489, "ukraine", LocationPrecision.EXACT, "donbas", "toretsk", "торецьк"),
        place("Chasiv Yar", 48.5906, 37.8506, "ukraine", LocationPrecision.EXACT, "donbas", "chasiv yar", "часов яр", "часів яр"),
        place("Vuhledar", 47.7819, 37.2489, "ukraine", LocationPrecision.EXACT, "donbas", "vuhledar", "ugledar", "вугледар"),
        place("Avdiivka", 48.1399, 37.7426, "ukraine", LocationPrecision.EXACT, "donbas", "avdiivka", "avdijivka", "авдіївка"),
        place("Bakhmut", 48.5956, 38.0000, "ukraine", LocationPrecision.EXACT, "donbas", "bakhmut", "бахмут"),
        place("Vovchansk", 50.2896, 36.9422, "ukraine", LocationPrecision.EXACT, "ukraine", "vovchansk", "вовчанськ"),
        place("Kupiansk", 49.7133, 37.6164, "ukraine", LocationPrecision.EXACT, "donbas", "kupiansk", "kupyansk", "куп'янськ"),
        place("Lyman", 48.9854, 37.8012, "ukraine", LocationPrecision.EXACT, "donbas", "lyman", "лиман"),
        place("Siversk", 48.8672, 38.1066, "ukraine", LocationPrecision.EXACT, "donbas", "siversk", "сіверськ"),
        place("Kramatorsk", 48.7390, 37.5844, "ukraine", LocationPrecision.CITY, "donbas", "kramatorsk", "краматорськ"),
        place("Sloviansk", 48.8531, 37.6064, "ukraine", LocationPrecision.CITY, "donbas", "sloviansk", "slovyansk", "слов'янськ"),
        place("Robotyne", 47.4494, 35.8397, "ukraine", LocationPrecision.EXACT, "ukraine", "robotyne", "роботине"),
        place("Tokmak", 47.2528, 35.7064, "ukraine", LocationPrecision.EXACT, "ukraine", "tokmak", "токмак"),
        place("Melitopol", 46.8489, 35.3653, "ukraine", LocationPrecision.CITY, "ukraine", "melitopol", "мелітополь"),
        place("Mariupol", 47.0971, 37.5434, "ukraine", LocationPrecision.CITY, "donbas", "mariupol", "маріуполь"),
        place("Berdiansk", 46.7559, 36.7987, "ukraine", LocationPrecision.CITY, "ukraine", "berdiansk", "berdyansk", "бердянськ"),
        place("Krynky", 46.7376, 33.0819, "ukraine", LocationPrecision.EXACT, "ukraine", "krynky", "кринки"),
        place("Enerhodar", 47.4989, 34.6558, "ukraine", LocationPrecision.EXACT, "ukraine", "enerhodar", "енергодар", "znpp"),
        place("Sevastopol", 44.6167, 33.5254, "ukraine", LocationPrecision.CITY, "ukraine", "sevastopol", "севастополь"),
        place("Kerch", 45.3573, 36.4683, "ukraine", LocationPrecision.EXACT, "ukraine", "kerch", "керч", "kerch bridge", "crimean bridge"),
        place("Kyiv", 50.4501, 30.5234, "ukraine", LocationPrecision.CITY, "ukraine", "kyiv", "kiev", "київ", "كييف"),
        place("Kharkiv", 49.9935, 36.2304, "ukraine", LocationPrecision.CITY, "ukraine", "kharkiv", "kharkov", "харків", "خاركيف"),
        place("Odesa", 46.4825, 30.7233, "ukraine", LocationPrecision.CITY, "ukraine", "odesa", "odessa", "одеса", "أوديسا"),
        place("Dnipro", 48.4647, 35.0462, "ukraine", LocationPrecision.CITY, "ukraine", "dnipro", "dnipropetrovsk", "дніпро"),
        place("Kryvyi Rih", 47.9105, 33.3918, "ukraine", LocationPrecision.CITY, "ukraine", "kryvyi rih", "krivoy rog", "кривий ріг"),
        place("Zaporizhzhia", 47.8388, 35.1396, "ukraine", LocationPrecision.CITY, "ukraine", "zaporizhzhia", "zaporozhye", "запоріжжя"),
        place("Mykolaiv", 46.9750, 31.9946, "ukraine", LocationPrecision.CITY, "ukraine", "mykolaiv", "nikolaev", "миколаїв"),
        place("Kherson", 46.6354, 32.6169, "ukraine", LocationPrecision.CITY, "ukraine", "kherson", "херсон"),
        place("Poltava", 49.5883, 34.5514, "ukraine", LocationPrecision.CITY, "ukraine", "poltava", "полтава"),
        place("Sumy", 50.9077, 34.7981, "ukraine", LocationPrecision.CITY, "kursk", "sumy", "суми"),
        place("Chernihiv", 51.4982, 31.2893, "ukraine", LocationPrecision.CITY, "ukraine", "chernihiv", "чернігів"),
        place("Lviv", 49.8397, 24.0297, "ukraine", LocationPrecision.CITY, "ukraine", "lviv", "лемберг", "львів"),
        place("Vinnytsia", 49.2331, 28.4682, "ukraine", LocationPrecision.CITY, "ukraine", "vinnytsia", "вінниця"),
        place("Donetsk", 48.0159, 37.8028, "ukraine", LocationPrecision.REGION, "donbas", "donetsk", "donbas", "donbass", "донецьк", "دونيتسك"),
        place("Luhansk", 48.5740, 39.3078, "ukraine", LocationPrecision.REGION, "donbas", "luhansk", "lugansk", "луганськ"),
        place("Crimea", 45.3453, 34.4997, "ukraine", LocationPrecision.REGION, "ukraine", "crimea", "krim", "крим", "القرم"),
        // Russia border / strategic strike targets
        place("Sudzha", 51.1903, 35.2708, "ukraine", LocationPrecision.EXACT, "kursk", "sudzha", "суджа"),
        place("Belgorod", 50.5957, 36.5872, "ukraine", LocationPrecision.CITY, "kursk", "belgorod", "бєлгород"),
        place("Kursk", 51.7373, 36.1873, "ukraine", LocationPrecision.CITY, "kursk", "kursk", "курськ", "كورسك"),
        place("Bryansk", 53.2436, 34.3634, "ukraine", LocationPrecision.CITY, "ukraine", "bryansk", "брянськ"),
        place("Voronezh", 51.6608, 39.2003, "ukraine", LocationPrecision.CITY, "ukraine", "voronezh", "воронеж"),
        place("Rostov", 47.2357, 39.7015, "ukraine", LocationPrecision.CITY, "ukraine", "rostov", "ростов"),
        place("Taganrog", 47.2362, 38.8969, "ukraine", LocationPrecision.CITY, "ukraine", "taganrog", "таганрог"),
        place("Novorossiysk", 44.7239, 37.7687, "ukraine", LocationPrecision.CITY, "ukraine", "novorossiysk", "новоросійськ"),
        place("Engels", 51.4831, 46.2089, "ukraine", LocationPrecision.EXACT, "ukraine", "engels", "енгельс"),
        place("Kazan", 55.7963, 49.1088, "ukraine", LocationPrecision.CITY, "ukraine", "kazan"),
        place("Moscow", 55.7558, 37.6173, "ukraine", LocationPrecision.CITY, "ukraine", "moscow", "moskou", "kremlin", "موسكو"),
        place("Ukraine", 49.0275, 31.4828, "ukraine", LocationPrecision.COUNTRY, "ukraine", "ukraine", "oekraïne", "oekraine", "ukrainian", "أوكرانيا", "الأوكراني"),

        // ============================================================
        // YEMEN, HOUTHIS & RED SEA — ultra-granular bilingual (EN/AR)
        // Ordered strictly specific district/front/port -> city -> region -> country!
        // ============================================================
        place("Jabal Sabr", 13.5240, 44.0390, "redsea", LocationPrecision.EXACT, "yemen", "jabal sabr", "jebel sabr", "جبل صبر"),
        place("Al-Maqatirah", 13.1900, 44.3200, "redsea", LocationPrecision.EXACT, "yemen", "maqatirah", "tur al-bahah", "المقاطرة", "طور الباحة"),
        place("Ras Isa", 15.1340, 42.6950, "redsea", LocationPrecision.EXACT, "yemen", "ras isa", "رأس عيسى"),
        place("Hodeidah Port", 14.8390, 42.9310, "redsea", LocationPrecision.EXACT, "yemen", "hodeidah port", "hudaydah port", "ميناء الحديدة"),
        place("Al-Salif", 15.3080, 42.6710, "redsea", LocationPrecision.EXACT, "yemen", "al-salif", "salif", "الصليف"),
        place("Mocha", 13.3170, 43.2500, "redsea", LocationPrecision.EXACT, "yemen", "mocha", "al-mukha", "المخا"),
        place("Perim Island", 12.6520, 43.4210, "redsea", LocationPrecision.EXACT, "redsea", "perim", "mayun", "جزيرة ميون", "ميون"),
        place("Sanaa Airport", 15.4763, 44.2197, "redsea", LocationPrecision.EXACT, "yemen", "sanaa airport", "مطار صنعاء"),
        place("Al-Anad Base", 13.1780, 44.7650, "redsea", LocationPrecision.EXACT, "yemen", "al-anad", "قاعدة العند", "العند"),
        place("Bab al-Mandab", 12.5833, 43.3333, "redsea", LocationPrecision.EXACT, "redsea", "bab al-mandab", "bab el-mandeb", "bab al mandab", "باب المندب"),
        place("Hodeidah", 14.7978, 42.9545, "redsea", LocationPrecision.CITY, "yemen", "hodeidah", "hudaydah", "al-hudaydah", "الحديدة"),
        place("Taiz", 13.5789, 44.0178, "redsea", LocationPrecision.CITY, "yemen", "taiz", "ta'izz", "تعز"),
        place("Marib", 15.4622, 45.3258, "redsea", LocationPrecision.CITY, "yemen", "marib", "ma'rib", "مأرب"),
        place("Saada", 16.9402, 43.7639, "redsea", LocationPrecision.CITY, "yemen", "saada", "sa'dah", "صعدة"),
        place("Sanaa", 15.3694, 44.1910, "redsea", LocationPrecision.CITY, "yemen", "sanaa", "sana'a", "صنعاء"),
        place("Aden", 12.7855, 45.0187, "redsea", LocationPrecision.CITY, "yemen", "aden", "عدن"),
        place("Gulf of Aden", 12.3500, 47.0000, "redsea", LocationPrecision.REGION, "redsea", "gulf of aden", "خليج عدن"),
        place("Hajjah", 15.6943, 43.6050, "redsea", LocationPrecision.CITY, "yemen", "hajjah", "حجة"),
        place("Amran", 15.6594, 43.9439, "redsea", LocationPrecision.CITY, "yemen", "amran", "عمران"),
        place("Dhamar", 14.5426, 44.4051, "redsea", LocationPrecision.CITY, "yemen", "dhamar", "ذمار"),
        place("Ibb", 13.9759, 44.1709, "redsea", LocationPrecision.CITY, "yemen", "ibb", "إب"),
        place("Al-Bayda", 13.9852, 45.5727, "redsea", LocationPrecision.CITY, "yemen", "al-bayda", "bayda", "البيضاء"),
        place("Mukalla", 14.5425, 49.1242, "redsea", LocationPrecision.CITY, "yemen", "mukalla", "المكلا"),
        place("Al-Jawf", 16.2000, 45.5000, "redsea", LocationPrecision.REGION, "yemen", "al-jawf", "jawf", "الجوف"),
        place("Lahij", 13.0567, 44.8819, "redsea", LocationPrecision.REGION, "yemen", "lahij", "lahj", "لحج"),
        place("Shabwah", 14.5300, 46.8300, "redsea", LocationPrecision.REGION, "yemen", "shabwa", "shabwah", "شبوة"),
        place("Hadhramaut", 15.9000, 49.0000, "redsea", LocationPrecision.REGION, "yemen", "hadhramaut", "hadramout", "حضرموت"),
        place("Socotra", 12.4634, 53.8237, "redsea", LocationPrecision.REGION, "yemen", "socotra", "سقطرى"),
        place("Djibouti", 11.5721, 43.1456, "redsea", LocationPrecision.CITY, "redsea", "djibouti", "جيبوتي"),
        // Saudi Arabia — cross-border missile/drone theater
        place("Jazan", 16.8892, 42.5511, "redsea", LocationPrecision.CITY, "yemen", "jazan", "jizan", "جازان", "جيزان"),
        place("Najran", 17.4933, 44.1277, "redsea", LocationPrecision.CITY, "yemen", "najran", "نجران"),
        place("Abha", 18.2164, 42.5053, "redsea", LocationPrecision.CITY, "yemen", "abha", "khamis mushait", "أبها", "خميس مشيط"),
        place("Yanbu", 24.0895, 38.0618, "redsea", LocationPrecision.CITY, "redsea", "yanbu", "ينبع"),
        place("Jeddah", 21.4858, 39.1925, "redsea", LocationPrecision.CITY, "redsea", "jeddah", "جدة"),
        place("Riyadh", 24.7136, 46.6753, "mideast", LocationPrecision.CITY, "yemen", "riyadh", "riaad", "saudi capital", "الرياض"),
        place("Red Sea", 17.5000, 40.2000, "redsea", LocationPrecision.REGION, "redsea", "red sea", "rode zee", "البحر الأحمر"),
        place("Yemen", 15.1000, 44.4000, "redsea", LocationPrecision.COUNTRY, "yemen", "yemen", "yemeni", "jemen", "houthi", "houthis", "اليمن", "اليمني", "الحوثي", "الحوثيين", "أنصار الله"),

        // ============================================================
        // GAZA, ISRAEL & WEST BANK (EN/NL/AR)
        // ============================================================
        place("Beit Hanoun", 31.5356, 34.5353, "mideast", LocationPrecision.EXACT, "gaza", "beit hanoun", "بيت حانون"),
        place("Beit Lahia", 31.5464, 34.4951, "mideast", LocationPrecision.EXACT, "gaza", "beit lahia", "beit lahiya", "بيت لاهيا"),
        place("Jabalia", 31.5281, 34.4831, "mideast", LocationPrecision.EXACT, "gaza", "jabalia", "jabalya", "جباليا"),
        place("Shujaiya", 31.4986, 34.4775, "mideast", LocationPrecision.EXACT, "gaza", "shujaiya", "shuja'iyya", "الشجاعية"),
        place("Zeitoun", 31.4850, 34.4620, "mideast", LocationPrecision.EXACT, "gaza", "zeitoun", "الزيتون"),
        place("Netzarim", 31.4660, 34.4110, "mideast", LocationPrecision.EXACT, "gaza", "netzarim", "نتساريم"),
        place("Nuseirat", 31.4480, 34.3920, "mideast", LocationPrecision.EXACT, "gaza", "nuseirat", "النصيرات"),
        place("Deir al-Balah", 31.4171, 34.3518, "mideast", LocationPrecision.EXACT, "gaza", "deir al-balah", "دير البلح"),
        place("Al-Mawasi", 31.3450, 34.2520, "mideast", LocationPrecision.EXACT, "gaza", "al-mawasi", "mawasi", "المواصي"),
        place("Khan Younis", 31.3462, 34.3063, "mideast", LocationPrecision.EXACT, "gaza", "khan younis", "khan yunis", "خان يونس"),
        place("Rafah", 31.2969, 34.2435, "mideast", LocationPrecision.EXACT, "gaza", "rafah", "رفح"),
        place("Gaza", 31.5017, 34.4668, "mideast", LocationPrecision.CITY, "gaza", "gaza", "gaza strip", "gazastrook", "غزة", "قطاع غزة"),
        place("Jenin", 32.4610, 35.2999, "mideast", LocationPrecision.CITY, "gaza", "jenin", "جنين"),
        place("Nablus", 32.2211, 35.2544, "mideast", LocationPrecision.CITY, "gaza", "nablus", "نابلس"),
        place("Tulkarm", 32.3104, 35.0286, "mideast", LocationPrecision.CITY, "gaza", "tulkarm", "طولكرم"),
        place("Hebron", 31.5326, 35.0998, "mideast", LocationPrecision.CITY, "gaza", "hebron", "الخليل"),
        place("Ramallah", 31.9038, 35.2034, "mideast", LocationPrecision.CITY, "gaza", "ramallah", "رام الله"),
        place("West Bank", 31.9522, 35.2332, "mideast", LocationPrecision.REGION, "gaza", "west bank", "westelijke jordaanoever", "الضفة الغربية"),
        place("Sderot", 31.5250, 34.5950, "mideast", LocationPrecision.EXACT, "gaza", "sderot", "سديروت"),
        place("Ashkelon", 31.6688, 34.5743, "mideast", LocationPrecision.CITY, "gaza", "ashkelon", "عسقلان"),
        place("Eilat", 29.5577, 34.9519, "mideast", LocationPrecision.CITY, "redsea", "eilat", "إيلات"),
        place("Kiryat Shmona", 33.2073, 35.5721, "mideast", LocationPrecision.EXACT, "lebanon", "kiryat shmona", "metula", "كريات شمونة", "المطلة"),
        place("Golan Heights", 33.0000, 35.7500, "mideast", LocationPrecision.REGION, "syria", "golan", "golan heights", "الجولان"),
        place("Beersheba", 31.2530, 34.7915, "mideast", LocationPrecision.CITY, "gaza", "beersheba", "بئر السبع"),
        place("Jerusalem", 31.7683, 35.2137, "mideast", LocationPrecision.CITY, "gaza", "jerusalem", "jeruzalem", "القدس"),
        place("Tel Aviv", 32.0853, 34.7818, "mideast", LocationPrecision.CITY, "gaza", "tel aviv", "تل أبيب"),
        place("Haifa", 32.7940, 34.9896, "mideast", LocationPrecision.CITY, "lebanon", "haifa", "حيفا"),

        // ============================================================
        // LEBANON (EN/NL/AR)
        // ============================================================
        place("Dahieh", 33.8505, 35.5070, "mideast", LocationPrecision.EXACT, "lebanon", "dahieh", "الضاحية الجنوبية", "الضاحية"),
        place("Beirut Airport", 33.8209, 35.4884, "mideast", LocationPrecision.EXACT, "lebanon", "beirut airport", "مطار بيروت"),
        place("Beirut", 33.8938, 35.5018, "mideast", LocationPrecision.CITY, "lebanon", "beirut", "beiroet", "بيروت"),
        place("Marjayoun", 33.3600, 35.5910, "mideast", LocationPrecision.EXACT, "lebanon", "marjayoun", "litani", "مرجعيون", "الليطاني"),
        place("Nabatieh", 33.3772, 35.4839, "mideast", LocationPrecision.EXACT, "lebanon", "nabatieh", "النبطية"),
        place("Sidon", 33.5631, 35.3689, "mideast", LocationPrecision.CITY, "lebanon", "sidon", "saida", "صيدا"),
        place("Tyre", 33.2704, 35.2038, "mideast", LocationPrecision.CITY, "lebanon", "tyre", "sour", "صور"),
        place("Baalbek", 34.0058, 36.2181, "mideast", LocationPrecision.CITY, "lebanon", "baalbek", "bekaa", "بعلبك", "البقاع"),
        place("Lebanon", 33.8547, 35.8623, "mideast", LocationPrecision.COUNTRY, "lebanon", "lebanon", "libanon", "hezbollah", "لبنان", "حزب الله"),

        // ============================================================
        // SYRIA (EN/NL/AR)
        // ============================================================
        place("Quneitra", 33.1258, 35.8246, "mideast", LocationPrecision.EXACT, "syria", "quneitra", "القنيطرة"),
        place("Daraa", 32.6189, 36.1021, "mideast", LocationPrecision.CITY, "syria", "daraa", "درعا"),
        place("Sweida", 32.7089, 36.5695, "mideast", LocationPrecision.CITY, "syria", "sweida", "suwayda", "السويداء"),
        place("Deir ez-Zor", 35.3359, 40.1408, "mideast", LocationPrecision.CITY, "syria", "deir ez-zor", "deir ezzor", "دير الزور"),
        place("Palmyra", 34.5503, 38.2840, "mideast", LocationPrecision.CITY, "syria", "palmyra", "تدمر"),
        place("Raqqa", 35.9500, 39.0167, "mideast", LocationPrecision.CITY, "syria", "raqqa", "الرقة"),
        place("Hasakah", 36.5000, 40.7500, "mideast", LocationPrecision.CITY, "syria", "hasakah", "kobani", "الحسكة", "كوباني"),
        place("Aleppo", 36.2021, 37.1343, "mideast", LocationPrecision.CITY, "syria", "aleppo", "حلب"),
        place("Idlib", 35.9306, 36.6339, "mideast", LocationPrecision.CITY, "syria", "idlib", "إدلب"),
        place("Hama", 35.1318, 36.7578, "mideast", LocationPrecision.CITY, "syria", "hama", "حماة"),
        place("Homs", 34.7324, 36.7137, "mideast", LocationPrecision.CITY, "syria", "homs", "حمص"),
        place("Tartus", 34.8890, 35.8866, "mideast", LocationPrecision.CITY, "syria", "tartus", "طرطوس"),
        place("Latakia", 35.5138, 35.7831, "mideast", LocationPrecision.CITY, "syria", "latakia", "اللاذقية"),
        place("Damascus", 33.5138, 36.2765, "mideast", LocationPrecision.CITY, "syria", "damascus", "دمشق"),
        place("Syria", 34.8021, 38.9968, "mideast", LocationPrecision.COUNTRY, "syria", "syria", "syrie", "syrië", "سوريا", "السوري"),

        // ============================================================
        // IRAN, IRAQ & SUDAN (EN/NL/AR)
        // ============================================================
        place("Natanz", 33.7244, 51.7272, "mideast", LocationPrecision.EXACT, "iran", "natanz", "نطنز"),
        place("Strait of Hormuz", 26.5667, 56.2500, "mideast", LocationPrecision.EXACT, "iran", "strait of hormuz", "hormuz", "مضيق هرمز", "هرمز"),
        place("Bandar Abbas", 27.1832, 56.2666, "mideast", LocationPrecision.CITY, "iran", "bandar abbas", "بندر عباس"),
        place("Bushehr", 28.9234, 50.8203, "mideast", LocationPrecision.CITY, "iran", "bushehr", "بوشهر"),
        place("Isfahan", 32.6546, 51.6680, "mideast", LocationPrecision.CITY, "iran", "isfahan", "أصفهان"),
        place("Tabriz", 38.0962, 46.2738, "mideast", LocationPrecision.CITY, "iran", "tabriz", "تبريز"),
        place("Shiraz", 29.5918, 52.5837, "mideast", LocationPrecision.CITY, "iran", "shiraz", "شيراز"),
        place("Tehran", 35.6892, 51.3890, "mideast", LocationPrecision.CITY, "iran", "tehran", "teheran", "طهران"),
        place("Iran", 32.4279, 53.6880, "mideast", LocationPrecision.COUNTRY, "iran", "iran", "iranian", "إيران", "الإيراني"),

        place("Ain al-Asad", 33.7856, 42.4412, "mideast", LocationPrecision.EXACT, "iraq", "ain al-asad", "al-asad base", "عين الأسد"),
        place("Erbil", 36.1911, 44.0092, "mideast", LocationPrecision.CITY, "iraq", "erbil", "أربيل"),
        place("Mosul", 36.3350, 43.1189, "mideast", LocationPrecision.CITY, "iraq", "mosul", "الموصل"),
        place("Kirkuk", 35.4681, 44.3922, "mideast", LocationPrecision.CITY, "iraq", "kirkuk", "كركوك"),
        place("Basra", 30.5085, 47.7804, "mideast", LocationPrecision.CITY, "iraq", "basra", "البصرة"),
        place("Baghdad", 33.3152, 44.3661, "mideast", LocationPrecision.COUNTRY, "iraq", "baghdad", "بغداد", "irak", "iraq", "العراق"),

        place("El Fasher", 13.6279, 25.3494, "mideast", LocationPrecision.CITY, "sudan", "el fasher", "الفاشر"),
        place("Port Sudan", 19.6158, 37.2164, "mideast", LocationPrecision.CITY, "sudan", "port sudan", "بورتسودان"),
        place("Omdurman", 15.6445, 32.4777, "mideast", LocationPrecision.CITY, "sudan", "omdurman", "أم درمان"),
        place("Darfur", 13.5000, 24.5000, "mideast", LocationPrecision.REGION, "sudan", "darfur", "دارفور"),
        place("Khartoum", 15.5007, 32.5599, "mideast", LocationPrecision.CITY, "sudan", "khartoum", "sudan", "soedan", "الخرطوم", "السودان"),

        // ============================================================
        // NETHERLANDS & WORLD HUBS
        // ============================================================
        place("Amsterdam", 52.3676, 4.9041, "nl", LocationPrecision.CITY, "nl", "amsterdam"),
        place("Den Haag", 52.0705, 4.3007, "nl", LocationPrecision.CITY, "nl", "den haag", "the hague"),
        place("Rotterdam", 51.9244, 4.4777, "nl", LocationPrecision.CITY, "nl", "rotterdam"),
        place("Utrecht", 52.0907, 5.1214, "nl", LocationPrecision.CITY, "nl", "utrecht"),
        place("Eindhoven", 51.4416, 5.4697, "nl", LocationPrecision.CITY, "nl", "eindhoven"),
        place("Brussels", 50.8503, 4.3517, "world", LocationPrecision.CITY, "world", "brussels", "brussel", "nato", "navo"),
        place("Washington", 38.9072, -77.0369, "world", LocationPrecision.CITY, "world", "washington", "pentagon"),
        place("London", 51.5074, -0.1278, "world", LocationPrecision.CITY, "world", "london", "londen"),
        place("Paris", 48.8566, 2.3522, "world", LocationPrecision.CITY, "world", "paris", "parijs"),
        place("Berlin", 52.5200, 13.4050, "world", LocationPrecision.CITY, "world", "berlin", "berlijn"),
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
        val hasEgyptResortNoise = egyptRedSeaResortNoise.any { it in hay }
        for (entry in compiled) {
            if (hasEgyptResortNoise && entry.place.name == "Red Sea") continue
            if (entry.regex.containsMatchIn(hay)) return entry.place
        }
        return null
    }

    private fun place(
        name: String,
        lat: Double,
        lon: Double,
        regionId: String,
        precision: LocationPrecision,
        subRegionId: String,
        vararg aliases: String,
    ) = GeoPlace(name, lat, lon, regionId, aliases.toList(), precision, subRegionId)
}
