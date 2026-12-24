package com.sneezerray.search.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.sneezerray.search.data.model.PageErrorInfo
import com.sneezerray.search.data.model.PendingExternalIntent
import com.sneezerray.search.data.model.SslFailureInfo
import java.io.ByteArrayInputStream

interface WebTabCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onTitleChanged(tabId: String, title: String)
    fun onFaviconChanged(tabId: String, icon: Bitmap?)
    fun onRequestBlocked(tabId: String, category: BlockCategory, domain: String)
    fun onSslError(tabId: String, info: SslFailureInfo)
    fun onPageError(tabId: String, error: PageErrorInfo)
    fun onExternalIntentPrompt(prompt: PendingExternalIntent)
    fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onHideCustomView()
    fun onShowFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams
    ): Boolean
    fun onSitePermissionRequest(origin: String, request: PermissionRequest)
    fun onGeolocationRequest(origin: String, callback: GeolocationPermissions.Callback)
}

class SearchWebViewClient(
    private val tabId: String,
    private val context: Context,
    private val contentBlocker: ContentBlockerEngine,
    private val extensionEngine: ExtensionEngine,
    private val callbacks: WebTabCallbacks
) : WebViewClient() {

    @Volatile
    private var currentPageHost: String = ""

    private val emptyResponseBytes = ByteArray(0)

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?
    ): WebResourceResponse? {
        val reqUrl = request?.url?.toString() ?: return null
        if (request.isForMainFrame) return null

        val result = contentBlocker.evaluateRequest(reqUrl, currentPageHost)
        if (result.shouldBlock && result.category != null && result.matchedDomain != null) {
            callbacks.onRequestBlocked(tabId, result.category, result.matchedDomain)
            return WebResourceResponse(
                "text/plain",
                "utf-8",
                ByteArrayInputStream(emptyResponseBytes)
            )
        }
        return super.shouldInterceptRequest(view, request)
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val url = request?.url?.toString() ?: return false
        if (UrlUtils.isSafeWebScheme(url)) {
            return false
        }

        // External app scheme handling (intent://, mailto:, tel:, etc.)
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
        return true
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        val safeUrl = url.orEmpty()
        currentPageHost = UrlUtils.extractHost(safeUrl)
        callbacks.onPageStarted(tabId, safeUrl)
        if (view != null) {
            extensionEngine.injectMatchingScripts(view, safeUrl, "document-start")
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        val safeUrl = url.orEmpty()
        currentPageHost = UrlUtils.extractHost(safeUrl)
        if (view != null) {
            extensionEngine.injectMatchingScripts(view, safeUrl, "document-end")
        }
        callbacks.onPageFinished(
            tabId = tabId,
            url = safeUrl,
            canGoBack = view?.canGoBack() == true,
            canGoForward = view?.canGoForward() == true
        )
    }

    /**
     * Strict HTTPS validation: NEVER call handler.proceed() on invalid certificates.
     */
    override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
        handler?.cancel()
        val failingUrl = error?.url ?: view?.url.orEmpty()
        val reason = when (error?.primaryError) {
            SslError.SSL_EXPIRED -> "The website's security certificate has expired."
            SslError.SSL_IDMISMATCH -> "The security certificate does not match this domain."
            SslError.SSL_NOTYETVALID -> "The security certificate is not yet valid."
            SslError.SSL_UNTRUSTED -> "The certificate authority is not trusted by Android."
            SslError.SSL_DATE_INVALID -> "The certificate date is invalid."
            else -> "An untrusted SSL/TLS certificate error occurred."
        }
        callbacks.onSslError(
            tabId,
            SslFailureInfo(
                url = failingUrl,
                host = UrlUtils.extractHost(failingUrl),
                reason = reason
            )
        )
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?
    ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame == true) {
            callbacks.onPageError(
                tabId,
                PageErrorInfo(
                    url = request.url?.toString().orEmpty(),
                    errorCode = error?.errorCode ?: -1,
                    description = error?.description?.toString() ?: "Unable to load this page."
                )
            )
        }
    }
}

class SearchWebChromeClient(
    private val tabId: String,
    private val callbacks: WebTabCallbacks
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        callbacks.onProgressChanged(tabId, newProgress)
    }

    override fun onReceivedTitle(view: WebView?, title: String?) {
        super.onReceivedTitle(view, title)
        if (!title.isNullOrBlank()) {
            callbacks.onTitleChanged(tabId, title)
        }
    }

    override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
        super.onReceivedIcon(view, icon)
        callbacks.onFaviconChanged(tabId, icon)
    }

    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
        if (view != null && callback != null) {
            callbacks.onShowCustomView(view, callback)
        }
    }

    override fun onHideCustomView() {
        callbacks.onHideCustomView()
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?
    ): Boolean {
        if (filePathCallback == null || fileChooserParams == null) return false
        return callbacks.onShowFileChooser(filePathCallback, fileChooserParams)
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        if (request == null) return
        val origin = request.origin?.toString().orEmpty()
        callbacks.onSitePermissionRequest(origin, request)
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?
    ) {
        if (origin != null && callback != null) {
            callbacks.onGeolocationRequest(origin, callback)
        }
    }
}
