package nl.newsfeed.app.data

/**
 * Publieke RSS/Atom-feeds zonder API-sleutels.
 * Alle URL's zijn live gecontroleerd; bronnen die 403/HTML gaven
 * gebruiken een werkende fallback (Google News RSS of alternatieve feed).
 */
object FeedCatalog {
    val sources: List<FeedSource> = listOf(
        // Nederlands nieuws
        FeedSource("NOS Nieuws", "https://feeds.nos.nl/nosnieuwsalgemeen", "nl", NewsCategory.DUTCH),
        FeedSource("NOS Politiek", "https://feeds.nos.nl/nosnieuwspolitiek", "nl", NewsCategory.DUTCH),
        FeedSource("NOS Economie", "https://feeds.nos.nl/nosnieuwseconomie", "nl", NewsCategory.DUTCH),
        FeedSource("NOS Tech", "https://feeds.nos.nl/nosnieuwstech", "nl", NewsCategory.DUTCH),
        FeedSource("NU.nl", "https://www.nu.nl/rss/Algemeen", "nl", NewsCategory.DUTCH),
        FeedSource("RTL Nieuws", "https://www.rtlnieuws.nl/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("NRC", "https://www.nrc.nl/rss/", "nl", NewsCategory.DUTCH),
        FeedSource("de Volkskrant", "https://www.volkskrant.nl/voorpagina/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("Trouw", "https://www.trouw.nl/voorpagina/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("AD", "https://www.ad.nl/home/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("Tweakers", "https://feeds.feedburner.com/tweakers/mixed", "nl", NewsCategory.DUTCH),
        FeedSource("BN DeStem", "https://www.bndestem.nl/home/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("FD", "https://fd.nl/?rss", "nl", NewsCategory.DUTCH),
        FeedSource("De Telegraaf", "https://www.telegraaf.nl/rss", "nl", NewsCategory.DUTCH),

        // Oorlog / conflict
        FeedSource("BBC World", "https://feeds.bbci.co.uk/news/world/rss.xml", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("BBC Europe", "https://feeds.bbci.co.uk/news/world/europe/rss.xml", "en", NewsCategory.WAR, FeedFilter.WAR),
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
        FeedSource("DW World", "https://rss.dw.com/xml/rss-en-world", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("DW Europe", "https://rss.dw.com/xml/rss-en-eu", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("France 24", "https://www.france24.com/en/rss", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("France 24 Europe", "https://www.france24.com/en/europe/rss", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("Euronews", "https://www.euronews.com/rss?format=xml", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("Kyiv Independent", "https://kyivindependent.com/news-archive/rss/", "en", NewsCategory.WAR),
        FeedSource("Ukrinform", "https://www.ukrinform.net/rss/block-lastnews", "en", NewsCategory.WAR),
        FeedSource("War on the Rocks", "https://warontherocks.com/feed/", "en", NewsCategory.WAR),
        FeedSource(
            "ISW",
            "https://news.google.com/rss/search?q=site:understandingwar.org&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.WAR,
        ),
        FeedSource(
            "ReliefWeb",
            "https://news.google.com/rss/search?q=site:reliefweb.int&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.WAR,
        ),
        FeedSource(
            "Reuters Conflict",
            "https://news.google.com/rss/search?q=site:reuters.com+war+OR+ukraine+OR+gaza&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.WAR,
        ),
        FeedSource(
            "Conflict Wire",
            "https://news.google.com/rss/search?q=ukraine+frontline+OR+airstrike+OR+offensive+OR+shelling&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.WAR,
        ),
        FeedSource("Defense Blog", "https://defence-blog.com/feed/", "en", NewsCategory.WAR),
        FeedSource("Naval News", "https://www.navalnews.com/feed/", "en", NewsCategory.WAR),
        FeedSource(
            "UK Defence Intel",
            "https://news.google.com/rss/search?q=%22Defence+Intelligence%22+ukraine&hl=en-GB&gl=GB&ceid=GB:en",
            "en",
            NewsCategory.WAR,
        ),
        FeedSource(
            "Frontline OSINT",
            "https://news.google.com/rss/search?q=pokrovsk+OR+kurakhove+OR+kursk+OR+kharkiv+shelling+OR+missile+OR+drone&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.WAR,
        ),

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
        FeedSource("France 24 Middle East", "https://www.france24.com/en/middle-east/rss", "en", NewsCategory.MIDDLE_EAST),
        FeedSource(
            "DW Middle East",
            "https://news.google.com/rss/search?q=site:dw.com+middle+east&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
        ),
        FeedSource(
            "Middle East Eye",
            "https://news.google.com/rss/search?q=site:middleeasteye.net&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
        ),
        FeedSource(
            "Times of Israel",
            "https://news.google.com/rss/search?q=site:timesofisrael.com&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
        ),
        FeedSource("Haaretz", "https://www.haaretz.com/cmlink/1.4605102", "en", NewsCategory.MIDDLE_EAST),
        FeedSource("Jerusalem Post", "https://www.jpost.com/rss/rssfeedsfrontpage.aspx", "en", NewsCategory.MIDDLE_EAST),
        FeedSource(
            "ReliefWeb Midden-Oosten",
            "https://news.google.com/rss/search?q=site:reliefweb.int+gaza+OR+syria+OR+yemen+OR+lebanon&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
        ),

        // Sport
        FeedSource("NOS Sport", "https://feeds.nos.nl/nossportalgemeen", "nl", NewsCategory.SPORT),
        FeedSource("NOS Voetbal", "https://feeds.nos.nl/nosvoetbal", "nl", NewsCategory.SPORT),
        FeedSource("NU.nl Sport", "https://www.nu.nl/rss/Sport", "nl", NewsCategory.SPORT),
        FeedSource("AD Sport", "https://www.ad.nl/sport/rss.xml", "nl", NewsCategory.SPORT),
        FeedSource("Voetbal International", "https://www.vi.nl/rss", "nl", NewsCategory.SPORT),
        FeedSource("BBC Sport", "https://feeds.bbci.co.uk/sport/rss.xml", "en", NewsCategory.SPORT),
        FeedSource("BBC Football", "https://feeds.bbci.co.uk/sport/football/rss.xml", "en", NewsCategory.SPORT),
        FeedSource("Sky Sports", "https://www.skysports.com/rss/12040", "en", NewsCategory.SPORT),
        FeedSource("Sky Sports Football", "https://www.skysports.com/rss/11095", "en", NewsCategory.SPORT),
        FeedSource("Autosport F1", "https://www.autosport.com/rss/feed/f1", "en", NewsCategory.SPORT),
        FeedSource(
            "RacingNews365",
            "https://news.google.com/rss/search?q=site:racingnews365.com&hl=nl&gl=NL&ceid=NL:nl",
            "nl",
            NewsCategory.SPORT,
        ),
        FeedSource(
            "ESPN",
            "https://news.google.com/rss/search?q=site:espn.com+sport&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.SPORT,
        ),
    )

    fun sourcesFor(category: NewsCategory): List<FeedSource> =
        sources.filter { it.category == category }
}
