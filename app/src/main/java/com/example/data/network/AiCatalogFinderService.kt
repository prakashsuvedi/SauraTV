package com.example.data.network

import android.util.Log
import com.example.data.model.ChannelWithPrograms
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
data class AiFinderRecommendationDto(
    val channelId: String = "",
    val reason: String = ""
)

@Serializable
data class AiFinderResponseDto(
    val assistantMessage: String = "",
    val recommendations: List<AiFinderRecommendationDto> = emptyList()
)

data class AiFinderMatch(
    val channel: ChannelWithPrograms,
    val reason: String
)

data class AiFinderResult(
    val assistantMessage: String,
    val matches: List<AiFinderMatch>
)

sealed interface AiFinderUiState {
    data object Idle : AiFinderUiState
    data object Loading : AiFinderUiState
    data class Success(
        val query: String,
        val assistantMessage: String,
        val matches: List<AiFinderMatch>
    ) : AiFinderUiState
    data class Error(val message: String) : AiFinderUiState
}

class AiCatalogFinderService {

    companion object {
        private const val TAG = "AiCatalogFinder"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

        fun parseStructuredFinderResponse(
            rawJson: String,
            catalogById: Map<String, ChannelWithPrograms>
        ): AiFinderResult {
            val cleaned = rawJson.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val dto = jsonParser.decodeFromString(AiFinderResponseDto.serializer(), cleaned)
            val resolvedMatches = dto.recommendations
                .distinctBy { it.channelId }
                .mapNotNull { rec ->
                    val item = catalogById[rec.channelId] ?: return@mapNotNull null
                    AiFinderMatch(
                        channel = item,
                        reason = rec.reason.trim().ifBlank {
                            "${item.channel.contentType.label} • ${item.channel.category}"
                        }
                    )
                }
                .take(5)
            val summary = dto.assistantMessage.trim().ifBlank {
                if (resolvedMatches.isNotEmpty()) {
                    "Here are top matches from the SauraTV catalog."
                } else {
                    "No exact matches found in the verified catalog."
                }
            }
            return AiFinderResult(
                assistantMessage = summary,
                matches = resolvedMatches
            )
        }
    }

    private val finderResponseSchema = Schema.obj(
        properties = mapOf(
            "assistantMessage" to Schema.string(
                description = "Friendly 1-2 sentence summary answering the viewer's request based strictly on the matched catalog items."
            ),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "channelId" to Schema.string(description = "Exact channelId from the provided catalog list"),
                        "reason" to Schema.string(description = "Concise 1-sentence reason why this matches the request")
                    )
                ),
                description = "Up to 5 matching Live TV channels, series, YouTube channels, or VOD movies ordered best-first."
            )
        )
    )

    private fun finderConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = finderResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = finderConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = finderConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary AI model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun findMatchingStreams(
        userQuery: String,
        catalog: List<ChannelWithPrograms>
    ): AiFinderResult {
        val compactCatalog = catalog
            .take(80)
            .joinToString("\n") { item ->
                val ch = item.channel
                val epgTitle = item.currentProgram?.title?.take(60).orEmpty()
                val seriesTag = if (ch.isSeriesEpisode) "Series:${ch.seriesTitle} ${ch.episodeCodeLabel}" else ""
                "- id=${ch.id} | title=${ch.name} | type=${ch.sourceType} | cat=${ch.category} | " +
                    "genres=${ch.genresCsv} | lang=${ch.language} | country=${ch.countryName} | " +
                    "quality=${ch.qualityLabel} | rating=${ch.formattedRating} | $seriesTag | now=${epgTitle}"
            }

        val prompt = buildString {
            appendLine("You are the SauraTV discovery assistant.")
            appendLine("Pick up to 5 best matching items strictly from the catalog below for the viewer's request.")
            appendLine("Only return channelId values that appear verbatim in the catalog.")
            appendLine()
            appendLine("Viewer request: \"$userQuery\"")
            appendLine()
            appendLine("Verified Catalog:")
            appendLine(compactCatalog)
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }

        val catalogById = catalog.associateBy { it.channel.id }
        return parseStructuredFinderResponse(jsonText, catalogById)
    }
}
