package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.model.GenreCatalog
import com.example.data.model.MaturityRating
import com.example.data.model.ThemeMode
import com.example.data.model.ThemePalette
import com.example.monetization.StreamMonetizationClassifier
import com.example.ui.components.LegalAndContentPolicyDialog
import com.example.ui.components.ThemePaletteSwitcherSection
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraElectricAzure
import com.example.ui.theme.SauraPitchBlack
import com.example.ui.theme.SauraSkyCyan
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.OttMainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: OttMainUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetThemePalette: (ThemePalette) -> Unit = {},
    onToggleParentalLock: (Boolean) -> Unit,
    onChangeMaxRating: (MaturityRating) -> Unit,
    onSetupNewPin: () -> Unit,
    onToggleChannelParentalLock: (ChannelEntity) -> Unit,
    onSetPreferredAudioLang: (String) -> Unit,
    onSetLowLatencyMode: (Boolean) -> Unit,
    onSetVerifiedOnly: (Boolean) -> Unit,
    onTogglePreferredGenre: (String) -> Unit = {},
    onSetHdOnlyVodFilter: (Boolean) -> Unit = {},
    onSetDataSaverEnabled: (Boolean) -> Unit = {},
    onClearCache: () -> Unit,
    onVerifyAllStreams: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenStudio: () -> Unit,
    onUnlockAdFreePass: () -> Unit = {},
    onManagePrivacyConsent: () -> Unit = {},
    onSignInWithGoogle: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: ((Boolean, String) -> Unit) -> Unit = { cb -> cb(true, "") },
    onEnterKidsCorner: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    var showLegalDialog by remember { mutableStateOf(false) }
    var showChannelLockManager by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var accountActionMessage by remember { mutableStateOf<String?>(null) }

    val audioOptions = listOf(
        "auto" to "Auto",
        "ne" to "Nepali",
        "hi" to "Hindi",
        "en" to "English",
        "es" to "Spanish",
        "fr" to "French",
        "de" to "German",
        "ja" to "Japanese",
        "ar" to "Arabic"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Settings & Safe Viewing",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Google Account / Guest Mode Upgrade & Admin Studio Shortcut
        item {
            SettingsSectionCard(
                icon = Icons.Default.AccountCircle,
                title = when {
                    state.isGuestMode -> "Guest Viewing Mode"
                    else -> state.currentUserEmail.ifBlank { "Google Account" }
                },
                subtitle = when {
                    state.isGuestMode -> "Watching free locally • Sign in with Google to sync Watchlist & Cloud Studio"
                    state.isDemoMode -> "Test Admin Sandbox • Full Admin & OTT Features Unlocked"
                    state.isGlobalAdmin -> "Signed in with Global Admin Control"
                    else -> "Signed in • Cloud Sync & Personal Studio active"
                },
                accentColor = MaterialTheme.colorScheme.primary
            ) {
                if (state.isGuestMode) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSignInWithGoogle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_google_sign_in_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign In with Google to Sync", fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onOpenStudio,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(imageVector = Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Studio")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Switch Account")
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenStudio,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(imageVector = Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Studio", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sign_out_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCrimson),
                            border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.5f))
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        accountActionMessage = null
                        showDeleteAccountDialog = true
                    },
                    enabled = !isDeletingAccount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_data_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCrimson),
                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isGuestMode || state.isDemoMode) {
                            "Erase Local App & Story Data"
                        } else {
                            "Delete Account & Cloud Data"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
                accountActionMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = LiveCrimson
                    )
                }
            }
        }

        // SauraTV Brand Identity, Icon Variations & Color Palette
        item {
            SettingsSectionCard(
                icon = Icons.Default.Palette,
                title = "SauraTV Brand & Icon Variations",
                subtitle = "SauraTV — One World. Endless Entertainment.",
                accentColor = MaterialTheme.colorScheme.tertiary
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.85f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SauraCobaltBlue.copy(alpha = 0.55f))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_sauratv_banner),
                        contentDescription = "SauraTV Brand Banner",
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SauraPitchBlack),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "App Icon Variations (Cobalt • Light • Dark)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconVariationPreview("Cobalt", R.drawable.ic_vyora_icon_violet, SauraCobaltBlue, Modifier.weight(1f))
                    IconVariationPreview("Light", R.drawable.ic_vyora_icon_light, PureWhite, Modifier.weight(1f))
                    IconVariationPreview("Dark", R.drawable.ic_vyora_icon_dark, SauraPitchBlack, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "S Stream • A Access • U Universal • R Rich Cinema • A Always Free",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrandColorDot("Black", SauraPitchBlack, Modifier.weight(1f))
                    BrandColorDot("Cobalt", SauraCobaltBlue, Modifier.weight(1f))
                    BrandColorDot("Azure", SauraElectricAzure, Modifier.weight(1f))
                    BrandColorDot("Cyan", SauraSkyCyan, Modifier.weight(1f))
                }
            }
        }

        // Dynamic Color Palette & Appearance Switcher
        item {
            SettingsSectionCard(
                icon = Icons.Default.DarkMode,
                title = "Appearance & Color Palette",
                subtitle = "Switch dynamically between Cinematic Dark, Vibrant Neon, and Clean Minimalist"
            ) {
                ThemePaletteSwitcherSection(
                    selectedPalette = prefs.themePalette,
                    onSelectPalette = onSetThemePalette
                )
            }
        }

        // Personalized Genres & VOD / YouTube HD Quality Preference
        item {
            SettingsSectionCard(
                icon = Icons.Default.Tune,
                title = "Genre Personalization & Quality",
                subtitle = "Tailor Movies, Documentaries, and YouTube For You rails",
                accentColor = MaterialTheme.colorScheme.tertiary
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GenreCatalog.personalizationGenres.forEach { genre ->
                        val selected = prefs.preferredGenres.any { it.equals(genre, ignoreCase = true) }
                        FilterChip(
                            selected = selected,
                            onClick = { onTogglePreferredGenre(genre) },
                            label = { Text(genre) },
                            modifier = Modifier.testTag("settings_genre_${genre.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Prefer HD+ Quality (VOD & YouTube)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Prioritize verified 4K, 1080p, and 720p streams in Movies & YouTube",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.hdOnlyVodFilter,
                        onCheckedChange = onSetHdOnlyVodFilter,
                        modifier = Modifier.testTag("settings_hd_only_switch")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mobile Data Saver (480p on Cellular)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Caps bitrate on metered mobile data and pauses auto-crawls",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.dataSaverEnabled,
                        onCheckedChange = onSetDataSaverEnabled,
                        modifier = Modifier.testTag("settings_data_saver_switch")
                    )
                }
            }
        }

        // Parental Controls
        item {
            SettingsSectionCard(
                icon = Icons.Default.Security,
                title = "Parental Controls",
                subtitle = "Protect family viewing with a 4-digit PIN and age ratings",
                accentColor = WarningAmber
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Parental Lock",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (prefs.parentalLockEnabled) {
                                "PIN active • Restricted streams require PIN"
                            } else {
                                "All streams accessible without PIN"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.parentalLockEnabled,
                        onCheckedChange = onToggleParentalLock,
                        modifier = Modifier.testTag("parental_lock_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Maximum Allowed Rating",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MaturityRating.entries) { rating ->
                        FilterChip(
                            selected = prefs.maxAllowedRating == rating,
                            onClick = { onChangeMaxRating(rating) },
                            label = { Text(rating.label) },
                            modifier = Modifier.testTag("rating_chip_${rating.code}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onSetupNewPin,
                        modifier = Modifier.testTag("change_pin_button")
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (prefs.hasPinConfigured) "Change PIN" else "Set 4-Digit PIN")
                    }
                    OutlinedButton(
                        onClick = { showChannelLockManager = !showChannelLockManager }
                    ) {
                        Text(if (showChannelLockManager) "Hide Locks" else "Stream Locks")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                androidx.compose.material3.Button(
                    onClick = onEnterKidsCorner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_enter_kids_corner_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ChildCare,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (prefs.hasPinConfigured) "Launch Kids Corner (PIN Locked)" else "Set PIN & Launch Kids Corner"
                    )
                }

                if (showChannelLockManager) {
                    Spacer(modifier = Modifier.height(10.dp))
                    state.allChannels.take(12).forEach { item ->
                        val ch = item.channel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${ch.flagEmoji} ${ch.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = ch.isLockedByParent,
                                onCheckedChange = { onToggleChannelParentalLock(ch) }
                            )
                        }
                    }
                }
            }
        }

        // Multi-Language Audio & Low-Latency Streaming
        item {
            SettingsSectionCard(
                icon = Icons.Default.Language,
                title = "Audio Language & Playback",
                subtitle = "Preferred audio track language and low-latency live tuning"
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(audioOptions) { (code, label) ->
                        FilterChip(
                            selected = prefs.preferredAudioLanguage == code,
                            onClick = { onSetPreferredAudioLang(code) },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Low-Latency Live Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Fast start buffer & live-edge speed sync",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = prefs.lowLatencyModeEnabled,
                        onCheckedChange = onSetLowLatencyMode
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = VerifiedEmerald)
                        Column {
                            Text("Verified Streams Only", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Hide stream links that fail verification",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = prefs.verifiedOnlyFilter,
                        onCheckedChange = onSetVerifiedOnly
                    )
                }
            }
        }

        // Offline Cache & Directory Sync
        item {
            val formattedLastSync = remember(prefs.lastSyncTimestamp) {
                if (prefs.lastSyncTimestamp <= 0L) {
                    "Not synced yet"
                } else {
                    SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(prefs.lastSyncTimestamp))
                }
            }
            SettingsSectionCard(
                icon = Icons.Default.Cached,
                title = "Offline Cache & Stream Links",
                subtitle = "Disk segment cache (${String.format(Locale.US, "%.1f", state.filters.cacheUsedMb)} MB / ${prefs.offlineCacheLimitMb} MB)"
            ) {
                Text(
                    text = "Last stream verification: $formattedLastSync",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onVerifyAllStreams,
                        enabled = !state.filters.isSyncing,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify Links")
                    }
                    OutlinedButton(
                        onClick = onClearCache,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Cache")
                    }
                }
            }
        }

        // Onboarding Tutorial Replay
        item {
            SettingsSectionCard(
                icon = Icons.Default.HelpOutline,
                title = "App Guide & Tutorial",
                subtitle = "Revisit the SauraTV walkthrough anytime"
            ) {
                OutlinedButton(
                    onClick = onReplayOnboarding,
                    modifier = Modifier.testTag("replay_onboarding_button")
                ) {
                    Text("Replay Onboarding Tutorial")
                }
            }
        }

        // Ad Preferences, Rewarded Ad-Free Pass & UMP Privacy Consent
        item {
            val remainingAdFreeMin = StreamMonetizationClassifier.remainingAdFreeMinutes(prefs.adFreePassExpiryMs)
            val isAdFree = remainingAdFreeMin > 0
            SettingsSectionCard(
                icon = Icons.Default.VerifiedUser,
                title = stringResource(R.string.ad_settings_title),
                subtitle = if (isAdFree) {
                    "Ad-Free Pass active • $remainingAdFreeMin min remaining"
                } else {
                    "100% free streaming supported by non-intrusive ads"
                },
                accentColor = if (isAdFree) VerifiedEmerald else MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = if (isAdFree) {
                        "Feed native ads and VOD pre-rolls are paused while your pass is active."
                    } else {
                        "Watch 1 short rewarded video to pause feed native ads and VOD pre-rolls for 60 minutes."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onUnlockAdFreePass,
                        enabled = !isAdFree,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_unlock_ad_free_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VerifiedEmerald,
                            contentColor = PureWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAdFree) {
                                "Ad-Free Active (${remainingAdFreeMin}m left)"
                            } else {
                                stringResource(R.string.unlock_ad_free_cta)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (state.monetization.isPrivacyOptionsRequired) {
                        OutlinedButton(
                            onClick = onManagePrivacyConsent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_privacy_consent_button")
                        ) {
                            Text("Manage Ad Consent Preferences")
                        }
                    }
                    Text(
                        text = "Consent status: ${state.monetization.consentStatus.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Legal, Privacy & Open Content Licensing (Play Store Compliance)
        item {
            SettingsSectionCard(
                icon = Icons.Default.Security,
                title = "Privacy, DMCA & Play Store Compliance",
                subtitle = "Zero broad storage permissions • HTTPS-only • In-app account deletion",
                accentColor = VerifiedEmerald
            ) {
                Text(
                    text = "SauraTV uses zero broad storage permissions, enforces HTTPS transport, excludes child-directed VOD/Stories from interstitial ads, and provides complete in-app account and cloud data deletion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showLegalDialog = true },
                    modifier = Modifier.testTag("settings_legal_policy_button")
                ) {
                    Text("View Privacy, DMCA & Licensing")
                }
            }
        }
    }

    if (showLegalDialog) {
        LegalAndContentPolicyDialog(onDismiss = { showLegalDialog = false })
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingAccount) showDeleteAccountDialog = false
            },
            title = {
                Text(
                    text = if (state.isGuestMode || state.isDemoMode) {
                        "Erase Local Data?"
                    } else {
                        "Delete Account & Cloud Data?"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (state.isGuestMode || state.isDemoMode) {
                        "This clears all local watch history, saved favorites, story bookmarks, and preferences on this device."
                    } else {
                        "This permanently deletes your saved Firestore watchlists, ratings, watch history, personal streams, and Firebase account."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isDeletingAccount) return@Button
                        isDeletingAccount = true
                        onDeleteAccount { success, message ->
                            isDeletingAccount = false
                            showDeleteAccountDialog = false
                            if (!success && message.isNotBlank()) {
                                accountActionMessage = message
                            }
                        }
                    },
                    enabled = !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCrimson,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text(if (isDeletingAccount) "Deleting..." else "Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountDialog = false },
                    enabled = !isDeletingAccount
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun IconVariationPreview(
    label: String,
    iconRes: Int,
    backdrop: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = backdrop,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = "SauraTV $label Icon",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun BrandColorDot(label: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
