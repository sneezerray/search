package com.sneezerray.search.ui

import android.app.Application
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.graphics.toArgb
import com.sneezerray.search.SearchApplication
import com.sneezerray.search.data.local.AllowlistDomainEntity
import com.sneezerray.search.data.local.BookmarkEntity
import com.sneezerray.search.data.local.BookmarkFolderEntity
import com.sneezerray.search.data.local.CustomBlockRuleEntity
import com.sneezerray.search.data.local.DownloadRecordEntity
import com.sneezerray.search.data.local.ExtensionScriptEntity
import com.sneezerray.search.data.local.FavoriteShortcutEntity
import com.sneezerray.search.data.local.HistoryEntity
import com.sneezerray.search.data.local.SavedTabEntity
import com.sneezerray.search.data.local.SearchHistoryEntity
import com.sneezerray.search.data.local.SitePermissionEntity
import com.sneezerray.search.data.local.TabGroupEntity
import com.sneezerray.search.data.model.ClosedTabRecord
import com.sneezerray.search.data.model.CookiePolicy
import com.sneezerray.search.data.model.ThemeMode
import com.sneezerray.search.data.model.DiscoverArticle
import com.sneezerray.search.data.model.HomepageWallpaper
import com.sneezerray.search.data.model.PageErrorInfo
import com.sneezerray.search.data.model.PendingDownloadPrompt
import com.sneezerray.search.data.model.PendingExternalIntent
import com.sneezerray.search.data.model.PermissionStatus
import com.sneezerray.search.data.model.ReaderArticle
import com.sneezerray.search.data.model.SearchEngine
import com.sneezerray.search.data.model.SslFailureInfo
import com.sneezerray.search.data.model.SuggestionItem
import com.sneezerray.search.data.model.TabUiState
import com.sneezerray.search.data.preferences.BrowserSettings
import com.sneezerray.search.data.preferences.WebDavConfig
import com.sneezerray.search.engine.BlockCategory
import com.sneezerray.search.engine.ExtensionEngine
import com.sneezerray.search.engine.ReaderModeScript
import com.sneezerray.search.engine.TabPoolManager
import com.sneezerray.search.engine.UrlUtils
import com.sneezerray.search.engine.GeckoTabCallbacks
import com.sneezerray.search.engine.KidsModePolicy
import com.sneezerray.search.data.model.WeatherSnapshot
import com.sneezerray.search.data.preferences.LEGAL_DOCUMENT_VERSION
import com.sneezerray.search.notifications.DailyReminderScheduler
import com.sneezerray.search.notifications.NotificationHelper
import com.sneezerray.search.widgets.SearchOverviewWidgetProvider
import kotlinx.coroutines.flow.map
import org.mozilla.geckoview.GeckoView
import com.sneezerray.search.updates.GitHubReleaseRepository
import com.sneezerray.search.updates.ReleaseInfo
import com.sneezerray.search.updates.UpdateEvent
import com.sneezerray.search.updates.UpdateManager
import com.sneezerray.search.updates.UpdateUiState
import com.sneezerray.search.ui.theme.SearchBrandColors
import com.sneezerray.search.ui.theme.isDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed interface BrowserSheet {
    data object None : BrowserSheet
    data object Menu : BrowserSheet
    data object Bookmarks : BrowserSheet
    data object History : BrowserSheet
    data object Downloads : BrowserSheet
    data object SiteShield : BrowserSheet
    data object Extensions : BrowserSheet
    data object Settings : BrowserSheet
    data object Sync : BrowserSheet
    data object Wallpaper : BrowserSheet
    data object ClearData : BrowserSheet
}

data class PendingSitePermissionDialog(
    val origin: String,
    val isGeolocation: Boolean,
    val requestedResources: List<String> = emptyList(),
    val onResult: ((Boolean) -> Unit)? = null
)

class BrowserViewModel(application: Application) : AndroidViewModel(application), GeckoTabCallbacks {

    var androidPermissionRequester: ((Array<String>, (Boolean) -> Unit) -> Unit)? = null
    private var lastFindQuery: String = ""

    private val container = (application as SearchApplication).container
    private val db = container.database
    private val settingsRepo = container.settingsRepository
    private val contentBlocker = container.contentBlockerEngine
    private val extensionEngine = container.extensionEngine
    private val discoverRepo = container.discoverRepository
    private val downloadCoordinator = container.downloadCoordinator
    private val syncRepo = container.syncRepository
    private val updateRepository = container.updateRepository
    private val updateManager = container.updateManager
    private val weatherRepo = container.weatherRepository

