package com.zuuvio.app.cs

import android.os.SystemClock
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.MovieSearchResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.TvSeriesSearchResponse
import com.lagradost.cloudstream3.utils.DrmExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.zuuvio.app.data.reikai.SourceHealth
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.model.SubtitleTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Collections

data class CsQuery(
    val name: String,
    val year: Int?,
    val kind: String, // "movie" | "series"
    val season: Int,
    val episode: Int
)

/**
 * Resolves Movie and Series streams from installed CloudStream `.cs3` plugins into Zuuvio [StreamSource] items.
 */
object CsResolver {
    private val MOVIE = setOf("Movie", "Cartoon", "Documentary", "Others")
    private val SERIES = setOf("TvSeries", "Cartoon", "AsianDrama", "Documentary", "Others")

    private const val SEARCH_MS = 16_000L
    private const val LOAD_MS = 22_000L
    private const val LINKS_MS = 28_000L
    private const val UA = "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"

    fun sourcesFor(host: CsHost, q: CsQuery, disabledPluginKeys: Set<String> = emptySet()): List<MainAPI> {
        val wanted = if (q.kind == "movie") MOVIE else SERIES
        return host.apis().filter { api ->
            val sp = api.sourcePlugin.orEmpty()
            val pluginKey = sp.split('@').let { parts ->
                if (parts.size >= 3) "${parts[0]}@${parts[2]}" else sp
            }
            pluginKey !in disabledPluginKeys && (api.supportedTypes.isEmpty() || api.supportedTypes.any { it.name in wanted })
        }
    }

    private fun keyOf(api: MainAPI) = "CloudStream · ${api.name}"

