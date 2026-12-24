package com.sneezerray.search.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmark_folders ORDER BY name ASC")
    fun observeFolders(): Flow<List<BookmarkFolderEntity>>

    @Query("SELECT * FROM bookmark_folders ORDER BY name ASC")
    suspend fun getAllFoldersOnce(): List<BookmarkFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: BookmarkFolderEntity)

    @Query("DELETE FROM bookmark_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: String)

    @Query("UPDATE bookmarks SET folderId = NULL WHERE folderId = :folderId")
    suspend fun moveBookmarksToRoot(folderId: String)

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    suspend fun getAllBookmarksOnce(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM browsing_history ORDER BY visitedAt DESC LIMIT 300")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM browsing_history ORDER BY visitedAt DESC LIMIT 500")
    suspend fun getAllHistoryOnce(): List<HistoryEntity>

    @Insert
    suspend fun insertHistory(entry: HistoryEntity)

    @Query("DELETE FROM browsing_history WHERE id = :id")
    suspend fun deleteHistoryItem(id: Long)

    @Query("DELETE FROM browsing_history")
    suspend fun clearAllHistory()

    @Query("SELECT * FROM browsing_history WHERE title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%' ORDER BY visitedAt DESC LIMIT 8")
    suspend fun searchHistory(query: String): List<HistoryEntity>

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 50")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchQuery(entry: SearchHistoryEntity)

    @Query("SELECT * FROM search_history WHERE `query` LIKE '%' || :prefix || '%' ORDER BY searchedAt DESC LIMIT 6")
    suspend fun searchQueries(prefix: String): List<SearchHistoryEntity>

    @Query("DELETE FROM search_history WHERE `query` = :query")
    suspend fun deleteSearchQuery(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()
}

@Dao
interface ShortcutDao {
    @Query("SELECT * FROM favorite_shortcuts ORDER BY sortOrder ASC")
    fun observeShortcuts(): Flow<List<FavoriteShortcutEntity>>

    @Query("SELECT * FROM favorite_shortcuts ORDER BY sortOrder ASC")
    suspend fun getShortcutsOnce(): List<FavoriteShortcutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShortcut(shortcut: FavoriteShortcutEntity)

    @Query("DELETE FROM favorite_shortcuts WHERE id = :id")
    suspend fun deleteShortcut(id: String)

    @Query("SELECT COUNT(*) FROM favorite_shortcuts")
    suspend fun count(): Int
}

@Dao
interface TabSessionDao {
    @Query("SELECT * FROM tab_groups ORDER BY createdAt ASC")
    fun observeGroups(): Flow<List<TabGroupEntity>>

    @Query("SELECT * FROM tab_groups ORDER BY createdAt ASC")
    suspend fun getGroupsOnce(): List<TabGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: TabGroupEntity)

    @Query("DELETE FROM tab_groups WHERE id = :groupId")
    suspend fun deleteGroup(groupId: String)

    @Query("UPDATE saved_tabs SET groupId = NULL WHERE groupId = :groupId")
    suspend fun ungroupTabs(groupId: String)

    @Query("SELECT * FROM saved_tabs ORDER BY position ASC")
    suspend fun getSavedTabsOnce(): List<SavedTabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTabs(tabs: List<SavedTabEntity>)

    @Query("DELETE FROM saved_tabs")
    suspend fun clearSavedTabs()
}

@Dao
interface SitePermissionDao {
    @Query("SELECT * FROM site_permissions ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SitePermissionEntity>>

    @Query("SELECT * FROM site_permissions WHERE origin = :origin LIMIT 1")
    suspend fun getByOrigin(origin: String): SitePermissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(permission: SitePermissionEntity)

    @Query("DELETE FROM site_permissions WHERE origin = :origin")
    suspend fun deleteOrigin(origin: String)

    @Query("DELETE FROM site_permissions")
    suspend fun clearAll()
}

@Dao
interface ContentBlockDao {
    @Query("SELECT * FROM custom_block_rules ORDER BY createdAt DESC")
    fun observeCustomRules(): Flow<List<CustomBlockRuleEntity>>

