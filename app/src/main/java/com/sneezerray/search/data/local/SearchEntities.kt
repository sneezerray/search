package com.sneezerray.search.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmark_folders")
data class BookmarkFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val parentId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val folderId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "browsing_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_shortcuts")
data class FavoriteShortcutEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val accentHex: Long,
    val sortOrder: Int
)

@Entity(tableName = "tab_groups")
data class TabGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_tabs")
data class SavedTabEntity(
    @PrimaryKey val id: String,
    val groupId: String?,
    val url: String,
    val title: String,
    val isHomePage: Boolean,
    val isDesktopMode: Boolean,
    val zoomPercent: Int,
    val position: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "site_permissions")
data class SitePermissionEntity(
    @PrimaryKey val origin: String,
    val camera: String = "ASK",
    val microphone: String = "ASK",
    val location: String = "ASK",
    val protectedMedia: String = "ASK",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_block_rules")
data class CustomBlockRuleEntity(
    @PrimaryKey val pattern: String,
    val category: String = "CUSTOM",
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "allowlist_domains")
data class AllowlistDomainEntity(
    @PrimaryKey val domain: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "extension_scripts")
data class ExtensionScriptEntity(
    @PrimaryKey val id: String,
    val name: String,
    val version: String,
    val description: String,
    val matchPatterns: String,
    val runAt: String,
    val code: String,
    val enabled: Boolean,
    val isBuiltIn: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "download_records")
data class DownloadRecordEntity(
    @PrimaryKey val id: String,
    val systemDownloadId: Long,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val totalBytes: Long,
    val status: String,
    val localUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val bytesDownloaded: Long = 0L,
    val etag: String? = null,
    val acceptRanges: Boolean = false,
    val errorMessage: String? = null,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = -1L
) {
    val isActive: Boolean
        get() = status == "PENDING" || status == "RUNNING" || status == "PAUSED"
}

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val id: Int = 1,
    val temperatureC: Float,
    val apparentTemperatureC: Float,
    val humidityPercent: Int,
    val weatherCode: Int,
    val placeLabel: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "discover_cache")
data class DiscoverCacheEntity(
    @PrimaryKey val id: String,
    val title: String,
    val source: String,
    val url: String,
    val summary: String,
    val publishedAt: String,
    val imageUrl: String? = null,
    val cachedAt: Long = System.currentTimeMillis()
)