    fun streams(host: CsHost, q: CsQuery, disabledPluginKeys: Set<String> = emptySet()): Flow<List<StreamSource>> = channelFlow {
        host.ensureLoaded()
        val gate = Semaphore(8)
        val all = sourcesFor(host, q, disabledPluginKeys)
        val live = all.filterNot { SourceHealth.isSkippable(keyOf(it)) }.ifEmpty { all }
        CfClearance.searchDepth.incrementAndGet()
        try {
            live.sortedWith(
                compareByDescending<MainAPI> { minOf(SourceHealth.record(keyOf(it)).plays, 5) }
                    .thenBy { SourceHealth.record(keyOf(it)).avgMs.takeIf { ms -> ms > 0 } ?: Long.MAX_VALUE }
            ).forEach { api ->
                launch {
                    gate.withPermit {
                        val t0 = SystemClock.elapsedRealtime()
                        var failed = false
                        val found = try {
                            fromSource(api, q)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            failed = true
                            emptyList()
                        }
                        val ms = SystemClock.elapsedRealtime() - t0
                        SourceHealth.recordFetch(
                            keyOf(api),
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
        } finally {
            CfClearance.searchDepth.decrementAndGet()
        }
    }

    private suspend fun fromSource(api: MainAPI, q: CsQuery): List<StreamSource> {
        val hit = search(api, q) ?: return emptyList()
        val lr = withTimeoutOrNull(LOAD_MS) { runCatching { api.load(hit.url) }.getOrNull() } ?: return emptyList()

        val targets: List<Pair<String, String>> = when (lr) {
            is MovieLoadResponse -> if (q.kind == "series") emptyList() else listOf("" to lr.dataUrl)
            is TvSeriesLoadResponse -> pick(lr.episodes, q)?.let { listOf("" to it.data) }.orEmpty()
            else -> emptyList()
        }
        return coroutineScope { targets.map { (label, data) -> async { links(api, data, label) } }.awaitAll() }
            .flatten().distinctBy { it.url }
    }

    private suspend fun search(api: MainAPI, q: CsQuery): SearchResponse? {
        var answered = false
        var threw = false
        suspend fun <T : Any> ask(block: suspend () -> T?): T? = try {
            block()?.also { answered = true }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            threw = true
            null
        }
        val res = withTimeoutOrNull(SEARCH_MS) {
            ask { api.search(q.name) } ?: ask { api.search(q.name, 1)?.items } ?: ask { api.quickSearch(q.name) }
        }.orEmpty()
        if (!answered && threw) throw IllegalStateException("${api.name} could not search")
        return res.map { it to score(it, q) }.filter { it.second >= 0.45 }.maxByOrNull { it.second }?.first
    }

    private fun norm(s: String) =
        s.lowercase().replace(Regex("\\(.*?\\)|\\[.*?]"), " ").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private fun yearOf(r: SearchResponse): Int? = when (r) {
        is MovieSearchResponse -> r.year
        is TvSeriesSearchResponse -> r.year
        else -> null
    }

    private fun score(r: SearchResponse, q: CsQuery): Double {
        val a = norm(r.name)
        val b = norm(q.name)
        if (a.isEmpty() || b.isEmpty()) return 0.0
        var s = when {
            a == b -> 1.0
            a.startsWith(b) || b.startsWith(a) -> 0.85
            a.contains(b) || b.contains(a) -> 0.72
            else -> {
                val ta = a.split(' ').filter { it.length > 1 }.toSet()
                val tb = b.split(' ').filter { it.length > 1 }.toSet()
                if (ta.isEmpty() || tb.isEmpty()) 0.0
                else ta.intersect(tb).size.toDouble() / tb.size.coerceAtLeast(1)
            }
        }
        val y = yearOf(r)
        if (y != null && q.year != null) {
            if (y == q.year) s += 0.08 else if (kotlin.math.abs(y - q.year) > 1 && q.kind == "movie") s -= 0.2
        }
        return s
    }

    private fun pick(eps: List<Episode>, q: CsQuery): Episode? {
        if (eps.isEmpty()) return null
        if (q.kind == "movie") return eps.first()
        eps.withIndex().firstOrNull { (i, e) -> (e.season ?: 1) == q.season && (e.episode ?: (i + 1)) == q.episode }?.let { return it.value }
        eps.withIndex().firstOrNull { (i, e) -> (e.episode ?: (i + 1)) == q.episode && (q.season <= 1 || e.season == null) }?.let { return it.value }
        return null
    }

    private suspend fun links(api: MainAPI, data: String, label: String): List<StreamSource> {
        val links = Collections.synchronizedList(mutableListOf<ExtractorLink>())
        val subs = Collections.synchronizedList(mutableListOf<SubtitleFile>())
        withTimeoutOrNull(LINKS_MS) {
            runCatching { api.loadLinks(data, false, { sf -> subs.add(sf) }, { el -> links.add(el) }) }
        }
        val tracks = synchronized(subs) { subs.toList() }
            .filter { it.url.startsWith("http", true) }
            .mapIndexed { idx, sf -> SubtitleTrack(id = "cs_${idx}_${sf.lang}", url = sf.url, lang = sf.lang, label = sf.lang) }
            .distinctBy { it.url }
        return synchronized(links) { links.toList() }.mapNotNull { el ->
            if (el is DrmExtractorLink) return@mapNotNull null
            val qInt = el.quality.takeIf { it in 144..4320 } ?: 0
            val desc = listOfNotNull(
                label.ifBlank { null },
                qInt.takeIf { it > 0 }?.let { "${it}p" },
                if (el.isM3u8) "HLS" else null
            ).joinToString(" • ")
            val qLabel = when {
                qInt >= 2160 -> "4K"
                qInt > 0 -> "${qInt}p"
                el.isM3u8 -> "HLS"
                else -> "HD"
            }
            val name = el.name.ifBlank { api.name }
            when {
                el.url.startsWith("magnet:", true) -> StreamSource(
                    title = name,
                    url = el.url,
                    addonName = keyOf(api),
                    quality = qLabel,
                    description = desc,
                    subtitles = tracks,
                    qualityInt = qInt,
                    isTorrent = true
                )
                el.url.startsWith("http", true) -> StreamSource(
                    title = name,
                    url = el.url,
                    addonName = keyOf(api),
                    quality = qLabel,
                    description = desc,
                    headers = headersFor(el),
                    subtitles = tracks,
                    qualityInt = qInt,
                    isTorrent = false
                )
                else -> null
            }
        }
    }

    private fun headersFor(el: ExtractorLink): Map<String, String> {
        val h = LinkedHashMap<String, String>()
        el.headers.forEach { (k, v) -> h[k] = v }
        fun has(k: String) = h.keys.any { it.equals(k, true) }
        val ref = el.referer
        if (ref.isNotBlank() && !has("Referer")) h["Referer"] = ref
        if (!has("Origin") && ref.isNotBlank()) runCatching {
            val u = java.net.URI(ref)
            if (!u.scheme.isNullOrBlank() && !u.host.isNullOrBlank()) {
                h["Origin"] = "${u.scheme}://${u.host}" + if (u.port > 0) ":${u.port}" else ""
            }
        }
        if (!has("User-Agent")) h["User-Agent"] = CfClearance.userAgent ?: UA
        runCatching { android.webkit.CookieManager.getInstance().getCookie(el.url) }.getOrNull()
            ?.takeIf { it.contains("cf_clearance") && !has("Cookie") }?.let { h["Cookie"] = it }
        return h
    }
}
