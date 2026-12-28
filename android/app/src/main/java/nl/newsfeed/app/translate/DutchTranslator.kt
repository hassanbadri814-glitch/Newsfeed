package nl.newsfeed.app.translate

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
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
    private val failedModelBackoff = ConcurrentHashMap<String, Long>()
    private val downloadMutex = Mutex()
    private val _state = MutableStateFlow(
        TranslatorState(ModelStatus.IDLE, "Vertaalmodel wordt op de achtergrond gecontroleerd"),
    )
    val state: StateFlow<TranslatorState> = _state

    @Volatile
    private var lastProgressAt = 0L

    @Volatile
    private var cachedModels: Set<String> = emptySet()

    suspend fun refreshDownloadedModels(): Set<String> = withContext(Dispatchers.IO) {
        val loaded = downloadedModels()
        cachedModels = loaded
        if (loaded.contains(TranslateLanguage.ENGLISH) && _state.value.status == ModelStatus.IDLE) {
            _state.value = _state.value.copy(
                status = ModelStatus.READY,
                message = "Vertaalmodel gereed",
                progress = 1f,
                downloadedLanguages = loaded.sorted(),
            )
        }
        loaded
    }

    suspend fun ensureDutchModel(): TranslatorState = ensureModel(TranslateLanguage.ENGLISH, "Engels")

    suspend fun ensureArabicModel(): TranslatorState = ensureModel(TranslateLanguage.ARABIC, "Arabisch")

    suspend fun ensureModel(languageTag: String, labelNl: String): TranslatorState = downloadMutex.withLock {
        withContext(Dispatchers.IO) {
            val lang = TranslateLanguage.fromLanguageTag(languageTag) ?: TranslateLanguage.ENGLISH
            _state.value = _state.value.copy(
                status = ModelStatus.DOWNLOADING,
                message = "$labelNl → Nederlands model downloaden…",
                progress = 0.25f,
            )
            try {
                val client = translatorFor(lang)
                client.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
                _state.value = _state.value.copy(progress = 0.8f, message = "Vertaalmodellen controleren…")
                val downloaded = downloadedModels()
                cachedModels = downloaded
                failedModelBackoff.remove(lang)
                val ready = TranslatorState(
                    status = ModelStatus.READY,
                    message = "Vertaalmodel gereed (${downloaded.sorted().joinToString()})",
                    progress = 1f,
                    downloadedLanguages = downloaded.sorted(),
                    translatedCount = _state.value.translatedCount,
                    pendingCount = _state.value.pendingCount,
                )
                _state.value = ready
                ready
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                val failed = TranslatorState(
                    status = ModelStatus.ERROR,
                    message = "$labelNl vertaalmodel downloaden mislukt: ${error.message ?: "onbekende fout"}",
                    progress = 0f,
                    downloadedLanguages = downloadedModels().sorted(),
                )
                _state.value = failed
                failed
            }
        }
    }


    fun markBatchProgress(done: Int, total: Int) {
        val now = System.currentTimeMillis()
        val finished = total == 0 || done >= total
        if (!finished && done % 10 != 0 && now - lastProgressAt < 450L) return
        lastProgressAt = now
        _state.value = _state.value.copy(
            translatedCount = done,
            pendingCount = (total - done).coerceAtLeast(0),
            message = when {
                total == 0 -> _state.value.message
                done >= total -> "Vertalingen bijgewerkt ($done)"
                else -> "Vertalen $done/$total"
            },
        )
    }

    suspend fun translateToDutch(
        text: String,
        sourceLanguage: String?,
        precheckedDownloadedModels: Set<String>? = null,
    ): Pair<String, Boolean> = withContext(Dispatchers.Default) {
        val original = text.trim()
        if (original.isBlank()) return@withContext original to false

        if (LanguageDetector.isDutch(original, sourceLanguage)) {
            return@withContext original to false
        }

        val detected = sourceLanguage?.lowercase()?.takeIf { it.isNotBlank() && it != "nl" }
            ?: LanguageDetector.detectLanguageCode(original, sourceLanguage)
        val lang = TranslateLanguage.fromLanguageTag(detected) ?: TranslateLanguage.ENGLISH
        if (lang == TranslateLanguage.DUTCH) return@withContext original to false

        val key = TranslationKeys.of(lang, original)
        cache.get(key)?.let { cached ->
            return@withContext cached to (cached != original)
        }

        val now = System.currentTimeMillis()
        val failedUntil = failedModelBackoff[lang] ?: 0L
        if (now < failedUntil) return@withContext original to false

        val knownModels = precheckedDownloadedModels ?: cachedModels
        if (knownModels.isNotEmpty() && lang !in knownModels) {
            // Avoid blocking every batch item on downloading unexpected rare language models.
            if (lang != TranslateLanguage.ENGLISH) {
                return@withContext original to false
            }
        }

        try {
            val translator = translatorFor(lang)
            if (lang !in knownModels) {
                translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
                cachedModels = downloadedModels()
            }
            val translated = translator.translate(original).await().trim()
            if (translated.isNotBlank()) {
                cache.put(key, lang, original, translated)
                translated to (translated != original)
            } else {
                original to false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failedModelBackoff[lang] = System.currentTimeMillis() + MODEL_RETRY_BACKOFF_MS
            original to false
        }
    }

    fun close() {
        translators.values.forEach { it.close() }
        translators.clear()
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
        private const val MODEL_RETRY_BACKOFF_MS = 2 * 60 * 1000L

        suspend fun downloadedModels(): Set<String> {
            return try {
                RemoteModelManager.getInstance()
                    .getDownloadedModels(TranslateRemoteModel::class.java)
                    .await()
                    .map { it.language }
                    .toSet()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptySet()
            }
        }
    }
}
