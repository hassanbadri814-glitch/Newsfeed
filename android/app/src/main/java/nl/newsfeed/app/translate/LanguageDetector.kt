package nl.newsfeed.app.translate

object LanguageDetector {
    private val nonWordRegex = Regex("[^\\p{L}\\p{N}]+")
    private val whitespaceRegex = Regex("\\s+")

    private val dutchHints = setOf(
        "de", "het", "een", "van", "en", "in", "op", "voor", "met", "dat", "die",
        "niet", "zijn", "ook", "naar", "bij", "om", "aan", "wordt", "werd", "heeft",
        "nieuws", "volgens", "tegen", "over", "na", "tot", "uit", "als", "maar",
        "dit", "deze", "er", "nog", "wel", "geen", "meer", "jaar", "vandaag",
    )
    private val englishHints = setOf(
        "the", "and", "of", "to", "in", "for", "on", "with", "that", "is", "are",
        "was", "were", "from", "by", "as", "at", "this", "after", "over", "says",
        "said", "will", "has", "have", "been", "news",
    )

    fun isDutch(text: String, sourceLanguage: String? = null): Boolean {
        if (sourceLanguage.equals("nl", ignoreCase = true)) return true
        if (text.isBlank()) return sourceLanguage.equals("nl", ignoreCase = true)
        if (looksLikeArabic(text) || looksLikeCyrillic(text)) return false

        val tokens = tokenize(text)
        if (tokens.isEmpty()) return false
        var dutchScore = 0
        var englishScore = 0
        for (token in tokens) {
            if (token in dutchHints) dutchScore++
            if (token in englishHints) englishScore++
        }
        if (dutchScore >= 2 && dutchScore > englishScore) return true
        if (englishScore >= 2 && englishScore > dutchScore) return false
        if (sourceLanguage.equals("en", ignoreCase = true) ||
            sourceLanguage.equals("ar", ignoreCase = true)
        ) {
            return false
        }
        return dutchScore > englishScore && dutchScore > 0
    }

    fun detectLanguageCode(text: String, sourceLanguage: String? = null): String {
        if (isDutch(text, sourceLanguage)) return "nl"
        if (!sourceLanguage.isNullOrBlank() && !sourceLanguage.equals("nl", ignoreCase = true)) {
            return sourceLanguage.lowercase()
        }
        if (looksLikeArabic(text)) return "ar"
        if (looksLikeCyrillic(text)) return "ru"
        return "en"
    }

    private fun tokenize(text: String): List<String> =
        whitespaceRegex.split(nonWordRegex.replace(text.lowercase(), " "))
            .filter { it.isNotBlank() }

    private fun looksLikeArabic(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' }

    private fun looksLikeCyrillic(text: String): Boolean =
        text.any { it in '\u0400'..'\u04FF' }
}
