package nl.newsfeed.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import nl.newsfeed.app.data.NewsRepository
import nl.newsfeed.app.data.RssClient
import nl.newsfeed.app.db.AppDatabase
import nl.newsfeed.app.db.RoomTranslationCache
import nl.newsfeed.app.map.MapRepository
import nl.newsfeed.app.translate.DutchTranslator
import nl.newsfeed.app.work.NewsRefreshWorker
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre

class NewsApp : Application(), ImageLoaderFactory {
    lateinit var database: AppDatabase
        private set
    lateinit var httpClient: OkHttpClient
        private set
    lateinit var repository: NewsRepository
        private set
    lateinit var mapRepository: MapRepository
        private set
    lateinit var translator: DutchTranslator
        private set
    lateinit var themePreferences: nl.newsfeed.app.ui.theme.ThemePreferences
        private set

    @Volatile
    private var mapLibreInitialized = false

    override fun onCreate() {
        super.onCreate()
        themePreferences = nl.newsfeed.app.ui.theme.ThemePreferences(this)
        // Do NOT initialize MapLibre synchronously here — lazy-init only when Map tab opens.
        httpClient = RssClient.defaultClient(cacheDir)
        database = AppDatabase.create(this)
        translator = DutchTranslator(RoomTranslationCache(database.translationDao()))
        repository = NewsRepository(
            database = database,
            rssClient = RssClient(httpClient, database.feedCacheDao()),
            translator = translator,
        )
        mapRepository = MapRepository(this, database, httpClient)
        NewsRefreshWorker.enqueue(this)
    }

    fun ensureMapLibreInitialized() {
        if (!mapLibreInitialized) {
            synchronized(this) {
                if (!mapLibreInitialized) {
                    MapLibre.getInstance(this)
                    mapLibreInitialized = true
                }
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_COMPLETE) {
            translator.close()
        }
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(httpClient)
            // Avoid expensive crossfade animations on rapid LazyColumn thumbnail scrolling.
            .crossfade(false)
            .respectCacheHeaders(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_images"))
                    .maxSizeBytes(48L * 1024 * 1024)
                    .build()
            }
            .build()
}
