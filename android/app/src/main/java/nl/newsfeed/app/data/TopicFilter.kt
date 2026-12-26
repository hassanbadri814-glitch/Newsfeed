package nl.newsfeed.app.data

object TopicFilter {
    private val warKeywords = listOf(
        "war", "oorlog", "conflict", "invasion", "invasie", "airstrike", "air strike",
        "luchtaanval", "missile", "raket", "troops", "troepen", "ceasefire", "cease-fire",
        "wapenstilstand", "military", "militair", "bombing", "bombardement", "ukraine",
        "oekraine", "oekraïne", "russia", "rusland", "gaza", "israel", "hamas", "hezbollah",
        "offensive", "offensief", "artillery", "frontline", "frontlinie", "drone",
        "hostage", "gijzelaar", "soldier", "soldaat", "army", "leger", "nato", "navo",
        "putin", "zelensky", "idf", "shelling", "beschieting", "killed", "doden",
        "casualties", "sudan", "yemen", "jemen", "syria", "syrie", "syrië", "iran",
    )

    private val middleEastKeywords = listOf(
        "middle east", "midden-oosten", "midden oosten", "gaza", "israel", "israeli",
        "palestin", "hamas", "west bank", "westelijke jordaanoever", "jerusalem",
        "jeruzalem", "lebanon", "libanon", "hezbollah", "beirut", "beiroet", "syria",
        "syrie", "syrië", "damascus", "iran", "tehran", "teheran", "iraq", "irak",
        "yemen", "jemen", "houthi", "saudi", "saoedi", "qatar", "uae", "emirates",
        "jordan", "jordanie", "jordanië", "egypt", "egypte", "rafah", "idf",
        "netanyahu", "golan", "red sea", "rode zee",
    )

    fun matches(filter: FeedFilter, title: String, summary: String): Boolean {
        if (filter == FeedFilter.NONE) return true
        val haystack = "$title $summary".lowercase()
        val keywords = when (filter) {
            FeedFilter.WAR -> warKeywords
            FeedFilter.MIDDLE_EAST -> middleEastKeywords
            FeedFilter.NONE -> emptyList()
        }
        return keywords.any { haystack.contains(it) }
    }
}
