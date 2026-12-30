package com.example.monetization

import com.example.BuildConfig
import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.GenreCatalog
import com.example.data.model.MaturityRating
import com.example.player.StreamUrlUtils

enum class MonetizableSourcePolicy {
    /**
     * Direct public-domain / CC-BY MP4 VOD streams hosted outside YouTube.
     * Eligible for frequency-capped pre-roll or optional Rewarded Ad-Free Pass.
     */
    DIRECT_VOD_PRE_ROLL_ELIGIBLE,

    /**
     * 24/7 Live TV HLS/DASH broadcasts. Instant channel zapping with zero pre-roll interruption.
     */
    LIVE_HLS_NO_PREROLL,

    /**
     * Official YouTube embeds. Strictly zero competing AdMob overlays or pre-rolls per YouTube ToS.
     */
    YOUTUBE_TOS_AD_FREE_OVERLAY,

    /**
     * Authorized external partner portals (ICC.tv, FIFA+, Olympics.com) opened in browser.
     */
    EXTERNAL_PARTNER_PORTAL
}

enum class ConsentFlowStatus(val label: String) {
    UNKNOWN("Checking Privacy Consent"),
    REQUIRED("Consent Required"),
    OBTAINED("Consent Configured"),
    NOT_REQUIRED("Standard Ads Ready"),
    ERROR("Offline / Default")
}

data class AdUnitConfiguration(
    val nativeUnitId: String,
    val interstitialUnitId: String,
    val rewardedUnitId: String,
    val isUsingTestUnits: Boolean
) {
    companion object {
        const val TEST_NATIVE_ID = "ca-app-pub-3940256099942544/2247696110"
        const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
        const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

        fun resolve(isDebugBuild: Boolean = BuildConfig.DEBUG): AdUnitConfiguration {
            if (isDebugBuild) {
                return AdUnitConfiguration(
                    nativeUnitId = TEST_NATIVE_ID,
                    interstitialUnitId = TEST_INTERSTITIAL_ID,
                    rewardedUnitId = TEST_REWARDED_ID,
                    isUsingTestUnits = true
                )
            }
            val nativeId = BuildConfig.ADMOB_NATIVE_UNIT_ID.ifBlank { TEST_NATIVE_ID }
            val interstitialId = BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID.ifBlank { TEST_INTERSTITIAL_ID }
            val rewardedId = BuildConfig.ADMOB_REWARDED_UNIT_ID.ifBlank { TEST_REWARDED_ID }
            val anyTest = nativeId == TEST_NATIVE_ID ||
                interstitialId == TEST_INTERSTITIAL_ID ||
                rewardedId == TEST_REWARDED_ID
            return AdUnitConfiguration(
                nativeUnitId = nativeId,
                interstitialUnitId = interstitialId,
                rewardedUnitId = rewardedId,
                isUsingTestUnits = anyTest
            )
        }
    }
}

data class MonetizationRuntimeState(
    val consentStatus: ConsentFlowStatus = ConsentFlowStatus.UNKNOWN,
    val isPrivacyOptionsRequired: Boolean = false,
    val canRequestAds: Boolean = false,
    val isMobileAdsInitialized: Boolean = false,
    val isNativeAdReady: Boolean = false,
    val isInterstitialReady: Boolean = false,
    val isRewardedReady: Boolean = false,
    val isUsingTestUnits: Boolean = BuildConfig.DEBUG,
    val lastAdNotice: String? = null
)

data class VodPreRollRequest(
    val channel: ChannelEntity,
    val resumePositionMs: Long,
    val onAllowed: (String) -> Unit
)

object StreamMonetizationClassifier {

    const val DEFAULT_VOD_COOLDOWN_MS: Long = 15L * 60L * 1000L
    const val AD_FREE_REWARD_DURATION_MS: Long = 60L * 60L * 1000L

    fun classify(channel: ChannelEntity): MonetizableSourcePolicy {
        val url = channel.streamUrl.trim()
        if (StreamUrlUtils.isLivePortalUrl(url)) {
            return MonetizableSourcePolicy.EXTERNAL_PARTNER_PORTAL
        }
        if (channel.contentType == ContentSourceType.YOUTUBE ||
            StreamUrlUtils.extractYouTubeVideoId(url) != null ||
            url.contains("youtube.com", ignoreCase = true) ||
            url.contains("youtu.be", ignoreCase = true)
        ) {
            return MonetizableSourcePolicy.YOUTUBE_TOS_AD_FREE_OVERLAY
        }
        if (channel.contentType == ContentSourceType.LIVE_TV ||
            channel.contentType.isAudioOnly ||
            StreamUrlUtils.isWebEmbedStream(url, channel.contentType)
        ) {
            return MonetizableSourcePolicy.LIVE_HLS_NO_PREROLL
        }
        return if (channel.contentType == ContentSourceType.VOD &&
            StreamUrlUtils.isDirectMediaStream(url)
        ) {
            MonetizableSourcePolicy.DIRECT_VOD_PRE_ROLL_ELIGIBLE
        } else {
            MonetizableSourcePolicy.LIVE_HLS_NO_PREROLL
        }
    }

    fun isAdFreePassActive(
        adFreePassExpiryMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = adFreePassExpiryMs > nowMs

    fun remainingAdFreeMinutes(
        adFreePassExpiryMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val diff = adFreePassExpiryMs - nowMs
        if (diff <= 0L) return 0
        return ((diff + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
    }

    fun isChildDirectedOrFamilySafe(channel: ChannelEntity): Boolean {
        val g = channel.genresCsv
        return MaturityRating.fromCode(channel.maturityRating) == MaturityRating.G ||
            GenreCatalog.matchesGenre(channel, "Kids") ||
            GenreCatalog.matchesGenre(channel, "Animated") ||
            g.contains("Children", ignoreCase = true) ||
            g.contains("Cartoon", ignoreCase = true) ||
            channel.category.contains("Kids", ignoreCase = true) ||
            channel.category.contains("Cartoon", ignoreCase = true)
    }

    fun isVodPreRollEligible(
        channel: ChannelEntity,
        adFreePassExpiryMs: Long,
        lastVodAdShownAtMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        cooldownMs: Long = DEFAULT_VOD_COOLDOWN_MS
    ): Boolean {
        if (isChildDirectedOrFamilySafe(channel)) {
            return false
        }
        if (classify(channel) != MonetizableSourcePolicy.DIRECT_VOD_PRE_ROLL_ELIGIBLE) {
            return false
        }
        if (isAdFreePassActive(adFreePassExpiryMs, nowMs)) {
            return false
        }
        if (lastVodAdShownAtMs > 0L && (nowMs - lastVodAdShownAtMs) < cooldownMs) {
            return false
        }
        return true
    }
}
