package com.zuuvio.app.cs

import okhttp3.Interceptor

/**
 * Shared Cloudflare-clearance state + a User-Agent network interceptor.
 */
object CfClearance {
    private const val PREFS = "zuuvio_cf"
    private const val KEY_UA = "cf_solving_ua"

    @Volatile
    private var uaCache: String? = null

    var userAgent: String?
        get() {
            uaCache?.let { return it }
            val restored = runCatching {
                com.lagradost.cloudstream3.CloudStreamApp.getContext()
                    ?.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
                    ?.getString(KEY_UA, null)
            }.getOrNull()
            uaCache = restored
            return restored
        }
        set(value) {
            uaCache = value
            runCatching {
                com.lagradost.cloudstream3.CloudStreamApp.getContext()
                    ?.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
                    ?.edit()?.putString(KEY_UA, value)?.apply()
            }
        }

    val searchDepth = java.util.concurrent.atomic.AtomicInteger(0)

    val interceptor: Interceptor = Interceptor { chain ->
        val req = chain.request()
        val ua = userAgent
        val cookie = req.header("Cookie")
        if (ua != null && cookie != null && cookie.contains("cf_clearance")) {
            chain.proceed(req.newBuilder().header("User-Agent", ua).build())
        } else {
            chain.proceed(req)
        }
    }
}
