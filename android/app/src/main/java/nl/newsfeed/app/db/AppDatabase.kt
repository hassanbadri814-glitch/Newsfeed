package nl.newsfeed.app.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 3,
    exportSchema = true,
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
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_articles_categoryId_fetchedAtMillis ON articles(categoryId, fetchedAtMillis)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_articles_translated ON articles(translated)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_territory_snapshots_fetchedAtMillis ON territory_snapshots(fetchedAtMillis)",
                )
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "newsfeed.db")
                .addMigrations(MIGRATION_2_3)
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
    }
}
