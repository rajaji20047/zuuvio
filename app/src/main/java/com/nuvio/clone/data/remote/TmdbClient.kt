package com.nuvio.clone.data.remote

import com.nuvio.clone.model.CastMember
import com.nuvio.clone.model.Episode
import com.nuvio.clone.model.MediaDetail
import com.nuvio.clone.model.MediaItem
import com.nuvio.clone.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

@Serializable
private data class TmdbFindResponse(
    @SerialName("movie_results") val movieResults: List<TmdbMediaDto> = emptyList(),
    @SerialName("tv_results") val tvResults: List<TmdbMediaDto> = emptyList()
)

@Serializable
private data class TmdbPagedResponse(
    val results: List<TmdbMediaDto> = emptyList()
)

@Serializable
private data class TmdbMediaDto(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("media_type") val mediaType: String? = null
)

@Serializable
private data class TmdbGenreDto(val id: Int, val name: String)

@Serializable
private data class TmdbCastDto(
    val name: String,
    val character: String = "",
    @SerialName("profile_path") val profilePath: String? = null
)

@Serializable
private data class TmdbCreditsDto(val cast: List<TmdbCastDto> = emptyList())

@Serializable
private data class TmdbExternalIdsDto(
    @SerialName("imdb_id") val imdbId: String? = null
)

@Serializable
private data class TmdbVideoDto(
    val key: String = "",
    val site: String = "",
    val type: String = ""
)

@Serializable
private data class TmdbVideosDto(val results: List<TmdbVideoDto> = emptyList())

@Serializable
private data class TmdbSeasonSummaryDto(
    @SerialName("season_number") val seasonNumber: Int = 1
)

@Serializable
private data class TmdbDetailDto(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    val overview: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    val runtime: Int? = null,
    val status: String? = null,
    val genres: List<TmdbGenreDto> = emptyList(),
    val credits: TmdbCreditsDto? = null,
    val videos: TmdbVideosDto? = null,
    @SerialName("external_ids") val externalIds: TmdbExternalIdsDto? = null,
    val seasons: List<TmdbSeasonSummaryDto> = emptyList()
)

@Serializable
private data class TmdbEpisodeDto(
    @SerialName("episode_number") val episodeNumber: Int,
    val name: String = "",
    val overview: String = "",
    @SerialName("still_path") val stillPath: String? = null,
    @SerialName("air_date") val airDate: String? = null
)

@Serializable
private data class TmdbSeasonDetailDto(
    @SerialName("season_number") val seasonNumber: Int,
    val episodes: List<TmdbEpisodeDto> = emptyList()
)

