package com.sneezerray.search.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookmarkFolderEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        SearchHistoryEntity::class,
        FavoriteShortcutEntity::class,
        TabGroupEntity::class,
        SavedTabEntity::class,
        SitePermissionEntity::class,
        CustomBlockRuleEntity::class,
        AllowlistDomainEntity::class,
        ExtensionScriptEntity::class,
        DownloadRecordEntity::class,
        WeatherCacheEntity::class,
        DiscoverCacheEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class SearchDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun shortcutDao(): ShortcutDao
    abstract fun tabSessionDao(): TabSessionDao
    abstract fun sitePermissionDao(): SitePermissionDao
    abstract fun contentBlockDao(): ContentBlockDao
    abstract fun extensionDao(): ExtensionDao
    abstract fun downloadDao(): DownloadDao
    abstract fun weatherDao(): WeatherDao
    abstract fun discoverCacheDao(): DiscoverCacheDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE download_records ADD COLUMN bytesDownloaded INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE download_records ADD COLUMN etag TEXT")
                db.execSQL("ALTER TABLE download_records ADD COLUMN acceptRanges INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE download_records ADD COLUMN errorMessage TEXT")
                db.execSQL("ALTER TABLE download_records ADD COLUMN speedBytesPerSec INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE download_records ADD COLUMN etaSeconds INTEGER NOT NULL DEFAULT -1")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS weather_cache (
                        id INTEGER PRIMARY KEY NOT NULL,
                        temperatureC REAL NOT NULL,
                        apparentTemperatureC REAL NOT NULL,
                        humidityPercent INTEGER NOT NULL,
                        weatherCode INTEGER NOT NULL,
                        placeLabel TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS discover_cache (
                        id TEXT PRIMARY KEY NOT NULL,
                        title TEXT NOT NULL,
                        source TEXT NOT NULL,
                        url TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        publishedAt TEXT NOT NULL,
                        imageUrl TEXT,
                        cachedAt INTEGER NOT NULL
                    )""".trimIndent()
                )
            }
        }

        fun build(context: Context): SearchDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                SearchDatabase::class.java,
                "search_browser.db"
            ).addMigrations(MIGRATION_1_2).build()
        }
    }
}
