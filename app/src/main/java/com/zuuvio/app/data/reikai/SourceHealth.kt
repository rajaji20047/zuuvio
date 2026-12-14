package com.zuuvio.app.data.reikai

import android.content.Context
import org.json.JSONObject

/**
 * Tracks fetch speed, errors, and playback reliability per stream source (Stremio, CloudStream, Nuvio JS).
 */
object SourceHealth {
    enum class Fetch { OK, EMPTY, SLOW, ERROR }

    data class Record(
        val plays: Int = 0,
        val playFails: Int = 0,
        val errors: Int = 0,
        val avgMs: Long = 0,
        val deadAt: Long = 0,
        val checkedAt: Long = 0
    )

    private const val RECHECK_MS = 30 * 60_000L
    private const val BAD_URL_MS = 30 * 60_000L
    private const val PREFS = "zuuvio_source_health"

    private var sp: android.content.SharedPreferences? = null
    private val records = HashMap<String, Record>()
    private val badUrls = HashMap<String, Long>()

    @Synchronized
    fun init(context: Context) {
        if (sp != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sp = p
        p.all.forEach { (k, v) ->
            runCatching {
                val o = JSONObject(v as String)
                records[k] = Record(
                    o.optInt("plays"), o.optInt("playFails"), o.optInt("errors"),
                    o.optLong("avgMs"), o.optLong("deadAt"), o.optLong("checkedAt")
                )
            }
        }
    }

    @Synchronized
    fun record(source: String): Record = records[source] ?: Record()

    @Synchronized
    fun all(): Map<String, Record> = records.toMap()

    @Synchronized
    fun isSkippable(source: String): Boolean {
        val r = records[source] ?: return false
        return r.deadAt > 0 && System.currentTimeMillis() - r.deadAt < RECHECK_MS
    }

    @Synchronized
    fun recordFetch(source: String, outcome: Fetch, ms: Long) {
        val r = record(source)
        val avg = if (r.avgMs <= 0) ms else (r.avgMs * 0.7 + ms * 0.3).toLong()
        val next = when (outcome) {
            Fetch.ERROR -> {
                val e = r.errors + 1
                r.copy(errors = e, deadAt = if (e >= 2) System.currentTimeMillis() else r.deadAt, checkedAt = System.currentTimeMillis())
            }
            else -> r.copy(errors = 0, deadAt = 0, avgMs = avg, checkedAt = System.currentTimeMillis())
        }
        put(source, next)
    }

    @Synchronized
    fun recordPlayback(source: String, ok: Boolean) {
        if (source.isBlank()) return
        val r = record(source)
        val next = if (ok) {
            r.copy(plays = r.plays + 1, playFails = 0, deadAt = 0)
        } else {
            val f = r.playFails + 1
            r.copy(playFails = f, deadAt = if (f >= 3) System.currentTimeMillis() else r.deadAt)
        }
        put(source, next.copy(checkedAt = System.currentTimeMillis()))
    }

    @Synchronized
    fun markBadUrl(url: String) {
        badUrls[url] = System.currentTimeMillis()
        if (badUrls.size > 400) {
            val cut = System.currentTimeMillis() - BAD_URL_MS
            badUrls.entries.removeAll { it.value < cut }
        }
    }

    @Synchronized
    fun isBad(url: String): Boolean {
        val at = badUrls[url] ?: return false
        return System.currentTimeMillis() - at < BAD_URL_MS
    }

    @Synchronized
    fun reset() {
        records.clear()
        badUrls.clear()
        sp?.edit()?.clear()?.apply()
    }

    private fun put(source: String, r: Record) {
        records[source] = r
        sp?.edit()?.putString(
            source,
            JSONObject().put("plays", r.plays).put("playFails", r.playFails).put("errors", r.errors)
                .put("avgMs", r.avgMs).put("deadAt", r.deadAt).put("checkedAt", r.checkedAt).toString()
        )?.apply()
    }
}
