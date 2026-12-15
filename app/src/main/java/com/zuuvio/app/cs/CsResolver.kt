package com.zuuvio.app.cs

import android.net.Uri
import android.os.SystemClock
import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.AnimeSearchResponse
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.LiveSearchResponse
import com.lagradost.cloudstream3.LiveStreamLoadResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageData
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.MovieSearchResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TorrentLoadResponse
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.TvSeriesSearchResponse
import com.lagradost.cloudstream3.utils.DrmExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.zuuvio.app.data.reikai.SourceHealth
import com.zuuvio.app.model.CastMember
import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.MediaDetail
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.model.SubtitleTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Collections
import com.zuuvio.app.model.Episode as ZuuvioEpisode

data class CsQuery(
    val name: String,
    val year: Int?,
    val kind: String, // "movie" | "series"
    val season: Int,
    val episode: Int
)

/**
 * Resolves Home catalogs, Search results, Item details, and Movie/Series streams
 * from installed CloudStream `.cs3` plugins into Zuuvio models.
 */
object CsResolver {
    private val MOVIE = setOf("Movie", "AnimeMovie", "Cartoon", "Documentary", "AsianDrama", "Live", "Torrent", "Others")
    private val SERIES = setOf("TvSeries", "Anime", "OVA", "Cartoon", "AsianDrama", "Documentary", "Torrent", "Others")

    private const val HOME_PAGE_MS = 8_500L
    private const val SEARCH_CATALOG_MS = 7_500L
    private const val SEARCH_MS = 16_000L
    private const val LOAD_MS = 22_000L
    private const val LINKS_MS = 28_000L
    private const val UA = "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"

    private const val CS_PREFIX = "cs:"
    private const val CSEP_PREFIX = "csep:"

    fun encodeMediaId(apiName: String, url: String): String =
        "$CS_PREFIX${Uri.encode(apiName)}:${Uri.encode(url)}"

    fun decodeMediaId(id: String): Pair<String, String>? {
        if (!id.startsWith(CS_PREFIX)) return null
        val rest = id.removePrefix(CS_PREFIX)
        val sep = rest.indexOf(':')
        if (sep <= 0) return null
        return Uri.decode(rest.substring(0, sep)) to Uri.decode(rest.substring(sep + 1))
    }

    fun encodeEpisodeId(apiName: String, data: String): String =
        "$CSEP_PREFIX${Uri.encode(apiName)}:${Uri.encode(data)}"

    fun decodeEpisodeId(id: String): Pair<String, String>? {
        if (!id.startsWith(CSEP_PREFIX)) return null
        val rest = id.removePrefix(CSEP_PREFIX)
        val sep = rest.indexOf(':')
        if (sep <= 0) return null
        return Uri.decode(rest.substring(0, sep)) to Uri.decode(rest.substring(sep + 1))
    }

    private fun pluginKeyOf(api: MainAPI): String {
        val sp = api.sourcePlugin.orEmpty()
        return sp.split('@').let { parts ->
            if (parts.size >= 3) "${parts[0]}@${parts[2]}" else sp
        }
    }

    private fun isPluginEnabled(api: MainAPI, disabledPluginKeys: Set<String>): Boolean =
        pluginKeyOf(api) !in disabledPluginKeys

    fun sourcesFor(host: CsHost, q: CsQuery, disabledPluginKeys: Set<String> = emptySet()): List<MainAPI> {
        val wanted = if (q.kind == "movie") MOVIE else SERIES
        return host.apis().filter { api ->
            isPluginEnabled(api, disabledPluginKeys) &&
                (api.supportedTypes.isEmpty() || api.supportedTypes.any { it.name in wanted })
        }
    }

    private fun keyOf(api: MainAPI) = "CloudStream · ${api.name}"

