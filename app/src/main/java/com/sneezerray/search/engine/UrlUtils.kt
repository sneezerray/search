package com.sneezerray.search.engine

import android.net.Uri
import com.sneezerray.search.data.model.SearchEngine
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object UrlUtils {

    private val domainRegex = Regex(
        "^(localhost|([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}|(\\d{1,3}\\.){3}\\d{1,3})(:\\d{1,5})?(/.*)?$"
    )

    private val riskyExtensions = setOf(
        "apk", "exe", "msi", "bat", "cmd", "sh", "bin", "jar", "dmg", "pkg", "deb", "rpm", "vbs", "ps1"
    )

    fun resolveInputToUrl(
        rawInput: String,
        searchEngine: SearchEngine,
        httpsFirst: Boolean
    ): Pair<String, Boolean> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return "" to false

        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            val resolved = if (httpsFirst && lower.startsWith("http://") && !isLocalAddress(lower)) {
                "https://" + trimmed.substring(7)
            } else {
                trimmed
            }
            return resolved to false
        }

        if (!trimmed.contains(' ') && domainRegex.matches(trimmed)) {
            val scheme = if (httpsFirst && !isLocalAddress(lower)) "https://" else "http://"
            return (scheme + trimmed) to false
        }

        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        val searchUrl = searchEngine.searchUrlTemplate.replace("%s", encoded)
        return searchUrl to true
    }

    fun isLocalAddress(urlOrHost: String): Boolean {
        val host = extractHost(urlOrHost).lowercase(Locale.ROOT)
        return host == "localhost" ||
            host == "127.0.0.1" ||
            host.startsWith("192.168.") ||
            host.startsWith("10.") ||
            host.endsWith(".local")
    }

    fun extractHost(url: String): String {
        if (url.isBlank()) return ""
        return runCatching {
            val withScheme = if (url.contains("://")) url else "https://$url"
            Uri.parse(withScheme).host.orEmpty().lowercase(Locale.ROOT)
        }.getOrDefault("")
    }

    fun extractDisplayDomain(url: String): String {
        if (url.isBlank()) return "Search"
        val host = extractHost(url)
        return host.removePrefix("www.").ifBlank { url }
    }

    fun isSafeWebScheme(url: String): Boolean {
        val scheme = runCatching { Uri.parse(url).scheme?.lowercase(Locale.ROOT) }.getOrNull()
        return scheme == "http" || scheme == "https" || scheme == "about" || scheme == "blob" || scheme == "data"
    }

    fun sanitizeFileName(
        url: String,
        contentDisposition: String?,
        mimeType: String?
    ): String {
        val guessed = guessFileName(url, contentDisposition, mimeType)
        val cleaned = guessed
            .replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1F]"), "_")
            .trim()
            .trimStart('.')
        return cleaned.ifBlank { "download_${System.currentTimeMillis()}" }
    }

    private fun guessFileName(
        url: String,
        contentDisposition: String?,
        mimeType: String?
    ): String {
        val dispositionName = Regex("""(?i)filename\*?=(?:UTF-8''|\"?)([^";]+)""")
            .find(contentDisposition.orEmpty())?.groupValues?.get(1)
            ?.trim('"', '\'')?.substringAfterLast('/')
        if (!dispositionName.isNullOrBlank()) return dispositionName
        val path = runCatching { Uri.parse(url).path }.getOrNull().orEmpty()
        val lastSegment = path.substringAfterLast('/')
        if (lastSegment.contains('.') && !lastSegment.startsWith('.')) return lastSegment
        val extension = when (mimeType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)) {
            "text/html" -> ".html"
            "text/plain" -> ".txt"
            "application/json" -> ".json"
            "application/pdf" -> ".pdf"
            "image/jpeg" -> ".jpg"
            "image/png" -> ".png"
            "image/gif" -> ".gif"
            "image/webp" -> ".webp"
            "audio/mpeg" -> ".mp3"
            "audio/ogg" -> ".ogg"
            "video/mp4" -> ".mp4"
            "video/webm" -> ".webm"
            "application/zip" -> ".zip"
            else -> ".bin"
        }
        return "download_${System.currentTimeMillis()}$extension"
    }

    fun isPotentiallyRiskyDownload(fileName: String, mimeType: String?): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext in riskyExtensions) return true
        return mimeType == "application/vnd.android.package-archive" ||
            mimeType == "application/x-msdownload"
    }
}
