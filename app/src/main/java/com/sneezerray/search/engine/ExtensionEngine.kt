package com.sneezerray.search.engine

import com.sneezerray.search.data.local.ExtensionScriptEntity
import java.util.UUID

/**
 * Modular UserScript / ContentScript engine for GeckoView.
 *
 * GeckoView does not expose Chrome's `chrome.*` extension APIs or `.crx` runtime. Matching scripts
 * are injected into top-level HTML documents by the GeckoView navigation layer using
 * `WebRequest`/`WebResponse` rewriting, with `@match` and `@run-at` respected.
 */
class ExtensionEngine {

    @Volatile
    private var activeScripts: List<ExtensionScriptEntity> = emptyList()

    fun updateScripts(scripts: List<ExtensionScriptEntity>) {
        activeScripts = scripts
    }

    fun matchingScripts(url: String, stage: String): List<ExtensionScriptEntity> {
        if (url.isBlank() || url.startsWith("about:")) return emptyList()
        return activeScripts.filter { script ->
            script.enabled &&
                script.runAt.equals(stage, ignoreCase = true) &&
                matchesAnyPattern(url, script.matchPatterns)
        }
    }

    fun injectionTags(url: String, stage: String): String =
        matchingScripts(url, stage).joinToString("\n") { tagFor(it) }

    private fun tagFor(script: ExtensionScriptEntity): String {
        val safeCode = script.code.replace("</script", "<\\/script", ignoreCase = true)
        val wrapped = "(function(){try{\n$safeCode\n}catch(e){console.warn('SearchExtensionError',e);}})();"
        return "<script data-search-userscript=\"${script.id}\">$wrapped</script>"
    }

    fun matchesAnyPattern(url: String, patternsRaw: String): Boolean {
        val patterns = patternsRaw.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        if (patterns.isEmpty()) return false
        return patterns.any { pattern ->
            if (pattern == "<all_urls>" || pattern == "*") return@any true
            val regexStr = buildString {
                append("^")
                pattern.forEach { ch ->
                    when (ch) {
                        '*' -> append(".*")
                        '.', '?', '+', '(', ')', '[', ']', '{', '}', '^', '$', '|', '\\' -> {
                            append('\\').append(ch)
                        }
                        else -> append(ch)
                    }
                }
                append("$")
            }
            runCatching { Regex(regexStr, RegexOption.IGNORE_CASE).matches(url) }.getOrDefault(false)
        }
    }

    companion object {
        fun parseUserScriptOrRaw(rawSource: String): ExtensionScriptEntity {
            val lines = rawSource.lines()
            var name = "Custom Script"
            var version = "1.0"
            var description = "User-installed content script"
            var runAt = "document-end"
            val matches = mutableListOf<String>()

            var inMeta = false
            for (line in lines) {
                val t = line.trim()
                if (t.contains("==UserScript==")) {
                    inMeta = true
                    continue
                }
                if (t.contains("==/UserScript==")) {
                    break
                }
                if (inMeta && t.startsWith("//")) {
                    val body = t.removePrefix("//").trim()
                    when {
                        body.startsWith("@name") -> name = body.removePrefix("@name").trim().ifBlank { name }
                        body.startsWith("@version") -> version = body.removePrefix("@version").trim().ifBlank { version }
                        body.startsWith("@description") -> description = body.removePrefix("@description").trim().ifBlank { description }
                        body.startsWith("@run-at") -> runAt = body.removePrefix("@run-at").trim().ifBlank { runAt }
                        body.startsWith("@match") -> matches.add(body.removePrefix("@match").trim())
                    }
                }
            }

            return ExtensionScriptEntity(
                id = "ext_${UUID.randomUUID().toString().take(8)}",
                name = name,
                version = version,
                description = description,
                matchPatterns = if (matches.isEmpty()) "<all_urls>" else matches.joinToString(", "),
                runAt = if (runAt == "document-start") "document-start" else "document-end",
                code = rawSource,
                enabled = true,
                isBuiltIn = false
            )
        }

        fun defaultBuiltInScripts(): List<ExtensionScriptEntity> = listOf(
            ExtensionScriptEntity(
                id = "builtin_tracking_params",
                name = "URL Tracking Cleaner",
                version = "1.0.0",
                description = "Strips common utm_*, fbclid, and gclid tracking parameters from address links on page load.",
                matchPatterns = "<all_urls>",
                runAt = "document-start",
                code = """
                    try {
                      const u = new URL(window.location.href);
                      const kill = ['utm_source','utm_medium','utm_campaign','utm_term','utm_content','fbclid','gclid','mc_cid','mc_eid'];
                      let changed = false;
                      kill.forEach(p => { if (u.searchParams.has(p)) { u.searchParams.delete(p); changed = true; } });
                      if (changed && window.history && window.history.replaceState) {
                        window.history.replaceState({}, document.title, u.toString());
                      }
                    } catch(_) {}
                """.trimIndent(),
                enabled = true,
                isBuiltIn = true
            ),
            ExtensionScriptEntity(
                id = "builtin_copy_unlock",
                name = "Text Selection Unlocker",
                version = "1.0.0",
                description = "Restores text selection and copy functionality on websites that disable user-select CSS.",
                matchPatterns = "<all_urls>",
                runAt = "document-end",
                code = """
                    const style = document.createElement('style');
                    style.textContent = '* { -webkit-user-select: text !important; user-select: text !important; }';
                    (document.head || document.documentElement).appendChild(style);
                """.trimIndent(),
                enabled = false,
                isBuiltIn = true
            ),
            ExtensionScriptEntity(
                id = "builtin_cookie_minimizer",
                name = "Overlay Clutter Reducer",
                version = "1.0.0",
                description = "Hides common intrusive fixed cookie/newsletter overlay containers without breaking site scroll.",
                matchPatterns = "<all_urls>",
                runAt = "document-end",
                code = """
                    const s = document.createElement('style');
                    s.textContent = '[id*="onetrust-banner"],[class*="cookie-banner"],[id*="cookie-notice"]{display:none !important;} body{overflow:auto !important;}';
                    (document.head || document.documentElement).appendChild(s);
                """.trimIndent(),
                enabled = false,
                isBuiltIn = true
            ),
            ExtensionScriptEntity(
                id = "builtin_dark_dimmer",
                name = "Late-Night Page Dimmer",
                version = "1.0.0",
                description = "Applies a gentle 12% contrast-safe warm dim overlay for bright websites at night.",
                matchPatterns = "<all_urls>",
                runAt = "document-end",
                code = """
                    if (!document.getElementById('search-night-dimmer')) {
                      const d = document.createElement('div');
                      d.id = 'search-night-dimmer';
                      d.style.cssText = 'position:fixed;inset:0;background:rgba(20,16,10,0.12);pointer-events:none;z-index:2147483647;';
                      document.documentElement.appendChild(d);
                    }
                """.trimIndent(),
                enabled = false,
                isBuiltIn = true
            )
        )
    }
}
