package com.zuuvio.app.data.reikai

import android.media.MediaCodecList
import android.os.Build
import com.zuuvio.app.model.StreamSource
import java.util.concurrent.ConcurrentHashMap

data class RankOpts(
    val maxQuality: Int = 0, // 0 = no cap, best available (or 2160, 1080, 720, 480)
    val allowTorrent: Boolean = true
)

data class StreamBadges(
    val qualityLabel: String,
    val sizeLabel: String?,
    val sizeGb: Double = 0.0,
    val primaryCodec: String? = null,
    val surroundTag: String? = null,
    val sourceFormat: String? = null,
    val langTags: List<String> = emptyList(),
    val instantLabel: String = "Instant",
    val videoTags: List<String>,
    val audioTags: List<String>,
    val isCached: Boolean,
    val isHls: Boolean,
    val isCam: Boolean,
    val seeds: Int
)

/**
 * Scores every stream so the list is ordered by what actually plays best on this device:
 * direct/HLS links over weak torrents, CAM demotion, hardware codec preference, Debrid boost,
 * and SourceHealth reliability.
 */
object StreamRank {
    private class Info(
        val sizeGb: Double, val sizeLabel: String?, val seeds: Int, val hdr: Boolean, val dv: Boolean,
        val hevc: Boolean, val av1: Boolean, val avc: Boolean, val cam: Boolean, val debrid: Boolean,
        val hls: Boolean, val remux: Boolean, val bluray: Boolean, val multi: Boolean, val web: Boolean,
        val webdl: Boolean, val atmos: Boolean, val dts: Boolean, val eac3: Boolean,
        val ch71: Boolean, val ch51: Boolean, val langs: List<String>
    )

