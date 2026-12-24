package com.sneezerray.search

import android.app.Application
import android.content.Context
import com.sneezerray.search.data.discover.DiscoverRepository
import com.sneezerray.search.data.local.SearchDatabase
import com.sneezerray.search.data.preferences.SettingsRepository
import com.sneezerray.search.data.sync.SyncRepository
import com.sneezerray.search.data.sync.WebDavSyncClient
import com.sneezerray.search.downloads.DownloadCoordinator
import com.sneezerray.search.engine.ContentBlockerEngine
import com.sneezerray.search.engine.ExtensionEngine
import com.sneezerray.search.updates.GitHubReleaseRepository
import com.sneezerray.search.updates.UpdateManager
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val database: SearchDatabase = SearchDatabase.build(context)
    val settingsRepository: SettingsRepository = SettingsRepository(context)
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val contentBlockerEngine: ContentBlockerEngine = ContentBlockerEngine(context)
    val extensionEngine: ExtensionEngine = ExtensionEngine()
    val discoverRepository: DiscoverRepository = DiscoverRepository(httpClient)
    val downloadCoordinator: DownloadCoordinator = DownloadCoordinator(context, database.downloadDao())
    val updateRepository: GitHubReleaseRepository = GitHubReleaseRepository(httpClient)
    val updateManager: UpdateManager = UpdateManager(context, httpClient)

    private val webDavClient = WebDavSyncClient(httpClient) { settingsRepository.getWebDavConfig() }
    val syncRepository: SyncRepository = SyncRepository(context, database, settingsRepository, webDavClient)
}

class SearchApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.downloadCoordinator.ensureNotificationChannel()
    }
}
