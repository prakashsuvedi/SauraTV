package com.example

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

/**
 * Configures memory-aware image loading across flagship phones, tablets,
 * and low-RAM Android TV / STB devices (`isLowRamDevice`).
 */
class VyoraApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val lowRam = am?.isLowRamDevice == true

        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (lowRam) 0.12 else 0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("vyora_img_cache"))
                    .maxSizeBytes(if (lowRam) 40L * 1024L * 1024L else 100L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(lowRam)
            .crossfade(!lowRam)
            .respectCacheHeaders(true)
            .build()
    }
}
