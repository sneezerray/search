package com.sneezerray.search.data.discover

import android.util.Xml
import com.sneezerray.search.data.local.DiscoverCacheDao
import com.sneezerray.search.data.local.DiscoverCacheEntity
import com.sneezerray.search.data.model.DiscoverArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.Locale
import java.util.UUID

class DiscoverRepository(
    private val httpClient: OkHttpClient,
    private val cacheDao: DiscoverCacheDao
) {

    private val feedSources = listOf(
        "Google News" to "https://news.google.com/rss?hl=en-US&gl=US&ceid=US:en",
        "Wikimedia" to "https://techblog.wikimedia.org/feed/",
        "Android Developers" to "https://feeds.feedburner.com/blogspot/hsDu"
    )

    suspend fun fetchFeed(
        recentHistoryTitles: List<String> = emptyList(),
        personalizeLocally: Boolean = true
    ): Result<List<DiscoverArticle>> = withContext(Dispatchers.IO) {
        runCatching {
            val collected = mutableListOf<DiscoverArticle>()
            for ((sourceName, feedUrl) in feedSources) {
                val xmlBody = fetchXml(feedUrl) ?: continue
                collected.addAll(parseRssOrAtom(xmlBody, sourceName).take(6))
                if (collected.size >= 14) break
            }
            val ranked = if (personalizeLocally) {
                rankLocally(collected, recentHistoryTitles)
            } else {
                collected
            }
            val articles = ranked.take(12)
            cacheDao.upsertAll(articles.map { it.toEntity() })
            articles
        }.onFailure {
            // Keep cached headlines available offline when feeds are unreachable.
        }
    }

    suspend fun cachedArticles(): List<DiscoverArticle> =
        cacheDao.getArticlesOnce().map { it.toArticle() }

    private fun fetchXml(url: String): String? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SearchBrowser/2.0 (+https://github.com/sneezerray/search)")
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
            var imageUrl: String? = null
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
                            imageUrl = null
                            source = fallbackSource
                        } else if (insideItem) {
                            when (tag) {
                                "title" -> title = parser.nextText().trim()
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    link = if (!href.isNullOrBlank()) href else parser.nextText().trim()
                                }
                                "description", "summary", "content:encoded" -> {
                                    val raw = parser.nextText()
                                    if (imageUrl == null) imageUrl = extractImageUrl(raw)
                                    description = stripHtml(raw)
                                }
                                "enclosure", "media:content", "media:thumbnail" -> {
                                    val candidate = parser.getAttributeValue(null, "url")
                                    val type = parser.getAttributeValue(null, "type").orEmpty()
                                    if (candidate != null && (type.startsWith("image/") || tag == "media:thumbnail")) {
                                        imageUrl = candidate
                                    }
                                }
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
                                        summary = description.take(160),
                                        publishedAt = pubDate,
                                        imageUrl = imageUrl?.takeIf { it.startsWith("https://") }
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

    /** Local-only topic affinity from recent browsing history; nothing leaves the device. */
    private fun rankLocally(
        articles: List<DiscoverArticle>,
        recentHistoryTitles: List<String>
    ): List<DiscoverArticle> {
        val stopWords = setOf(
            "the", "and", "for", "with", "from", "that", "this", "news", "about",
            "into", "your", "you", "are", "was", "how", "what", "when", "where", "https"
        )
        val topics = recentHistoryTitles.asSequence()
            .flatMap { it.lowercase(Locale.US).split(Regex("[^a-z0-9]+")).asSequence() }
            .filter { it.length >= 4 && it !in stopWords }
            .toSet()
        if (topics.isEmpty()) return articles
        return articles.sortedByDescending { article ->
            val text = "${article.title} ${article.summary}".lowercase(Locale.US)
            topics.count { topic -> text.contains(topic) }
        }
    }

    private fun extractImageUrl(raw: String): String? {
        val match = Regex("""<img[^>]+src=["'](https://[^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(raw)
        return match?.groupValues?.getOrNull(1)
    }

    private fun stripHtml(raw: String): String {
        return raw.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun DiscoverArticle.toEntity() = DiscoverCacheEntity(
        id = id,
        title = title,
        source = source,
        url = url,
        summary = summary,
        publishedAt = publishedAt,
        imageUrl = imageUrl,
        cachedAt = System.currentTimeMillis()
    )

    private fun DiscoverCacheEntity.toArticle() = DiscoverArticle(
        id = id,
        title = title,
        source = source,
        url = url,
        summary = summary,
        publishedAt = publishedAt,
        imageUrl = imageUrl
    )
}
