package nl.newsfeed.app.data

/**
 * Publieke RSS/Atom-feeds zonder API-sleutels.
 * Elke bron is live gecontroleerd op geldige XML-inhoud en actuele items.
 * Directe uitgever-RSS heeft voorrang; Google News RSS wordt automatisch
 * beleefd gelimiteerd in RssClient om HTTP 429 te voorkomen.
 */
object FeedCatalog {
    val sources: List<FeedSource> = listOf(
        // ============================================================
        // NEDERLANDS NIEUWS (sport/darts wordt automatisch naar Sport gerouteerd!)
        // ============================================================
        FeedSource("NOS Nieuws", "https://feeds.nos.nl/nosnieuwsalgemeen", "nl", NewsCategory.DUTCH),
        FeedSource("NOS Politiek", "https://feeds.nos.nl/nosnieuwspolitiek", "nl", NewsCategory.DUTCH),
        FeedSource("NOS Economie", "https://feeds.nos.nl/nosnieuwseconomie", "nl", NewsCategory.DUTCH),
        FeedSource("NOS Tech", "https://feeds.nos.nl/nosnieuwstech", "nl", NewsCategory.DUTCH),
        FeedSource("NU.nl", "https://www.nu.nl/rss/Algemeen", "nl", NewsCategory.DUTCH),
        FeedSource("NU.nl Tech", "https://www.nu.nl/rss/Tech", "nl", NewsCategory.DUTCH),
        FeedSource("RTL Nieuws", "https://www.rtlnieuws.nl/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("NRC", "https://www.nrc.nl/rss/", "nl", NewsCategory.DUTCH),
        FeedSource("de Volkskrant", "https://www.volkskrant.nl/voorpagina/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("Het Parool", "https://www.parool.nl/voorpagina/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("Trouw", "https://www.trouw.nl/voorpagina/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("AD", "https://www.ad.nl/home/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("De Telegraaf", "https://www.telegraaf.nl/rss", "nl", NewsCategory.DUTCH),
        FeedSource("BN DeStem", "https://www.bndestem.nl/home/rss.xml", "nl", NewsCategory.DUTCH),
        FeedSource("Omroep West", "https://www.omroepwest.nl/rss/index.xml", "nl", NewsCategory.DUTCH),
        FeedSource("Nederlands Dagblad", "https://www.nd.nl/rss", "nl", NewsCategory.DUTCH),
        FeedSource("FD", "https://fd.nl/?rss", "nl", NewsCategory.DUTCH),
        FeedSource("EW Magazine", "https://www.ewmagazine.nl/feed/", "nl", NewsCategory.DUTCH),
        FeedSource("Metronieuws", "https://www.metronieuws.nl/feed/", "nl", NewsCategory.DUTCH),
        FeedSource("Tweakers", "https://feeds.feedburner.com/tweakers/mixed", "nl", NewsCategory.DUTCH),
        FeedSource("Bright", "https://www.bright.nl/rss", "nl", NewsCategory.DUTCH),
        FeedSource(
            "BNR Nieuwsradio",
            "https://news.google.com/rss/search?q=site:bnr.nl+when:2d&hl=nl&gl=NL&ceid=NL:nl",
            "nl",
            NewsCategory.DUTCH,
        ),

        // ============================================================
        // OORLOG, DEFENSIE & OSINT
        // ============================================================
        FeedSource("BBC World", "https://feeds.bbci.co.uk/news/world/rss.xml", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("BBC Europe", "https://feeds.bbci.co.uk/news/world/europe/rss.xml", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("Sky News World", "https://feeds.skynews.com/feeds/rss/world.xml", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource(
            "The Guardian World",
            "https://www.theguardian.com/world/rss",
            "en",
            NewsCategory.WAR,
            FeedFilter.WAR,
            fallbackUrl = "https://news.google.com/rss/search?q=site:theguardian.com/world&hl=en-GB&gl=GB&ceid=GB:en",
        ),
        FeedSource("Al Jazeera", "https://www.aljazeera.com/xml/rss/all.xml", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource(
            "Al Jazeera Breaking (EN)",
            "https://news.google.com/rss/search?q=site:aljazeera.com+breaking+OR+airstrike+OR+missile+OR+war&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.WAR,
            FeedFilter.WAR,
        ),
        FeedSource("NOS Buitenland", "https://feeds.nos.nl/nosnieuwsbuitenland", "nl", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("DW World", "https://rss.dw.com/xml/rss-en-world", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("DW Europe", "https://rss.dw.com/xml/rss-en-eu", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("France 24", "https://www.france24.com/en/rss", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("France 24 Europe", "https://www.france24.com/en/europe/rss", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("Euronews", "https://www.euronews.com/rss?format=xml", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("Kyiv Independent", "https://kyivindependent.com/news-archive/rss/", "en", NewsCategory.WAR),
        FeedSource("Ukrinform", "https://www.ukrinform.net/rss/block-lastnews", "en", NewsCategory.WAR),
        FeedSource("Ukrainska Pravda (EN)", "https://www.pravda.com.ua/eng/rss/", "en", NewsCategory.WAR),
        FeedSource("Euromaidan Press", "https://euromaidanpress.com/feed/", "en", NewsCategory.WAR),
        FeedSource("The Moscow Times", "https://www.themoscowtimes.com/rss/news", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource("The War Zone", "https://www.twz.com/feed", "en", NewsCategory.WAR),
        FeedSource("Breaking Defense", "https://breakingdefense.com/feed/", "en", NewsCategory.WAR),
        FeedSource("Defense Blog", "https://defence-blog.com/feed/", "en", NewsCategory.WAR),
        FeedSource("Naval News", "https://www.navalnews.com/feed/", "en", NewsCategory.WAR),
        FeedSource("USNI News", "https://news.usni.org/feed", "en", NewsCategory.WAR),
        FeedSource("Bellingcat", "https://www.bellingcat.com/feed/", "en", NewsCategory.WAR),
        FeedSource("War on the Rocks", "https://warontherocks.com/feed/", "en", NewsCategory.WAR),
        FeedSource("Foreign Policy", "https://foreignpolicy.com/feed/", "en", NewsCategory.WAR, FeedFilter.WAR),
        FeedSource(
            "ISW",
            "https://news.google.com/rss/search?q=site:understandingwar.org&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.WAR,
        ),
        FeedSource(
            "AP News Conflict",
            "https://news.google.com/rss/search?q=site:apnews.com+(gaza+OR+yemen+OR+houthi+OR+lebanon+OR+syria+OR+iran+OR+ukraine)&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.WAR,
            FeedFilter.WAR,
        ),
        FeedSource(
            "Reuters Conflict",
            "https://news.google.com/rss/search?q=site:reuters.com+war+OR+ukraine+OR+gaza+OR+yemen+OR+houthi&hl=en-US&gl=US&ceid=US:en",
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
            "Conflict Wire",
            "https://news.google.com/rss/search?q=ukraine+frontline+OR+airstrike+OR+offensive+OR+shelling&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.WAR,
        ),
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

        // ============================================================
        // MIDDEN-OOSTEN — internationaal, Arabisch, X-breaking & Jemen/Houthi's
        // ============================================================
        FeedSource("BBC Middle East", "https://feeds.bbci.co.uk/news/world/middle_east/rss.xml", "en", NewsCategory.MIDDLE_EAST),
        FeedSource("Al Jazeera Live (EN)", "https://www.aljazeera.com/xml/rss/all.xml", "en", NewsCategory.MIDDLE_EAST, FeedFilter.MIDDLE_EAST),
        FeedSource(
            "Al Jazeera Middle East",
            "https://news.google.com/rss/search?q=site:aljazeera.com+(gaza+OR+israel+OR+lebanon+OR+syria+OR+iran+OR+yemen+OR+houthi)&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
            fallbackUrl = "https://www.aljazeera.com/xml/rss/all.xml",
        ),
        FeedSource(
            "The Guardian Middle East",
            "https://news.google.com/rss/search?q=site:theguardian.com+(gaza+OR+yemen+OR+lebanon+OR+syria+OR+iran+OR+houthi)&hl=en-GB&gl=GB&ceid=GB:en",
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
        FeedSource("Middle East Monitor", "https://www.middleeastmonitor.com/feed/", "en", NewsCategory.MIDDLE_EAST),
        FeedSource("Asharq Al-Awsat (EN)", "https://english.aawsat.com/feed", "en", NewsCategory.MIDDLE_EAST, FeedFilter.MIDDLE_EAST),
        FeedSource("Ynetnews", "https://www.ynetnews.com/Integration/StoryRss3082.xml", "en", NewsCategory.MIDDLE_EAST),
        FeedSource("Syria Direct", "https://syriadirect.org/feed/", "en", NewsCategory.MIDDLE_EAST),
        FeedSource("Al-Monitor", "https://www.al-monitor.com/rss", "en", NewsCategory.MIDDLE_EAST, FeedFilter.MIDDLE_EAST),
        FeedSource("Haaretz", "https://www.haaretz.com/cmlink/1.4605102", "en", NewsCategory.MIDDLE_EAST),
        FeedSource("Jerusalem Post", "https://www.jpost.com/rss/rssfeedsfrontpage.aspx", "en", NewsCategory.MIDDLE_EAST),
        FeedSource(
            "TRT World ME",
            "https://news.google.com/rss/search?q=site:trtworld.com+(gaza+OR+yemen+OR+lebanon+OR+syria+OR+iran+OR+houthi)&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
        ),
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
        FeedSource(
            "ReliefWeb Midden-Oosten",
            "https://news.google.com/rss/search?q=site:reliefweb.int+gaza+OR+syria+OR+yemen+OR+lebanon&hl=en-US&gl=US&ceid=US:en",
            "en",
            NewsCategory.MIDDLE_EAST,
        ),

        // Arabische nieuwszenders — directe realtime RSS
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

        // X-breaking accounts van Arabische zenders (publiek geïndexeerd via Google News RSS)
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

        // ============================================================
        // SPORT (incl. Darten, Voetbal, Formule 1, Wielrennen, Schaatsen, Tennis)
        // ============================================================
        FeedSource("NOS Sport", "https://feeds.nos.nl/nossportalgemeen", "nl", NewsCategory.SPORT),
        FeedSource("NOS Voetbal", "https://feeds.nos.nl/nosvoetbal", "nl", NewsCategory.SPORT),
        FeedSource("NOS Formule 1", "https://feeds.nos.nl/nossportformule1", "nl", NewsCategory.SPORT),
        FeedSource("NOS Wielrennen", "https://feeds.nos.nl/nossportwielrennen", "nl", NewsCategory.SPORT),
        FeedSource("NOS Schaatsen", "https://feeds.nos.nl/nossportschaatsen", "nl", NewsCategory.SPORT),
        FeedSource("NOS Tennis", "https://feeds.nos.nl/nossporttennis", "nl", NewsCategory.SPORT),
        FeedSource("NU.nl Sport", "https://www.nu.nl/rss/Sport", "nl", NewsCategory.SPORT),
        FeedSource("AD Sport", "https://www.ad.nl/sport/rss.xml", "nl", NewsCategory.SPORT),
        FeedSource("Voetbal International", "https://www.vi.nl/rss", "nl", NewsCategory.SPORT),
        FeedSource("VoetbalPrimeur", "https://www.voetbalprimeur.nl/rss.xml", "nl", NewsCategory.SPORT),
        FeedSource("WielerFlits", "https://www.wielerflits.nl/feed/", "nl", NewsCategory.SPORT),
        FeedSource("BBC Sport", "https://feeds.bbci.co.uk/sport/rss.xml", "en", NewsCategory.SPORT),
        FeedSource("BBC Football", "https://feeds.bbci.co.uk/sport/football/rss.xml", "en", NewsCategory.SPORT),
        FeedSource("BBC Darts", "https://feeds.bbci.co.uk/sport/darts/rss.xml", "en", NewsCategory.SPORT),
        FeedSource("The Guardian Sport", "https://www.theguardian.com/uk/sport/rss", "en", NewsCategory.SPORT),
        FeedSource("Sky Sports", "https://www.skysports.com/rss/12040", "en", NewsCategory.SPORT),
        FeedSource("Sky Sports Football", "https://www.skysports.com/rss/11095", "en", NewsCategory.SPORT),
        FeedSource("Sky Sports Darts", "https://www.skysports.com/rss/12290", "en", NewsCategory.SPORT),
        FeedSource("Autosport F1", "https://www.autosport.com/rss/feed/f1", "en", NewsCategory.SPORT),
        FeedSource(
            "Dartsnieuws.nl",
            "https://news.google.com/rss/search?q=site:dartsnieuws.com+when:7d&hl=nl&gl=NL&ceid=NL:nl",
            "nl",
            NewsCategory.SPORT,
        ),
        FeedSource(
            "Darts Wire (NL)",
            "https://news.google.com/rss/search?q=(darten+OR+darts+OR+PDC+OR+%22WK+darts%22+OR+%22Van+Gerwen%22+OR+Littler)+when:7d&hl=nl&gl=NL&ceid=NL:nl",
            "nl",
            NewsCategory.SPORT,
        ),
        FeedSource(
            "PDC Darts (EN)",
            "https://news.google.com/rss/search?q=(PDC+darts+OR+%22World+Darts+Championship%22+OR+dartsnews)+when:7d&hl=en-GB&gl=GB&ceid=GB:en",
            "en",
            NewsCategory.SPORT,
        ),
        FeedSource(
            "Sportnieuws.nl",
            "https://news.google.com/rss/search?q=site:sportnieuws.nl+when:2d&hl=nl&gl=NL&ceid=NL:nl",
            "nl",
            NewsCategory.SPORT,
        ),
        FeedSource(
            "ESPN NL",
            "https://news.google.com/rss/search?q=site:espn.nl&hl=nl&gl=NL&ceid=NL:nl",
            "nl",
            NewsCategory.SPORT,
        ),
        FeedSource(
            "GPblog / F1 (NL)",
            "https://news.google.com/rss/search?q=(site:gpblog.com/nl+OR+site:racingnews365.nl)+when:3d&hl=nl&gl=NL&ceid=NL:nl",
            "nl",
            NewsCategory.SPORT,
        ),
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
