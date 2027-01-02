package com.example.data.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class OtaSyncResult(
    val updatedShards: List<String>,
    val totalChecked: Int,
    val remoteGeneratedAt: String,
    val error: String? = null
)

/**
 * Lightweight over-the-air catalog shard sync service.
 * Compares remote SHA-256 shardHashes from meta.json against locally cached hashes
 * and downloads only changed JSON shards into app-internal storage.
 */
class OtaShardSyncService(
    private val context: Context,
    private val baseUrl: String = DEFAULT_BASE_URL
) {
    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val cacheDir by lazy {
        File(context.filesDir, "ota_shards").apply { mkdirs() }
    }

    suspend fun syncChangedShards(): OtaSyncResult = withContext(Dispatchers.IO) {
        try {
            val metaText = fetchText("$baseUrl/meta.json")
                ?: return@withContext OtaSyncResult(emptyList(), 0, "", "Remote manifest unreachable")
            val metaJson = JSONObject(metaText)
            val generatedAt = metaJson.optString("generatedAt", "")
            val remoteHashes = metaJson.optJSONObject("shardHashes")
                ?: return@withContext OtaSyncResult(emptyList(), 0, generatedAt)

            val updated = mutableListOf<String>()
            var checked = 0
            val keys = remoteHashes.keys()
            while (keys.hasNext()) {
                val shardName = keys.next()
                if (shardName !in TARGET_SHARDS) continue
                checked += 1
                val remoteHash = remoteHashes.optString(shardName, "")
                val localHash = prefs.getString("hash_$shardName", "").orEmpty()
                val localFile = File(cacheDir, shardName)
                if (remoteHash.isNotBlank() && (remoteHash != localHash || !localFile.exists())) {
                    val body = fetchText("$baseUrl/$shardName")
                    if (!body.isNullOrBlank()) {
                        localFile.writeText(body)
                        prefs.edit()
                            .putString("hash_$shardName", remoteHash)
                            .apply()
                        updated += shardName
                    }
                }
            }
            if (generatedAt.isNotBlank()) {
                prefs.edit()
                    .putString(KEY_LAST_SYNC_AT, generatedAt)
                    .putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis())
                    .apply()
            }
            OtaSyncResult(updated, checked, generatedAt)
        } catch (t: Throwable) {
            OtaSyncResult(emptyList(), 0, "", t.message ?: "OTA sync skipped")
        }
    }

    fun cachedShardFile(shardName: String): File? {
        val f = File(cacheDir, shardName)
        return if (f.exists() && f.length() > 10L) f else null
    }

    fun lastSyncedManifestDate(): String = prefs.getString(KEY_LAST_SYNC_AT, "").orEmpty()

    private fun fetchText(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://prakashsuvedi.github.io/SauraTV/data"
        private const val PREFS_NAME = "sauratv_ota_shards"
        private const val KEY_LAST_SYNC_AT = "last_manifest_generated_at"
        private const val KEY_LAST_CHECK_MS = "last_check_ms"
        private val TARGET_SHARDS = setOf(
            "cinema.json",
            "live.json",
            "series.json",
            "study.json",
            "kids.json",
            "sportsNews.json"
        )
    }
}
