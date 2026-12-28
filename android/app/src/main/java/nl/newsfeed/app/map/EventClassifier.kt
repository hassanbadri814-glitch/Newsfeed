package nl.newsfeed.app.map

enum class EventType(val labelNl: String, val hexColor: String, val iconId: String) {
    AIRSTRIKE("Raket / Luchtaanval", "#EF4444", "icon-airstrike"),
    DRONE("Drone-aanval", "#F59E0B", "icon-drone"),
    SHELLING("Beschieting", "#F97316", "icon-shelling"),
    OFFENSIVE("Offensief / Opmars", "#FACC15", "icon-offensive"),
    DEFENSE("Defensief / Luchtafweer", "#38BDF8", "icon-defense"),
    FRONTLINE("Frontlinie", "#FB923C", "icon-offensive"),
    MARITIME("Maritiem", "#0EA5E9", "icon-maritime"),
    DIPLOMACY("Diplomatie", "#10B981", "icon-diplomacy"),
    HUMANITARIAN("Humanitair", "#C084FC", "icon-humanitarian"),
    NEWS("Melding", "#94A3B8", "icon-news"),
}

object EventClassifier {
    private val droneTerms = arrayOf(
        "drone strike", "drone attack", "drone-aanval", "droneaanval", "shahed", "fpv drone",
        "uav strike", "kamikaze drone", "unmanned aerial", "drones hit", "drone hits",
    )
    private val defenseTerms = arrayOf(
        "air defense", "air defence", "luchtafweer", "intercepted", "onderschept", "shot down",
        "neergehaald", "patriot", "iron dome", "thaad", "nasams", "defensive", "defensief",
        "repelled", "afgeslagen", "counter-battery",
    )
    private val airstrikeTerms = arrayOf(
        "airstrike", "air strike", "luchtaanval", "missile", "raket", "ballistic", "cruise missile",
        "iskander", "kinzhal", "kalibr", "glide bomb", "fab-", "bombardment", "bombardement",
        "strike hits", "strikes hit", "explosion", "explosie",
    )
    private val shellingTerms = arrayOf(
        "shelling", "beschieting", "artillery", "artillerie", "mortar", "mortier",
        "mlrs", "grad", "himars", "howitzer", "shelled",
    )
    private val offensiveTerms = arrayOf(
        "offensive", "offensief", "counteroffensive", "tegenoffensief", "advance", "opmars",
        "captured", "veroverd", "seized", "ingenomen", "breakthrough", "doorbraak",
        "liberated", "bevrijd", "incursion", "assault", "bestorming", "push forward",
    )
    private val frontlineTerms = arrayOf(
        "frontline", "frontlinie", "clashes", "gevechten", "fighting near", "combat",
        "trenches", "loopgraven", "skirmish", "flank",
    )
    private val maritimeTerms = arrayOf(
        "red sea", "rode zee", "ship", "vessel", "naval", "tanker", "warship", "frigate",
        "maritime", "maritiem", "schip", "vloot", "black sea", "zwarte zee", "bab al-mandab",
        "strait of hormuz", "subsea", "submarine",
    )
    private val diplomacyTerms = arrayOf(
        "talks", "ceasefire", "diplomacy", "summit", "onderhandel", "wapenstilstand",
        "verdrag", "sancties", "sanctions", "truce", "peace plan", "vredesplan",
    )
    private val humanitarianTerms = arrayOf(
        "aid", "humanitarian", "refugee", "vluchteling", "ziekenhuis", "hospital",
        "noodhulp", "evacuation", "evacuatie", "civilian casualties", "burgerslachtoffers",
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
