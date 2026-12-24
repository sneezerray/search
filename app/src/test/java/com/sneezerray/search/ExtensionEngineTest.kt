package com.sneezerray.search

import com.sneezerray.search.engine.ExtensionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionEngineTest {

    @Test
    fun parsesUserScriptMetadataHeaders() {
        val raw = """
            // ==UserScript==
            // @name Focus Reader
            // @version 1.2.0
            // @description Cleans page clutter
            // @match https://*.wikipedia.org/*
            // @run-at document-start
            // ==/UserScript==
            console.log('ok');
        """.trimIndent()

        val script = ExtensionEngine.parseUserScriptOrRaw(raw)
        assertEquals("Focus Reader", script.name)
        assertEquals("1.2.0", script.version)
        assertEquals("document-start", script.runAt)
        assertEquals("https://*.wikipedia.org/*", script.matchPatterns)
    }

    @Test
    fun matchesGlobPatternsCorrectly() {
        val engine = ExtensionEngine()
        assertTrue(engine.matchesAnyPattern("https://en.wikipedia.org/wiki/Kotlin", "https://*.wikipedia.org/*"))
        assertFalse(engine.matchesAnyPattern("https://example.com/", "https://*.wikipedia.org/*"))
    }
}
