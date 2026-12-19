package com.zuuvio.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class AddonCatalogDef(
    val type: String,
    val id: String,
    val name: String = id
)

@Serializable
data class StremioManifest(
    val id: String,
    val name: String,
    val version: String = "1.0.0",
    val description: String = "",
    val logo: String? = null,
    val resources: List<JsonElement> = emptyList(),
    val types: List<String> = emptyList(),
    val catalogs: List<AddonCatalogDef> = emptyList(),
    val idPrefixes: List<String> = emptyList()
) {
    fun resourceNames(): List<String> {
        return resources.mapNotNull { el ->
            when (el) {
                is JsonPrimitive -> el.contentOrNull
                is JsonObject -> el["name"]?.jsonPrimitive?.contentOrNull
                else -> null
            }
        }
    }

    fun supportsResource(resource: String): Boolean = resourceNames().any { it.equals(resource, ignoreCase = true) }
}

@Serializable
data class InstalledAddon(
    val manifestUrl: String,
    val manifest: StremioManifest,
    val enabled: Boolean = true
) {
    val baseUrl: String
        get() = manifestUrl.substringBeforeLast("/manifest.json").trimEnd('/')
}

@Serializable
data class StremioMetaPreview(
    val id: String,
    val type: String = "movie",
    val name: String = "",
    val poster: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val imdbRating: String? = null,
    val genres: List<String> = emptyList()
)

@Serializable
data class StremioVideo(
    val id: String = "",
    val title: String? = null,
    val name: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val released: String? = null,
    val overview: String? = null,
    val thumbnail: String? = null
)

@Serializable
data class StremioMetaDetail(
    val id: String,
    val type: String = "movie",
    val name: String = "",
    val poster: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val imdbRating: String? = null,
    val runtime: String? = null,
    val genres: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val videos: List<StremioVideo> = emptyList()
)

@Serializable
data class StremioCatalogResponse(
    val metas: List<StremioMetaPreview> = emptyList()
)

@Serializable
data class StremioMetaResponse(
    val meta: StremioMetaDetail? = null
)

@Serializable
data class StremioSubtitleDto(
    val id: String = "",
    val url: String = "",
    val lang: String = "eng"
)

@Serializable
data class StremioBehaviorHints(
    val proxyHeaders: StremioProxyHeaders? = null
)

@Serializable
data class StremioProxyHeaders(
    val request: Map<String, String> = emptyMap()
)

@Serializable
data class StremioStreamDto(
    val name: String? = null,
    val title: String? = null,
    val description: String? = null,
    val url: String? = null,
    val externalUrl: String? = null,
    val infoHash: String? = null,
    val fileIdx: Int? = null,
    val sources: List<String> = emptyList(),
    val subtitles: List<StremioSubtitleDto> = emptyList(),
    val behaviorHints: StremioBehaviorHints? = null
)

@Serializable
data class InstalledCsRepo(
    val url: String,
    val name: String,
    val description: String = "",
    val pluginLists: List<String> = emptyList()
)

data class CsPluginInfo(
    val name: String,
    val internalName: String,
    val url: String,
    val version: Int,
    val description: String = "",
    val authors: List<String> = emptyList(),
    val language: String = "",
    val types: List<String> = emptyList(),
    val icon: String? = null,
    val size: Long = 0L,
    val working: Boolean = true
)

@Serializable
data class InstalledNuvioRepo(
    val url: String,
    val name: String,
    val description: String = ""
)

data class NuvioScraperInfo(
    val id: String,
    val name: String,
    val description: String = "",
    val version: String = "0",
    val author: String = "",
    val types: List<String> = emptyList(),
    val url: String,
    val formats: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val icon: String? = null,
    val enabled: Boolean = true
)

@Serializable
data class StremioStreamResponse(
    val streams: List<StremioStreamDto> = emptyList()
)

@Serializable
data class StremioSubtitlesResponse(
    val subtitles: List<StremioSubtitleDto> = emptyList()
)
