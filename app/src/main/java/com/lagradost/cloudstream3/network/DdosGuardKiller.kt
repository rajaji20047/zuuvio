package com.lagradost.cloudstream3.network

import androidx.annotation.AnyThread
import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.cloudstream3.app
import com.lagradost.nicehttp.cookies
import kotlinx.coroutines.runBlocking
import okhttp3.Headers
import okhttp3.Headers.Companion.toHeaders
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.util.concurrent.ConcurrentHashMap

/**
 * Binary-compatible DDoS-Guard interceptor expected by CloudStream .cs3 plugins.
 */
@AnyThread
class DdosGuardKiller(private val alwaysBypass: Boolean) : Interceptor {
    val savedCookiesMap: MutableMap<String, Map<String, String>> = ConcurrentHashMap()
    private var ddosBypassPath: String? = null

    override fun intercept(chain: Interceptor.Chain): Response = runBlocking {
        val request = chain.request()
        if (alwaysBypass) return@runBlocking bypassDdosGuard(chain, request)
        val response = chain.proceed(request)
        if (response.code == 403) {
            response.close()
            bypassDdosGuard(chain, request)
        } else {
            response
        }
    }

    private suspend fun bypassDdosGuard(chain: Interceptor.Chain, request: Request): Response {
        ddosBypassPath = ddosBypassPath ?: runCatching {
            Regex("'(.*?)'").find(app.get("https://check.ddos-guard.net/check.js").text)
                ?.groupValues?.getOrNull(1)
        }.getOrNull()

        val host = request.url.host
        val cookies = savedCookiesMap[host] ?: runCatching {
            app.get("${request.url.scheme}://$host${ddosBypassPath.orEmpty()}").cookies
                .also { savedCookiesMap[host] = it }
        }.getOrDefault(emptyMap())

        val merged = mergeCookieHeaders(request.headers.toMap(), cookies + request.cookies)
        return chain.proceed(request.newBuilder().headers(merged).build())
    }

    private fun mergeCookieHeaders(headers: Map<String, String>, cookies: Map<String, String>): Headers {
        val base = LinkedHashMap<String, String>()
        base["user-agent"] = USER_AGENT
        base.putAll(headers)
        if (cookies.isNotEmpty()) {
            base["Cookie"] = cookies.entries.joinToString(" ") { "${it.key}=${it.value};" }
        }
        return base.toHeaders()
    }
}
