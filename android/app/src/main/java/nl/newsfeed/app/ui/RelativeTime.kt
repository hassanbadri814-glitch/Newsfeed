package nl.newsfeed.app.ui

object RelativeTime {
    fun formatDutch(publishedAtMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        if (publishedAtMillis == null || publishedAtMillis <= 0L) return "onbekende tijd"
        val diff = (nowMillis - publishedAtMillis).coerceAtLeast(0L)
        val minutes = diff / 60_000
        val hours = diff / 3_600_000
        val days = diff / 86_400_000
        return when {
            minutes < 1 -> "zojuist"
            minutes == 1L -> "1 minuut geleden"
            minutes < 60 -> "$minutes minuten geleden"
            hours == 1L -> "1 uur geleden"
            hours < 24 -> "$hours uur geleden"
            days == 1L -> "gisteren"
            days < 7 -> "$days dagen geleden"
            else -> "$days dagen geleden"
        }
    }
}
