package com.zuuvio.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class MediaType(val stremioType: String, val label: String) {
    MOVIE("movie", "Movie"),
    SERIES("series", "Series"),
    ANIME("anime", "Anime");

    companion object {
        fun fromStremioType(value: String): MediaType {
            return when (value.lowercase()) {
                "series", "tv" -> SERIES
                "anime" -> ANIME
                else -> MOVIE
            }
        }
    }
}

@Serializable
data class MediaItem(
    val id: String,
    val title: String,
    val type: MediaType,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String = "",
    val year: String? = null,
    val rating: Double? = null,
    val genres: List<String> = emptyList(),
    val imdbId: String? = null,
    val tmdbId: Int? = null
)

@Serializable
data class CastMember(
    val name: String,
    val character: String = "",
    val profileUrl: String? = null,
    val tmdbPersonId: Int? = null
)

@Serializable
data class PersonDetail(
    val id: Int,
    val name: String,
    val biography: String = "",
    val birthday: String? = null,
    val placeOfBirth: String? = null,
    val profileUrl: String? = null,
    val knownFor: List<MediaItem> = emptyList()
)

@Serializable
data class Episode(
    val id: String,
    val season: Int,
    val number: Int,
    val title: String,
    val overview: String = "",
    val thumbnailUrl: String? = null,
    val released: String? = null
)

@Serializable
data class MediaDetail(
    val item: MediaItem,
    val runtimeMinutes: Int? = null,
    val status: String? = null,
    val trailerUrl: String? = null,
    val cast: List<CastMember> = emptyList(),
    val episodesBySeason: Map<Int, List<Episode>> = emptyMap()
)

@Serializable
data class SubtitleTrack(
    val id: String,
    val url: String,
    val lang: String,
    val label: String = lang
)

@Serializable
data class StreamSource(
    val title: String,
    val url: String,
    val addonName: String,
    val quality: String = "HD",
    val description: String = "",
    val isExternal: Boolean = false,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<SubtitleTrack> = emptyList()
)

@Serializable
data class CatalogRow(
    val id: String,
    val title: String,
    val sourceLabel: String,
    val items: List<MediaItem>
)

@Serializable
data class WatchProgress(
    val mediaId: String,
    val type: MediaType,
    val title: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val streamUrl: String? = null,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

@Serializable
data class CustomCollection(
    val id: String,
    val name: String,
    val emoji: String = "📁",
    val items: List<MediaItem> = emptyList()
)

@Serializable
data class DownloadEntry(
    val downloadId: Long,
    val mediaId: String,
    val title: String,
    val subtitle: String = "",
    val url: String,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val type: MediaType = MediaType.MOVIE,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
