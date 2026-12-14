package com.zuuvio.app.data.reikai

import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.StreamSource
import org.json.JSONArray
import org.json.JSONObject

/**
 * Free public-domain feature films from the Internet Archive.
 */
object Archive {
    suspend fun films(query: String? = null, page: Int = 1): List<MediaItem> = softLoad {
        val q = buildString {
            append("collection:feature_films AND mediatype:movies")
            if (!query.isNullOrBlank()) append(" AND title:(${query.replace("\"", " ")})")
        }
        val url = "https://archive.org/advancedsearch.php?q=${Http.enc(q)}" +
            "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=year&fl%5B%5D=description" +
            "&sort%5B%5D=downloads+desc&rows=25&page=$page&output=json"
        val docs = JSONObject(Http.get(url, 15_000)).optJSONObject("response")?.optJSONArray("docs") ?: return@softLoad emptyList()
        (0 until docs.length()).mapNotNull { i ->
            val d = docs.getJSONObject(i)
            val id = d.optStr("identifier") ?: return@mapNotNull null
            val name = d.opt("title").asText().ifBlank { return@mapNotNull null }
            MediaItem(
                id = "archive:$id",
                title = name,
                type = MediaType.MOVIE,
                posterUrl = "https://archive.org/services/img/$id",
                backdropUrl = "https://archive.org/services/img/$id",
                overview = d.opt("description").asText().replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim(),
                year = d.opt("year").asText().take(4).ifBlank { null },
                genres = listOf("Public Domain", "Classic"),
                isFree = true
            )
        }
    }

    suspend fun streamFor(archiveId: String): StreamSource? = softCall {
        val rawId = archiveId.removePrefix("archive:")
        val files = JSONObject(Http.get("https://archive.org/metadata/$rawId", 20_000)).optJSONArray("files") ?: return@softCall null
        val mp4 = (0 until files.length()).map { files.getJSONObject(it) }
            .filter { it.optString("name").endsWith(".mp4", ignoreCase = true) }
        val pick = mp4.firstOrNull { it.optString("name").contains("512kb", true) }
            ?: mp4.firstOrNull { it.optString("format").contains("h.264", true) }
            ?: mp4.firstOrNull()
            ?: return@softCall null
        val path = pick.getString("name").split("/").joinToString("/") { Http.enc(it).replace("+", "%20") }
        val streamUrl = "https://archive.org/download/$rawId/$path"
        StreamSource(
            title = "Internet Archive (Public Domain MP4)",
            url = streamUrl,
            addonName = "Internet Archive",
            quality = "HD",
            description = "Free public-domain stream • archive.org",
            qualityInt = 720
        )
    }

    private fun Any?.asText(): String = when (this) {
        is String -> this
        is JSONArray -> if (length() > 0) optString(0) else ""
        is Number -> toString()
        else -> ""
    }
}
