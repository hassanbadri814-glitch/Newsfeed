package nl.newsfeed.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import nl.newsfeed.app.db.FeedCacheDao
import nl.newsfeed.app.db.FeedCacheEntity
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class RssClient(
    private val client: OkHttpClient,
    private val feedCacheDao: FeedCacheDao,
) {
    private val directGate = Semaphore(MAX_CONCURRENT_DIRECT)
    private val googleNewsGate = Semaphore(MAX_CONCURRENT_GNEWS)

    suspend fun fetchAll(sources: List<FeedSource>): List<FeedFetchResult> = coroutineScope {
        sources.map { source ->
            async {
                val isGNews = isGoogleNewsUrl(source.url)
                if (isGNews) {
                    googleNewsGate.withPermit {
                        delay(GNEWS_SPACING_MS)
                        fetchOne(source)
                    }
                } else {
                    directGate.withPermit { fetchOne(source) }
                }
            }
        }.awaitAll()
    }

    suspend fun fetchOne(source: FeedSource): FeedFetchResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val cached = feedCacheDao.get(source.name)
        val agents = listOf(BROWSER_UA, APP_UA)
        var lastError = "Onbekende fout"
        var lastCode: Int? = null

        var stopRetrying = false
        for ((index, agent) in agents.withIndex()) {
            try {
                val requestBuilder = Request.Builder()
                    .url(source.url)
                    .header("User-Agent", agent)
                    .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
                    .get()
                cached?.etag?.takeIf { it.isNotBlank() }?.let { requestBuilder.header("If-None-Match", it) }
                cached?.lastModified?.takeIf { it.isNotBlank() }?.let { requestBuilder.header("If-Modified-Since", it) }

                var retryAfterBackoff = false
                client.newCall(requestBuilder.build()).execute().use { response ->
                    lastCode = response.code
                    if (response.code == 304 && cached != null) {
                        return@withContext FeedFetchResult(
                            source = source,
                            items = emptyList(),
                            durationMs = System.currentTimeMillis() - started,
                            fromCache = true,
                            httpCode = 304,
                            notModified = true,
                        )
                    }
                    if (!response.isSuccessful) {
                        lastError = "HTTP ${response.code}"
                        if (response.code == 429 && index == 0) {
                            retryAfterBackoff = true
                        } else if (index == 0 && response.code !in RETRY_UA_CODES) {
                            stopRetrying = true
                        }
                        return@use
                    }
                    val body = response.body?.readTextLimited(MAX_FEED_BYTES).orEmpty()
                    if (!looksLikeFeed(body)) {
                        lastError = "Geen geldige feed"
                        if (index != 0) stopRetrying = true
                        return@use
                    }
                    val parsed = FeedParser.parse(body)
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
                        items = parsed,
                        durationMs = System.currentTimeMillis() - started,
                        fromCache = response.cacheResponse != null && response.networkResponse == null,
                        httpCode = response.code,
                    )
                }
                if (retryAfterBackoff) delay(RATE_LIMIT_BACKOFF_MS)
                if (stopRetrying) break
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                lastError = error.message ?: error.javaClass.simpleName
                if (error is IOException) break
            }
        }

        if (cached != null) {
            return@withContext FeedFetchResult(
                source = source,
                items = emptyList(),
                error = lastError,
                durationMs = System.currentTimeMillis() - started,
                fromCache = true,
                httpCode = lastCode,
                notModified = true,
            )
        }

        val fallback = source.fallbackUrl
        if (!fallback.isNullOrBlank() && fallback != source.url) {
            val fallbackResult = fetchOne(source.copy(url = fallback, fallbackUrl = null))
            if (fallbackResult.items.isNotEmpty() || fallbackResult.notModified) {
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
        const val MAX_CONCURRENT_REQUESTS = 12
        const val MAX_CONCURRENT_DIRECT = 12
        const val MAX_CONCURRENT_GNEWS = 2
        const val GNEWS_SPACING_MS = 220L
        const val RATE_LIMIT_BACKOFF_MS = 900L
        const val MAX_FEED_BYTES = 5 * 1024 * 1024
        private val RETRY_UA_CODES = setOf(401, 403, 406, 429)

        const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        const val APP_UA = "NewsfeedAndroid/2.3 (https://github.com/hassanbadri814-glitch/Newsfeed)"

        fun isGoogleNewsUrl(url: String): Boolean =
            url.contains("news.google.com/rss", ignoreCase = true)

        fun looksLikeFeed(body: String): Boolean {
            if (body.isBlank()) return false
            return body.contains("<rss", ignoreCase = true) ||
                body.contains("<feed", ignoreCase = true) ||
                body.contains("<item", ignoreCase = true) ||
                body.contains("<entry", ignoreCase = true)
        }

        fun ResponseBody.readTextLimited(maxBytes: Int): String {
            byteStream().use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        throw IOException("Feed overschrijdt limiet van ${maxBytes / (1024 * 1024)} MB")
                    }
                    output.write(buffer, 0, read)
                }
                return output.toString(Charsets.UTF_8.name())
            }
        }

        fun defaultClient(cacheDir: File): OkHttpClient =
            OkHttpClient.Builder()
                .cache(Cache(File(cacheDir, "http_feed_cache"), 32L * 1024 * 1024))
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .callTimeout(12, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
    }
}
