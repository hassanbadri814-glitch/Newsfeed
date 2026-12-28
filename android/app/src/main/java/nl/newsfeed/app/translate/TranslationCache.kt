package nl.newsfeed.app.translate

interface TranslationCache {
    suspend fun get(cacheKey: String): String?
    suspend fun put(cacheKey: String, sourceLanguage: String, original: String, translated: String)
}

class InMemoryTranslationCache : TranslationCache {
    private val store = LinkedHashMap<String, String>()

    override suspend fun get(cacheKey: String): String? = store[cacheKey]

    override suspend fun put(
        cacheKey: String,
        sourceLanguage: String,
        original: String,
        translated: String,
    ) {
        store[cacheKey] = translated
    }

    fun size(): Int = store.size
}

object TranslationKeys {
    private val whitespaceRegex = Regex("\\s+")

    fun of(sourceLanguage: String, original: String): String {
        val normalized = whitespaceRegex.replace(original.trim(), " ")
        return "${sourceLanguage.lowercase()}::${normalized.hashCode()}::${normalized.length}"
    }
}
