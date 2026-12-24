package com.sneezerray.search

import com.sneezerray.search.updates.ChecksumParser
import com.sneezerray.search.updates.GitHubReleaseRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UpdateVersionTest {

    @Test
    fun versionCodesMatchReleaseTags() {
        assertEquals(1, GitHubReleaseRepository.ReleaseVersion.versionCode("v1.0.0"))
        assertEquals(2, GitHubReleaseRepository.ReleaseVersion.versionCode("v1.0.1"))
        assertEquals(10_001, GitHubReleaseRepository.ReleaseVersion.versionCode("v1.1.0"))
        assertEquals(1_000_001, GitHubReleaseRepository.ReleaseVersion.versionCode("v2.0.0"))
    }

    @Test
    fun explicitVersionCodeOverridesTag() {
        assertEquals(57, GitHubReleaseRepository.ReleaseVersion.versionCode("v9.9.9", "Notes\nversionCode: 57\n"))
    }

    @Test(expected = IOException::class)
    fun invalidVersionTagIsRejected() {
        GitHubReleaseRepository.ReleaseVersion.versionCode("release-candidate")
    }

    @Test
    fun checksumParserAcceptsDigestsAndChecksumFiles() {
        val expected = "a".repeat(64)
        assertEquals(expected, ChecksumParser.from("sha256:$expected"))
        assertEquals(expected, ChecksumParser.from("$expected  search.apk"))
        assertNull(ChecksumParser.from("not-a-checksum"))
        assertFalse(
            GitHubReleaseRepository.ReleaseVersion.isNewerThanInstalled(BuildConfig.VERSION_CODE)
        )
        assertTrue(
            GitHubReleaseRepository.ReleaseVersion.isNewerThanInstalled(BuildConfig.VERSION_CODE + 1)
        )
    }
}
