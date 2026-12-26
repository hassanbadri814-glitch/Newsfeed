package nl.newsfeed.app.translate

object LanguageDetector {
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
        val dutchScore = tokens.count { it in dutchHints }
        val englishScore = tokens.count { it in englishHints }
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
        if (!sourceLanguage.isNullOrBlank() && sourceLanguage != "nl") return sourceLanguage.lowercase()
        if (looksLikeArabic(text)) return "ar"
        if (looksLikeCyrillic(text)) return "ru"
        val tokens = tokenize(text)
        val englishScore = tokens.count { it in englishHints }
        return if (englishScore > 0) "en" else "en"
    }

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

    private fun looksLikeArabic(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' }

    private fun looksLikeCyrillic(text: String): Boolean =
        text.any { it in '\u0400'..'\u04FF' }
}
