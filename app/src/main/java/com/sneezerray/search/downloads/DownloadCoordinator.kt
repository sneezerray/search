package com.sneezerray.search.downloads

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.sneezerray.search.MainActivity
import com.sneezerray.search.R
import com.sneezerray.search.data.local.DownloadDao
import com.sneezerray.search.data.local.DownloadRecordEntity
import com.sneezerray.search.data.model.PendingDownloadPrompt
import com.sneezerray.search.engine.UrlUtils
import com.sneezerray.search.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InterruptedIOException
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToLong

/**
 * Custom resumable OkHttp download engine with Range/ETag validation,
 * progress/speed/ETA tracking, and local file-provider sharing.
 */
class DownloadCoordinator(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val downloadDao: DownloadDao
) {
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val pausedIds = ConcurrentHashMap.newKeySet<String>()
    private val cancelledIds = ConcurrentHashMap.newKeySet<String>()
    private val scope = CoroutineScope(Dispatchers.IO)

    fun ensureNotificationChannel() = NotificationHelper.ensureChannels(context)

    suspend fun enqueueDownload(prompt: PendingDownloadPrompt, isIncognito: Boolean): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeUrl = prompt.url
                require(safeUrl.startsWith("https://") || safeUrl.startsWith("http://")) {
                    "Unsupported download URL scheme"
                }
                val safeName = UrlUtils.sanitizeFileName(safeUrl, prompt.contentDisposition, prompt.mimeType)
                val id = UUID.randomUUID().toString()
                downloadDao.upsert(
                    DownloadRecordEntity(
                        id = id,
                        systemDownloadId = id.hashCode().toLong(),
                        fileName = safeName,
                        url = safeUrl,
                        mimeType = prompt.mimeType ?: "application/octet-stream",
                        totalBytes = prompt.contentLength,
                        status = "PENDING",
                        createdAt = System.currentTimeMillis(),
                        bytesDownloaded = 0L
                    )
                )
                startTransfer(id, prompt.userAgent)
                id
            }
        }

    suspend fun pauseDownload(id: String) = withContext(Dispatchers.IO) {
        pausedIds.add(id)
        activeCalls.remove(id)?.cancel()
        downloadDao.getById(id)?.takeIf { it.status == "RUNNING" || it.status == "PENDING" }?.let {
            downloadDao.updateStatus(it.id, "PAUSED")
        }
        cancelProgressNotification(id.hashCode())
    }

    suspend fun resumeDownload(id: String) = withContext(Dispatchers.IO) {
        val record = downloadDao.getById(id) ?: return@withContext
        if (record.status == "COMPLETED") return@withContext
        pausedIds.remove(id)
        cancelledIds.remove(id)
        startTransfer(id, DEFAULT_USER_AGENT)
    }

    suspend fun cancelDownload(id: String) = withContext(Dispatchers.IO) {
        cancelledIds.add(id)
        activeCalls.remove(id)?.cancel()
        val record = downloadDao.getById(id) ?: return@withContext
        partFile(record).delete()
        downloadDao.updateStatus(id, "CANCELLED", null)
        cancelProgressNotification(id.hashCode())
    }

    suspend fun retryDownload(id: String) = withContext(Dispatchers.IO) {
        val record = downloadDao.getById(id) ?: return@withContext
        partFile(record).delete()
        downloadDao.updateTransferState(
            id = id,
            status = "PENDING",
            bytesDownloaded = 0L,
            totalBytes = 0L,
            etag = null,
            acceptRanges = false,
            errorMessage = null,
            speedBytesPerSec = 0L,
            etaSeconds = -1L,
            localUri = null
        )
        startTransfer(id, DEFAULT_USER_AGENT)
    }

    /** Reconciles interrupted transfers after a restart without losing partial data. */
    suspend fun refreshStatuses() = withContext(Dispatchers.IO) {
        val records = downloadDao.getDownloadsOnce()
        records.filter { it.status == "RUNNING" || it.status == "PENDING" }.forEach { record ->
            val part = partFile(record)
            val validBytes = if (part.exists()) part.length().coerceAtMost(record.bytesDownloaded) else 0L
            downloadDao.updateTransferState(
                id = record.id,
                status = "PAUSED",
                bytesDownloaded = validBytes,
                totalBytes = record.totalBytes,
                etag = record.etag,
                acceptRanges = record.acceptRanges,
                errorMessage = "Interrupted — tap Resume to continue",
                speedBytesPerSec = 0L,
                etaSeconds = -1L,
                localUri = record.localUri
            )
        }
    }

    private fun startTransfer(id: String, userAgent: String) {
        scope.launch {
            val record = downloadDao.getById(id) ?: return@launch
            val finalFile = finalFile(record)
            val part = partFile(record)
            var resumeFrom = if (part.exists()) part.length() else 0L
            if (resumeFrom > 0 && resumeFrom != record.bytesDownloaded) {
                resumeFrom = 0L
                part.delete()
            }

            val builder = Request.Builder()
                .url(record.url)
                .header("User-Agent", userAgent.ifBlank { DEFAULT_USER_AGENT })
            if (resumeFrom > 0L) {
                builder.header("Range", "bytes=$resumeFrom-")
                if (!record.etag.isNullOrBlank()) builder.header("If-Range", record.etag)
            }

            val call = httpClient.newCall(builder.build())
            activeCalls[id] = call
            var status = "FAILED"
            var errorMessage: String? = null
            var bytes = resumeFrom
            var total = record.totalBytes
            var etag = record.etag
            var acceptRanges = record.acceptRanges
            var speed = 0L
            var eta = -1L

            try {
                call.execute().use { response ->
                    if (response.code == 412 || response.code == 416) {
                        part.delete()
                        resumeFrom = 0L
                        bytes = 0L
                        throw IOException("Server rejected resume; restarting from the beginning")
                    }
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    val isPartial = response.code == 206
                    val contentRange = response.header("Content-Range")
                    val rangeStart = contentRange?.substringAfter("bytes ")?.substringBefore('-')
                        ?.toLongOrNull()
                    if (isPartial && rangeStart != resumeFrom) {
                        part.delete()
                        resumeFrom = 0L
                        bytes = 0L
                    } else if (!isPartial && resumeFrom > 0L) {
                        part.delete()
                        resumeFrom = 0L
                        bytes = 0L
                    }

                    etag = response.header("ETag") ?: etag
                    acceptRanges = response.header("Accept-Ranges")?.equals("bytes", true) ?: acceptRanges
                    val contentLength = response.body?.contentLength() ?: -1L
                    total = if (contentLength > 0L) resumeFrom + contentLength else record.totalBytes

                    downloadDao.updateTransferState(
                        id = id,
                        status = "RUNNING",
                        bytesDownloaded = bytes,
                        totalBytes = total,
                        etag = etag,
                        acceptRanges = acceptRanges,
                        errorMessage = null,
                        speedBytesPerSec = 0L,
                        etaSeconds = -1L,
                        localUri = null
                    )

                    val body = response.body ?: throw IOException("Empty response body")
                    val append = isPartial && resumeFrom > 0L
                    FileOutputStream(part, append).use { out ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(32 * 1024)
                            var lastReport = System.currentTimeMillis()
                            var windowBytes = 0L
                            while (true) {
                                if (pausedIds.contains(id)) throw PausedTransfer()
                                if (cancelledIds.contains(id)) throw CancelledTransfer()
                                val read = input.read(buffer)
                                if (read == -1) break
                                out.write(buffer, 0, read)
                                bytes += read
                                windowBytes += read
                                val now = System.currentTimeMillis()
                                val elapsed = now - lastReport
                                if (elapsed >= 400L) {
                                    speed = (windowBytes * 1000.0 / elapsed).roundToLong()
                                    val remaining = if (total > 0L && speed > 0L) {
                                        ((total - bytes).toDouble() / speed).roundToLong()
                                    } else -1L
                                    eta = remaining
                                    windowBytes = 0L
                                    lastReport = now
                                    downloadDao.updateTransferState(
                                        id = id,
                                        status = "RUNNING",
                                        bytesDownloaded = bytes,
                                        totalBytes = total,
                                        etag = etag,
                                        acceptRanges = acceptRanges,
                                        errorMessage = null,
                                        speedBytesPerSec = speed,
                                        etaSeconds = eta,
                                        localUri = null
                                    )
                                    postProgressNotification(record, bytes, total)
                                }
                            }
                            out.flush()
                        }
                    }

                    if (total > 0L && bytes < total) {
                        throw IOException("Download ended early (${bytes} of ${total} bytes)")
                    }
                    if (!part.renameTo(finalFile)) {
                        if (finalFile.exists() && finalFile.delete() && part.renameTo(finalFile)) {
                            // Replaced stale output.
                        } else {
                            throw IOException("Could not move finished file to Downloads")
                        }
                    }
                    status = "COMPLETED"
                }
            } catch (e: PausedTransfer) {
                status = "PAUSED"
                errorMessage = "Paused"
            } catch (e: CancelledTransfer) {
                status = "CANCELLED"
                part.delete()
            } catch (e: InterruptedIOException) {
                status = if (pausedIds.contains(id)) "PAUSED" else "FAILED"
                errorMessage = if (status == "PAUSED") "Paused" else (e.message ?: "Interrupted")
            } catch (e: IOException) {
                status = if (pausedIds.contains(id)) "PAUSED" else "FAILED"
                errorMessage = if (status == "PAUSED") "Paused" else (e.message ?: "Network error")
            } finally {
                activeCalls.remove(id)
                cancelProgressNotification(id.hashCode())
                val localUri = if (status == "COMPLETED") finalFile.absolutePath else null
                downloadDao.updateTransferState(
                    id = id,
                    status = status,
                    bytesDownloaded = bytes,
                    totalBytes = if (total > 0L) total else bytes,
                    etag = etag,
                    acceptRanges = acceptRanges,
                    errorMessage = errorMessage,
                    speedBytesPerSec = 0L,
                    etaSeconds = -1L,
                    localUri = localUri
                )
                if (status == "COMPLETED") {
                    postCompletionNotification(record, finalFile)
                }
            }
        }
    }

    private fun downloadDir(): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun partFile(record: DownloadRecordEntity): File =
        File(downloadDir(), "${record.id}.part")

    private fun finalFile(record: DownloadRecordEntity): File =
        File(downloadDir(), record.fileName)

    fun openDownloadedFile(record: DownloadRecordEntity): Boolean {
        val target = resolveContentUri(record) ?: return false
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(target, record.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareDownloadedFile(record: DownloadRecordEntity): Boolean {
        val target = resolveContentUri(record) ?: return false
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = record.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, target)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share ${record.fileName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun resolveContentUri(record: DownloadRecordEntity): Uri? {
        val file = File(downloadDir(), record.fileName)
        if (file.exists()) {
            return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val rawLocal = record.localUri ?: return null
        val parsed = Uri.parse(rawLocal)
        if (parsed.scheme == "content") return parsed
        if (parsed.scheme == "file" && parsed.path != null) {
            val legacy = File(parsed.path!!)
            if (legacy.exists()) {
                return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", legacy)
            }
        }
        return null
    }

    private fun postProgressNotification(record: DownloadRecordEntity, bytes: Long, total: Long) {
        if (!NotificationHelper.hasNotificationPermission(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Downloading ${record.fileName}")
            .setContentText("${formatBytes(bytes)} / ${formatBytes(total)}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(if (total > 0) total.toInt() else 0, bytes.toInt(), total <= 0)
            .build()
        notificationManager().notify(record.id.hashCode(), notification)
    }

    private fun postCompletionNotification(record: DownloadRecordEntity, file: File) {
        if (!NotificationHelper.hasNotificationPermission(context)) return
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
        val openIntent = if (uri != null) {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, record.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
        val pending = PendingIntent.getActivity(
            context,
            record.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Download complete")
            .setContentText(record.fileName)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        notificationManager().notify(record.id.hashCode() + 1_000_000, notification)
    }

    private fun cancelProgressNotification(notificationId: Int) {
        notificationManager().cancel(notificationId)
    }

    private fun notificationManager(): NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun buildPrompt(
        url: String,
        userAgent: String,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long
    ): PendingDownloadPrompt {
        val safeName = UrlUtils.sanitizeFileName(url, contentDisposition, mimeType)
        val risky = UrlUtils.isPotentiallyRiskyDownload(safeName, mimeType)
        return PendingDownloadPrompt(
            url = url,
            fileName = safeName,
            mimeType = mimeType,
            contentLength = contentLength,
            userAgent = userAgent,
            contentDisposition = contentDisposition,
            isPotentiallyRisky = risky
        )
    }

    private fun formatBytes(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return String.format(Locale.US, if (mb >= 1.0) "%.1f MB" else "%.0f KB", if (mb >= 1.0) mb else kb)
    }

    private class PausedTransfer : Exception()
    private class CancelledTransfer : Exception()

    companion object {
        const val CHANNEL_ID = "search_downloads"
        private const val DEFAULT_USER_AGENT = "SearchBrowser/2.0 (+https://github.com/sneezerray/search)"
    }
}
