package com.example.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
object MediaCacheProvider {

    private const val CACHE_DIR_NAME = "prismtv_media_cache"
    private const val DEFAULT_MAX_BYTES = 256L * 1024L * 1024L

    @Volatile
    private var simpleCache: SimpleCache? = null

    @Volatile
    private var databaseProvider: StandaloneDatabaseProvider? = null

    private val liveNoCacheUrls = ConcurrentHashMap.newKeySet<String>()

    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun markLiveNoCache(url: String) {
        val clean = url.trim().lowercase()
        if (clean.isNotEmpty()) {
            liveNoCacheUrls += clean
            liveNoCacheUrls += clean.substringBefore('?')
        }
    }

    internal fun shouldBypassDiskCache(uriText: String): Boolean {
        val lower = uriText.trim().lowercase()
        if (lower in liveNoCacheUrls || lower.substringBefore('?') in liveNoCacheUrls) {
            return true
        }
        return lower.contains(".m3u8") ||
            lower.contains(".mpd") ||
            lower.contains(".ts") ||
            lower.contains(".m4s") ||
            lower.contains("hls") ||
            lower.contains("/manifest") ||
            lower.contains(".isml") ||
            lower.contains("icecast") ||
            lower.contains("shoutcast") ||
            lower.contains("streamtheworld") ||
            lower.contains("zeno.fm") ||
            lower.contains(".aacp") ||
            lower.contains(".livx") ||
            lower.contains(".nsv") ||
            lower.contains("/live/")
    }

    fun getCache(context: Context, maxCacheMb: Int = 256): SimpleCache {
        return simpleCache ?: synchronized(this) {
            simpleCache ?: run {
                val appContext = context.applicationContext
                val db = databaseProvider ?: StandaloneDatabaseProvider(appContext).also {
                    databaseProvider = it
                }
                val cacheDir = File(appContext.cacheDir, CACHE_DIR_NAME)
                val maxBytes = maxCacheMb.toLong().coerceAtLeast(64L) * 1024L * 1024L
                SimpleCache(
                    cacheDir,
                    LeastRecentlyUsedCacheEvictor(maxBytes.coerceAtMost(DEFAULT_MAX_BYTES * 2)),
                    db
                ).also { simpleCache = it }
            }
        }
    }

    fun createCacheDataSourceFactory(context: Context): DataSource.Factory {
        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(BROWSER_USER_AGENT)
        val upstreamFactory = DefaultDataSource.Factory(context.applicationContext, httpFactory)
        val cachedFactory = CacheDataSource.Factory()
            .setCache(getCache(context))
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        return DataSource.Factory {
            val direct = upstreamFactory.createDataSource()
            val cached = cachedFactory.createDataSource()
            object : DataSource {
                private var active: DataSource = direct

                override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
                    direct.addTransferListener(transferListener)
                    cached.addTransferListener(transferListener)
                }

                override fun open(dataSpec: androidx.media3.datasource.DataSpec): Long {
                    val uriText = dataSpec.uri.toString()
                    active = if (shouldBypassDiskCache(uriText)) direct else cached
                    return active.open(dataSpec)
                }

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
                    active.read(buffer, offset, length)

                override fun getUri(): android.net.Uri? = active.uri

                override fun getResponseHeaders(): Map<String, List<String>> = active.responseHeaders

                override fun close() {
                    active.close()
                }
            }
        }
    }

    fun getCacheUsedBytes(context: Context): Long {
        return try {
            val cache = simpleCache
            if (cache != null) {
                cache.cacheSpace
            } else {
                val dir = File(context.applicationContext.cacheDir, CACHE_DIR_NAME)
                dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }
        } catch (_: Exception) {
            0L
        }
    }

    fun clearCache(context: Context) {
        try {
            val cache = simpleCache
            if (cache != null) {
                cache.keys.toList().forEach { key -> cache.removeResource(key) }
            } else {
                File(context.applicationContext.cacheDir, CACHE_DIR_NAME).deleteRecursively()
            }
        } catch (_: Exception) {
        }
    }
}
