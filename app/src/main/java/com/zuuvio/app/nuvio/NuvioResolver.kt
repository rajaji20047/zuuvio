package com.zuuvio.app.nuvio

import android.content.Context
import android.os.SystemClock
import com.zuuvio.app.cs.CsQuery
import com.zuuvio.app.data.reikai.Http
import com.zuuvio.app.data.reikai.SourceHealth
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.model.SubtitleTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

object NuvioResolver {
    private const val SCRAPER_MS = 25_000L

    private fun keyOf(i: NuvioInstalled) = "Nuvio · ${i.name}"

    private suspend fun tmdbId(apiKey: String, videoId: String, knownTmdbId: Int?, q: CsQuery): String? {
        if (knownTmdbId != null && knownTmdbId > 0) return knownTmdbId.toString()
        val base = videoId.removePrefix("tmdb:").substringBefore(':')
        val tv = q.kind != "movie"
        if (base.isNotEmpty() && base.all { it.isDigit() }) return base
        val key = apiKey.ifBlank { Http.DEFAULT_TMDB_KEY }
        try {
            if (base.startsWith("tt")) {
                val o = JSONObject(Http.get("https://api.themoviedb.org/3/find/$base?api_key=$key&external_source=imdb_id"))
                val list = o.optJSONArray(if (tv) "tv_results" else "movie_results")
                list?.optJSONObject(0)?.optInt("id")?.takeIf { it > 0 }?.let { return it.toString() }
            }
            val type = if (tv) "tv" else "movie"
            val yearParam = q.year?.let { if (tv) "&first_air_date_year=$it" else "&year=$it" }.orEmpty()
            val o = JSONObject(Http.get("https://api.themoviedb.org/3/search/$type?api_key=$key&query=${Http.enc(q.name)}$yearParam"))
            return o.optJSONArray("results")?.optJSONObject(0)?.optInt("id")?.takeIf { it > 0 }?.toString()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null
        }
    }

    fun streams(
        ctx: Context,
        host: NuvioHost,
        tmdbKey: String,
        videoId: String,
        knownTmdbId: Int?,
        q: CsQuery
    ): Flow<List<StreamSource>> = channelFlow {
        val mediaType = if (q.kind == "movie") "movie" else "tv"
        val wanted = host.installed().filter { it.types.isEmpty() || mediaType in it.types }
        if (wanted.isEmpty()) return@channelFlow
        val id = tmdbId(tmdbKey, videoId, knownTmdbId, q) ?: return@channelFlow
        val gate = Semaphore(4)
        val live = wanted.filterNot { SourceHealth.isSkippable(keyOf(it)) }.ifEmpty { wanted }
        live.forEach { inst ->
            launch {
                gate.withPermit {
                    val t0 = SystemClock.elapsedRealtime()
                    var failed = false
                    val found = try {
                        val raw = withTimeoutOrNull(SCRAPER_MS) {
                            NuvioRuntime.getStreams(
                                ctx, inst.name, host.code(inst), id, mediaType,
                                if (mediaType == "tv") q.season else null,
                                if (mediaType == "tv") q.episode else null
                            )
                        }.orEmpty()
                        raw.mapNotNull { toStream(inst, it) }.distinctBy { it.url }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        failed = true
                        emptyList()
                    }
                    val ms = SystemClock.elapsedRealtime() - t0
                    SourceHealth.recordFetch(
                        keyOf(inst),
                        when {
                            failed -> SourceHealth.Fetch.ERROR
                            found.isNotEmpty() -> SourceHealth.Fetch.OK
                            ms > 15_000 -> SourceHealth.Fetch.SLOW
                            else -> SourceHealth.Fetch.EMPTY
                        },
                        ms
                    )
                    if (found.isNotEmpty()) send(found)
                }
            }
        }
    }

    private fun qualityOf(o: JSONObject): Int {
        val text = o.optString("quality") + " " + o.optString("title") + " " + o.optString("name")
        return Http.resolutionOf(text).takeIf { it > 0 }
            ?: Regex("^\\s*(\\d{3,4})\\s*$").find(o.optString("quality"))?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 144..4320 }
            ?: 0
    }

    private fun toStream(inst: NuvioInstalled, o: JSONObject): StreamSource? {
        val url = o.optString("url").trim().takeIf { it.isNotBlank() && it != "null" } ?: return null
        val headers = o.optJSONObject("headers")?.let { h -> h.keys().asSequence().associateWith { k -> h.optString(k) } }.orEmpty()
        val subs = o.optJSONArray("subtitles")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val s = a.optJSONObject(i) ?: return@mapNotNull null
                val u = s.optString("url").takeIf { it.startsWith("http", true) } ?: return@mapNotNull null
                val lang = s.optString("language").ifBlank { s.optString("lang") }.ifBlank { "und" }
                SubtitleTrack(id = "nuvio_${inst.id}_$i", url = u, lang = lang, label = s.optString("name").ifBlank { lang })
            }
        }.orEmpty().distinctBy { it.url }
        val qInt = qualityOf(o)
        val qLabel = when {
            qInt >= 2160 -> "4K"
            qInt > 0 -> "${qInt}p"
            else -> "HD"
        }
        val name = o.optString("name").takeIf { it.isNotBlank() && it != "null" } ?: inst.name
        val size = o.optLong("size").takeIf { it > 0 }?.let {
            if (it >= 1_073_741_824L) "%.1f GB".format(it / 1_073_741_824.0) else "${it / 1_048_576} MB"
        }
        val rawTitle = o.optString("title").takeIf { it.isNotBlank() && it != "null" }
        val desc = listOfNotNull(
            rawTitle,
            qInt.takeIf { it > 0 }?.let { "${it}p" }.takeIf { rawTitle?.contains("${qInt}p")?.not() ?: true },
            size
        ).joinToString(" • ")
        return when {
            url.startsWith("magnet:", true) -> StreamSource(
                title = name,
                url = url,
                addonName = keyOf(inst),
                quality = qLabel,
                description = desc,
                subtitles = subs,
                qualityInt = qInt,
                isTorrent = true
            )
            url.startsWith("http", true) -> StreamSource(
                title = name,
                url = url,
                addonName = keyOf(inst),
                quality = qLabel,
                description = desc,
                headers = headers,
                subtitles = subs,
                qualityInt = qInt,
                isTorrent = false
            )
            else -> null
        }
    }
}
