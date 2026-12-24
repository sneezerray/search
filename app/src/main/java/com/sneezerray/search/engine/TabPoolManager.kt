package com.sneezerray.search.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.sneezerray.search.data.model.CookiePolicy
import com.sneezerray.search.data.preferences.BrowserSettings

class TabPoolManager(
    private val context: Context,
    private val contentBlocker: ContentBlockerEngine,
    private val extensionEngine: ExtensionEngine,
    private val callbacks: WebTabCallbacks,
    private val downloadListener: DownloadListener
) {
    private val webViews = mutableMapOf<String, WebView>()

    fun getOrCreateWebView(
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        zoomPercent: Int,
        isDarkTheme: Boolean,
        settings: BrowserSettings
    ): WebView {
        val existing = webViews[tabId]
        if (existing != null) return existing

        val webView = createConfiguredWebView(
            tabId = tabId,
            isIncognito = isIncognito,
            isDesktopMode = isDesktopMode,
            zoomPercent = zoomPercent,
            isDarkTheme = isDarkTheme,
            settings = settings
        )
        webViews[tabId] = webView
        return webView
    }

    fun getExisting(tabId: String): WebView? = webViews[tabId]

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        zoomPercent: Int,
        isDarkTheme: Boolean,
        settings: BrowserSettings
    ): WebView {
        return WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(if (isDarkTheme || isIncognito) Color.parseColor("#121316") else Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true

            webViewClient = SearchWebViewClient(
                tabId = tabId,
                context = context,
                contentBlocker = contentBlocker,
                extensionEngine = extensionEngine,
                callbacks = callbacks
            )
            webChromeClient = SearchWebChromeClient(tabId = tabId, callbacks = callbacks)
            setDownloadListener(downloadListener)

            applySettings(
                webView = this,
                isIncognito = isIncognito,
                isDesktopMode = isDesktopMode,
                zoomPercent = zoomPercent,
                isDarkTheme = isDarkTheme,
                browserSettings = settings
            )
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applySettings(
        webView: WebView,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        zoomPercent: Int,
        isDarkTheme: Boolean,
        browserSettings: BrowserSettings
    ) {
        val ws = webView.settings
        ws.javaScriptEnabled = browserSettings.javascriptEnabled
        ws.domStorageEnabled = !isIncognito
        ws.databaseEnabled = !isIncognito
        ws.cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        ws.loadsImagesAutomatically = true
        ws.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        ws.allowFileAccess = false
        ws.allowContentAccess = true
        ws.javaScriptCanOpenWindowsAutomatically = false
        ws.setSupportMultipleWindows(false)
        ws.mediaPlaybackRequiresUserGesture = true
        ws.builtInZoomControls = true
        ws.displayZoomControls = false
        ws.setSupportZoom(true)
        ws.textZoom = zoomPercent.coerceIn(50, 220)
        ws.useWideViewPort = isDesktopMode
        ws.loadWithOverviewMode = isDesktopMode
        ws.userAgentString = if (isDesktopMode) DESKTOP_USER_AGENT else null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ws.safeBrowsingEnabled = true
        }

        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(ws, isDarkTheme || isIncognito)
        }

        val cookieManager = CookieManager.getInstance()
        if (isIncognito) {
            cookieManager.setAcceptCookie(false)
            cookieManager.setAcceptThirdPartyCookies(webView, false)
        } else {
            when (browserSettings.cookiePolicy) {
                CookiePolicy.ALLOW_ALL -> {
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(webView, true)
                }
                CookiePolicy.BLOCK_THIRD_PARTY -> {
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(webView, false)
                }
                CookiePolicy.BLOCK_ALL -> {
                    cookieManager.setAcceptCookie(false)
                    cookieManager.setAcceptThirdPartyCookies(webView, false)
                }
            }
        }
    }

    fun applySettingsToAll(
        browserSettings: BrowserSettings,
        isDarkTheme: Boolean,
        tabMetadata: Map<String, Triple<Boolean, Boolean, Int>>
    ) {
        webViews.forEach { (tabId, webView) ->
            val (incognito, desktop, zoom) = tabMetadata[tabId] ?: Triple(false, false, 100)
            applySettings(webView, incognito, desktop, zoom, isDarkTheme, browserSettings)
        }
    }

    fun destroyTab(tabId: String, wasIncognito: Boolean, remainingIncognitoCount: Int) {
        webViews.remove(tabId)?.let { webView ->
            (webView.parent as? ViewGroup)?.removeView(webView)
            if (wasIncognito) {
                webView.clearHistory()
                webView.clearFormData()
                webView.clearCache(true)
            }
            webView.stopLoading()
            webView.destroy()
        }
        if (wasIncognito && remainingIncognitoCount == 0) {
            CookieManager.getInstance().removeSessionCookies(null)
            WebStorage.getInstance().deleteAllData()
        }
    }

    fun clearAllBrowsingCacheAndCookies(clearCookies: Boolean, clearCache: Boolean) {
        if (clearCache) {
            webViews.values.forEach { it.clearCache(true) }
        }
        if (clearCookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
    }

    fun destroyAll() {
        webViews.values.forEach { webView ->
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.destroy()
        }
        webViews.clear()
    }

    companion object {
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"
    }
}
