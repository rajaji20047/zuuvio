package com.zuuvio.app.data.remote

import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

@Serializable
data class TraktDeviceCodeResponse(
    @SerialName("device_code") val deviceCode: String,
    @SerialName("user_code") val userCode: String,
    @SerialName("verification_url") val verificationUrl: String,
    @SerialName("expires_in") val expiresIn: Int = 600,
    val interval: Int = 5
)

@Serializable
data class TraktTokenResponse(
    @SerialName("access_token") val accessToken: String = ""
)

@Serializable
private data class TraktUserProfileDto(
    val user: TraktUserDto? = null
)

@Serializable
private data class TraktUserDto(
    val username: String = ""
)

@Serializable
private data class TraktDeviceCodeReq(
    @SerialName("client_id") val clientId: String
)

@Serializable
private data class TraktDeviceTokenReq(
    val code: String,
    @SerialName("client_id") val clientId: String,
    @SerialName("client_secret") val clientSecret: String
)

@Serializable
private data class TraktIdsDto(val imdb: String? = null, val tmdb: Int? = null)

@Serializable
private data class TraktMediaRefDto(val ids: TraktIdsDto)

@Serializable
private data class TraktWatchlistSyncReq(
    val movies: List<TraktMediaRefDto> = emptyList(),
    val shows: List<TraktMediaRefDto> = emptyList()
)

class TrackingSyncClient(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun requestTraktDeviceCode(clientId: String): Result<TraktDeviceCodeResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(TraktDeviceCodeReq(clientId.trim()))
            val req = Request.Builder()
                .url("https://api.trakt.tv/oauth/device/code")
                .post(payload.toRequestBody(jsonMediaType))
                .header("Content-Type", "application/json")
                .build()
            okHttpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Trakt HTTP ${res.code}")
                json.decodeFromString<TraktDeviceCodeResponse>(res.body?.string().orEmpty())
            }
        }
    }

    suspend fun pollTraktDeviceToken(
        deviceCode: String,
        clientId: String,
        clientSecret: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(
                TraktDeviceTokenReq(deviceCode, clientId.trim(), clientSecret.trim())
            )
            val req = Request.Builder()
                .url("https://api.trakt.tv/oauth/device/token")
                .post(payload.toRequestBody(jsonMediaType))
                .header("Content-Type", "application/json")
                .build()
            okHttpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Authorization pending (HTTP ${res.code})")
                val token = json.decodeFromString<TraktTokenResponse>(res.body?.string().orEmpty()).accessToken
                if (token.isBlank()) error("Empty Trakt token")
                token
            }
        }
    }

    suspend fun fetchTraktUsername(clientId: String, accessToken: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.trakt.tv/users/settings")
                .header("Authorization", "Bearer $accessToken")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", clientId.trim())
                .build()
            okHttpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@runCatching null
                json.decodeFromString<TraktUserProfileDto>(res.body?.string().orEmpty()).user?.username
            }
        }.getOrNull()
    }

    suspend fun syncWatchlistItem(
        clientId: String,
        accessToken: String,
        item: MediaItem,
        add: Boolean
    ) = withContext(Dispatchers.IO) {
        if (clientId.isBlank() || accessToken.isBlank()) return@withContext
        val ids = TraktIdsDto(imdb = item.imdbId, tmdb = item.tmdbId)
        if (ids.imdb == null && ids.tmdb == null) return@withContext
        runCatching {
            val reqBody = if (item.type == MediaType.SERIES) {
                TraktWatchlistSyncReq(shows = listOf(TraktMediaRefDto(ids)))
            } else {
                TraktWatchlistSyncReq(movies = listOf(TraktMediaRefDto(ids)))
            }
            val endpoint = if (add) "https://api.trakt.tv/sync/watchlist" else "https://api.trakt.tv/sync/watchlist/remove"
            val req = Request.Builder()
                .url(endpoint)
                .post(json.encodeToString(reqBody).toRequestBody(jsonMediaType))
                .header("Authorization", "Bearer $accessToken")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", clientId.trim())
                .header("Content-Type", "application/json")
                .build()
            okHttpClient.newCall(req).execute().close()
        }
    }
}