    @Query("SELECT * FROM custom_block_rules")
    suspend fun getCustomRulesOnce(): List<CustomBlockRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: CustomBlockRuleEntity)

    @Query("DELETE FROM custom_block_rules WHERE pattern = :pattern")
    suspend fun deleteRule(pattern: String)

    @Query("SELECT * FROM allowlist_domains ORDER BY addedAt DESC")
    fun observeAllowlist(): Flow<List<AllowlistDomainEntity>>

    @Query("SELECT * FROM allowlist_domains")
    suspend fun getAllowlistOnce(): List<AllowlistDomainEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllowlist(entry: AllowlistDomainEntity)

    @Query("DELETE FROM allowlist_domains WHERE domain = :domain")
    suspend fun deleteAllowlist(domain: String)
}

@Dao
interface ExtensionDao {
    @Query("SELECT * FROM extension_scripts ORDER BY isBuiltIn DESC, name ASC")
    fun observeExtensions(): Flow<List<ExtensionScriptEntity>>

    @Query("SELECT * FROM extension_scripts")
    suspend fun getExtensionsOnce(): List<ExtensionScriptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(script: ExtensionScriptEntity)

    @Update
    suspend fun update(script: ExtensionScriptEntity)

    @Query("DELETE FROM extension_scripts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM extension_scripts")
    suspend fun count(): Int
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download_records ORDER BY createdAt DESC")
    fun observeDownloads(): Flow<List<DownloadRecordEntity>>

    @Query("SELECT * FROM download_records ORDER BY createdAt DESC")
    suspend fun getDownloadsOnce(): List<DownloadRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: DownloadRecordEntity)

    @Query("SELECT * FROM download_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadRecordEntity?

    @Query("UPDATE download_records SET status = :status, localUri = :localUri, totalBytes = CASE WHEN :totalBytes > 0 THEN :totalBytes ELSE totalBytes END WHERE systemDownloadId = :systemId")
    suspend fun updateBySystemId(systemId: Long, status: String, localUri: String?, totalBytes: Long)

    @Query("UPDATE download_records SET status = :status, bytesDownloaded = :bytesDownloaded, totalBytes = :totalBytes, etag = :etag, acceptRanges = :acceptRanges, errorMessage = :errorMessage, speedBytesPerSec = :speedBytesPerSec, etaSeconds = :etaSeconds, localUri = :localUri WHERE id = :id")
    suspend fun updateTransferState(
        id: String,
        status: String,
        bytesDownloaded: Long,
        totalBytes: Long,
        etag: String?,
        acceptRanges: Boolean,
        errorMessage: String?,
        speedBytesPerSec: Long,
        etaSeconds: Long,
        localUri: String?
    )

    @Query("UPDATE download_records SET status = :status, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, errorMessage: String? = null)

    @Query("DELETE FROM download_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM download_records")
    suspend fun clearAll()
}

@Dao
interface WeatherDao {
    @Query("SELECT * FROM weather_cache WHERE id = 1")
    fun observeWeather(): Flow<WeatherCacheEntity?>

    @Query("SELECT * FROM weather_cache WHERE id = 1")
    suspend fun getWeatherOnce(): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(weather: WeatherCacheEntity)

    @Query("DELETE FROM weather_cache")
    suspend fun clear()
}

@Dao
interface DiscoverCacheDao {
    @Query("SELECT * FROM discover_cache ORDER BY cachedAt DESC LIMIT 20")
    fun observeArticles(): Flow<List<DiscoverCacheEntity>>

    @Query("SELECT * FROM discover_cache ORDER BY cachedAt DESC LIMIT 20")
    suspend fun getArticlesOnce(): List<DiscoverCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(articles: List<DiscoverCacheEntity>)

    @Query("DELETE FROM discover_cache")
    suspend fun clear()
}
