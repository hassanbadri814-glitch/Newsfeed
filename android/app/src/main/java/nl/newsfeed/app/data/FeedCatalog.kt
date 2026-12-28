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

        // Midden-Oosten — internationaal & regionaal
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
        FeedSource("Al-Monitor", "https://www.al-monitor.com/rss", "en", NewsCategory.MIDDLE_EAST, FeedFilter.MIDDLE_EAST),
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

        // Arabische nieuwszenders — directe realtime RSS (snelste bronnen, minuten oud)
        FeedSource(
            "Al Jazeera Arabic",
            "https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9",
            "ar",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.MIDDLE_EAST,
        ),
        FeedSource("Sky News Arabia", "https://www.skynewsarabia.com/rss", "ar", NewsCategory.MIDDLE_EAST, FeedFilter.MIDDLE_EAST),
        FeedSource("Asharq News", "https://asharq.com/rss.xml", "ar", NewsCategory.MIDDLE_EAST, FeedFilter.MIDDLE_EAST),
        FeedSource("BBC Arabic", "https://feeds.bbci.co.uk/arabic/rss.xml", "ar", NewsCategory.MIDDLE_EAST, FeedFilter.MIDDLE_EAST),
        FeedSource("France 24 Arabic", "https://www.france24.com/ar/rss", "ar", NewsCategory.MIDDLE_EAST, FeedFilter.MIDDLE_EAST),
        FeedSource("DW Arabic", "https://rss.dw.com/xml/rss-ar-all", "ar", NewsCategory.MIDDLE_EAST, FeedFilter.MIDDLE_EAST),
        FeedSource(
            "Al Hadath / Al Arabiya",
            "https://news.google.com/rss/search?q=(site:alhadath.net+OR+site:alarabiya.net)+(%D8%A7%D9%84%D9%8A%D9%85%D9%86+OR+%D8%A7%D9%84%D8%AD%D9%88%D8%AB%D9%8A+OR+%D8%BA%D8%B2%D8%A9+OR+%D9%84%D8%A8%D9%86%D8%A7%D9%86+OR+%D8%B3%D9%88%D8%B1%D9%8A%D8%A7+OR+%D8%A5%D9%8A%D8%B1%D8%A7%D9%86)&hl=ar&gl=SA&ceid=SA:ar",
            "ar",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.MIDDLE_EAST,
        ),
        FeedSource(
            "ME Breaking Wire (AR)",
            "https://news.google.com/rss/search?q=(%D8%B9%D8%A7%D8%AC%D9%84+OR+%D8%BA%D8%A7%D8%B1%D8%A9+OR+%D8%B5%D8%A7%D8%B1%D9%88%D8%AE+OR+%D9%82%D8%B5%D9%81+OR+%D9%85%D8%B3%D9%8A%D8%B1%D8%A9)+(%D8%A7%D9%84%D9%8A%D9%85%D9%86+OR+%D8%BA%D8%B2%D8%A9+OR+%D9%84%D8%A8%D9%86%D8%A7%D9%86+OR+%D8%B3%D9%88%D8%B1%D9%8A%D8%A7+OR+%D8%A5%D9%8A%D8%B1%D8%A7%D9%86+OR+%D8%A7%D9%84%D8%AD%D9%88%D8%AB%D9%8A)+when:1d&hl=ar&gl=EG&ceid=EG:ar",
            "ar",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.MIDDLE_EAST,
        ),

        // X-breaking accounts van Arabische zenders (publiek geïndexeerd via Google News RSS, zonder API-sleutel)
        FeedSource(
            "X · Al Jazeera Breaking",
            "https://news.google.com/rss/search?q=site:x.com/AJA_Breaking+OR+site:x.com/AJABreaking&hl=ar&gl=EG&ceid=EG:ar",
            "ar",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.MIDDLE_EAST,
        ),
        FeedSource(
            "X · Al Hadath / Al Arabiya",
            "https://news.google.com/rss/search?q=(site:x.com/AlHadath+OR+site:x.com/AlArabiya_Brk+OR+site:x.com/SkyNewsArabia_B)+(%D8%B9%D8%A7%D8%AC%D9%84+OR+%D8%A7%D9%84%D9%8A%D9%85%D9%86+OR+%D8%A7%D9%84%D8%AD%D9%88%D8%AB%D9%8A+OR+%D8%BA%D8%B2%D8%A9+OR+%D9%84%D8%A8%D9%86%D8%A7%D9%86)&hl=ar&gl=SA&ceid=SA:ar",
            "ar",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.MIDDLE_EAST,
        ),
        FeedSource(
            "X · Sky / Asharq / BBC AR",
            "https://news.google.com/rss/search?q=(site:x.com/SkyNewsArabia_B+OR+site:x.com/AsharqNewsBrk+OR+site:x.com/AJArabic+OR+site:x.com/BBCArabic)+(%D8%B9%D8%A7%D8%AC%D9%84+OR+%D8%BA%D8%A7%D8%B1%D8%A9+OR+%D9%82%D8%B5%D9%81+OR+%D8%B5%D8%A7%D8%B1%D9%88%D8%AE+OR+%D8%A7%D9%84%D8%AD%D9%88%D8%AB%D9%8A+OR+%D8%BA%D8%B2%D8%A9+OR+%D8%B3%D9%88%D8%B1%D9%8A%D8%A7+OR+%D9%84%D8%A8%D9%86%D8%A7%D9%86)+when:3d&hl=ar&gl=AE&ceid=AE:ar",
            "ar",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.MIDDLE_EAST,
        ),

        // Jemen, Houthi's & Rode Zee — toegewijde tactische bronnen
        FeedSource(
            "Jemen Oorlogswire (AR)",
            "https://news.google.com/rss/search?q=(%D8%A7%D9%84%D9%8A%D9%85%D9%86+OR+%D8%A7%D9%84%D8%AD%D9%88%D8%AB%D9%8A+OR+%D8%B5%D9%86%D8%B9%D8%A7%D8%A1+OR+%D8%AA%D8%B9%D8%B2+OR+%D8%A7%D9%84%D8%AD%D8%AF%D9%8A%D8%AF%D8%A9+OR+%D9%85%D8%A3%D8%B1%D8%A8+OR+%D8%B5%D8%B9%D8%AF%D8%A9+OR+%D9%84%D8%AD%D8%AC+OR+%D8%A8%D8%A7%D8%A8+%D8%A7%D9%84%D9%85%D9%86%D8%AF%D8%A8)+(%D8%BA%D8%A7%D8%B1%D8%A9+OR+%D8%BA%D8%A7%D8%B1%D8%A7%D8%AA+OR+%D9%82%D8%B5%D9%81+OR+%D8%B5%D8%A7%D8%B1%D9%88%D8%AE+OR+%D9%85%D8%B3%D9%8A%D8%B1%D8%A9+OR+%D8%A7%D8%B4%D8%AA%D8%A8%D8%A7%D9%83%D8%A7%D8%AA+OR+%D9%87%D8%AC%D9%88%D9%85+OR+%D8%AA%D9%82%D8%AF%D9%85)+when:3d&hl=ar&gl=YE&ceid=YE:ar",
            "ar",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.WAR,
        ),
        FeedSource(
            "X · Jemen Frontlinie (AR)",
            "https://news.google.com/rss/search?q=site:x.com+(%D8%A7%D9%84%D9%8A%D9%85%D9%86+OR+%D8%A7%D9%84%D8%AD%D9%88%D8%AB%D9%8A+OR+%D8%B5%D9%86%D8%B9%D8%A7%D8%A1+OR+%D8%AA%D8%B9%D8%B2+OR+%D8%A7%D9%84%D8%AD%D8%AF%D9%8A%D8%AF%D8%A9+OR+%D9%85%D8%A3%D8%B1%D8%A8+OR+%D9%84%D8%AD%D8%AC)+(%D8%BA%D8%A7%D8%B1%D8%A9+OR+%D8%BA%D8%A7%D8%B1%D8%A7%D8%AA+OR+%D9%82%D8%B5%D9%81+OR+%D8%B5%D8%A7%D8%B1%D9%88%D8%AE+OR+%D9%85%D8%B3%D9%8A%D8%B1%D8%A9+OR+%D8%A7%D8%B4%D8%AA%D8%A8%D8%A7%D9%83%D8%A7%D8%AA+OR+%D9%87%D8%AC%D9%88%D9%85+OR+%D9%85%D9%8A%D9%84%D9%8A%D8%B4%D9%8A%D8%A7)+when:3d&hl=ar&gl=SA&ceid=SA:ar",
            "ar",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.WAR,
        ),
        FeedSource(
            "X · Yemen OSINT (EN)",
            "https://news.google.com/rss/search?q=site:x.com+(Yemen+OR+Houthi+OR+Sanaa+OR+Hodeidah+OR+Taiz+OR+Marib)+(strike+OR+airstrike+OR+missile+OR+drone+OR+shelling+OR+clashes)+when:3d&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.WAR,
        ),
        FeedSource(
            "Yemen OSINT Wire (EN)",
            "https://news.google.com/rss/search?q=(Yemen+OR+Houthi+OR+Hodeidah+OR+Sanaa+OR+Marib+OR+Taiz+OR+Saada)+(airstrike+OR+missile+OR+drone+OR+shelling+OR+strike+OR+attack)+when:7d&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.WAR,
        ),
        FeedSource(
            "Yemen Monitor / Mareb Press",
            "https://news.google.com/rss/search?q=(site:almashhad-alyemeni.com+OR+site:marebpress.net+OR+site:yemenmonitor.com+OR+site:aden-tm.net)+when:3d&hl=ar&gl=YE&ceid=YE:ar",
            "ar",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.WAR,
        ),
        FeedSource(
            "UKMTO Red Sea Alerts",
            "https://news.google.com/rss/search?q=UKMTO+(%22Red+Sea%22+OR+Yemen+OR+Houthi+OR+Aden+OR+Bab)+when:14d&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.NONE,
        ),
        FeedSource(
            "CENTCOM Wire",
            "https://news.google.com/rss/search?q=CENTCOM+(Yemen+OR+Houthi+OR+Iran+OR+Syria+OR+Iraq)+when:7d&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
            FeedFilter.NONE,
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
