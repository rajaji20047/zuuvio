package com.zuuvio.app.data

import com.zuuvio.app.data.remote.StremioAddonClient
import com.zuuvio.app.data.remote.TmdbClient
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.InstalledAddon
import com.zuuvio.app.model.MediaDetail
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.PersonDetail
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.model.StremioManifest
import com.zuuvio.app.model.SubtitleTrack
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class MediaRepository(
    private val tmdbClient: TmdbClient,
    private val addonClient: StremioAddonClient
) {
    suspend fun loadHomeCatalogs(
        settings: AppSettings,
        addons: List<InstalledAddon>,
        isKidsProfile: Boolean = false
    ): List<CatalogRow> = coroutineScope {
        val rows = mutableListOf<CatalogRow>()
        val applyKidsFilter = isKidsProfile || settings.kidsSafeFilter

        if (settings.tmdbApiKey.isNotBlank()) {
            val tmdbTrendingMovies = async { tmdbClient.fetchTrending(settings.tmdbApiKey, "movie") }
            val tmdbTrendingSeries = async { tmdbClient.fetchTrending(settings.tmdbApiKey, "tv") }
            val tmdbPopularMovies = async { tmdbClient.fetchPopular(settings.tmdbApiKey, "movie") }

            val mTrending = filterItems(tmdbTrendingMovies.await(), applyKidsFilter)
            val sTrending = filterItems(tmdbTrendingSeries.await(), applyKidsFilter)
            val mPopular = filterItems(tmdbPopularMovies.await(), applyKidsFilter)

            if (mTrending.isNotEmpty()) rows += CatalogRow("tmdb_trending_movie", "Trending Movies", "TMDB", mTrending)
            if (sTrending.isNotEmpty()) rows += CatalogRow("tmdb_trending_tv", "Trending Series", "TMDB", sTrending)
            if (mPopular.isNotEmpty()) rows += CatalogRow("tmdb_popular_movie", "Popular Movies", "TMDB", mPopular)
        }

        val enabledCatalogJobs = addons
            .filter { it.enabled && it.manifest.supportsResource("catalog") }
            .flatMap { addon ->
                addon.manifest.catalogs.take(3).map { catalog ->
                    async {
                        val items = filterItems(addonClient.fetchCatalog(addon, catalog.type, catalog.id), applyKidsFilter)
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

        val tmdbJob = async {
            if (settings.tmdbApiKey.isNotBlank()) tmdbClient.search(settings.tmdbApiKey, query)
            else emptyList()
        }

        val addonJobs = addons
            .filter { it.enabled && it.manifest.supportsResource("catalog") }
            .flatMap { addon ->
                addon.manifest.catalogs.take(2).map { cat ->
                    async { addonClient.fetchCatalog(addon, cat.type, cat.id, searchQuery = query) }
                }
            }

        val combined = tmdbJob.await() + addonJobs.awaitAll().flatten()
        filterItems(combined.distinctBy { it.id }, applyKidsFilter)
    }

    suspend fun loadDetail(
        item: MediaItem,
        settings: AppSettings,
        addons: List<InstalledAddon>
    ): MediaDetail = coroutineScope {
        // 1. Direct TMDB lookup when tmdbId & key exist
        if (item.tmdbId != null && settings.tmdbApiKey.isNotBlank()) {
            val tmdbDetail = tmdbClient.fetchDetail(settings.tmdbApiKey, item.tmdbId, item.type)
            if (tmdbDetail != null) return@coroutineScope tmdbDetail
        }

        // 2. TMDB Auto-Enrichment for IMDb-backed addon items
        val lookupId = item.imdbId ?: item.id
        if (settings.tmdbAutoEnrich && settings.tmdbApiKey.isNotBlank() && lookupId.startsWith("tt")) {
            val enriched = tmdbClient.fetchDetailByImdbId(settings.tmdbApiKey, lookupId, item.type)
            if (enriched != null) {
                return@coroutineScope enriched.copy(
                    item = enriched.item.copy(
                        posterUrl = enriched.item.posterUrl ?: item.posterUrl,
                        backdropUrl = enriched.item.backdropUrl ?: item.backdropUrl
                    )
                )
            }
        }

        // 3. Fallback to enabled meta addons
        val metaAddons = addons.filter { it.enabled && it.manifest.supportsResource("meta") }
        for (addon in metaAddons) {
            val detail = addonClient.fetchMeta(addon, item.type.stremioType, lookupId)
            if (detail != null) {
                return@coroutineScope detail.copy(
                    item = detail.item.copy(
                        posterUrl = detail.item.posterUrl ?: item.posterUrl,
                        backdropUrl = detail.item.backdropUrl ?: item.backdropUrl
                    )
                )
            }
        }

        MediaDetail(item = item)
    }

    suspend fun fetchStreams(
        mediaId: String,
        type: MediaType,
        season: Int? = null,
        episode: Int? = null,
        addons: List<InstalledAddon>,
        preferredQuality: String = "1080p",
        autoSortByQuality: Boolean = true
    ): Pair<List<StreamSource>, List<SubtitleTrack>> = coroutineScope {
        val streamId = if (type == MediaType.SERIES && season != null && episode != null) {
            val base = mediaId.substringBefore(":")
            "$base:$season:$episode"
        } else {
            mediaId
        }

        val streamAddons = addons.filter { it.enabled && it.manifest.supportsResource("stream") }
        val subtitleAddons = addons.filter { it.enabled && it.manifest.supportsResource("subtitles") }

        val streamJobs = streamAddons.map { addon ->
            async { addonClient.fetchStreams(addon, type.stremioType, streamId) }
        }
        val subtitleJobs = subtitleAddons.map { addon ->
            async { addonClient.fetchSubtitles(addon, type.stremioType, streamId) }
        }

        val streams = streamJobs.awaitAll().flatten().toMutableList()
        val subtitles = subtitleJobs.awaitAll().flatten()

        demoStreamFor(mediaId)?.let { streams.add(it) }

        val deduped = streams.distinctBy { it.url }
        val finalStreams = if (autoSortByQuality) {
            deduped.sortedByDescending { stream ->
                when {
                    stream.quality.equals(preferredQuality, ignoreCase = true) -> 100
                    stream.quality == "4K" -> 80
                    stream.quality == "1080p" -> 60
                    stream.quality == "720p" -> 40
                    else -> 20
                }
            }
        } else {
            deduped
        }

        finalStreams to subtitles.distinctBy { it.url }
    }

    suspend fun installAddon(manifestUrl: String): Result<InstalledAddon> {
        val normalized = StremioAddonClient.normalizeManifestUrl(manifestUrl)
        return addonClient.fetchManifest(normalized).map { manifest: StremioManifest ->
            InstalledAddon(manifestUrl = normalized, manifest = manifest, enabled = true)
        }
    }

    suspend fun loadPersonDetail(apiKey: String, personId: Int): PersonDetail? {
        return tmdbClient.fetchPersonDetail(apiKey, personId)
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
            description = "Direct MP4 stream (Creative Commons)"
        )
        "demo:sintel" -> StreamSource(
            title = "Sintel • HLS Adaptive Stream (Open Movie)",
            url = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8",
            addonName = "Built-in Demo",
            quality = "1080p",
            description = "HLS .m3u8 adaptive stream with multi-audio/subtitles"
        )
        "demo:tears_of_steel" -> StreamSource(
            title = "Tears of Steel • 1080p MP4 (Open Movie)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            addonName = "Built-in Demo",
            quality = "1080p",
            description = "Direct MP4 stream (Creative Commons)"
        )
        else -> null
    }
}
