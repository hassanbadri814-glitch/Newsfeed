package nl.newsfeed.app.data

object TopicFilter {
    private val warKeywords = listOf(
        // English & Dutch
        "war", "oorlog", "conflict", "invasion", "invasie", "airstrike", "air strike",
        "luchtaanval", "missile", "raket", "troops", "troepen", "ceasefire", "cease-fire",
        "wapenstilstand", "military", "militair", "bombing", "bombardement", "ukraine",
        "oekraine", "oekraïne", "russia", "rusland", "gaza", "israel", "hamas", "hezbollah",
        "offensive", "offensief", "artillery", "frontline", "frontlinie", "drone",
        "hostage", "gijzelaar", "soldier", "soldaat", "army", "leger", "nato", "navo",
        "putin", "zelensky", "idf", "shelling", "beschieting", "killed", "doden",
        "casualties", "sudan", "yemen", "jemen", "houthi", "syria", "syrie", "syrië",
        "iran", "ukmto", "centcom", "ballistic", "barrage", "rocket", "clashes", "incursion",
        // Arabic tactical & conflict keywords
        "غارة", "غارات", "قصف", "صاروخ", "صواريخ", "باليستي", "باليستية", "مسيرة", "مسيرات",
        "مسيّرة", "درون", "اشتباكات", "معارك", "قتال", "قتالية", "جبهة", "جبهات", "هجوم",
        "اقتحام", "تقدم", "سيطرة", "سيطرت", "عملية عسكرية", "دفاع جوي", "اعتراض", "تصدت",
        "تصدى", "أسقط", "ميليشيا", "الحوثي", "الحوثيين", "أنصار الله", "حزب الله", "حماس",
        "إسرائيل", "غزة", "قتلى", "مقتل", "إصابة", "إصابات", "ضحايا", "شهداء", "انفجار",
        "استهداف", "سفينة", "ناقلة", "باب المندب", "إطلاق نار", "قنابل", "مدفعية", "جيش",
        "القوات الحكومية", "القوات المسلحة", "عسكري", "عسكرية", "حرب", "تحرير", "تدمير",
    )

    private val middleEastKeywords = listOf(
        // English & Dutch
        "middle east", "midden-oosten", "midden oosten", "gaza", "israel", "israeli",
        "palestin", "hamas", "west bank", "westelijke jordaanoever", "jerusalem",
        "jeruzalem", "lebanon", "libanon", "hezbollah", "beirut", "beiroet", "syria",
        "syrie", "syrië", "damascus", "iran", "tehran", "teheran", "iraq", "irak",
        "yemen", "jemen", "houthi", "houthis", "hodeidah", "hudaydah", "sanaa", "taiz",
        "marib", "saada", "aden", "bab al-mandab", "saudi", "saoedi", "riyadh", "qatar",
        "uae", "emirates", "jordan", "jordanie", "jordanië", "egypt", "egypte", "rafah",
        "idf", "netanyahu", "golan", "quneitra", "red sea", "rode zee", "sudan", "soedan",
        "darfur", "ukmto", "centcom", "hormuz", "iranian", "aleppo", "idlib",
        // Arabic Middle East keywords
        "الشرق الأوسط", "غزة", "فلسطين", "حماس", "إسرائيل", "الضفة الغربية", "القدس",
        "رفح", "خان يونس", "جباليا", "لبنان", "حزب الله", "بيروت", "الضاحية", "صور",
        "النبطية", "بعلبك", "سوريا", "دمشق", "حلب", "إدلب", "حمص", "القنيطرة", "درعا",
        "الجولان", "إيران", "طهران", "أصفهان", "هرمز", "العراق", "بغداد", "أربيل",
        "اليمن", "الحوثي", "الحوثيين", "أنصار الله", "صنعاء", "الحديدة", "تعز", "مأرب",
        "صعدة", "الجوف", "لحج", "عدن", "شبوة", "حضرموت", "باب المندب", "خليج عدن",
        "السعودية", "الرياض", "جازان", "نجران", "السودان", "الخرطوم", "دارفور", "الفاشر",
        "البحر الأحمر", "عاجل",
    )

    private val noiseExclusions = listOf(
        "الغردقة", "hurghada", "مرسى علم", "شرم الشيخ", "sharm el-sheikh",
        "محافظ البحر الأحمر", "تقنين أراضي", "التسول", "فيديو صادم",
    )

    fun matches(filter: FeedFilter, title: String, summary: String): Boolean {
        if (filter == FeedFilter.NONE) return true
        val haystack = "$title $summary".lowercase()
        if (isNoise(haystack)) return false
        val keywords = when (filter) {
            FeedFilter.WAR -> warKeywords
            FeedFilter.MIDDLE_EAST -> middleEastKeywords
            FeedFilter.NONE -> emptyList()
        }
        return keywords.any { haystack.contains(it) }
    }

    fun isNoise(lowercasedText: String): Boolean =
        noiseExclusions.any { lowercasedText.contains(it) }
}

