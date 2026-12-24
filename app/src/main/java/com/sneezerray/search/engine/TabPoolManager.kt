package com.sneezerray.search.engine

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Looper
import android.view.ViewGroup
import com.sneezerray.search.data.model.CookiePolicy
import com.sneezerray.search.data.model.PageErrorInfo
import com.sneezerray.search.data.model.PendingDownloadPrompt
import com.sneezerray.search.data.model.PendingExternalIntent
import com.sneezerray.search.data.model.SslFailureInfo
import com.sneezerray.search.data.preferences.BrowserSettings
import com.sneezerray.search.downloads.DownloadCoordinator
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.StorageController
import org.mozilla.geckoview.WebRequestError

/**
 * GeckoView session/view pool. Each tab owns one GeckoSession and one GeckoView; GeckoRuntime is
 * process-wide and created lazily on the UI thread.
 */
class TabPoolManager(
    private val context: Context,
    private val contentBlocker: ContentBlockerEngine,
    private val callbacks: GeckoTabCallbacks,
    private val downloadCoordinator: DownloadCoordinator
) {
    private val sessions = mutableMapOf<String, GeckoSession>()
    private val views = mutableMapOf<String, GeckoView>()
    private val currentUrls = mutableMapOf<String, String>()
    private val currentHosts = mutableMapOf<String, String>()
    private val canGoBackMap = mutableMapOf<String, Boolean>()
    private val canGoForwardMap = mutableMapOf<String, Boolean>()
    private val incognitoSessions = mutableSetOf<String>()

    /** Set while Kids Mode is active; every top-level and subframe load must pass this guard. */
    var kidsModeGuard: ((String) -> Boolean)? = null

    private val runtime: GeckoRuntime by lazy { createRuntime() }
    private lateinit var contentBlockingSettings: ContentBlocking.Settings

    fun getOrCreateView(
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        zoomPercent: Int,
        isDarkTheme: Boolean,
        settings: BrowserSettings
    ): GeckoView {
        val existing = views[tabId]
        if (existing != null) return existing
        val session = getOrCreateSession(tabId, isIncognito, isDesktopMode, zoomPercent, settings)
        val view = GeckoView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(if (isDarkTheme || isIncognito) Color.parseColor("#070E1E") else Color.WHITE)
            setSession(session)
        }
        views[tabId] = view
        return view
    }

    fun getExistingView(tabId: String): GeckoView? = views[tabId]

    fun getExistingSession(tabId: String): GeckoSession? = sessions[tabId]

    fun currentUrl(tabId: String): String? = currentUrls[tabId]

    fun canGoBack(tabId: String): Boolean = canGoBackMap[tabId] == true

    fun canGoForward(tabId: String): Boolean = canGoForwardMap[tabId] == true

    fun goBack(tabId: String) {
        sessions[tabId]?.goBack()
    }

    fun goForward(tabId: String) {
        sessions[tabId]?.goForward()
    }

    fun reload(tabId: String) {
        sessions[tabId]?.reload()
    }

    fun stopLoading(tabId: String) {
        sessions[tabId]?.stop()
    }

    fun loadUri(tabId: String, url: String) {
        val session = sessions[tabId] ?: return
        currentUrls[tabId] = url
        currentHosts[tabId] = UrlUtils.extractHost(url)
        session.loadUri(url)
    }

    fun loadUrl(
        tabId: String,
        url: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        zoomPercent: Int,
        isDarkTheme: Boolean,
        browserSettings: BrowserSettings
    ) {
        val session = getOrCreateSession(
            tabId, isIncognito, isDesktopMode, zoomPercent, browserSettings
        )
        applySettings(session, isIncognito, isDesktopMode, zoomPercent, isDarkTheme, browserSettings)
        loadUri(tabId, url)
    }

    fun findInPage(tabId: String, query: String, forward: Boolean, onResult: (Int, Int) -> Unit) {
        val session = sessions[tabId] ?: return onResult(0, 0)
        if (query.isEmpty()) {
            session.finder.clear()
            return onResult(0, 0)
        }
        val flags = if (forward) 0 else GeckoSession.FINDER_FIND_BACKWARDS
        session.finder.find(query, flags).then(
            GeckoResult.OnValueListener<GeckoSession.FinderResult, Void> { result ->
                if (result == null || !result.found) onResult(0, 0)
                else onResult(result.current, result.total)
                null
            },
            GeckoResult.OnExceptionListener<Void> { _ ->
                onResult(0, 0)
                null
            }
        )
    }

    fun clearFindMatches(tabId: String) {
        sessions[tabId]?.finder?.clear()
    }

    private fun getOrCreateSession(
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        zoomPercent: Int,
        settings: BrowserSettings
    ): GeckoSession {
        val existing = sessions[tabId]
        if (existing != null) return existing

        val sessionSettings = GeckoSessionSettings.Builder()
            .usePrivateMode(isIncognito)
            .userAgentMode(
                if (isDesktopMode) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            )
            .viewportMode(
                if (isDesktopMode) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
                else GeckoSessionSettings.VIEWPORT_MODE_MOBILE
            )
            .build()
        val session = GeckoSession(sessionSettings)
        attachDelegates(tabId, session)
        session.open(runtime)
        if (isIncognito) incognitoSessions.add(tabId)
        applySessionSettings(session, isIncognito, isDesktopMode, zoomPercent, false, settings)
        sessions[tabId] = session
        return session
    }

    private fun createRuntime(): GeckoRuntime {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            throw IllegalStateException("GeckoRuntime must be created on the main thread")
        }
        contentBlockingSettings = ContentBlocking.Settings.Builder()
            .antiTracking(ContentBlocking.AntiTracking.STRICT)
            .safeBrowsing(ContentBlocking.SafeBrowsing.DEFAULT)
            .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.STRICT)
            .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS)
            .cookieBehaviorPrivateMode(ContentBlocking.CookieBehavior.ACCEPT_NONE)
            .build()
        val settings = GeckoRuntimeSettings.Builder()
            .contentBlocking(contentBlockingSettings)
            .javaScriptEnabled(true)
            .globalPrivacyControlEnabled(true)
            .preferredColorScheme(GeckoRuntimeSettings.COLOR_SCHEME_SYSTEM)
            .allowInsecureConnections(GeckoRuntimeSettings.HTTPS_ONLY)
            .build()
        return GeckoRuntime.create(context, settings).apply {
            setDelegate(object : GeckoRuntime.Delegate {
                override fun onShutdown() {
                    sessions.clear()
                    views.clear()
                    currentUrls.clear()
                    currentHosts.clear()
                    canGoBackMap.clear()
                    canGoForwardMap.clear()
                }
            })
        }
    }

    private fun attachDelegates(tabId: String, session: GeckoSession) {
        session.setNavigationDelegate(object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: List<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                val safeUrl = url.orEmpty()
                currentUrls[tabId] = safeUrl
                currentHosts[tabId] = UrlUtils.extractHost(safeUrl)
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                canGoBackMap[tabId] = canGoBack
                callbacks.onCanGoBackChanged(tabId, canGoBack)
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                canGoForwardMap[tabId] = canGoForward
                callbacks.onCanGoForwardChanged(tabId, canGoForward)
            }

            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny>? {
                val uri = request.uri
                val guard = kidsModeGuard
                if (guard != null && !guard(uri)) {
                    callbacks.onKidsModeBlocked(tabId, uri)
                    return GeckoResult.deny()
                }
                if (!UrlUtils.isSafeWebScheme(uri)) {
                    promptExternalIntent(uri)
                    return GeckoResult.deny()
                }
                if (request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW) {
                    callbacks.onOpenNewTabRequested(uri, session.settings.usePrivateMode)
                    return GeckoResult.deny()
                }
                if (request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_CURRENT) {
                    val check = contentBlocker.evaluateRequest(uri, currentHosts[tabId].orEmpty())
                    if (check.shouldBlock && check.category != null && check.matchedDomain != null) {
                        callbacks.onRequestBlocked(tabId, check.category, check.matchedDomain)
                        return GeckoResult.deny()
                    }
                }
                return GeckoResult.allow()
            }

            override fun onSubframeLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny>? {
                if (kidsModeGuard?.invoke(request.uri) == false) return GeckoResult.deny()
                val check = contentBlocker.evaluateRequest(
                    request.uri,
                    currentHosts[tabId].orEmpty()
                )
                if (check.shouldBlock && check.category != null && check.matchedDomain != null) {
                    callbacks.onRequestBlocked(tabId, check.category, check.matchedDomain)
                    return GeckoResult.deny()
                }
                return GeckoResult.allow()
            }

            override fun onNewSession(
                session: GeckoSession,
                uri: String
            ): GeckoResult<GeckoSession>? = null

            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError
            ): GeckoResult<String>? {
                val safeUrl = uri.orEmpty()
                if (error.category == WebRequestError.ERROR_CATEGORY_SECURITY ||
                    error.code == WebRequestError.ERROR_SECURITY_SSL ||
                    error.code == WebRequestError.ERROR_SECURITY_BAD_CERT ||
                    error.code == WebRequestError.ERROR_BAD_HSTS_CERT
                ) {
                    callbacks.onSslError(
                        tabId,
                        SslFailureInfo(
                            url = safeUrl,
                            host = UrlUtils.extractHost(safeUrl),
                            reason = describeError(error.code)
                        )
                    )
                } else {
                    callbacks.onPageError(
                        tabId,
                        PageErrorInfo(
                            url = safeUrl,
                            errorCode = error.code,
                            description = describeError(error.code)
                        )
                    )
                }
                return null
            }
        })

        session.setProgressDelegate(object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                currentUrls[tabId] = url
                currentHosts[tabId] = UrlUtils.extractHost(url)
                callbacks.onPageStarted(tabId, url)
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                callbacks.onProgressChanged(tabId, progress)
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                callbacks.onPageFinished(tabId, currentUrls[tabId].orEmpty())
            }
        })

        session.setContentDelegate(object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (!title.isNullOrBlank()) {
                    callbacks.onTitleChanged(tabId, title)
                }
            }

            override fun onWebAppManifest(session: GeckoSession, manifest: org.json.JSONObject) {
                val raw = manifest.optString("theme_color", "")
                val parsed = runCatching {
                    val hex = raw.removePrefix("#")
                    if (hex.length == 8 || hex.length == 6) {
                        android.graphics.Color.parseColor(
                            if (hex.length == 6) "#FF$hex" else "#$hex"
                        )
                    } else null
                }.getOrNull()
                callbacks.onThemeColorChanged(tabId, parsed)
            }

            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                callbacks.onFullScreenChanged(if (fullScreen) views[tabId] else null, fullScreen)
            }

            override fun onExternalResponse(
                session: GeckoSession,
                response: org.mozilla.geckoview.WebResponse
            ) {
                if (kidsModeGuard != null) {
                    callbacks.onKidsModeBlocked(tabId, response.uri)
                    return
                }
                val headers = response.headers
                val disposition = headers["Content-Disposition"] ?: headers["content-disposition"]
                val mimeType = headers["Content-Type"] ?: headers["content-type"]
                val length = (headers["Content-Length"] ?: headers["content-length"])
                    ?.toLongOrNull() ?: -1L
                callbacks.onDownloadPrompt(
                    downloadCoordinator.buildPrompt(
                        url = response.uri,
                        userAgent = "",
                        contentDisposition = disposition,
                        mimeType = mimeType,
                        contentLength = length
                    )
                )
            }
        })

        session.setContentBlockingDelegate(object : ContentBlocking.Delegate {
            override fun onContentBlocked(session: GeckoSession, event: ContentBlocking.BlockEvent) {
                val domain = UrlUtils.extractHost(event.uri)
                if (domain.isNotBlank()) {
                    callbacks.onRequestBlocked(tabId, BlockCategory.TRACKER, domain)
                }
            }
        })

        session.setPermissionDelegate(object : GeckoSession.PermissionDelegate {
            override fun onAndroidPermissionsRequest(
                session: GeckoSession,
                permissions: Array<String>?,
                callback: GeckoSession.PermissionDelegate.Callback
            ) {
                callbacks.onAndroidPermissionsRequest(permissions ?: emptyArray()) { granted ->
                    if (granted) callback.grant() else callback.reject()
                }
            }

            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission
            ): GeckoResult<Int>? {
                val resource = when (perm.permission) {
                    GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> "location"
                    GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> "notifications"
                    else -> return GeckoResult.fromValue(
                        GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                    )
                }
                val result = GeckoResult<Int>()
                callbacks.onContentPermissionRequest(
                    tabId = tabId,
                    origin = originOf(perm.uri),
                    resources = listOf(resource)
                ) { allow ->
                    result.complete(
                        if (allow) GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        else GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                    )
                }
                return result
            }

            override fun onMediaPermissionRequest(
                session: GeckoSession,
                uri: String,
                video: Array<GeckoSession.PermissionDelegate.MediaSource>?,
                audio: Array<GeckoSession.PermissionDelegate.MediaSource>?,
                callback: GeckoSession.PermissionDelegate.MediaCallback
            ) {
                val resources = buildList {
                    if (!video.isNullOrEmpty()) add("camera")
                    if (!audio.isNullOrEmpty()) add("microphone")
                }
                callbacks.onContentPermissionRequest(
                    tabId = tabId,
                    origin = originOf(uri),
                    resources = resources
                ) { allow ->
                    if (allow) callback.grant(video?.firstOrNull(), audio?.firstOrNull())
                    else callback.reject()
                }
            }
        })

        session.setPromptDelegate(object : GeckoSession.PromptDelegate {
            override fun onFilePrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.FilePrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse>? {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                callbacks.onFileChooserRequest(prompt.mimeTypes ?: emptyArray()) { uris ->
                    result.complete(
                        if (uris != null && uris.isNotEmpty()) prompt.confirm(context, uris)
                        else prompt.dismiss()
                    )
                }
                return result
            }
        })
    }

    private fun applySessionSettings(
        session: GeckoSession,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        zoomPercent: Int,
        isDarkTheme: Boolean,
        settings: BrowserSettings
    ) {
        session.settings.setAllowJavascript(settings.javascriptEnabled)
        session.settings.setUseTrackingProtection(true)
        session.settings.setSuspendMediaWhenInactive(true)
        session.settings.setUserAgentMode(
            if (isDesktopMode) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
            else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        )
        session.settings.setViewportMode(
            if (isDesktopMode) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
            else GeckoSessionSettings.VIEWPORT_MODE_MOBILE
        )
        runtime.settings.setJavaScriptEnabled(settings.javascriptEnabled)
        runtime.settings.setFontSizeFactor(zoomPercent.coerceIn(70, 200) / 100f)
        runtime.settings.setPreferredColorScheme(
            if (isDarkTheme) GeckoRuntimeSettings.COLOR_SCHEME_DARK
            else GeckoRuntimeSettings.COLOR_SCHEME_LIGHT
        )
        contentBlockingSettings.setCookieBehavior(
            when (settings.cookiePolicy) {
                CookiePolicy.ALLOW_ALL -> ContentBlocking.CookieBehavior.ACCEPT_ALL
                CookiePolicy.BLOCK_THIRD_PARTY -> ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS
                CookiePolicy.BLOCK_ALL -> ContentBlocking.CookieBehavior.ACCEPT_NONE
            }
        )
        contentBlockingSettings.setCookieBehaviorPrivateMode(
            if (isIncognito) ContentBlocking.CookieBehavior.ACCEPT_NONE
            else ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS
        )
    }

    fun applySettings(
        session: GeckoSession,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        zoomPercent: Int,
        isDarkTheme: Boolean,
        browserSettings: BrowserSettings
    ) {
        applySessionSettings(
            session, isIncognito, isDesktopMode, zoomPercent, isDarkTheme, browserSettings
        )
    }

    fun applySettingsToAll(
        browserSettings: BrowserSettings,
        isDarkTheme: Boolean,
        tabMetadata: Map<String, Triple<Boolean, Boolean, Int>>
    ) {
        sessions.forEach { (tabId, session) ->
            val (incognito, desktop, zoom) = tabMetadata[tabId] ?: Triple(false, false, 100)
            applySettings(session, incognito, desktop, zoom, isDarkTheme, browserSettings)
        }
    }

    fun setZoomPercent(percent: Int) {
        runtime.settings.setFontSizeFactor(percent.coerceIn(70, 200) / 100f)
    }

    fun destroyTab(tabId: String, wasIncognito: Boolean, remainingIncognitoCount: Int) {
        views.remove(tabId)?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
        }
        sessions.remove(tabId)?.let { session ->
            detachDelegates(session)
            session.close()
        }
        incognitoSessions.remove(tabId)
        currentUrls.remove(tabId)
        currentHosts.remove(tabId)
        canGoBackMap.remove(tabId)
        canGoForwardMap.remove(tabId)
        if (wasIncognito && remainingIncognitoCount == 0) {
            runtime.getStorageController().clearData(StorageController.ClearFlags.COOKIES)
        }
    }

    fun clearAllBrowsingCacheAndCookies(clearCookies: Boolean, clearCache: Boolean) {
        var flags = 0L
        if (clearCache) flags = flags or StorageController.ClearFlags.ALL_CACHES
        if (clearCookies) flags = flags or StorageController.ClearFlags.COOKIES
        if (flags != 0L) {
            runtime.getStorageController().clearData(flags)
        }
    }

    fun destroyAll() {
        views.values.forEach { view ->
            (view.parent as? ViewGroup)?.removeView(view)
        }
        sessions.values.forEach { session ->
            detachDelegates(session)
            session.close()
        }
        views.clear()
        sessions.clear()
        incognitoSessions.clear()
        currentUrls.clear()
        currentHosts.clear()
        canGoBackMap.clear()
        canGoForwardMap.clear()
    }

    private fun detachDelegates(session: GeckoSession) {
        session.setNavigationDelegate(null)
        session.setProgressDelegate(null)
        session.setContentDelegate(null)
        session.setPermissionDelegate(null)
        session.setPromptDelegate(null)
        session.setContentBlockingDelegate(null)
    }

    private fun promptExternalIntent(url: String) {
        if (kidsModeGuard != null) return
        runCatching {
            val intent = if (url.startsWith("intent://")) {
                Intent.parseUri(url, Intent.URI_INTENT_SCHEME).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    component = null
                    selector = null
                }
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                }
            }
            val resolveInfo = context.packageManager.resolveActivity(intent, 0)
            val label = resolveInfo?.loadLabel(context.packageManager)?.toString() ?: "External App"
            callbacks.onExternalIntentPrompt(PendingExternalIntent(url = url, appLabel = label))
        }
    }

    private fun originOf(uri: String): String {
        return runCatching {
            val parsed = java.net.URI(uri)
            val scheme = parsed.scheme.orEmpty()
            val host = parsed.host.orEmpty()
            val port = parsed.port
            if (scheme.isBlank() || host.isBlank()) uri
            else buildString {
                append(scheme).append("://").append(host)
                if (port != -1) append(':').append(port)
            }
        }.getOrDefault(uri)
    }

    private fun describeError(code: Int): String = when (code) {
        WebRequestError.ERROR_SECURITY_SSL -> "Secure connection failed (SSL error)."
        WebRequestError.ERROR_SECURITY_BAD_CERT -> "The site's security certificate is not trusted."
        WebRequestError.ERROR_BAD_HSTS_CERT -> "The site's HSTS certificate is invalid."
        WebRequestError.ERROR_HTTPS_ONLY -> "HTTPS-only mode blocked an insecure connection."
        WebRequestError.ERROR_CONNECTION_REFUSED -> "Connection refused by the server."
        WebRequestError.ERROR_NET_TIMEOUT -> "The connection timed out."
        WebRequestError.ERROR_UNKNOWN_HOST -> "Server host could not be found."
        WebRequestError.ERROR_OFFLINE -> "Device is offline."
        WebRequestError.ERROR_MALFORMED_URI -> "Invalid web address."
        WebRequestError.ERROR_UNKNOWN_PROTOCOL -> "Unsupported web protocol."
        WebRequestError.ERROR_REDIRECT_LOOP -> "Too many redirects."
        WebRequestError.ERROR_SAFEBROWSING_MALWARE_URI,
        WebRequestError.ERROR_SAFEBROWSING_PHISHING_URI,
        WebRequestError.ERROR_SAFEBROWSING_UNWANTED_URI,
        WebRequestError.ERROR_SAFEBROWSING_HARMFUL_URI -> "Blocked by Safe Browsing."
        else -> "The page could not be loaded (Gecko error $code)."
    }
}
