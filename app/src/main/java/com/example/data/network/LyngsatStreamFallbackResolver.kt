package com.example.data.network

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * High-speed in-memory mirror pool and parallel fallback prober for Live TV HLS streams.
 * Prevents slow 15–25s stalls when a primary broadcaster URL hiccups by racing cached
 * LyngSat / IPTV-Org alternate URLs concurrently with tight connect/read timeouts.
 */
object LyngsatStreamFallbackResolver {

    private const val MAX_MIRRORS_PER_CHANNEL = 6
    private const val DEFAULT_RACE_TIMEOUT_MS = 2_600L

    private val mirrorPool = ConcurrentHashMap<String, List<String>>()

    private val fastProbeClient = OkHttpClient.Builder()
        .connectTimeout(2_000, TimeUnit.MILLISECONDS)
        .readTimeout(2_200, TimeUnit.MILLISECONDS)
        .callTimeout(2_500, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun normalizeChannelKey(rawName: String): String =
        rawName.lowercase()
            .replace(Regex("""\b(hd|fhd|sd|4k|uhd|live|tv|channel|official)\b"""), "")
            .replace(Regex("""[^a-z0-9]"""), "")
            .ifBlank { rawName.lowercase().replace(Regex("""[^a-z0-9]"""), "") }

    fun registerMirror(channelName: String, url: String) {
        if (!url.startsWith("https://", ignoreCase = true)) return
        val key = normalizeChannelKey(channelName)
        if (key.isBlank()) return
        mirrorPool.compute(key) { _, existing ->
            val updated = buildList {
                existing?.let { addAll(it) }
                if (existing == null || url !in existing) add(url)
            }
            updated.take(MAX_MIRRORS_PER_CHANNEL)
        }
    }

    fun registerMirrors(channelName: String, urls: Iterable<String>) {
        urls.forEach { registerMirror(channelName, it) }
    }

    fun candidateMirrorsFor(
        channelName: String,
        primaryUrl: String,
        backupUrl: String? = null
    ): List<String> {
        val key = normalizeChannelKey(channelName)
        return buildList {
            if (!backupUrl.isNullOrBlank() && backupUrl.startsWith("https://", true) && backupUrl != primaryUrl) {
                add(backupUrl)
            }
            mirrorPool[key].orEmpty().forEach { url ->
                if (url != primaryUrl && url !in this) add(url)
            }
        }.distinct().take(MAX_MIRRORS_PER_CHANNEL)
    }

    fun cachedMirrorCount(): Int = mirrorPool.values.sumOf { it.size }

    fun clearForTests() {
        mirrorPool.clear()
    }

    /**
     * Races candidate HLS URLs in parallel and immediately returns the FIRST reachable mirror
     * (HTTP 200/206 with valid HLS/media response) within [timeoutMs].
     */
    suspend fun resolveFastestWorkingMirror(
        candidates: List<String>,
        timeoutMs: Long = DEFAULT_RACE_TIMEOUT_MS,
        probeFn: suspend (String) -> Boolean = { url -> fastProbeHttpsUrl(url) }
    ): String? = withContext(Dispatchers.IO) {
        val clean = candidates
            .filter { it.startsWith("https://", ignoreCase = true) }
            .distinct()
            .take(MAX_MIRRORS_PER_CHANNEL)
        if (clean.isEmpty()) return@withContext null

        withTimeoutOrNull(timeoutMs) {
            coroutineScope {
                val winner = CompletableDeferred<String?>()
                val remaining = AtomicInteger(clean.size)
                val jobs = mutableListOf<Job>()
                clean.forEach { url ->
                    jobs += launch(Dispatchers.IO) {
                        val ok = runCatching { probeFn(url) }.getOrDefault(false)
                        if (ok) {
                            winner.complete(url)
                        } else if (remaining.decrementAndGet() == 0) {
                            winner.complete(null)
                        }
                    }
                }
                val result = winner.await()
                jobs.forEach { it.cancel() }
                result
            }
        }
    }

    private fun fastProbeHttpsUrl(url: String): Boolean {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "VYORATV/2.0 (Android OTT)")
                .header("Range", "bytes=0-1023")
                .get()
                .build()
            fastProbeClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful && res.code != 206) return false
                val contentType = res.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) return false
                val sample = res.body?.string()?.take(512).orEmpty()
                if (url.contains(".m3u8", true)) {
                    sample.contains("#EXTM3U", ignoreCase = true)
                } else {
                    res.code == 200 || res.code == 206
                }
            }
        } catch (_: Exception) {
            false
        }
    }
}
