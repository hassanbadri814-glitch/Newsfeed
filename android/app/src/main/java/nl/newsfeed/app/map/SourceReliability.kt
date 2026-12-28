package nl.newsfeed.app.map

enum class SourceTier(val labelNl: String, val baseScore: Int) {
    OFFICIAL("Officieel / Persbureau", 58),
    MAJOR("Grote zender", 46),
    OSINT_X("OSINT / X-breaking", 34),
}

enum class ReliabilityLevel(val labelNl: String, val hexColor: String) {
    VERIFIED("Bevestigd", "#10B981"),
    HIGH("Hoog", "#38BDF8"),
    MEDIUM("Gemiddeld", "#FBBF24"),
    SINGLE("Enkele bron", "#94A3B8"),
}

data class ReliabilityAssessment(
    val score: Int,
    val level: ReliabilityLevel,
    val tier: SourceTier,
    val isXSource: Boolean,
    val isVerified: Boolean,
)

/**
 * Transparent source-credibility + corroboration + geolocation-precision scorer
 * so users can separate verified strikes from single-source rumors in real time.
 */
object SourceReliability {
    private val tier1Tokens = arrayOf(
        "reuters", "bbc", "nos", "dw ", "france 24", "ukmto", "centcom",
        "isw", "uk defence intel", "naval news", "deepstate", "reliefweb",
    )
    private val tier2Tokens = arrayOf(
        "al jazeera", "sky news arabia", "asharq", "al hadath", "al arabiya",
        "guardian", "times of israel", "haaretz", "jerusalem post",
        "kyiv independent", "ukrinform", "al-monitor", "middle east eye",
        "war on the rocks", "defense blog", "euronews",
    )

    fun tierFor(sourceName: String): SourceTier {
        val low = sourceName.lowercase()
        val isX = sourceName.startsWith("X · ")
        if (isX) {
            return if ("al jazeera" in low || "al hadath" in low || "sky / asharq" in low) {
                SourceTier.MAJOR
            } else {
                SourceTier.OSINT_X
            }
        }
        if (tier1Tokens.any { it in low }) return SourceTier.OFFICIAL
        if (tier2Tokens.any { it in low }) return SourceTier.MAJOR
        return SourceTier.OSINT_X
    }

    fun assess(
        sourceName: String,
        corroborationCount: Int,
        precision: LocationPrecision,
        hasExactEventType: Boolean,
    ): ReliabilityAssessment {
        val isX = sourceName.startsWith("X · ")
        val tier = tierFor(sourceName)
        val corrBonus = when {
            corroborationCount >= 4 -> 32
            corroborationCount == 3 -> 26
            corroborationCount == 2 -> 18
            else -> 0
        }
        val typeBonus = if (hasExactEventType) 6 else 0
        val rawScore = (tier.baseScore + corrBonus + precision.scoreBonus + typeBonus).coerceIn(10, 100)
        val verified = corroborationCount >= 2 || (tier == SourceTier.OFFICIAL && precision != LocationPrecision.COUNTRY)
        val level = when {
            verified && rawScore >= 72 -> ReliabilityLevel.VERIFIED
            rawScore >= 60 -> ReliabilityLevel.HIGH
            rawScore >= 45 -> ReliabilityLevel.MEDIUM
            else -> ReliabilityLevel.SINGLE
        }
        return ReliabilityAssessment(
            score = rawScore,
            level = level,
            tier = tier,
            isXSource = isX,
            isVerified = verified,
        )
    }
}
