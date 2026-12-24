package com.sneezerray.search.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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

const val LEGAL_DOCUMENT_VERSION = 3

/** Parent-reviewable, allowlist-only starter sites for Kids Mode (ages 9-12). */
object KidsDefaultSites {
    const val PBS_KIDS = "pbskids.org"
    const val YOUTUBE_KIDS = "youtubekids.com"
    const val KHAN_ACADEMY_KIDS = "learn.khanacademy.org"
    const val SCRATCH = "scratch.mit.edu"

    val DEFAULT_ALLOWLIST: Set<String> = setOf(
        PBS_KIDS,
        YOUTUBE_KIDS,
        KHAN_ACADEMY_KIDS,
        SCRATCH
    )
}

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
    val lastSyncTimestamp: Long = 0L,
    // Legal acceptance
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val legalAcceptedVersion: Int = 0,
    val legalAcceptedAt: Long = 0L,
    // Kids Mode (ages 9-12, allowlist-only)
    val kidsModeEnabled: Boolean = false,
    val kidsAllowlist: Set<String> = KidsDefaultSites.DEFAULT_ALLOWLIST,
    // Daily reminder (opt-in, around 6 PM)
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 18,
    val dailyReminderLastEpochDay: Long = -1L,
    // Weather (opt-in, coarse location only after opt-in)
    val weatherEnabled: Boolean = false,
    val weatherUseCelsius: Boolean = true,
    // Personalization and offers
    val localPersonalizationEnabled: Boolean = true,
    val launchCount: Int = 0,
    val defaultBrowserOffered: Boolean = false,
    val adaptiveProgressColorEnabled: Boolean = true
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
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        val PRIVACY_ACCEPTED = booleanPreferencesKey("privacy_accepted")
        val LEGAL_ACCEPTED_VERSION = intPreferencesKey("legal_accepted_version")
        val LEGAL_ACCEPTED_AT = longPreferencesKey("legal_accepted_at")
        val KIDS_MODE_ENABLED = booleanPreferencesKey("kids_mode_enabled")
        val KIDS_ALLOWLIST = stringSetPreferencesKey("kids_allowlist")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_LAST_EPOCH_DAY = longPreferencesKey("daily_reminder_last_epoch_day")
        val WEATHER_ENABLED = booleanPreferencesKey("weather_enabled")
        val WEATHER_USE_CELSIUS = booleanPreferencesKey("weather_use_celsius")
        val LOCAL_PERSONALIZATION = booleanPreferencesKey("local_personalization")
        val LAUNCH_COUNT = intPreferencesKey("launch_count")
        val DEFAULT_BROWSER_OFFERED = booleanPreferencesKey("default_browser_offered")
        val ADAPTIVE_PROGRESS_COLOR = booleanPreferencesKey("adaptive_progress_color")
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
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TIMESTAMP] ?: 0L,
            termsAccepted = prefs[Keys.TERMS_ACCEPTED] ?: false,
            privacyAccepted = prefs[Keys.PRIVACY_ACCEPTED] ?: false,
            legalAcceptedVersion = prefs[Keys.LEGAL_ACCEPTED_VERSION] ?: 0,
            legalAcceptedAt = prefs[Keys.LEGAL_ACCEPTED_AT] ?: 0L,
            kidsModeEnabled = prefs[Keys.KIDS_MODE_ENABLED] ?: false,
            kidsAllowlist = prefs[Keys.KIDS_ALLOWLIST]?.takeUnless { it.isEmpty() }
                ?: KidsDefaultSites.DEFAULT_ALLOWLIST,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: false,
            dailyReminderHour = prefs[Keys.DAILY_REMINDER_HOUR] ?: 18,
            dailyReminderLastEpochDay = prefs[Keys.DAILY_REMINDER_LAST_EPOCH_DAY] ?: -1L,
            weatherEnabled = prefs[Keys.WEATHER_ENABLED] ?: false,
            weatherUseCelsius = prefs[Keys.WEATHER_USE_CELSIUS] ?: true,
            localPersonalizationEnabled = prefs[Keys.LOCAL_PERSONALIZATION] ?: true,
            launchCount = prefs[Keys.LAUNCH_COUNT] ?: 0,
            defaultBrowserOffered = prefs[Keys.DEFAULT_BROWSER_OFFERED] ?: false,
            adaptiveProgressColorEnabled = prefs[Keys.ADAPTIVE_PROGRESS_COLOR] ?: true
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

    suspend fun setLegalAcceptance(terms: Boolean, privacy: Boolean) {
        val now = System.currentTimeMillis()
        context.browserDataStore.edit {
            it[Keys.TERMS_ACCEPTED] = terms
            it[Keys.PRIVACY_ACCEPTED] = privacy
            if (terms && privacy) {
                it[Keys.LEGAL_ACCEPTED_VERSION] = LEGAL_DOCUMENT_VERSION
                it[Keys.LEGAL_ACCEPTED_AT] = now
            }
        }
    }

    suspend fun setKidsModeEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.KIDS_MODE_ENABLED] = enabled }
    }

    suspend fun setKidsAllowlist(domains: Set<String>) {
        context.browserDataStore.edit {
            it[Keys.KIDS_ALLOWLIST] = domains.map { d -> d.trim().lowercase() }
                .filter { d -> d.isNotBlank() && !d.contains("://") && !d.contains("/") }
                .toSet()
        }
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.DAILY_REMINDER_ENABLED] = enabled }
    }

    suspend fun setDailyReminderHour(hour: Int) {
        context.browserDataStore.edit { it[Keys.DAILY_REMINDER_HOUR] = hour.coerceIn(6, 22) }
    }

    suspend fun markDailyReminderFired(epochDay: Long) {
        context.browserDataStore.edit { it[Keys.DAILY_REMINDER_LAST_EPOCH_DAY] = epochDay }
    }

    suspend fun setWeatherEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.WEATHER_ENABLED] = enabled }
    }

    suspend fun setWeatherUseCelsius(useCelsius: Boolean) {
        context.browserDataStore.edit { it[Keys.WEATHER_USE_CELSIUS] = useCelsius }
    }

    suspend fun setLocalPersonalizationEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.LOCAL_PERSONALIZATION] = enabled }
    }

    suspend fun incrementLaunchCount(): Int {
        var next = 0
        context.browserDataStore.edit { prefs ->
            next = (prefs[Keys.LAUNCH_COUNT] ?: 0) + 1
            prefs[Keys.LAUNCH_COUNT] = next
        }
        return next
    }

    suspend fun markDefaultBrowserOffered() {
        context.browserDataStore.edit { it[Keys.DEFAULT_BROWSER_OFFERED] = true }
    }

    suspend fun setAdaptiveProgressColorEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.ADAPTIVE_PROGRESS_COLOR] = enabled }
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
