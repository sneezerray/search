package com.sneezerray.search.ui.screens

import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sneezerray.search.data.model.ThemeMode
import com.sneezerray.search.ui.BrowserSheet
import com.sneezerray.search.ui.BrowserViewModel
import com.sneezerray.search.ui.theme.SearchBrowserTheme
import com.sneezerray.search.updates.UpdateUiState

@Composable
fun SearchBrowserApp(
    viewModel: BrowserViewModel,
    voiceSearchAvailable: Boolean,
    pipSupported: Boolean,
    inPictureInPicture: Boolean,
    onVoiceSearchClick: () -> Unit,
    onSharePage: (title: String, url: String) -> Unit,
    onEnterPip: () -> Unit,
    onPickWallpaperPhoto: () -> Unit,
    onExportEncryptedBackup: (passphrase: String) -> Unit,
    onImportEncryptedBackup: (passphrase: String) -> Unit,
    onRequestAndroidPermissions: (permissions: Array<String>, onGranted: (Boolean) -> Unit) -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val tabs by viewModel.tabs.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val tabGroups by viewModel.tabGroups.collectAsState()
    val closedTabStack by viewModel.closedTabStack.collectAsState()
    val shortcuts by viewModel.shortcuts.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val bookmarkFolders by viewModel.bookmarkFolders.collectAsState()
    val browsingHistory by viewModel.historyList.collectAsState()
    val searchHistory by viewModel.searchHistoryList.collectAsState()
    val downloads by viewModel.downloads.collectAsState()
    val customRules by viewModel.customBlockRules.collectAsState()
    val allowlist by viewModel.allowlistDomains.collectAsState()
    val sitePermissions by viewModel.sitePermissions.collectAsState()
    val extensions by viewModel.extensions.collectAsState()
    val discoverArticles by viewModel.discoverArticles.collectAsState()
    val discoverLoading by viewModel.discoverLoading.collectAsState()

    val showTabOverview by viewModel.showTabOverview.collectAsState()
    val activeSheet by viewModel.activeSheet.collectAsState()
    val isAddressBarExpanded by viewModel.isAddressBarExpanded.collectAsState()
    val suggestions by viewModel.suggestions.collectAsState()
    val findInPageActive by viewModel.findInPageActive.collectAsState()
    val findMatchesInfo by viewModel.findMatchesInfo.collectAsState()
    val readerArticle by viewModel.readerArticle.collectAsState()
    val fullscreenVideoView by viewModel.fullscreenVideoView.collectAsState()

    val pendingDownload by viewModel.pendingDownload.collectAsState()
    val pendingExternalIntent by viewModel.pendingExternalIntent.collectAsState()
    val pendingSitePermission by viewModel.pendingSitePermission.collectAsState()
    val webDavConfig by viewModel.webDavConfig.collectAsState()
    val syncBusy by viewModel.syncBusy.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    val currentTab = activeTab
    val isIncognito = currentTab?.isIncognito == true
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = isIncognito || settings.themeMode == ThemeMode.DARK ||
        (settings.themeMode == ThemeMode.SYSTEM && systemDark)

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    SearchBrowserTheme(
        themeMode = settings.themeMode,
        isIncognito = isIncognito
    ) {
        UpdateDialog(
            state = updateState,
            onUpdateNow = { viewModel.startUpdate() },
            onLater = { viewModel.dismissUpdate() },
            onRetry = { viewModel.retryUpdate() },
            onOpenInstallSettings = { viewModel.openInstallSettings() },
            onInstallNow = { viewModel.resumePendingInstallIfAllowed() }
        )

        if (!settings.onboardingCompleted) {
            OnboardingScreen(onFinish = { viewModel.completeOnboarding() })
            return@SearchBrowserTheme
        }

        if (fullscreenVideoView != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { container ->
                        container.removeAllViews()
                        val view = fullscreenVideoView ?: return@AndroidView
                        (view.parent as? ViewGroup)?.removeView(view)
                        container.addView(view)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            return@SearchBrowserTheme
        }

        if (currentTab == null) return@SearchBrowserTheme

        val isCurrentBookmarked = !currentTab.isHomePage &&
            bookmarks.any { it.url == currentTab.url }

        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 112.dp)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (inPictureInPicture) 0.dp else 0.dp)
            ) {
                // Main Content Layer: Homepage or WebView
                if (currentTab.isHomePage) {
                    HomepageScreen(
                        isIncognito = currentTab.isIncognito,
                        settings = settings,
                        shortcuts = shortcuts,
                        browsingHistory = browsingHistory,
                        bookmarkCount = bookmarks.size,
                        downloadCount = downloads.size,
                        discoverArticles = discoverArticles,
                        discoverLoading = discoverLoading,
                        voiceSearchAvailable = voiceSearchAvailable,
                        tabCount = tabs.size,
                        onSearchTap = { viewModel.setAddressBarExpanded(true) },
                        onVoiceSearchTap = onVoiceSearchClick,
                        onOpenUrl = { url -> viewModel.loadUrlInTab(currentTab.id, url) },
                        onAddShortcut = { title, url -> viewModel.addShortcut(title, url) },
                        onDeleteShortcut = { id -> viewModel.deleteShortcut(id) },
                        onNewIncognitoTab = { viewModel.createNewTab(isIncognito = true, switchToIt = true) },
                        onOpenTabOverview = { viewModel.setShowTabOverview(true) },
                        onOpenSettings = { viewModel.setActiveSheet(BrowserSheet.Settings) },
                        onOpenWallpaperPicker = { viewModel.setActiveSheet(BrowserSheet.Wallpaper) },
                        onRefreshDiscover = { viewModel.refreshDiscoverFeed() },
                        onOpenBookmarks = { viewModel.setActiveSheet(BrowserSheet.Bookmarks) },
                        onOpenHistory = { viewModel.setActiveSheet(BrowserSheet.History) },
                        onOpenDownloads = { viewModel.setActiveSheet(BrowserSheet.Downloads) }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = innerPadding.calculateTopPadding(),
                                bottom = if (inPictureInPicture) 0.dp else 96.dp
                            )
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                FrameLayout(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                            },
                            update = { container ->
                                val wv: WebView = viewModel.getOrCreateWebViewForTab(currentTab, isDarkTheme)
                                if (container.childCount != 1 || container.getChildAt(0) !== wv) {
                                    container.removeAllViews()
                                    (wv.parent as? ViewGroup)?.removeView(wv)
                                    container.addView(wv)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        currentTab.sslFailure?.let { ssl ->
                            SslBlockedOverlay(
                                info = ssl,
                                onGoBackSafe = { viewModel.goBack() },
                                onGoHome = { viewModel.navigateHome() }
                            )
                        }

                        if (currentTab.sslFailure == null && currentTab.pageError != null) {
                            PageErrorOverlay(
                                error = currentTab.pageError,
                                onRetry = { viewModel.reloadOrStop() },
                                onGoHome = { viewModel.navigateHome() }
                            )
                        }
                    }
                }

                // Find In Page Top Bar
                if (findInPageActive) {
                    Box(modifier = Modifier.align(Alignment.TopCenter)) {
                        FindInPageBar(
                            matchInfo = findMatchesInfo,
                            onQueryChange = { viewModel.updateFindQuery(it) },
                            onPrevious = { viewModel.findNext(false) },
                            onNext = { viewModel.findNext(true) },
                            onClose = { viewModel.closeFindInPage() }
                        )
                    }
                }

                // Safari-inspired Floating Bottom Address Bar (hidden in PiP)
                if (!inPictureInPicture && !showTabOverview && readerArticle == null) {
                    Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                        FloatingBottomAddressBar(
                            tab = currentTab,
                            tabCount = tabs.size,
                            expanded = isAddressBarExpanded,
                            suggestions = suggestions,
                            voiceSearchAvailable = voiceSearchAvailable,
                            onExpandChange = { viewModel.setAddressBarExpanded(it) },
                            onQueryChange = { viewModel.updateSuggestions(it) },
                            onSubmitQuery = { viewModel.submitOmniboxInput(it, currentTab.id) },
                            onBack = { viewModel.goBack() },
                            onForward = { viewModel.goForward() },
                            onReloadOrStop = { viewModel.reloadOrStop() },
                            onHome = { viewModel.navigateHome() },
                            onOpenTabs = { viewModel.setShowTabOverview(true) },
                            onOpenMenu = { viewModel.setActiveSheet(BrowserSheet.Menu) },
                            onOpenShield = { viewModel.setActiveSheet(BrowserSheet.SiteShield) },
                            onVoiceSearch = onVoiceSearchClick,
                            onCopiedMessage = { /* Feedback handled nicely */ }
                        )
                    }
                }

                // Reader Mode Fullscreen Overlay
                readerArticle?.let { article ->
                    ReaderModeOverlay(
                        article = article,
                        onClose = { viewModel.closeReaderMode() }
                    )
                }

                // Tab Overview Screen
                if (showTabOverview) {
                    TabOverviewScreen(
                        tabs = tabs,
                        activeTabId = currentTab.id,
                        tabGroups = tabGroups,
                        closedTabStack = closedTabStack,
                        onSelectTab = { viewModel.selectTab(it) },
                        onCloseTab = { viewModel.closeTab(it) },
                        onDuplicateTab = { viewModel.duplicateTab(it) },
                        onCreateTab = { incog, grp -> viewModel.createNewTab(incog, true, grp) },
                        onRestoreClosedTab = { viewModel.restoreLastClosedTab() },
                        onCreateGroup = { name, color -> viewModel.createTabGroup(name, color) },
                        onRenameGroup = { id, name -> viewModel.renameTabGroup(id, name) },
                        onDeleteGroup = { id -> viewModel.deleteTabGroup(id) },
                        onMoveTabToGroup = { tabId, grpId -> viewModel.moveTabToGroup(tabId, grpId) },
                        onDismiss = { viewModel.setShowTabOverview(false) }
                    )
                }
            }
        }

        // Modal Sheets
        when (activeSheet) {
            BrowserSheet.None -> Unit
            BrowserSheet.Menu -> BrowserMenuSheet(
                tab = currentTab,
                isBookmarked = isCurrentBookmarked,
                pipSupported = pipSupported,
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onNewTab = { viewModel.createNewTab(isIncognito = false, switchToIt = true) },
                onNewIncognitoTab = { viewModel.createNewTab(isIncognito = true, switchToIt = true) },
                onToggleBookmark = { viewModel.toggleCurrentBookmark() },
                onSharePage = { onSharePage(currentTab.title, currentTab.url) },
                onOpenFindInPage = { viewModel.openFindInPage() },
                onOpenReaderMode = { viewModel.openReaderMode() },
                onToggleDesktopSite = { viewModel.toggleDesktopSite() },
                onEnterPip = onEnterPip,
                onZoomChanged = { viewModel.setTabZoom(it) },
                onNavigateSheet = { viewModel.setActiveSheet(it) }
            )
            BrowserSheet.Bookmarks -> BookmarksSheet(
                folders = bookmarkFolders,
                bookmarks = bookmarks,
                currentUrl = currentTab.url,
                currentTitle = currentTab.title,
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onOpenUrl = { viewModel.loadUrlInTab(currentTab.id, it) },
                onCreateFolder = { name, parentId -> viewModel.createBookmarkFolder(name, parentId) },
                onDeleteFolder = { viewModel.deleteBookmarkFolder(it) },
                onSaveBookmark = { title, url, folderId -> viewModel.saveBookmark(title, url, folderId) },
                onDeleteBookmark = { viewModel.deleteBookmark(it) }
            )
            BrowserSheet.History -> HistorySheet(
                browsingHistory = browsingHistory,
                searchHistory = searchHistory,
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onOpenUrl = { viewModel.loadUrlInTab(currentTab.id, it) },
                onRunSearch = { viewModel.submitOmniboxInput(it, currentTab.id) },
                onDeleteHistoryItem = { viewModel.deleteHistoryItem(it) },
                onDeleteSearchItem = { viewModel.deleteSearchHistoryItem(it) },
                onOpenClearData = { viewModel.setActiveSheet(BrowserSheet.ClearData) }
            )
            BrowserSheet.Downloads -> DownloadsSheet(
                downloads = downloads,
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onRefresh = { viewModel.refreshDownloads() },
                onOpenFile = { viewModel.openDownload(it) },
                onShareFile = { viewModel.shareDownload(it) },
                onDeleteRecord = { viewModel.deleteDownloadRecord(it) }
            )
            BrowserSheet.SiteShield -> SiteShieldSheet(
                tab = currentTab,
                settings = settings,
                customRules = customRules,
                allowlist = allowlist,
                sitePermissions = sitePermissions,
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onToggleSiteAllowlist = { viewModel.toggleSiteAllowlist(it) },
                onAddCustomRule = { viewModel.addCustomBlockRule(it) },
                onDeleteCustomRule = { viewModel.deleteCustomBlockRule(it) },
                onDeleteSitePermission = { viewModel.deleteSitePermission(it) }
            )
            BrowserSheet.Extensions -> ExtensionsSheet(
                extensions = extensions,
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onToggleExtension = { viewModel.toggleExtension(it) },
                onInstallExtension = { viewModel.installCustomExtension(it) },
                onDeleteExtension = { viewModel.deleteExtension(it) }
            )
            BrowserSheet.Settings -> SettingsSheet(
                settings = settings,
                sitePermissions = sitePermissions,
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onThemeChange = { viewModel.setThemeMode(it) },
                onSearchEngineChange = { viewModel.setSearchEngine(it) },
                onDiscoverToggle = { viewModel.setShowDiscoverFeed(it) },
                onSuggestionsToggle = { viewModel.setShowSearchSuggestions(it) },
                onAdBlockingToggle = { viewModel.setAdBlocking(it) },
                onTrackerBlockingToggle = { viewModel.setTrackerBlocking(it) },
                onHttpsFirstToggle = { viewModel.setHttpsFirst(it) },
                onJavascriptToggle = { viewModel.setJavascriptEnabled(it) },
                onCookiePolicyChange = { viewModel.setCookiePolicy(it) },
                onDeleteSitePermission = { viewModel.deleteSitePermission(it) },
                onOpenWallpaper = { viewModel.setActiveSheet(BrowserSheet.Wallpaper) },
                onOpenSync = { viewModel.setActiveSheet(BrowserSheet.Sync) },
                onOpenClearData = { viewModel.setActiveSheet(BrowserSheet.ClearData) },
                updateCheckBusy = updateState is UpdateUiState.Checking,
                onCheckForUpdates = { viewModel.checkForUpdates() }
            )
            BrowserSheet.Wallpaper -> WallpaperSheet(
                currentWallpaper = settings.wallpaper,
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onSelectWallpaper = { viewModel.setWallpaper(it) },
                onPickCustomPhoto = onPickWallpaperPhoto
            )
            BrowserSheet.Sync -> SyncSheet(
                config = webDavConfig,
                lastSyncTimestamp = settings.lastSyncTimestamp,
                syncBusy = syncBusy,
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onSaveWebDav = { viewModel.saveWebDavConfig(it) },
                onClearWebDav = { viewModel.clearWebDavConfig() },
                onTestWebDav = { viewModel.testWebDavSync() },
                onPushWebDav = { viewModel.pushWebDavSync() },
                onPullWebDav = { viewModel.pullWebDavSync() },
                onExportEncryptedFile = onExportEncryptedBackup,
                onImportEncryptedFile = onImportEncryptedBackup
            )
            BrowserSheet.ClearData -> ClearDataDialog(
                onDismiss = { viewModel.setActiveSheet(BrowserSheet.None) },
                onConfirm = { h, sh, c, cache, p ->
                    viewModel.clearBrowsingData(h, sh, c, cache, p)
                    viewModel.setActiveSheet(BrowserSheet.None)
                }
            )
        }

        // Download Safety Confirmation Dialog
        pendingDownload?.let { dl ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissDownloadPrompt() },
                title = {
                    Text(if (dl.isPotentiallyRisky) "Potentially Risky File" else "Download File")
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("File: ${dl.fileName}")
                        if (dl.isPotentiallyRisky) {
                            Text(
                                text = "This file type can execute code or install apps. Only download from sources you trust.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.confirmDownload(dl) }) {
                        Text("Download")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissDownloadPrompt() }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // External App Link Dialog
        pendingExternalIntent?.let { ext ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissExternalIntent() },
                title = { Text("Open External App?") },
                text = {
                    Text("This link wants to open ${ext.appLabel}:\n${ext.url}")
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.confirmExternalIntent(ext) }) {
                        Text("Open")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissExternalIntent() }) {
                        Text("Stay in Search")
                    }
                }
            )
        }

        // Site Runtime & Origin Permission Dialog
        pendingSitePermission?.let { perm ->
            var rememberChoice by remember(perm) { mutableStateOf(true) }
            val readableLabel = remember(perm) {
                if (perm.isGeolocation) {
                    "your location"
                } else {
                    perm.requestedResources.joinToString(", ") { res ->
                        when (res) {
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE -> "Camera"
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> "Microphone"
                            PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> "Protected Media"
                            else -> "Device Resource"
                        }
                    }
                }
            }

            AlertDialog(
                onDismissRequest = { viewModel.resolveSitePermissionDialog(allow = false, remember = false) },
                title = { Text("Site Permission Request") },
                text = {
                    Column {
                        Text("${perm.origin} is requesting access to $readableLabel.")
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = rememberChoice, onCheckedChange = { rememberChoice = it })
                            Text("Remember decision for this site", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val androidPerms = buildList {
                                if (perm.isGeolocation) {
                                    add(android.Manifest.permission.ACCESS_FINE_LOCATION)
                                    add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                                } else {
                                    if (PermissionRequest.RESOURCE_VIDEO_CAPTURE in perm.requestedResources) {
                                        add(android.Manifest.permission.CAMERA)
                                    }
                                    if (PermissionRequest.RESOURCE_AUDIO_CAPTURE in perm.requestedResources) {
                                        add(android.Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }.toTypedArray()

                            if (androidPerms.isEmpty()) {
                                viewModel.resolveSitePermissionDialog(allow = true, remember = rememberChoice)
                            } else {
                                onRequestAndroidPermissions(androidPerms) { granted ->
                                    viewModel.resolveSitePermissionDialog(allow = granted, remember = rememberChoice)
                                }
                            }
                        }
                    ) { Text("Allow") }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.resolveSitePermissionDialog(allow = false, remember = rememberChoice) }
                    ) { Text("Block") }
                }
            )
        }
    }
}
