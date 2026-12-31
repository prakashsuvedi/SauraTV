package com.example.data.model

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Equal-quota regional pillars mirroring the SauraTV Web v2 value ranking engine.
 */
enum class RegionPillar(val label: String) {
    NEPAL("Nepal"),
    INDIA("India"),
    WEST("West"),
    GLOBAL("Global");
}

/**
 * Deterministic catalog normalization, deduplication, 0–100 Value Score ranking,
 * and equal-quota regional round-robin blending for Android.
 */
object CatalogRankingEngine {
    private val BAD_ART_REGEX = Regex(
        "lyngsat\\.com/logo/|images\\.icc-cricket\\.com|6-4K00Hb1x0|default\\.jpg$",
        RegexOption.IGNORE_CASE
    )
    private val FLAGSHIP_REGEX = Regex(
        "\\b(bbc|cnn|al\\s*jazeera|nhk|dw\\b|france\\s*24|pbs|nasa|npr|bloomberg|sky\\s*news|aaj\\s*tak|ndtv|dd\\s*news|republic|zee\\s*news|wion|india\\s*today|colors|star\\s*plus|sony|kantipur|nepal\\s*television|ntv|image\\s*channel|avenues|sagarmatha|himalaya\\s*tv|news24\\s*nepal|ap1|galaxy\\s*4k|osr\\s*digital|highlights\\s*nepal|rajshri|mosfilm|filmrise)\\b",
        RegexOption.IGNORE_CASE
    )
    private val WEST_COUNTRIES = setOf(
        "us", "gb", "uk", "ca", "au", "nz", "ie", "de", "fr", "it", "es", "nl", "se", "no", "ch"
    )
    private val PSEUDO_LANG_REGEX = Regex("^(global|multi|international|unknown|various|other|indian)$", RegexOption.IGNORE_CASE)
    private val NOISE_TOKEN_REGEX = Regex("\\b(hd|sd|fhd|uhd|4k|1080p|720p|plus|official|live|stream|tv|channel|network|india|nepal)\\b", RegexOption.IGNORE_CASE)
    private val COUNTRY_DEFAULT_LANG = mapOf(
        "np" to "Nepali", "in" to "Hindi", "pk" to "Urdu", "bd" to "Bengali",
        "us" to "English", "gb" to "English", "uk" to "English", "ca" to "English",
        "au" to "English", "nz" to "English", "ie" to "English", "es" to "Spanish",
        "fr" to "French", "de" to "German", "it" to "Italian", "br" to "Portuguese",
        "ru" to "Russian", "jp" to "Japanese", "kr" to "Korean", "cn" to "Chinese",
        "tr" to "Turkish", "sa" to "Arabic", "ae" to "Arabic"
    )
    private val INDIC_LANGS = listOf(
        "Tamil", "Telugu", "Kannada", "Malayalam", "Punjabi",
        "Bengali", "Marathi", "Gujarati", "Bhojpuri", "Urdu"
    )

    fun normalizeLanguage(
        rawLang: String?,
        countryCode: String?,
        title: String = "",
        genres: String = ""
    ): String {
        val cc = countryCode?.trim()?.lowercase(Locale.US).orEmpty()
        val raw = rawLang?.trim().orEmpty()
        val hay = "$raw $title $genres".lowercase(Locale.US)

        if (cc == "np" || hay.contains("nepali") || hay.contains("nepal") ||
            hay.contains("kathmandu") || hay.contains("kantipur") || hay.contains("osr digital")
        ) {
            return "Nepali"
        }
        INDIC_LANGS.firstOrNull { hay.contains(it.lowercase(Locale.US)) }?.let { return it }
        if (hay.contains("hindi") || hay.contains("bollywood") || hay.contains("aaj tak") || hay.contains("doordarshan")) {
            return "Hindi"
        }
        val firstToken = raw.split('/', ',', '|').firstOrNull()?.trim().orEmpty()
        if (firstToken.isNotEmpty() && !PSEUDO_LANG_REGEX.matches(firstToken) && firstToken.length in 3..18) {
            return firstToken.replaceFirstChar { it.titlecase(Locale.US) }
        }
        COUNTRY_DEFAULT_LANG[cc]?.let { return it }
        return "English"
    }

