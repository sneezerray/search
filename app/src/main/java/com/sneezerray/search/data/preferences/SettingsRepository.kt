package com.sneezerray.search.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.sneezerray.search.data.model.CookiePolicy
import com.sneezerray.search.data.model.HomepageWallpaper
import com.sneezerray.search.data.model.SearchEngine
import com.sneezerray.search.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.browserDataStore: DataStore<Preferences> by preferencesDataStore(name = "search_settings")

data class BrowserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val showDiscoverFeed: Boolean = true,
    val wallpaper: HomepageWallpaper = HomepageWallpaper.CLEAN_DEFAULT,
    val customWallpaperPath: String? = null,
    val adBlockingEnabled: Boolean = true,
    val trackerBlockingEnabled: Boolean = true,
    val httpsFirstEnabled: Boolean = true,
    val javascriptEnabled: Boolean = true,
    val cookiePolicy: CookiePolicy = CookiePolicy.BLOCK_THIRD_PARTY,
    val showSearchSuggestions: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val totalAdsBlocked: Long = 0L,
    val totalTrackersBlocked: Long = 0L,
    val lastSyncTimestamp: Long = 0L
)

data class WebDavConfig(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val syncPassphrase: String = ""
) {
    val isConfigured: Boolean
        get() = serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank() && syncPassphrase.isNotBlank()
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val SHOW_DISCOVER = booleanPreferencesKey("show_discover")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val AD_BLOCKING = booleanPreferencesKey("ad_blocking")
        val TRACKER_BLOCKING = booleanPreferencesKey("tracker_blocking")
        val HTTPS_FIRST = booleanPreferencesKey("https_first")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val COOKIE_POLICY = stringPreferencesKey("cookie_policy")
        val SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val TOTAL_ADS_BLOCKED = longPreferencesKey("total_ads_blocked")
        val TOTAL_TRACKERS_BLOCKED = longPreferencesKey("total_trackers_blocked")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val LAST_UPDATE_CHECK_TIMESTAMP = longPreferencesKey("last_update_check_timestamp")
        val SEEN_UPDATE_TAG = stringPreferencesKey("seen_update_tag")
    }

    private val encryptedPrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "search_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    val settingsFlow: Flow<BrowserSettings> = context.browserDataStore.data.map { prefs ->
        BrowserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            searchEngine = prefs[Keys.SEARCH_ENGINE]?.let { runCatching { SearchEngine.valueOf(it) }.getOrNull() }
                ?: SearchEngine.GOOGLE,
            showDiscoverFeed = prefs[Keys.SHOW_DISCOVER] ?: true,
            wallpaper = prefs[Keys.WALLPAPER]?.let { runCatching { HomepageWallpaper.valueOf(it) }.getOrNull() }
                ?: HomepageWallpaper.CLEAN_DEFAULT,
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH],
            adBlockingEnabled = prefs[Keys.AD_BLOCKING] ?: true,
            trackerBlockingEnabled = prefs[Keys.TRACKER_BLOCKING] ?: true,
            httpsFirstEnabled = prefs[Keys.HTTPS_FIRST] ?: true,
            javascriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            cookiePolicy = prefs[Keys.COOKIE_POLICY]?.let { runCatching { CookiePolicy.valueOf(it) }.getOrNull() }
                ?: CookiePolicy.BLOCK_THIRD_PARTY,
            showSearchSuggestions = prefs[Keys.SHOW_SUGGESTIONS] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            totalAdsBlocked = prefs[Keys.TOTAL_ADS_BLOCKED] ?: 0L,
            totalTrackersBlocked = prefs[Keys.TOTAL_TRACKERS_BLOCKED] ?: 0L,
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TIMESTAMP] ?: 0L
        )
    }

    suspend fun getSettingsOnce(): BrowserSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.browserDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.browserDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setShowDiscoverFeed(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.SHOW_DISCOVER] = enabled }
    }

    suspend fun setWallpaper(wallpaper: HomepageWallpaper, customPath: String? = null) {
        context.browserDataStore.edit {
            it[Keys.WALLPAPER] = wallpaper.name
            if (customPath != null) {
                it[Keys.CUSTOM_WALLPAPER_PATH] = customPath
            }
        }
    }

    suspend fun setAdBlockingEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.AD_BLOCKING] = enabled }
    }

    suspend fun setTrackerBlockingEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.TRACKER_BLOCKING] = enabled }
    }

    suspend fun setHttpsFirstEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.HTTPS_FIRST] = enabled }
    }

    suspend fun setJavascriptEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setCookiePolicy(policy: CookiePolicy) {
        context.browserDataStore.edit { it[Keys.COOKIE_POLICY] = policy.name }
    }

    suspend fun setShowSearchSuggestions(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.SHOW_SUGGESTIONS] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.browserDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun incrementBlockedStats(adsDelta: Long, trackersDelta: Long) {
        if (adsDelta == 0L && trackersDelta == 0L) return
        context.browserDataStore.edit {
            it[Keys.TOTAL_ADS_BLOCKED] = (it[Keys.TOTAL_ADS_BLOCKED] ?: 0L) + adsDelta
            it[Keys.TOTAL_TRACKERS_BLOCKED] = (it[Keys.TOTAL_TRACKERS_BLOCKED] ?: 0L) + trackersDelta
        }
    }

    suspend fun resetBlockedStats() {
        context.browserDataStore.edit {
            it[Keys.TOTAL_ADS_BLOCKED] = 0L
            it[Keys.TOTAL_TRACKERS_BLOCKED] = 0L
        }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.browserDataStore.edit { it[Keys.LAST_SYNC_TIMESTAMP] = timestamp }
    }

    suspend fun getLastUpdateCheckTimestamp(): Long {
        return context.browserDataStore.data.first()[Keys.LAST_UPDATE_CHECK_TIMESTAMP] ?: 0L
    }

    suspend fun markUpdateChecked(timestamp: Long) {
        context.browserDataStore.edit { it[Keys.LAST_UPDATE_CHECK_TIMESTAMP] = timestamp }
    }

    suspend fun getSeenUpdateTag(): String? {
        return context.browserDataStore.data.first()[Keys.SEEN_UPDATE_TAG]?.takeIf { it.isNotBlank() }
    }

    suspend fun markUpdateSeen(tag: String) {
        context.browserDataStore.edit { it[Keys.SEEN_UPDATE_TAG] = tag }
    }

    fun getWebDavConfig(): WebDavConfig {
        return WebDavConfig(
            serverUrl = encryptedPrefs.getString("webdav_url", "") ?: "",
            username = encryptedPrefs.getString("webdav_user", "") ?: "",
            password = encryptedPrefs.getString("webdav_pass", "") ?: "",
            syncPassphrase = encryptedPrefs.getString("webdav_phrase", "") ?: ""
        )
    }

    fun saveWebDavConfig(config: WebDavConfig) {
        encryptedPrefs.edit()
            .putString("webdav_url", config.serverUrl.trim())
            .putString("webdav_user", config.username.trim())
            .putString("webdav_pass", config.password)
            .putString("webdav_phrase", config.syncPassphrase)
            .apply()
    }

    fun clearWebDavConfig() {
        encryptedPrefs.edit().clear().apply()
    }
}
