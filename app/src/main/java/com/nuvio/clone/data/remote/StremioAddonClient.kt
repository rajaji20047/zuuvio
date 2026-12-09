package com.nuvio.clone.data.remote

import com.nuvio.clone.model.CastMember
import com.nuvio.clone.model.Episode
import com.nuvio.clone.model.InstalledAddon
import com.nuvio.clone.model.MediaDetail
import com.nuvio.clone.model.MediaItem
import com.nuvio.clone.model.MediaType
import com.nuvio.clone.model.StreamSource
import com.nuvio.clone.model.StremioCatalogResponse
import com.nuvio.clone.model.StremioManifest
import com.nuvio.clone.model.StremioMetaPreview
import com.nuvio.clone.model.StremioMetaResponse
import com.nuvio.clone.model.StremioStreamResponse
import com.nuvio.clone.model.StremioSubtitlesResponse
import com.nuvio.clone.model.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

/**
 * Client for the Stremio HTTP Addon Protocol:
 * - /manifest.json
 * - /catalog/{type}/{id}.json and /catalog/{type}/{id}/search={query}.json
 * - /meta/{type}/{id}.json
 * - /stream/{type}/{id}.json
 * - /subtitles/{type}/{id}.json
 */
class StremioAddonClient(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    suspend fun fetchManifest(manifestUrl: String): Result<StremioManifest> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = normalizeManifestUrl(manifestUrl)
            val body = getString(normalizedUrl)
            json.decodeFromString<StremioManifest>(body)
        }
    }

    suspend fun fetchCatalog(
        addon: InstalledAddon,
        type: String,
        catalogId: String,
        searchQuery: String? = null
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val url = if (!searchQuery.isNullOrBlank()) {
                val encoded = URLEncoder.encode(searchQuery.trim(), "UTF-8").replace("+", "%20")
                "${addon.baseUrl}/catalog/$type/$catalogId/search=$encoded.json"
            } else {
                "${addon.baseUrl}/catalog/$type/$catalogId.json"
            }
            val body = getString(url)
            val parsed = json.decodeFromString<StremioCatalogResponse>(body)
            parsed.metas.map { it.toMediaItem() }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchMeta(
        addon: InstalledAddon,
        type: String,
        id: String
    ): MediaDetail? = withContext(Dispatchers.IO) {
        runCatching {
            val encodedId = URLEncoder.encode(id, "UTF-8")
            val url = "${addon.baseUrl}/meta/$type/$encodedId.json"
            val body = getString(url)
            val meta = json.decodeFromString<StremioMetaResponse>(body).meta ?: return@runCatching null
            val item = MediaItem(
                id = meta.id,
                title = meta.name,
                type = MediaType.fromStremioType(meta.type),
                posterUrl = meta.poster,
                backdropUrl = meta.background ?: meta.poster,
                overview = meta.description.orEmpty(),
                year = meta.releaseInfo?.take(4),
                rating = meta.imdbRating?.toDoubleOrNull(),
                genres = meta.genres,
                imdbId = meta.id.takeIf { it.startsWith("tt") }
            )
            val episodesBySeason = meta.videos
                .filter { (it.season ?: 0) >= 0 && (it.episode ?: 0) > 0 }
                .map { video ->
                    Episode(
                        id = video.id.ifBlank { "${meta.id}:${video.season ?: 1}:${video.episode ?: 1}" },
                        season = video.season ?: 1,
                        number = video.episode ?: 1,
                        title = video.name ?: video.title ?: "Episode ${video.episode ?: 1}",
                        overview = video.overview.orEmpty(),
                        thumbnailUrl = video.thumbnail,
                        released = video.released
                    )
                }
                .groupBy { it.season }
                .mapValues { (_, list) -> list.sortedBy { it.number } }

            MediaDetail(
                item = item,
                runtimeMinutes = meta.runtime?.filter { it.isDigit() }?.toIntOrNull(),
                cast = meta.cast.map { CastMember(name = it) },
                episodesBySeason = episodesBySeason
            )
        }.getOrNull()
    }

    suspend fun fetchStreams(
        addon: InstalledAddon,
        type: String,
        id: String
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedId = URLEncoder.encode(id, "UTF-8")
            val url = "${addon.baseUrl}/stream/$type/$encodedId.json"
            val body = getString(url)
            val parsed = json.decodeFromString<StremioStreamResponse>(body)
            parsed.streams.mapNotNull { dto ->
                val playUrl = dto.url ?: dto.externalUrl ?: return@mapNotNull null
                val rawTitle = dto.title ?: dto.name ?: "Stream"
                val detectedQuality = extractQuality(rawTitle + " " + dto.description.orEmpty())
                StreamSource(
                    title = dto.name?.takeIf { it.isNotBlank() } ?: rawTitle.lineSequence().firstOrNull().orEmpty(),
                    url = playUrl,
                    addonName = addon.manifest.name,
                    quality = detectedQuality,
                    description = dto.description ?: dto.title.orEmpty(),
                    isExternal = dto.url == null && dto.externalUrl != null,
                    headers = dto.behaviorHints?.proxyHeaders?.request.orEmpty(),
                    subtitles = dto.subtitles.filter { it.url.isNotBlank() }.map {
                        SubtitleTrack(id = it.id, url = it.url, lang = it.lang, label = it.lang.uppercase())
                    }
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchSubtitles(
        addon: InstalledAddon,
        type: String,
        id: String
    ): List<SubtitleTrack> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedId = URLEncoder.encode(id, "UTF-8")
            val url = "${addon.baseUrl}/subtitles/$type/$encodedId.json"
            val body = getString(url)
            val parsed = json.decodeFromString<StremioSubtitlesResponse>(body)
            parsed.subtitles.filter { it.url.isNotBlank() }.map {
                SubtitleTrack(id = it.id, url = it.url, lang = it.lang, label = it.lang.uppercase())
            }
        }.getOrDefault(emptyList())
    }

    private fun getString(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NuvioClone/1.0 (Android)")
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code} for $url")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun StremioMetaPreview.toMediaItem(): MediaItem = MediaItem(
        id = id,
        title = name,
        type = MediaType.fromStremioType(type),
        posterUrl = poster,
        backdropUrl = background ?: poster,
        overview = description.orEmpty(),
        year = releaseInfo?.take(4),
        rating = imdbRating?.toDoubleOrNull(),
        genres = genres,
        imdbId = id.takeIf { it.startsWith("tt") }
    )

    companion object {
        fun normalizeManifestUrl(input: String): String {
            val trimmed = input.trim().replace("stremio://", "https://")
            return if (trimmed.endsWith("/manifest.json")) trimmed else "${trimmed.trimEnd('/')}/manifest.json"
        }

        private fun extractQuality(text: String): String {
            val upper = text.uppercase()
            return when {
                "2160P" in upper || "4K" in upper || "UHD" in upper -> "4K"
                "1080P" in upper -> "1080p"
                "720P" in upper -> "720p"
                "480P" in upper -> "480p"
                else -> "HD"
            }
        }
    }
}
