package com.sneezerray.search.engine

import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import com.sneezerray.search.data.model.PageErrorInfo
import com.sneezerray.search.data.model.PendingDownloadPrompt
import com.sneezerray.search.data.model.PendingExternalIntent
import com.sneezerray.search.data.model.SslFailureInfo

/**
 * Bridge between the GeckoView engine layer and the Compose/ViewModel UI layer.
 * No Android WebView types are exposed across this boundary.
 */
interface GeckoTabCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onTitleChanged(tabId: String, title: String)
    fun onFaviconChanged(tabId: String, icon: Bitmap?)
    fun onRequestBlocked(tabId: String, category: BlockCategory, domain: String)
    fun onSslError(tabId: String, info: SslFailureInfo)
    fun onPageError(tabId: String, error: PageErrorInfo)
    fun onExternalIntentPrompt(prompt: PendingExternalIntent)
    fun onDownloadPrompt(prompt: PendingDownloadPrompt)
    fun onFullScreenChanged(view: View?, active: Boolean)
    fun onCanGoBackChanged(tabId: String, canGoBack: Boolean)
    fun onCanGoForwardChanged(tabId: String, canGoForward: Boolean)
    fun onOpenNewTabRequested(url: String, privateMode: Boolean)
    fun onAndroidPermissionsRequest(permissions: Array<String>, onResult: (Boolean) -> Unit)
    fun onContentPermissionRequest(
        tabId: String,
        origin: String,
        resources: List<String>,
        onResult: (Boolean) -> Unit
    )
    fun onFileChooserRequest(acceptTypes: Array<String>, onResult: (Array<Uri>?) -> Unit)
    fun onKidsModeBlocked(tabId: String, url: String)
    fun onThemeColorChanged(tabId: String, color: Int?)
}
