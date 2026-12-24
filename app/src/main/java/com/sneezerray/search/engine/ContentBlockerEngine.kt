package com.sneezerray.search.engine

import android.content.Context
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class BlockCategory {
    AD,
    TRACKER,
    CUSTOM
}

data class BlockCheckResult(
    val shouldBlock: Boolean,
    val category: BlockCategory? = null,
    val matchedDomain: String? = null
)

class ContentBlockerEngine(private val context: Context) {

    private val adDomains = ConcurrentHashMap.newKeySet<String>()
    private val trackerDomains = ConcurrentHashMap.newKeySet<String>()
    private val customDomains = ConcurrentHashMap.newKeySet<String>()
    private val allowlistedDomains = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    var adBlockingEnabled: Boolean = true

    @Volatile
    var trackerBlockingEnabled: Boolean = true

    @Volatile
    private var loadedBuiltIns = false

    fun ensureLoaded() {
        if (loadedBuiltIns) return
        synchronized(this) {
            if (loadedBuiltIns) return
            loadAssetHosts("blocklists/ads_hosts.txt", adDomains)
            loadAssetHosts("blocklists/trackers_hosts.txt", trackerDomains)
            loadedBuiltIns = true
        }
    }

    private fun loadAssetHosts(assetPath: String, targetSet: MutableSet<String>) {
        runCatching {
            context.assets.open(assetPath).bufferedReader().useLines { lines ->
                lines.forEach { raw ->
                    val line = raw.trim().lowercase(Locale.ROOT)
                    if (line.isNotEmpty() && !line.startsWith("#")) {
                        val cleaned = line
                            .removePrefix("0.0.0.0 ")
                            .removePrefix("127.0.0.1 ")
                            .removePrefix("||")
                            .substringBefore("^")
                            .trim()
                        if (cleaned.isNotEmpty() && cleaned.contains('.')) {
                            targetSet.add(cleaned)
                        }
                    }
                }
            }
        }
    }

    fun updateDynamicRules(customPatterns: List<String>, allowlist: List<String>) {
        customDomains.clear()
        customPatterns.forEach { pattern ->
            val normalized = pattern.trim().lowercase(Locale.ROOT).removePrefix("*.")
            if (normalized.isNotEmpty()) customDomains.add(normalized)
        }
        allowlistedDomains.clear()
        allowlist.forEach { domain ->
            val normalized = domain.trim().lowercase(Locale.ROOT).removePrefix("www.")
            if (normalized.isNotEmpty()) allowlistedDomains.add(normalized)
        }
    }

    fun isSiteAllowlisted(pageHost: String): Boolean {
        val host = pageHost.trim().lowercase(Locale.ROOT).removePrefix("www.")
        if (host.isEmpty()) return false
        return matchesSuffix(host, allowlistedDomains)
    }

    fun evaluateRequest(requestUrl: String, pageHost: String): BlockCheckResult {
        ensureLoaded()
        val requestHost = UrlUtils.extractHost(requestUrl)
        if (requestHost.isEmpty()) return BlockCheckResult(false)

        val normalizedPageHost = pageHost.lowercase(Locale.ROOT).removePrefix("www.")
        // Never break first-party page host or allowlisted sites
        if (normalizedPageHost.isNotEmpty()) {
            if (isSiteAllowlisted(normalizedPageHost)) {
                return BlockCheckResult(false)
            }
            if (requestHost == normalizedPageHost || requestHost.endsWith(".$normalizedPageHost")) {
                return BlockCheckResult(false)
            }
        }

        val customHit = findMatchedSuffix(requestHost, customDomains)
        if (customHit != null) {
            return BlockCheckResult(true, BlockCategory.CUSTOM, customHit)
        }

        if (adBlockingEnabled) {
            val adHit = findMatchedSuffix(requestHost, adDomains)
            if (adHit != null) {
                return BlockCheckResult(true, BlockCategory.AD, adHit)
            }
        }

        if (trackerBlockingEnabled) {
            val trackerHit = findMatchedSuffix(requestHost, trackerDomains)
            if (trackerHit != null) {
                return BlockCheckResult(true, BlockCategory.TRACKER, trackerHit)
            }
        }

        return BlockCheckResult(false)
    }

    private fun matchesSuffix(host: String, domainSet: Set<String>): Boolean {
        return findMatchedSuffix(host, domainSet) != null
    }

    private fun findMatchedSuffix(host: String, domainSet: Set<String>): String? {
        if (domainSet.isEmpty()) return null
        var current = host
        while (current.isNotEmpty()) {
            if (domainSet.contains(current)) return current
            val dotIndex = current.indexOf('.')
            if (dotIndex < 0) break
            current = current.substring(dotIndex + 1)
        }
        return null
    }

    fun getRuleCounts(): Triple<Int, Int, Int> {
        ensureLoaded()
        return Triple(adDomains.size, trackerDomains.size, customDomains.size)
    }
}
