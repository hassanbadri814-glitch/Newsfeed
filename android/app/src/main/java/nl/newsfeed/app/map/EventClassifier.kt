package nl.newsfeed.app.map

enum class EventType(val labelNl: String) {
    AIRSTRIKE("Luchtaanval"),
    SHELLING("Beschieting"),
    FRONTLINE("Frontlinie"),
    MARITIME("Maritiem"),
    DIPLOMACY("Diplomatie"),
    HUMANITARIAN("Humanitair"),
    NEWS("Nieuws"),
}

object EventClassifier {
    fun classify(title: String, summary: String): EventType {
        val text = "$title $summary".lowercase()
        return when {
            listOf("airstrike", "air strike", "luchtaanval", "missile", "raket", "drone strike").any { it in text } ->
                EventType.AIRSTRIKE
            listOf("shelling", "beschieting", "artillery", "mortar").any { it in text } ->
                EventType.SHELLING
            listOf("frontline", "frontlinie", "offensive", "offensief", "advance").any { it in text } ->
                EventType.FRONTLINE
            listOf("red sea", "rode zee", "ship", "vessel", "naval", "tanker", "houthis attack ship").any { it in text } ->
                EventType.MARITIME
            listOf("talks", "ceasefire", "diplomacy", "summit", "onderhandel", "wapenstilstand").any { it in text } ->
                EventType.DIPLOMACY
            listOf("aid", "humanitarian", "refugee", "vluchteling", "ziekenhuis", "hospital").any { it in text } ->
                EventType.HUMANITARIAN
            else -> EventType.NEWS
        }
    }
}
