package com.sneezerray.search.data.sync

import com.sneezerray.search.data.preferences.WebDavConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

interface SyncProvider {
    suspend fun pushEncryptedEnvelope(envelopeJson: String): Result<Unit>
    suspend fun pullEncryptedEnvelope(): Result<String>
    suspend fun verifyConnection(): Result<Unit>
}

class WebDavSyncClient(
    private val httpClient: OkHttpClient,
    private val configProvider: () -> WebDavConfig
) : SyncProvider {

    private fun targetFileUrl(config: WebDavConfig): String {
        val base = config.serverUrl.trim().trimEnd('/')
        require(base.startsWith("https://")) {
            "WebDAV Sync requires an HTTPS server URL for credential security."
        }
        return "$base/search_browser_sync_v1.json"
    }

    private fun authHeader(config: WebDavConfig): String =
        Credentials.basic(config.username, config.password)

    override suspend fun verifyConnection(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = configProvider()
            require(cfg.isConfigured) { "Complete all WebDAV fields before testing." }
            val url = cfg.serverUrl.trim().trimEnd('/') + "/"
            require(url.startsWith("https://")) { "WebDAV server URL must use https://." }

            val request = Request.Builder()
                .url(url)
                .method("PROPFIND", ByteArray(0).toRequestBody(null))
                .header("Authorization", authHeader(cfg))
                .header("Depth", "0")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful && response.code != 207) {
                    error("WebDAV server returned HTTP ${response.code}")
                }
            }
        }
    }

    override suspend fun pushEncryptedEnvelope(envelopeJson: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cfg = configProvider()
                require(cfg.isConfigured) { "WebDAV sync is not configured." }
                val url = targetFileUrl(cfg)
                val body = envelopeJson.toRequestBody("application/json; charset=utf-8".toMediaType())

                val request = Request.Builder()
                    .url(url)
                    .put(body)
                    .header("Authorization", authHeader(cfg))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("WebDAV upload failed with HTTP ${response.code}")
                    }
                }
            }
        }

    override suspend fun pullEncryptedEnvelope(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = configProvider()
            require(cfg.isConfigured) { "WebDAV sync is not configured." }
            val url = targetFileUrl(cfg)

            val request = Request.Builder()
                .url(url)
                .get()
                .header("Authorization", authHeader(cfg))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("WebDAV download failed with HTTP ${response.code}")
                }
                response.body?.string() ?: error("Empty response from WebDAV server")
            }
        }
    }
}
