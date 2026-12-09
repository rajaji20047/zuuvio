package com.nuvio.clone

import android.app.Application
import com.nuvio.clone.data.MediaRepository
import com.nuvio.clone.data.local.AppPreferencesRepository
import com.nuvio.clone.data.remote.StremioAddonClient
import com.nuvio.clone.data.remote.TmdbClient
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class NuvioApplication : Application() {
    lateinit var preferencesRepository: AppPreferencesRepository
        private set

    lateinit var mediaRepository: MediaRepository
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
    }
}
