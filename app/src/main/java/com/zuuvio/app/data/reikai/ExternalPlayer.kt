package com.zuuvio.app.data.reikai

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.widget.Toast
import com.zuuvio.app.model.SubtitleTrack

data class ExternalApp(val packageName: String, val label: String)

/**
 * Queries and launches installed external video players (VLC, MX Player, mpv, Just Player)
 * with headers, resume position, and subtitles attached.
 */
object ExternalPlayer {
    private const val VLC = "org.videolan.vlc"

    private fun probe(): Intent =
        Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("https://example.com/video.mp4"), "video/*")

    fun installed(c: Context): List<ExternalApp> {
        val pm = c.packageManager
        val found: List<ResolveInfo> = runCatching {
            pm.queryIntentActivities(probe(), PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())
        return found.map { it.activityInfo.packageName }.distinct()
            .filter { it != c.packageName }
            .map { pkg ->
                ExternalApp(
                    pkg,
                    runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun open(
        c: Context,
        url: String,
        title: String,
        headers: Map<String, String> = emptyMap(),
        subtitles: List<SubtitleTrack> = emptyList(),
        positionMs: Long = 0L,
        pkg: String = ""
    ): Boolean {
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse(url), "video/*")
            .putExtra("title", title)
        if (positionMs > 0L) {
            if (pkg == VLC) intent.putExtra("position", positionMs) else intent.putExtra("position", positionMs.toInt())
        }
        if (headers.isNotEmpty()) {
            intent.putExtra("headers", headers.flatMap { listOf(it.key, it.value) }.toTypedArray())
            intent.putExtra("secure_uri", true)
        }
        val subs = subtitles.mapNotNull { s -> runCatching { Uri.parse(s.url) }.getOrNull() }
        if (subs.isNotEmpty()) {
            intent.putExtra("subs", subs.toTypedArray())
            intent.putExtra("subs.name", subtitles.map { it.label.ifBlank { it.lang } }.toTypedArray())
            intent.putExtra("subs.filename", subtitles.map { it.label.ifBlank { it.lang } }.toTypedArray())
        }
        if (c !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launch = if (pkg.isBlank()) Intent.createChooser(intent, "Open with") else intent.setPackage(pkg)
        if (pkg.isBlank() && c !is Activity) launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { c.startActivity(launch) }.isSuccess.also {
            if (!it) Toast.makeText(c, "No video app could open this stream", Toast.LENGTH_SHORT).show()
        }
    }
}
