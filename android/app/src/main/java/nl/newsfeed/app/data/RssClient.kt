package nl.newsfeed.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import nl.newsfeed.app.db.FeedCacheDao
import nl.newsfeed.app.db.FeedCacheEntity
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class RssClient(
    private val client: OkHttpClient,
    private val feedCacheDao: FeedCacheDao,
) {
    suspend fun fetchAll(sources: List<FeedSource>): List<FeedFetchResult> = coroutineScope {
        val gate = Semaphore(8)
        sources.map { source ->
            async { gate.withPermit { fetchOne(source) } }
        }.awaitAll()
    }

    suspend fun fetchOne(source: FeedSource): FeedFetchResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val cached = feedCacheDao.get(source.name)
        val agents = listOf(BROWSER_UA, APP_UA)
        var lastError = "Onbekende fout"
        var lastCode: Int? = null

        for (agent in agents) {
            try {
                val requestBuilder = Request.Builder()
                    .url(source.url)
                    .header("User-Agent", agent)
                    .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
                    .get()
                cached?.etag?.takeIf { it.isNotBlank() }?.let { requestBuilder.header("If-None-Match", it) }
                cached?.lastModified?.takeIf { it.isNotBlank() }?.let { requestBuilder.header("If-Modified-Since", it) }

                client.newCall(requestBuilder.build()).execute().use { response ->
                    lastCode = response.code
                    if (response.code == 304 && cached != null) {
                        val parsed = FeedParser.parse(cached.body)
                        return@withContext FeedFetchResult(
                            source = source,
                            items = parsed,
                            durationMs = System.currentTimeMillis() - started,
                            fromCache = true,
                            httpCode = 304,
                        )
                    }
                    if (!response.isSuccessful) {
                        lastError = "HTTP ${response.code}"
                        return@use
                    }
                    val body = response.body?.string().orEmpty()
                    if (!looksLikeFeed(body)) {
                        lastError = "Geen geldige feed"
                        return@use
                    }
                    feedCacheDao.upsert(
                        FeedCacheEntity(
                            sourceName = source.name,
                            etag = response.header("ETag"),
                            lastModified = response.header("Last-Modified"),
                            body = body,
                            storedAtMillis = System.currentTimeMillis(),
                        ),
                    )
                    return@withContext FeedFetchResult(
                        source = source,
                        items = FeedParser.parse(body),
                        durationMs = System.currentTimeMillis() - started,
                        fromCache = response.cacheResponse != null && response.networkResponse == null,
                        httpCode = response.code,
                    )
                }
            } catch (error: Exception) {
                lastError = error.message ?: error.javaClass.simpleName
            }
        }

        if (cached != null) {
            return@withContext FeedFetchResult(
                source = source,
                items = FeedParser.parse(cached.body),
                error = lastError,
                durationMs = System.currentTimeMillis() - started,
                fromCache = true,
                httpCode = lastCode,
            )
        }

        val fallback = source.fallbackUrl
        if (!fallback.isNullOrBlank() && fallback != source.url) {
            val fallbackResult = fetchOne(source.copy(url = fallback, fallbackUrl = null))
            if (fallbackResult.items.isNotEmpty()) {
                return@withContext fallbackResult.copy(
                    source = source,
                    error = lastError,
                    durationMs = System.currentTimeMillis() - started,
                )
            }
        }

        FeedFetchResult(
            source = source,
            items = emptyList(),
            error = lastError,
            durationMs = System.currentTimeMillis() - started,
            httpCode = lastCode,
        )
    }

    companion object {
        const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        const val APP_UA = "NewsfeedAndroid/1.0 (https://github.com/hassanbadri814-glitch/Newsfeed)"

        fun looksLikeFeed(body: String): Boolean {
            if (body.isBlank()) return false
            val lower = body.lowercase()
            return lower.contains("<rss") || lower.contains("<feed") || lower.contains("<item") || lower.contains("<entry")
        }

        fun defaultClient(cacheDir: File): OkHttpClient =
            OkHttpClient.Builder()
                .cache(Cache(File(cacheDir, "http_feed_cache"), 20L * 1024 * 1024))
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .callTimeout(18, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
    }
}
