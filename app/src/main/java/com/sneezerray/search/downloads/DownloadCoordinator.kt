package com.sneezerray.search.downloads

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.webkit.CookieManager
import androidx.core.content.FileProvider
import com.sneezerray.search.R
import com.sneezerray.search.data.local.DownloadDao
import com.sneezerray.search.data.local.DownloadRecordEntity
import com.sneezerray.search.data.model.PendingDownloadPrompt
import com.sneezerray.search.engine.UrlUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class DownloadCoordinator(
    private val context: Context,
    private val downloadDao: DownloadDao
) {

    fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.download_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.download_channel_description)
                setSound(
                    Uri.parse("android.resource://${context.packageName}/${R.raw.notification_chime}"),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            manager.createNotificationChannel(channel)
        }
    }

    suspend fun enqueueDownload(prompt: PendingDownloadPrompt, isIncognito: Boolean): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeUrl = prompt.url
                require(safeUrl.startsWith("https://") || safeUrl.startsWith("http://")) {
                    "Unsupported download URL scheme"
                }

                val safeName = prompt.fileName
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val request = DownloadManager.Request(Uri.parse(safeUrl)).apply {
                    setTitle(safeName)
                    setDescription("Downloading via Search 🔎")
                    if (!prompt.mimeType.isNullOrBlank()) {
                        setMimeType(prompt.mimeType)
                    }
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
                    addRequestHeader("User-Agent", prompt.userAgent)
                    if (!isIncognito) {
                        val cookies = CookieManager.getInstance().getCookie(safeUrl)
                        if (!cookies.isNullOrBlank()) {
                            addRequestHeader("Cookie", cookies)
                        }
                    }
                }

                val downloadId = dm.enqueue(request)
                downloadDao.upsert(
                    DownloadRecordEntity(
                        id = UUID.randomUUID().toString(),
                        systemDownloadId = downloadId,
                        fileName = safeName,
                        url = safeUrl,
                        mimeType = prompt.mimeType ?: "application/octet-stream",
                        totalBytes = prompt.contentLength,
                        status = "RUNNING"
                    )
                )
                downloadId
            }
        }

    suspend fun refreshStatuses() = withContext(Dispatchers.IO) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val records = downloadDao.getDownloadsOnce()
        records.filter { it.status == "RUNNING" || it.status == "PENDING" }.forEach { record ->
            val query = DownloadManager.Query().setFilterById(record.systemDownloadId)
            dm.query(query)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val uriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                    val bytesIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    val statusCode = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
                    val localUri = if (uriIdx >= 0) cursor.getString(uriIdx) else null
                    val totalBytes = if (bytesIdx >= 0) cursor.getLong(bytesIdx) else record.totalBytes

                    val statusLabel = when (statusCode) {
                        DownloadManager.STATUS_SUCCESSFUL -> "COMPLETED"
                        DownloadManager.STATUS_FAILED -> "FAILED"
                        DownloadManager.STATUS_PAUSED -> "PAUSED"
                        DownloadManager.STATUS_PENDING -> "PENDING"
                        else -> "RUNNING"
                    }
                    downloadDao.updateBySystemId(record.systemDownloadId, statusLabel, localUri, totalBytes)
                }
            }
        }
    }

    fun openDownloadedFile(record: DownloadRecordEntity): Boolean {
        val targetUri = resolveContentUri(record) ?: return false
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(targetUri, record.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareDownloadedFile(record: DownloadRecordEntity): Boolean {
        val targetUri = resolveContentUri(record) ?: return false
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = record.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, targetUri)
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
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val dmUri = runCatching { dm.getUriForDownloadedFile(record.systemDownloadId) }.getOrNull()
        if (dmUri != null) return dmUri

        val rawLocal = record.localUri ?: return null
        val parsed = Uri.parse(rawLocal)
        if (parsed.scheme == "content") return parsed
        if (parsed.scheme == "file" && parsed.path != null) {
            val file = File(parsed.path!!)
            if (file.exists()) {
                return FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            }
        }
        return null
    }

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

    companion object {
        const val CHANNEL_ID = "search_downloads"
    }
}