    private fun fixUrl(api: MainAPI, raw: String?): String? {
        val u = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return when {
            u.startsWith("http://", true) || u.startsWith("https://", true) || u.startsWith("magnet:", true) -> u
            u.startsWith("//") -> "https:$u"
            api.mainUrl.startsWith("http", true) -> {
                val base = api.mainUrl.trimEnd('/')
                if (u.startsWith("/")) "$base$u" else "$base/$u"
            }
            else -> u
        }
    }

    private fun SearchResponse.toMediaItem(api: MainAPI): MediaItem {
        val tvTypeName = type?.name.orEmpty()
        val mediaType = when {
            this is MovieSearchResponse -> MediaType.MOVIE
            this is TvSeriesSearchResponse -> MediaType.SERIES
            this is LiveSearchResponse -> MediaType.MOVIE
            tvTypeName.equals("TvSeries", true) ||
                tvTypeName.equals("AsianDrama", true) ||
                tvTypeName.equals("Anime", true) ||
                tvTypeName.equals("OVA", true) -> MediaType.SERIES
            else -> MediaType.MOVIE
        }
        val poster = fixUrl(api, posterUrl)
        return MediaItem(
            id = encodeMediaId(api.name, url),
            title = name,
            type = mediaType,
            posterUrl = poster,
            backdropUrl = poster,
            year = yearOf(this)?.toString(),
            sourceBase = api.name
        )
    }

    suspend fun homeCatalogs(
        host: CsHost,
        disabledPluginKeys: Set<String> = emptySet(),
        includeAdult: Boolean = false
    ): List<CatalogRow> = coroutineScope {
        host.ensureLoaded()
        val gate = Semaphore(5)
        val apis = host.apis()
            .filter { isPluginEnabled(it, disabledPluginKeys) && (it.hasMainPage || it.mainPage.isNotEmpty()) }

        apis.map { api ->
            async {
                gate.withPermit {
                    val requests = api.mainPage
                        .ifEmpty { listOf(MainPageData(api.name, api.mainUrl, false)) }
                        .take(4)

                    val rows = mutableListOf<CatalogRow>()
                    suspend fun runReq(reqData: MainPageData) {
                        val resp = withTimeoutOrNull(HOME_PAGE_MS) {
                            runCatching {
                                api.getMainPage(
                                    1,
                                    MainPageRequest(reqData.name, reqData.data, reqData.horizontalImages)
                                )
                            }.getOrNull()
                        } ?: return
                        resp.items.forEachIndexed { idx, section ->
                            val secTitle = section.name.trim().ifBlank { reqData.name }
                            if (!includeAdult && (secTitle.contains("18+", true) || secTitle.contains("adult", true) || secTitle.contains("nsfw", true))) {
                                return@forEachIndexed
                            }
                            val items = section.list
                                .filterNot { sr ->
                                    val tn = sr.type?.name
                                    !includeAdult && (tn.equals("NSFW", true) || tn.equals("CustomMedia", true))
                                }
                                .map { it.toMediaItem(api) }
                                .distinctBy { it.id }
                            if (items.isNotEmpty()) {
                                val slug = "${api.name}_${secTitle}_$idx".replace(Regex("[^A-Za-z0-9_]+"), "_")
                                rows += CatalogRow(
                                    id = "cs_$slug",
                                    title = secTitle,
                                    sourceLabel = api.name,
                                    items = items
                                )
                            }
                        }
                    }

                    if (api.sequentialMainPage) {
                        requests.forEachIndexed { idx, data ->
                            if (idx > 0 && api.sequentialMainPageDelay > 0) {
                                delay(api.sequentialMainPageDelay.coerceAtMost(1_500L))
                            }
                            runReq(data)
                        }
                    } else {
                        requests.map { data -> async { runReq(data) } }.awaitAll()
                    }
                    rows
                }
            }
        }.awaitAll().flatten().distinctBy { it.id }
    }

