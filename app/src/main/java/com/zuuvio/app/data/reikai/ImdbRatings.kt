package com.zuuvio.app.data.reikai

import android.content.Context
import android.content.SharedPreferences
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Live IMDb ratings lookup with persistent disk cache (Cinemeta -> imdbapi.dev -> TMDB fallback).
 */
object ImdbRatings {
    private val cache = ConcurrentHashMap<String, Double>()
    private val inFlight = ConcurrentHashMap<String, Deferred<Double?>>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CrashGuard.handler)
    private val gate = Semaphore(6)
    private var disk: SharedPreferences? = null

    private const val LONG_TTL = 3L * 24 * 60 * 60 * 1000
    private const val SHORT_TTL = 12L * 60 * 60 * 1000
    private const val MIN_TMDB_VOTES = 15

    fun init(c: Context) {
        if (disk != null) return
        val sp = c.applicationContext.getSharedPreferences("zuuvio_imdb", Context.MODE_PRIVATE)
        disk = sp
        val now = System.currentTimeMillis()
        val stale = ArrayList<String>()
        sp.all.forEach { (k, v) ->
            val parts = (v as? String)?.split('|') ?: return@forEach
            val value = parts.getOrNull(0)?.toDoubleOrNull() ?: return@forEach
            val at = parts.getOrNull(1)?.toLongOrNull() ?: 0L
            val real = parts.getOrNull(2) == "i"
            val ttl = if (real && value > 0) LONG_TTL else SHORT_TTL
            if (now - at < ttl) cache[k] = value else stale.add(k)
        }
        if (stale.isNotEmpty()) sp.edit().apply { stale.forEach { remove(it) } }.apply()
    }

    fun cached(item: MediaItem): Double? {
        if (item.id.startsWith("tt") && (item.rating ?: 0.0) > 0.0) return item.rating
        return cache[item.id]?.takeIf { it > 0 }
    }

    suspend fun rating(item: MediaItem, tmdbKey: String): Double? {
        if (item.isFree) return item.rating
        cached(item)?.let { return it }
        if (cache.containsKey(item.id)) return item.rating
        val job = inFlight.computeIfAbsent(item.id) {
            scope.async(start = CoroutineStart.LAZY) {
                val found = runCatching { gate.withPermit { lookup(item, tmdbKey) } }.getOrNull()
                if (found != null) store(item.id, found.first, found.second)
                inFlight.remove(item.id)
                found?.first
            }
        }
        return job.await()?.takeIf { it > 0 } ?: item.rating
    }

    private fun store(key: String, value: Double, real: Boolean) {
        cache[key] = value
        disk?.edit()?.putString(key, "$value|${System.currentTimeMillis()}|${if (real) "i" else "t"}")?.apply()
    }

    private class Ids(val imdb: String?, val tmdbScore: Double, val tmdbVotes: Int)

    private suspend fun ids(item: MediaItem, tmdbKey: String): Ids? {
        val imdb = item.imdbId?.takeIf { it.startsWith("tt") } ?: item.id.takeIf { it.startsWith("tt") }?.substringBefore(':')
        if (imdb != null) return Ids(imdb, item.rating ?: 0.0, 100)
        val tid = item.tmdbId ?: item.id.removePrefix("tmdb:").toIntOrNull() ?: return null
        val key = tmdbKey.ifBlank { Http.DEFAULT_TMDB_KEY }
        val type = if (item.type == MediaType.SERIES) "tv" else "movie"
        val o = JSONObject(Http.get("https://api.themoviedb.org/3/$type/$tid?api_key=$key&append_to_response=external_ids"))
        val foundImdb = (o.optJSONObject("external_ids")?.optString("imdb_id") ?: o.optString("imdb_id")).takeIf { it.startsWith("tt") }
        return Ids(foundImdb, o.optDouble("vote_average", 0.0), o.optInt("vote_count"))
    }

    private suspend fun lookup(item: MediaItem, tmdbKey: String): Pair<Double, Boolean> {
        val ids = ids(item, tmdbKey) ?: return 0.0 to false
        val id = ids.imdb
        if (id != null) {
            val types = if (item.type == MediaType.SERIES) listOf("series", "movie") else listOf("movie", "series")
            for (type in types) {
                val r = softCall {
                    JSONObject(Http.get("https://v3-cinemeta.strem.io/meta/$type/$id.json", timeoutMs = 8_000))
                        .optJSONObject("meta")?.optString("imdbRating")?.toDoubleOrNull()
                }
                if (r != null && r > 0) return r to true
            }
            val r2 = softCall {
                JSONObject(Http.get("https://api.imdbapi.dev/titles/$id", timeoutMs = 8_000))
                    .optJSONObject("rating")?.optDouble("aggregateRating", 0.0)
            }
            if (r2 != null && r2 > 0) return r2 to true
        }
        val tmdb = if (ids.tmdbVotes >= MIN_TMDB_VOTES) ids.tmdbScore else 0.0
        if (tmdb > 0) return (Math.round(tmdb * 10) / 10.0) to false
        return 0.0 to false
    }
}
