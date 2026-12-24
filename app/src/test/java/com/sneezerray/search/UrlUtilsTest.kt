package com.sneezerray.search

import com.sneezerray.search.data.model.SearchEngine
import com.sneezerray.search.engine.UrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlUtilsTest {

    @Test
    fun domainInputUpgradesToHttpsWhenEnabled() {
        val (url, isSearch) = UrlUtils.resolveInputToUrl("example.com", SearchEngine.GOOGLE, true)
        assertEquals("https://example.com", url)
        assertFalse(isSearch)
    }

    @Test
    fun multiWordQueryRoutesToSearchEngine() {
        val (url, isSearch) = UrlUtils.resolveInputToUrl("pixel android browser", SearchEngine.GOOGLE, true)
        assertTrue(url.startsWith("https://www.google.com/search?q="))
        assertTrue(isSearch)
    }

    @Test
    fun riskyDownloadExtensionsAreFlagged() {
        assertTrue(UrlUtils.isPotentiallyRiskyDownload("installer.apk", "application/vnd.android.package-archive"))
        assertFalse(UrlUtils.isPotentiallyRiskyDownload("report.pdf", "application/pdf"))
    }
}
