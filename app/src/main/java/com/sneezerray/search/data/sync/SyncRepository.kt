package com.sneezerray.search.data.sync

import android.content.Context
import android.net.Uri
import android.os.Build
import com.sneezerray.search.data.local.BookmarkEntity
import com.sneezerray.search.data.local.BookmarkFolderEntity
import com.sneezerray.search.data.local.FavoriteShortcutEntity
import com.sneezerray.search.data.local.HistoryEntity
import com.sneezerray.search.data.local.SavedTabEntity
import com.sneezerray.search.data.local.SearchDatabase
import com.sneezerray.search.data.local.TabGroupEntity
import com.sneezerray.search.data.model.CookiePolicy
import com.sneezerray.search.data.model.HomepageWallpaper
import com.sneezerray.search.data.model.SearchEngine
import com.sneezerray.search.data.model.ThemeMode
import com.sneezerray.search.data.preferences.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

class SyncRepository(
    private val context: Context,
    private val database: SearchDatabase,
    private val settingsRepository: SettingsRepository,
    private val webDavSyncClient: WebDavSyncClient
) {

    suspend fun buildSnapshot(): SyncPayload = withContext(Dispatchers.IO) {
        val settings = settingsRepository.getSettingsOnce()
        val folders = database.bookmarkDao().getAllFoldersOnce().map {
            SyncFolderDto(it.id, it.name, it.parentId, it.createdAt)
        }
        val bookmarks = database.bookmarkDao().getAllBookmarksOnce().map {
            SyncBookmarkDto(it.id, it.title, it.url, it.folderId, it.createdAt)
        }
        val history = database.historyDao().getAllHistoryOnce().take(250).map {
            SyncHistoryDto(it.title, it.url, it.visitedAt)
        }
        val shortcuts = database.shortcutDao().getShortcutsOnce().map {
            SyncShortcutDto(it.id, it.title, it.url, it.accentHex, it.sortOrder)
        }
        val tabGroups = database.tabSessionDao().getGroupsOnce().map {
            SyncTabGroupDto(it.id, it.name, it.colorHex)
        }
        val tabs = database.tabSessionDao().getSavedTabsOnce().map {
            SyncTabDto(it.id, it.groupId, it.url, it.title, it.isDesktopMode, it.zoomPercent)
        }

        SyncPayload(
            exportedAt = System.currentTimeMillis(),
            deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            folders = folders,
            bookmarks = bookmarks,
            history = history,
            shortcuts = shortcuts,
            tabGroups = tabGroups,
            tabs = tabs,
            settings = SyncSettingsDto(
                themeMode = settings.themeMode.name,
                searchEngine = settings.searchEngine.name,
                showDiscoverFeed = settings.showDiscoverFeed,
                wallpaper = settings.wallpaper.name,
                adBlockingEnabled = settings.adBlockingEnabled,
                trackerBlockingEnabled = settings.trackerBlockingEnabled,
                httpsFirstEnabled = settings.httpsFirstEnabled,
                javascriptEnabled = settings.javascriptEnabled,
                cookiePolicy = settings.cookiePolicy.name
            )
        )
    }

    suspend fun applySnapshot(payload: SyncPayload) = withContext(Dispatchers.IO) {
        payload.folders.forEach {
            database.bookmarkDao().upsertFolder(BookmarkFolderEntity(it.id, it.name, it.parentId, it.createdAt))
        }
        payload.bookmarks.forEach {
            database.bookmarkDao().upsertBookmark(BookmarkEntity(it.id, it.title, it.url, it.folderId, it.createdAt))
        }
        val existingHistoryUrls = database.historyDao().getAllHistoryOnce().map { it.url to it.visitedAt }.toSet()
        payload.history.forEach { h ->
            if ((h.url to h.visitedAt) !in existingHistoryUrls) {
                database.historyDao().insertHistory(HistoryEntity(title = h.title, url = h.url, visitedAt = h.visitedAt))
            }
        }
        payload.shortcuts.forEach {
            database.shortcutDao().upsertShortcut(FavoriteShortcutEntity(it.id, it.title, it.url, it.accentHex, it.sortOrder))
        }
        payload.tabGroups.forEach {
            database.tabSessionDao().upsertGroup(TabGroupEntity(it.id, it.name, it.colorHex))
        }
        if (payload.tabs.isNotEmpty()) {
            database.tabSessionDao().upsertTabs(
                payload.tabs.mapIndexed { idx, t ->
                    SavedTabEntity(
                        id = t.id,
                        groupId = t.groupId,
                        url = t.url,
                        title = t.title,
                        isHomePage = t.url.isBlank(),
                        isDesktopMode = t.isDesktopMode,
                        zoomPercent = t.zoomPercent,
                        position = idx
                    )
                }
            )
        }
        runCatching {
            settingsRepository.setThemeMode(ThemeMode.valueOf(payload.settings.themeMode))
            settingsRepository.setSearchEngine(SearchEngine.valueOf(payload.settings.searchEngine))
            settingsRepository.setShowDiscoverFeed(payload.settings.showDiscoverFeed)
            settingsRepository.setWallpaper(HomepageWallpaper.valueOf(payload.settings.wallpaper))
            settingsRepository.setAdBlockingEnabled(payload.settings.adBlockingEnabled)
            settingsRepository.setTrackerBlockingEnabled(payload.settings.trackerBlockingEnabled)
            settingsRepository.setHttpsFirstEnabled(payload.settings.httpsFirstEnabled)
            settingsRepository.setJavascriptEnabled(payload.settings.javascriptEnabled)
            settingsRepository.setCookiePolicy(CookiePolicy.valueOf(payload.settings.cookiePolicy))
        }
        settingsRepository.setLastSyncTimestamp(System.currentTimeMillis())
    }

    suspend fun exportEncryptedBackupToUri(uri: Uri, passphrase: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = buildSnapshot()
                val encryptedJson = SyncCrypto.encryptPayload(payload, passphrase)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(encryptedJson.toByteArray(StandardCharsets.UTF_8))
                } ?: error("Unable to open destination file.")
                settingsRepository.setLastSyncTimestamp(System.currentTimeMillis())
            }
        }

    suspend fun importEncryptedBackupFromUri(uri: Uri, passphrase: String): Result<SyncPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.readBytes().toString(StandardCharsets.UTF_8)
                } ?: error("Unable to read backup file.")
                val payload = SyncCrypto.decryptPayload(content, passphrase)
                applySnapshot(payload)
                payload
            }
        }

    suspend fun testWebDavConnection(): Result<Unit> = webDavSyncClient.verifyConnection()

    suspend fun pushToWebDav(): Result<Unit> {
        val cfg = settingsRepository.getWebDavConfig()
        if (!cfg.isConfigured) return Result.failure(IllegalStateException("WebDAV credentials are incomplete."))
        val snapshot = buildSnapshot()
        val encrypted = runCatching { SyncCrypto.encryptPayload(snapshot, cfg.syncPassphrase) }
            .getOrElse { return Result.failure(it) }
        return webDavSyncClient.pushEncryptedEnvelope(encrypted).onSuccess {
            settingsRepository.setLastSyncTimestamp(System.currentTimeMillis())
        }
    }

    suspend fun pullFromWebDav(): Result<SyncPayload> {
        val cfg = settingsRepository.getWebDavConfig()
        if (!cfg.isConfigured) return Result.failure(IllegalStateException("WebDAV credentials are incomplete."))
        val envelopeJson = webDavSyncClient.pullEncryptedEnvelope()
            .getOrElse { return Result.failure(it) }
        val payload = runCatching { SyncCrypto.decryptPayload(envelopeJson, cfg.syncPassphrase) }
            .getOrElse { return Result.failure(IllegalArgumentException("Decryption failed: check your sync passphrase.")) }
        applySnapshot(payload)
        return Result.success(payload)
    }
}