    suspend fun searchCatalog(
        host: CsHost,
        query: String,
        disabledPluginKeys: Set<String> = emptySet()
    ): List<MediaItem> = coroutineScope {
        if (query.isBlank()) return@coroutineScope emptyList()
        host.ensureLoaded()
        val gate = Semaphore(6)
        host.apis()
            .filter { isPluginEnabled(it, disabledPluginKeys) }
            .map { api ->
                async {
                    gate.withPermit {
                        val hits = withTimeoutOrNull(SEARCH_CATALOG_MS) {
                            runCatching { api.search(query) }.getOrNull()?.takeIf { it.isNotEmpty() }
                                ?: runCatching { api.search(query, 1)?.items }.getOrNull()?.takeIf { it.isNotEmpty() }
                                ?: runCatching { api.quickSearch(query) }.getOrNull()
                        }.orEmpty()
                        hits.take(15).map { it.toMediaItem(api) }
                    }
                }
            }
            .awaitAll()
            .flatten()
            .distinctBy { it.id }
    }

    suspend fun loadDetail(
        host: CsHost,
        csMediaId: String,
        fallbackItem: MediaItem
    ): MediaDetail? {
        val (apiName, url) = decodeMediaId(csMediaId) ?: return null
        host.ensureLoaded()
        val api = host.apis().firstOrNull { it.name.equals(apiName, ignoreCase = true) } ?: return null
        val lr = withTimeoutOrNull(LOAD_MS) { runCatching { api.load(url) }.getOrNull() } ?: return null

        val poster = fixUrl(api, lr.posterUrl) ?: fallbackItem.posterUrl
        val backdrop = fixUrl(api, lr.backgroundPosterUrl) ?: poster ?: fallbackItem.backdropUrl
        val playbackData = when (lr) {
            is MovieLoadResponse -> lr.dataUrl
            is LiveStreamLoadResponse -> lr.dataUrl
            is TorrentLoadResponse -> lr.magnet ?: lr.torrent ?: lr.url
            else -> lr.url
        }

        val rawEpisodes: List<Episode> = when (lr) {
            is TvSeriesLoadResponse -> lr.episodes
            is AnimeLoadResponse -> lr.episodes.values.flatten()
            else -> emptyList()
        }

        val episodesBySeason = rawEpisodes
            .mapIndexed { idx, ep ->
                val seasonNum = (ep.season ?: 1).coerceAtLeast(1)
                val epNum = ep.episode ?: (idx + 1)
                ZuuvioEpisode(
                    id = encodeEpisodeId(api.name, ep.data),
                    season = seasonNum,
                    number = epNum,
                    title = ep.name?.takeIf { it.isNotBlank() } ?: "Episode $epNum",
                    overview = ep.description.orEmpty(),
                    thumbnailUrl = fixUrl(api, ep.posterUrl) ?: backdrop,
                    released = null
                )
            }
            .groupBy { it.season }
            .mapValues { (_, eps) -> eps.sortedBy { it.number } }

        val cast = lr.actors.orEmpty().mapNotNull { actorData ->
            val name = actorData.actor.name.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            CastMember(
                name = name,
                character = actorData.roleString.orEmpty(),
                profileUrl = fixUrl(api, actorData.actor.image)
            )
        }

        val resolvedType = if (episodesBySeason.isNotEmpty() || lr is TvSeriesLoadResponse || lr is AnimeLoadResponse) {
            MediaType.SERIES
        } else {
            fallbackItem.type
        }

        val ratingOut = lr.score?.toDouble()?.let { if (it > 10.0) it / 10.0 else it } ?: fallbackItem.rating

        return MediaDetail(
            item = fallbackItem.copy(
                id = csMediaId,
                title = lr.name.ifBlank { fallbackItem.title },
                type = resolvedType,
                posterUrl = poster,
                backdropUrl = backdrop,
                overview = lr.plot?.takeIf { it.isNotBlank() } ?: fallbackItem.overview,
                year = lr.year?.toString() ?: fallbackItem.year,
                rating = ratingOut,
                genres = lr.tags?.takeIf { it.isNotEmpty() } ?: fallbackItem.genres,
                sourceBase = playbackData
            ),
            runtimeMinutes = lr.duration,
            cast = cast,
            episodesBySeason = episodesBySeason
        )
    }

