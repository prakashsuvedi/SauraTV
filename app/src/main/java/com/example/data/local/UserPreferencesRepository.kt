package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.GenreCatalog
import com.example.data.model.MaturityRating
import com.example.data.model.ThemeMode
import com.example.data.model.ThemePalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "prismtv_prefs")

data class UserPreferences(
    val hasCompletedOnboarding: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val themePalette: ThemePalette = ThemePalette.CINEMATIC_DARK,
    val parentalLockEnabled: Boolean = false,
    val parentalPinHash: String = "",
    val maxAllowedRating: MaturityRating = MaturityRating.TV_14,
    val preferredAudioLanguage: String = "auto",
    val lowLatencyModeEnabled: Boolean = true,
    val offlineCacheLimitMb: Int = 256,
    val verifiedOnlyFilter: Boolean = true,
    val lastSyncTimestamp: Long = 0L,
    val lastXmltvSyncTimestamp: Long = 0L,
    val preferredGenres: List<String> = emptyList(),
    val hdOnlyVodFilter: Boolean = false,
    val adFreePassExpiryMs: Long = 0L,
    val lastVodAdShownAtMs: Long = 0L,
    val completedPlaybackCount: Int = 0,
    val hasRequestedInAppReview: Boolean = false,
    val reminderChannelIds: Set<String> = emptySet(),
    val pendingGuestFavoriteIds: Set<String> = emptySet(),
    val pendingGuestWatchlistIds: Set<String> = emptySet(),
    val favoriteStoryIds: Set<String> = emptySet(),
    val dataSaverEnabled: Boolean = false,
    val preferredRegionLanguage: String = "all",
    val kidsCornerLocked: Boolean = false,
    val bundledCatalogSeedVersion: Int = 0,
    val currentStreakDays: Int = 1,
    val longestStreakDays: Int = 1,
    val lastActiveDateIso: String = "",
    val streakFreezeAvailable: Boolean = true,
    val dailyActiveMinutes: Int = 0
) {
    val hasPinConfigured: Boolean get() = parentalPinHash.isNotEmpty()
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val PARENTAL_LOCK_ENABLED = booleanPreferencesKey("parental_lock_enabled")
        val PARENTAL_PIN_HASH = stringPreferencesKey("parental_pin_hash")
        val MAX_ALLOWED_RATING = stringPreferencesKey("max_allowed_rating")
        val PREFERRED_AUDIO_LANG = stringPreferencesKey("preferred_audio_lang")
        val LOW_LATENCY_MODE = booleanPreferencesKey("low_latency_mode")
        val OFFLINE_CACHE_MB = intPreferencesKey("offline_cache_mb")
        val VERIFIED_ONLY = booleanPreferencesKey("verified_only")
        val LAST_SYNC_TS = longPreferencesKey("last_sync_ts")
        val LAST_XMLTV_SYNC_TS = longPreferencesKey("last_xmltv_sync_ts")
        val PREFERRED_GENRES_CSV = stringPreferencesKey("preferred_genres_csv")
        val HD_ONLY_VOD_FILTER = booleanPreferencesKey("hd_only_vod_filter")
        val AD_FREE_PASS_EXPIRY_MS = longPreferencesKey("ad_free_pass_expiry_ms")
        val LAST_VOD_AD_SHOWN_AT_MS = longPreferencesKey("last_vod_ad_shown_at_ms")
        val COMPLETED_PLAYBACK_COUNT = intPreferencesKey("completed_playback_count")
        val HAS_REQUESTED_IN_APP_REVIEW = booleanPreferencesKey("has_requested_in_app_review")
        val REMINDER_CHANNEL_IDS_CSV = stringPreferencesKey("reminder_channel_ids_csv")
        val PENDING_GUEST_FAVORITE_IDS = stringSetPreferencesKey("pending_guest_favorite_ids")
        val PENDING_GUEST_WATCHLIST_IDS = stringSetPreferencesKey("pending_guest_watchlist_ids")
        val FAVORITE_STORY_IDS = stringSetPreferencesKey("favorite_story_ids")
        val DATA_SAVER_ENABLED = booleanPreferencesKey("data_saver_enabled")
        val PREFERRED_REGION_LANGUAGE = stringPreferencesKey("preferred_region_language")
        val KIDS_CORNER_LOCKED = booleanPreferencesKey("kids_corner_locked")
        val BUNDLED_CATALOG_SEED_VERSION = intPreferencesKey("bundled_catalog_seed_version")
        val CURRENT_STREAK_DAYS = intPreferencesKey("current_streak_days")
        val LONGEST_STREAK_DAYS = intPreferencesKey("longest_streak_days")
        val LAST_ACTIVE_DATE_ISO = stringPreferencesKey("last_active_date_iso")
        val STREAK_FREEZE_AVAILABLE = booleanPreferencesKey("streak_freeze_available")
        val DAILY_ACTIVE_MINUTES = intPreferencesKey("daily_active_minutes")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val resolvedMode = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.DARK
        val resolvedPalette = prefs[Keys.THEME_PALETTE]?.let { name ->
            ThemePalette.fromName(name)
        } ?: if (resolvedMode == ThemeMode.LIGHT) ThemePalette.CLEAN_MINIMALIST else ThemePalette.CINEMATIC_DARK

        UserPreferences(
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: true,
            themeMode = resolvedMode,
            themePalette = resolvedPalette,
            parentalLockEnabled = prefs[Keys.PARENTAL_LOCK_ENABLED] ?: false,
            parentalPinHash = prefs[Keys.PARENTAL_PIN_HASH] ?: "",
            maxAllowedRating = prefs[Keys.MAX_ALLOWED_RATING]?.let { code ->
                MaturityRating.fromCode(code)
            } ?: MaturityRating.TV_14,
            preferredAudioLanguage = prefs[Keys.PREFERRED_AUDIO_LANG] ?: "auto",
            lowLatencyModeEnabled = prefs[Keys.LOW_LATENCY_MODE] ?: true,
            offlineCacheLimitMb = prefs[Keys.OFFLINE_CACHE_MB] ?: 256,
            verifiedOnlyFilter = prefs[Keys.VERIFIED_ONLY] ?: true,
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TS] ?: 0L,
            lastXmltvSyncTimestamp = prefs[Keys.LAST_XMLTV_SYNC_TS] ?: 0L,
            preferredGenres = GenreCatalog.parseGenresCsv(prefs[Keys.PREFERRED_GENRES_CSV].orEmpty()),
            hdOnlyVodFilter = prefs[Keys.HD_ONLY_VOD_FILTER] ?: false,
            adFreePassExpiryMs = prefs[Keys.AD_FREE_PASS_EXPIRY_MS] ?: 0L,
            lastVodAdShownAtMs = prefs[Keys.LAST_VOD_AD_SHOWN_AT_MS] ?: 0L,
            completedPlaybackCount = prefs[Keys.COMPLETED_PLAYBACK_COUNT] ?: 0,
            hasRequestedInAppReview = prefs[Keys.HAS_REQUESTED_IN_APP_REVIEW] ?: false,
            reminderChannelIds = GenreCatalog.parseGenresCsv(prefs[Keys.REMINDER_CHANNEL_IDS_CSV].orEmpty()).toSet(),
            pendingGuestFavoriteIds = prefs[Keys.PENDING_GUEST_FAVORITE_IDS] ?: emptySet(),
            pendingGuestWatchlistIds = prefs[Keys.PENDING_GUEST_WATCHLIST_IDS] ?: emptySet(),
            favoriteStoryIds = prefs[Keys.FAVORITE_STORY_IDS] ?: emptySet(),
            dataSaverEnabled = prefs[Keys.DATA_SAVER_ENABLED] ?: false,
            preferredRegionLanguage = prefs[Keys.PREFERRED_REGION_LANGUAGE] ?: "all",
            kidsCornerLocked = prefs[Keys.KIDS_CORNER_LOCKED] ?: false,
            bundledCatalogSeedVersion = prefs[Keys.BUNDLED_CATALOG_SEED_VERSION] ?: 0,
            currentStreakDays = prefs[Keys.CURRENT_STREAK_DAYS] ?: 1,
            longestStreakDays = prefs[Keys.LONGEST_STREAK_DAYS] ?: 1,
            lastActiveDateIso = prefs[Keys.LAST_ACTIVE_DATE_ISO] ?: "",
            streakFreezeAvailable = prefs[Keys.STREAK_FREEZE_AVAILABLE] ?: true,
            dailyActiveMinutes = prefs[Keys.DAILY_ACTIVE_MINUTES] ?: 0
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = mode.name
            if (mode == ThemeMode.LIGHT) {
                it[Keys.THEME_PALETTE] = ThemePalette.CLEAN_MINIMALIST.name
            } else if (it[Keys.THEME_PALETTE] == ThemePalette.CLEAN_MINIMALIST.name) {
                it[Keys.THEME_PALETTE] = ThemePalette.CINEMATIC_DARK.name
            }
        }
    }

    suspend fun setThemePalette(palette: ThemePalette) {
        context.dataStore.edit {
            it[Keys.THEME_PALETTE] = palette.name
            it[Keys.THEME_MODE] = if (palette.isDark) ThemeMode.DARK.name else ThemeMode.LIGHT.name
        }
    }

    suspend fun setParentalLock(enabled: Boolean, pin: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PARENTAL_LOCK_ENABLED] = enabled
            if (!pin.isNullOrBlank()) {
                prefs[Keys.PARENTAL_PIN_HASH] = hashPin(pin)
            }
        }
    }

    suspend fun updateParentalPin(newPin: String) {
        context.dataStore.edit { it[Keys.PARENTAL_PIN_HASH] = hashPin(newPin) }
    }

    suspend fun setMaxAllowedRating(rating: MaturityRating) {
        context.dataStore.edit { it[Keys.MAX_ALLOWED_RATING] = rating.code }
    }

    suspend fun setPreferredAudioLanguage(langCode: String) {
        context.dataStore.edit { it[Keys.PREFERRED_AUDIO_LANG] = langCode }
    }

    suspend fun setLowLatencyMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOW_LATENCY_MODE] = enabled }
    }

    suspend fun setOfflineCacheLimitMb(limitMb: Int) {
        context.dataStore.edit { it[Keys.OFFLINE_CACHE_MB] = limitMb }
    }

    suspend fun setVerifiedOnlyFilter(verifiedOnly: Boolean) {
        context.dataStore.edit { it[Keys.VERIFIED_ONLY] = verifiedOnly }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_TS] = timestamp }
    }

    suspend fun setLastXmltvSyncTimestamp(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_XMLTV_SYNC_TS] = timestamp }
    }

    suspend fun setPreferredGenres(genres: List<String>) {
        val cleanCsv = genres.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .joinToString(",")
            .take(300)
        context.dataStore.edit { it[Keys.PREFERRED_GENRES_CSV] = cleanCsv }
    }

    suspend fun setHdOnlyVodFilter(hdOnly: Boolean) {
        context.dataStore.edit { it[Keys.HD_ONLY_VOD_FILTER] = hdOnly }
    }

    suspend fun setAdFreePassExpiryMs(expiryMs: Long) {
        context.dataStore.edit { it[Keys.AD_FREE_PASS_EXPIRY_MS] = expiryMs }
    }

    suspend fun setLastVodAdShownAtMs(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_VOD_AD_SHOWN_AT_MS] = timestampMs }
    }

    suspend fun incrementCompletedPlaybackCount() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_PLAYBACK_COUNT] ?: 0
            prefs[Keys.COMPLETED_PLAYBACK_COUNT] = current + 1
        }
    }

    suspend fun setHasRequestedInAppReview(requested: Boolean) {
        context.dataStore.edit { it[Keys.HAS_REQUESTED_IN_APP_REVIEW] = requested }
    }

    suspend fun toggleReminderChannelId(channelId: String) {
        context.dataStore.edit { prefs ->
            val current = GenreCatalog.parseGenresCsv(prefs[Keys.REMINDER_CHANNEL_IDS_CSV].orEmpty()).toMutableSet()
            if (channelId in current) {
                current.remove(channelId)
            } else {
                current.add(channelId)
            }
            prefs[Keys.REMINDER_CHANNEL_IDS_CSV] = current.joinToString(",")
        }
    }

    suspend fun setPendingGuestFavorite(channelId: String, favorite: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.PENDING_GUEST_FAVORITE_IDS] ?: emptySet()).toMutableSet()
            if (favorite) current.add(channelId) else current.remove(channelId)
            prefs[Keys.PENDING_GUEST_FAVORITE_IDS] = current
        }
    }

    suspend fun clearPendingGuestFavoriteIds() {
        context.dataStore.edit { it.remove(Keys.PENDING_GUEST_FAVORITE_IDS) }
    }

    suspend fun setPendingGuestWatchlist(watchlistId: String, active: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.PENDING_GUEST_WATCHLIST_IDS] ?: emptySet()).toMutableSet()
            if (active) current.add(watchlistId) else current.remove(watchlistId)
            prefs[Keys.PENDING_GUEST_WATCHLIST_IDS] = current
        }
    }

    suspend fun clearPendingGuestWatchlistIds() {
        context.dataStore.edit { it.remove(Keys.PENDING_GUEST_WATCHLIST_IDS) }
    }

    suspend fun toggleFavoriteStoryId(storyId: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_STORY_IDS] ?: emptySet()).toMutableSet()
            if (storyId in current) {
                current.remove(storyId)
            } else {
                current.add(storyId)
            }
            prefs[Keys.FAVORITE_STORY_IDS] = current
        }
    }

    suspend fun setDataSaverEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DATA_SAVER_ENABLED] = enabled }
    }

    suspend fun setPreferredRegionLanguage(code: String) {
        context.dataStore.edit { it[Keys.PREFERRED_REGION_LANGUAGE] = code.ifBlank { "all" } }
    }

    suspend fun setKidsCornerLocked(locked: Boolean) {
        context.dataStore.edit { it[Keys.KIDS_CORNER_LOCKED] = locked }
    }

    suspend fun setBundledCatalogSeedVersion(version: Int) {
        context.dataStore.edit { it[Keys.BUNDLED_CATALOG_SEED_VERSION] = version }
    }

    suspend fun recordDailyHabitMinutes(minutesDelta: Int) {
        val today = java.time.LocalDate.now().toString()
        val yesterday = java.time.LocalDate.now().minusDays(1).toString()
        context.dataStore.edit { prefs ->
            val lastDate = prefs[Keys.LAST_ACTIVE_DATE_ISO] ?: ""
            val prevStreak = (prefs[Keys.CURRENT_STREAK_DAYS] ?: 0).coerceAtLeast(0)
            val prevLongest = (prefs[Keys.LONGEST_STREAK_DAYS] ?: 1).coerceAtLeast(1)
            val prevMins = prefs[Keys.DAILY_ACTIVE_MINUTES] ?: 0
            val freezeAvailable = prefs[Keys.STREAK_FREEZE_AVAILABLE] ?: true

            val (newStreak, newMins, newFreeze) = when (lastDate) {
                today -> Triple(maxOf(1, prevStreak), prevMins + minutesDelta.coerceAtLeast(1), freezeAvailable)
                yesterday -> Triple(prevStreak + 1, minutesDelta.coerceAtLeast(1), freezeAvailable)
                "" -> Triple(1, minutesDelta.coerceAtLeast(1), freezeAvailable)
                else -> {
                    if (freezeAvailable && prevStreak > 0) {
                        Triple(prevStreak + 1, minutesDelta.coerceAtLeast(1), false)
                    } else {
                        Triple(1, minutesDelta.coerceAtLeast(1), true)
                    }
                }
            }
            prefs[Keys.LAST_ACTIVE_DATE_ISO] = today
            prefs[Keys.CURRENT_STREAK_DAYS] = newStreak
            prefs[Keys.LONGEST_STREAK_DAYS] = maxOf(prevLongest, newStreak)
            prefs[Keys.DAILY_ACTIVE_MINUTES] = newMins
            prefs[Keys.STREAK_FREEZE_AVAILABLE] = newFreeze
        }
    }

    suspend fun clearAccountSessionKeys() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.PENDING_GUEST_FAVORITE_IDS)
            prefs.remove(Keys.PENDING_GUEST_WATCHLIST_IDS)
            prefs.remove(Keys.FAVORITE_STORY_IDS)
            prefs.remove(Keys.REMINDER_CHANNEL_IDS_CSV)
            prefs.remove(Keys.PREFERRED_GENRES_CSV)
            prefs.remove(Keys.AD_FREE_PASS_EXPIRY_MS)
            prefs.remove(Keys.LAST_VOD_AD_SHOWN_AT_MS)
        }
    }

    fun verifyPin(rawPin: String, storedHash: String): Boolean {
        if (storedHash.isEmpty()) return true
        return hashPin(rawPin) == storedHash
    }

    companion object {
        fun hashPin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
