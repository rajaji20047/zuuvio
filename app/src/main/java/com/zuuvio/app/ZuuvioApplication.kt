package com.zuuvio.app

import android.app.Application
import com.zuuvio.app.data.MediaRepository
import com.zuuvio.app.data.local.AppPreferencesRepository
import com.zuuvio.app.data.remote.StremioAddonClient
import com.zuuvio.app.data.remote.TmdbClient
import com.zuuvio.app.data.remote.TrackingSyncClient
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class ZuuvioApplication : Application() {
    lateinit var preferencesRepository: AppPreferencesRepository
        private set

    lateinit var mediaRepository: MediaRepository
        private set

    lateinit var trackingSyncClient: TrackingSyncClient
        private set

    override fun onCreate() {
        super.onCreate()

        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            encodeDefaults = true
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        val tmdbClient = TmdbClient(okHttpClient, json)
        val addonClient = StremioAddonClient(okHttpClient, json)

        preferencesRepository = AppPreferencesRepository(this, json)
        mediaRepository = MediaRepository(tmdbClient, addonClient)
        trackingSyncClient = TrackingSyncClient(okHttpClient, json)
    }
}
