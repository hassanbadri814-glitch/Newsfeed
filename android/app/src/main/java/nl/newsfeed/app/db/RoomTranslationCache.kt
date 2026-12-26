package nl.newsfeed.app.db

import nl.newsfeed.app.translate.TranslationCache

class RoomTranslationCache(
    private val dao: TranslationDao,
) : TranslationCache {
    override suspend fun get(cacheKey: String): String? = dao.getTranslated(cacheKey)

    override suspend fun put(
        cacheKey: String,
        sourceLanguage: String,
        original: String,
        translated: String,
    ) {
        dao.upsert(
            TranslationEntity(
                cacheKey = cacheKey,
                sourceLanguage = sourceLanguage,
                original = original,
                translated = translated,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }
}
