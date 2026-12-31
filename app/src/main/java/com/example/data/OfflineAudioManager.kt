package com.example.data

import android.content.Context
import com.example.data.model.AudioStoryEpisodeDto
import com.example.data.model.AudioStoryShowDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class OfflineDownloadStatus {
    NOT_SAVED,
    DOWNLOADING,
    SAVED,
    ERROR
}

@Serializable
data class OfflineAudioRecord(
    val episodeId: String,
    val showId: String = "",
    val showTitle: String = "",
    val title: String = "",
    val fileName: String,
    val byteSize: Long = 0L,
    val durationLabel: String = "",
    val language: String = "",
    val artworkUrl: String = "",
    val savedAtMs: Long = 0L
)

data class OfflineAudioUiState(
    val episodeId: String,
    val status: OfflineDownloadStatus,
    val progressPct: Int = 0,
    val byteSize: Long = 0L,
    val localPath: String? = null,
    val record: OfflineAudioRecord? = null,
    val errorMessage: String? = null
)

class OfflineAudioManager(context: Context) {

    private val appContext = context.applicationContext
    private val audioDir = File(appContext.filesDir, "offline_audio").apply { mkdirs() }
    private val indexFile = File(audioDir, "offline_audio_index.json")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val indexLock = Any()

    private val _states = MutableStateFlow<Map<String, OfflineAudioUiState>>(emptyMap())
    val states: StateFlow<Map<String, OfflineAudioUiState>> = _states.asStateFlow()

    init {
        reloadIndexFromDisk()
    }

    private fun safeFileName(episodeId: String): String {
        val clean = episodeId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return "${clean.take(96)}.mp3"
    }

    private fun reloadIndexFromDisk() {
        synchronized(indexLock) {
            if (!indexFile.exists()) {
                _states.value = emptyMap()
                return
            }
            val parsed = runCatching {
                json.decodeFromString<List<OfflineAudioRecord>>(indexFile.readText())
            }.getOrDefault(emptyList())

            val validRecords = mutableListOf<OfflineAudioRecord>()
            val nextStates = LinkedHashMap<String, OfflineAudioUiState>()
            for (record in parsed) {
                val target = File(audioDir, record.fileName)
                if (target.exists() && target.length() > 0L) {
                    val actualSize = target.length()
                    val updated = if (actualSize != record.byteSize) record.copy(byteSize = actualSize) else record
                    validRecords += updated
                    nextStates[updated.episodeId] = OfflineAudioUiState(
                        episodeId = updated.episodeId,
                        status = OfflineDownloadStatus.SAVED,
                        progressPct = 100,
                        byteSize = actualSize,
                        localPath = target.absolutePath,
                        record = updated
                    )
                }
            }
            if (validRecords.size != parsed.size) {
                writeIndexLocked(validRecords)
            }
            _states.value = nextStates
        }
    }

    private fun writeIndexLocked(records: List<OfflineAudioRecord>) {
        runCatching {
            val tmp = File(audioDir, "offline_audio_index.json.tmp")
            tmp.writeText(json.encodeToString(records))
            if (indexFile.exists()) indexFile.delete()
            tmp.renameTo(indexFile)
        }
    }

    private fun readIndexLocked(): MutableList<OfflineAudioRecord> {
        if (!indexFile.exists()) return mutableListOf()
        return runCatching {
            json.decodeFromString<List<OfflineAudioRecord>>(indexFile.readText()).toMutableList()
        }.getOrDefault(mutableListOf())
    }

    fun resolvePlayableUrl(episodeId: String, remoteUrl: String): String {
        val current = _states.value[episodeId]
        val localPath = current?.localPath
        if (current?.status == OfflineDownloadStatus.SAVED && !localPath.isNullOrBlank()) {
            val file = File(localPath)
            if (file.exists() && file.length() > 0L) {
                return file.toURI().toString()
            }
        }
        return remoteUrl
    }

    fun isSavedOffline(episodeId: String): Boolean {
        val current = _states.value[episodeId] ?: return false
        val localPath = current.localPath ?: return false
        return current.status == OfflineDownloadStatus.SAVED && File(localPath).let { it.exists() && it.length() > 0L }
    }

