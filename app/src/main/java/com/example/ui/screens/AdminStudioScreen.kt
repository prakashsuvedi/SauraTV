package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.EditorialSlot
import com.example.data.model.GenreCatalog
import com.example.data.model.MaturityRating
import com.example.data.model.StreamHealthStatus
import com.example.data.model.VerificationStatus
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LiveVerificationBadge
import com.example.ui.components.MediaAspectClass
import com.example.ui.components.SourceTypeBadge
import com.example.ui.components.resolveMediaAspectClass
import com.example.ui.theme.AzureSignal
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraSkyCyan
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StreamingBlue
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.LinkVerificationState
import com.example.ui.viewmodel.OttMainUiState
import com.example.ui.viewmodel.StreamScope
import com.example.ui.viewmodel.StudioStreamDraft
import com.example.ui.viewmodel.StudioStreamItem

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStudioScreen(
    state: OttMainUiState,
    onWatchChannel: (ChannelEntity) -> Unit,
    onVerifyCandidateUrl: (String, ContentSourceType) -> Unit,
    onClearCandidateVerification: () -> Unit,
    onPreviewVerifiedCandidate: (title: String, url: String, sourceType: ContentSourceType) -> Unit,
    onSaveStream: (StudioStreamDraft) -> Unit,
    onTogglePublished: (StudioStreamItem) -> Unit,
    onToggleFeatured: (StudioStreamItem) -> Unit,
    onDeleteStream: (StudioStreamItem) -> Unit,
    onReverifyStream: (StudioStreamItem) -> Unit,
    onVerifyAllStreams: () -> Unit,
    onSyncArchiveGenre: (String) -> Unit,
    onDismissArchiveStatus: () -> Unit,
    onGrantAdminAccess: (String, String, String) -> Unit,
    onDismissMessages: () -> Unit,
    onSignInWithGoogle: () -> Unit = {},
    onCrawlIndiaAndNepal: () -> Unit = {},
    onCrawlYouTubeMoviesAndStories: () -> Unit = {},
    onBatchImportWorldPack: (String) -> Unit = {},
    onQuarantineBrokenStream: (String) -> Unit = {},
    onQuarantineAllBroken: () -> Unit = {},
    onPinEditorialSlot: (String, EditorialSlot, Int) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedFilter by remember { mutableStateOf("CLOUD") }
    var catalogSearch by rememberSaveable { mutableStateOf("") }
    var editingDraft by remember { mutableStateOf<StudioStreamDraft?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<StudioStreamItem?>(null) }
    var showGrantAdminDialog by remember { mutableStateOf(false) }

    // Inline Verify & Add form state
    var quickTitle by rememberSaveable { mutableStateOf("") }
    var quickUrl by rememberSaveable { mutableStateOf("") }
    var quickSourceTypeName by rememberSaveable { mutableStateOf(ContentSourceType.LIVE_TV.name) }
    val quickSourceType = ContentSourceType.fromName(quickSourceTypeName)

    val cloudCount = remember(state.studioStreams) {
        state.studioStreams.count { it.scope != StreamScope.LOCAL_CURATED }
    }
    val unreachableCount = remember(state.studioStreams) {
        state.studioStreams.count { it.channel.verificationStatus == VerificationStatus.UNREACHABLE.name }
    }
    val liveWithBackupCount = remember(state.liveTvChannels) {
        state.liveTvChannels.count { !it.channel.backupStreamUrl.isNullOrBlank() }
    }

    val filteredItems = remember(state.studioStreams, selectedFilter, catalogSearch) {
        val base = when (selectedFilter) {
            "CLOUD" -> state.studioStreams.filter { it.scope != StreamScope.LOCAL_CURATED }
                .ifEmpty { state.studioStreams }
            "DISNEY_PD" -> state.studioStreams.filter { it.channel.id.startsWith("pd_disney_") }
            "NEEDS_FIX" -> state.studioStreams.filter {
                it.channel.verificationStatus == VerificationStatus.UNREACHABLE.name
            }
            "ALL" -> state.studioStreams
            else -> {
                val type = ContentSourceType.fromName(selectedFilter)
                state.studioStreams.filter { it.channel.contentType == type }
            }
        }
        val q = catalogSearch.trim().lowercase()
        if (q.isEmpty()) base else base.filter {
            it.channel.name.lowercase().contains(q) ||
                it.channel.category.lowercase().contains(q) ||
                it.channel.language.lowercase().contains(q) ||
                it.channel.id.lowercase().contains(q)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    onClearCandidateVerification()
                    editingDraft = StudioStreamDraft(
                        targetScope = if (state.isGlobalAdmin) StreamScope.GLOBAL_CLOUD else StreamScope.PERSONAL_CLOUD
                    )
                },
                containerColor = PrismAmber,
                contentColor = Color.White,
                modifier = Modifier.testTag("studio_add_stream_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Verify and Add Stream")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isGuestMode) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Sign in with Google for Cloud Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "You are browsing as a Guest. Sign in with Google to save custom streams, sync your watchlist, and publish to Cloud Studio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onSignInWithGoogle,
                                modifier = Modifier.testTag("studio_google_sign_in_button")
                            ) {
                                Text("Continue with Google", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Header & Role Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(
                        1.dp,
                        if (state.isGlobalAdmin) PrismAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = if (state.isGlobalAdmin) PrismAmber else AzureSignal,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column {
                                    Text(
                                        text = when {
                                            state.isGlobalAdmin -> "Superadmin CMS Console"
                                            state.isGuestMode -> "Guest Preview Studio"
                                            else -> "Creator Cloud Studio"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = state.currentUserEmail.ifBlank { "Signed-in Creator" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (state.isGlobalAdmin) PrismAmber.copy(alpha = 0.18f) else AzureSignal.copy(alpha = 0.18f),
                                border = BorderStroke(
                                    1.dp,
                                    if (state.isGlobalAdmin) PrismAmber.copy(alpha = 0.5f) else AzureSignal.copy(alpha = 0.5f)
                                )
                            ) {
                                Text(
                                    text = when {
                                        state.isGlobalAdmin -> "SUPERADMIN"
                                        state.isGuestMode -> "GUEST"
                                        else -> "PERSONAL"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.isGlobalAdmin) PrismAmber else AzureSignal,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Kids Default PIN: 1234",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${com.example.data.model.ClassicDisneyCatalog.allClassics.size} Free Disney PD Classics",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VerifiedEmerald,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // UID pill for easy team admin grants
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(state.currentUserId))
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "UID: ${state.currentUserId.take(16)}...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CopyAll,
                                    contentDescription = "Copy UID",
                                    tint = PrismAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Copy UID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrismAmber
                                )
                            }
                        }

                        // KPI Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioMetricBox("Playable UI", state.allChannels.size.toString(), Modifier.weight(1f))
                            StudioMetricBox("Live TV", state.liveTvChannels.size.toString(), Modifier.weight(1f))
                            StudioMetricBox("YT / VOD", (state.youtubeChannels.size + state.vodChannels.size).toString(), Modifier.weight(1f))
                            StudioMetricBox("Cloud", cloudCount.toString(), Modifier.weight(1f))
                        }

                        // Stream Health & Failover Coverage
                        val totalLive = state.liveTvChannels.size.coerceAtLeast(1)
                        val backupFrac = (liveWithBackupCount.toFloat() / totalLive.toFloat()).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_failover_health_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Stream Failover Health",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$liveWithBackupCount / ${state.liveTvChannels.size} backups (${(backupFrac * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (liveWithBackupCount > 0) VerifiedEmerald else WarningAmber,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { backupFrac.coerceAtLeast(0.02f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = VerifiedEmerald,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            }
                        }

                        // Quick Action Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onClearCandidateVerification()
                                    editingDraft = StudioStreamDraft(
                                        targetScope = if (state.isGlobalAdmin) StreamScope.GLOBAL_CLOUD else StreamScope.PERSONAL_CLOUD
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrismAmber,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Full Form", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onVerifyAllStreams,
                                enabled = !state.filters.isSyncing,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("studio_verify_all_button")
                            ) {
                                Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.filters.isSyncing) "Checking..." else "Verify All")
                            }
                            if (state.isGlobalAdmin) {
                                OutlinedButton(
                                    onClick = { showGrantAdminDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("grant_admin_button")
                                ) {
                                    Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "Grant Admin", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Dedicated Verify & Add Gate Section
            item {
                VerifyAndAddGateCard(
                    title = quickTitle,
                    url = quickUrl,
                    sourceType = quickSourceType,
                    linkVerification = state.filters.linkVerification,
                    isBusy = state.filters.isAdminBusy,
                    onTitleChange = { quickTitle = it },
                    onUrlChange = { newUrl ->
                        quickUrl = newUrl
                        if (state.filters.linkVerification.testedUrl != newUrl.trim()) {
                            onClearCandidateVerification()
                        }
                    },
                    onSourceTypeChange = { type ->
                        quickSourceTypeName = type.name
                        onClearCandidateVerification()
                    },
                    onVerifyClick = { onVerifyCandidateUrl(quickUrl, quickSourceType) },
                    onPreviewClick = { onPreviewVerifiedCandidate(quickTitle, quickUrl, quickSourceType) },
                    onAddToUiClick = {
                        val lv = state.filters.linkVerification
                        onSaveStream(
                            StudioStreamDraft(
                                title = quickTitle.trim(),
                                sourceType = quickSourceType,
                                streamUrl = quickUrl.trim(),
                                qualityLabel = lv.detectedQuality.ifBlank { "HD" },
                                hasCaptions = lv.hasCaptions,
                                probeSummary = lv.probeSummary,
                                published = true,
                                targetScope = if (state.isGlobalAdmin) StreamScope.GLOBAL_CLOUD else StreamScope.PERSONAL_CLOUD
                            )
                        )
                        quickTitle = ""
                        quickUrl = ""
                        onClearCandidateVerification()
                    }
                )
            }

            // Dedicated Live Crawl & Front-Page Promotion CMS (India, Nepal, Movies & Stories)
            item {
                val indiaCount = remember(state.allChannels) {
                    state.allChannels.count { it.channel.countryCode.equals("in", true) && it.channel.contentType == ContentSourceType.LIVE_TV }
                }
                val nepalCount = remember(state.allChannels) {
                    state.allChannels.count { it.channel.countryCode.equals("np", true) }
                }
                val movieCount = remember(state.allChannels) {
                    state.allChannels.count { it.channel.contentType == ContentSourceType.VOD || it.channel.genresCsv.contains("Movies", true) }
                }
                val storyCount = remember(state.allChannels) {
                    state.allChannels.count { it.channel.category.equals("Story", true) || it.channel.genresCsv.contains("Story", true) }
                }
                com.example.ui.components.AdminCrawlQueueCard(
                    indiaCount = indiaCount,
                    nepalCount = nepalCount,
                    movieCount = movieCount,
                    storyFeedCount = storyCount,
                    isSyncing = state.filters.isSyncing || state.megaCatalog.isSyncingMegaCatalog,
                    syncStatusMessage = state.filters.syncStatusMessage,
                    onCrawlIndiaAndNepal = onCrawlIndiaAndNepal,
                    onCrawlYouTubeMoviesAndStories = onCrawlYouTubeMoviesAndStories,
                    onQuickPromoteName = { name, countryCode, category, language ->
                        quickTitle = name
                        quickSourceTypeName = ContentSourceType.LIVE_TV.name
                        editingDraft = StudioStreamDraft(
                            title = name,
                            sourceType = ContentSourceType.LIVE_TV,
                            countryCode = countryCode.uppercase(),
                            countryName = if (countryCode.equals("np", true)) "Nepal" else "India",
                            flagEmoji = if (countryCode.equals("np", true)) "🇳🇵" else "🇮🇳",
                            category = category,
                            language = language,
                            audioLanguages = language,
                            featured = true,
                            published = true,
                            targetScope = if (state.isGlobalAdmin) StreamScope.GLOBAL_CLOUD else StreamScope.PERSONAL_CLOUD
                        )
                    }
                )
            }

            // World Packs Batch Importer + Health & Aspect Audit Card
            item {
                val passCount = remember(state.studioStreams) {
                    state.studioStreams.count {
                        it.channel.healthStatus == StreamHealthStatus.PASS.name &&
                            it.channel.verificationStatus != VerificationStatus.UNREACHABLE.name
                    }
                }
                val quarantinedCount = remember(state.studioStreams) {
                    state.studioStreams.count {
                        it.channel.healthStatus == StreamHealthStatus.QUARANTINED.name
                    }
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, SauraSkyCyan.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Global Free Media & Aspect Audit CMS",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$passCount PASS • $unreachableCount Need Fix • $quarantinedCount Quarantined",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (unreachableCount > 0) {
                                OutlinedButton(
                                    onClick = onQuarantineAllBroken,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("studio_quarantine_broken_btn")
                                ) {
                                    Text("Quarantine ($unreachableCount)", color = LiveCrimson)
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val packs = listOf(
                                "EDU" to "MIT + NPTEL Edu",
                                "NASA" to "NASA+ 4K Vault",
                                "VAULT" to "Public Domain Noir",
                                "ALL" to "Sync World + Radar"
                            )
                            items(packs, key = { "pack_${it.first}" }) { (code, label) ->
                                Button(
                                    onClick = { onBatchImportWorldPack(code) },
                                    enabled = !state.filters.isAdminBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SauraCobaltBlue,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("studio_import_pack_${code.lowercase()}")
                                ) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Archive.org & Open VOD HD Genre Importer (Admin / Creator Stream Validator)
            item {
                ArchiveVodImporterCard(
                    isSyncingArchive = state.filters.isSyncingArchive,
                    archiveStatusMessage = state.filters.archiveStatusMessage,
                    onSyncArchiveGenre = onSyncArchiveGenre,
                    onDismissStatus = onDismissArchiveStatus
                )
            }

            // Admin feedback banners
            state.filters.adminStatusMessage?.let { msg ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VerifiedEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = VerifiedEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissMessages) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            state.filters.adminErrorMessage?.let { err ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LiveCrimson.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = LiveCrimson,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissMessages) {
                                Text("OK")
                            }
                        }
                    }
                }
            }

            // Search + Filter Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = catalogSearch,
                        onValueChange = { catalogSearch = it },
                        placeholder = { Text("Search catalog by title, language, category, or ID…") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_catalog_search_input")
                    )
                    val filterChips = listOf(
                        "CLOUD" to "Cloud ($cloudCount)",
                        "ALL" to "All (${state.studioStreams.size})",
                        "DISNEY_PD" to "Disney PD",
                        "NEEDS_FIX" to "Needs Fix ($unreachableCount)",
                        ContentSourceType.LIVE_TV.name to "Live TV",
                        ContentSourceType.YOUTUBE.name to "YouTube",
                        ContentSourceType.VOD.name to "VOD",
                        ContentSourceType.TIKTOK.name to "TikTok",
                        ContentSourceType.RADIO_FM.name to "Radio FM",
                        ContentSourceType.PODCAST.name to "Podcast"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filterChips) { (key, label) ->
                            FilterChip(
                                selected = selectedFilter == key,
                                onClick = { selectedFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.testTag("studio_filter_${key.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = if (selectedFilter == "NEEDS_FIX") "All Streams Healthy" else "No Streams in Filter",
                        subtitle = if (selectedFilter == "NEEDS_FIX") {
                            "Every verified stream is running cleanly. Broken feeds are hidden from viewers."
                        } else {
                            "Verify and add a live stream above or switch filter tabs."
                        }
                    )
                }
            } else {
                items(filteredItems, key = { "${it.scope.name}_${it.channel.id}" }) { item ->
                    StudioStreamCard(
                        item = item,
                        isGlobalAdmin = state.isGlobalAdmin,
                        onPlay = { onWatchChannel(item.channel) },
                        onReverify = { onReverifyStream(item) },
                        onEditOrClone = {
                            onClearCandidateVerification()
                            val ch = item.channel
                            val isCloud = item.doc != null
                            editingDraft = StudioStreamDraft(
                                existingId = if (isCloud) item.doc?.id else null,
                                title = ch.name,
                                sourceType = ch.contentType,
                                streamUrl = ch.streamUrl,
                                backupStreamUrl = ch.backupStreamUrl.orEmpty(),
                                thumbnailUrl = ch.logoUrl,
                                countryCode = ch.countryCode,
                                countryName = ch.countryName,
                                flagEmoji = ch.flagEmoji,
                                category = ch.category,
                                language = ch.language,
                                audioLanguages = ch.audioLanguages,
                                maturityRating = MaturityRating.fromCode(ch.maturityRating),
                                durationLabel = ch.durationLabel,
                                creatorHandle = ch.creatorHandle,
                                description = ch.description,
                                qualityLabel = ch.qualityLabel,
                                ratingScore = ch.ratingScore,
                                reviewCount = ch.reviewCount,
                                releaseYear = ch.releaseYear,
                                genresCsv = ch.genresCsv,
                                hasCaptions = ch.hasCaptions,
                                probeSummary = ch.probeSummary,
                                published = item.doc?.published ?: true,
                                featured = item.doc?.featured ?: ch.isFeatured,
                                lockedByParent = item.doc?.lockedByParent ?: ch.isLockedByParent,
                                targetScope = when {
                                    isCloud -> item.scope
                                    state.isGlobalAdmin -> StreamScope.GLOBAL_CLOUD
                                    else -> StreamScope.PERSONAL_CLOUD
                                },
                                seriesId = ch.seriesId,
                                seriesTitle = ch.seriesTitle,
                                seasonNumber = ch.seasonNumber,
                                episodeNumber = ch.episodeNumber,
                                xmltvChannelId = ch.xmltvChannelId
                            )
                        },
                        onTogglePublished = { onTogglePublished(item) },
                        onToggleFeatured = { onToggleFeatured(item) },
                        onQuarantine = { onQuarantineBrokenStream(item.channel.id) },
                        onCycleEditorialSlot = { nextSlot ->
                            val pct = item.channel.resolvedPositivePct
                            onPinEditorialSlot(item.channel.id, nextSlot, pct)
                        },
                        onDelete = { pendingDeleteItem = item }
                    )
                }
            }
        }
    }

    editingDraft?.let { draft ->
        AddEditStreamSheet(
            initialDraft = draft,
            isGlobalAdmin = state.isGlobalAdmin,
            linkVerification = state.filters.linkVerification,
            onVerifyUrl = onVerifyCandidateUrl,
            onClearVerification = onClearCandidateVerification,
            onDismiss = {
                onClearCandidateVerification()
                editingDraft = null
            },
            onSave = { finalized ->
                onSaveStream(finalized)
                editingDraft = null
            }
        )
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = { Text("Delete Cloud Stream?") },
            text = { Text("Remove \"${item.channel.name}\" from ${item.scope.label}? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStream(item)
                        pendingDeleteItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showGrantAdminDialog) {
        GrantAdminDialog(
            onDismiss = { showGrantAdminDialog = false },
            onGrant = { uid, email, name ->
                onGrantAdminAccess(uid, email, name)
                showGrantAdminDialog = false
            }
        )
    }
}

@Composable
private fun VerifyAndAddGateCard(
    title: String,
    url: String,
    sourceType: ContentSourceType,
    linkVerification: LinkVerificationState,
    isBusy: Boolean,
    onTitleChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onSourceTypeChange: (ContentSourceType) -> Unit,
    onVerifyClick: () -> Unit,
    onPreviewClick: () -> Unit,
    onAddToUiClick: () -> Unit
) {
    val trimmedUrl = url.trim()
    val urlMatchesCheck = linkVerification.testedUrl == trimmedUrl && trimmedUrl.isNotBlank()
    val isVerifiedForUrl = urlMatchesCheck && linkVerification.status == VerificationStatus.VERIFIED
    val isFailedForUrl = urlMatchesCheck && linkVerification.status == VerificationStatus.UNREACHABLE

    val urlPlaceholder = when (sourceType) {
        ContentSourceType.LIVE_TV -> "https://example.com/live/stream.m3u8"
        ContentSourceType.YOUTUBE -> "https://www.youtube.com/watch?v=..."
        ContentSourceType.VOD -> "https://example.com/movie.mp4"
        ContentSourceType.TIKTOK -> "https://www.tiktok.com/@user/video/..."
        ContentSourceType.RADIO_FM -> "https://stream.example.com/radio.mp3"
        ContentSourceType.PODCAST -> "https://feeds.example.com/episode.mp3"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verify_and_add_section"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(
            1.dp,
            if (isVerifiedForUrl) VerifiedEmerald.copy(alpha = 0.65f) else PrismAmber.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = if (isVerifiedForUrl) VerifiedEmerald else PrismAmber,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Verify & Add Stream",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Test real video playback before adding to the catalog",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ContentSourceType.entries) { type ->
                    FilterChip(
                        selected = sourceType == type,
                        onClick = { onSourceTypeChange(type) },
                        label = { Text(type.label) },
                        modifier = Modifier.testTag("quick_verify_type_${type.name}")
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text("Channel or Video Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_verify_title_input"),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = url,
                onValueChange = onUrlChange,
                label = { Text("Stream URL (.m3u8, .mp4, YouTube, TikTok)") },
                placeholder = { Text(urlPlaceholder) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_verify_url_input"),
                shape = RoundedCornerShape(12.dp)
            )

            if (linkVerification.isVerifying || isVerifiedForUrl || isFailedForUrl) {
                val panelColor = when {
                    linkVerification.isVerifying -> AzureSignal
                    isVerifiedForUrl -> VerifiedEmerald
                    else -> LiveCrimson
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = panelColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, panelColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (linkVerification.isVerifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = panelColor
                            )
                        } else {
                            Icon(
                                imageVector = if (isVerifiedForUrl) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = panelColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    linkVerification.isVerifying -> "Probing HD resolution, captions & playability..."
                                    isVerifiedForUrl -> {
                                        val ccPart = if (linkVerification.hasCaptions) " • CC Ready" else ""
                                        "Verified ${linkVerification.detectedQuality}$ccPart (${linkVerification.latencyMs}ms)"
                                    }
                                    else -> "Blocked: Cannot Add Unplayable Link"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = panelColor
                            )
                            val probeText = linkVerification.probeSummary.ifBlank {
                                linkVerification.detailMessage.orEmpty()
                            }
                            if (probeText.isNotBlank()) {
                                Text(
                                    text = probeText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isVerifiedForUrl) {
                            OutlinedButton(
                                onClick = onPreviewClick,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("quick_verify_preview_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Preview")
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onVerifyClick,
                    enabled = trimmedUrl.length >= 5 && !linkVerification.isVerifying,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_verify_link_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NetworkCheck,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (linkVerification.isVerifying) "Testing..." else "1. Verify Link")
                }

                Button(
                    onClick = onAddToUiClick,
                    enabled = isVerifiedForUrl && title.isNotBlank() && !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_verify_add_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVerifiedForUrl) VerifiedEmerald else PrismAmber,
                        contentColor = if (isVerifiedForUrl) Color(0xFF062012) else Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("2. Add to UI", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StudioMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = PrismAmber
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StudioStreamCard(
    item: StudioStreamItem,
    isGlobalAdmin: Boolean,
    onPlay: () -> Unit,
    onReverify: () -> Unit,
    onEditOrClone: () -> Unit,
    onTogglePublished: () -> Unit,
    onToggleFeatured: () -> Unit,
    onQuarantine: () -> Unit,
    onCycleEditorialSlot: (EditorialSlot) -> Unit,
    onDelete: () -> Unit
) {
    val ch = item.channel
    val isEditableCloud = item.doc != null && (item.scope == StreamScope.PERSONAL_CLOUD || isGlobalAdmin)
    val isUnreachable = ch.verificationStatus == VerificationStatus.UNREACHABLE.name
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            if (isUnreachable) LiveCrimson.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ChannelLogoBadge(logoUrl = ch.logoUrl, channelName = ch.name, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ch.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ch.probeSummary.ifBlank { ch.streamUrl },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item { SourceTypeBadge(sourceType = ch.contentType) }
                        item {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = item.scope.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        item {
                            LiveVerificationBadge(
                                status = VerificationStatus.fromName(ch.verificationStatus),
                                latencyMs = ch.latencyMs,
                                sourceType = ch.contentType,
                                durationLabel = ch.durationLabel,
                                showLatency = true
                            )
                        }
                        if (ch.qualityLabel.isNotBlank()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = StreamingBlue.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, StreamingBlue.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = ch.qualityLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftLavender,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (ch.hasCaptions) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "CC",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        item {
                            val aspectLabel = when (resolveMediaAspectClass(ch.contentType)) {
                                MediaAspectClass.POSTER_2_3 -> "2:3 Poster"
                                MediaAspectClass.SQUARE_1_1 -> "1:1 Square"
                                MediaAspectClass.VERTICAL_9_16 -> "9:16 Reel"
                                MediaAspectClass.WIDESCREEN_16_9 -> "16:9 Stage"
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SauraCobaltBlue.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = aspectLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SauraSkyCyan,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = WarningAmber.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "★ ${ch.formattedRating}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (!ch.editorialSlot.equals(EditorialSlot.NONE.name, true)) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = VerifiedEmerald.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = ch.editorialSlot,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VerifiedEmerald,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isUnreachable) {
                Text(
                    text = "Hidden from viewer UI because stream failed verification. Tap Check or Edit to fix URL.",
                    style = MaterialTheme.typography.labelSmall,
                    color = LiveCrimson
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isEditableCloud && item.doc != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (item.doc.published && !isUnreachable) "Live" else "Hidden",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.doc.published && !isUnreachable) VerifiedEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = item.doc.published,
                            onCheckedChange = { onTogglePublished() }
                        )
                    }
                } else {
                    Text(
                        text = "${ch.flagEmoji} ${ch.countryName} • ${ch.category}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            val currentSlot = EditorialSlot.fromName(ch.editorialSlot)
                            val next = when (currentSlot) {
                                EditorialSlot.NONE -> EditorialSlot.HERO
                                EditorialSlot.HERO -> EditorialSlot.RECENT_POSITIVE
                                EditorialSlot.RECENT_POSITIVE -> EditorialSlot.STUDY_FEATURED
                                else -> EditorialSlot.NONE
                            }
                            onCycleEditorialSlot(next)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = if (ch.editorialSlot == EditorialSlot.NONE.name) "Pin Slot" else "Slot",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    IconButton(
                        onClick = onReverify,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.NetworkCheck,
                            contentDescription = "Verify Stream Health",
                            tint = if (isUnreachable) PrismAmber else AzureSignal
                        )
                    }
                    IconButton(
                        onClick = onQuarantine,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = "Quarantine Stream",
                            tint = if (ch.healthStatus == StreamHealthStatus.QUARANTINED.name) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isEditableCloud && item.doc != null) {
                        IconButton(
                            onClick = onToggleFeatured,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Toggle Featured",
                                tint = if (item.doc.featured) PrismAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onPlay,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Stream",
                            tint = PrismAmber
                        )
                    }
                    IconButton(
                        onClick = onEditOrClone,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = if (isEditableCloud) "Edit Stream" else "Clone to Cloud"
                        )
                    }
                    if (isEditableCloud) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Stream",
                                tint = PrismCoral
                            )
                        }
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditStreamSheet(
    initialDraft: StudioStreamDraft,
    isGlobalAdmin: Boolean,
    linkVerification: LinkVerificationState,
    onVerifyUrl: (String, ContentSourceType) -> Unit,
    onClearVerification: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (StudioStreamDraft) -> Unit
) {
    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }
    val isEditing = !draft.existingId.isNullOrBlank()
    val categories = listOf(
        "Hindi", "Movies", "Documentary", "Mystery", "Thriller", "Crime",
        "Comedy", "Sci-Fi", "Animated", "Action", "Drama", "Horror",
        "News", "Sports", "Music", "Devotional", "Entertainment", "Science", "Kids"
    )
    val qualityOptions = listOf("4K", "1080p", "720p", "HD")

    val trimmedUrl = draft.streamUrl.trim()
    val urlMatchesVerified = linkVerification.testedUrl == trimmedUrl &&
        linkVerification.status == VerificationStatus.VERIFIED
    val urlFailed = linkVerification.testedUrl == trimmedUrl &&
        linkVerification.status == VerificationStatus.UNREACHABLE
    val canPublish = draft.title.isNotBlank() &&
        trimmedUrl.length >= 5 &&
        (urlMatchesVerified || (isEditing && trimmedUrl == initialDraft.streamUrl.trim()))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = if (isEditing) "Edit Cloud Stream" else "Verify & Publish Stream",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isGlobalAdmin && !isEditing) {
                item {
                    Text("Target Destination", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = draft.targetScope == StreamScope.GLOBAL_CLOUD,
                            onClick = { draft = draft.copy(targetScope = StreamScope.GLOBAL_CLOUD) },
                            label = { Text("Global Catalog (All Users)") }
                        )
                        FilterChip(
                            selected = draft.targetScope == StreamScope.PERSONAL_CLOUD,
                            onClick = { draft = draft.copy(targetScope = StreamScope.PERSONAL_CLOUD) },
                            label = { Text("Personal Cloud") }
                        )
                    }
                }
            }

            item {
                Text("Stream Type", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ContentSourceType.entries) { type ->
                        FilterChip(
                            selected = draft.sourceType == type,
                            onClick = {
                                draft = draft.copy(sourceType = type)
                                onClearVerification()
                            },
                            label = { Text(type.label) },
                            modifier = Modifier.testTag("studio_type_${type.name}")
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { draft = draft.copy(title = it) },
                    label = { Text("Title / Channel Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_title_input")
                )
            }

            item {
                val urlHint = when (draft.sourceType) {
                    ContentSourceType.LIVE_TV -> "HLS (.m3u8) / Stream URL"
                    ContentSourceType.YOUTUBE -> "YouTube Watch / Live / Shorts URL"
                    ContentSourceType.VOD -> "MP4 / HLS Cinema URL"
                    ContentSourceType.TIKTOK -> "TikTok Video Link or Vertical MP4 URL"
                    ContentSourceType.RADIO_FM -> "Live FM MP3 / AAC / Icecast URL"
                    ContentSourceType.PODCAST -> "Podcast Episode MP3 / M4A URL"
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.streamUrl,
                        onValueChange = {
                            draft = draft.copy(streamUrl = it)
                            if (linkVerification.testedUrl != it.trim()) {
                                onClearVerification()
                            }
                        },
                        label = { Text(urlHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_url_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onVerifyUrl(draft.streamUrl, draft.sourceType) },
                            enabled = trimmedUrl.length >= 5 && !linkVerification.isVerifying,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("studio_sheet_verify_button")
                        ) {
                            if (linkVerification.isVerifying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.NetworkCheck,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (linkVerification.isVerifying) "Checking..." else "Verify Link")
                        }

                        val statusText = when {
                            linkVerification.isVerifying -> "Probing HD stream & captions..."
                            urlMatchesVerified -> {
                                val ccPart = if (linkVerification.hasCaptions) " • CC" else ""
                                "Verified ${linkVerification.detectedQuality}$ccPart (${linkVerification.latencyMs}ms)"
                            }
                            urlFailed -> linkVerification.detailMessage ?: "Verification failed"
                            isEditing && trimmedUrl == initialDraft.streamUrl.trim() -> "Existing URL (re-verify anytime)"
                            else -> "Verify required before adding"
                        }
                        val statusColor = when {
                            linkVerification.isVerifying -> AzureSignal
                            urlMatchesVerified -> VerifiedEmerald
                            urlFailed -> LiveCrimson
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = draft.thumbnailUrl,
                    onValueChange = { draft = draft.copy(thumbnailUrl = it) },
                    label = { Text("Poster / Logo URL (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.creatorHandle,
                        onValueChange = { draft = draft.copy(creatorHandle = it) },
                        label = { Text("Creator / Network") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.durationLabel,
                        onValueChange = { draft = draft.copy(durationLabel = it) },
                        label = { Text("Duration / Badge") },
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.countryName,
                        onValueChange = { draft = draft.copy(countryName = it) },
                        label = { Text("Country") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.countryCode,
                        onValueChange = { draft = draft.copy(countryCode = it.take(4)) },
                        label = { Text("Code") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f)
                    )
                    OutlinedTextField(
                        value = draft.flagEmoji,
                        onValueChange = { draft = draft.copy(flagEmoji = it.take(4)) },
                        label = { Text("Flag") },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                }
            }

            item {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = draft.category.equals(cat, ignoreCase = true),
                            onClick = { draft = draft.copy(category = cat) },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            item {
                Text("Quality Tier & Ratings", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(qualityOptions) { q ->
                        FilterChip(
                            selected = draft.qualityLabel.equals(q, ignoreCase = true),
                            onClick = { draft = draft.copy(qualityLabel = q) },
                            label = { Text(q) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = if (draft.ratingScore > 0f) draft.ratingScore.toString() else "",
                        onValueChange = { raw ->
                            val parsed = raw.toFloatOrNull()
                            if (raw.isEmpty() || (parsed != null && parsed in 0f..5f)) {
                                draft = draft.copy(ratingScore = parsed ?: 0f)
                            }
                        },
                        label = { Text("Rating (0-5)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (draft.releaseYear > 0) draft.releaseYear.toString() else "",
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            draft = draft.copy(releaseYear = digits.toIntOrNull() ?: 0)
                        },
                        label = { Text("Year") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                val activeGenres = GenreCatalog.parseGenresCsv(draft.genresCsv)
                Text("Genres (Select multiple for Personalized Feeds)", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GenreCatalog.personalizationGenres.forEach { genre ->
                        val selected = activeGenres.any { it.equals(genre, ignoreCase = true) }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) {
                                    activeGenres.filterNot { it.equals(genre, ignoreCase = true) }
                                } else {
                                    activeGenres + genre
                                }
                                draft = draft.copy(genresCsv = next.joinToString(", "))
                            },
                            label = { Text(genre) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = draft.genresCsv,
                    onValueChange = { draft = draft.copy(genresCsv = it) },
                    label = { Text("Genres CSV") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text("Maturity Rating", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MaturityRating.entries) { rating ->
                        FilterChip(
                            selected = draft.maturityRating == rating,
                            onClick = { draft = draft.copy(maturityRating = rating) },
                            label = { Text(rating.code) }
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = draft.description,
                    onValueChange = { draft = draft.copy(description = it) },
                    label = { Text("Description / Program Note") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(
                    text = if (draft.sourceType == ContentSourceType.LIVE_TV) {
                        "Live XMLTV & Series Metadata (Optional)"
                    } else {
                        "Series Collection & Episode Grouping (Optional)"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (draft.sourceType == ContentSourceType.LIVE_TV) {
                        OutlinedTextField(
                            value = draft.xmltvChannelId,
                            onValueChange = { draft = draft.copy(xmltvChannelId = it) },
                            label = { Text("XMLTV Channel ID (e.g. DDNational.in, BBCWorldNews.uk)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_xmltv_id_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft.seriesTitle,
                            onValueChange = { draft = draft.copy(seriesTitle = it) },
                            label = { Text("Series / Saga Title") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_series_title_input")
                        )
                        OutlinedTextField(
                            value = draft.seriesId,
                            onValueChange = { draft = draft.copy(seriesId = it) },
                            label = { Text("Series ID") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("studio_series_id_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = if (draft.seasonNumber > 0) draft.seasonNumber.toString() else "",
                            onValueChange = { raw ->
                                val num = raw.filter { it.isDigit() }.take(3).toIntOrNull() ?: 0
                                draft = draft.copy(seasonNumber = num)
                            },
                            label = { Text("Season #") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_season_input")
                        )
                        OutlinedTextField(
                            value = if (draft.episodeNumber > 0) draft.episodeNumber.toString() else "",
                            onValueChange = { raw ->
                                val num = raw.filter { it.isDigit() }.take(4).toIntOrNull() ?: 0
                                draft = draft.copy(episodeNumber = num)
                            },
                            label = { Text("Episode #") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_episode_input")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ClosedCaption,
                            contentDescription = null,
                            tint = SoftLavender,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Closed Captions (CC) Available", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(
                        checked = draft.hasCaptions,
                        onCheckedChange = { draft = draft.copy(hasCaptions = it) }
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Published (Visible in Catalog)", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = draft.published,
                            onCheckedChange = { draft = draft.copy(published = it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Featured in Spotlight Hero", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = draft.featured,
                            onCheckedChange = { draft = draft.copy(featured = it) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onSave(draft) },
                        enabled = canPublish,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("studio_save_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (urlMatchesVerified) VerifiedEmerald else PrismAmber,
                            contentColor = if (urlMatchesVerified) Color(0xFF062012) else Color.White
                        )
                    ) {
                        Text(if (isEditing) "Save Verified" else "Add Verified", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun GrantAdminDialog(
    onDismiss: () -> Unit,
    onGrant: (String, String, String) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Grant Global Admin Role") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Add a signed-in user's UID to allow publishing & managing global streams across SauraTV.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it },
                    label = { Text("Firebase User UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onGrant(uid, email, displayName) },
                enabled = uid.isNotBlank() && email.contains("@")
            ) {
                Text("Grant Admin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ArchiveVodImporterCard(
    isSyncingArchive: Boolean,
    archiveStatusMessage: String?,
    onSyncArchiveGenre: (String) -> Unit,
    onDismissStatus: () -> Unit
) {
    val archiveGenres = remember {
        listOf("Hindi", "Mystery", "Thriller", "Crime", "Comedy", "Sci-Fi", "Animated", "Horror", "Documentary", "Movies")
    }
    var selectedGenre by rememberSaveable { mutableStateOf("Hindi") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("archive_vod_importer_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, StreamingBlue.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDownload,
                    contentDescription = null,
                    tint = SoftLavender,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Archive.org & Open VOD Importer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Discover zero-storage public-domain HD films & docs by genre, probe playback, and auto-hide broken feeds",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(archiveGenres) { genre ->
                    FilterChip(
                        selected = selectedGenre == genre,
                        onClick = { selectedGenre = genre },
                        label = { Text(genre) },
                        modifier = Modifier.testTag("archive_genre_chip_${genre.lowercase()}")
                    )
                }
            }

            if (!archiveStatusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StreamingBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StreamingBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = archiveStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftLavender,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissStatus,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss Archive status",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onSyncArchiveGenre(selectedGenre) },
                enabled = !isSyncingArchive,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("probe_import_archive_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StreamingBlue,
                    contentColor = Color.White
                )
            ) {
                if (isSyncingArchive) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.NetworkCheck,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSyncingArchive) "Probing $selectedGenre Streams..." else "Probe & Import HD $selectedGenre",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
