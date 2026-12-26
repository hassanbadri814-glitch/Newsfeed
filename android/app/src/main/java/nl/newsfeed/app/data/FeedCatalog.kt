package nl.newsfeed.app.data

/**
 * Betrouwbare, publieke RSS/Atom-feeds zonder API-sleutels.
 * URLs zijn gecontroleerd; Guardian kan per netwerk 403 geven en valt
 * dan terug via een tweede User-Agent in [RssClient].
 */
object FeedCatalog {
    val sources: List<FeedSource> = listOf(
        // Nederlands nieuws
        FeedSource("NOS Nieuws", "https://feeds.nos.nl/nosnieuwsalgemeen", "nl", NewsCategory.DUTCH),
        FeedSource("NU.nl", "https://www.nu.nl/rss/Algemeen", "nl", NewsCategory.DUTCH),
        FeedSource("RTL Nieuws", "https://www.rtlnieuws.nl/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("NRC", "https://www.nrc.nl/rss/", "nl", NewsCategory.DUTCH),

        // Oorlog / conflict
        FeedSource("BBC World", "https://feeds.bbci.co.uk/news/world/rss.xml", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource(
            "The Guardian World",
            "https://www.theguardian.com/world/rss",
            "en",
            NewsCategory.WAR,
            FeedFilter.WAR,
            fallbackUrl = "https://news.google.com/rss/search?q=site:theguardian.com/world&hl=en-GB&gl=GB&ceid=GB:en",
        ),
        FeedSource("Al Jazeera", "https://www.aljazeera.com/xml/rss/all.xml", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("NOS Buitenland", "https://feeds.nos.nl/nosnieuwsbuitenland", "nl", NewsCategory.WAR, FeedFilter.WAR),

        // Midden-Oosten
        FeedSource("BBC Middle East", "https://feeds.bbci.co.uk/news/world/middle_east/rss.xml", "en", NewsCategory.MIDDLE_EAST),
        FeedSource(
            "Al Jazeera Middle East",
            "https://news.google.com/rss/search?q=when:7d+site:aljazeera.com/middle-east&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
        ),
        FeedSource(
            "The Guardian Middle East",
            "https://news.google.com/rss/search?q=site:theguardian.com/world/middleeast&hl=en-GB&gl=GB&ceid=GB:en",
            "en",
            NewsCategory.MIDDLE_EAST,
        ),
        FeedSource(
            "NOS Midden-Oosten",
            "https://news.google.com/rss/search?q=site:nos.nl+midden-oosten&hl=nl&gl=NL&ceid=NL:nl",
            "nl",
            NewsCategory.MIDDLE_EAST,
        ),

        // Sport
        FeedSource("NOS Sport", "https://feeds.nos.nl/nossportalgemeen", "nl", NewsCategory.SPORT),
        FeedSource("NU.nl Sport", "https://www.nu.nl/rss/Sport", "nl", NewsCategory.SPORT),
        FeedSource("BBC Sport", "https://feeds.bbci.co.uk/sport/rss.xml", "en", NewsCategory.SPORT),
    )

    fun sourcesFor(category: NewsCategory): List<FeedSource> =
        sources.filter { it.category == category }
}
