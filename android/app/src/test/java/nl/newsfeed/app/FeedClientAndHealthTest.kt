package nl.newsfeed.app

import com.google.common.truth.Truth.assertThat
import nl.newsfeed.app.data.RssClient
import org.junit.Test

class FeedClientAndHealthTest {
    @Test
    fun detectsRssAndAtomBodies() {
        assertThat(RssClient.looksLikeFeed("<rss version='2.0'><channel></channel></rss>")).isTrue()
        assertThat(RssClient.looksLikeFeed("<feed xmlns='http://www.w3.org/2005/Atom'></feed>")).isTrue()
        assertThat(RssClient.looksLikeFeed("<html><body>nope</body></html>")).isFalse()
        assertThat(RssClient.looksLikeFeed("")).isFalse()
    }
}
