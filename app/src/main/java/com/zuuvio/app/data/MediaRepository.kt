package com.zuuvio.app.data

import android.content.Context
import android.os.SystemClock
import com.zuuvio.app.cs.CloudstreamRepos
import com.zuuvio.app.cs.CsHost
import com.zuuvio.app.cs.CsQuery
import com.zuuvio.app.cs.CsResolver
import com.zuuvio.app.data.reikai.Archive
import com.zuuvio.app.data.reikai.DiscoveryFeeds
import com.zuuvio.app.data.reikai.Http
import com.zuuvio.app.data.reikai.ImdbRatings
import com.zuuvio.app.data.reikai.OpenSubtitles
import com.zuuvio.app.data.reikai.OsQuery
import com.zuuvio.app.data.reikai.OsSubtitle
import com.zuuvio.app.data.reikai.RankOpts
import com.zuuvio.app.data.reikai.SkipTimes
import com.zuuvio.app.data.reikai.SourceHealth
import com.zuuvio.app.data.reikai.StreamLang
import com.zuuvio.app.data.reikai.StreamProbe
import com.zuuvio.app.data.reikai.StreamRank
import com.zuuvio.app.data.reikai.YouTubeTrailer
import com.zuuvio.app.data.reikai.softCall
import com.zuuvio.app.data.remote.StremioAddonClient
import com.zuuvio.app.data.remote.TmdbClient
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.CsPluginInfo
import com.zuuvio.app.model.InstalledAddon
import com.zuuvio.app.model.InstalledCsRepo
import com.zuuvio.app.model.InstalledNuvioRepo
import com.zuuvio.app.model.MediaDetail
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.NuvioScraperInfo
import com.zuuvio.app.model.PersonDetail
import com.zuuvio.app.model.SkipSegment
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.model.StremioManifest
import com.zuuvio.app.model.SubtitleTrack
import com.zuuvio.app.nuvio.NuvioHost
import com.zuuvio.app.nuvio.NuvioRepos
import com.zuuvio.app.nuvio.NuvioResolver
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.toList

