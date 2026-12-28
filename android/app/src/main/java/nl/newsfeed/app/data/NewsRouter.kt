package nl.newsfeed.app.data

enum class SportSubTopic(val labelNl: String) {
    ALL("Alles"),
    DARTS("Darten"),
    FOOTBALL("Voetbal"),
    F1("Formule 1"),
    CYCLING("Wielrennen"),
    SKATING("Schaatsen"),
    TENNIS("Tennis"),
    OTHER("Overig"),
}

/**
 * Smart cross-category news router that prevents sports (darts, football, F1, cycling, etc.)
 * from polluting "Nederlands nieuws" or war/conflict tabs and automatically routes them to Sport.
 */
object NewsRouter {
    private val dartsRegex = wordRegex(
        "darten", "darts", "darter", "darters", "dartsspeler", "darttoernooi", "dartwereld",
        "pdc", "bdo", "wdf", "wk darts", "ek darts", "ally pally", "alexandra palace",
        "van gerwen", "mvg", "littler", "van barneveld", "barney", "humphries", "gerwyn price",
        "peter wright", "noppert", "dirk van duijvenbode", "van duijvenbode", "gian van veen",
        "wessel nijman", "raymond van barneveld", "dartbond", "negendarter", "nine-darter",
        "nine darter", "premier league darts", "world darts", "grand slam of darts",
        "dartsmatch", "matchplay", "uk open", "pdc-ranking", "180s", "triple 20", "checkout",
    )

    private val footballRegex = wordRegex(
        "voetbal", "voetballer", "voetballers", "eredivisie", "keuken kampioen", "kkd",
        "champions league", "europa league", "conference league", "knvb", "knvb-beker",
        "ajax", "psv", "feyenoord", "az alkmaar", "fc twente", "fc utrecht", "fc groningen",
        "sc heerenveen", "vitesse", "nec nijmegen", "sparta rotterdam", "go ahead eagles",
        "fortuna sittard", "heracles", "pec zwolle", "nac breda", "willem ii", "almere city",
        "oranjeleeuwinnen", "jong oranje", "elftal", "bondscoach", "doelpunt", "doelpunten",
        "hattrick", "strafschop", "penalty", "buitenspel", "rode kaart", "gele kaart",
        "premier league", "la liga", "bundesliga", "serie a", "ligue 1", "fa cup",
        "transfermarkt", "zomertransfer", "wintertransfer", "huurbasis", "bekerfinale",
        "voetbalclub", "real madrid", "fc barcelona", "manchester united", "manchester city",
        "liverpool", "arsenal", "chelsea", "bayern münchen", "juventus", "psg", "maccabi tel aviv",
    )

    private val f1Regex = wordRegex(
        "formule 1", "formula 1", "f1", "max verstappen", "verstappen", "red bull racing",
        "grand prix", "pole position", "kwalificatie", "sprintrace", "pitstop", "safety car",
        "mclaren", "scuderia ferrari", "mercedes-amg", "aston martin f1", "williams racing",
        "pirelli", "wereldtitel f1", "motogp", "indycar", "le mans", "dakar", "formule e",
        "coureur", "raceauto", "circuit zandvoort", "spa-francorchamps",
    )

    private val cyclingRegex = wordRegex(
        "wielrennen", "wielrenner", "wielrenster", "wielerploeg", "peloton", "tour de france",
        "giro d'italia", "vuelta", "veldrijden", "cyclocross", "van der poel", "pogacar",
        "vingegaard", "roglic", "evenepoel", "van aert", "amstel gold race", "luik-bastenaken-luik",
        "parijs-roubaix", "ronde van vlaanderen", "etappe", "sprintzege", "bergtrui", "gele trui",
        "tijdrit", "visma-lease a bike",
    )

    private val skatingRegex = wordRegex(
        "schaatsen", "schaatser", "schaatsster", "shorttrack", "kunstschaatsen", "thialf",
        "elfstedentocht", "wereldbeker schaatsen", "wk afstanden", "wk allround", "wk sprint",
        "suzan schulting", "jutta leerdam", "kjeld nuis", "patrick roest", "joy beune",
        "ijshockey", "marathon schaatsen",
    )

    private val tennisRegex = wordRegex(
        "tennis", "tennisser", "tennisster", "atp", "wta", "wimbledon", "roland garros",
        "us open", "australian open", "grand slam", "davis cup", "tallon griekspoor",
        "griekspoor", "botic van de zandschulp", "alcaraz", "sinner", "djokovic", "sabalenka",
        "swiatek", "tiebreak", "ace", "padel",
    )

