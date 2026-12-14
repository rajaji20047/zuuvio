package com.zuuvio.app.data.reikai

import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject

/**
 * Regional cinema (Bollywood, South Indian, Korean, etc.) and TMDB movie genre discovery feeds (skipping anime/manga).
 */
object DiscoveryFeeds {
    data class LangFeed(val name: String, val code: String, val blurb: String)
    data class GenreFeed(val name: String, val id: Int)

    val languages = listOf(
        LangFeed("Bollywood", "hi", "Hindi movies & series"),
        LangFeed("South Indian", "south", "Telugu • Tamil • Malayalam • Kannada"),
        LangFeed("Telugu", "te", "Tollywood cinema"),
        LangFeed("Tamil", "ta", "Kollywood cinema"),
        LangFeed("Malayalam", "ml", "Mollywood cinema"),
        LangFeed("Kannada", "kn", "Sandalwood cinema"),
        LangFeed("Korean", "ko", "K-Dramas & Korean films"),
        LangFeed("Spanish", "es", "Spanish movies & series"),
        LangFeed("French", "fr", "French cinema"),
        LangFeed("Turkish", "tr", "Turkish dramas & films")
    )

    val movieGenres = listOf(
        GenreFeed("Action", 28),
        GenreFeed("Adventure", 12),
        GenreFeed("Comedy", 35),
        GenreFeed("Crime", 80),
        GenreFeed("Documentary", 99),
        GenreFeed("Drama", 18),
        GenreFeed("Fantasy", 14),
        GenreFeed("Horror", 27),
        GenreFeed("Mystery", 9648),
        GenreFeed("Romance", 10749),
        GenreFeed("Sci-Fi", 878),
        GenreFeed("Thriller", 53)
    )

    private suspend fun discover(
        apiKey: String,
        media: String,
        extra: String,
        includeAdult: Boolean
    ): List<MediaItem> = softLoad {
        val key = apiKey.ifBlank { Http.DEFAULT_TMDB_KEY }
        val url = "https://api.themoviedb.org/3/discover/$media?api_key=$key&language=en-US&include_adult=$includeAdult$extra"
        val arr = JSONObject(Http.get(url, 15_000)).optJSONArray("results") ?: return@softLoad emptyList()
        val type = if (media == "tv") MediaType.SERIES else MediaType.MOVIE
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val tid = o.optInt("id").takeIf { it > 0 } ?: return@mapNotNull null
            val title = o.optStr("title") ?: o.optStr("name") ?: return@mapNotNull null
            val poster = o.optStr("poster_path")?.let { "https://image.tmdb.org/t/p/w500$it" }
            val backdrop = o.optStr("backdrop_path")?.let { "https://image.tmdb.org/t/p/original$it" }
            MediaItem(
                id = "tmdb:$tid",
                title = title,
                type = type,
                posterUrl = poster,
                backdropUrl = backdrop ?: poster,
                overview = o.optString("overview"),
                year = (o.optStr("release_date") ?: o.optStr("first_air_date"))?.take(4),
                rating = o.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                tmdbId = tid,
                originalLanguage = o.optString("original_language")
            )
        }
    }

    suspend fun loadLanguageCatalog(lang: LangFeed, apiKey: String, includeAdult: Boolean): CatalogRow = coroutineScope {
        val items = if (lang.code == "south") {
            listOf("te", "ta", "ml", "kn").map { code ->
                async {
                    discover(apiKey, "movie", "&sort_by=popularity.desc&with_original_language=$code&vote_count.gte=15", includeAdult)
                }
            }.awaitAll().flatten().distinctBy { it.id }
        } else {
            val movies = async {
                discover(apiKey, "movie", "&sort_by=popularity.desc&with_original_language=${lang.code}&vote_count.gte=10", includeAdult)
            }
            val series = async {
                discover(apiKey, "tv", "&sort_by=popularity.desc&with_original_language=${lang.code}&vote_count.gte=5", includeAdult)
            }
            (movies.await() + series.await()).distinctBy { it.id }
        }
        CatalogRow(
            id = "feed_lang_${lang.code}",
            title = lang.name,
            sourceLabel = lang.blurb,
            items = items
        )
    }

    suspend fun loadGenreCatalog(genre: GenreFeed, apiKey: String, includeAdult: Boolean): CatalogRow {
        val items = discover(
            apiKey,
            "movie",
            "&sort_by=popularity.desc&with_genres=${genre.id}&vote_count.gte=50",
            includeAdult
        )
        return CatalogRow(
            id = "feed_genre_${genre.id}",
            title = "${genre.name} Movies",
            sourceLabel = "TMDB Genre",
            items = items
        )
    }
}
