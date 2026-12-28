package nl.newsfeed.app

import com.google.common.truth.Truth.assertThat
import nl.newsfeed.app.data.FeedCatalog
import nl.newsfeed.app.data.NewsCategory
import nl.newsfeed.app.data.NewsRouter
import nl.newsfeed.app.data.RssClient
import nl.newsfeed.app.data.SportSubTopic
import org.junit.Test

class NewsRouterAndCatalogTest {
    @Test
    fun routesDartsAndOtherSportsOutOfDutchNewsIntoSport() {
        assertThat(
            NewsRouter.routeCategory(NewsCategory.DUTCH, "Michael van Gerwen naar halve finale WK darts in Ally Pally", ""),
        ).isEqualTo(NewsCategory.SPORT)
        assertThat(
            NewsRouter.routeCategory(NewsCategory.DUTCH, "Luke Littler gooit negendarter in PDC-finale", ""),
        ).isEqualTo(NewsCategory.SPORT)
        assertThat(
            NewsRouter.routeCategory(NewsCategory.DUTCH, "PSV wint topper van Ajax met 3-1 in de Eredivisie", ""),
        ).isEqualTo(NewsCategory.SPORT)
        assertThat(
            NewsRouter.routeCategory(NewsCategory.DUTCH, "Max Verstappen pakt pole position in Grand Prix", ""),
        ).isEqualTo(NewsCategory.SPORT)
        assertThat(
            NewsRouter.routeCategory(NewsCategory.DUTCH, "Mathieu van der Poel wint voorjaarsklassieker op de fiets", "wielrennen"),
        ).isEqualTo(NewsCategory.SPORT)
        assertThat(
            NewsRouter.routeCategory(NewsCategory.DUTCH, "Jutta Leerdam pakt goud in Thialf bij schaatsen", ""),
        ).isEqualTo(NewsCategory.SPORT)
    }

    @Test
    fun keepsDutchPoliticsEconomyAndWarNewsInCorrectTabs() {
        assertThat(
            NewsRouter.routeCategory(NewsCategory.DUTCH, "Tweede Kamer stemt over nieuwe begroting kabinet", ""),
        ).isEqualTo(NewsCategory.DUTCH)
        assertThat(
            NewsRouter.routeCategory(NewsCategory.DUTCH, "Inflatie stijgt licht volgens CBS", ""),
        ).isEqualTo(NewsCategory.DUTCH)
        assertThat(
            NewsRouter.routeCategory(NewsCategory.WAR, "Luchtaanval treft doelwit nabij Kharkiv", ""),
        ).isEqualTo(NewsCategory.WAR)
        assertThat(
            NewsRouter.routeCategory(NewsCategory.MIDDLE_EAST, "Maccabi Tel Aviv wint voetbalduel in Europa League", ""),
        ).isEqualTo(NewsCategory.SPORT)
    }

    @Test
    fun detectsSportSubTopicsAccurately() {
        assertThat(NewsRouter.detectSportSubTopic("Van Gerwen wint thriller op WK darts", "")).isEqualTo(SportSubTopic.DARTS)
        assertThat(NewsRouter.detectSportSubTopic("Feyenoord wint in de Champions League", "")).isEqualTo(SportSubTopic.FOOTBALL)
        assertThat(NewsRouter.detectSportSubTopic("Verstappen snelste in kwalificatie F1", "")).isEqualTo(SportSubTopic.F1)
        assertThat(NewsRouter.detectSportSubTopic("Pogacar pakt gele trui in Tour de France", "")).isEqualTo(SportSubTopic.CYCLING)
        assertThat(NewsRouter.detectSportSubTopic("Korte afstand schaatsen in Thialf", "")).isEqualTo(SportSubTopic.SKATING)
        assertThat(NewsRouter.detectSportSubTopic("Griekspoor naar kwartfinale ATP-toernooi", "")).isEqualTo(SportSubTopic.TENNIS)
    }

    @Test
    fun catalogHasOverOneHundredSourcesAndDedicatedDartsAndAlJazeera() {
        assertThat(FeedCatalog.sources.size).isAtLeast(100)
        assertThat(FeedCatalog.sources.map { it.name }).containsAtLeast(
            "Al Jazeera",
            "Al Jazeera Arabic",
            "Al Jazeera Live (EN)",
            "Al Jazeera Middle East",
            "Al Jazeera Breaking (EN)",
            "Het Parool",
            "BNR Nieuwsradio",
            "The War Zone",
            "USNI News",
            "Bellingcat",
            "Middle East Monitor",
            "Asharq Al-Awsat (EN)",
            "Dartsnieuws.nl",
            "Darts Wire (NL)",
            "BBC Darts",
            "Sky Sports Darts",
            "WielerFlits",
            "NOS Formule 1",
        )
        assertThat(FeedCatalog.sources.map { it.name }.distinct().size).isEqualTo(FeedCatalog.sources.size)
        assertThat(RssClient.isGoogleNewsUrl("https://news.google.com/rss/search?q=darts")).isTrue()
        assertThat(RssClient.isGoogleNewsUrl("https://feeds.nos.nl/nosnieuwsalgemeen")).isFalse()
    }
}
