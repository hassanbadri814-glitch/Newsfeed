package nl.newsfeed.app.data

object HtmlText {
    private val tagRegex = Regex("<[^>]+>")
    private val whitespace = Regex("\\s+")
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
        var text = raw.replace(tagRegex, " ")
        entities.forEach { (from, to) -> text = text.replace(from, to, ignoreCase = true) }
        text = Regex("&#(\\d+);").replace(text) { match ->
            match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
        }
        text = Regex("&#x([0-9a-fA-F]+);").replace(text) { match ->
            match.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: match.value
        }
        return text.replace(whitespace, " ").trim()
    }
}
