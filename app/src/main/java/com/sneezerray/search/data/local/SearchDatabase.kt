package com.sneezerray.search.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
        DownloadRecordEntity::class
    ],
    version = 1,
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

    companion object {
        fun build(context: Context): SearchDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                SearchDatabase::class.java,
                "search_browser.db"
            ).build()
        }
    }
}
