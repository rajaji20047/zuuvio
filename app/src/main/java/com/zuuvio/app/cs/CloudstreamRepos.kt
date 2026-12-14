package com.zuuvio.app.cs

import com.zuuvio.app.data.reikai.Http
import com.zuuvio.app.data.reikai.optStr
import com.zuuvio.app.data.reikai.softCall
import com.zuuvio.app.model.CsPluginInfo
import com.zuuvio.app.model.InstalledCsRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * CloudStream repository support: resolve repository URLs, cloudstreamrepo:// links, or short codes.
 */
object CloudstreamRepos {
    fun normalize(input: String): String {
        val u = input.trim()
        return when {
            u.startsWith("cloudstreamrepo://", true) -> {
                val rest = u.substring("cloudstreamrepo://".length)
                if (rest.startsWith("http", true)) rest else "https://$rest"
            }
            u.startsWith("http", true) -> u
            u.isNotBlank() && !u.contains('/') && !u.contains('.') -> "https://cutt.ly/$u"
            u.isNotBlank() -> "https://$u"
            else -> u
        }
    }

    suspend fun resolve(input: String): InstalledCsRepo {
        val url = normalize(input)
        require(url.startsWith("http", true)) { "Enter a repository link, cloudstreamrepo:// link, or short code" }
        val o = JSONObject(Http.get(url, 20_000))
        val lists = o.optJSONArray("pluginLists")?.let { a ->
            (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
        }.orEmpty()
        require(o.has("name") && lists.isNotEmpty()) { "That link isn’t a CloudStream repository" }
        return InstalledCsRepo(url, o.optString("name", "Repository"), o.optString("description").takeIf { it != "null" }.orEmpty(), lists)
    }

    suspend fun plugins(repo: InstalledCsRepo): List<CsPluginInfo> = coroutineScope {
        repo.pluginLists.map { list -> async { softCall { Http.get(list, 25_000) } } }
            .awaitAll()
            .filterNotNull()
            .flatMap { text -> withContext(Dispatchers.Default) { parse(text) } }
            .distinctBy { it.internalName.ifBlank { it.url } }
            .sortedBy { it.name.lowercase() }
    }

    private fun parse(text: String): List<CsPluginInfo> {
        val a = runCatching { JSONArray(text) }.getOrNull() ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val url = o.optStr("url") ?: return@mapNotNull null
            val types = o.optJSONArray("tvTypes")?.let { x -> (0 until x.length()).map { x.optString(it) } }.orEmpty()
            // Skip anime-only plugins since user requested skipping Anime & Manga
            if (types.isNotEmpty() && types.all { it.equals("Anime", true) || it.equals("OVA", true) || it.equals("AnimeMovie", true) }) {
                return@mapNotNull null
            }
            CsPluginInfo(
                name = o.optStr("name") ?: o.optStr("internalName") ?: return@mapNotNull null,
                internalName = o.optString("internalName"),
                url = url,
                version = o.optInt("version"),
                description = o.optString("description").takeIf { it != "null" }.orEmpty(),
                authors = o.optJSONArray("authors")?.let { x -> (0 until x.length()).map { x.optString(it) } }.orEmpty(),
                language = o.optString("language").takeIf { it != "null" }.orEmpty(),
                types = types,
                icon = o.optStr("iconUrl")?.takeIf { it.startsWith("http") },
                size = o.optLong("fileSize"),
                working = o.optInt("status", 1) != 0
            )
        }
    }
}
