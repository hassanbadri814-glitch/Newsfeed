package nl.newsfeed.app

import com.google.common.truth.Truth.assertThat
import nl.newsfeed.app.data.FeedParser
import nl.newsfeed.app.data.HtmlText
import org.junit.Test

class FeedParserTest {
    @Test
    fun parsesRssItemsWithHtmlAndDate() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <title>NOS</title>
                <item>
                  <title>Kabinet valt over begroting</title>
                  <link>https://nos.nl/artikel/1</link>
                  <description>&lt;p&gt;Het kabinet is gevallen.&lt;/p&gt;</description>
                  <pubDate>Fri, 18 Dec 2026 07:51:24 GMT</pubDate>
                  <guid>nos-1</guid>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val items = FeedParser.parse(xml)
        assertThat(items).hasSize(1)
        assertThat(items[0].title).isEqualTo("Kabinet valt over begroting")
        assertThat(items[0].link).isEqualTo("https://nos.nl/artikel/1")
        assertThat(items[0].summary).isEqualTo("Het kabinet is gevallen.")
        assertThat(items[0].publishedAtMillis).isNotNull()
        assertThat(items[0].guid).isEqualTo("nos-1")
    }

    @Test
    fun parsesAtomEntries() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>Example</title>
              <entry>
                <title>World leaders meet</title>
                <link href="https://example.com/a" rel="alternate"/>
                <id>tag:example.com,2026:a</id>
                <updated>2026-12-18T07:51:24Z</updated>
                <summary>Talks continued overnight.</summary>
              </entry>
            </feed>
        """.trimIndent()

        val items = FeedParser.parse(xml)
        assertThat(items).hasSize(1)
        assertThat(items[0].title).isEqualTo("World leaders meet")
        assertThat(items[0].link).isEqualTo("https://example.com/a")
        assertThat(items[0].summary).isEqualTo("Talks continued overnight.")
        assertThat(items[0].publishedAtMillis).isEqualTo(FeedParser.parseDate("2026-12-18T07:51:24Z"))
    }

    @Test
    fun skipsItemsWithoutTitleOrLink() {
        val xml = """
            <rss version="2.0"><channel>
              <item><description>no title</description></item>
              <item><title>Wel titel</title><link>https://example.com/ok</link></item>
            </channel></rss>
        """.trimIndent()
        val items = FeedParser.parse(xml)
        assertThat(items).hasSize(1)
        assertThat(items[0].title).isEqualTo("Wel titel")
    }

    @Test
    fun htmlStripRemovesTagsAndEntities() {
        assertThat(HtmlText.strip("<b>Hallo</b> &amp; tot ziens")).isEqualTo("Hallo & tot ziens")
    }
}
