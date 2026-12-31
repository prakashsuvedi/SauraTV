package com.example.data.network

import android.util.Log
import com.example.data.model.BreakingDigestData
import com.example.data.model.BreakingHeadlineItem
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.EpisodeRecapData
import com.example.data.model.MoodPlaylistPick
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class MoodPickDto(
    val channelId: String = "",
    val whyItFits: String = ""
)

@Serializable
private data class MoodPlaylistResponseDto(
    val rationale: String = "",
    val picks: List<MoodPickDto> = emptyList()
)

@Serializable
private data class EpisodeRecapResponseDto(
    val spoilerSafeSummary: String = "",
    val keyHighlights: List<String> = emptyList(),
    val resumeContextNote: String = ""
)

@Serializable
private data class BreakingDigestResponseDto(
    val summary: String = "",
    val bullets: List<String> = emptyList()
)

data class AiMoodResult(
    val rationale: String,
    val picks: List<MoodPlaylistPick>
)

class SauraAiCompanionService {

    companion object {
        private const val TAG = "SauraAiCompanion"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        private val jsonParser = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        private fun cleanJsonBlock(raw: String): String = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    private val moodSchema = Schema.obj(
        properties = mapOf(
            "rationale" to Schema.string(description = "Warm 1-sentence explanation of why this playlist fits the requested mood"),
            "picks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "channelId" to Schema.string(description = "Exact channelId from the catalog list"),
                        "whyItFits" to Schema.string(description = "Crisp 6-10 word reason why this pick fits")
                    )
                ),
                description = "Up to 5 matching catalog items ordered best-first."
            )
        )
    )

    private val recapSchema = Schema.obj(
        properties = mapOf(
            "spoilerSafeSummary" to Schema.string(description = "Calm 2-sentence spoiler-safe catch-up grounded in metadata only"),
            "keyHighlights" to Schema.array(
                items = Schema.string(description = "Short spoiler-free setup point"),
                description = "Up to 3 short bullet points setting context without finale spoilers."
            ),
            "resumeContextNote" to Schema.string(description = "Short orientation note referencing progress or premise")
        )
    )

    private val digestSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Calm, neutral 2-3 sentence 60-second briefing covering Nepal, India & Global stories"),
            "bullets" to Schema.array(
                items = Schema.string(description = "Key regional takeaway"),
                description = "Up to 4 calm regional bullet takeaways."
            )
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun generateStreamJson(schema: Schema, prompt: String): String {
        suspend fun runModel(modelName: String, level: ThinkingLevel): String {
            val model = buildModel(modelName, level, schema)
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            return buffer.toString()
        }

        val raw = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                runModel("gemini-4-hydrogen", ThinkingLevel.LOW)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                runModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Transient primary AI error; failing over", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                runModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
            }
        }

        if (raw.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }
        return cleanJsonBlock(raw)
    }

    suspend fun curateMoodPlaylist(
        moodPrompt: String,
        catalog: List<ChannelWithPrograms>
    ): AiMoodResult {
        val compact = catalog.take(75).joinToString("\n") { item ->
            val ch = item.channel
            "- id=${ch.id} | title=${ch.name} | type=${ch.sourceType} | cat=${ch.category} | " +
                "genres=${ch.genresCsv} | lang=${ch.language} | dur=${ch.durationLabel} | rating=${ch.formattedRating}"
        }
        val prompt = buildString {
            appendLine("You are the calm SauraTV Mood Concierge.")
            appendLine("Select 5 diverse playable items from the verified catalog below matching mood: \"$moodPrompt\".")
            appendLine("Use exact channelId values from the list.")
            appendLine()
            appendLine(compact)
        }
        val json = generateStreamJson(moodSchema, prompt)
        val dto = jsonParser.decodeFromString(MoodPlaylistResponseDto.serializer(), json)
        val byId = catalog.associateBy { it.channel.id }
        val picks = dto.picks
            .distinctBy { it.channelId }
            .mapNotNull { p ->
                val hit = byId[p.channelId] ?: return@mapNotNull null
                MoodPlaylistPick(
                    channel = hit,
                    whyItFits = p.whyItFits.trim().ifBlank { "${hit.channel.language} • ${hit.channel.category}" }
                )
            }
            .take(5)

        return AiMoodResult(
            rationale = dto.rationale.trim().ifBlank { "Curated playlist tailored to \"$moodPrompt\"." },
            picks = picks
        )
    }

    suspend fun generateSpoilerSafeRecap(
        itemId: String,
        title: String,
        category: String,
        description: String,
        progressPct: Int
    ): EpisodeRecapData {
        val prompt = buildString {
            appendLine("Create a calm, strictly spoiler-safe 'Previously On / Catch Me Up' recap for \"$title\" ($category).")
            appendLine("Viewer progress is $progressPct%. NEVER reveal late twists or endings.")
            appendLine("Context: ${description.take(1100)}")
        }
        val json = generateStreamJson(recapSchema, prompt)
        val dto = jsonParser.decodeFromString(EpisodeRecapResponseDto.serializer(), json)
        return EpisodeRecapData(
            itemId = itemId,
            title = title,
            spoilerSafeSummary = dto.spoilerSafeSummary.trim(),
            keyHighlights = dto.keyHighlights.map { it.trim() }.filter { it.isNotBlank() }.take(3),
            resumeContextNote = dto.resumeContextNote.trim().ifBlank {
                if (progressPct > 0) "Safe catch-up at $progressPct%" else "Spoiler-free premise overview"
            }
        )
    }

    suspend fun summarizeBreakingNews(headlines: List<BreakingHeadlineItem>): BreakingDigestData {
        val lines = headlines.take(14).joinToString("\n") { h ->
            "[${h.regionPillar.label}] ${h.sourceName}: ${h.title}"
        }
        val prompt = buildString {
            appendLine("Summarize these verified live news headlines into a calm, balanced 60-second briefing covering Nepal, India & Global/West stories without sensationalism.")
            appendLine()
            appendLine(lines)
        }
        val json = generateStreamJson(digestSchema, prompt)
        val dto = jsonParser.decodeFromString(BreakingDigestResponseDto.serializer(), json)
        return BreakingDigestData(
            summary = dto.summary.trim(),
            bullets = dto.bullets.map { it.trim() }.filter { it.isNotBlank() }.take(4)
        )
    }
}
