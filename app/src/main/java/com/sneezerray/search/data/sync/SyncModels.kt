package com.sneezerray.search.data.sync

import kotlinx.serialization.Serializable

@Serializable
data class SyncFolderDto(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val createdAt: Long
)

@Serializable
data class SyncBookmarkDto(
    val id: String,
    val title: String,
    val url: String,
    val folderId: String? = null,
    val createdAt: Long
)

@Serializable
data class SyncHistoryDto(
    val title: String,
    val url: String,
    val visitedAt: Long
)

@Serializable
data class SyncShortcutDto(
    val id: String,
    val title: String,
    val url: String,
    val accentHex: Long,
    val sortOrder: Int
)

@Serializable
data class SyncTabGroupDto(
    val id: String,
    val name: String,
    val colorHex: Long
)

@Serializable
data class SyncTabDto(
    val id: String,
    val groupId: String? = null,
    val url: String,
    val title: String,
    val isDesktopMode: Boolean = false,
    val zoomPercent: Int = 100
)

@Serializable
data class SyncSettingsDto(
    val themeMode: String,
    val searchEngine: String,
    val showDiscoverFeed: Boolean,
    val wallpaper: String,
    val adBlockingEnabled: Boolean,
    val trackerBlockingEnabled: Boolean,
    val httpsFirstEnabled: Boolean,
    val javascriptEnabled: Boolean,
    val cookiePolicy: String
)

@Serializable
data class SyncPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long,
    val deviceLabel: String,
    val folders: List<SyncFolderDto>,
    val bookmarks: List<SyncBookmarkDto>,
    val history: List<SyncHistoryDto>,
    val shortcuts: List<SyncShortcutDto>,
    val tabGroups: List<SyncTabGroupDto>,
    val tabs: List<SyncTabDto>,
    val settings: SyncSettingsDto
)

@Serializable
data class EncryptedSyncEnvelope(
    val format: String = "search-encrypted-sync-v1",
    val kdf: String = "PBKDF2WithHmacSHA256",
    val iterations: Int = 120_000,
    val saltB64: String,
    val ivB64: String,
    val ciphertextB64: String
)
