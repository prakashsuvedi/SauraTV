package com.example.data.network

import android.content.Context
import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.MaturityRating
import com.example.data.model.VerificationStatus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStream

@Serializable
private data class BundledChannelDto(
    val id: String = "",
    val name: String = "",
    val countryCode: String = "gl",
    val countryName: String = "Global",
    val flagEmoji: String = "🌐",
    val category: String = "Entertainment",
    val streamUrl: String = "",
    val lyngsatPageUrl: String = "",
    val logoUrl: String = "",
    val language: String = "English",
    val audioLanguages: String = "English",
    val maturityRating: String = "PG",
    val isFeatured: Boolean = false,
    val verificationStatus: String = "VERIFIED",
    val sourceOrigin: String = "VYORA_VERIFIED",
    val sourceType: String = "LIVE_TV",
    val durationLabel: String = "",
    val creatorHandle: String = "",
    val description: String = "",
    val isPublished: Boolean = true,
    val qualityLabel: String = "HD",
    val ratingScore: Float = 4.5f,
    val reviewCount: Int = 25,
    val releaseYear: Int = 0,
    val genresCsv: String = "",
    val hasCaptions: Boolean = false,
    val probeSummary: String = "",
    val seriesId: String = "",
    val seriesTitle: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val imdbRating: Float = 0f,
    val rottenTomatoesScore: Int = 0,
    val acclaimBadge: String = "",
    val curatedRank: Int = 999
)

/**
 * Loads the pre-verified, 100% piracy-free catalog bundled at
 * `app/src/main/assets/vyora_verified_catalog.json` (IPTV-Org legal FTA TV,
 * Internet Archive public-domain & institutional MP4s, Official Studio oEmbed-verified
 * YouTube releases, Radio Browser HTTPS FM stations, and RSS HTTPS Podcast episodes).
 */
object BundledCatalogLoader {

    const val ASSET_FILE_NAME = "vyora_verified_catalog.json"

    private val json = Json { ignoreUnknownKeys = true }

    fun loadFromAssets(context: Context): List<ChannelEntity> =
        runCatching {
            context.assets.open(ASSET_FILE_NAME).use { stream ->
                loadFromStream(stream)
            }
        }.getOrDefault(emptyList())

    fun loadFromStream(inputStream: InputStream): List<ChannelEntity> {
        val text = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        if (text.isBlank()) return emptyList()
        val dtos = json.decodeFromString<List<BundledChannelDto>>(text)
        val out = ArrayList<ChannelEntity>(dtos.size)
        for (dto in dtos) {
            if (dto.id.isBlank() || dto.name.isBlank() || !dto.streamUrl.startsWith("https://", ignoreCase = true)) {
                continue
            }
            val type = ContentSourceType.fromName(dto.sourceType)
            out += ChannelEntity(
                id = dto.id,
                name = dto.name,
                countryCode = dto.countryCode.ifBlank { "gl" },
                countryName = dto.countryName.ifBlank { "Global" },
                flagEmoji = dto.flagEmoji.ifBlank { "🌐" },
                category = dto.category.ifBlank { "Entertainment" },
                streamUrl = dto.streamUrl,
                lyngsatPageUrl = dto.lyngsatPageUrl.ifBlank { dto.streamUrl },
                logoUrl = dto.logoUrl.takeIf { it.startsWith("https://", true) }.orEmpty(),
                language = dto.language.ifBlank { "English" },
                audioLanguages = dto.audioLanguages.ifBlank { "English" },
                maturityRating = MaturityRating.fromCode(dto.maturityRating).code,
                isFeatured = dto.isFeatured,
                verificationStatus = VerificationStatus.VERIFIED.name,
                sourceOrigin = dto.sourceOrigin.ifBlank { "VYORA_VERIFIED" },
                sourceType = type.name,
                durationLabel = dto.durationLabel.ifBlank { type.shortLabel },
                creatorHandle = dto.creatorHandle,
                description = dto.description.replace(
                    Regex("Vyora\\s*TV|VYORATV|Prism\\s*TV|sauraTV", RegexOption.IGNORE_CASE),
                    "SauraTV"
                ),
                isPublished = dto.isPublished,
                qualityLabel = dto.qualityLabel.ifBlank { "HD" },
                ratingScore = dto.ratingScore,
                reviewCount = dto.reviewCount,
                releaseYear = dto.releaseYear,
                genresCsv = dto.genresCsv,
                hasCaptions = dto.hasCaptions,
                probeSummary = dto.probeSummary,
                seriesId = dto.seriesId,
                seriesTitle = dto.seriesTitle,
                seasonNumber = dto.seasonNumber,
                episodeNumber = dto.episodeNumber,
                imdbRating = dto.imdbRating,
                rottenTomatoesScore = dto.rottenTomatoesScore,
                acclaimBadge = dto.acclaimBadge,
                curatedRank = dto.curatedRank
            )
        }
        return out
    }
}
