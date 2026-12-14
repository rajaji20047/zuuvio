package com.zuuvio.app.data.reikai

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import com.zuuvio.app.BuildConfig
import com.zuuvio.app.model.SubtitleTrack
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class OsSubtitle(
    val fileId: Long,
    val language: String,
    val release: String,
    val fileName: String,
    val downloads: Int,
    val rating: Double,
    val hearingImpaired: Boolean,
    val trusted: Boolean,
    val machineMade: Boolean,
    val fps: Double
) {
    val title: String get() = release.ifBlank { fileName }.ifBlank { "Subtitle $fileId" }
}

data class OsQuery(
    val imdbId: String?,
    val title: String,
    val year: Int?,
    val season: Int?,
    val episode: Int?,
    val isEpisode: Boolean
)

/**
 * Online subtitle search & download powered by OpenSubtitles REST API v1.
 */
object OpenSubtitles {
    private const val PREFS = "zuuvio_opensubs"
    private const val HOST = "api.opensubtitles.com"
    private val USER_AGENT = "Zuuvio v${BuildConfig.VERSION_NAME}"

    private var sp: SharedPreferences? = null
    private lateinit var app: Context

    @Volatile
    private var lastGood = 0

    @Synchronized
    fun init(context: Context) {
        if (sp != null) return
        app = context.applicationContext
        sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    val configured: Boolean get() = keys.isNotEmpty()

    private val keys: List<String> by lazy {
        (listOf(BuildConfig.OPENSUBTITLES_API_KEY) + OpenSubtitlesKeys.ALL)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun restKey(op: String, key: String) = "rest_${op}_${key.takeLast(8)}"
    private fun restUntil(op: String, key: String): Long = sp?.getLong(restKey(op, key), 0L) ?: 0L
    private fun rest(op: String, key: String, ms: Long) {
        sp?.edit()?.putLong(restKey(op, key), System.currentTimeMillis() + ms)?.apply()
    }

    private suspend fun <T> withKey(op: String, call: suspend (String) -> T): T {
        val all = keys
        if (all.isEmpty()) throw IllegalStateException("Online subtitles aren’t available right now")
        val start = lastGood.coerceIn(0, all.lastIndex)
        val ordered = all.indices.map { all[(start + it) % all.size] }
        val now = System.currentTimeMillis()
        val order = ordered.filter { restUntil(op, it) <= now }.ifEmpty { ordered }
        var last: HttpException? = null
        for (key in order) {
            try {
                val result = call(key)
                lastGood = all.indexOf(key)
                return result
            } catch (e: HttpException) {
                when (e.code) {
                    401, 403 -> rest(op, key, 6 * 3_600_000L)
                    406 -> rest(op, key, 12 * 3_600_000L)
                    429 -> rest(op, key, 2 * 60_000L)
                    else -> throw IllegalStateException(friendly(e))
                }
                last = e
            }
        }
        throw IllegalStateException(last?.let { friendly(it) } ?: "Online subtitles aren’t available right now")
    }

    val commonLanguages: List<String> = listOf(
        "en", "hi", "es", "fr", "de", "pt-br", "pt-pt", "it", "ar", "ru", "ja", "ko", "zh-cn", "tr", "id", "vi", "nl", "pl"
    )

    fun languageName(code: String): String {
        val tag = code.lowercase()
        val loc = Locale.forLanguageTag(tag)
        val base = loc.getDisplayLanguage(Locale.ENGLISH).takeIf { it.isNotBlank() } ?: return tag.uppercase()
        return when (tag) {
            "pt-br" -> "Portuguese (Brazil)"
            "pt-pt" -> "Portuguese (Portugal)"
            "zh-cn" -> "Chinese (Simplified)"
            "zh-tw" -> "Chinese (Traditional)"
            else -> base
        }
    }

    private fun base(): String = "https://$HOST/api/v1"

    private fun headers(key: String): Map<String, String> =
        linkedMapOf("Api-Key" to key, "User-Agent" to USER_AGENT, "Accept" to "application/json")

    suspend fun search(
        q: OsQuery,
        languages: List<String> = listOf("en"),
        includeHearingImpaired: Boolean = true
    ): List<OsSubtitle> {
        require(configured) { "Online subtitles aren’t available right now" }
        val p = sortedMapOf<String, String>()
        if (q.isEpisode) {
            if (q.imdbId != null && q.imdbId.startsWith("tt")) {
                p["parent_imdb_id"] = q.imdbId.removePrefix("tt").trimStart('0')
            } else {
                p["query"] = q.title
            }
            q.season?.let { p["season_number"] = it.toString() }
            q.episode?.let { p["episode_number"] = it.toString() }
            p["type"] = "episode"
        } else {
            if (q.imdbId != null && q.imdbId.startsWith("tt")) {
                p["imdb_id"] = q.imdbId.removePrefix("tt").trimStart('0')
            } else {
                p["query"] = q.title
                q.year?.let { p["year"] = it.toString() }
            }
            p["type"] = "movie"
        }
        val cleanLangs = languages.map { it.trim().lowercase() }.filter { it.isNotBlank() }.ifEmpty { listOf("en") }
        p["languages"] = cleanLangs.joinToString(",")
        if (!includeHearingImpaired) p["hearing_impaired"] = "exclude"
        val qs = p.entries.joinToString("&") { "${it.key}=${Http.enc(it.value)}" }
        val body = withKey("search") { key -> Http.get("${base()}/subtitles?$qs", 20_000, headers(key)) }
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        val out = ArrayList<OsSubtitle>()
        for (i in 0 until data.length()) {
            val a = data.optJSONObject(i)?.optJSONObject("attributes") ?: continue
            val file = a.optJSONArray("files")?.optJSONObject(0) ?: continue
            val fid = file.optLong("file_id", 0L).takeIf { it > 0 } ?: continue
            out.add(
                OsSubtitle(
                    fileId = fid,
                    language = a.optString("language").ifBlank { "und" },
                    release = a.optString("release").takeIf { it != "null" }.orEmpty(),
                    fileName = file.optString("file_name").takeIf { it != "null" }.orEmpty(),
                    downloads = a.optInt("download_count"),
                    rating = a.optDouble("ratings", 0.0),
                    hearingImpaired = a.optBoolean("hearing_impaired"),
                    trusted = a.optBoolean("from_trusted"),
                    machineMade = a.optBoolean("ai_translated") || a.optBoolean("machine_translated"),
                    fps = a.optDouble("fps", 0.0)
                )
            )
        }
        val order = cleanLangs
        return out.distinctBy { it.fileId }.sortedWith(
            compareBy<OsSubtitle> { s -> order.indexOf(s.language.lowercase()).let { if (it < 0) order.size else it } }
                .thenBy { it.machineMade }
                .thenByDescending { it.trusted }
                .thenByDescending { it.downloads }
        )
    }

    fun cachedTrack(s: OsSubtitle): SubtitleTrack? =
        fileFor(s.fileId).takeIf { it.exists() && it.length() > 0 }?.let { track(s, it) }

    suspend fun download(s: OsSubtitle): SubtitleTrack {
        cachedTrack(s)?.let { return it }
        require(configured) { "Online subtitles aren’t available right now" }
        val file = fileFor(s.fileId)
        file.parentFile?.mkdirs()
        val link = requestLink(s.fileId)
        try {
            Http.download(link, file)
        } catch (e: HttpException) {
            throw IllegalStateException("Couldn’t download that subtitle (HTTP ${e.code})")
        }
        return track(s, file)
    }

    private fun fileFor(fileId: Long) = File(app.filesDir, "os_subs/$fileId.srt")

    private fun track(s: OsSubtitle, f: File): SubtitleTrack {
        val lang = s.language.substringBefore('-').lowercase()
        return SubtitleTrack(
            id = "os_${s.fileId}",
            url = Uri.fromFile(f).toString(),
            lang = lang,
            label = "${languageName(s.language)} · OpenSubtitles"
        )
    }

    private suspend fun requestLink(fileId: Long): String {
        val body = JSONObject().put("file_id", fileId).put("sub_format", "srt").toString()
        return withKey("download") { key ->
            val r = JSONObject(Http.postJson("${base()}/download", body, 20_000, headers(key)))
            r.optString("link").takeIf { it.startsWith("http") } ?: throw HttpException(406, r.toString())
        }
    }

    private fun friendly(e: HttpException): String {
        val msg = runCatching { JSONObject(e.body).optString("message") }.getOrNull().orEmpty()
        return when (e.code) {
            401, 403 -> "Online subtitles aren’t available right now"
            406 -> "Today’s online subtitle quota is used up. Try again later."
            429 -> "Online subtitles are busy, try again shortly"
            else -> msg.ifBlank { "Online subtitles error (HTTP ${e.code})" }
        }
    }
}
