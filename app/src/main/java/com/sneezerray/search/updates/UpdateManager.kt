package com.sneezerray.search.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.sneezerray.search.BuildConfig
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlin.coroutines.coroutineContext

class UpdateManager(
    private val context: Context,
    private val httpClient: OkHttpClient
) {
    private val updateDirectory = File(context.cacheDir, "updates").apply { mkdirs() }
    private val stagedApk = File(updateDirectory, "search-update.apk")
    private val temporaryApk = File(updateDirectory, "search-update.apk.part")

    suspend fun downloadVerifyAndStage(
        release: ReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            cleanup()
            onProgress(0L, release.assetSize)

            val request = Request.Builder()
                .url(release.apkUrl)
                .header("User-Agent", "SearchBrowser/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("APK download failed (HTTP ${response.code})")
                }
                val body = response.body ?: throw IOException("The download response was empty")
                val expectedTotal = body.contentLength().takeIf { it > 0L } ?: release.assetSize
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                var lastProgressEmit = 0L
                val buffer = ByteArray(64 * 1024)

                temporaryApk.outputStream().use { output ->
                    body.byteStream().use { input ->
                        while (true) {
                            if (!coroutineContext.isActive) throw CancellationException("Download cancelled")
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            if (downloaded - lastProgressEmit >= PROGRESS_STEP) {
                                onProgress(downloaded, expectedTotal)
                                lastProgressEmit = downloaded
                            }
                        }
                    }
                    output.flush()
                }

                if (downloaded == 0L) throw IOException("The downloaded APK is empty")
                if (expectedTotal > 0L && downloaded != expectedTotal) {
                    throw IOException("Download interrupted after $downloaded of $expectedTotal bytes")
                }

                val actualSha256 = digest.digest().toHex()
                if (!MessageDigest.isEqual(actualSha256.toByteArray(), release.sha256.toByteArray())) {
                    throw SecurityException("APK checksum mismatch. Installation was blocked.")
                }

                if (!isValidApk(temporaryApk, release.versionCode)) {
                    throw SecurityException("The downloaded file is not a valid Search APK.")
                }

                if (!temporaryApk.renameTo(stagedApk)) {
                    stagedApk.delete()
                    if (!temporaryApk.renameTo(stagedApk)) {
                        throw IOException("Could not stage the downloaded APK")
                    }
                }

                onProgress(downloaded, expectedTotal)
                stagedApk
            }
        }.onFailure { error ->
            cleanup()
            if (error is CancellationException) throw error
        }
    }

    fun canInstallPackages(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun buildInstallIntent(apk: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildInstallSettingsIntent(): Intent {
        return Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun deleteStagedApk() {
        cleanup()
    }

    private fun cleanup() {
        if (temporaryApk.exists()) temporaryApk.delete()
        if (stagedApk.exists()) stagedApk.delete()
    }

    @Suppress("DEPRECATION")
    private fun isValidApk(apk: File, expectedVersionCode: Int): Boolean {
        if (apk.length() < MIN_APK_BYTES || !hasZipHeader(apk)) return false

        val hasRequiredEntries = runCatching {
            ZipFile(apk).use { zip ->
                zip.getEntry("AndroidManifest.xml") != null &&
                    zip.entries().asSequence().any { entry ->
                        entry.name == "classes.dex" ||
                            (entry.name.startsWith("classes") && entry.name.endsWith(".dex"))
                    }
            }
        }.getOrDefault(false)
        if (!hasRequiredEntries) return false

        val archiveInfo = context.packageManager.getPackageArchiveInfo(
            apk.absolutePath,
            PackageManager.GET_SIGNING_CERTIFICATES
        ) ?: return false
        if (archiveInfo.packageName != context.packageName) return false
        if (PackageInfoCompat.getLongVersionCode(archiveInfo) != expectedVersionCode.toLong()) return false

        val installedInfo = runCatching {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
        }.getOrNull() ?: return false

        val archiveSignatures = signatureFingerprints(archiveInfo)
        val installedSignatures = signatureFingerprints(installedInfo)
        return archiveSignatures.isNotEmpty() &&
            installedSignatures.isNotEmpty() &&
            archiveSignatures.toSet() == installedSignatures.toSet()
    }

    private fun hasZipHeader(apk: File): Boolean = FileInputStream(apk).use { input ->
        val header = ByteArray(4)
        input.read(header) == 4 &&
            header[0] == 'P'.code.toByte() &&
            header[1] == 'K'.code.toByte() &&
            header[2] == 3.toByte() &&
            header[3] == 4.toByte()
    }

    @Suppress("DEPRECATION")
    private fun signatureFingerprints(info: PackageInfo): List<String> {
        val signatures: Array<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners ?: info.signatures
        } else {
            info.signatures
        }
        return signatures?.map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).toHex()
        }.orEmpty()
    }

    companion object {
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        private const val PROGRESS_STEP = 256L * 1024L
        private const val MIN_APK_BYTES = 1_024L
    }
}
