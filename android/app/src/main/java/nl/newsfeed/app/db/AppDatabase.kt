package nl.newsfeed.app.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ArticleEntity::class,
        TranslationEntity::class,
        BookmarkEntity::class,
        ReadStateEntity::class,
        SourceHealthEntity::class,
        FeedCacheEntity::class,
        TerritorySnapshotEntity::class,
        VisitStateEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
    abstract fun translationDao(): TranslationDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun readStateDao(): ReadStateDao
    abstract fun sourceHealthDao(): SourceHealthDao
    abstract fun feedCacheDao(): FeedCacheDao
    abstract fun territorySnapshotDao(): TerritorySnapshotDao
    abstract fun visitStateDao(): VisitStateDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "newsfeed.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