    val settings: StateFlow<BrowserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserSettings())
    val weather: StateFlow<WeatherSnapshot?> = db.weatherDao().observeWeather()
        .map { entity ->
            entity?.let {
                WeatherSnapshot(
                    temperatureC = it.temperatureC,
                    apparentTemperatureC = it.apparentTemperatureC,
                    humidityPercent = it.humidityPercent,
                    weatherCode = it.weatherCode,
                    placeLabel = it.placeLabel,
                    updatedAt = it.updatedAt
                )
            }
        }
        .stateIn<WeatherSnapshot?>(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val bookmarks: StateFlow<List<BookmarkEntity>> = db.bookmarkDao().observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val bookmarkFolders: StateFlow<List<BookmarkFolderEntity>> = db.bookmarkDao().observeFolders()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val historyList: StateFlow<List<HistoryEntity>> = db.historyDao().observeHistory()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val searchHistoryList: StateFlow<List<SearchHistoryEntity>> = db.historyDao().observeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val shortcuts: StateFlow<List<FavoriteShortcutEntity>> = db.shortcutDao().observeShortcuts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tabGroups: StateFlow<List<TabGroupEntity>> = db.tabSessionDao().observeGroups()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sitePermissions: StateFlow<List<SitePermissionEntity>> = db.sitePermissionDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val customBlockRules: StateFlow<List<CustomBlockRuleEntity>> = db.contentBlockDao().observeCustomRules()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allowlistDomains: StateFlow<List<AllowlistDomainEntity>> = db.contentBlockDao().observeAllowlist()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val extensions: StateFlow<List<ExtensionScriptEntity>> = db.extensionDao().observeExtensions()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val downloads: StateFlow<List<DownloadRecordEntity>> = db.downloadDao().observeDownloads()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _tabs = MutableStateFlow<List<TabUiState>>(emptyList())
    val tabs: StateFlow<List<TabUiState>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow("")
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    val activeTab: StateFlow<TabUiState?> = combine(_tabs, _activeTabId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _closedTabStack = MutableStateFlow<List<ClosedTabRecord>>(emptyList())
    val closedTabStack: StateFlow<List<ClosedTabRecord>> = _closedTabStack.asStateFlow()

    private val _showTabOverview = MutableStateFlow(false)
    val showTabOverview: StateFlow<Boolean> = _showTabOverview.asStateFlow()

    private val _activeSheet = MutableStateFlow<BrowserSheet>(BrowserSheet.None)
    val activeSheet: StateFlow<BrowserSheet> = _activeSheet.asStateFlow()

    private val _isAddressBarExpanded = MutableStateFlow(false)
    val isAddressBarExpanded: StateFlow<Boolean> = _isAddressBarExpanded.asStateFlow()

    private val _suggestions = MutableStateFlow<List<SuggestionItem>>(emptyList())
    val suggestions: StateFlow<List<SuggestionItem>> = _suggestions.asStateFlow()

    private val _findInPageActive = MutableStateFlow(false)
    val findInPageActive: StateFlow<Boolean> = _findInPageActive.asStateFlow()

    private val _findMatchesInfo = MutableStateFlow(0 to 0)
    val findMatchesInfo: StateFlow<Pair<Int, Int>> = _findMatchesInfo.asStateFlow()

    private val _readerArticle = MutableStateFlow<ReaderArticle?>(null)
    val readerArticle: StateFlow<ReaderArticle?> = _readerArticle.asStateFlow()

    private val _discoverArticles = MutableStateFlow<List<DiscoverArticle>>(emptyList())
    val discoverArticles: StateFlow<List<DiscoverArticle>> = _discoverArticles.asStateFlow()

    private val _discoverLoading = MutableStateFlow(false)
    val discoverLoading: StateFlow<Boolean> = _discoverLoading.asStateFlow()

    private val _fullscreenVideoView = MutableStateFlow<View?>(null)
    val fullscreenVideoView: StateFlow<View?> = _fullscreenVideoView.asStateFlow()

    private val _pendingDownload = MutableStateFlow<PendingDownloadPrompt?>(null)
    val pendingDownload: StateFlow<PendingDownloadPrompt?> = _pendingDownload.asStateFlow()

    private val _pendingExternalIntent = MutableStateFlow<PendingExternalIntent?>(null)
    val pendingExternalIntent: StateFlow<PendingExternalIntent?> = _pendingExternalIntent.asStateFlow()

    private val _pendingSitePermission = MutableStateFlow<PendingSitePermissionDialog?>(null)
    val pendingSitePermission: StateFlow<PendingSitePermissionDialog?> = _pendingSitePermission.asStateFlow()

    private var pendingFileChooserResult: ((Array<Uri>?) -> Unit)? = null
    val pendingFileChooserTrigger = MutableSharedFlow<Array<String>>(extraBufferCapacity = 1)

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private val _syncBusy = MutableStateFlow(false)
    val syncBusy: StateFlow<Boolean> = _syncBusy.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _updateEvents = MutableSharedFlow<UpdateEvent>(extraBufferCapacity = 2)
    val updateEvents = _updateEvents.asSharedFlow()

    private var updateJob: Job? = null
    private val _defaultBrowserOfferEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val defaultBrowserOfferEvent = _defaultBrowserOfferEvent.asSharedFlow()
    private val appContext = application.applicationContext

    private fun effectiveDark(settings: BrowserSettings, isIncognito: Boolean = false): Boolean {
        val uiMode = getApplication<Application>().resources.configuration.uiMode
        val systemDark = (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return isDarkTheme(settings.themeMode, isIncognito, systemDark)
    }

    private val _webDavConfig = MutableStateFlow(settingsRepo.getWebDavConfig())
    val webDavConfig: StateFlow<WebDavConfig> = _webDavConfig.asStateFlow()

    val tabPool = TabPoolManager(
        context = application.applicationContext,
        contentBlocker = contentBlocker,
        callbacks = this,
        downloadCoordinator = downloadCoordinator
    )

    private var lastRecordedHistoryUrl: String = ""

    init {
        viewModelScope.launch {
            seedDefaultsIfNeeded()
            restoreSavedSession()
            refreshDiscoverFeed()
            if (settings.value.weatherEnabled) {
                weatherRepo.refreshWeather()
            }
            val launch = settingsRepo.incrementLaunchCount()
            if (launch == 3 && !settings.value.defaultBrowserOffered) {
                _defaultBrowserOfferEvent.tryEmit(Unit)
            }
        }

        viewModelScope.launch {
            performUpdateCheck(manual = false)
        }

        // Keep ContentBlockerEngine synchronized with Room rules and preferences
        viewModelScope.launch {
            combine(
                settingsRepo.settingsFlow,
                db.contentBlockDao().observeCustomRules(),
                db.contentBlockDao().observeAllowlist()
            ) { s, rules, allow ->
                Triple(s, rules, allow)
            }.collect { (s, rules, allow) ->
                contentBlocker.adBlockingEnabled = s.adBlockingEnabled
                contentBlocker.trackerBlockingEnabled = s.trackerBlockingEnabled
                contentBlocker.updateDynamicRules(
                    customPatterns = rules.filter { it.enabled }.map { it.pattern },
                    allowlist = allow.map { it.domain }
                )
                val meta = _tabs.value.associate { it.id to Triple(it.isIncognito, it.isDesktopMode, it.zoomPercent) }
                val isDark = effectiveDark(s)
                tabPool.applySettingsToAll(s, isDark, meta)
            }
        }

        viewModelScope.launch {
            db.extensionDao().observeExtensions().collect { scripts ->
                extensionEngine.updateScripts(scripts)
            }
        }

        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { s ->
                val allowlist = s.kidsAllowlist
                tabPool.kidsModeGuard = if (s.kidsModeEnabled) { url ->
                    KidsModePolicy.isAllowed(url, allowlist)
                } else null
                if (s.kidsModeEnabled) {
                    // Close incognito tabs and bring any disallowed tab back to the Kids homepage.
                    val incognitoIds = _tabs.value.filter { it.isIncognito }.map { it.id }
                    incognitoIds.forEach { closeTab(it) }
                    _tabs.value.filter { !it.isHomePage && !KidsModePolicy.isAllowed(it.url, allowlist) }
                        .forEach { tab ->
                            tabPool.stopLoading(tab.id)
                            updateTab(tab.id) {
                                it.copy(isHomePage = true, url = "", isLoading = false, progress = 0, title = "Kids Mode")
                            }
                        }
                }
                if (s.dailyReminderEnabled) {
                    DailyReminderScheduler.schedule(appContext, s.dailyReminderHour)
                } else {
                    DailyReminderScheduler.cancel(appContext)
                }
                SearchOverviewWidgetProvider.refresh(appContext)
            }
        }
    }

    private suspend fun seedDefaultsIfNeeded() = withContext(Dispatchers.IO) {
        if (db.shortcutDao().count() == 0) {
            val defaults = listOf(
                FavoriteShortcutEntity("sc_google", "Google", "https://www.google.com", SearchBrandColors.GoogleBlue.toArgb().toLong(), 0),
                FavoriteShortcutEntity("sc_wiki", "Wikipedia", "https://www.wikipedia.org", SearchBrandColors.ExtensionPurple.toArgb().toLong(), 1),
                FavoriteShortcutEntity("sc_youtube", "YouTube", "https://m.youtube.com", SearchBrandColors.GoogleRed.toArgb().toLong(), 2),
                FavoriteShortcutEntity("sc_github", "GitHub", "https://github.com", SearchBrandColors.GoogleYellow.toArgb().toLong(), 3),
                FavoriteShortcutEntity("sc_news", "News", "https://news.google.com", SearchBrandColors.GoogleGreen.toArgb().toLong(), 4)
            )
            defaults.forEach { db.shortcutDao().upsertShortcut(it) }
        }
        if (db.extensionDao().count() == 0) {
            ExtensionEngine.defaultBuiltInScripts().forEach { db.extensionDao().upsert(it) }
        }
    }

    private suspend fun restoreSavedSession() {
        val saved = withContext(Dispatchers.IO) { db.tabSessionDao().getSavedTabsOnce() }
        if (saved.isEmpty()) {
            createNewTab(isIncognito = false, switchToIt = true)
        } else {
            val restored = saved.map {
                TabUiState(
                    id = it.id,
                    groupId = it.groupId,
                    url = it.url,
                    title = it.title,
                    isHomePage = it.isHomePage || it.url.isBlank(),
                    isDesktopMode = it.isDesktopMode,
                    zoomPercent = it.zoomPercent
                )
            }
            _tabs.value = restored
            _activeTabId.value = restored.first().id
        }
    }

    private fun persistNormalTabsAsync() {
        val snapshot = _tabs.value.filter { !it.isIncognito }
        viewModelScope.launch(Dispatchers.IO) {
            db.tabSessionDao().clearSavedTabs()
            if (snapshot.isNotEmpty()) {
                db.tabSessionDao().upsertTabs(
                    snapshot.mapIndexed { idx, tab ->
                        SavedTabEntity(
                            id = tab.id,
                            groupId = tab.groupId,
                            url = tab.url,
                            title = tab.title,
                            isHomePage = tab.isHomePage,
                            isDesktopMode = tab.isDesktopMode,
                            zoomPercent = tab.zoomPercent,
                            position = idx
                        )
                    }
                )
            }
        }
    }

    fun getOrCreateGeckoViewForTab(tab: TabUiState, isDarkTheme: Boolean): GeckoView {
        val view = tabPool.getOrCreateView(
            tabId = tab.id,
            isIncognito = tab.isIncognito,
            isDesktopMode = tab.isDesktopMode,
            zoomPercent = tab.zoomPercent,
            isDarkTheme = isDarkTheme,
            settings = settings.value
        )
        if (!tab.isHomePage && tab.url.isNotBlank() && tabPool.currentUrl(tab.id).isNullOrBlank()) {
            tabPool.loadUri(tab.id, tab.url)
        }
        return view
    }

    fun submitOmniboxInput(rawInput: String, targetTabId: String? = null) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val currentSettings = settings.value
        val (resolvedUrl, isSearch) = UrlUtils.resolveInputToUrl(
            rawInput = trimmed,
            searchEngine = currentSettings.searchEngine,
            httpsFirst = currentSettings.httpsFirstEnabled
        )
        if (currentSettings.kidsModeEnabled) {
            val candidate = if (KidsModePolicy.normalizedHost(trimmed) != null && !trimmed.contains(' ')) {
                "https://${KidsModePolicy.normalizedHost(trimmed)}/"
            } else resolvedUrl
            if (!KidsModePolicy.isAllowed(candidate, currentSettings.kidsAllowlist)) {
                _snackbarMessages.tryEmit(KidsModePolicy.blockedReason(candidate))
                return
            }
            loadUrlInTab(targetTabId ?: activeTab.value?.id ?: createNewTab(false, true), candidate)
            _isAddressBarExpanded.value = false
            return
        }
        val tabId = targetTabId ?: activeTab.value?.id ?: createNewTab(false, true)
        val tab = _tabs.value.find { it.id == tabId } ?: return

        if (isSearch && !tab.isIncognito) {
            viewModelScope.launch(Dispatchers.IO) {
                db.historyDao().upsertSearchQuery(SearchHistoryEntity(query = trimmed))
            }
        }
        loadUrlInTab(tabId, resolvedUrl)
        _isAddressBarExpanded.value = false
    }

    fun loadUrlInTab(tabId: String, url: String) {
        if (url.isBlank()) return
        val s = settings.value
        if (s.kidsModeEnabled && !KidsModePolicy.isAllowed(url, s.kidsAllowlist)) {
            _snackbarMessages.tryEmit(KidsModePolicy.blockedReason(url))
            return
        }
        updateTab(tabId) {
            it.copy(
                url = url,
                isHomePage = false,
                sslFailure = null,
                pageError = null,
                isLoading = true,
                progress = 10,
                blockedCount = 0,
                blockedDomains = emptyList()
            )
        }
        val tab = _tabs.value.find { it.id == tabId }
        if (tab != null) {
            tabPool.loadUrl(
                tabId = tabId,
                url = url,
                isIncognito = tab.isIncognito,
                isDesktopMode = tab.isDesktopMode,
                zoomPercent = tab.zoomPercent,
                isDarkTheme = effectiveDark(settings.value, tab.isIncognito),
                browserSettings = settings.value
            )
        }
        persistNormalTabsAsync()
    }

    fun openUrlFromExternalIntent(urlOrText: String) {
        val currentSettings = settings.value
        if (currentSettings.kidsModeEnabled) {
            _snackbarMessages.tryEmit("External links are disabled in Kids Mode.")
            return
        }
        val (resolved, _) = UrlUtils.resolveInputToUrl(
            rawInput = urlOrText,
            searchEngine = currentSettings.searchEngine,
            httpsFirst = currentSettings.httpsFirstEnabled
        )
        val newTabId = createNewTab(isIncognito = false, switchToIt = true)
        loadUrlInTab(newTabId, resolved)
        _showTabOverview.value = false
    }

    fun navigateHome() {
        val tab = activeTab.value ?: return
        tabPool.stopLoading(tab.id)
        updateTab(tab.id) {
            it.copy(
                isHomePage = true,
                url = "",
                title = if (it.isIncognito) "Incognito Tab" else "New Tab",
                isLoading = false,
                progress = 0,
                sslFailure = null,
                pageError = null
            )
        }
        _findInPageActive.value = false
        persistNormalTabsAsync()
    }

    fun goBack(): Boolean {
        if (_fullscreenVideoView.value != null) {
            onFullScreenChanged(null, false)
            return true
        }
        if (_readerArticle.value != null) {
            _readerArticle.value = null
            return true
        }
        if (_findInPageActive.value) {
            closeFindInPage()
            return true
        }
        if (_isAddressBarExpanded.value) {
            _isAddressBarExpanded.value = false
            return true
        }
        if (_activeSheet.value != BrowserSheet.None) {
            _activeSheet.value = BrowserSheet.None
            return true
        }
        if (_showTabOverview.value) {
            _showTabOverview.value = false
            return true
        }
        val tab = activeTab.value ?: return false
        if (tab.isHomePage) return false
        return if (tabPool.canGoBack(tab.id)) {
            tabPool.goBack(tab.id)
            true
        } else {
            navigateHome()
            true
        }
    }

    fun goForward() {
        val tab = activeTab.value ?: return
        if (tab.isHomePage) {
            if (tabPool.currentUrl(tab.id) != null) {
                updateTab(tab.id) { it.copy(isHomePage = false) }
            }
        } else if (tabPool.canGoForward(tab.id)) {
            tabPool.goForward(tab.id)
        }
    }

    fun reloadOrStop() {
        val tab = activeTab.value ?: return
        if (tab.isHomePage) return
        if (tab.isLoading) {
            tabPool.stopLoading(tab.id)
            updateTab(tab.id) { it.copy(isLoading = false, progress = 0) }
        } else {
            updateTab(tab.id) { it.copy(sslFailure = null, pageError = null) }
            tabPool.reload(tab.id)
        }
    }

    fun createNewTab(
        isIncognito: Boolean = false,
        switchToIt: Boolean = true,
        groupId: String? = null,
        initialUrl: String = ""
    ): String {
        val privateAllowed = !settings.value.kidsModeEnabled
        val effectiveIncognito = isIncognito && privateAllowed
        val id = "tab_${UUID.randomUUID().toString().take(8)}"
        val newTab = TabUiState(
            id = id,
            groupId = if (isIncognito) null else groupId,
            url = initialUrl,
            title = if (effectiveIncognito) "Incognito Tab" else if (settings.value.kidsModeEnabled) "Kids Mode" else "New Tab",
            isIncognito = effectiveIncognito,
            isHomePage = initialUrl.isBlank()
        )
        _tabs.update { it + newTab }
        if (switchToIt) {
            _activeTabId.value = id
            _showTabOverview.value = false
        }
        persistNormalTabsAsync()
        return id
    }

    fun selectTab(tabId: String) {
        _activeTabId.value = tabId
        _showTabOverview.value = false
    }

    fun closeTab(tabId: String) {
        val currentList = _tabs.value
        val target = currentList.find { it.id == tabId } ?: return
        if (!target.isIncognito && !target.isHomePage && target.url.isNotBlank()) {
            _closedTabStack.update { stack ->
                (listOf(ClosedTabRecord(target.url, target.title, target.groupId, target.isDesktopMode)) + stack).take(15)
            }
        }
        val remaining = currentList.filterNot { it.id == tabId }
        val remainingIncognito = remaining.count { it.isIncognito }
        tabPool.destroyTab(tabId, target.isIncognito, remainingIncognito)

        if (remaining.isEmpty()) {
            _tabs.value = emptyList()
            createNewTab(isIncognito = false, switchToIt = true)
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
            persistNormalTabsAsync()
        }
    }

    fun duplicateTab(tabId: String) {
        val source = _tabs.value.find { it.id == tabId } ?: return
        val newId = createNewTab(
            isIncognito = source.isIncognito,
            switchToIt = true,
            groupId = source.groupId,
            initialUrl = source.url
        )
        updateTab(newId) {
            it.copy(
                title = source.title,
                isDesktopMode = source.isDesktopMode,
                zoomPercent = source.zoomPercent,
                isHomePage = source.isHomePage
            )
        }
    }

    fun restoreLastClosedTab() {
        val stack = _closedTabStack.value
        val latest = stack.firstOrNull() ?: return
        _closedTabStack.value = stack.drop(1)
        val newId = createNewTab(
            isIncognito = false,
            switchToIt = true,
            groupId = latest.groupId,
            initialUrl = latest.url
        )
        updateTab(newId) {
            it.copy(title = latest.title, isDesktopMode = latest.isDesktopMode, isHomePage = false)
        }
    }

    fun createTabGroup(name: String, colorHex: Long, initialTabId: String? = null) {
        val groupId = "grp_${UUID.randomUUID().toString().take(8)}"
        viewModelScope.launch(Dispatchers.IO) {
            db.tabSessionDao().upsertGroup(
                TabGroupEntity(id = groupId, name = name.trim().ifBlank { "Group" }, colorHex = colorHex)
            )
        }
        if (initialTabId != null) {
            moveTabToGroup(initialTabId, groupId)
        }
    }

    fun renameTabGroup(groupId: String, newName: String) {
        val existing = tabGroups.value.find { it.id == groupId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            db.tabSessionDao().upsertGroup(existing.copy(name = newName.trim().ifBlank { existing.name }))
        }
    }

    fun deleteTabGroup(groupId: String) {
        _tabs.update { list -> list.map { if (it.groupId == groupId) it.copy(groupId = null) else it } }
        viewModelScope.launch(Dispatchers.IO) {
            db.tabSessionDao().ungroupTabs(groupId)
            db.tabSessionDao().deleteGroup(groupId)
        }
        persistNormalTabsAsync()
    }

    fun moveTabToGroup(tabId: String, groupId: String?) {
        updateTab(tabId) { if (it.isIncognito) it else it.copy(groupId = groupId) }
        persistNormalTabsAsync()
    }

    fun toggleDesktopSite() {
        val tab = activeTab.value ?: return
        val next = !tab.isDesktopMode
        updateTab(tab.id) { it.copy(isDesktopMode = next) }
        tabPool.getExistingSession(tab.id)?.let { session ->
            val isDark = effectiveDark(settings.value, tab.isIncognito)
            tabPool.applySettings(
                session = session,
                isIncognito = tab.isIncognito,
                isDesktopMode = next,
                zoomPercent = tab.zoomPercent,
                isDarkTheme = isDark,
                browserSettings = settings.value
            )
            if (!tab.isHomePage) tabPool.reload(tab.id)
        }
        persistNormalTabsAsync()
    }

    fun setTabZoom(percent: Int) {
        val tab = activeTab.value ?: return
        val clamped = percent.coerceIn(70, 200)
        updateTab(tab.id) { it.copy(zoomPercent = clamped) }
        tabPool.setZoomPercent(clamped)
        persistNormalTabsAsync()
    }

    fun toggleCurrentBookmark() {
        val tab = activeTab.value ?: return
        if (tab.isHomePage || tab.url.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.bookmarkDao().findByUrl(tab.url)
            if (existing != null) {
                db.bookmarkDao().deleteByUrl(tab.url)
                _snackbarMessages.tryEmit("Removed from bookmarks")
            } else {
                db.bookmarkDao().upsertBookmark(
                    BookmarkEntity(
                        id = "bm_${UUID.randomUUID().toString().take(8)}",
                        title = tab.title.ifBlank { UrlUtils.extractDisplayDomain(tab.url) },
                        url = tab.url,
                        folderId = null
                    )
                )
                _snackbarMessages.tryEmit("Bookmarked")
            }
        }
    }

    fun saveBookmark(title: String, url: String, folderId: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            db.bookmarkDao().upsertBookmark(
                BookmarkEntity(
                    id = "bm_${UUID.randomUUID().toString().take(8)}",
                    title = title.trim().ifBlank { url },
                    url = url.trim(),
                    folderId = folderId
                )
            )
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch(Dispatchers.IO) { db.bookmarkDao().deleteBookmark(id) }
    }

    fun createBookmarkFolder(name: String, parentId: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            db.bookmarkDao().upsertFolder(
                BookmarkFolderEntity(
                    id = "fld_${UUID.randomUUID().toString().take(8)}",
                    name = name.trim().ifBlank { "Folder" },
                    parentId = parentId
                )
            )
        }
    }

    fun deleteBookmarkFolder(folderId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.bookmarkDao().moveBookmarksToRoot(folderId)
            db.bookmarkDao().deleteFolder(folderId)
        }
    }

    fun addShortcut(title: String, rawUrl: String) {
        val (resolved, _) = UrlUtils.resolveInputToUrl(rawUrl, SearchEngine.GOOGLE, true)
        val palette = listOf(0xFF4285F4L, 0xFFEA4335L, 0xFFFBBC05L, 0xFF34A853L, 0xFF5F6368L)
        val order = (shortcuts.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
        viewModelScope.launch(Dispatchers.IO) {
            db.shortcutDao().upsertShortcut(
                FavoriteShortcutEntity(
                    id = "sc_${UUID.randomUUID().toString().take(8)}",
                    title = title.trim().ifBlank { UrlUtils.extractDisplayDomain(resolved) },
                    url = resolved,
                    accentHex = palette[order % palette.size],
                    sortOrder = order
                )
            )
        }
    }

    fun deleteShortcut(id: String) {
        viewModelScope.launch(Dispatchers.IO) { db.shortcutDao().deleteShortcut(id) }
    }

    fun updateSuggestions(query: String) {
        if (!settings.value.showSearchSuggestions) {
            _suggestions.value = emptyList()
            return
        }
        val q = query.trim()
        if (q.isEmpty()) {
            _suggestions.value = searchHistoryList.value.take(5).map {
                SuggestionItem(it.query, "Recent search", it.query, isSearchQuery = true)
            }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val searchHits = db.historyDao().searchQueries(q).map {
                SuggestionItem(it.query, "Search history", it.query, isSearchQuery = true)
            }
            val historyHits = db.historyDao().searchHistory(q).map {
                SuggestionItem(it.title.ifBlank { it.url }, it.url, it.url, isSearchQuery = false)
            }
            val bmHits = db.bookmarkDao().getAllBookmarksOnce()
                .filter { it.title.contains(q, true) || it.url.contains(q, true) }
                .take(4)
                .map { SuggestionItem(it.title, "Bookmark • ${it.url}", it.url, isSearchQuery = false) }
            _suggestions.value = (bmHits + searchHits + historyHits).distinctBy { it.urlOrQuery }.take(8)
        }
    }

    fun openFindInPage() {
        _findInPageActive.value = true
        _activeSheet.value = BrowserSheet.None
    }

    fun updateFindQuery(query: String) {
        lastFindQuery = query
        val tab = activeTab.value ?: return
        tabPool.findInPage(tab.id, query, forward = true) { current, total ->
            _findMatchesInfo.value = current to total
        }
    }

    fun findNext(forward: Boolean) {
        val tab = activeTab.value ?: return
        tabPool.findInPage(tab.id, lastFindQuery, forward) { current, total ->
            _findMatchesInfo.value = current to total
        }
    }

    fun closeFindInPage() {
        activeTab.value?.let { tabPool.clearFindMatches(it.id) }
        _findInPageActive.value = false
        _findMatchesInfo.value = 0 to 0
    }

    fun openReaderMode() {
        val tab = activeTab.value ?: return
        val url = tab.url
        if (url.isBlank()) return
        _activeSheet.value = BrowserSheet.None
        viewModelScope.launch {
            val article = ReaderModeScript.extractArticle(url, tab.title)
            if (article == null) {
                _snackbarMessages.tryEmit("Reader mode is unavailable for this page.")
            } else {
                _readerArticle.value = article
            }
        }
    }

    fun closeReaderMode() {
        _readerArticle.value = null
    }

    fun toggleSiteAllowlist(domain: String) {
        val normalized = domain.trim().lowercase().removePrefix("www.")
        if (normalized.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val exists = allowlistDomains.value.any { it.domain == normalized }
            if (exists) {
                db.contentBlockDao().deleteAllowlist(normalized)
                _snackbarMessages.tryEmit("Protection enabled for $normalized")
            } else {
                db.contentBlockDao().upsertAllowlist(AllowlistDomainEntity(normalized))
                _snackbarMessages.tryEmit("Protection paused for $normalized")
            }
        }
    }

    fun addCustomBlockRule(pattern: String) {
        val cleaned = pattern.trim().lowercase()
        if (cleaned.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.contentBlockDao().upsertRule(CustomBlockRuleEntity(pattern = cleaned))
        }
    }

    fun deleteCustomBlockRule(pattern: String) {
        viewModelScope.launch(Dispatchers.IO) { db.contentBlockDao().deleteRule(pattern) }
    }

    fun toggleExtension(script: ExtensionScriptEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.extensionDao().update(script.copy(enabled = !script.enabled))
        }
    }

    fun installCustomExtension(rawSource: String) {
        val parsed = ExtensionEngine.parseUserScriptOrRaw(rawSource)
        viewModelScope.launch(Dispatchers.IO) {
            db.extensionDao().upsert(parsed)
            _snackbarMessages.tryEmit("Added extension: ${parsed.name}")
        }
    }

    fun deleteExtension(id: String) {
        viewModelScope.launch(Dispatchers.IO) { db.extensionDao().deleteById(id) }
    }

    fun clearBrowsingData(
        clearHistory: Boolean,
        clearSearchHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        clearPermissions: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            if (clearHistory) db.historyDao().clearAllHistory()
            if (clearSearchHistory) db.historyDao().clearSearchHistory()
            if (clearPermissions) db.sitePermissionDao().clearAll()
        }
        tabPool.clearAllBrowsingCacheAndCookies(clearCookies = clearCookies, clearCache = clearCache)
        _snackbarMessages.tryEmit("Selected browsing data cleared")
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { db.historyDao().deleteHistoryItem(id) }
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch(Dispatchers.IO) { db.historyDao().deleteSearchQuery(query) }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    fun setSearchEngine(engine: SearchEngine) = viewModelScope.launch { settingsRepo.setSearchEngine(engine) }
    fun setShowDiscoverFeed(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setShowDiscoverFeed(enabled)
        if (enabled && _discoverArticles.value.isEmpty()) refreshDiscoverFeed()
    }
    fun setWallpaper(wp: HomepageWallpaper) = viewModelScope.launch { settingsRepo.setWallpaper(wp) }
    fun setAdBlocking(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAdBlockingEnabled(enabled) }
    fun setTrackerBlocking(enabled: Boolean) = viewModelScope.launch { settingsRepo.setTrackerBlockingEnabled(enabled) }
    fun setHttpsFirst(enabled: Boolean) = viewModelScope.launch { settingsRepo.setHttpsFirstEnabled(enabled) }
    fun setJavascriptEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepo.setJavascriptEnabled(enabled) }
    fun setCookiePolicy(policy: CookiePolicy) = viewModelScope.launch { settingsRepo.setCookiePolicy(policy) }
    fun setShowSearchSuggestions(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setShowSearchSuggestions(enabled)
    }
    fun acceptLegalDocuments(terms: Boolean, privacy: Boolean, notice: Boolean) {
        if (!terms || !privacy || !notice) return
        viewModelScope.launch { settingsRepo.setLegalAcceptance(terms = true, privacy = true) }
    }

    fun completeOnboarding() = viewModelScope.launch {
        val s = settings.value
        if (s.termsAccepted && s.privacyAccepted && s.legalAcceptedVersion == LEGAL_DOCUMENT_VERSION) {
            settingsRepo.setOnboardingCompleted(true)
        }
    }

    fun setKidsModeEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setKidsModeEnabled(enabled)
        if (enabled) _snackbarMessages.tryEmit("Kids Mode is on")
    }

    fun setKidsAllowlist(domains: Set<String>) = viewModelScope.launch {
        settingsRepo.setKidsAllowlist(domains)
        SearchOverviewWidgetProvider.refresh(appContext)
    }

    fun setDailyReminderEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setDailyReminderEnabled(enabled)
        if (enabled) {
            DailyReminderScheduler.schedule(appContext, settings.value.dailyReminderHour)
        } else {
            DailyReminderScheduler.cancel(appContext)
        }
    }

    fun requestDailyReminderPermission(onDecision: (Boolean) -> Unit) {
        if (NotificationHelper.hasNotificationPermission(appContext)) {
            onDecision(true)
        } else {
            androidPermissionRequester?.invoke(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS)
            ) { granted -> onDecision(granted) } ?: onDecision(false)
        }
    }

    fun setLocalPersonalizationEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setLocalPersonalizationEnabled(enabled)
        if (enabled) refreshDiscoverFeed()
    }

    fun setAdaptiveProgressColorEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setAdaptiveProgressColorEnabled(enabled)
    }

    fun enableWeatherWithPermission() {
        val requester = androidPermissionRequester
        if (weatherRepo.hasCoarseLocationPermission) {
            viewModelScope.launch {
                settingsRepo.setWeatherEnabled(true)
                weatherRepo.refreshWeather(force = true)
                    .onFailure { _snackbarMessages.tryEmit("Weather unavailable: ${it.message ?: "try again later"}") }
                SearchOverviewWidgetProvider.refresh(appContext)
            }
        } else if (requester != null) {
            requester(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION)) { granted ->
                if (granted) {
                    enableWeatherWithPermission()
                } else {
                    _snackbarMessages.tryEmit("Approximate location is needed for the weather card")
                }
            }
        } else {
            _snackbarMessages.tryEmit("Weather permissions are not available")
        }
    }

    fun setWeatherEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setWeatherEnabled(enabled)
        if (enabled && weatherRepo.hasCoarseLocationPermission) {
            weatherRepo.refreshWeather(force = true)
        }
        SearchOverviewWidgetProvider.refresh(appContext)
    }

    fun setWeatherUseCelsius(useCelsius: Boolean) = viewModelScope.launch {
        settingsRepo.setWeatherUseCelsius(useCelsius)
        SearchOverviewWidgetProvider.refresh(appContext)
    }

    fun refreshWeather() = viewModelScope.launch {
        weatherRepo.refreshWeather(force = true)
            .onSuccess { SearchOverviewWidgetProvider.refresh(appContext) }
            .onFailure { _snackbarMessages.tryEmit("Could not refresh weather") }
    }

    fun markDefaultBrowserOffered() = viewModelScope.launch {
        settingsRepo.markDefaultBrowserOffered()
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val dest = File(getApplication<Application>().filesDir, "custom_wallpaper.jpg")
            runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out -> input.copyTo(out) }
                }
                settingsRepo.setWallpaper(HomepageWallpaper.CUSTOM_IMAGE, dest.absolutePath)
                _snackbarMessages.tryEmit("Wallpaper updated")
            }.onFailure {
                _snackbarMessages.tryEmit("Could not load selected image")
            }
        }
    }

    fun refreshDiscoverFeed() {
        val s = settings.value
        if (!s.showDiscoverFeed || s.kidsModeEnabled) return
        viewModelScope.launch {
            _discoverLoading.value = true
            val recentTitles = withContext(Dispatchers.IO) {
                db.historyDao().getAllHistoryOnce().take(25).map { it.title.ifBlank { it.url } }
            }
            discoverRepo.fetchFeed(recentTitles, s.localPersonalizationEnabled)
                .onSuccess { _discoverArticles.value = it }
                .onFailure { _discoverArticles.value = discoverRepo.cachedArticles() }
            _discoverLoading.value = false
            SearchOverviewWidgetProvider.refresh(appContext)
        }
    }

    fun confirmDownload(prompt: PendingDownloadPrompt) {
        _pendingDownload.value = null
        if (settings.value.kidsModeEnabled) {
            _snackbarMessages.tryEmit("Downloads are disabled in Kids Mode")
            return
        }
        val incognito = activeTab.value?.isIncognito == true
        viewModelScope.launch {
            downloadCoordinator.enqueueDownload(prompt, incognito)
                .onSuccess { _snackbarMessages.tryEmit("Downloading ${prompt.fileName}") }
                .onFailure { _snackbarMessages.tryEmit("Download failed: ${it.message}") }
        }
    }

    fun pauseDownload(id: String) = viewModelScope.launch { downloadCoordinator.pauseDownload(id) }
    fun resumeDownload(id: String) = viewModelScope.launch { downloadCoordinator.resumeDownload(id) }
    fun cancelDownload(id: String) = viewModelScope.launch { downloadCoordinator.cancelDownload(id) }
    fun retryDownload(id: String) = viewModelScope.launch { downloadCoordinator.retryDownload(id) }

    fun dismissDownloadPrompt() {
        _pendingDownload.value = null
    }

    fun refreshDownloads() {
        viewModelScope.launch { downloadCoordinator.refreshStatuses() }
    }

    fun openDownload(record: DownloadRecordEntity) {
        if (!downloadCoordinator.openDownloadedFile(record)) {
            _snackbarMessages.tryEmit("No app found to open ${record.fileName}")
        }
    }

    fun shareDownload(record: DownloadRecordEntity) {
        if (!downloadCoordinator.shareDownloadedFile(record)) {
            _snackbarMessages.tryEmit("Unable to share ${record.fileName}")
        }
    }

    fun deleteDownloadRecord(id: String) {
        viewModelScope.launch(Dispatchers.IO) { db.downloadDao().deleteById(id) }
    }

    fun confirmExternalIntent(prompt: PendingExternalIntent) {
        _pendingExternalIntent.value = null
        if (settings.value.kidsModeEnabled) {
            _snackbarMessages.tryEmit("External apps are disabled in Kids Mode")
            return
        }
        val ctx = getApplication<Application>()
        runCatching {
            val intent = if (prompt.url.startsWith("intent://")) {
                Intent.parseUri(prompt.url, Intent.URI_INTENT_SCHEME).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    component = null
                    selector = null
                }
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(prompt.url)).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        }.onFailure {
            _snackbarMessages.tryEmit("No compatible app installed for this link")
        }
    }

    fun dismissExternalIntent() {
        _pendingExternalIntent.value = null
    }

    private fun updateStoredSitePermission(
        origin: String,
        transform: (SitePermissionEntity) -> SitePermissionEntity
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = db.sitePermissionDao().getByOrigin(origin) ?: SitePermissionEntity(origin = origin)
            db.sitePermissionDao().upsert(transform(current).copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun updateSitePermissionEntity(entity: SitePermissionEntity) {
        viewModelScope.launch(Dispatchers.IO) { db.sitePermissionDao().upsert(entity) }
    }

    fun deleteSitePermission(origin: String) {
        viewModelScope.launch(Dispatchers.IO) { db.sitePermissionDao().deleteOrigin(origin) }
    }

    fun saveWebDavConfig(config: WebDavConfig) {
        settingsRepo.saveWebDavConfig(config)
        _webDavConfig.value = config
        _snackbarMessages.tryEmit("WebDAV credentials saved securely")
    }

    fun clearWebDavConfig() {
        settingsRepo.clearWebDavConfig()
        _webDavConfig.value = WebDavConfig()
        _snackbarMessages.tryEmit("WebDAV credentials removed")
    }

    fun testWebDavSync() {
        viewModelScope.launch {
            _syncBusy.value = true
            syncRepo.testWebDavConnection()
                .onSuccess { _snackbarMessages.tryEmit("WebDAV connection verified") }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "Connection failed") }
            _syncBusy.value = false
        }
    }

    fun pushWebDavSync() {
        viewModelScope.launch {
            _syncBusy.value = true
            persistNormalTabsAsync()
            syncRepo.pushToWebDav()
                .onSuccess { _snackbarMessages.tryEmit("Encrypted snapshot uploaded to WebDAV") }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "Upload failed") }
            _syncBusy.value = false
        }
    }

    fun pullWebDavSync() {
        viewModelScope.launch {
            _syncBusy.value = true
            syncRepo.pullFromWebDav()
                .onSuccess {
                    restoreSavedSession()
                    _snackbarMessages.tryEmit("Synced data restored from WebDAV")
                }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "Restore failed") }
            _syncBusy.value = false
        }
    }

    fun exportEncryptedBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            _syncBusy.value = true
            persistNormalTabsAsync()
            syncRepo.exportEncryptedBackupToUri(uri, passphrase)
                .onSuccess { _snackbarMessages.tryEmit("Encrypted backup exported") }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "Export failed") }
            _syncBusy.value = false
        }
    }

    fun importEncryptedBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            _syncBusy.value = true
            syncRepo.importEncryptedBackupFromUri(uri, passphrase)
                .onSuccess {
                    restoreSavedSession()
                    _snackbarMessages.tryEmit("Encrypted backup restored")
                }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "Invalid passphrase or backup file") }
            _syncBusy.value = false
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            performUpdateCheck(manual = true)
        }
    }

    private suspend fun performUpdateCheck(manual: Boolean) {
        val now = System.currentTimeMillis()
        if (!manual && now - settingsRepo.getLastUpdateCheckTimestamp() < AUTO_UPDATE_CHECK_INTERVAL_MS) {
            return
        }
        settingsRepo.markUpdateChecked(now)
        _updateState.value = UpdateUiState.Checking(manual = manual)

        updateRepository.fetchLatestRelease()
            .onSuccess { release ->
                if (!GitHubReleaseRepository.ReleaseVersion.isNewerThanInstalled(release.versionCode)) {
                    if (manual) _snackbarMessages.tryEmit("You are up to date")
                    if (_updateState.value is UpdateUiState.Checking) {
                        _updateState.value = UpdateUiState.Idle
                    }
                    return@onSuccess
                }

                if (!manual && settingsRepo.getSeenUpdateTag() == release.tag) {
                    _updateState.value = UpdateUiState.Idle
                    return@onSuccess
                }

                settingsRepo.markUpdateSeen(release.tag)
                _updateState.value = UpdateUiState.Available(release)
            }
            .onFailure { error ->
                if (manual) {
                    _snackbarMessages.tryEmit(error.message ?: "Could not check for updates")
                }
                if (_updateState.value is UpdateUiState.Checking) {
                    _updateState.value = UpdateUiState.Idle
                }
            }
    }

    fun startUpdate() {
        val release: ReleaseInfo = when (val state = _updateState.value) {
            is UpdateUiState.Available -> state.release
            is UpdateUiState.Error -> state.release
            is UpdateUiState.InstallPermissionRequired -> state.release
            else -> null
        } ?: return

        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(release, 0L, release.assetSize)
            updateManager.downloadVerifyAndStage(release) { downloaded, total ->
                _updateState.value = UpdateUiState.Downloading(release, downloaded, total)
            }.onSuccess { apk ->
                if (updateManager.canInstallPackages()) {
                    launchInstall(apk)
                } else {
                    _updateState.value = UpdateUiState.InstallPermissionRequired(release, apk)
                }
            }.onFailure { error ->
                _updateState.value = UpdateUiState.Error(
                    message = error.message ?: "The update could not be installed",
                    release = release
                )
            }
        }
    }

    fun retryUpdate() {
        when (val state = _updateState.value) {
            is UpdateUiState.Error -> {
                if (state.release != null) startUpdate() else checkForUpdates()
            }
            else -> startUpdate()
        }
    }

    fun dismissUpdate() {
        updateJob?.cancel()
        updateJob = null
        _updateState.value = UpdateUiState.Idle
    }

    fun openInstallSettings() {
        _updateEvents.tryEmit(UpdateEvent.OpenInstallSettings(updateManager.buildInstallSettingsIntent()))
    }

    fun resumePendingInstallIfAllowed() {
        val state = _updateState.value
        if (state is UpdateUiState.InstallPermissionRequired && updateManager.canInstallPackages()) {
            launchInstall(state.apk)
        }
    }

    fun onInstallPermissionReturned() {
        resumePendingInstallIfAllowed()
    }

    fun onInstallerResult(succeeded: Boolean) {
        _updateState.value = UpdateUiState.Idle
        if (succeeded) {
            updateManager.deleteStagedApk()
            _snackbarMessages.tryEmit("Update installed")
        } else {
            _snackbarMessages.tryEmit("Installation cancelled")
        }
    }

    private fun launchInstall(apk: File) {
        _updateState.value = UpdateUiState.Installing
        _updateEvents.tryEmit(UpdateEvent.Install(updateManager.buildInstallIntent(apk)))
    }

    fun deliverFileChooserResult(uris: Array<Uri>?) {
        pendingFileChooserResult?.invoke(uris)
        pendingFileChooserResult = null
    }

    fun setShowTabOverview(show: Boolean) { _showTabOverview.value = show }
    fun setActiveSheet(sheet: BrowserSheet) { _activeSheet.value = sheet }
    fun setAddressBarExpanded(expanded: Boolean) {
        _isAddressBarExpanded.value = expanded
        if (expanded) updateSuggestions("")
    }

    // --- GeckoTabCallbacks ---

    override fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) {
            it.copy(
                url = url,
                isHomePage = false,
                isLoading = true,
                progress = 15,
                sslFailure = null,
                pageError = null
            )
        }
    }

    override fun onPageFinished(tabId: String, url: String) {
        val tab = _tabs.value.find { it.id == tabId }
        updateTab(tabId) {
            it.copy(
                url = url,
                isLoading = false,
                progress = 100,
                canGoBack = tabPool.canGoBack(tabId),
                canGoForward = tabPool.canGoForward(tabId)
            )
        }
        if (tab != null && !tab.isIncognito && url.startsWith("http") && url != lastRecordedHistoryUrl) {
            lastRecordedHistoryUrl = url
            viewModelScope.launch(Dispatchers.IO) {
                db.historyDao().insertHistory(
                    HistoryEntity(title = tab.title.ifBlank { UrlUtils.extractDisplayDomain(url) }, url = url)
                )
            }
        }
        persistNormalTabsAsync()
    }

    override fun onProgressChanged(tabId: String, progress: Int) {
        updateTab(tabId) {
            it.copy(progress = progress, isLoading = progress in 1..99)
        }
    }

    override fun onTitleChanged(tabId: String, title: String) {
        updateTab(tabId) { it.copy(title = title) }
        persistNormalTabsAsync()
    }

    override fun onFaviconChanged(tabId: String, icon: Bitmap?) {
        if (icon != null) {
            updateTab(tabId) { it.copy(favicon = icon) }
        }
    }

    override fun onRequestBlocked(tabId: String, category: BlockCategory, domain: String) {
        updateTab(tabId) {
            val updatedDomains = if (domain in it.blockedDomains) {
                it.blockedDomains
            } else {
                (listOf(domain) + it.blockedDomains).take(20)
            }
            it.copy(blockedCount = it.blockedCount + 1, blockedDomains = updatedDomains)
        }
        viewModelScope.launch {
            when (category) {
                BlockCategory.AD -> settingsRepo.incrementBlockedStats(1L, 0L)
                BlockCategory.TRACKER -> settingsRepo.incrementBlockedStats(0L, 1L)
                BlockCategory.CUSTOM -> settingsRepo.incrementBlockedStats(1L, 0L)
            }
        }
    }

    override fun onSslError(tabId: String, info: SslFailureInfo) {
        updateTab(tabId) { it.copy(sslFailure = info, isLoading = false, progress = 0) }
    }

    override fun onPageError(tabId: String, error: PageErrorInfo) {
        updateTab(tabId) { it.copy(pageError = error, isLoading = false, progress = 0) }
    }

    override fun onExternalIntentPrompt(prompt: PendingExternalIntent) {
        _pendingExternalIntent.value = prompt
    }

    override fun onDownloadPrompt(prompt: PendingDownloadPrompt) {
        _pendingDownload.value = prompt
    }

    override fun onFullScreenChanged(view: View?, active: Boolean) {
        _fullscreenVideoView.value = if (active) view else null
    }

    override fun onCanGoBackChanged(tabId: String, canGoBack: Boolean) {
        updateTab(tabId) { it.copy(canGoBack = canGoBack) }
    }

    override fun onCanGoForwardChanged(tabId: String, canGoForward: Boolean) {
        updateTab(tabId) { it.copy(canGoForward = canGoForward) }
    }

    override fun onOpenNewTabRequested(url: String, privateMode: Boolean) {
        val id = createNewTab(isIncognito = privateMode, switchToIt = true)
        loadUrlInTab(id, url)
    }

    override fun onAndroidPermissionsRequest(permissions: Array<String>, onResult: (Boolean) -> Unit) {
        val requester = androidPermissionRequester
        if (requester == null) {
            onResult(false)
            return
        }
        requester(permissions, onResult)
    }

    override fun onContentPermissionRequest(
        tabId: String,
        origin: String,
        resources: List<String>,
        onResult: (Boolean) -> Unit
    ) {
        if (settings.value.kidsModeEnabled) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val stored = withContext(Dispatchers.IO) { db.sitePermissionDao().getByOrigin(origin) }
            val statusFor = { res: String ->
                when (res) {
                    "location" -> stored?.location
                    "camera" -> stored?.camera
                    "microphone" -> stored?.microphone
                    "notifications" -> stored?.protectedMedia
                    else -> null
                }
            }
            val allAllowed = stored != null && resources.all { statusFor(it) == PermissionStatus.ALLOW.name }
            val anyDenied = stored != null && resources.any { statusFor(it) == PermissionStatus.DENY.name }
            when {
                allAllowed -> onResult(true)
                anyDenied -> onResult(false)
                else -> _pendingSitePermission.value = PendingSitePermissionDialog(
                    origin = origin,
                    isGeolocation = resources == listOf("location"),
                    requestedResources = resources,
                    onResult = onResult
                )
            }
        }
    }

    override fun onFileChooserRequest(acceptTypes: Array<String>, onResult: (Array<Uri>?) -> Unit) {
        if (settings.value.kidsModeEnabled) {
            onResult(null)
            return
        }
        pendingFileChooserResult?.invoke(null)
        pendingFileChooserResult = onResult
        pendingFileChooserTrigger.tryEmit(acceptTypes)
    }

    override fun onKidsModeBlocked(tabId: String, url: String) {
        _snackbarMessages.tryEmit("Blocked in Kids Mode: not on the parent-approved allowlist")
    }

    override fun onThemeColorChanged(tabId: String, color: Int?) {
        updateTab(tabId) { it.copy(themeColor = color) }
    }

    fun resolveSitePermissionDialog(allow: Boolean, remember: Boolean) {
        val pending = _pendingSitePermission.value ?: return
        _pendingSitePermission.value = null
        pending.onResult?.invoke(allow)
        if (remember) {
            updateStoredSitePermission(pending.origin) { current ->
                var next = current
                for (res in pending.requestedResources) {
                    val status = if (allow) PermissionStatus.ALLOW.name else PermissionStatus.DENY.name
                    next = when (res) {
                        "location" -> next.copy(location = status)
                        "camera" -> next.copy(camera = status)
                        "microphone" -> next.copy(microphone = status)
                        "notifications" -> next.copy(protectedMedia = status)
                        else -> next
                    }
                }
                next
            }
        }
    }

    private fun updateTab(tabId: String, transform: (TabUiState) -> TabUiState) {
        _tabs.update { list -> list.map { if (it.id == tabId) transform(it) else it } }
    }

    override fun onCleared() {
        super.onCleared()
        updateJob?.cancel()
        tabPool.destroyAll()
    }

    companion object {
        private const val AUTO_UPDATE_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1_000L
    }
}