    private val otherSportRegex = wordRegex(
        "olympische spelen", "olympisch", "paralympisch", "wereldkampioen", "wereldkampioenschap",
        "europees kampioen", "wereldrecord", "halve finale", "kwartfinale", "achtste finale",
        "finaleplaats", "titelverdediger", "play-offs", "playoffs", "podiumplaats", "gouden medaille",
        "zilveren medaille", "bronzen medaille", "boksen", "kickboksen", "glory", "rico verhoeven",
        "ufc", "mma", "atletiek", "zwemmen", "judoka", "judo", "hockey", "volleybal", "handbal",
        "basketbal", "nba", "korfbal", "honkbal", "softbal", "rugby", "roeien", "turnen", "golf",
        "snooker", "biljart", "biatlon", "alpineskiën", "curling", "badminton", "tafeltennis",
        "sportkoepel", "noc*nsf", "sportgala", "topsport", "eredivisiewedstrijd", "competitiewedstrijd",
        "wk-kwalificatie", "ek-kwalificatie", "wk-finale", "ek-finale", "wk ", "ek ",
    )

    private val hardNonSportRegex = wordRegex(
        "verkiezingen", "tweede kamer", "eerste kamer", "kabinet", "minister", "staatssecretaris",
        "regering", "rechtbank", "rechtszaak", "aangehouden", "politie", "brandweer", "oorlog",
        "luchtaanval", "raket", "beschieting", "airstrike", "missile", "drone strike", "shelling",
        "ceasefire", "wapenstilstand", "beurs", "inflatie", "rente", "aex", "aardbeving",
    )

    fun isSportArticle(title: String, summary: String): Boolean {
        val text = "$title $summary".lowercase()
        val hasStrongSport = dartsRegex.containsMatchIn(text) ||
            footballRegex.containsMatchIn(text) ||
            f1Regex.containsMatchIn(text) ||
            cyclingRegex.containsMatchIn(text) ||
            skatingRegex.containsMatchIn(text) ||
            tennisRegex.containsMatchIn(text)
        if (hasStrongSport) return true

        if (otherSportRegex.containsMatchIn(text)) {
            return !hardNonSportRegex.containsMatchIn(text)
        }
        // Special check for ambiguous short tokens ("wk", "ek", "nk") only with sporting context.
        return Regex("""\b(wk|ek|nk)\b""").containsMatchIn(text) &&
            !hardNonSportRegex.containsMatchIn(text) &&
            Regex("""\b(wint|verliest|finale|halve|kwart|ronde|medal|medaille|toernooi|titel|duel|zege|poule|selectie|coach|speler|team)\b""")
                .containsMatchIn(text)
    }

    fun isPureSportForWarGuard(title: String, summary: String): Boolean {
        val text = "$title $summary".lowercase()
        if (hardNonSportRegex.containsMatchIn(text)) return false
        return dartsRegex.containsMatchIn(text) ||
            footballRegex.containsMatchIn(text) ||
            f1Regex.containsMatchIn(text) ||
            cyclingRegex.containsMatchIn(text) ||
            tennisRegex.containsMatchIn(text)
    }

    fun detectSportSubTopic(title: String, summary: String): SportSubTopic {
        val text = "$title $summary".lowercase()
        return when {
            dartsRegex.containsMatchIn(text) -> SportSubTopic.DARTS
            footballRegex.containsMatchIn(text) -> SportSubTopic.FOOTBALL
            f1Regex.containsMatchIn(text) -> SportSubTopic.F1
            cyclingRegex.containsMatchIn(text) -> SportSubTopic.CYCLING
            skatingRegex.containsMatchIn(text) -> SportSubTopic.SKATING
            tennisRegex.containsMatchIn(text) -> SportSubTopic.TENNIS
            else -> SportSubTopic.OTHER
        }
    }

    fun routeCategory(sourceCategory: NewsCategory, title: String, summary: String): NewsCategory = when (sourceCategory) {
        NewsCategory.DUTCH -> if (isSportArticle(title, summary)) NewsCategory.SPORT else NewsCategory.DUTCH
        NewsCategory.WAR, NewsCategory.MIDDLE_EAST ->
            if (isPureSportForWarGuard(title, summary)) NewsCategory.SPORT else sourceCategory
        NewsCategory.SPORT -> NewsCategory.SPORT
    }

    private fun wordRegex(vararg terms: String): Regex {
        val body = terms.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it.trim()) }
        return Regex("""(?<![\p{L}\p{N}])(?:$body)(?![\p{L}\p{N}])""")
    }
}
