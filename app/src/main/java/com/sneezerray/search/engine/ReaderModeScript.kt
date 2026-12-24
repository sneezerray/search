package com.sneezerray.search.engine

import com.sneezerray.search.data.model.ReaderArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Reader-mode article extraction for GeckoView.
 *
 * Fetches the page HTML directly and extracts readable paragraphs without injecting JavaScript
 * into the live GeckoSession. This keeps reader mode independent of engine JS evaluation APIs.
 */
object ReaderModeScript {

    private val client = OkHttpClient.Builder()
        .callTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val titleRegex = Regex("""<title[^>]*>([\s\S]*?)</title>""", RegexOption.IGNORE_CASE)
    private val h1Regex = Regex("""<h1[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
    private val authorRegex = Regex(
        """<meta[^>]+(?:name|property)=["'](?:author|article:author)["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val siteNameRegex = Regex(
        """<meta[^>]+property=["']og:site_name["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val scriptStyleRegex = Regex(
        """<(script|style|noscript|svg|nav|header|footer|aside)\b[^>]*>[\s\S]*?</\1>""",
        RegexOption.IGNORE_CASE
    )
    private val paragraphRegex = Regex(
        """<(p|h2|h3|blockquote|li)\b[^>]*>([\s\S]*?)</\1>""",
        RegexOption.IGNORE_CASE
    )
    private val tagRegex = Regex("""<[^>]+>""")

    suspend fun extractArticle(url: String, fallbackTitle: String = "Article"): ReaderArticle? =
        withContext(Dispatchers.IO) {
            if (!url.startsWith("http://") && !url.startsWith("https://")) return@withContext null
            val html = runCatching {
                client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body ?: return@use null
                    val contentType = body.contentType()?.toString().orEmpty()
                    if (!contentType.contains("text/html", ignoreFirst = true)) return@use null
                    body.string()
                }
            }.getOrNull() ?: return@withContext null

            val title = decode(h1Regex.find(html)?.groupValues?.get(1).orEmpty())
                .ifBlank { decode(titleRegex.find(html)?.groupValues?.get(1).orEmpty()) }
                .ifBlank { fallbackTitle }
            val byline = decode(authorRegex.find(html)?.groupValues?.get(1).orEmpty())
            val siteName = decode(siteNameRegex.find(html)?.groupValues?.get(1).orEmpty())
                .ifBlank { UrlUtils.extractHost(url) }
            val clean = scriptStyleRegex.replace(html, " ")
            val seen = HashSet<String>()
            val paragraphs = paragraphRegex.findAll(clean)
                .map { match -> decode(tagRegex.replace(match.groupValues[2], " ")) }
                .map { it.replace(Regex("""\s+"""), " ").trim() }
                .filter { it.length >= 35 && seen.add(it) }
                .take(120)
                .toList()
            if (paragraphs.isEmpty()) null else ReaderArticle(
                title = title,
                byline = byline,
                siteName = siteName,
                paragraphs = paragraphs
            )
        }

    private fun decode(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
        .trim()
}
