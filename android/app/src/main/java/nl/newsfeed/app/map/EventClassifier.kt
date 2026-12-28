package nl.newsfeed.app.map

enum class EventType(val labelNl: String, val hexColor: String) {
    AIRSTRIKE("Luchtaanval", "#FF5252"),
    SHELLING("Beschieting", "#FF8A65"),
    FRONTLINE("Frontlinie", "#F59E0B"),
    MARITIME("Maritiem", "#38BDF8"),
    DIPLOMACY("Diplomatie", "#34D399"),
    HUMANITARIAN("Humanitair", "#C084FC"),
    NEWS("Nieuws", "#94A3B8"),
}

object EventClassifier {
    private val airstrikeTerms = arrayOf("airstrike", "air strike", "luchtaanval", "missile", "raket", "drone strike", "drone-aanval", "ballistic")
    private val shellingTerms = arrayOf("shelling", "beschieting", "artillery", "artillerie", "mortar", "mortier")
    private val frontlineTerms = arrayOf("frontline", "frontlinie", "offensive", "offensief", "advance", "opmars", "incursion")
    private val maritimeTerms = arrayOf("red sea", "rode zee", "ship", "vessel", "naval", "tanker", "houthis attack ship", "maritiem", "schip")
    private val diplomacyTerms = arrayOf("talks", "ceasefire", "diplomacy", "summit", "onderhandel", "wapenstilstand", "verdrag", "sancties")
    private val humanitarianTerms = arrayOf("aid", "humanitarian", "refugee", "vluchteling", "ziekenhuis", "hospital", "noodhulp")

    fun classify(title: String, summary: String): EventType {
        val text = "$title $summary".lowercase()
        return when {
            containsAny(text, airstrikeTerms) -> EventType.AIRSTRIKE
            containsAny(text, shellingTerms) -> EventType.SHELLING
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
