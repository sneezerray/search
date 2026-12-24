package com.sneezerray.search.updates

import android.content.Intent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.File
import java.util.Locale

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("html_url") val htmlUrl: String? = null,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    @SerialName("content_type") val contentType: String? = null,
    val state: String = "uploaded",
    val size: Long = 0L,
    val digest: String? = null,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

data class ReleaseInfo(
    val tag: String,
    val versionName: String,
    val versionCode: Int,
    val releaseNotes: String,
    val apkUrl: String,
    val sha256: String,
    val assetSize: Long,
    val releaseUrl: String
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState

    data class Checking(val manual: Boolean = false) : UpdateUiState

    data class Available(val release: ReleaseInfo) : UpdateUiState

    data class Downloading(
        val release: ReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState

    data class Verifying(val release: ReleaseInfo) : UpdateUiState

    data class InstallPermissionRequired(
        val release: ReleaseInfo,
        val apk: File
    ) : UpdateUiState

    data object Installing : UpdateUiState

    data class Error(
        val message: String,
        val release: ReleaseInfo? = null
    ) : UpdateUiState
}

sealed interface UpdateEvent {
    data class Install(val intent: Intent) : UpdateEvent
    data class OpenInstallSettings(val intent: Intent) : UpdateEvent
}

internal fun ByteArray.toHex(): String {
    val builder = StringBuilder(size * 2)
    for (byte in this) {
        val value = byte.toInt() and 0xFF
        builder.append(Character.forDigit(value ushr 4, 16))
        builder.append(Character.forDigit(value and 0x0F, 16))
    }
    return builder.toString()
}

internal object ChecksumParser {
    private const val HEX_LENGTH = 64
    private val HEX_PATTERN = Regex("[0-9a-fA-F]{$HEX_LENGTH}")

    fun from(value: String?): String? {
        if (value.isNullOrBlank()) return null
        val normalized = value.trim()
        if (normalized.length == HEX_LENGTH && normalized.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) {
            return normalized.lowercase(Locale.ROOT)
        }
        return HEX_PATTERN.find(normalized)?.value?.lowercase(Locale.ROOT)
    }
}
