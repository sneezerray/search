package com.sneezerray.search.updates

import android.util.Log
import com.sneezerray.search.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class GitHubReleaseRepository(private val httpClient: OkHttpClient) {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    suspend fun fetchLatestRelease(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val dto = json.decodeFromString<GitHubReleaseDto>(fetchText(LATEST_RELEASE_URL))

            require(!dto.draft && !dto.prerelease) {
                "The latest GitHub release is not a stable release"
            }
            require(dto.tagName.isNotBlank()) { "The GitHub release has no version tag" }

            val apkAsset = dto.assets.firstOrNull { asset ->
                asset.name.equals(APK_ASSET_NAME, ignoreCase = true) &&
                    asset.state.equals("uploaded", ignoreCase = true) &&
                    asset.browserDownloadUrl.startsWith("https://")
            } ?: throw IOException("The release does not contain $APK_ASSET_NAME")

            require(apkAsset.size > 0L) { "The APK asset is empty" }

            val versionName = dto.tagName.removePrefix("v").removePrefix("V").ifBlank { dto.tagName }
            ReleaseInfo(
                tag = dto.tagName,
                versionName = versionName,
                versionCode = ReleaseVersion.versionCode(dto.tagName, dto.body),
                releaseNotes = dto.body?.takeIf { it.isNotBlank() } ?: "No release notes were provided.",
                apkUrl = apkAsset.browserDownloadUrl,
                sha256 = resolveSha256(dto, apkAsset),
                assetSize = apkAsset.size,
                releaseUrl = dto.htmlUrl ?: RELEASES_PAGE_URL
            )
        }
    }

    private fun fetchText(url: String): String {
        val request = requestBuilder(url).build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("GitHub returned HTTP ${response.code} for $url")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun resolveSha256(release: GitHubReleaseDto, apkAsset: GitHubAssetDto): String {
        val assetDigest = apkAsset.digest
            ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
            ?.let { ChecksumParser.from(it.substringAfter(':')) }
        if (assetDigest != null) return assetDigest

        val checksumNames = setOf("search.apk.sha256", "search.apk.sha256.txt", "checksums.txt")
        release.assets
            .filter { asset ->
                asset.name in checksumNames &&
                    asset.state.equals("uploaded", ignoreCase = true) &&
                    asset.browserDownloadUrl.startsWith("https://")
            }
            .forEach { checksumAsset ->
                runCatching { fetchText(checksumAsset.browserDownloadUrl) }
                    .onFailure { Log.w(TAG, "Could not read checksum asset ${checksumAsset.name}", it) }
                    .getOrNull()
                    ?.let { ChecksumParser.from(it) }
                    ?.let { return it }
            }

        throw IOException("The release has no SHA-256 checksum for $APK_ASSET_NAME")
    }

    private fun requestBuilder(url: String): Request.Builder = Request.Builder()
        .url(url)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", USER_AGENT)
        .header("X-GitHub-Api-Version", "2022-11-28")

    object ReleaseVersion {
        private const val BASELINE_VERSION_CODE = 1
        private const val MAX_PART = 10_000
        private val SEMVER = Regex("""^v?(\d+)\.(\d+)\.(\d+)(?:[-+][0-9A-Za-z.-]+)?$""")
        private val EXPLICIT_VERSION_CODE = Regex("""(?i)versionCode\s*[:=]\s*(\d+)""")

        fun parse(version: String): Triple<Int, Int, Int> {
            val match = SEMVER.matchEntire(version.trim())
                ?: throw IOException("Unsupported release version: $version")
            val major = match.groupValues[1].toIntOrNull() ?: throw IOException("Invalid major version in $version")
            val minor = match.groupValues[2].toIntOrNull() ?: throw IOException("Invalid minor version in $version")
            val patch = match.groupValues[3].toIntOrNull() ?: throw IOException("Invalid patch version in $version")
            require(major >= 1 && minor in 0 until MAX_PART && patch in 0 until MAX_PART) {
                "Release version $version is outside the supported version range"
            }
            return Triple(major, minor, patch)
        }

        fun versionCode(tag: String, releaseBody: String? = null): Int {
            EXPLICIT_VERSION_CODE.find(releaseBody.orEmpty())?.groupValues?.get(1)?.toIntOrNull()?.let { explicit ->
                require(explicit > BuildConfig.VERSION_CODE || explicit > 0) { "Invalid versionCode in release notes" }
                return explicit
            }
            val (major, minor, patch) = parse(tag)
            return BASELINE_VERSION_CODE + (major - 1) * 1_000_000 + minor * MAX_PART + patch
        }

        fun isNewerThanInstalled(versionCode: Int): Boolean = versionCode > BuildConfig.VERSION_CODE
    }

    companion object {
        private const val TAG = "GitHubReleaseRepo"
        private const val APK_ASSET_NAME = "search.apk"
        private const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/sneezerray/search/releases/latest"
        private const val RELEASES_PAGE_URL = "https://github.com/sneezerray/search/releases"
        private val USER_AGENT = "SearchBrowser/${BuildConfig.VERSION_NAME}"
    }
}
