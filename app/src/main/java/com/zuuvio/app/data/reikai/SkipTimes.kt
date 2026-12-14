package com.zuuvio.app.data.reikai

import com.zuuvio.app.model.SkipKind
import com.zuuvio.app.model.SkipSegment
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Fetches Intro / Recap / Outro timestamps for Series episodes using TheIntroDB & IntroDB.
 */
object SkipTimes {
    private val cache = ConcurrentHashMap<String, List<SkipSegment>>()

    suspend fun forSeriesPlayback(
        imdbId: String?,
        tmdbId: Int?,
        season: Int?,
        episode: Int?,
        durationMs: Long
    ): List<SkipSegment> {
        if (season == null || episode == null) return emptyList()
        val key = "${imdbId.orEmpty()}|${tmdbId ?: 0}|$season|$episode"
        cache[key]?.let { return it }
        val imdb = imdbId?.takeIf { it.startsWith("tt") }
        val tmdb = tmdbId?.takeIf { it > 0 }?.toString()
        if (imdb == null && tmdb == null) return emptyList()

        val out = mutableListOf<SkipSegment>()
        softCall {
            val q = if (tmdb != null) "tmdb_id=$tmdb" else "imdb_id=$imdb"
            val o = JSONObject(Http.get("https://api.theintrodb.org/v2/media?$q&season=$season&episode=$episode", timeoutMs = 8_000))
            out += segments(o, "intro", SkipKind.INTRO, durationMs)
            out += segments(o, "recap", SkipKind.RECAP, durationMs)
            out += segments(o, "credits", SkipKind.OUTRO, durationMs)
        }
        if (imdb != null && SkipKind.entries.any { k -> out.none { it.kind == k } }) {
            softCall {
                val o = JSONObject(Http.get("https://api.introdb.app/segments?imdb_id=$imdb&season=$season&episode=$episode", timeoutMs = 8_000))
                val have = out.map { it.kind }.toSet()
                if (SkipKind.INTRO !in have && !o.optBoolean("no_intro")) out += segments(o, "intro", SkipKind.INTRO, durationMs)
                if (SkipKind.RECAP !in have && !o.optBoolean("no_recap")) out += segments(o, "recap", SkipKind.RECAP, durationMs)
                if (SkipKind.OUTRO !in have && !o.optBoolean("no_outro")) out += segments(o, "outro", SkipKind.OUTRO, durationMs)
            }
        }
        val clean = sane(out, durationMs)
        cache[key] = clean
        return clean
    }

    private fun segments(o: JSONObject, field: String, kind: SkipKind, durationMs: Long): List<SkipSegment> {
        if (o.isNull(field)) return emptyList()
        val raw = o.opt(field)
        val objs = when (raw) {
            is JSONArray -> (0 until raw.length()).mapNotNull { raw.optJSONObject(it) }
            is JSONObject -> listOf(raw)
            else -> emptyList()
        }
        return objs.take(1).mapNotNull { s ->
            val start = time(s, "start") ?: if (kind == SkipKind.OUTRO) return@mapNotNull null else 0L
            val end = time(s, "end") ?: if (kind == SkipKind.OUTRO) (if (durationMs > 0) durationMs else Long.MAX_VALUE) else return@mapNotNull null
            SkipSegment(kind, start, end)
        }
    }

    private fun time(o: JSONObject, base: String): Long? {
        for (k in listOf("${base}_ms", "${base}Ms")) {
            if (o.has(k) && !o.isNull(k)) o.optDouble(k).takeIf { !it.isNaN() }?.let { return it.toLong() }
        }
        for (k in listOf("${base}_sec", "${base}Sec", "${base}_time", "${base}Time", base)) {
            if (!o.has(k) || o.isNull(k)) continue
            val secs = when (val v = o.opt(k)) {
                is Number -> v.toDouble()
                is String -> clock(v)
                else -> null
            }
            if (secs != null) return (secs * 1000).toLong()
        }
        return null
    }

    private fun clock(s: String): Double? {
        val p = s.trim().split(':')
        if (p.isEmpty() || p.size > 3) return null
        var total = 0.0
        for (x in p) total = total * 60 + (x.toDoubleOrNull() ?: return null)
        return total
    }

    private fun sane(list: List<SkipSegment>, durationMs: Long): List<SkipSegment> = list.mapNotNull { s ->
        val end = if (durationMs > 0) minOf(s.endMs, durationMs) else s.endMs
        val len = end - s.startMs
        when {
            s.startMs < 0 || len < 3_000 -> null
            s.kind == SkipKind.INTRO && len > 6 * 60_000 -> null
            s.kind == SkipKind.RECAP && len > 10 * 60_000 -> null
            durationMs > 0 && len > durationMs * 0.85 -> null
            durationMs > 0 && s.startMs >= durationMs -> null
            else -> s.copy(endMs = end)
        }
    }.distinctBy { it.kind to it.startMs / 1000 }.sortedBy { it.startMs }
}
