package com.sneezerray.search.data.model

import android.graphics.Bitmap

enum class ThemeMode(val label: String) {
    SYSTEM("Follow System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class SearchEngine(
    val label: String,
    val searchUrlTemplate: String,
    val homeUrl: String
) {
    GOOGLE("Google", "https://www.google.com/search?q=%s", "https://www.google.com"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com"),
    BING("Bing", "https://www.bing.com/search?q=%s", "https://www.bing.com"),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query=%s", "https://www.startpage.com"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=%s", "https://search.brave.com")
}

enum class CookiePolicy(val label: String, val description: String) {
    ALLOW_ALL("Allow all cookies", "Best site compatibility"),
    BLOCK_THIRD_PARTY("Block third-party cookies", "Recommended balance of privacy and compatibility"),
    BLOCK_ALL("Block all cookies", "Maximum privacy; some logins may not work")
}

enum class HomepageWallpaper(val label: String) {
    CLEAN_DEFAULT("Pixel Clean"),
    GOOGLE_AURORA("Aurora Prism"),
    PIXEL_BREEZE("Sky Breeze"),
    SUNSET_MINIMAL("Warm Horizon"),
    MIDNIGHT_SLATE("Midnight Slate"),
    CUSTOM_IMAGE("Custom Photo")
}

enum class PermissionStatus(val label: String) {
    ASK("Ask every time"),
    ALLOW("Allow"),
    DENY("Block")
}

data class SslFailureInfo(
    val url: String,
    val host: String,
    val reason: String
)

data class PageErrorInfo(
    val url: String,
    val errorCode: Int,
    val description: String
)

data class TabUiState(
    val id: String,
    val groupId: String? = null,
    val url: String = "",
    val title: String = "New Tab",
    val favicon: Bitmap? = null,
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isIncognito: Boolean = false,
    val isDesktopMode: Boolean = false,
    val zoomPercent: Int = 100,
    val blockedCount: Int = 0,
    val blockedDomains: List<String> = emptyList(),
    val sslFailure: SslFailureInfo? = null,
    val pageError: PageErrorInfo? = null,
    val isHomePage: Boolean = true,
    val themeColor: Int? = null
)

data class ClosedTabRecord(
    val url: String,
    val title: String,
    val groupId: String?,
    val isDesktopMode: Boolean,
    val closedAt: Long = System.currentTimeMillis()
)

data class DiscoverArticle(
    val id: String,
    val title: String,
    val source: String,
    val url: String,
    val summary: String,
    val publishedAt: String,
    val imageUrl: String? = null
)

data class ReaderArticle(
    val title: String,
    val byline: String,
    val siteName: String,
    val paragraphs: List<String>
)

data class SuggestionItem(
    val title: String,
    val subtitle: String,
    val urlOrQuery: String,
    val isSearchQuery: Boolean
)

data class PendingDownloadPrompt(
    val url: String,
    val fileName: String,
    val mimeType: String?,
    val contentLength: Long,
    val userAgent: String,
    val contentDisposition: String?,
    val isPotentiallyRisky: Boolean
)

data class PendingExternalIntent(
    val url: String,
    val appLabel: String
)

data class WeatherSnapshot(
    val temperatureC: Float,
    val apparentTemperatureC: Float,
    val humidityPercent: Int,
    val weatherCode: Int,
    val placeLabel: String,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val conditionLabel: String
        get() = when (weatherCode) {
            0 -> "Clear sky"
            1, 2 -> "Partly cloudy"
            3 -> "Overcast"
            45, 48 -> "Fog"
            51, 53, 55, 56, 57 -> "Drizzle"
            61, 63, 65, 66, 67 -> "Rain"
            71, 73, 75, 77 -> "Snow"
            80, 81, 82 -> "Showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Weather update"
        }
}

data class KidsCuratedSite(
    val label: String,
    val domain: String,
    val url: String,
    val description: String
)
