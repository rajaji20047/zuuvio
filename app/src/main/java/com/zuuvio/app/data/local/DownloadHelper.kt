package com.zuuvio.app.data.local

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment

data class DownloadStatusInfo(
    val statusCode: Int,
    val statusLabel: String,
    val progressPercent: Int,
    val localUri: String?
)

object DownloadHelper {
    fun enqueueVideoDownload(
        context: Context,
        title: String,
        url: String,
        headers: Map<String, String> = emptyMap()
    ): Long {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cleanName = title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(48)
        val ext = when {
            url.contains(".mkv", ignoreCase = true) -> ".mkv"
            url.contains(".webm", ignoreCase = true) -> ".webm"
            else -> ".mp4"
        }
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(title)
            .setDescription("Downloading with Zuuvio")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_MOVIES, "Zuuvio/$cleanName$ext")
        headers.forEach { (k, v) -> request.addRequestHeader(k, v) }
        return dm.enqueue(request)
    }

    fun queryDownloadStatus(context: Context, downloadId: Long): DownloadStatusInfo {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val query = DownloadManager.Query().setFilterById(downloadId)
        dm.query(query)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val downloadedIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val uriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)

                val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_PENDING
                val downloaded = if (downloadedIdx >= 0) cursor.getLong(downloadedIdx) else 0L
                val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
                val localUri = if (uriIdx >= 0) cursor.getString(uriIdx) else null

                val pct = if (total > 0) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                val label = when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> "Downloaded"
                    DownloadManager.STATUS_RUNNING -> "Downloading $pct%"
                    DownloadManager.STATUS_PAUSED -> "Paused"
                    DownloadManager.STATUS_FAILED -> "Failed"
                    else -> "Queued"
                }
                return DownloadStatusInfo(status, label, pct, localUri)
            }
        }
        return DownloadStatusInfo(DownloadManager.STATUS_FAILED, "Removed", 0, null)
    }

    fun removeDownload(context: Context, downloadId: Long) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        dm.remove(downloadId)
    }
}
