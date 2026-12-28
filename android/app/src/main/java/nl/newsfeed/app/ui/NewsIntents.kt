package nl.newsfeed.app.ui

sealed interface NewsIntent {
    data class SelectCategory(val index: Int) : NewsIntent
    data class Search(val query: String) : NewsIntent
    data object Refresh : NewsIntent
    data class OpenArticle(val id: String) : NewsIntent
    data object CloseArticle : NewsIntent
    data class ToggleOriginal(val id: String) : NewsIntent
    data class ToggleBookmark(val id: String) : NewsIntent
    data object ToggleSearch : NewsIntent
    data object ToggleSources : NewsIntent
    data object ToggleSaved : NewsIntent
    data object RetryTranslationModel : NewsIntent
    data object DownloadArabicModel : NewsIntent
    data object ToggleBriefing : NewsIntent
    data object ToggleNewOnly : NewsIntent
    data class SelectSportSubTopic(val topic: nl.newsfeed.app.data.SportSubTopic) : NewsIntent
    data class SelectTab(val tab: AppTab) : NewsIntent
}

enum class AppTab(val labelNl: String) {
    NEWS("Nieuws"),
    MAP("Kaart"),
    SAVED("Opgeslagen"),
}
