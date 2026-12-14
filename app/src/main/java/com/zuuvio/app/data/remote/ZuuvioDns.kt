package com.zuuvio.app.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Serializable
private data class DohAnswer(
    val type: Int = 0,
    val TTL: Long = 60L,
    val data: String = ""
)

@Serializable
private data class DohResponse(
    val Answer: List<DohAnswer> = emptyList()
)

/**
 * IPv4-first DNS with Cloudflare DNS-over-HTTPS (1.1.1.1) fallback so catalog posters
 * (e.g. images.metahub.space / live.metahub.space) resolve reliably on mobile ISPs.
 */
class ZuuvioDns(
    private val json: Json
) : Dns {
    private data class CachedEntry(val addresses: List<InetAddress>, val expiresAtMs: Long)

    private val cache = ConcurrentHashMap<String, CachedEntry>()

    private val dohClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    override fun lookup(hostname: String): List<InetAddress> {
        val now = System.currentTimeMillis()
        cache[hostname]?.takeIf { it.expiresAtMs > now && it.addresses.isNotEmpty() }?.let {
            return it.addresses
        }

        // 1. Try Cloudflare DoH IPv4 A record (fast & bypasses broken ISP DNS)
        val dohAddresses = queryCloudflareDoh(hostname)
        if (dohAddresses.isNotEmpty()) {
            cache[hostname] = CachedEntry(dohAddresses, now + 120_000L)
            return dohAddresses
        }

        // 2. Fallback to System DNS with IPv4 prioritized
        val sys = Dns.SYSTEM.lookup(hostname)
        val sorted = sys.sortedByDescending { it is Inet4Address }
        if (sorted.isNotEmpty()) {
            cache[hostname] = CachedEntry(sorted, now + 60_000L)
        }
        return sorted
    }

    private fun queryCloudflareDoh(hostname: String): List<InetAddress> {
        if (hostname == "1.1.1.1" || hostname == "localhost") return emptyList()
        return runCatching {
            val req = Request.Builder()
                .url("https://1.1.1.1/dns-query?name=$hostname&type=A")
                .header("Accept", "application/dns-json")
                .build()
            dohClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return emptyList()
                val body = res.body?.string().orEmpty()
                val parsed = json.decodeFromString<DohResponse>(body)
                parsed.Answer
                    .filter { it.type == 1 && it.data.isNotBlank() }
                    .mapNotNull { ans ->
                        runCatching { InetAddress.getByName(ans.data) }.getOrNull()
                    }
            }
        }.getOrDefault(emptyList())
    }
}
