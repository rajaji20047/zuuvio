package com.zuuvio.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.annotation.ExperimentalCoilApi
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.zuuvio.app.data.MediaRepository
import com.zuuvio.app.data.local.AppPreferencesRepository
import com.zuuvio.app.data.reikai.ImdbRatings
import com.zuuvio.app.data.reikai.OpenSubtitles
import com.zuuvio.app.data.reikai.SourceHealth
import com.zuuvio.app.data.remote.StremioAddonClient
import com.zuuvio.app.data.remote.TmdbClient
import com.zuuvio.app.data.remote.TrackingSyncClient
import com.zuuvio.app.data.remote.ZuuvioDns
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class ZuuvioApplication : Application(), ImageLoaderFactory {
    lateinit var preferencesRepository: AppPreferencesRepository
        private set

    lateinit var mediaRepository: MediaRepository
        private set

    lateinit var trackingSyncClient: TrackingSyncClient
        private set

    private lateinit var sharedOkHttpClient: OkHttpClient

    override fun onCreate() {
        super.onCreate()
        SourceHealth.init(this)
        ImdbRatings.init(this)
        OpenSubtitles.init(this)

        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            encodeDefaults = true
        }

        val dns = ZuuvioDns(json)

        sharedOkHttpClient = OkHttpClient.Builder()
            .dns(dns)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
                    .build()
                chain.proceed(req)
            }
            .build()

        val tmdbClient = TmdbClient(sharedOkHttpClient, json)
        val addonClient = StremioAddonClient(sharedOkHttpClient, json)

        preferencesRepository = AppPreferencesRepository(this, json)
        mediaRepository = MediaRepository(this, tmdbClient, addonClient)
        trackingSyncClient = TrackingSyncClient(sharedOkHttpClient, json)
    }

    @OptIn(ExperimentalCoilApi::class)
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient(sharedOkHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(150L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
    }
}