    private val sizeRx = Regex("""(\d+(?:\.\d+)?)\s?(GB|MB|GiB|MiB)""", RegexOption.IGNORE_CASE)
    private val seedRx = Regex("""(?:👤|seeders?\s*:?|seeds?\s*:?)\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val camRx = Regex("""\b(cam|hdcam|camrip|ts|hdts|telesync|telecine|tc|scr|screener|workprint|sample)\b""", RegexOption.IGNORE_CASE)
    private val dvRx = Regex("""dolby[\s.-]?vision|\bDV\b|\bDoVi\b""", RegexOption.IGNORE_CASE)
    private val hdrRx = Regex("""\bHDR""", RegexOption.IGNORE_CASE)
    private val hevcRx = Regex("""HEVC|x265|H\.?265""", RegexOption.IGNORE_CASE)
    private val av1Rx = Regex("""\bAV1\b""", RegexOption.IGNORE_CASE)
    private val avcRx = Regex("""\bAVC\b|x264|H\.?264""", RegexOption.IGNORE_CASE)
    private val debridRx = Regex("""\[(?:RD|AD|PM|TB|DL|OC|ED)\+?]|⚡|\bcached\b""", RegexOption.IGNORE_CASE)
    private val remuxRx = Regex("""remux""", RegexOption.IGNORE_CASE)
    private val blurayRx = Regex("""blu-?ray|bdrip|brrip""", RegexOption.IGNORE_CASE)
    private val multiRx = Regex("""multi[\s.-]?(audio|sub)|dual[\s.-]?audio""", RegexOption.IGNORE_CASE)
    private val webRx = Regex("""web-?dl|webrip""", RegexOption.IGNORE_CASE)
    private val webdlRx = Regex("""web-?dl""", RegexOption.IGNORE_CASE)
    private val atmosRx = Regex("""atmos|truehd""", RegexOption.IGNORE_CASE)
    private val dtsRx = Regex("""\bdts(?:-?hd)?\b""", RegexOption.IGNORE_CASE)
    private val eac3Rx = Regex("""\b(eac3|ddp|dd\+|ac3)\b""", RegexOption.IGNORE_CASE)
    private val ch71Rx = Regex("""\b7\.1\b""", RegexOption.IGNORE_CASE)
    private val ch51Rx = Regex("""\b5\.1\b""", RegexOption.IGNORE_CASE)

    private val langPatterns: List<Pair<Regex, String>> = listOf(
        Regex("""\b(hindi|hin)\b""", RegexOption.IGNORE_CASE) to "HI",
        Regex("""\b(english|eng)\b""", RegexOption.IGNORE_CASE) to "EN",
        Regex("""\b(tamil|tam)\b""", RegexOption.IGNORE_CASE) to "TA",
        Regex("""\b(telugu|tel)\b""", RegexOption.IGNORE_CASE) to "TE",
        Regex("""\b(malayalam|mal)\b""", RegexOption.IGNORE_CASE) to "ML",
        Regex("""\b(kannada|kan)\b""", RegexOption.IGNORE_CASE) to "KN",
        Regex("""\b(spanish|spa|latino|castellano)\b""", RegexOption.IGNORE_CASE) to "ES",
        Regex("""\b(french|fre|fra)\b""", RegexOption.IGNORE_CASE) to "FR",
        Regex("""\b(german|ger|deu)\b""", RegexOption.IGNORE_CASE) to "DE",
        Regex("""\b(japanese|jpn|jap)\b""", RegexOption.IGNORE_CASE) to "JA",
        Regex("""\b(korean|kor)\b""", RegexOption.IGNORE_CASE) to "KO"
    )

    private val infoCache = ConcurrentHashMap<String, Info>()

    private fun info(s: StreamSource): Info = infoCache.getOrPut(s.url) {
        val t = "${s.title}\n${s.description}\n${s.quality}"
        val sizeMatch = sizeRx.find(t)
        val size = sizeMatch?.let {
            val v = it.groupValues[1].toDoubleOrNull() ?: 0.0
            if (it.groupValues[2].startsWith("M", true)) v / 1024.0 else v
        } ?: 0.0
        val sizeStr = sizeMatch?.let { "${it.groupValues[1]} ${it.groupValues[2].uppercase().replace("GIB", "GB").replace("MIB", "MB")}" }
        val isMulti = multiRx.containsMatchIn(t)
        val detectedLangs = buildList {
            for ((rx, code) in langPatterns) {
                if (rx.containsMatchIn(t)) add(code)
            }
            if (isEmpty() && isMulti) add("Multi")
        }
        Info(
            sizeGb = size,
            sizeLabel = sizeStr,
            seeds = seedRx.find(t)?.groupValues?.get(1)?.toIntOrNull() ?: -1,
            hdr = hdrRx.containsMatchIn(t),
            dv = dvRx.containsMatchIn(t),
            hevc = hevcRx.containsMatchIn(t),
            av1 = av1Rx.containsMatchIn(t),
            avc = avcRx.containsMatchIn(t),
            cam = camRx.containsMatchIn(t),
            debrid = debridRx.containsMatchIn(t),
            hls = s.url.substringBefore('?').contains(".m3u8", true) || t.contains("HLS"),
            remux = remuxRx.containsMatchIn(t),
            bluray = blurayRx.containsMatchIn(t),
            multi = isMulti,
            web = webRx.containsMatchIn(t),
            webdl = webdlRx.containsMatchIn(t),
            atmos = atmosRx.containsMatchIn(t),
            dts = dtsRx.containsMatchIn(t),
            eac3 = eac3Rx.containsMatchIn(t),
            ch71 = ch71Rx.containsMatchIn(t),
            ch51 = ch51Rx.containsMatchIn(t),
            langs = detectedLangs
        )
    }

    fun badges(s: StreamSource): StreamBadges {
        val i = info(s)
        val qInt = s.resolvedQualityInt
        val qLabel = when {
            qInt >= 2160 -> "4K"
            qInt >= 1440 -> "2K"
            qInt >= 1080 -> "1080p"
            qInt >= 720 -> "720p"
            qInt >= 480 -> "480p"
            qInt > 0 -> "${qInt}p"
            else -> s.quality.ifBlank { "HD" }
        }
        val codec = when {
            i.av1 -> "AV1"
            i.hevc -> "HEVC"
            i.avc -> "H.264"
            else -> null
        }
        val surround = when {
            i.atmos -> "ATMOS"
            i.ch71 -> "7.1"
            i.ch51 -> "5.1"
            i.dts -> "DTS"
            i.eac3 -> "DD+"
            else -> null
        }
        val srcFmt = when {
            i.remux -> "REMUX"
            i.debrid -> "CACHED"
            i.bluray -> "BLURAY"
            i.webdl -> "WEBDL"
            i.web -> "WEBRIP"
            s.isTorrent || s.url.startsWith("magnet:", true) -> "P2P"
            else -> null
        }
        val isTorrentUnresolved = (s.isTorrent || s.url.startsWith("magnet:", true)) && !i.debrid
        val instant = when {
            s.isExternal -> "External"
            isTorrentUnresolved -> "Torrent"
            else -> "Instant"
        }
        val vTags = buildList {
            if (i.dv) add("DV")
            if (i.hdr) add("HDR")
            if (i.remux) add("REMUX")
            codec?.let { add(it) }
            if (i.web) add("WEB-DL")
        }
        val aTags = buildList {
            if (i.atmos) add("Atmos")
            if (i.dts) add("DTS")
            else if (i.eac3) add("DD+")
            if (i.multi) add("Multi")
        }
        return StreamBadges(
            qualityLabel = qLabel,
            sizeLabel = i.sizeLabel,
            sizeGb = i.sizeGb,
            primaryCodec = codec,
            surroundTag = surround,
            sourceFormat = srcFmt,
            langTags = i.langs,
            instantLabel = instant,
            videoTags = vTags,
            audioTags = aTags,
            isCached = i.debrid,
            isHls = i.hls,
            isCam = i.cam,
            seeds = i.seeds
        )
    }

    private fun hasHardwareDecoder(mime: String): Boolean = runCatching {
        MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { c ->
            !c.isEncoder && c.supportedTypes.any { it.equals(mime, true) } &&
                (Build.VERSION.SDK_INT < 29 || c.isHardwareAccelerated)
        }
    }.getOrDefault(true)

    private val hwHevc: Boolean by lazy { hasHardwareDecoder("video/hevc") }
    private val hwAv1: Boolean by lazy { hasHardwareDecoder("video/av01") }

    private fun qualityPts(q: Int): Int = when {
        q >= 2160 -> 40
        q >= 1440 -> 36
        q >= 1080 -> 32
        q >= 720 -> 22
        q >= 480 -> 12
        q > 0 -> 4
        else -> 14
    }

    private fun cappedPts(q: Int, cap: Int): Int =
        if (cap > 0 && q > cap) qualityPts(cap) - 8 else qualityPts(q)

    fun score(s: StreamSource, o: RankOpts): Int {
        if (s.isExternal) return -1_000_000
        val i = info(s)
        val qInt = s.resolvedQualityInt
        var p = cappedPts(if (qInt > 0) qInt else if (i.hls) 720 else 0, o.maxQuality)

        if (s.isTorrent || s.url.startsWith("magnet:", true)) {
            p += 20
            p += if (i.seeds >= 0) minOf(i.seeds, 180) / 6 else 6
            if (i.seeds in 0..2) p -= 40
            if (!o.allowTorrent) p -= 500
        } else {
            p += if (i.hls) 56 else 60
        }

        if (i.cam) p -= 400
        if (i.remux || i.sizeGb > 30) p -= 14
        else if (i.sizeGb > 12 && qInt in 1..1080) p -= 8
        if (i.av1 && !hwAv1) p -= 30
        if (i.hevc && !hwHevc) p -= 15
        if (i.dv) p -= 5 else if (i.hdr) p -= 2

        if (i.avc) p += 4
        if (i.debrid) p += 6
        if (i.multi) p += 2
        if (i.web) p += 1

        val h = SourceHealth.record(s.addonName)
        p += minOf(h.plays, 5) * 2
        p -= minOf(h.playFails, 4) * 10
        p -= when {
            h.avgMs > 8_000 -> 6
            h.avgMs > 4_000 -> 3
            else -> 0
        }
        if (SourceHealth.isSkippable(s.addonName)) p -= 120
        if (SourceHealth.isBad(s.url)) p -= 1_000
        return p
    }

    fun rank(list: List<StreamSource>, o: RankOpts): List<StreamSource> =
        list.map { it to score(it, o) }.sortedByDescending { it.second }.map { it.first }

    fun isCam(s: StreamSource): Boolean = info(s).cam

    fun seeders(s: StreamSource): Int = info(s).seeds

    fun sizeGb(s: StreamSource): Double = info(s).sizeGb

    fun hashOf(url: String): String? =
        Regex("btih:([0-9a-zA-Z]{32,40})", RegexOption.IGNORE_CASE).find(url)?.groupValues?.get(1)?.lowercase()
}