class MediaRepository(
    private val appContext: Context,
    private val tmdbClient: TmdbClient,
    private val addonClient: StremioAddonClient
) {
    val csHost: CsHost by lazy { CsHost.get(appContext) }
    val nuvioHost: NuvioHost by lazy { NuvioHost.get(appContext) }

    private fun effectiveTmdbKey(settings: AppSettings): String =
        settings.tmdbApiKey.ifBlank { Http.DEFAULT_TMDB_KEY }

    suspend fun loadHomeCatalogs(
        settings: AppSettings,
        addons: List<InstalledAddon>,
        isKidsProfile: Boolean = false
    ): List<CatalogRow> = coroutineScope {
        val rows = mutableListOf<CatalogRow>()
        val applyKidsFilter = isKidsProfile || settings.kidsSafeFilter
        val key = effectiveTmdbKey(settings)

        val tmdbTrendingMovies = async { tmdbClient.fetchTrending(key, "movie") }
        val tmdbTrendingSeries = async { tmdbClient.fetchTrending(key, "tv") }
        val tmdbPopularMovies = async { tmdbClient.fetchPopular(key, "movie") }

        val archiveJob = async {
            if (settings.showArchiveFreeFilms && !applyKidsFilter) Archive.films() else emptyList()
        }
        val csCatalogJob = async {
            runCatching {
                CsResolver.homeCatalogs(csHost, settings.disabledCsPluginIds, settings.includeAdultContent)
            }.getOrDefault(emptyList())
        }

        val mTrending = enrichCachedRatings(filterItems(tmdbTrendingMovies.await(), applyKidsFilter))
        val sTrending = enrichCachedRatings(filterItems(tmdbTrendingSeries.await(), applyKidsFilter))
        val mPopular = enrichCachedRatings(filterItems(tmdbPopularMovies.await(), applyKidsFilter))

        if (mTrending.isNotEmpty()) rows += CatalogRow("tmdb_trending_movie", "Trending Movies", "TMDB", mTrending)
        if (sTrending.isNotEmpty()) rows += CatalogRow("tmdb_trending_tv", "Trending Series", "TMDB", sTrending)
        if (mPopular.isNotEmpty()) rows += CatalogRow("tmdb_popular_movie", "Popular Movies", "TMDB", mPopular)

        val enabledCatalogJobs = addons
            .filter { it.enabled && it.manifest.supportsResource("catalog") }
            .flatMap { addon ->
                addon.manifest.catalogs
                    .filterNot { it.type.equals("anime", ignoreCase = true) }
                    .take(12)
                    .map { catalog ->
                        async {
                            val items = enrichCachedRatings(
                                filterItems(addonClient.fetchCatalog(addon, catalog.type, catalog.id), applyKidsFilter)
                            )
                            if (items.isEmpty()) null
                            else CatalogRow(
                                id = "${addon.manifest.id}_${catalog.type}_${catalog.id}",
                                title = catalog.name.ifBlank { "${catalog.type.replaceFirstChar(Char::uppercase)} • ${catalog.id}" },
                                sourceLabel = addon.manifest.name,
                                items = items
                            )
                        }
                    }
            }

        rows += enabledCatalogJobs.awaitAll().filterNotNull()
        rows += csCatalogJob.await().mapNotNull { row ->
            val filtered = filterItems(row.items, applyKidsFilter)
            if (filtered.isEmpty()) null else row.copy(items = filtered)
        }

        val archiveFilms = archiveJob.await()
        if (archiveFilms.isNotEmpty()) {
            rows += CatalogRow(
                id = "archive_free_films",
                title = "Free Public-Domain Films",
                sourceLabel = "Internet Archive",
                items = archiveFilms
            )
        }

        if (rows.isEmpty() && settings.showDemoFallback) {
            rows += CatalogRow(
                id = "sample_open_cinema",
                title = "Open Cinema Showcase (Demo)",
                sourceLabel = "Built-in",
                items = demoItems()
            )
        }

        rows
    }

    suspend fun search(
        query: String,
        settings: AppSettings,
        addons: List<InstalledAddon>,
        isKidsProfile: Boolean = false
    ): List<MediaItem> = coroutineScope {
        if (query.isBlank()) return@coroutineScope emptyList()
        val applyKidsFilter = isKidsProfile || settings.kidsSafeFilter
        val key = effectiveTmdbKey(settings)

        val tmdbJob = async { tmdbClient.search(key, query) }
        val addonJobs = addons
            .filter { it.enabled && it.manifest.supportsResource("catalog") }
            .flatMap { addon ->
                addon.manifest.catalogs
                    .filterNot { it.type.equals("anime", ignoreCase = true) }
                    .take(5)
                    .map { cat ->
                        async { addonClient.fetchCatalog(addon, cat.type, cat.id, searchQuery = query) }
                    }
            }
        val csJob = async {
            runCatching { CsResolver.searchCatalog(csHost, query, settings.disabledCsPluginIds) }.getOrDefault(emptyList())
        }
        val archiveJob = async {
            if (settings.showArchiveFreeFilms && !applyKidsFilter) Archive.films(query) else emptyList()
        }

        val combined = tmdbJob.await() + addonJobs.awaitAll().flatten() + csJob.await() + archiveJob.await()
        enrichCachedRatings(filterItems(combined.distinctBy { it.id }, applyKidsFilter))
    }

    suspend fun loadDetail(
        item: MediaItem,
        settings: AppSettings,
        addons: List<InstalledAddon>
    ): MediaDetail = coroutineScope {
        if (item.isFree || item.id.startsWith("archive:")) {
            return@coroutineScope MediaDetail(
                item = item,
                status = "Public Domain"
            )
        }

        val key = effectiveTmdbKey(settings)
        var resolved: MediaDetail? = null

        if (item.id.startsWith("cs:")) {
            val csDetail = CsResolver.loadDetail(csHost, item.id, item)
            val baseItem = csDetail?.item ?: item
            val matchedTmdb = if (key.isNotBlank()) findBestTmdbMatch(key, baseItem) else null
            val tmdbDetail = if (matchedTmdb?.tmdbId != null) {
                tmdbClient.fetchDetail(key, matchedTmdb.tmdbId, baseItem.type)
            } else null

            resolved = if (csDetail != null || tmdbDetail != null) {
                val mergedItem = baseItem.copy(
                    posterUrl = baseItem.posterUrl ?: tmdbDetail?.item?.posterUrl,
                    backdropUrl = baseItem.backdropUrl ?: tmdbDetail?.item?.backdropUrl ?: baseItem.posterUrl,
                    logoUrl = baseItem.logoUrl ?: tmdbDetail?.item?.logoUrl,
                    overview = baseItem.overview.ifBlank { tmdbDetail?.item?.overview.orEmpty() },
                    year = baseItem.year ?: tmdbDetail?.item?.year,
                    rating = baseItem.rating ?: tmdbDetail?.item?.rating,
                    genres = baseItem.genres.ifEmpty { tmdbDetail?.item?.genres.orEmpty() },
                    imdbId = baseItem.imdbId ?: tmdbDetail?.item?.imdbId,
                    tmdbId = baseItem.tmdbId ?: tmdbDetail?.item?.tmdbId ?: matchedTmdb?.tmdbId
                )
                MediaDetail(
                    item = mergedItem,
                    runtimeMinutes = csDetail?.runtimeMinutes ?: tmdbDetail?.runtimeMinutes,
                    status = csDetail?.status ?: tmdbDetail?.status,
                    trailerUrl = csDetail?.trailerUrl ?: tmdbDetail?.trailerUrl,
                    cast = csDetail?.cast?.takeIf { it.isNotEmpty() } ?: tmdbDetail?.cast.orEmpty(),
                    episodesBySeason = csDetail?.episodesBySeason?.takeIf { it.isNotEmpty() }
                        ?: tmdbDetail?.episodesBySeason.orEmpty()
                )
            } else null
        }

        if (resolved == null && item.tmdbId != null) {
            resolved = tmdbClient.fetchDetail(key, item.tmdbId, item.type)
        }

        val lookupId = item.imdbId ?: item.id
        if (resolved == null && settings.tmdbAutoEnrich && lookupId.startsWith("tt")) {
            val enriched = tmdbClient.fetchDetailByImdbId(key, lookupId, item.type)
            if (enriched != null) {
                resolved = enriched.copy(
                    item = enriched.item.copy(
                        posterUrl = enriched.item.posterUrl ?: item.posterUrl,
                        backdropUrl = enriched.item.backdropUrl ?: item.backdropUrl,
                        logoUrl = enriched.item.logoUrl ?: item.logoUrl
                    )
                )
            }
        }

        if (resolved == null && !item.id.startsWith("cs:")) {
            val metaAddons = addons.filter { it.enabled && it.manifest.supportsResource("meta") }
            for (addon in metaAddons) {
                val detail = addonClient.fetchMeta(addon, item.type.stremioType, lookupId)
                if (detail != null) {
                    resolved = detail.copy(
                        item = detail.item.copy(
                            posterUrl = detail.item.posterUrl ?: item.posterUrl,
                            backdropUrl = detail.item.backdropUrl ?: item.backdropUrl,
                            logoUrl = detail.item.logoUrl ?: item.logoUrl
                        )
                    )
                    break
                }
            }
        }

        // Fallback TMDB title/year match so custom-ID Stremio catalog items get imdbId/tmdbId for ALL addons & CS3
        if ((resolved?.item?.imdbId == null && resolved?.item?.tmdbId == null) && !item.id.startsWith("cs:") && settings.tmdbAutoEnrich && key.isNotBlank()) {
            val baseItem = resolved?.item ?: item
            val matched = findBestTmdbMatch(key, baseItem)
            val tmdbDetail = matched?.tmdbId?.let { tmdbClient.fetchDetail(key, it, baseItem.type) }
            if (tmdbDetail != null) {
                resolved = (resolved ?: MediaDetail(item = baseItem)).copy(
                    item = baseItem.copy(
                        posterUrl = baseItem.posterUrl ?: tmdbDetail.item.posterUrl,
                        backdropUrl = baseItem.backdropUrl ?: tmdbDetail.item.backdropUrl,
                        logoUrl = baseItem.logoUrl ?: tmdbDetail.item.logoUrl,
                        overview = baseItem.overview.ifBlank { tmdbDetail.item.overview },
                        year = baseItem.year ?: tmdbDetail.item.year,
                        rating = baseItem.rating ?: tmdbDetail.item.rating,
                        genres = baseItem.genres.ifEmpty { tmdbDetail.item.genres },
                        imdbId = baseItem.imdbId ?: tmdbDetail.item.imdbId,
                        tmdbId = baseItem.tmdbId ?: tmdbDetail.item.tmdbId
                    ),
                    runtimeMinutes = resolved?.runtimeMinutes ?: tmdbDetail.runtimeMinutes,
                    trailerUrl = resolved?.trailerUrl ?: tmdbDetail.trailerUrl,
                    cast = resolved?.cast?.takeIf { it.isNotEmpty() } ?: tmdbDetail.cast,
                    episodesBySeason = resolved?.episodesBySeason?.takeIf { it.isNotEmpty() } ?: tmdbDetail.episodesBySeason
                )
            }
        }

        val finalDetail = resolved ?: MediaDetail(item = item)
        val liveRating = ImdbRatings.rating(finalDetail.item, key)
        if (liveRating != null && (finalDetail.item.rating ?: 0.0) <= 0.0) {
            finalDetail.copy(item = finalDetail.item.copy(rating = liveRating))
        } else {
            finalDetail
        }
    }

    suspend fun resolveLogoUrl(item: MediaItem, settings: AppSettings): String? {
        item.logoUrl?.takeIf { it.isNotBlank() }?.let { return it }
        val key = effectiveTmdbKey(settings)
        if (item.tmdbId != null && key.isNotBlank()) {
            tmdbClient.fetchLogoUrl(key, item.tmdbId, item.type)?.let { return it }
        }
        val imdb = item.imdbId?.takeIf { it.startsWith("tt") } ?: item.id.takeIf { it.startsWith("tt") }
        if (imdb != null) {
            if (key.isNotBlank()) {
                tmdbClient.fetchDetailByImdbId(key, imdb, item.type)?.item?.logoUrl?.let { return it }
            }
            return "https://images.metahub.space/logo/medium/$imdb/img"
        }
        if (key.isNotBlank()) {
            val matched = findBestTmdbMatch(key, item)
            if (matched?.tmdbId != null) {
                tmdbClient.fetchLogoUrl(key, matched.tmdbId, matched.type)?.let { return it }
            }
        }
        return null
    }

    private suspend fun findBestTmdbMatch(apiKey: String, item: MediaItem): MediaItem? {
        val cleanTitle = item.title.replace(Regex("\\(\\d{4}\\)"), "").trim()
        val hits = tmdbClient.search(apiKey, cleanTitle)
        if (hits.isEmpty()) return null
        val targetNorm = cleanTitle.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        val targetYear = item.year?.take(4)?.toIntOrNull()
        return hits.maxByOrNull { hit ->
            var s = 0
            if (hit.type == item.type) s += 30
            val hitNorm = hit.title.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
            if (hitNorm == targetNorm) s += 50
            else if (hitNorm.contains(targetNorm) || targetNorm.contains(hitNorm)) s += 20
            val hitYear = hit.year?.take(4)?.toIntOrNull()
            if (targetYear != null && hitYear != null) {
                if (targetYear == hitYear) s += 25 else if (kotlin.math.abs(targetYear - hitYear) <= 1) s += 10
            }
            s
        }?.takeIf { candidate ->
            val candNorm = candidate.title.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
            candNorm == targetNorm || candNorm.contains(targetNorm) || targetNorm.contains(candNorm)
        }
    }

    suspend fun fetchStreams(
        item: MediaItem,
        mediaId: String,
        type: MediaType,
        season: Int? = null,
        episode: Int? = null,
        addons: List<InstalledAddon>,
        settings: AppSettings,
        streamLang: StreamLang = StreamLang.of(settings.preferredStreamLangCode),
        directEpisodeDataId: String? = null
    ): Pair<List<StreamSource>, List<SubtitleTrack>> = coroutineScope {
        val baseStremioId = when {
            !item.imdbId.isNullOrBlank() -> item.imdbId
            item.tmdbId != null -> "tmdb:${item.tmdbId}"
            mediaId.startsWith("cs:") || mediaId.startsWith("csep:") -> null
            else -> mediaId.let { raw ->
                val parts = raw.split(':')
                if (parts.size >= 3 && parts.last().toIntOrNull() != null && parts[parts.lastIndex - 1].toIntOrNull() != null) {
                    parts.dropLast(2).joinToString(":")
                } else {
                    raw
                }
            }
        }
        val streamId = baseStremioId?.let { base ->
            if (type == MediaType.SERIES && season != null && episode != null) "$base:$season:$episode" else base
        }

        if (item.isFree || mediaId.startsWith("archive:")) {
            val freeStream = Archive.streamFor(mediaId)
            return@coroutineScope listOfNotNull(freeStream) to emptyList()
        }

        val effectiveKey = effectiveTmdbKey(settings)
        val yearInt = item.year?.take(4)?.toIntOrNull()
        val csQuery = CsQuery(
            name = item.title,
            year = yearInt,
            kind = if (type == MediaType.SERIES) "series" else "movie",
            season = season ?: 1,
            episode = episode ?: 1
        )

        val streamAddons = addons.filter { it.enabled && it.manifest.supportsResource("stream") }
        val subtitleAddons = addons.filter { it.enabled && it.manifest.supportsResource("subtitles") }

        val stremioJob = async {
            if (streamId.isNullOrBlank()) return@async emptyList()
            streamAddons.map { addon ->
                async {
                    val t0 = SystemClock.elapsedRealtime()
                    val list = addonClient.fetchStreams(addon, type.stremioType, streamId)
                    val ms = SystemClock.elapsedRealtime() - t0
                    SourceHealth.recordFetch(
                        addon.manifest.name,
                        if (list.isNotEmpty()) SourceHealth.Fetch.OK else SourceHealth.Fetch.EMPTY,
                        ms
                    )
                    list
                }
            }.awaitAll().flatten()
        }

        val csJob = async {
            runCatching {
                CsResolver.streams(
                    host = csHost,
                    q = csQuery,
                    disabledPluginKeys = settings.disabledCsPluginIds,
                    directMediaId = item.id.takeIf { it.startsWith("cs:") },
                    directEpisodeDataId = directEpisodeDataId?.takeIf { it.startsWith("csep:") },
                    directSourceData = item.sourceBase.takeIf { it.isNotBlank() && item.id.startsWith("cs:") }
                ).toList().flatten()
            }.getOrDefault(emptyList())
        }

        val nuvioJob = async {
            runCatching {
                NuvioResolver.streams(
                    appContext,
                    nuvioHost,
                    effectiveKey,
                    baseStremioId ?: mediaId,
                    item.tmdbId,
                    csQuery
                ).toList().flatten()
            }.getOrDefault(emptyList())
        }

        val subtitleJob = async {
            if (streamId.isNullOrBlank()) return@async emptyList()
            subtitleAddons.map { addon ->
                async { addonClient.fetchSubtitles(addon, type.stremioType, streamId) }
            }.awaitAll().flatten()
        }

        val combinedStreams = mutableListOf<StreamSource>()
        combinedStreams += stremioJob.await()
        combinedStreams += csJob.await()
        combinedStreams += nuvioJob.await()
        demoStreamFor(mediaId)?.let { combinedStreams.add(it) }

        val deduped = combinedStreams
            .distinctBy { it.url }
            .filter { settings.allowTorrentStreams || (!it.isTorrent && !it.url.startsWith("magnet:", true)) }
            .let { list ->
                if (streamLang == StreamLang.ANY) list
                else list.filter { streamLang.matches(it, item.title) }.ifEmpty { list }
            }

        val ranked = if (settings.autoSortStreamsByQuality) {
            StreamRank.rank(deduped, RankOpts(maxQuality = settings.maxStreamQualityCap, allowTorrent = settings.allowTorrentStreams))
        } else {
            deduped
        }

        val embeddedSubs = ranked.flatMap { it.subtitles }
        val allSubs = (embeddedSubs + subtitleJob.await()).distinctBy { it.url }

        ranked to allSubs
    }

    suspend fun resolveBestStream(ranked: List<StreamSource>): StreamSource? {
        val candidates = ranked.filter { !it.isExternal }
        for (candidate in candidates.take(6)) {
            if (candidate.isTorrent || candidate.url.startsWith("magnet:", true)) {
                return candidate
            }
            if (StreamProbe.ok(candidate)) {
                return candidate
            }
        }
        return candidates.firstOrNull()
    }

    suspend fun searchOpenSubtitles(
        item: MediaItem,
        season: Int?,
        episode: Int?,
        settings: AppSettings
    ): List<OsSubtitle> = softCall {
        val imdb = item.imdbId?.takeIf { it.startsWith("tt") } ?: item.id.takeIf { it.startsWith("tt") }?.substringBefore(':')
        val langs = settings.openSubtitlesLanguages
            .split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .ifEmpty { listOf("en") }
        OpenSubtitles.search(
            OsQuery(
                imdbId = imdb,
                title = item.title,
                year = item.year?.take(4)?.toIntOrNull(),
                season = season,
                episode = episode,
                isEpisode = item.type == MediaType.SERIES && episode != null
            ),
            languages = langs,
            includeHearingImpaired = settings.openSubtitlesIncludeHi
        )
    }.orEmpty()

    suspend fun downloadOpenSubtitle(sub: OsSubtitle): Result<SubtitleTrack> = runCatching {
        OpenSubtitles.download(sub)
    }

    suspend fun loadSkipSegments(
        imdbId: String?,
        tmdbId: Int?,
        season: Int?,
        episode: Int?,
        durationMs: Long
    ): List<SkipSegment> = SkipTimes.forSeriesPlayback(imdbId, tmdbId, season, episode, durationMs)

    suspend fun resolveYoutubeTrailer(urlOrId: String): YouTubeTrailer.Source? =
        YouTubeTrailer.resolve(urlOrId)

    suspend fun loadLanguageDiscoveryRow(lang: DiscoveryFeeds.LangFeed, settings: AppSettings): CatalogRow =
        DiscoveryFeeds.loadLanguageCatalog(lang, effectiveTmdbKey(settings), settings.includeAdultContent)

    suspend fun loadGenreDiscoveryRow(genre: DiscoveryFeeds.GenreFeed, settings: AppSettings): CatalogRow =
        DiscoveryFeeds.loadGenreCatalog(genre, effectiveTmdbKey(settings), settings.includeAdultContent)

    // Stremio, CloudStream, Nuvio Repo & Plugin Management
    suspend fun installAddon(manifestUrl: String): Result<InstalledAddon> {
        val normalized = StremioAddonClient.normalizeManifestUrl(manifestUrl)
        return addonClient.fetchManifest(normalized).map { manifest: StremioManifest ->
            InstalledAddon(manifestUrl = normalized, manifest = manifest, enabled = true)
        }
    }

    suspend fun resolveCsRepo(input: String): Result<InstalledCsRepo> = runCatching {
        CloudstreamRepos.resolve(input)
    }

    suspend fun listCsPlugins(repo: InstalledCsRepo): List<CsPluginInfo> =
        softCall { CloudstreamRepos.plugins(repo) }.orEmpty()

    suspend fun installCsPlugin(plugin: CsPluginInfo, repoUrl: String): Result<Int> = runCatching {
        csHost.install(plugin, repoUrl)
    }

    fun uninstallCsPlugin(plugin: CsPluginInfo, repoUrl: String) = csHost.uninstall(plugin, repoUrl)

    fun csPluginKey(plugin: CsPluginInfo, repoUrl: String): String = csHost.keyFor(plugin, repoUrl)

    fun hasCsPluginSettings(plugin: CsPluginInfo, repoUrl: String): Boolean = csHost.hasSettings(plugin, repoUrl)

    fun openCsPluginSettings(plugin: CsPluginInfo, repoUrl: String, context: android.content.Context): Boolean =
        csHost.openPluginSettings(plugin, repoUrl, context)

    suspend fun resolveNuvioRepo(input: String): Result<InstalledNuvioRepo> = runCatching {
        NuvioRepos.resolve(input)
    }

    suspend fun listNuvioScrapers(repo: InstalledNuvioRepo): List<NuvioScraperInfo> =
        softCall { NuvioRepos.scrapers(repo) }.orEmpty()

    suspend fun installNuvioScraper(scraper: NuvioScraperInfo, repoUrl: String): Result<Unit> = runCatching {
        nuvioHost.install(scraper, repoUrl)
    }

    fun uninstallNuvioScraper(scraper: NuvioScraperInfo, repoUrl: String) = nuvioHost.uninstall(scraper, repoUrl)

    suspend fun loadPersonDetail(apiKey: String, personId: Int): PersonDetail? {
        return tmdbClient.fetchPersonDetail(apiKey.ifBlank { Http.DEFAULT_TMDB_KEY }, personId)
    }

    private fun enrichCachedRatings(items: List<MediaItem>): List<MediaItem> = items.map { item ->
        val cached = ImdbRatings.cached(item)
        if (cached != null && (item.rating ?: 0.0) <= 0.0) item.copy(rating = cached) else item
    }

    private fun filterItems(items: List<MediaItem>, kidsOnly: Boolean): List<MediaItem> {
        if (!kidsOnly) return items
        val blocked = setOf("Horror", "Thriller", "Crime", "Adult")
        return items.filter { item ->
            item.genres.isEmpty() || item.genres.none { g -> blocked.any { it.equals(g, ignoreCase = true) } }
        }
    }

    private fun demoItems(): List<MediaItem> = listOf(
        MediaItem(
            id = "demo:big_buck_bunny",
            title = "Big Buck Bunny",
            type = MediaType.MOVIE,
            posterUrl = "https://peach.blender.org/wp-content/uploads/title_anouncement.jpg?x11217",
            backdropUrl = "https://peach.blender.org/wp-content/uploads/bbb-splash.png",
            overview = "A giant rabbit with a heart bigger than himself confronts three mischievous rodents in this Blender Foundation open movie.",
            year = "2008",
            rating = 7.4,
            genres = listOf("Animation", "Comedy", "Short")
        ),
        MediaItem(
            id = "demo:sintel",
            title = "Sintel",
            type = MediaType.MOVIE,
            posterUrl = "https://durian.blender.org/wp-content/uploads/2010/06/sintel_poster.jpg",
            backdropUrl = "https://durian.blender.org/wp-content/uploads/2010/09/sintel_trailer_1080p.jpg",
            overview = "A lonely young woman helps and befriends a dragon she names Scales, embarking on a perilous journey when he is taken.",
            year = "2010",
            rating = 7.8,
            genres = listOf("Fantasy", "Adventure", "Animation")
        ),
        MediaItem(
            id = "demo:tears_of_steel",
            title = "Tears of Steel",
            type = MediaType.MOVIE,
            posterUrl = "https://mango.blender.org/wp-content/uploads/2012/09/ToS_poster.jpg",
            backdropUrl = "https://mango.blender.org/wp-content/uploads/2012/05/01_thom_celia_bridge.jpg",
            overview = "In a dystopian Amsterdam, warriors and scientists gather at Oude Kerk to recreate a crucial memory and save the world from robots.",
            year = "2012",
            rating = 6.9,
            genres = listOf("Sci-Fi", "Action")
        )
    )

    private fun demoStreamFor(mediaId: String): StreamSource? = when (mediaId) {
        "demo:big_buck_bunny" -> StreamSource(
            title = "Big Buck Bunny • 1080p MP4 (Open Movie)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            addonName = "Built-in Demo",
            quality = "1080p",
            description = "Direct MP4 stream (Creative Commons)",
            qualityInt = 1080
        )
        "demo:sintel" -> StreamSource(
            title = "Sintel • HLS Adaptive Stream (Open Movie)",
            url = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8",
            addonName = "Built-in Demo",
            quality = "1080p",
            description = "HLS .m3u8 adaptive stream with multi-audio/subtitles",
            qualityInt = 1080
        )
        "demo:tears_of_steel" -> StreamSource(
            title = "Tears of Steel • 1080p MP4 (Open Movie)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            addonName = "Built-in Demo",
            quality = "1080p",
            description = "Direct MP4 stream (Creative Commons)",
            qualityInt = 1080
        )
        else -> null
    }
}
