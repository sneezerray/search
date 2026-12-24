package com.sneezerray.search.engine

import android.webkit.WebView
import com.sneezerray.search.data.model.ReaderArticle
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object ReaderModeScript {

    @Serializable
    private data class RawReaderJson(
        val title: String = "",
        val byline: String = "",
        val siteName: String = "",
        val paragraphs: List<String> = emptyList()
    )

    private val json = Json { ignoreUnknownKeys = true }

    private val extractionScript = """
        (function() {
            const title = (document.querySelector('h1')?.innerText || document.title || '').trim();
            const byline = (
                document.querySelector('[rel="author"], .author, .byline, meta[name="author"]')?.innerText ||
                document.querySelector('meta[name="author"]')?.getAttribute('content') || ''
            ).trim();
            const siteName = (
                document.querySelector('meta[property="og:site_name"]')?.getAttribute('content') ||
                window.location.hostname
            ).trim();
            const root = document.querySelector('article, main, [role="main"]') || document.body;
            const nodes = root ? root.querySelectorAll('p, h2, h3, blockquote, li') : [];
            const paragraphs = [];
            const seen = new Set();
            nodes.forEach(node => {
                if (node.closest('nav, header, footer, aside, [role="navigation"]')) return;
                const text = (node.innerText || '').replace(/\s+/g, ' ').trim();
                if (text.length >= 35 && !seen.has(text)) {
                    seen.add(text);
                    paragraphs.push(text);
                }
            });
            return JSON.stringify({
                title: title,
                byline: byline,
                siteName: siteName,
                paragraphs: paragraphs.slice(0, 120)
            });
        })();
    """.trimIndent()

    fun extractArticle(webView: WebView, onResult: (ReaderArticle?) -> Unit) {
        webView.evaluateJavascript(extractionScript) { raw ->
            if (raw.isNullOrBlank() || raw == "null") {
                onResult(null)
                return@evaluateJavascript
            }
            val parsed = runCatching {
                val unquoted = json.decodeFromString<String>(raw)
                val data = json.decodeFromString<RawReaderJson>(unquoted)
                if (data.paragraphs.isEmpty()) null else ReaderArticle(
                    title = data.title.ifBlank { webView.title ?: "Article" },
                    byline = data.byline,
                    siteName = data.siteName,
                    paragraphs = data.paragraphs
                )
            }.getOrNull()
            onResult(parsed)
        }
    }
}
