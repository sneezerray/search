package com.sneezerray.search.data.discover

import android.util.Xml
import com.sneezerray.search.data.model.DiscoverArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.UUID

class DiscoverRepository(private val httpClient: OkHttpClient) {

    private val feedSources = listOf(
        "Google News" to "https://news.google.com/rss?hl=en-US&gl=US&ceid=US:en",
        "Wikimedia" to "https://techblog.wikimedia.org/feed/",
        "Android Developers" to "https://feeds.feedburner.com/blogspot/hsDu"
    )

    suspend fun fetchFeed(): Result<List<DiscoverArticle>> = withContext(Dispatchers.IO) {
        runCatching {
            val collected = mutableListOf<DiscoverArticle>()
            for ((sourceName, feedUrl) in feedSources) {
                val xmlBody = fetchXml(feedUrl) ?: continue
                collected.addAll(parseRssOrAtom(xmlBody, sourceName).take(5))
                if (collected.size >= 12) break
            }
            collected
        }
    }

    private fun fetchXml(url: String): String? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SearchBrowser/1.0 (+https://sneezerray.com)")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        }.getOrNull()
    }

    private fun parseRssOrAtom(xml: String, fallbackSource: String): List<DiscoverArticle> {
        val articles = mutableListOf<DiscoverArticle>()
        runCatching {
            val parser = Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(StringReader(xml))
            }
            var eventType = parser.eventType
            var insideItem = false
            var title = ""
            var link = ""
            var description = ""
            var pubDate = ""
            var source = fallbackSource

            while (eventType != XmlPullParser.END_DOCUMENT) {
                val tag = parser.name?.lowercase().orEmpty()
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (tag == "item" || tag == "entry") {
                            insideItem = true
                            title = ""
                            link = ""
                            description = ""
                            pubDate = ""
                            source = fallbackSource
                        } else if (insideItem) {
                            when (tag) {
                                "title" -> title = parser.nextText().trim()
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    link = if (!href.isNullOrBlank()) href else parser.nextText().trim()
                                }
                                "description", "summary" -> description = stripHtml(parser.nextText())
                                "pubdate", "updated", "published" -> pubDate = parser.nextText().trim().take(16)
                                "source" -> source = parser.nextText().trim().ifBlank { fallbackSource }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if ((tag == "item" || tag == "entry") && insideItem) {
                            insideItem = false
                            if (title.isNotBlank() && (link.startsWith("https://") || link.startsWith("http://"))) {
                                articles.add(
                                    DiscoverArticle(
                                        id = UUID.randomUUID().toString(),
                                        title = title,
                                        source = source,
                                        url = link,
                                        summary = description.take(150),
                                        publishedAt = pubDate
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        }
        return articles
    }

    private fun stripHtml(raw: String): String {
        return raw.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
