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
import nl.newsfeed.app.translate.DutchTranslator
import nl.newsfeed.app.work.NewsRefreshWorker

class NewsApp : Application(), ImageLoaderFactory {
    lateinit var database: AppDatabase
        private set
    lateinit var repository: NewsRepository
        private set
    lateinit var translator: DutchTranslator
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.create(this)
        translator = DutchTranslator(RoomTranslationCache(database.translationDao()))
        repository = NewsRepository(
            database = database,
            rssClient = RssClient(RssClient.defaultClient(cacheDir), database.feedCacheDao()),
            translator = translator,
        )
        NewsRefreshWorker.enqueue(this)
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .crossfade(true)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_images"))
                    .maxSizeBytes(40L * 1024 * 1024)
                    .build()
            }
            .build()
}