    fun resolveRegionPillar(channel: ChannelEntity): RegionPillar {
        val cc = channel.countryCode.trim().lowercase(Locale.US)
        val lang = channel.language.lowercase(Locale.US)
        val hay = "${channel.name} ${channel.sourceOrigin}".lowercase(Locale.US)

        if (cc == "np" || lang.contains("nepali") || hay.contains("nepal") ||
            hay.contains("kantipur") || hay.contains("osr digital") || hay.contains("kathmandu")
        ) {
            return RegionPillar.NEPAL
        }
        if (cc == "in" || INDIC_LANGS.any { lang.contains(it.lowercase(Locale.US)) } ||
            lang.contains("hindi") || hay.contains("bollywood") || hay.contains("nptel") || hay.contains("aaj tak")
        ) {
            return RegionPillar.INDIA
        }
        if (cc in WEST_COUNTRIES || hay.contains("bbc") || hay.contains("cnn") ||
            hay.contains("nasa") || hay.contains("mit ocw") || hay.contains("filmrise")
        ) {
            return RegionPillar.WEST
        }
        return RegionPillar.GLOBAL
    }

    fun cleanDisplayTitle(raw: String): String =
        raw.replace(Regex("\\b(HD|SD|FHD)\\s+\\1\\b", RegexOption.IGNORE_CASE), "$1")
            .replace(Regex("\\bHD\\s+SD\\b", RegexOption.IGNORE_CASE), "HD")
            .replace(Regex("\\bSD\\s+HD\\b", RegexOption.IGNORE_CASE), "HD")
            .replace(Regex("\\s{2,}"), " ")
            .trim()

