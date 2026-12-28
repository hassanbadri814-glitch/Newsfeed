package nl.newsfeed.app.map

enum class EventType(val labelNl: String, val hexColor: String, val iconId: String, val isKinetic: Boolean) {
    AIRSTRIKE("Raket / Luchtaanval", "#EF4444", "icon-airstrike", true),
    DRONE("Drone-aanval", "#F59E0B", "icon-drone", true),
    SHELLING("Beschieting", "#F97316", "icon-shelling", true),
    OFFENSIVE("Offensief / Opmars", "#FACC15", "icon-offensive", true),
    DEFENSE("Defensief / Luchtafweer", "#38BDF8", "icon-defense", true),
    FRONTLINE("Frontlinie", "#FB923C", "icon-offensive", true),
    MARITIME("Maritiem", "#0EA5E9", "icon-maritime", true),
    DIPLOMACY("Diplomatie", "#10B981", "icon-diplomacy", false),
    HUMANITARIAN("Humanitair", "#C084FC", "icon-humanitarian", false),
    NEWS("Melding", "#94A3B8", "icon-news", false),
}

object EventClassifier {
    private val droneTerms = arrayOf(
        // EN / NL
        "drone strike", "drone attack", "drone-aanval", "droneaanval", "shahed", "fpv drone",
        "uav strike", "kamikaze drone", "unmanned aerial", "drones hit", "drone hits",
        "drone launch", "houthi drone", "explosive drone",
        // AR
        "طائرة مسيرة", "طائرات مسيرة", "مسيرة مفخخة", "هجوم بمسيرة", "بمسيرات", "مسيرة", "مسيرات", "مسيّرة", "درون",
    )
    private val defenseTerms = arrayOf(
        // EN / NL
        "air defense", "air defence", "luchtafweer", "intercepted", "onderschept", "shot down",
        "neergehaald", "patriot", "iron dome", "thaad", "nasams", "defensive", "defensief",
        "repelled", "repels", "afgeslagen", "counter-battery",
        // AR
        "دفاع جوي", "الدفاعات الجوية", "اعتراض", "اعترضت", "أسقط", "أسقطت",
        "تصدى", "تصدت", "القبة الحديدية", "باتريوت", "ثاد", "إحباط",
    )
    private val airstrikeTerms = arrayOf(
        // EN / NL
        "airstrike", "air strike", "luchtaanval", "missile", "raket", "ballistic", "cruise missile",
        "iskander", "kinzhal", "kalibr", "glide bomb", "fab-", "bombardment", "bombardement",
        "strike hits", "strikes hit", "explosion", "explosie", "rocket barrage", "barrage",
        "houthi attack", "idf strike", "coalition strike", "us strikes",
        // AR
        "غارة", "غارات", "ضربة جوية", "ضربات جوية", "قصف جوي", "صاروخ", "صواريخ",
        "باليستي", "باليستية", "كروز", "انفجار", "انفجارات", "استهداف", "تفجير",
    )
    private val shellingTerms = arrayOf(
        // EN / NL
        "shelling", "beschieting", "artillery", "artillerie", "mortar", "mortier",
        "mlrs", "grad", "himars", "howitzer", "shelled", "rocket fire",
        // AR
        "قصف مدفعي", "مدفعية", "هاون", "قذائف", "قنابل مضيئة", "إطلاق نار", "قصف",
    )
    private val offensiveTerms = arrayOf(
        // EN / NL
        "offensive", "offensief", "counteroffensive", "tegenoffensief", "advance", "opmars",
        "captured", "veroverd", "seized", "ingenomen", "breakthrough", "doorbraak",
        "liberated", "bevrijd", "incursion", "assault", "bestorming", "push forward",
        "ground operation", "military operation",
        // AR
        "عملية عسكرية", "هجوم بري", "اجتياح", "اقتحام", "تقدم", "سيطرت", "سيطرة", "تحرير",
    )
    private val frontlineTerms = arrayOf(
        // EN / NL
        "frontline", "frontlinie", "clashes", "gevechten", "fighting near", "combat",
        "trenches", "loopgraven", "skirmish", "flank", "fronts",
        // AR
        "اشتباكات", "معارك", "قتال", "قتالية", "جبهة", "جبهات", "خطوط التماس",
    )
    private val maritimeTerms = arrayOf(
        // EN / NL
        "red sea", "rode zee", "ship", "vessel", "naval", "tanker", "warship", "frigate",
        "maritime", "maritiem", "schip", "vloot", "black sea", "zwarte zee", "bab al-mandab",
        "strait of hormuz", "subsea", "submarine", "ukmto", "illegal boarding", "bulk carrier",
        "gulf of aden", "piracy", "boarded",
        // AR
        "سفينة", "سفن", "ناقلة", "بحرية", "فرقاطة", "مدمرة", "قرصنة", "خطف سفينة",
        "ملاحة", "مضيق هرمز", "خليج عدن",
    )
    private val diplomacyTerms = arrayOf(
        // EN / NL
        "talks", "ceasefire", "diplomacy", "summit", "onderhandel", "wapenstilstand",
        "verdrag", "sancties", "sanctions", "truce", "peace plan", "vredesplan", "condemns",
        "security council",
        // AR
        "مفاوضات", "وقف إطلاق النار", "هدنة", "اتفاق", "مجلس الأمن", "عقوبات",
        "تدين", "إدانة", "شكوى", "وزير الخارجية", "قمة", "مباحثات",
    )
    private val humanitarianTerms = arrayOf(
        // EN / NL
        "aid", "humanitarian", "refugee", "vluchteling", "ziekenhuis", "hospital",
        "noodhulp", "evacuation", "evacuatie", "civilian casualties", "burgerslachtoffers",
        // AR
        "مساعدات", "إغاثة", "إنساني", "إنسانية", "لاجئ", "نازح", "مستشفى", "إجلاء", "مدنيين", "ضحايا",
    )

    fun classify(title: String, summary: String): EventType {
        val text = "$title $summary".lowercase()
        return when {
            containsAny(text, defenseTerms) -> EventType.DEFENSE
            containsAny(text, droneTerms) -> EventType.DRONE
            containsAny(text, airstrikeTerms) -> EventType.AIRSTRIKE
            containsAny(text, shellingTerms) -> EventType.SHELLING
            containsAny(text, offensiveTerms) -> EventType.OFFENSIVE
            containsAny(text, frontlineTerms) -> EventType.FRONTLINE
            containsAny(text, maritimeTerms) -> EventType.MARITIME
            containsAny(text, diplomacyTerms) -> EventType.DIPLOMACY
            containsAny(text, humanitarianTerms) -> EventType.HUMANITARIAN
            else -> EventType.NEWS
        }
    }

    private fun containsAny(text: String, terms: Array<String>): Boolean {
        for (term in terms) {
            if (term in text) return true
        }
        return false
    }
}
