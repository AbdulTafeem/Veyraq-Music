package com.ivor.ivormusic

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.ivor.ivormusic.data.CrashReporter
import com.ivor.ivormusic.data.LocalVideoThumbnailFetcher
import com.ivor.ivormusic.data.proxy.KodaProxy
import com.ivor.ivormusic.data.proxy.buildThroughProxy
import okhttp3.OkHttpClient
import java.util.concurrent.Executors

class IvorMusicApplication : Application(), ImageLoaderFactory {

    private val startupExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "VeyraqStartupWorker").apply { priority = Thread.NORM_PRIORITY - 1 }
    }

    override fun attachBaseContext(base: android.content.Context) {
        val localized = com.ivor.ivormusic.util.AppLocaleManager.wrapContext(base)
        super.attachBaseContext(localized)
        KodaProxy.install(localized)
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        com.ivor.ivormusic.util.AppLocaleManager.syncFromSystem(this)
    }

    override fun onCreate() {
        super.onCreate()
        // CrashReporter stays synchronous on main thread to catch first-frame crashes
        CrashReporter.install(this)

        KodaProxy.addRouteListener {
            com.ivor.ivormusic.data.VideoStreamResolutionCache.dropResolved()
        }

        // Defer WorkManager, Discord RPC & OfflineKeeper off main thread for instant cold start
        val appContext = applicationContext
        startupExecutor.execute {
            runCatching { com.ivor.ivormusic.work.UploadCheckWorker.sync(appContext) }
            runCatching { com.ivor.ivormusic.work.ScheduledBackupWorker.sync(appContext) }
            runCatching { com.ivor.ivormusic.presence.DiscordPresenceManager.start(appContext) }
            runCatching { com.ivor.ivormusic.data.OfflineKeeper.start(appContext) }
        }
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient { OkHttpClient.Builder().buildThroughProxy() }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(150L * 1024 * 1024)
                    .build()
            }
            .crossfade(160)
            .components {
                add(LocalVideoThumbnailFetcher.Factory(this@IvorMusicApplication))
                add(LocalVideoThumbnailFetcher.ThumbnailKeyer())
                add(com.ivor.ivormusic.data.LocalArtworkFetcher.Factory(this@IvorMusicApplication))
            }
            .build()
}