    fun canonicalChannelKey(name: String, countryCode: String = ""): String {
        val stripped = name.lowercase(Locale.US)
            .replace(Regex("\\[[^]]*]|\\([^)]*\\)"), " ")
            .replace(NOISE_TOKEN_REGEX, " ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        val deduped = mutableListOf<String>()
        for (tok in stripped.split(Regex("\\s+"))) {
            if (tok.isNotEmpty() && deduped.lastOrNull() != tok) deduped.add(tok)
        }
        val base = deduped.joinToString(" ").ifBlank {
            name.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
        }
        val cc = countryCode.trim().lowercase(Locale.US)
        val suffix = if (cc == "np" || cc == "in") ":$cc" else ""
        return "$base$suffix"
    }

    private fun candidateQualityScore(ch: ChannelEntity): Int {
        var score = 0
        if (ch.verificationStatus == VerificationStatus.VERIFIED.name) score += 25
        if (ch.streamUrl.startsWith("https://", ignoreCase = true)) score += 15
        if (ch.logoUrl.isNotBlank() && !BAD_ART_REGEX.containsMatchIn(ch.logoUrl)) score += 18
        if (ch.qualityLabel.contains("1080") || ch.qualityLabel.contains("4K", ignoreCase = true)) score += 8
        if (ch.latencyMs > 0) score += max(0, 12 - (ch.latencyMs / 250).toInt())
        if (Regex("\\b(hd\\s+hd|sd\\s+sd)\\b", RegexOption.IGNORE_CASE).containsMatchIn(ch.name)) score -= 15
        return score
    }

    fun dedupeLiveChannels(channels: List<ChannelEntity>): List<ChannelEntity> {
        val bestByKey = LinkedHashMap<String, ChannelEntity>()
        val seenUrls = mutableSetOf<String>()
        for (raw in channels) {
            val url = raw.streamUrl.trim()
            if (!url.startsWith("http", ignoreCase = true)) continue
            val urlNorm = url.lowercase(Locale.US).trimEnd('/')
            val cleaned = raw.copy(name = cleanDisplayTitle(raw.name))
            val key = canonicalChannelKey(cleaned.name, cleaned.countryCode)
            val existing = bestByKey[key]
            if (existing == null) {
                if (urlNorm in seenUrls) continue
                bestByKey[key] = cleaned
                seenUrls.add(urlNorm)
            } else if (candidateQualityScore(cleaned) > candidateQualityScore(existing)) {
                bestByKey[key] = cleaned
                seenUrls.add(urlNorm)
            }
        }
        return bestByKey.values.toList()
    }

    /**
     * Deterministic 0–100 Value Score eliminating flat rating ties:
     * Health (25) + Acclaim/Engagement (25) + Freshness (20) + Metadata/Art (15) + Flagship (15).
     */
    fun computeValueScore(
        item: ChannelEntity,
        nowYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): Double {
        var health = 12.0
        if (item.verificationStatus == VerificationStatus.VERIFIED.name) health += 8.0
        if (item.streamUrl.startsWith("https://", ignoreCase = true)) health += 2.0
        val q = item.qualityLabel.lowercase(Locale.US)
        health += when {
            q.contains("4k") || q.contains("2160") -> 2.0
            q.contains("1080") || q.contains("fhd") -> 1.5
            q.contains("720") || q.contains("hd") -> 0.8
            else -> 0.0
        }
        if (item.latencyMs > 0) {
            health += if (item.latencyMs < 600) 1.5 else if (item.latencyMs < 1500) 0.5 else -1.5
        }
        health = health.coerceIn(0.0, 25.0)

        val starNorm = ((item.ratingScore.toDouble() - 2.5) / 2.5).coerceIn(0.0, 1.0)
        val consensusNorm = if (item.criticPositivePct > 0) {
            (item.criticPositivePct / 100.0).coerceIn(0.0, 1.0)
        } else {
            starNorm
        }
        val popNorm = (log10(max(1, item.reviewCount) + 1.0) / 3.8).coerceIn(0.0, 1.0)
        val acclaim = (consensusNorm * 13.0 + starNorm * 5.0 + popNorm * 7.0).coerceIn(0.0, 25.0)

        val freshness = when {
            item.sourceType == ContentSourceType.LIVE_TV.name || item.sourceType == ContentSourceType.RADIO_FM.name -> 16.0
            item.releaseYear > 0 -> {
                val age = max(0, nowYear - item.releaseYear)
                when {
                    age <= 1 -> 19.0
                    age <= 3 -> 16.5
                    age <= 7 -> 14.0
                    age <= 15 -> 11.5
                    item.criticPositivePct >= 88 -> 12.5
                    else -> 8.0
                }
            }
            else -> 9.0
        }

        var art = 0.0
        if (item.logoUrl.isNotBlank() && !BAD_ART_REGEX.containsMatchIn(item.logoUrl)) {
            art += 6.5
            art += if (Regex("maxresdefault|hqdefault|w1280|w780|w500|artworkUrl600", RegexOption.IGNORE_CASE).containsMatchIn(item.logoUrl)) 3.5 else 2.0
        }
        if (item.description.trim().length >= 35) art += 2.5
        if (item.hasCaptions) art += 1.5
        if (item.releaseYear > 1920) art += 1.0
        art = art.coerceIn(0.0, 15.0)

        var sig = 6.0
        if (item.isFeatured) sig += 4.0
        if (FLAGSHIP_REGEX.containsMatchIn("${item.name} ${item.sourceOrigin} ${item.creatorHandle}")) sig += 4.0
        if (item.curatedRank in 1..50) sig += 2.5 else if (item.curatedRank in 51..150) sig += 1.2
        sig = sig.coerceIn(0.0, 15.0)

        val micro = (abs(item.id.hashCode()) % 1000) / 1000.0
        val total = health + acclaim + freshness + art + sig + micro
        return min(99.5, max(40.0, (total * 10.0).roundToInt() / 10.0))
    }

    /**
     * Equal-quota round-robin across NEPAL, INDIA, WEST, and GLOBAL sorted descending by Value Score.
     */
    fun equalQuotaBlend(
        items: List<ChannelEntity>,
        maxItems: Int = items.size
    ): List<ChannelEntity> {
        val buckets = RegionPillar.entries.associateWith { mutableListOf<Pair<ChannelEntity, Double>>() }
        for (item in items) {
            buckets.getValue(resolveRegionPillar(item)).add(item to computeValueScore(item))
        }
        buckets.values.forEach { list -> list.sortByDescending { it.second } }

        val out = mutableListOf<ChannelEntity>()
        var round = 0
        while (out.size < maxItems) {
            var added = false
            for (pillar in RegionPillar.entries) {
                val b = buckets.getValue(pillar)
                if (round < b.size) {
                    out.add(b[round].first)
                    added = true
                    if (out.size >= maxItems) break
                }
            }
            if (!added) break
            round += 1
        }
        return out
    }
}
