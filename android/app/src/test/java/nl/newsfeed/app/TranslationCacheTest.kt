package nl.newsfeed.app

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import nl.newsfeed.app.translate.InMemoryTranslationCache
import nl.newsfeed.app.translate.LanguageDetector
import nl.newsfeed.app.translate.TranslationKeys
import nl.newsfeed.app.ui.RelativeTime
import org.junit.Test

class TranslationCacheTest {
    @Test
    fun dutchSourceAndDutchTextAreDetected() {
        assertThat(LanguageDetector.isDutch("Anything", "nl")).isTrue()
        assertThat(
            LanguageDetector.isDutch("Het kabinet is gevallen na een lange vergadering", "en"),
        ).isTrue()
        assertThat(
            LanguageDetector.isDutch("The cabinet collapsed after a long meeting", "en"),
        ).isFalse()
        assertThat(LanguageDetector.detectLanguageCode("The war continues overnight", "en"))
            .isEqualTo("en")
    }

    @Test
    fun cacheStoresAndReturnsTranslatedStrings() = runTest {
        val cache = InMemoryTranslationCache()
        val key = TranslationKeys.of("en", "World leaders meet")
        assertThat(cache.get(key)).isNull()

        cache.put(key, "en", "World leaders meet", "Wereldleiders komen bijeen")
        assertThat(cache.get(key)).isEqualTo("Wereldleiders komen bijeen")
        assertThat(cache.size()).isEqualTo(1)

        val sameKey = TranslationKeys.of("en", "World leaders meet")
        assertThat(cache.get(sameKey)).isEqualTo("Wereldleiders komen bijeen")
    }

    @Test
    fun relativeTimeIsDutch() {
        val now = 1_000_000_000_000L
        assertThat(RelativeTime.formatDutch(now - 10_000, now)).isEqualTo("zojuist")
        assertThat(RelativeTime.formatDutch(now - 60_000, now)).isEqualTo("1 minuut geleden")
        assertThat(RelativeTime.formatDutch(now - 5 * 60_000, now)).isEqualTo("5 minuten geleden")
        assertThat(RelativeTime.formatDutch(now - 3_600_000, now)).isEqualTo("1 uur geleden")
        assertThat(RelativeTime.formatDutch(now - 86_400_000, now)).isEqualTo("gisteren")
    }
}