    fun startDownload(show: AudioStoryShowDto, episode: AudioStoryEpisodeDto) {
        if (episode.audioUrl.isBlank() || isSavedOffline(episode.id)) return
        if (activeJobs[episode.id]?.isActive == true) return

        val fileName = safeFileName(episode.id)
        val targetFile = File(audioDir, fileName)
        val partFile = File(audioDir, "$fileName.part")

        _states.update { cur ->
            cur + (
                episode.id to OfflineAudioUiState(
                    episodeId = episode.id,
                    status = OfflineDownloadStatus.DOWNLOADING,
                    progressPct = 0
                )
            )
        }

        val job = scope.launch {
            try {
                if (partFile.exists()) partFile.delete()
                val req = Request.Builder()
                    .url(episode.audioUrl)
                    .header("User-Agent", "SauraTV-Android/1.2")
                    .build()

                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        error("HTTP ${res.code}")
                    }
                    val body = res.body ?: error("Empty response")
                    val contentLength = body.contentLength()
                    var downloaded = 0L
                    var lastReportedPct = -1

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (isActive) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val pct = if (contentLength > 0L) {
                                    ((downloaded * 100L) / contentLength).toInt().coerceIn(0, 99)
                                } else {
                                    ((downloaded / 262_144L).toInt() * 7).coerceIn(5, 95)
                                }
                                if (pct != lastReportedPct) {
                                    lastReportedPct = pct
                                    _states.update { cur ->
                                        cur + (
                                            episode.id to OfflineAudioUiState(
                                                episodeId = episode.id,
                                                status = OfflineDownloadStatus.DOWNLOADING,
                                                progressPct = pct,
                                                byteSize = downloaded
                                            )
                                        )
                                    }
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!isActive) {
                        partFile.delete()
                        throw CancellationException("Download cancelled")
                    }

                    if (targetFile.exists()) targetFile.delete()
                    val renamed = partFile.renameTo(targetFile)
                    if (!renamed || !targetFile.exists() || targetFile.length() == 0L) {
                        error("Unable to finalize offline file")
                    }

                    val finalSize = targetFile.length()
                    val record = OfflineAudioRecord(
                        episodeId = episode.id,
                        showId = show.id,
                        showTitle = show.title,
                        title = episode.title,
                        fileName = fileName,
                        byteSize = finalSize,
                        durationLabel = episode.durationLabel,
                        language = show.language,
                        artworkUrl = show.artworkUrl,
                        savedAtMs = System.currentTimeMillis()
                    )

                    synchronized(indexLock) {
                        val updatedList = readIndexLocked().filterNot { it.episodeId == episode.id }.toMutableList()
                        updatedList.add(0, record)
                        writeIndexLocked(updatedList)
                    }

                    _states.update { cur ->
                        cur + (
                            episode.id to OfflineAudioUiState(
                                episodeId = episode.id,
                                status = OfflineDownloadStatus.SAVED,
                                progressPct = 100,
                                byteSize = finalSize,
                                localPath = targetFile.absolutePath,
                                record = record
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                partFile.delete()
                _states.update { cur -> cur - episode.id }
            } catch (e: Exception) {
                partFile.delete()
                _states.update { cur ->
                    cur + (
                        episode.id to OfflineAudioUiState(
                            episodeId = episode.id,
                            status = OfflineDownloadStatus.ERROR,
                            errorMessage = e.localizedMessage ?: "Download failed"
                        )
                    )
                }
            } finally {
                activeJobs.remove(episode.id)
            }
        }
        activeJobs[episode.id] = job
    }

    fun deleteDownload(episodeId: String) {
        activeJobs.remove(episodeId)?.cancel()
        scope.launch {
            synchronized(indexLock) {
                val records = readIndexLocked()
                val match = records.firstOrNull { it.episodeId == episodeId }
                val fileName = match?.fileName ?: safeFileName(episodeId)
                File(audioDir, fileName).delete()
                File(audioDir, "$fileName.part").delete()
                writeIndexLocked(records.filterNot { it.episodeId == episodeId })
            }
            _states.update { cur -> cur - episodeId }
        }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "Offline"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb)
            else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
        }
    }
}