    fun streams(
        host: CsHost,
        q: CsQuery,
        disabledPluginKeys: Set<String> = emptySet(),
        directMediaId: String? = null,
        directEpisodeDataId: String? = null,
        directSourceData: String? = null
    ): Flow<List<StreamSource>> = channelFlow {
        host.ensureLoaded()
        val gate = Semaphore(8)
        val all = sourcesFor(host, q, disabledPluginKeys)
        val live = all.filterNot { SourceHealth.isSkippable(keyOf(it)) }.ifEmpty { all }

        // Handle direct episode/movie payload when user tapped a CloudStream catalog/search item
        val directEp = directEpisodeDataId?.let { decodeEpisodeId(it) }
        val directMovie = directMediaId?.let { decodeMediaId(it) }
        val directOriginApiName = directEp?.first ?: directMovie?.first

        CfClearance.searchDepth.incrementAndGet()
        try {
            if (directEp != null) {
                val api = host.apis().firstOrNull {
                    it.name.equals(directEp.first, ignoreCase = true) && isPluginEnabled(it, disabledPluginKeys)
                }
                if (api != null) {
                    launch {
                        gate.withPermit {
                            val list = runCatching { links(api, directEp.second, "") }.getOrDefault(emptyList())
                            if (list.isNotEmpty()) send(list)
                        }
                    }
                }
            } else if (!directSourceData.isNullOrBlank() && directMovie != null && q.kind == "movie") {
                val api = host.apis().firstOrNull {
                    it.name.equals(directMovie.first, ignoreCase = true) && isPluginEnabled(it, disabledPluginKeys)
                }
                if (api != null) {
                    launch {
                        gate.withPermit {
                            val list = runCatching { links(api, directSourceData, "") }.getOrDefault(emptyList())
                            if (list.isNotEmpty()) send(list)
                        }
                    }
                }
            } else if (directMovie != null) {
                val api = host.apis().firstOrNull {
                    it.name.equals(directMovie.first, ignoreCase = true) && isPluginEnabled(it, disabledPluginKeys)
                }
                if (api != null) {
                    launch {
                        gate.withPermit {
                            val lr = withTimeoutOrNull(LOAD_MS) { runCatching { api.load(directMovie.second) }.getOrNull() }
                            if (lr != null) {
                                val list = resolveFromLoadResponse(api, lr, q)
                                if (list.isNotEmpty()) send(list)
                            }
                        }
                    }
                }
            }

            live.sortedWith(
                compareByDescending<MainAPI> { minOf(SourceHealth.record(keyOf(it)).plays, 5) }
                    .thenBy { SourceHealth.record(keyOf(it)).avgMs.takeIf { ms -> ms > 0 } ?: Long.MAX_VALUE }
            ).forEach { api ->
                // Skip re-searching the exact plugin if we already fired direct URL/episode resolution for it
                if (directOriginApiName != null && api.name.equals(directOriginApiName, ignoreCase = true)) {
                    return@forEach
                }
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
        val candidates = searchCandidates(api, q)
        if (candidates.isEmpty()) return emptyList()
        for (hit in candidates.take(2)) {
            val lr = withTimeoutOrNull(LOAD_MS) { runCatching { api.load(hit.url) }.getOrNull() } ?: continue
            val resolved = resolveFromLoadResponse(api, lr, q)
            if (resolved.isNotEmpty()) return resolved
        }
        return emptyList()
    }

    private suspend fun resolveFromLoadResponse(api: MainAPI, lr: LoadResponse, q: CsQuery): List<StreamSource> {
        val targets: List<Pair<String, String>> = when (lr) {
            is MovieLoadResponse -> if (q.kind == "series") emptyList() else listOf("" to lr.dataUrl)
            is LiveStreamLoadResponse -> listOf("" to lr.dataUrl)
            is TorrentLoadResponse -> {
                val t = lr.magnet ?: lr.torrent ?: lr.url
                if (t.isBlank()) emptyList() else listOf("" to t)
            }
            is TvSeriesLoadResponse -> pick(lr.episodes, q)?.let { listOf("" to it.data) }.orEmpty()
            is AnimeLoadResponse -> pick(lr.episodes.values.flatten(), q)?.let { listOf("" to it.data) }.orEmpty()
            else -> emptyList()
        }
        if (targets.isEmpty()) return emptyList()
        return coroutineScope { targets.map { (label, data) -> async { links(api, data, label) } }.awaitAll() }
            .flatten().distinctBy { it.url }
    }

    private suspend fun searchCandidates(api: MainAPI, q: CsQuery): List<SearchResponse> {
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

        val queries = listOfNotNull(
            q.name.trim().takeIf { it.isNotBlank() },
            q.name.substringBefore(':').trim().takeIf { ':' in q.name && it.length >= 3 }
        ).distinct()

        var bestList: List<SearchResponse> = emptyList()
        for (queryStr in queries) {
            val res = withTimeoutOrNull(SEARCH_MS) {
                ask { api.search(queryStr) }?.takeIf { it.isNotEmpty() }
                    ?: ask { api.search(queryStr, 1)?.items }?.takeIf { it.isNotEmpty() }
                    ?: ask { api.quickSearch(queryStr) }
            }.orEmpty()
            val scored = res.map { it to score(it, q) }
                .filter { it.second >= 0.42 }
                .sortedByDescending { it.second }
                .map { it.first }
            if (scored.isNotEmpty()) {
                bestList = scored
                break
            }
        }
        if (!answered && threw) throw IllegalStateException("${api.name} could not search")
        return bestList
    }

    private fun norm(s: String) =
        s.lowercase().replace(Regex("\\(.*?\\)|\\[.*?]"), " ").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private fun yearOf(r: SearchResponse): Int? = when (r) {
        is MovieSearchResponse -> r.year
        is TvSeriesSearchResponse -> r.year
        is AnimeSearchResponse -> r.year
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
            .mapNotNull { sf ->
                val resolvedSubUrl = fixUrl(api, sf.url) ?: return@mapNotNull null
                if (!resolvedSubUrl.startsWith("http", true)) return@mapNotNull null
                sf to resolvedSubUrl
            }
            .mapIndexed { idx, (sf, url) ->
                SubtitleTrack(id = "cs_${idx}_${sf.lang}", url = url, lang = sf.lang, label = sf.lang)
            }
            .distinctBy { it.url }

        return synchronized(links) { links.toList() }.mapNotNull { el ->
            if (el is DrmExtractorLink) return@mapNotNull null
            val resolvedUrl = fixUrl(api, el.url) ?: return@mapNotNull null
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
                resolvedUrl.startsWith("magnet:", true) -> StreamSource(
                    title = name,
                    url = resolvedUrl,
                    addonName = keyOf(api),
                    quality = qLabel,
                    description = desc,
                    subtitles = tracks,
                    qualityInt = qInt,
                    isTorrent = true
                )
                resolvedUrl.startsWith("http", true) -> StreamSource(
                    title = name,
                    url = resolvedUrl,
                    addonName = keyOf(api),
                    quality = qLabel,
                    description = desc,
                    headers = headersFor(el, resolvedUrl),
                    subtitles = tracks,
                    qualityInt = qInt,
                    isTorrent = false
                )
                else -> null
            }
        }
    }

    private fun headersFor(el: ExtractorLink, resolvedUrl: String): Map<String, String> {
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
        runCatching { android.webkit.CookieManager.getInstance().getCookie(resolvedUrl) }.getOrNull()
            ?.takeIf { it.contains("cf_clearance") && !has("Cookie") }?.let { h["Cookie"] = it }
        return h
    }
}
