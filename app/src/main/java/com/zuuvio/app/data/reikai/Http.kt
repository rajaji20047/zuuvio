package com.zuuvio.app.data.reikai

import com.zuuvio.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class HttpException(val code: Int, val body: String, val retryAfterSec: Int = 0) : IllegalStateException("HTTP $code")

fun JSONObject.optStr(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }

/**
 * Shared OkHttp client for metadata, addons, CloudStream manifests, and OpenSubtitles.
 */
object Http {
    const val DEFAULT_TMDB_KEY = "67612b0ce0112310a4a1716914942dbc"
    private val UA = "Mozilla/5.0 (Linux; Android 14) Zuuvio/${BuildConfig.VERSION_NAME}"
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun get(url: String, timeoutMs: Int = 15_000, headers: Map<String, String> = emptyMap()): String {
        val b = Request.Builder().url(url).header("User-Agent", UA).header("Accept", "application/json, */*")
        headers.forEach { (k, v) -> b.header(k, v) }
        return execute(b.get().build(), timeoutMs)
    }

    suspend fun postJson(url: String, json: String, timeoutMs: Int = 15_000, headers: Map<String, String> = emptyMap()): String {
        val body = json.toRequestBody("application/json".toMediaType())
        val b = Request.Builder().url(url).header("User-Agent", UA).header("Accept", "application/json")
        headers.forEach { (k, v) -> b.header(k, v) }
        return execute(b.post(body).build(), timeoutMs)
    }

    suspend fun sendForm(
        method: String,
        url: String,
        fields: Map<String, String>,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 20_000
    ): String {
        val form = FormBody.Builder().apply { fields.forEach { (k, v) -> add(k, v) } }.build()
        val b = Request.Builder().url(url).header("User-Agent", UA).header("Accept", "application/json")
        headers.forEach { (k, v) -> b.header(k, v) }
        return execute(b.method(method, form).build(), timeoutMs)
    }

    suspend fun delete(url: String, headers: Map<String, String> = emptyMap(), timeoutMs: Int = 20_000): String {
        val b = Request.Builder().url(url).header("User-Agent", UA)
        headers.forEach { (k, v) -> b.header(k, v) }
        return execute(b.delete().build(), timeoutMs)
    }

    private suspend fun execute(req: Request, timeoutMs: Int): String {
        val c = client.newBuilder()
            .callTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .build()
        var last: Exception? = null
        for (attempt in 0..2) {
            var wait = 600L * (attempt + 1)
            try {
                val r = call(c, req)
                if (r.code in 200..299) return r.body
                last = HttpException(r.code, r.body, r.retryAfterSec)
                if (r.code == 429) {
                    val ra = r.retryAfterSec
                    if (ra > 10 || attempt == 2) throw last
                    if (ra > 0) wait = ra * 1000L
                } else if (r.code !in 502..504) {
                    throw last
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                throw e
            } catch (e: IOException) {
                last = e
            }
            delay(wait)
        }
        throw last ?: IllegalStateException("Request failed")
    }

    private class Reply(val code: Int, val body: String, val retryAfterSec: Int)

    private suspend fun call(c: OkHttpClient, req: Request): Reply =
        suspendCancellableCoroutine { cont ->
            val call = c.newCall(req)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { r ->
                        val text = try {
                            r.body.string()
                        } catch (e: IOException) {
                            if (cont.isActive) cont.resumeWithException(e)
                            return
                        }
                        val ra = r.header("Retry-After")?.trim()?.toIntOrNull() ?: 0
                        if (cont.isActive) cont.resume(Reply(r.code, text, ra))
                    }
                }
            })
        }

    suspend fun download(url: String, dest: File, timeoutMs: Int = 60_000) = withContext(Dispatchers.IO) {
        val c = client.newBuilder()
            .callTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .build()
        val call = c.newCall(Request.Builder().url(url).header("User-Agent", UA).build())
        try {
            call.execute().use { r ->
                if (!r.isSuccessful) throw HttpException(r.code, "")
                val tmp = File(dest.parentFile, dest.name + ".part")
                r.body.byteStream().use { input -> tmp.outputStream().use { input.copyTo(it) } }
                if (tmp.length() == 0L) throw IOException("Empty download")
                if (dest.exists()) {
                    dest.setWritable(true)
                    dest.delete()
                }
                if (!tmp.renameTo(dest)) throw IOException("Couldn’t save file")
            }
        } catch (e: CancellationException) {
            call.cancel()
            throw e
        }
    }

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    fun encPath(s: String): String = enc(s).replace("+", "%20")

    fun resolutionOf(text: String): Int {
        val t = text.lowercase()
        return when {
            t.contains("2160") || Regex("""\b4k\b|\buhd\b""").containsMatchIn(t) -> 2160
            t.contains("1440") || Regex("""\b2k\b|\bqhd\b""").containsMatchIn(t) -> 1440
            t.contains("1080") || Regex("""\bfhd\b""").containsMatchIn(t) -> 1080
            t.contains("720") || Regex("""\bhd\b""").containsMatchIn(t) -> 720
            t.contains("480") -> 480
            t.contains("360") -> 360
            else -> 0
        }
    }
}

suspend fun <T> softLoad(block: suspend () -> List<T>): List<T> =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyList()
    }

suspend fun <T> softCall(block: suspend () -> T): T? =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
