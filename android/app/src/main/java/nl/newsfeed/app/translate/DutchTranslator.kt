package nl.newsfeed.app.translate

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

enum class ModelStatus {
    IDLE,
    DOWNLOADING,
    READY,
    ERROR,
}

data class TranslatorState(
    val status: ModelStatus = ModelStatus.IDLE,
    val message: String = "",
    val progress: Float = 0f,
    val downloadedLanguages: List<String> = emptyList(),
    val translatedCount: Int = 0,
    val pendingCount: Int = 0,
)

class DutchTranslator(
    private val cache: TranslationCache,
) {
    private val translators = ConcurrentHashMap<String, Translator>()
    private val downloadMutex = Mutex()
    private val languageIdentifier = LanguageIdentification.getClient()
    private val _state = MutableStateFlow(
        TranslatorState(ModelStatus.IDLE, "Vertaalmodel nog niet geladen"),
    )
    val state: StateFlow<TranslatorState> = _state

    suspend fun ensureDutchModel(): TranslatorState = downloadMutex.withLock {
        _state.value = _state.value.copy(
            status = ModelStatus.DOWNLOADING,
            message = "Engels → Nederlands model downloaden…",
            progress = 0.15f,
        )
        return try {
            val english = translatorFor("en")
            english.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            _state.value = _state.value.copy(progress = 0.7f, message = "Vertaalmodellen controleren…")
            val downloaded = downloadedModels().sorted()
            val ready = TranslatorState(
                status = ModelStatus.READY,
                message = "Vertaalmodel gereed",
                progress = 1f,
                downloadedLanguages = downloaded,
                translatedCount = _state.value.translatedCount,
                pendingCount = _state.value.pendingCount,
            )
            _state.value = ready
            ready
        } catch (error: Exception) {
            val failed = TranslatorState(
                status = ModelStatus.ERROR,
                message = "Vertaalmodel downloaden mislukt: ${error.message ?: "onbekende fout"}",
                progress = 0f,
                downloadedLanguages = downloadedModels().sorted(),
            )
            _state.value = failed
            failed
        }
    }

    fun markBatchProgress(done: Int, total: Int) {
        _state.value = _state.value.copy(
            translatedCount = done,
            pendingCount = (total - done).coerceAtLeast(0),
            message = if (total == 0) _state.value.message else "Vertalen $done/$total",
        )
    }

    suspend fun detectLanguage(text: String, sourceLanguage: String?): String {
        if (LanguageDetector.isDutch(text, sourceLanguage)) return "nl"
        return try {
            val code = languageIdentifier.identifyLanguage(text).await()
            if (code == "und" || code.isBlank()) {
                LanguageDetector.detectLanguageCode(text, sourceLanguage)
            } else {
                code
            }
        } catch (_: Exception) {
            LanguageDetector.detectLanguageCode(text, sourceLanguage)
        }
    }

    suspend fun translateToDutch(text: String, sourceLanguage: String?): Pair<String, Boolean> {
        val original = text.trim()
        if (original.isBlank()) return original to false

        val detected = detectLanguage(original, sourceLanguage)
        if (detected == "nl" || LanguageDetector.isDutch(original, sourceLanguage)) {
            return original to false
        }

        val lang = TranslateLanguage.fromLanguageTag(detected) ?: TranslateLanguage.ENGLISH
        if (lang == TranslateLanguage.DUTCH) return original to false

        val key = TranslationKeys.of(lang, original)
        cache.get(key)?.let { cached ->
            return cached to (cached != original)
        }

        return try {
            val translator = translatorFor(lang)
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            val translated = translator.translate(original).await().trim()
            if (translated.isNotBlank()) {
                cache.put(key, lang, original, translated)
                translated to (translated != original)
            } else {
                original to false
            }
        } catch (_: Exception) {
            original to false
        }
    }

    fun close() {
        translators.values.forEach { it.close() }
        translators.clear()
        languageIdentifier.close()
    }

    private fun translatorFor(language: String): Translator {
        val source = TranslateLanguage.fromLanguageTag(language) ?: TranslateLanguage.ENGLISH
        return translators.getOrPut(source) {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(source)
                .setTargetLanguage(TranslateLanguage.DUTCH)
                .build()
            Translation.getClient(options)
        }
    }

    companion object {
        suspend fun downloadedModels(): Set<String> {
            return try {
                RemoteModelManager.getInstance()
                    .getDownloadedModels(TranslateRemoteModel::class.java)
                    .await()
                    .map { it.language }
                    .toSet()
            } catch (_: Exception) {
                emptySet()
            }
        }
    }
}