class TmdbClient(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    suspend fun fetchTrending(apiKey: String, mediaType: String): List<MediaItem> =
        fetchList("https://api.themoviedb.org/3/trending/$mediaType/week?api_key=$apiKey", mediaType)

    suspend fun fetchPopular(apiKey: String, mediaType: String): List<MediaItem> {
        val path = if (mediaType == "tv") "tv/popular" else "movie/popular"
        return fetchList("https://api.themoviedb.org/3/$path?api_key=$apiKey", mediaType)
    }

    suspend fun search(apiKey: String, query: String): List<MediaItem> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || query.isBlank()) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val body = getString("https://api.themoviedb.org/3/search/multi?api_key=$apiKey&query=$encoded")
            json.decodeFromString<TmdbPagedResponse>(body).results
                .filter { it.mediaType == "movie" || it.mediaType == "tv" }
                .map { it.toMediaItem(it.mediaType ?: "movie") }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchDetailByImdbId(apiKey: String, imdbId: String, type: MediaType): MediaDetail? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || !imdbId.startsWith("tt")) return@withContext null
        runCatching {
            val body = getString("https://api.themoviedb.org/3/find/$imdbId?api_key=$apiKey&external_source=imdb_id")
            val found = json.decodeFromString<TmdbFindResponse>(body)
            val tmdbMatch = if (type == MediaType.SERIES) {
                found.tvResults.firstOrNull() ?: found.movieResults.firstOrNull()
            } else {
                found.movieResults.firstOrNull() ?: found.tvResults.firstOrNull()
            } ?: return@withContext null
            fetchDetail(apiKey, tmdbMatch.id, type)
        }.getOrNull()
    }

    suspend fun fetchDetail(apiKey: String, tmdbId: Int, type: MediaType): MediaDetail? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext null
        runCatching {
            val endpointType = if (type == MediaType.SERIES) "tv" else "movie"
            val url = "https://api.themoviedb.org/3/$endpointType/$tmdbId?api_key=$apiKey&append_to_response=credits,videos,external_ids"
            val detail = json.decodeFromString<TmdbDetailDto>(getString(url))
            val imdbId = detail.externalIds?.imdbId
            val item = MediaItem(
                id = imdbId ?: "tmdb:$tmdbId",
                title = detail.title ?: detail.name ?: "Untitled",
                type = type,
                posterUrl = detail.posterPath?.let { "$IMAGE_W500$it" },
                backdropUrl = detail.backdropPath?.let { "$IMAGE_ORIGINAL$it" },
                overview = detail.overview,
                year = (detail.releaseDate ?: detail.firstAirDate)?.take(4),
                rating = detail.voteAverage,
                genres = detail.genres.map { it.name },
                imdbId = imdbId,
                tmdbId = detail.id
            )
            val trailer = detail.videos?.results
                ?.firstOrNull { it.site.equals("YouTube", true) && it.type.equals("Trailer", true) }
                ?.let { "https://www.youtube.com/watch?v=${it.key}" }

            val episodesBySeason = if (type == MediaType.SERIES) {
                val validSeasons = detail.seasons.filter { it.seasonNumber > 0 }.take(12)
                validSeasons.associate { s ->
                    s.seasonNumber to fetchSeasonEpisodes(apiKey, tmdbId, imdbId ?: "tmdb:$tmdbId", s.seasonNumber)
                }
            } else {
                emptyMap()
            }

            MediaDetail(
                item = item,
                runtimeMinutes = detail.runtime,
                status = detail.status,
                trailerUrl = trailer,
                cast = detail.credits?.cast?.take(15)?.map {
                    CastMember(
                        name = it.name,
                        character = it.character,
                        profileUrl = it.profilePath?.let { p -> "$IMAGE_W500$p" }
                    )
                }.orEmpty(),
                episodesBySeason = episodesBySeason
            )
        }.getOrNull()
    }

    private suspend fun fetchSeasonEpisodes(
        apiKey: String,
        tmdbId: Int,
        seriesId: String,
        seasonNumber: Int
    ): List<Episode> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.themoviedb.org/3/tv/$tmdbId/season/$seasonNumber?api_key=$apiKey"
            val dto = json.decodeFromString<TmdbSeasonDetailDto>(getString(url))
            dto.episodes.map { ep ->
                Episode(
                    id = "$seriesId:$seasonNumber:${ep.episodeNumber}",
                    season = seasonNumber,
                    number = ep.episodeNumber,
                    title = ep.name.ifBlank { "Episode ${ep.episodeNumber}" },
                    overview = ep.overview,
                    thumbnailUrl = ep.stillPath?.let { "$IMAGE_W500$it" },
                    released = ep.airDate
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchList(url: String, mediaType: String): List<MediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val body = getString(url)
            json.decodeFromString<TmdbPagedResponse>(body).results.map { it.toMediaItem(mediaType) }
        }.getOrDefault(emptyList())
    }

    private fun getString(url: String): String {
        val request = Request.Builder().url(url).build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("TMDB HTTP ${response.code}")
            return response.body?.string().orEmpty()
        }
    }

    private fun TmdbMediaDto.toMediaItem(fallbackType: String): MediaItem {
        val resolvedType = if (fallbackType == "tv") MediaType.SERIES else MediaType.MOVIE
        return MediaItem(
            id = "tmdb:$id",
            title = title ?: name ?: "Untitled",
            type = resolvedType,
            posterUrl = posterPath?.let { "$IMAGE_W500$it" },
            backdropUrl = backdropPath?.let { "$IMAGE_ORIGINAL$it" },
            overview = overview,
            year = (releaseDate ?: firstAirDate)?.take(4),
            rating = voteAverage,
            tmdbId = id
        )
    }

    companion object {
        private const val IMAGE_W500 = "https://image.tmdb.org/t/p/w500"
        private const val IMAGE_ORIGINAL = "https://image.tmdb.org/t/p/original"
    }
}
