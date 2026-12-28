package nl.newsfeed.app.data

object HtmlText {
    private val tagRegex = Regex("<[^>]+>")
    private val whitespace = Regex("\\s+")
    private val numericEntityRegex = Regex("&#(\\d+);")
    private val hexEntityRegex = Regex("&#x([0-9a-fA-F]+);")
    private val entities = mapOf(
        "&amp;" to "&",
        "&lt;" to "<",
        "&gt;" to ">",
        "&quot;" to "\"",
        "&#39;" to "'",
        "&apos;" to "'",
        "&nbsp;" to " ",
        "&#160;" to " ",
    )

    fun strip(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var text = if ('<' in raw) tagRegex.replace(raw, " ") else raw
        if ('&' in text) {
            entities.forEach { (from, to) -> text = text.replace(from, to, ignoreCase = true) }
            text = numericEntityRegex.replace(text) { match ->
                decodeCodePoint(match.groupValues[1].toIntOrNull(), match.value)
            }
            text = hexEntityRegex.replace(text) { match ->
                decodeCodePoint(match.groupValues[1].toIntOrNull(16), match.value)
            }
        }
        return whitespace.replace(text, " ").trim()
    }

    private fun decodeCodePoint(codePoint: Int?, fallback: String): String {
        if (codePoint == null || !Character.isValidCodePoint(codePoint)) return fallback
        return String(Character.toChars(codePoint))
    }
}
