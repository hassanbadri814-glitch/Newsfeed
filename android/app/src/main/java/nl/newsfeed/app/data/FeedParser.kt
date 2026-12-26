package nl.newsfeed.app.data

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object FeedParser {
    init {
        // JVM unit tests ship a stub android.jar parser; prefer kxml2 when it is on the classpath.
        try {
            Class.forName("org.kxml2.io.KXmlParser")
            System.setProperty(
                "org.xmlpull.v1.XmlPullParserFactory",
                "org.kxml2.io.KXmlParser,org.kxml2.io.KXmlSerializer",
            )
        } catch (_: ClassNotFoundException) {
            // Android runtime provides a real XmlPullParser.
        }
    }

    private val rfc822 = DateTimeFormatter.ofPattern(
        "EEE, dd MMM yyyy HH:mm:ss Z",
        Locale.US,
    )
    private val rfc822NoDay = DateTimeFormatter.ofPattern(
        "dd MMM yyyy HH:mm:ss Z",
        Locale.US,
    )

    fun parse(xml: String): List<RawFeedItem> {
        if (xml.isBlank()) return emptyList()
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml.trim()))

        val items = mutableListOf<RawFeedItem>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                val name = parser.name.lowercase(Locale.US)
                if (name == "item" || name == "entry") {
                    parseItem(parser)?.let(items::add)
                }
            }
            event = parser.next()
        }
        return items
    }

    private fun parseItem(parser: XmlPullParser): RawFeedItem? {
        val itemTag = parser.name
        var title = ""
        var summary = ""
        var link = ""
        var guid: String? = null
        var published: String? = null
        var imageUrl: String? = null

        var event = parser.next()
        while (!(event == XmlPullParser.END_TAG && parser.name.equals(itemTag, ignoreCase = true))) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name.lowercase(Locale.US)) {
                    "title" -> title = readText(parser)
                    "description", "summary", "content", "encoded" -> {
                        val text = readText(parser)
                        if (summary.isBlank()) summary = text
                        if (imageUrl == null) imageUrl = extractImage(text)
                    }
                    "link" -> {
                        val href = parser.getAttributeValue(null, "href")
                        val rel = parser.getAttributeValue(null, "rel")
                        val inner = readText(parser)
                        val candidate = href?.takeIf { it.isNotBlank() } ?: inner
                        if (candidate.isNotBlank() && (rel.isNullOrBlank() || rel == "alternate")) {
                            if (link.isBlank()) link = candidate.trim()
                        }
                    }
                    "guid", "id" -> guid = readText(parser).ifBlank { guid }
                    "pubdate", "published", "updated", "date" -> {
                        val value = readText(parser)
                        if (published.isNullOrBlank()) published = value
                    }
                    "enclosure" -> {
                        val type = parser.getAttributeValue(null, "type").orEmpty()
                        val url = parser.getAttributeValue(null, "url")
                        if (!url.isNullOrBlank() && (type.startsWith("image") || imageUrl == null)) {
                            imageUrl = url
                        }
                    }
                    "content", "thumbnail" -> {
                        val url = parser.getAttributeValue(null, "url")
                            ?: parser.getAttributeValue("http://search.yahoo.com/mrss/", "url")
                        if (!url.isNullOrBlank() && imageUrl == null) imageUrl = url
                    }
                }
            }
            if (event == XmlPullParser.END_DOCUMENT) break
            event = parser.next()
        }

        val cleanTitle = HtmlText.strip(title)
        val cleanLink = link.ifBlank { guid.orEmpty() }.trim()
        if (cleanTitle.isBlank() || cleanLink.isBlank()) return null

        return RawFeedItem(
            title = cleanTitle,
            summary = HtmlText.strip(summary).take(400),
            link = cleanLink,
            publishedAtMillis = parseDate(published),
            imageUrl = imageUrl,
            guid = guid,
        )
    }

    private fun readText(parser: XmlPullParser): String {
        val tag = parser.name
        val builder = StringBuilder()
        var event = parser.next()
        while (!(event == XmlPullParser.END_TAG && parser.name == tag)) {
            when (event) {
                XmlPullParser.TEXT, XmlPullParser.CDSECT, XmlPullParser.COMMENT ->
                    builder.append(parser.text ?: "")
                XmlPullParser.START_TAG -> builder.append(readText(parser))
                XmlPullParser.END_DOCUMENT -> return builder.toString().trim()
            }
            event = parser.next()
        }
        return builder.toString().trim()
    }

    private fun extractImage(html: String): String? {
        val match = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(html)
        return match?.groupValues?.getOrNull(1)
    }

    fun parseDate(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val value = raw.trim()
        val parsers = listOf<(String) -> Long?>(
            { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() },
            { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() },
            { runCatching { ZonedDateTime.parse(it, rfc822).toInstant().toEpochMilli() }.getOrNull() },
            { runCatching { ZonedDateTime.parse(it, rfc822NoDay).toInstant().toEpochMilli() }.getOrNull() },
            {
                runCatching {
                    ZonedDateTime.parse(
                        it,
                        DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss z", Locale.US),
                    ).toInstant().toEpochMilli()
                }.getOrNull()
            },
        )
        parsers.forEach { parser ->
            parser(value)?.let { return it }
        }
        return null
    }
}
