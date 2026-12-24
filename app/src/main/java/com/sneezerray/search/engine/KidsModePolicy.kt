package com.sneezerray.search.engine

import com.sneezerray.search.data.model.KidsCuratedSite
import com.sneezerray.search.data.preferences.KidsDefaultSites

/**
 * Allowlist-only navigation policy for Kids Mode (ages 9-12).
 * There is no denylist fallback: any host not explicitly approved by a parent is blocked.
 */
object KidsModePolicy {

    val CURATED_SITES: List<KidsCuratedSite> = listOf(
        KidsCuratedSite(
            label = "PBS Kids",
            domain = KidsDefaultSites.PBS_KIDS,
            url = "https://pbskids.org/",
            description = "Games and videos from PBS"
        ),
        KidsCuratedSite(
            label = "YouTube Kids",
            domain = KidsDefaultSites.YOUTUBE_KIDS,
            url = "https://www.youtubekids.com/",
            description = "Kid-focused video app"
        ),
        KidsCuratedSite(
            label = "Khan Academy Kids",
            domain = KidsDefaultSites.KHAN_ACADEMY_KIDS,
            url = "https://learn.khanacademy.org/khan-academy-kids/",
            description = "Early learning activities"
        ),
        KidsCuratedSite(
            label = "Scratch",
            domain = KidsDefaultSites.SCRATCH,
            url = "https://scratch.mit.edu/",
            description = "Create interactive stories and games"
        )
    )

    fun normalizedHost(url: String): String? {
        val candidate = if (url.contains("://")) url else "https://$url"
        val host = runCatching { java.net.URI(candidate).host }.getOrNull()
            ?: return null
        return host.lowercase().removePrefix("www.").trimEnd('.').takeIf { it.isNotBlank() }
    }

    fun isAllowed(url: String, allowlist: Set<String>): Boolean {
        if (!url.startsWith("https://", ignoreCase = true)) return false
        val host = normalizedHost(url) ?: return false
        val approved = allowlist.map { it.lowercase().removePrefix("www.").trim('.') }
            .filter { it.isNotBlank() }
        return approved.any { domain -> host == domain || host.endsWith(".$domain") }
    }

    fun blockedReason(url: String): String {
        return if (!url.startsWith("https://", ignoreCase = true)) {
            "Kids Mode only allows approved HTTPS websites."
        } else {
            "This site is not on your parent-approved allowlist."
        }
    }
}
