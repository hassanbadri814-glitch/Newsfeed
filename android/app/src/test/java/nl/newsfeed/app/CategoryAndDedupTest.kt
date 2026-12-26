package nl.newsfeed.app

import com.google.common.truth.Truth.assertThat
import nl.newsfeed.app.data.ArticleDeduplicator
import nl.newsfeed.app.data.FeedCatalog
import nl.newsfeed.app.data.FeedFilter
import nl.newsfeed.app.data.NewsArticle
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.data.SearchFilter
import nl.newsfeed.app.data.TopicFilter
import org.junit.Test

class CategoryAndDedupTest {
    @Test
    fun catalogMapsEveryRequiredCategory() {
        NewsCategory.entries.forEach { category ->
            assertThat(FeedCatalog.sourcesFor(category)).isNotEmpty()
        }
        assertThat(FeedCatalog.sourcesFor(NewsCategory.DUTCH).map { it.name })
            .containsAtLeast("NOS Nieuws", "NU.nl", "RTL Nieuws", "NRC", "de Volkskrant", "Trouw", "AD")
        assertThat(FeedCatalog.sourcesFor(NewsCategory.WAR).map { it.name })
            .containsAtLeast("BBC World", "The Guardian World", "Al Jazeera", "NOS Buitenland")
        assertThat(FeedCatalog.sourcesFor(NewsCategory.MIDDLE_EAST).map { it.name })
            .containsAtLeast("BBC Middle East", "Al Jazeera Middle East", "The Guardian Middle East", "NOS Midden-Oosten")
        assertThat(FeedCatalog.sourcesFor(NewsCategory.SPORT).map { it.name })
            .containsAtLeast("NOS Sport", "NU.nl Sport", "BBC Sport")
    }

    @Test
    fun dutchLabelsAreExact() {
        assertThat(NewsCategory.DUTCH.labelNl).isEqualTo("Nederlands nieuws")
        assertThat(NewsCategory.WAR.labelNl).isEqualTo("Oorlog nieuws")
        assertThat(NewsCategory.MIDDLE_EAST.labelNl).isEqualTo("Midden-Oosten")
        assertThat(NewsCategory.SPORT.labelNl).isEqualTo("Sport")
    }

    @Test
    fun warFilterKeepsConflictStories() {
        assertThat(TopicFilter.matches(FeedFilter.WAR, "Airstrike hits border town", "")).isTrue()
        assertThat(TopicFilter.matches(FeedFilter.WAR, "Nieuwe coach voor Oranje", "voetbal")).isFalse()
        assertThat(TopicFilter.matches(FeedFilter.MIDDLE_EAST, "Talks resume in Gaza", "")).isTrue()
        assertThat(TopicFilter.matches(FeedFilter.NONE, "Anything", "")).isTrue()
    }

    @Test
    fun deduplicatesByNormalizedLinkAndTitlePreferringNewest() {
        val older = article("1", "https://nos.nl/a/?utm=1", "Zelfde kop over het kabinet vandaag", 1_000)
        val duplicateLink = article("2", "https://nos.nl/a/", "Andere kop maar zelfde link hier", 3_000)
        val duplicateTitle = article("3", "https://nu.nl/b", "Zelfde kop over het kabinet vandaag", 2_000)
        val newest = article("4", "https://nrc.nl/c", "Unieke kop over de verkiezingen", 4_000)

        val unique = ArticleDeduplicator.deduplicate(listOf(older, duplicateLink, duplicateTitle, newest))
        assertThat(unique.map { it.id }).containsExactly("4", "2", "3")

        val sorted = ArticleDeduplicator.sortNewestFirst(unique)
        assertThat(sorted.map { it.id }).containsExactly("4", "2", "3").inOrder()
    }

    @Test
    fun searchFiltersTitleSourceAndSummary() {
        val articles = listOf(
            article("1", "https://nos.nl/a", "Kabinet valt in Den Haag", 1_000, "NOS Nieuws", "Het kabinet is gevallen."),
            article("2", "https://bbc.com/b", "Ceasefire talks resume", 2_000, "BBC World", "Negotiators met overnight."),
        )
        assertThat(SearchFilter.apply(articles, "kabinet").map { it.id }).containsExactly("1")
        assertThat(SearchFilter.apply(articles, "bbc").map { it.id }).containsExactly("2")
        assertThat(SearchFilter.apply(articles, "overnight").map { it.id }).containsExactly("2")
        assertThat(SearchFilter.apply(articles, "  ")).hasSize(2)
    }

    private fun article(
        id: String,
        link: String,
        title: String,
        published: Long,
        source: String = "Test",
        summary: String = "",
    ) = NewsArticle(
        id = id,
        title = title,
        summary = summary,
        originalTitle = title,
        originalSummary = summary,
        link = link,
        source = source,
        sourceLanguage = "nl",
        category = NewsCategory.DUTCH,
        publishedAtMillis = published,
        imageUrl = null,
        translated = false,
    )
}
